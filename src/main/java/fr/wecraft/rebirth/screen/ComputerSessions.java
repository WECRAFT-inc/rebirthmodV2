package fr.wecraft.rebirth.screen;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.security.SecurityPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sessions informatiques du Meridian : chaque membre d'équipage a un compte sur le serveur du vaisseau, protégé par un
 * mot de passe qu'il choisit à sa première connexion. Une session ouverte sur un poste le reste cinq minutes. Les
 * techniciens réseau voient les mots de passe dans l'annuaire réseau ; leur clé réseau ouvre n'importe quelle session.
 */
public final class ComputerSessions {
    private ComputerSessions() {}

    private static final long KEEP_TICKS = 20 * 60 * 5;

    /** Comptes : identité de bord → (nom, mot de passe, création). */
    public static final class Accounts extends SavedData {
        final Map<UUID, String[]> map = new LinkedHashMap<>();

        static Accounts get(MinecraftServer srv) {
            return srv.overworld().getDataStorage().computeIfAbsent(new Factory<>(Accounts::new, Accounts::load, null), "rebirth_computer_accounts");
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
            CompoundTag a = new CompoundTag();
            map.forEach((k, v) -> { CompoundTag e = new CompoundTag(); e.putString("n", v[0]); e.putString("p", v[1]); e.putString("d", v[2]); a.put(k.toString(), e); });
            t.put("accounts", a);
            return t;
        }

        static Accounts load(CompoundTag t, HolderLookup.Provider r) {
            Accounts a = new Accounts();
            CompoundTag c = t.getCompound("accounts");
            for (String k : c.getAllKeys()) try {
                CompoundTag e = c.getCompound(k);
                a.map.put(UUID.fromString(k), new String[]{e.getString("n"), e.getString("p"), e.getString("d")});
            } catch (IllegalArgumentException ignored) {}
            return a;
        }
    }

    private record Open(BlockPos pos, UUID as, String name, long until) {}
    private static final Map<UUID, Open> OPEN = new HashMap<>();

    static UUID me(ServerPlayer p) {
        UUID u = Identity.shipIdentity(p);
        return u != null ? u : p.getUUID();
    }

    static String norm(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", " ").trim();
    }

    /** Métier de technicien réseau (fiche du personnel), ou admin. */
    public static boolean isNetworkTech(ServerPlayer p) {
        if (p.hasPermissions(2)) return true;
        UUID u = Identity.shipIdentity(p);
        if (u == null) return false;
        var me = fr.wecraft.rebirth.chip.ChipData.person(u.toString());
        String job = norm(fr.wecraft.rebirth.chip.ChipData.str(me, "job", ""));
        return job.contains("reseau") || job.contains("informaticien") || job.contains("administrateur systeme");
    }

    public static boolean hasKey(ServerPlayer p) {
        for (ItemStack st : p.getInventory().items) if (st.is(ModItems.NETWORK_KEY.get())) return true;
        return p.getOffhandItem().is(ModItems.NETWORK_KEY.get());
    }

    /** Clic sur un ordinateur : session déjà ouverte sur ce poste, sinon écran de connexion. */
    public static void begin(ServerPlayer p, BlockPos pos) {
        if (!ComputerService.isComputer(p.level(), pos)) return;
        long now = p.serverLevel().getGameTime();
        Open o = OPEN.get(p.getUUID());
        if (o != null && o.pos.equals(pos) && now < o.until) {
            OPEN.put(p.getUUID(), new Open(pos, o.as, o.name, now + KEEP_TICKS));
            ComputerService.openAs(p, pos, o.as, o.name);
            return;
        }
        sendLogin(p, pos, "");
    }

