package fr.wecraft.rebirth.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Messages privés, fil et photos partagées de la puce. {@code conv} : une liste par paire d'identités ; {@code read} :
 * dernière lecture par identité et conversation ; {@code feed} : publications ; photos JPEG gardées à part, les plus
 * anciennes étant effacées au-delà de {@link #PHOTOS}.
 */
public final class SocialData extends SavedData {
    public static final String DATA_NAME = "rebirth_social";
    static final int PHOTOS = 300;

    record Photo(String scope, byte[] jpeg) {}

    public JsonObject root = fresh();
    final Map<String, Photo> photos = new LinkedHashMap<>();

    static JsonObject fresh() {
        JsonObject o = new JsonObject();
        o.add("conv", new JsonObject()); o.add("read", new JsonObject()); o.add("feed", new JsonArray());
        o.addProperty("next", 1);
        return o;
    }

    public static SocialData get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(SocialData::new, SocialData::load, null), DATA_NAME);
    }

    JsonObject conv() { return root.getAsJsonObject("conv"); }
    JsonArray feed() { return root.getAsJsonArray("feed"); }

    JsonObject read(String id) {
        JsonObject r = root.getAsJsonObject("read");
        if (!r.has(id)) r.add(id, new JsonObject());
        return r.getAsJsonObject(id);
    }

    String nextId(String prefix) {
        int n = root.get("next").getAsInt();
        root.addProperty("next", n + 1);
        setDirty();
        return prefix + n;
    }

    String addPhoto(String scope, byte[] jpeg) {
        String id = nextId("P");
        photos.put(id, new Photo(scope, jpeg));
        var it = photos.keySet().iterator();
        while (photos.size() > PHOTOS) { it.next(); it.remove(); }
        setDirty();
        return id;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putString("json", root.toString());
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        photos.forEach((k, v) -> { CompoundTag c = new CompoundTag(); c.putString("id", k); c.putString("scope", v.scope()); c.putByteArray("jpeg", v.jpeg()); l.add(c); });
        tag.put("photos", l);
        return tag;
    }

    static SocialData load(CompoundTag tag, HolderLookup.Provider reg) {
        SocialData d = new SocialData();
        try {
            JsonObject o = JsonParser.parseString(tag.getString("json")).getAsJsonObject(), f = fresh();
            for (String k : f.keySet()) if (!o.has(k)) o.add(k, f.get(k));
            d.root = o;
        } catch (Exception ignored) {}
        for (var t : tag.getList("photos", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.photos.put(c.getString("id"), new Photo(c.getString("scope"), c.getByteArray("jpeg")));
        }
        return d;
    }
}
