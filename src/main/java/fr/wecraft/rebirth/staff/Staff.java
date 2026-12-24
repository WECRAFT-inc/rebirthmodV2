package fr.wecraft.rebirth.staff;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.util.JsonNbt;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Équipe d'encadrement du jeu : grades (nom, couleur, droits) et membres, réglés en jeu. Un opérateur du serveur a tous
 * les droits sans être inscrit. Sert aussi de registre à la modération (mots surveillés, signalements).
 */
public final class Staff extends SavedData {
    public static final String DATA_NAME = "rebirth_staff";
    /** Droits : clé, libellé. */
    public static final String[][] PERMS = {
        {"messages", "Lire, supprimer et exporter les conversations"}, {"tickets", "Traiter les tickets"}, {"joueurs", "Équipage : téléportation, puces"},
        {"reset", "Réinitialiser un joueur"}, {"filtre", "Régler les mots surveillés"}, {"zones", "Poser et retirer les zones incassables"}, {"outils", "Vaisseau et outils"}, {"staff", "Gérer le staff et les grades"}};
    public static final String[] CATS = {"insulte", "hrp", "alerte"};

    public JsonObject root = fresh();

    private static JsonArray list(String... v) { JsonArray a = new JsonArray(); for (String s : v) a.add(s); return a; }

    private static JsonObject grade(String id, String n, int c, String... perms) {
        JsonObject g = new JsonObject();
        g.addProperty("id", id); g.addProperty("n", n); g.addProperty("c", c); g.add("p", list(perms));
        return g;
    }

    static JsonObject fresh() {
        JsonObject o = new JsonObject();
        JsonArray g = new JsonArray();
        g.add(grade("resp", "Responsable", 0xE0564E, "messages", "tickets", "joueurs", "reset", "filtre", "zones", "outils", "staff"));
        g.add(grade("admin", "Administrateur", 0xF2B33D, "messages", "tickets", "joueurs", "reset", "filtre", "zones", "outils"));
        g.add(grade("modo", "Modérateur", 0x3E8EF0, "messages", "tickets", "joueurs"));
        g.add(grade("aide", "Assistant", 0x3FBF77, "tickets"));
        o.add("grades", g);
        o.add("members", new JsonObject());
        JsonObject w = new JsonObject();
        w.add("insulte", list("connard", "connasse", "salope", "pute", "encule", "fdp", "ntm", "batard", "pd", "nique", "tg"));
        w.add("hrp", list("hrp", "staff", "admin", "modo", "moderateur", "discord", "minecraft", "irl", "lag", "bug", "crash", "glitch"));
        w.add("alerte", list("triche", "cheat", "xray", "dupli", "harcelement"));
        o.add("words", w);
        o.add("flags", new JsonArray());
        o.addProperty("next", 1);
        return o;
    }

    public static Staff get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Staff::new, Staff::load, null), DATA_NAME);
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) { JsonNbt.put(tag, root); return tag; }
    static Staff load(CompoundTag tag, HolderLookup.Provider reg) { Staff d = new Staff(); d.root = JsonNbt.get(tag, fresh()); return d; }

    JsonArray grades() { return root.getAsJsonArray("grades"); }
    JsonObject members() { return root.getAsJsonObject("members"); }
    JsonArray flags() { return root.getAsJsonArray("flags"); }
    JsonObject words() { return root.getAsJsonObject("words"); }

    @Nullable JsonObject grade(String id) {
        for (JsonElement e : grades()) if (ChipData.str(e.getAsJsonObject(), "id", "").equals(id)) return e.getAsJsonObject();
        return null;
    }

    /** Grade d'un joueur, ou null. */
    @Nullable public static JsonObject of(MinecraftServer s, UUID u) {
        Staff d = get(s);
        JsonObject m = ChipData.obj(d.members(), u.toString());
        return m == null ? null : d.grade(ChipData.str(m, "g", ""));
    }

    public static boolean is(ServerPlayer p) { return p.hasPermissions(2) || of(p.server, p.getUUID()) != null; }

    public static boolean can(ServerPlayer p, String perm) {
        if (p.hasPermissions(2)) return true;
        JsonObject g = of(p.server, p.getUUID());
        return g != null && g.getAsJsonArray("p").contains(new com.google.gson.JsonPrimitive(perm));
    }

    public static JsonArray perms(ServerPlayer p) {
        JsonArray a = new JsonArray();
        for (String[] k : PERMS) if (can(p, k[0])) a.add(k[0]);
        return a;
    }

    /** Membres du staff en ligne qui ont ce droit. */
    public static List<ServerPlayer> online(MinecraftServer s, String perm) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (can(p, perm)) l.add(p);
        return l;
    }

    /** Inscrit un joueur (grade vide : le retire). */
    public String set(UUID who, String name, String gradeId) {
        if (gradeId.isEmpty()) { if (members().remove(who.toString()) == null) return "Ce joueur n'est pas dans le staff."; }
        else {
            if (grade(gradeId) == null) return "Grade inconnu.";
            JsonObject m = new JsonObject();
            m.addProperty("n", name); m.addProperty("g", gradeId);
            members().add(who.toString(), m);
        }
        setDirty();
        return null;
    }
}
