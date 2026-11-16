package fr.wecraft.rebirth.update;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.meridian.MeridianConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Mise à jour automatique.
 * <ul>
 * <li>Serveur : regarde la dernière version publiée sur GitHub (releases), télécharge le .jar dans mods/ et
 * supprime l'ancien à l'arrêt du serveur ; la nouvelle version tourne au redémarrage suivant.</li>
 * <li>Joueurs : à la connexion, le serveur annonce sa version ; un client différent récupère le .jar du serveur
 * lui-même (aucun accès GitHub nécessaire), l'installe et remplace l'ancien à la fermeture du jeu.</li>
 * </ul>
 */
public final class ModUpdater {
    private ModUpdater() {}

    static final int CHUNK = 256 * 1024;
    private static Path ownJar;
    private static String ownSha = "";
    private static int ownSize;
    private static volatile String pending;   // version téléchargée, en attente de redémarrage
    private static long nextCheck;
    private static volatile boolean busy;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();

    public static String version() { return ModList.get().getModContainerById(RebirthMod.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("0"); }

    /** Le .jar du mod en cours (null en développement, où le mod n'est pas un .jar). */
    public static Path ownJar() {
        if (ownJar == null) {
            try {
                Path p = ModList.get().getModFileById(RebirthMod.MODID).getFile().getFilePath();
                if (p != null && Files.isRegularFile(p) && p.toString().endsWith(".jar")) ownJar = p;
            } catch (Throwable ignored) {}
        }
        return ownJar;
    }

    static void hashOwn() {
        Path p = ownJar();
        if (p == null || !ownSha.isEmpty()) return;
        try {
            byte[] b = Files.readAllBytes(p);
            ownSize = b.length;
            ownSha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (Exception e) {
            RebirthMod.LOGGER.warn("[MAJ] Lecture du .jar impossible : {}", e.toString());
        }
    }

    /* ------------------------------------------------------------ serveur : GitHub */

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) {
        CompletableFuture.runAsync(ModUpdater::hashOwn);
        nextCheck = System.currentTimeMillis() + 20_000;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (System.currentTimeMillis() < nextCheck || busy) return;
        nextCheck = System.currentTimeMillis() + MeridianConfig.UPDATE_MINUTES.get() * 60_000L;
        if (!MeridianConfig.UPDATE_ENABLED.get() || !e.getServer().isDedicatedServer() || ownJar() == null || pending != null) return;
        busy = true;
        MinecraftServer srv = e.getServer();
        CompletableFuture.runAsync(() -> {
            try { check(srv); } catch (Exception ex) { RebirthMod.LOGGER.warn("[MAJ] Vérification impossible : {}", ex.toString()); }
            finally { busy = false; }
        });
    }

    private static HttpRequest.Builder gh(String url) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60)).header("User-Agent", "Rebirth-mod-updater").header("X-GitHub-Api-Version", "2022-11-28");
        String t = MeridianConfig.UPDATE_TOKEN.get();
        if (!t.isBlank()) b.header("Authorization", "Bearer " + t.trim());
        return b;
    }

    static void check(MinecraftServer srv) throws Exception {
        String repo = MeridianConfig.UPDATE_REPO.get().trim();
        // Le projet a déménagé : les configurations écrites avec l'ancien dépôt suivent le nouveau.
        if (repo.equalsIgnoreCase("WECRAFT-inc/rebirthmod")) repo = "WECRAFT-inc/rebirthmodV2";
        HttpResponse<String> r = HTTP.send(gh("https://api.github.com/repos/" + repo + "/releases/latest").header("Accept", "application/vnd.github+json").GET().build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() == 404) { RebirthMod.LOGGER.info("[MAJ] Aucune version publiée (ou dépôt privé sans jeton : autoUpdate.githubToken)."); return; }
        if (r.statusCode() != 200) { RebirthMod.LOGGER.warn("[MAJ] GitHub a répondu {}", r.statusCode()); return; }
        JsonObject rel = JsonParser.parseString(r.body()).getAsJsonObject();
        String tag = rel.get("tag_name").getAsString().replaceFirst("^v", "");
        if (compare(tag, version()) <= 0) return;
        JsonObject asset = null;
        for (JsonElement el : rel.getAsJsonArray("assets")) {
            JsonObject a = el.getAsJsonObject();
            String n = a.get("name").getAsString();
            if (n.endsWith(".jar") && !n.contains("sources") && !n.contains("javadoc")) { asset = a; break; }
        }
        if (asset == null) return;
        Path mods = ownJar().getParent();
        Path tmp = mods.resolve("rebirth-" + tag + ".jar.part"), dst = mods.resolve("rebirth-" + tag + ".jar");
        RebirthMod.LOGGER.info("[MAJ] Téléchargement de Rebirth {} ({} Ko)…", tag, asset.get("size").getAsInt() / 1024);
        HttpResponse<InputStream> d = HTTP.send(gh(asset.get("url").getAsString()).header("Accept", "application/octet-stream").GET().build(), HttpResponse.BodyHandlers.ofInputStream());
        if (d.statusCode() != 200) { RebirthMod.LOGGER.warn("[MAJ] Téléchargement refusé ({})", d.statusCode()); return; }
        try (InputStream in = d.body()) { Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING); }
        if (Files.size(tmp) != asset.get("size").getAsLong()) { Files.deleteIfExists(tmp); RebirthMod.LOGGER.warn("[MAJ] Téléchargement incomplet."); return; }
        Files.move(tmp, dst, StandardCopyOption.REPLACE_EXISTING);
        removeOnExit(ownJar());
        pending = tag;
        RebirthMod.LOGGER.info("[MAJ] Rebirth {} installé : il remplacera {} au prochain redémarrage.", tag, version());
        srv.execute(() -> {
            for (ServerPlayer p : srv.getPlayerList().getPlayers())
                if (srv.getPlayerList().isOp(p.getGameProfile()))
                    p.sendSystemMessage(Component.literal("[Rebirth] Version " + tag + " téléchargée : elle s'appliquera au prochain redémarrage du serveur.").withStyle(ChatFormatting.AQUA));
        });
    }

    /** Compare deux versions « 1.2.3 » (les parties non numériques comptent pour 0). */
    public static int compare(String a, String b) {
        String[] x = a.split("[.\\-+]"), y = b.split("[.\\-+]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }
    private static int num(String s) { try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; } }

    /** Supprime un fichier quand le jeu ou le serveur s'arrête (Windows verrouille le .jar tant qu'il tourne). */
    public static void removeOnExit(Path old) {
        if (old == null) return;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (System.getProperty("os.name", "").toLowerCase().contains("win"))
                    new ProcessBuilder("cmd", "/c", "ping 127.0.0.1 -n 6 > nul & del /f /q \"" + old + "\"").start();
                else new ProcessBuilder("sh", "-c", "sleep 3; rm -f '" + old.toString().replace("'", "'\\''") + "'").start();
            } catch (IOException ignored) {}
        }, "rebirth-update-cleanup"));
    }

    /* ------------------------------------------------------------ joueurs : le serveur sert son .jar */

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !MeridianConfig.UPDATE_CLIENTS.get() || !p.server.isDedicatedServer()) return;
        if (ownSha.isEmpty()) hashOwn();
        if (ownSha.isEmpty()) return;
        if (p.connection.hasChannel(UpdatePayloads.Offer.TYPE)) PacketDistributor.sendToPlayer(p, new UpdatePayloads.Offer(version(), ownSha, ownSize));
    }

    public static void handleRequest(ServerPlayer p, UpdatePayloads.Request m) {
        if (!MeridianConfig.UPDATE_CLIENTS.get() || !m.sha256().equals(ownSha) || ownJar() == null) return;
        CompletableFuture.runAsync(() -> {
            try {
                byte[] all = Files.readAllBytes(ownJar());
                for (int off = Math.max(0, m.from()); off < all.length; off += CHUNK) {
                    byte[] part = java.util.Arrays.copyOfRange(all, off, Math.min(all.length, off + CHUNK));
                    int o = off;
                    p.server.execute(() -> PacketDistributor.sendToPlayer(p, new UpdatePayloads.Chunk(o, all.length, part)));
                    Thread.sleep(40);   // laisse passer le reste du trafic
                }
            } catch (Exception ex) {
                RebirthMod.LOGGER.warn("[MAJ] Envoi du .jar à {} impossible : {}", p.getGameProfile().getName(), ex.toString());
            }
        });
    }
}
