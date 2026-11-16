package fr.wecraft.rebirth.client.giant;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Modèle « en boîtes » d'une machine géante (assets/rebirth/giant/&lt;id&gt;.json), sans limite de taille :
 * éléments (pixels, 16 par bloc), faces (UV 0..16 de l'atlas), rotation propre, groupes animés (rotation continue),
 * éléments lumineux (pleine lumière en marche), pavage des grandes faces.
 */
public final class BoxModel {
    public static final class El {
        public float[] from, to;
        public final Map<String, float[]> faces = new HashMap<>();
        public boolean glow;
        public String group;
        public float tile; // 0 = étirer
        public char rotAxis; public float rotAngle; public float[] rotOrigin;
        public float[] color = {1, 1, 1};
    }
    public static final class Group { public float[] pivot; public char axis; public float speed; }

    public ResourceLocation texture;
    public final List<El> elements = new ArrayList<>();
    public final Map<String, Group> groups = new HashMap<>();

    private static final Map<String, BoxModel> CACHE = new HashMap<>();

    public static void clear() { CACHE.clear(); }

    public static BoxModel get(String id) {
        return CACHE.computeIfAbsent(id, BoxModel::load);
    }

    private static float[] arr(JsonArray a) { float[] f = new float[a.size()]; for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat(); return f; }

    private static BoxModel load(String id) {
        BoxModel m = new BoxModel();
        try (var in = Minecraft.getInstance().getResourceManager().open(RebirthMod.id("giant/" + id + ".json"))) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
            m.texture = ResourceLocation.parse(o.get("texture").getAsString());
            for (JsonElement je : o.getAsJsonArray("elements")) {
                JsonObject e = je.getAsJsonObject();
                El el = new El();
                el.from = arr(e.getAsJsonArray("from")); el.to = arr(e.getAsJsonArray("to"));
                for (var f : e.getAsJsonObject("faces").entrySet()) el.faces.put(f.getKey(), arr(f.getValue().getAsJsonArray()));
                el.glow = e.has("glow") && e.get("glow").getAsBoolean();
                el.group = e.has("group") ? e.get("group").getAsString() : null;
                el.tile = e.has("tile") ? e.get("tile").getAsFloat() : 0;
                if (e.has("color")) el.color = arr(e.getAsJsonArray("color"));
                if (e.has("rot")) {
                    JsonObject r = e.getAsJsonObject("rot");
                    el.rotAxis = r.get("axis").getAsString().charAt(0); el.rotAngle = r.get("angle").getAsFloat(); el.rotOrigin = arr(r.getAsJsonArray("origin"));
                }
                m.elements.add(el);
            }
            if (o.has("groups")) for (var g : o.getAsJsonObject("groups").entrySet()) {
                JsonObject go = g.getValue().getAsJsonObject();
                Group gr = new Group();
                gr.pivot = arr(go.getAsJsonArray("pivot")); gr.axis = go.get("axis").getAsString().charAt(0); gr.speed = go.get("speed").getAsFloat();
                m.groups.put(g.getKey(), gr);
            }
        } catch (Exception ex) {
            RebirthMod.LOGGER.warn("Modèle de machine illisible ({}) : {}", id, ex.toString());
            m.texture = RebirthMod.id("textures/giant/atlas.png");
        }
        return m;
    }
}
