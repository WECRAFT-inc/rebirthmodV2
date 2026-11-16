package fr.wecraft.rebirth.client.wiki;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/**
 * Contenu du wiki, lu dans assets/rebirth/wiki/&lt;langue&gt;.json (repli sur fr_fr).
 * Chaque page : id, catégorie, titre, objet illustré (optionnel) et lignes de texte.
 * Syntaxe des lignes : « # » sous-titre, « - » puce, « > » remarque, « ! » avertissement, « 1. » étape.
 */
public final class WikiData {
    public record Entry(String id, String category, String title, @Nullable ResourceLocation item, List<String> text) {}

    private static List<Entry> cache;
    private static String cacheLang;

    public static List<Entry> entries() {
        String lang = Minecraft.getInstance().getLanguageManager().getSelected();
        if (cache == null || !lang.equals(cacheLang)) {
            cache = load(lang);
            if (cache.isEmpty() && !"fr_fr".equals(lang)) cache = load("fr_fr");
            cacheLang = lang;
        }
        return cache;
    }

    public static void invalidate() {
        cache = null;
    }

    @Nullable
    public static Entry byId(String id) {
        for (Entry e : entries()) if (e.id().equals(id)) return e;
        return null;
    }

    /** Page qui illustre cet objet (pour ouvrir le wiki sur le bloc visé). */
    @Nullable
    public static Entry byItem(ResourceLocation item) {
        for (Entry e : entries()) if (item.equals(e.item())) return e;
        return null;
    }

    private static List<Entry> load(String lang) {
        List<Entry> out = new ArrayList<>();
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(RebirthMod.id("wiki/" + lang + ".json"));
        if (res.isEmpty()) return out;
        try (Reader reader = res.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (JsonElement el : root.getAsJsonArray("entries")) {
                JsonObject o = el.getAsJsonObject();
                List<String> text = new ArrayList<>();
                JsonArray lines = o.getAsJsonArray("text");
                if (lines != null) for (JsonElement l : lines) text.add(l.getAsString());
                ResourceLocation item = o.has("item") ? ResourceLocation.tryParse(o.get("item").getAsString()) : null;
                out.add(new Entry(o.get("id").getAsString(), o.has("category") ? o.get("category").getAsString() : "",
                        o.get("title").getAsString(), item, text));
            }
        } catch (Exception e) {
            RebirthMod.LOGGER.error("Wiki Rebirth illisible ({})", lang, e);
        }
        return out;
    }

    private WikiData() {}
}