    static void sendLogin(ServerPlayer p, BlockPos pos, String msg) {
        Accounts acc = Accounts.get(p.server);
        UUID me = me(p);
        JsonObject j = new JsonObject();
        j.addProperty("name", Identity.shipName(p));
        j.addProperty("hasPw", acc.map.containsKey(me) && !acc.map.get(me)[1].isEmpty());
        j.addProperty("chip", Identity.shipIdentity(p) != null);
        j.addProperty("tech", isNetworkTech(p));
        j.addProperty("msg", msg);
        boolean key = hasKey(p);
        j.addProperty("key", key);
        if (key) {
            JsonArray users = new JsonArray();
            acc.map.forEach((k, v) -> { JsonObject e = new JsonObject(); e.addProperty("id", k.toString()); e.addProperty("name", v[0]); users.add(e); });
            j.add("users", users);
        }
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("session", pos, j.toString()));
    }

    private static void opened(ServerPlayer p, BlockPos pos, UUID as, String name, String how) {
        OPEN.put(p.getUUID(), new Open(pos, as, name, p.serverLevel().getGameTime() + KEEP_TICKS));
        p.serverLevel().playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5f, 1.6f);
        p.displayClientMessage(Component.literal("Session de " + name + " ouverte" + how + ".").withStyle(ChatFormatting.AQUA), true);
        ComputerService.openAs(p, pos, as, name);
    }

    /** Actions de l'écran de connexion et de l'annuaire. */
    public static void handle(ServerPlayer p, BlockPos pos, JsonObject o) {
        if (!ComputerService.isComputer(p.level(), pos) || p.distanceToSqr(pos.getCenter()) > 10 * 10) return;
        Accounts acc = Accounts.get(p.server);
        String op = o.has("op") ? o.get("op").getAsString() : "";
        UUID me = me(p);
        switch (op) {
            case "setpw" -> {
                String pw = o.get("pw").getAsString();
                if (pw.length() < 4 || pw.length() > 24) { sendLogin(p, pos, "Le mot de passe fait 4 à 24 caractères."); return; }
                String[] cur = acc.map.get(me);
                if (cur != null && !cur[1].isEmpty() && !cur[1].equals(o.has("old") ? o.get("old").getAsString() : "")) { sendLogin(p, pos, "Ancien mot de passe incorrect."); return; }
                acc.map.put(me, new String[]{Identity.shipName(p), pw, cur != null ? cur[2] : java.time.LocalDate.now().toString()});
                acc.setDirty();
                opened(p, pos, me, Identity.shipName(p), " (mot de passe enregistré)");
            }
            case "login" -> {
                String user = norm(o.get("user").getAsString()), pw = o.get("pw").getAsString();
                for (Map.Entry<UUID, String[]> e : acc.map.entrySet()) {
                    if (!norm(e.getValue()[0]).equals(user)) continue;
                    if (!e.getValue()[1].isEmpty() && e.getValue()[1].equals(pw)) {
                        if (!e.getKey().equals(me)) notifyOwner(p.server, e.getKey(), "Votre session a été ouverte sur un autre poste.");
                        opened(p, pos, e.getKey(), e.getValue()[0], "");
                        return;
                    }
                    break;
                }
                p.serverLevel().playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.7f, 0.6f);
                sendLogin(p, pos, "Identifiant ou mot de passe incorrect.");
            }
            case "keyLogin" -> {
                if (!hasKey(p)) { sendLogin(p, pos, "Clé réseau absente."); return; }
                UUID id = UUID.fromString(o.get("id").getAsString());
                String[] a = acc.map.get(id);
                if (a == null) return;
                opened(p, pos, id, a[0], " avec la clé réseau");
            }
            case "logout" -> {
                OPEN.remove(p.getUUID());
                p.displayClientMessage(Component.literal("Session fermée.").withStyle(ChatFormatting.GRAY), true);
            }
            case "netdir" -> {
                if (!isNetworkTech(p)) { p.displayClientMessage(Component.literal("Annuaire réseau : réservé aux techniciens réseau.").withStyle(ChatFormatting.RED), true); return; }
                JsonObject j = new JsonObject();
                JsonArray a = new JsonArray();
                acc.map.forEach((k, v) -> {
                    JsonObject e = new JsonObject();
                    e.addProperty("name", v[0]); e.addProperty("pw", v[1]); e.addProperty("since", v[2]);
                    a.add(e);
                });
                j.add("accounts", a);
                PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("netdir", pos, j.toString()));
            }
            default -> { }
        }
    }

    private static void notifyOwner(MinecraftServer srv, UUID identity, String msg) {
        for (ServerPlayer o : srv.getPlayerList().getPlayers())
            if (identity.equals(Identity.shipIdentity(o))) o.sendSystemMessage(Component.literal("[RÉSEAU] " + msg).withStyle(ChatFormatting.GOLD));
    }
}
