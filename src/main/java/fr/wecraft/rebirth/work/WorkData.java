package fr.wecraft.rebirth.work;

import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Données des groupes (sauvegardées avec le monde, et dans l'export {@code config.dat}) :
 * <ul>
 *   <li>{@code groups} : groupes et entreprises créés par les joueurs (membres et rangs, invitations, caisse, discussion).</li>
 * </ul>
 * Gardées en JSON : le format suit les écrans sans conversion.
 */
public final class WorkData extends SavedData {
    private static final String DATA_NAME = "rebirth_work";
    public JsonObject root = fresh();

    static JsonObject fresh() {
        JsonObject o = new JsonObject();
        o.add("groups", new JsonObject());
        o.addProperty("next", 1);
        return o;
    }

    public static WorkData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(WorkData::new, WorkData::load, null), DATA_NAME);
    }

    public JsonObject groups() { return root.getAsJsonObject("groups"); }

    public String nextId(String prefix) {
        int n = root.get("next").getAsInt();
        root.addProperty("next", n + 1);
        setDirty();
        return prefix + n;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        fr.wecraft.rebirth.util.JsonNbt.put(tag, root);
        return tag;
    }

    static WorkData load(CompoundTag tag, HolderLookup.Provider reg) {
        WorkData d = new WorkData();
        d.root = fr.wecraft.rebirth.util.JsonNbt.get(tag, fresh());
        return d;
    }
}
