package fr.wecraft.rebirth.work;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Données du travail et des groupes (sauvegardées avec le monde, et dans l'export {@code config.dat}) :
 * <ul>
 *   <li>{@code offers} : offres d'emploi ouvertes par les chefs de service ;</li>
 *   <li>{@code apps} : candidatures (en attente, acceptées, refusées) ;</li>
 *   <li>{@code groups} : groupes et entreprises créés par les joueurs (membres et rangs, invitations, caisse, discussion).</li>
 * </ul>
 * Gardées en JSON : le format suit les écrans sans conversion.
 */
public final class WorkData extends SavedData {
    private static final String DATA_NAME = "rebirth_work";
    public JsonObject root = fresh();

    static JsonObject fresh() {
        JsonObject o = new JsonObject();
        o.add("offers", new JsonArray());
        o.add("apps", new JsonArray());
        o.add("groups", new JsonObject());
        o.addProperty("next", 1);
        return o;
    }

    public static WorkData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(WorkData::new, WorkData::load, null), DATA_NAME);
    }

    public JsonArray offers() { return root.getAsJsonArray("offers"); }
    public JsonArray apps() { return root.getAsJsonArray("apps"); }
    public JsonObject groups() { return root.getAsJsonObject("groups"); }

    public String nextId(String prefix) {
        int n = root.get("next").getAsInt();
        root.addProperty("next", n + 1);
        setDirty();
        return prefix + n;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putString("json", root.toString());
        return tag;
    }

    static WorkData load(CompoundTag tag, HolderLookup.Provider reg) {
        WorkData d = new WorkData();
        try {
            JsonObject o = JsonParser.parseString(tag.getString("json")).getAsJsonObject();
            JsonObject f = fresh();
            for (String k : f.keySet()) if (!o.has(k)) o.add(k, f.get(k));
            d.root = o;
        } catch (Exception ignored) {}
        return d;
    }
}
