package fr.wecraft.rebirth.comms;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chip.ChipApps;
import fr.wecraft.rebirth.chip.ChipPayloads;
import fr.wecraft.rebirth.chip.ChipService;
import fr.wecraft.rebirth.nav.NavState;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.ShipMotion;
import fr.wecraft.rebirth.ship.ShipPlacement;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ce qui passe entre le vaisseau et ceux qui en sont sortis. À bord, tout arrive net et tout de suite. Dehors, plus on s'éloigne, plus les
 * messages tardent et s'abîment, et plus la voix se noie dans le souffle. Sur une planète, il faut une antenne relais ; sans elle, il ne passe
 * presque rien, sauf l'appel lancé avant un saut ({@link fr.wecraft.rebirth.nav.JumpCall}), qui n'emprunte pas ce chemin.
 *
 * <p>Rien n'est perdu pour de bon : une conversation abîmée redevient lisible quand le signal revient.</p>
 */
public final class Comms {
    private Comms() {}

    /** Liaison d'une personne avec le vaisseau : qualité de 0 à 1, et par où elle passe (bord, espace, antenne, faible, absent). */
    public record Lien(double q, String via) {
        /** Temps de trajet (ms). */
        public long retard() { return Comms.retard(q) + (via.equals("antenne") ? 1200 : 0); }
    }
    private static final Lien BORD = new Lien(1, "bord");
    /** Au-dessus, on n'entend pas la différence. */
    public static final double NET = 0.93;

    private static final Map<UUID, Lien> LIENS = new ConcurrentHashMap<>();
    /** Qualité des appels en cours, par personne : lu par le fil de la voix. */
    private static final Map<UUID, Double> APPELS = new ConcurrentHashMap<>();
    private record Envoi(long quand, Runnable quoi) {}
    private static final List<Envoi> FILE = new ArrayList<>();

    /* ============================================================ qualité */

    public static Lien lien(ServerPlayer p) { return LIENS.getOrDefault(p.getUUID(), BORD); }
    public static Lien lien(UUID id) { return LIENS.getOrDefault(id, BORD); }
    public static double qualite(ServerPlayer p) { return lien(p).q; }
    public static double appel(UUID id) { return APPELS.getOrDefault(id, 1.0); }

    static long retard(double q) { return q >= NET ? 0 : Math.round(RebirthConfig.COM_RETARD.get() * 1000 * Math.pow(1 - q, 1.5)); }

