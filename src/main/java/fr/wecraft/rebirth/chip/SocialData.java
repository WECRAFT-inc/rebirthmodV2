package fr.wecraft.rebirth.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Messages privés et de groupe, fil et photos partagées de la puce. {@code conv} : une liste par paire d'identités (« a|b »), par groupe de Messages (« #G… ») ou groupe de travail (« #W… ») ; {@code read} :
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
        o.add("groups", new JsonObject()); o.add("follow", new JsonObject()); o.add("saved", new JsonObject());
        o.addProperty("next", 1);
        return o;
    }

    public static SocialData get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(SocialData::new, SocialData::load, null), DATA_NAME);
    }

    public JsonObject conv() { return root.getAsJsonObject("conv"); }
    /** Groupes de discussion créés dans Messages : « #G12 » vers {n, by, m:[identités]}. */
    public JsonObject groups() { return root.getAsJsonObject("groups"); }
    /** Auteurs suivis : identité vers {auteur: nom}. */
    JsonObject follow(String id) { return sub("follow", id); }
    /** Publications enregistrées : identité vers {publication: instant}. */
    JsonObject saved(String id) { return sub("saved", id); }
    private JsonObject sub(String k, String id) {
        JsonObject r = root.getAsJsonObject(k);
        if (!r.has(id)) r.add(id, new JsonObject());
        return r.getAsJsonObject(id);
    }
    /** Photos de profil : identité vers photo (jamais effacées par l'âge). */
    JsonObject faces() { if (!root.has("faces")) root.add("faces", new JsonObject()); return root.getAsJsonObject("faces"); }
    /** Remplace (ou retire, si {@code photo} est vide) la photo de profil. */
    void face(String id, String photo) {
        JsonObject f = faces();
        if (f.has(id)) dropPhoto(f.get(id).getAsString());
        if (photo.isEmpty()) f.remove(id); else f.addProperty(id, photo);
        setDirty();
    }
    public void dropPhoto(String id) { if (!id.isEmpty()) photos.remove(id); }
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
        var it = photos.values().iterator();
        int over = (int) photos.values().stream().filter(x -> !x.scope().equals("face") && !x.scope().equals("espece")).count() - PHOTOS;
        while (over > 0 && it.hasNext()) { String k = it.next().scope(); if (!k.equals("face") && !k.equals("espece")) { it.remove(); over--; } }
        setDirty();
        return id;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        fr.wecraft.rebirth.util.JsonNbt.put(tag, root);
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        photos.forEach((k, v) -> { CompoundTag c = new CompoundTag(); c.putString("id", k); c.putString("scope", v.scope()); c.putByteArray("jpeg", v.jpeg()); l.add(c); });
        tag.put("photos", l);
        return tag;
    }

    static SocialData load(CompoundTag tag, HolderLookup.Provider reg) {
        SocialData d = new SocialData();
        d.root = fr.wecraft.rebirth.util.JsonNbt.get(tag, fresh());
        for (var t : tag.getList("photos", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.photos.put(c.getString("id"), new Photo(c.getString("scope"), c.getByteArray("jpeg")));
        }
        return d;
    }
}
