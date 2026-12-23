package fr.wecraft.rebirth.eco;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Comptes et boutiques : comptes par identité de puce ({@code acc}), annonces de vente entre joueurs ({@code ads}, les
 * objets sont gardés à part en NBT), demandes de paiement ({@code bills}), stock restant des boutiques de bord.
 * Exporté avec les données des joueurs (voir SaveTransfer).
 */
public final class EcoData extends SavedData {
    public static final String DATA_NAME = "rebirth_eco";
    public JsonObject root = fresh();
    /** Objets mis en vente, par numéro d'annonce. */
    public final Map<String, ItemStack> goods = new HashMap<>();

    static JsonObject fresh() {
        JsonObject o = new JsonObject();
        o.add("acc", new JsonObject()); o.add("ads", new JsonArray()); o.add("bills", new JsonArray()); o.add("stock", new JsonObject());
        o.addProperty("next", 1);
        return o;
    }

    public static EcoData get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(EcoData::new, EcoData::load, null), DATA_NAME);
    }

    public JsonObject accounts() { return root.getAsJsonObject("acc"); }
    public JsonArray ads() { return root.getAsJsonArray("ads"); }
    public JsonArray bills() { return root.getAsJsonArray("bills"); }
    public JsonObject stock() { return root.getAsJsonObject("stock"); }

    public String nextId(String prefix) {
        int n = root.get("next").getAsInt();
        root.addProperty("next", n + 1);
        setDirty();
        return prefix + n;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putString("json", root.toString());
        CompoundTag g = new CompoundTag();
        goods.forEach((k, v) -> { if (!v.isEmpty()) g.put(k, v.save(reg)); });
        tag.put("goods", g);
        return tag;
    }

    static EcoData load(CompoundTag tag, HolderLookup.Provider reg) {
        EcoData d = new EcoData();
        try {
            JsonObject o = JsonParser.parseString(tag.getString("json")).getAsJsonObject(), f = fresh();
            for (String k : f.keySet()) if (!o.has(k)) o.add(k, f.get(k));
            d.root = o;
        } catch (Exception ignored) {}
        CompoundTag g = tag.getCompound("goods");
        for (String k : g.getAllKeys()) ItemStack.parse(reg, g.getCompound(k)).ifPresent(s -> d.goods.put(k, s));
        return d;
    }
}