    private static boolean vaisseau(MinecraftServer s, ServerLevel espace) {
        return ShipMotion.zoneIsSet() || ShipPlacement.box(s) != null || espace != null && !CompartmentManager.get(espace).all().isEmpty();
    }
    static double loin(AABB b, Vec3 p) {
        double x = Math.max(0, Math.max(b.minX - p.x, p.x - b.maxX)), y = Math.max(0, Math.max(b.minY - p.y, p.y - b.maxY)), z = Math.max(0, Math.max(b.minZ - p.z, p.z - b.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }
    /** Qualité dans l'espace, à cette distance de la coque. */
    public static double espace(double d) {
        double a = RebirthConfig.COM_NET.get(), b = Math.max(a + 1, RebirthConfig.COM_MAX.get());
        if (d <= a) return 1;
        double k = Math.min(1, Math.sqrt((d - a) / (b - a)));   // la perte est rapide au début, puis s'étire
        return 1 - k * 0.95;
    }
    /** Qualité donnée par une antenne à cette distance. */
    public static double antenne(double d) { double r = RebirthConfig.COM_ANTENNE.get(); return d <= r ? 0.95 : 0.95 * Math.max(0, 1 - (d - r) / (r * 0.6)); }

    public static final String ANTENNE = "ANT-";

    /** Liaison d'un lieu avec le vaisseau. */
    public static Lien lieu(ServerLevel l, Vec3 p) {
        if (!RebirthConfig.COM_DISTANCE.get()) return BORD;
        MinecraftServer s = l.getServer(); ServerLevel espace = Navigation.spaceLevel(s);
        if (!vaisseau(s, espace)) return BORD;
        String dim = l.dimension().location().toString();
        double fond, plus = 0; String via;
        if (l == espace) { fond = espace(loin(ShipMotion.zone(s), p)); via = fond >= 1 ? "bord" : "espace"; }
        else if (!Navigation.isDeepSpace(l) && !Navigation.isPlanetDimension(l)) return BORD;   // sections pivotées, monde d'accueil : rien à voir avec l'éloignement
        else {
            if (Navigation.isDeepSpace(l) || Navigation.isPlanetDimension(l) && (Navigation.jumping() || !Navigation.presente(dim))) return new Lien(0, "absent");
            fond = RebirthConfig.COM_FOND.get(); via = "faible";
        }
        for (NavState.ComLinkInfo c : Navigation.comlinks().values()) {
            if (!dim.equals(c.dimension)) continue;
            double d = Math.sqrt(p.distanceToSqr(c.x, c.y, c.z));
            if (c.id.startsWith(ANTENNE)) { double q = antenne(d); if (q > Math.max(fond, plus)) { plus = q; via = "antenne"; } }
            else if (d < 24) { double q = l == espace ? 0.65 : 0.3; if (q > Math.max(fond, plus)) { plus = q; via = "balise"; } }   // la balise de liaison d'une navette aide ses occupants
        }
        double q = Math.max(fond, plus) * Brouilleurs.facteur(l, p);
        return q >= 1 ? BORD : new Lien(Math.max(0, q), via);
    }

    /** Qualité entre deux personnes : par le vaisseau, ou en direct si elles sont assez proches. */
    public static double entre(ServerPlayer a, ServerPlayer b) {
        double q = Math.min(qualite(a), qualite(b));
        if (q >= 1 || a == b) return 1;
        if (a.level() == b.level()) {
            double d = a.distanceTo(b), r = RebirthConfig.COM_RADIO.get();
            q = Math.max(q, (d <= r * 0.25 ? 1 : 1 - (d - r * 0.25) / (r * 0.75)) * Math.min(Brouilleurs.facteur(a.serverLevel(), a.position()), Brouilleurs.facteur(b.serverLevel(), b.position())));
        }
        return Math.max(0, q);
    }

    /* ============================================================ texte abîmé */

    private static double tirage(long g, int i) { long h = g * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL; h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32; return (h >>> 11) * 0x1.0p-53; }

    /**
     * Texte reçu avec cette qualité. Les trous tombent toujours au même endroit pour une même graine : quand le signal remonte, le message se
     * complète au lieu de changer.
     */
    public static String brouiller(String t, double q, long graine) {
        if (q >= NET || t.isEmpty()) return t;
        double perte = Math.min(0.97, Math.pow(1 - q, 1.2) * 1.05);
        StringBuilder b = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); ) {
            int n = 1 + (int) (tirage(graine ^ 0x5bd1e995L, i) * 4); boolean perdu = tirage(graine, i) < perte;
            for (int k = 0; k < n && i < t.length(); k++, i++) { char c = t.charAt(i); b.append(Character.isWhitespace(c) || !perdu ? c : '░'); }
        }
        return b.toString();
    }
    public static Component brouiller(Component c, double q, long graine) {
        if (q >= NET) return c;
        MutableComponent out = Component.empty(); int[] k = {0};
        c.visit((Style st, String x) -> { out.append(Component.literal(brouiller(x, q, graine + 31L * k[0]++)).withStyle(st)); return Optional.empty(); }, Style.EMPTY);
        return out;
    }

    /* ============================================================ envois */

    /** Exécute plus tard, sur le fil du serveur. */
    public static void plusTard(long ms, Runnable r) { if (ms <= 0) r.run(); else synchronized (FILE) { FILE.add(new Envoi(System.currentTimeMillis() + ms, r)); } }

    /** Ligne de discussion de l'un vers l'autre. */
    public static void envoyer(ServerPlayer de, ServerPlayer a, Component c) { envoyer(a, c, entre(de, a), Math.max(lien(de).retard(), lien(a).retard())); }

    private static void envoyer(ServerPlayer a, Component c, double q, long retard) {
        if (q >= NET && retard < 100) { a.sendSystemMessage(c); return; }
        var r = a.getRandom(); if (q <= 0.005 || q < 0.15 && r.nextFloat() > 0.45f) return;   // presque rien ne passe
        long g = r.nextLong(); UUID id = a.getUUID(); MinecraftServer s = a.server;
        if (q >= 0.999) retard = 0;
        plusTard(retard, () -> { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) p.sendSystemMessage(brouiller(c, q, g)); });
    }

    /** Annonce du vaisseau à tout le monde : nette à bord, tardive et abîmée dehors. {@code grave} : elle a une chance de percer même très loin. */
    public static void diffuser(MinecraftServer s, Component c, boolean grave) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) { Lien l = lien(p); if (l.q >= 0.15 || grave) envoyer(p, c, l.q, l.retard()); }
    }
    /** Annonce qui part d'un lieu (un appareil, une découverte) vers tout le monde. */
    public static void depuis(ServerLevel l, Vec3 at, Component c) {
        Lien de = lieu(l, at);
        for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) {
            Lien a = lien(p); boolean pres = p.level() == l && p.position().distanceTo(at) < RebirthConfig.COM_RADIO.get() * 0.5;
            if (pres) p.sendSystemMessage(c); else envoyer(p, c, Math.min(de.q, a.q), Math.max(de.retard(), a.retard()));
        }
    }

    /** Messages des canaux du bord tels que cette personne les reçoit : ceux qui sont arrivés, plus ou moins lisibles. */
    public static JsonArray filtrer(ServerPlayer p, JsonArray l) {
        Lien k = lien(p); if (k.q >= NET && k.retard() == 0) return l;
        JsonArray out = new JsonArray(); long now = System.currentTimeMillis();
        for (JsonElement e : l) {
            JsonObject m = e.getAsJsonObject(); long t = m.has("t") && m.get("t").isJsonPrimitive() ? m.get("t").getAsLong() : 0;
            if (t > 0 && now < t + k.retard() || k.q <= 0.005) continue;
            JsonObject c = m.deepCopy(); if (c.has("text")) c.addProperty("text", brouiller(c.get("text").getAsString(), k.q, t)); out.add(c);
        }
        return out;
    }

    /** Pourquoi le réseau du bord (fil, banque, votes, achats) ne répond pas ici, ou null. */
    @Nullable public static String horsReseau(ServerPlayer p) {
        Lien l = lien(p); if (l.q >= 0.25) return null;
        return switch (l.via) { case "absent" -> "Aucun signal : le vaisseau n'est plus dans ce système."; case "espace" -> "Signal trop faible : rapprochez-vous du vaisseau."; default -> "Signal trop faible : posez une antenne relais à découvert."; };
    }

    /* ============================================================ temps */

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer(); int t = s.getTickCount();
        if (t % 2 == 0) {
            List<Runnable> murs = new ArrayList<>(); long now = System.currentTimeMillis();
            synchronized (FILE) { for (Iterator<Envoi> it = FILE.iterator(); it.hasNext(); ) { Envoi x = it.next(); if (x.quand <= now) { murs.add(x.quoi); it.remove(); } } }
            for (Runnable r : murs) r.run();
        }
        if (t % 20 != 3) return;
        Brouilleurs.seconde(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) mesurer(p);
        APPELS.keySet().removeIf(u -> ChipService.peerOf(u) == null);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            UUID o = ChipService.peerOf(p.getUUID()); ServerPlayer q = o == null ? null : s.getPlayerList().getPlayer(o); if (q == null) continue;
            double k = entre(p, q); APPELS.put(p.getUUID(), k);
            if (k < 0.5 && p.getUUID().compareTo(o) < 0 && p.getRandom().nextDouble() < (0.5 - k) * 0.08) ChipService.dropCallsOf(s, o, "Communication coupée : signal perdu.");
        }
    }

    private static int palier(double q) { return q >= 0.8 ? 2 : q >= 0.25 ? 1 : 0; }

    private static void mesurer(ServerPlayer p) {
        Lien avant = LIENS.get(p.getUUID()), l = p.isSpectator() ? BORD : lieu(p.serverLevel(), p.position());
        if (avant != null) l = l.q >= 1 && avant.q >= 0.98 ? l : new Lien(Math.abs(l.q - avant.q) < 0.01 ? l.q : avant.q + (l.q - avant.q) * 0.5, l.via);   // pas de saut brutal
        LIENS.put(p.getUUID(), l);
        if (avant == null) { montrer(p, l); return; }
        if (Math.round(avant.q * 20) != Math.round(l.q * 20) || !avant.via.equals(l.via)) montrer(p, l);
        int a = palier(avant.q), b = palier(l.q);
        if (a == b) return;
        String m = b == 2 ? "Liaison avec le vaisseau : nette." : b == 1 ? "Signal faible : les communications tardent et se brouillent." : l.via.equals("absent") ? "Plus aucun signal du vaisseau." : l.via.equals("espace") ? "Signal presque perdu : le vaisseau est trop loin." : "Signal presque perdu : posez une antenne relais à découvert.";
        p.displayClientMessage(Component.literal(m).withStyle(b == 2 ? ChatFormatting.AQUA : b == 1 ? ChatFormatting.GOLD : ChatFormatting.RED), true);
        if (b == 2) ChipApps.retransmettre(p);
    }
    private static void montrer(ServerPlayer p, Lien l) {
        JsonObject o = new JsonObject(); o.addProperty("q", Math.round(l.q * 20) / 20.0); o.addProperty("via", l.via); o.addProperty("lat", Math.round(l.retard() / 100.0) / 10.0);
        PacketDistributor.sendToPlayer(p, new ChipPayloads.App("signal", o.toString()));
    }

    @SubscribeEvent public static void onSortie(PlayerEvent.PlayerLoggedOutEvent e) { LIENS.remove(e.getEntity().getUUID()); APPELS.remove(e.getEntity().getUUID()); Brouilleurs.oublier(e.getEntity().getUUID()); }
    @SubscribeEvent public static void onArret(ServerStoppedEvent e) { LIENS.clear(); APPELS.clear(); synchronized (FILE) { FILE.clear(); } Brouilleurs.vider(); }

    /** Pour la console : brouilleur en route, et liaison de ceux qui sont dehors. */
    public static JsonObject telemetry(MinecraftServer s) {
        JsonObject o = new JsonObject(); o.addProperty("jammer", Brouilleurs.actif());
        JsonArray a = new JsonArray();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Lien l = lien(p); if (l.q >= 1 && l.via.equals("bord")) continue;
            JsonObject x = new JsonObject(); x.addProperty("uuid", p.getUUID().toString()); x.addProperty("n", fr.wecraft.rebirth.identity.Identity.shipName(p)); x.addProperty("q", Math.round(l.q * 100)); x.addProperty("via", l.via); x.addProperty("at", Navigation.placeName(p.level())); a.add(x);
        }
        o.add("out", a);
        return o;
    }

    /** Auto-test : bornes, monotonie, trous stables. */
    @Nullable public static String selfTest() {
        if (espace(0) != 1 || espace(RebirthConfig.COM_NET.get()) != 1) return "à bord, le signal n'est pas net";
        double av = 1; for (double d = 0; d < 6000; d += 100) { double q = espace(d); if (q > av + 1e-9 || q < 0.04 || q > 1) return "espace " + d + " : " + q; av = q; }
        if (antenne(0) < NET || antenne(RebirthConfig.COM_ANTENNE.get() * 2) != 0) return "antenne";
        if (retard(1) != 0 || retard(0.07) < 5000) return "retard " + retard(0.07);
        String t = "Le réacteur est en panne, revenez vite au vaisseau, tout le monde vous attend au sas."; int trous = t.length() + 1;
        for (double q : new double[]{0.05, 0.3, 0.6, 0.9, 1}) { String b = brouiller(t, q, 42); if (b.length() != t.length()) return "longueur"; int n = 0; for (int i = 0; i < b.length(); i++) { if (b.charAt(i) == '░') n++; else if (b.charAt(i) != t.charAt(i)) return "lettre changée"; } if (n > trous) return String.format(Locale.ROOT, "%.2f : %d trous, plus qu'avant", q, n); trous = n; }
        String faible = brouiller(t, 0.07, 7); int n = 0; for (char c : faible.toCharArray()) if (c == '░') n++;
        return trous != 0 ? "abîmé à pleine qualité" : n < t.length() / 2 ? "encore lisible sans antenne : " + faible : null;
    }
}
