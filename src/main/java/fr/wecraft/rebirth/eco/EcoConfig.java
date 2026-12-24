package fr.wecraft.rebirth.eco;

import com.google.gson.*;
import fr.wecraft.rebirth.RebirthMod;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Réglages de la monnaie : {@code config/rebirth/economie.json} (créé au premier démarrage, relu avec
 * {@code /rebirth argent recharger}) : nom et symbole, somme de départ, trois niveaux de pauvreté et trois de richesse,
 * boutiques de bord.
 */
public final class EcoConfig {
    private EcoConfig() {}

    /** Niveau de vie : clé (commande), nom affiché, somme de départ, couleur. */
    public record Tier(String key, String name, long start, int color) {}
    /** Article d'une boutique de bord ; stock par session ouverte (-1 = illimité). */
    public record Article(String item, int count, long price, int stock) {}
    public record Shop(String name, List<Article> articles) {}

    public static String name = "crédits", symbol = "cr";
    public static long start = 1000;
    /** Durée d'une livraison par drone (secondes). */
    public static int delivery = 45;
    public static List<Tier> tiers = List.of();
    public static List<Shop> shops = List.of();

    public static Path file() { return FMLPaths.CONFIGDIR.get().resolve("rebirth").resolve("economie.json"); }

    public static Tier tier(String key) { for (Tier t : tiers) if (t.key().equalsIgnoreCase(key)) return t; return null; }

    public static synchronized String load() {
        Path f = file();
        try {
            if (!Files.isRegularFile(f)) {
                Files.createDirectories(f.getParent());
                Files.writeString(f, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(defaults()), StandardCharsets.UTF_8);
            }
            JsonObject r = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            // l'ancienne boutique « Papeterie et loisirs » du fichier d'origine est retirée ; la durée de livraison apparaît
            boolean old = r.has("boutiques") && r.getAsJsonArray("boutiques").asList().removeIf(e -> s(e.getAsJsonObject(), "nom", "").equals("Papeterie et loisirs"));
            if (old || !r.has("livraison")) {
                if (!r.has("livraison")) r.addProperty("livraison", 45);
                Files.writeString(f, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(r), StandardCharsets.UTF_8);
            }
            parse(r);
            return "Économie chargée : " + tiers.size() + " niveaux de vie, " + shops.size() + " boutique(s).";
        } catch (Exception e) {
            RebirthMod.LOGGER.error("Fichier d'économie illisible ({}) : {}", f, e.toString());
            if (tiers.isEmpty()) parse(defaults());
            return "Fichier illisible (" + e.getMessage() + ") : réglages précédents gardés.";
        }
    }

    private static String s(JsonObject o, String k, String d) { return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : d; }
    private static long l(JsonObject o, String k, long d) { return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsLong() : d; }

    private static void parse(JsonObject r) {
        List<Tier> ts = new ArrayList<>();
        for (JsonElement e : r.getAsJsonArray("niveaux")) {
            JsonObject o = e.getAsJsonObject();
            ts.add(new Tier(s(o, "cle", "?"), s(o, "nom", "?"), Math.max(0, l(o, "depart", 0)), Integer.parseInt(s(o, "couleur", "#9AA8B6").replace("#", ""), 16)));
        }
        List<Shop> ss = new ArrayList<>();
        if (r.has("boutiques")) for (JsonElement e : r.getAsJsonArray("boutiques")) {
            JsonObject o = e.getAsJsonObject();
            List<Article> as = new ArrayList<>();
            for (JsonElement a : o.getAsJsonArray("articles")) {
                JsonObject x = a.getAsJsonObject();
                as.add(new Article(s(x, "objet", "minecraft:air"), (int) Math.max(1, Math.min(64, l(x, "nombre", 1))), Math.max(0, l(x, "prix", 1)), (int) l(x, "stock", -1)));
            }
            ss.add(new Shop(s(o, "nom", "Boutique"), List.copyOf(as)));
        }
        name = s(r, "monnaie", "crédits"); symbol = s(r, "symbole", "cr"); start = Math.max(0, l(r, "depart", 1000)); delivery = (int) Math.max(5, Math.min(1800, l(r, "livraison", 45)));
        tiers = List.copyOf(ts); shops = List.copyOf(ss);
    }

    static JsonObject defaults() {
        JsonObject r = new JsonObject();
        r.addProperty("_aide", "depart : somme de base de chaque compte. niveaux : 3 de pauvreté, 3 de richesse, à donner avec /rebirth argent niveau <joueur> <cle> "
                + "(la différence avec la somme de base est versée ou retirée). boutiques : articles vendus dans l'appli Store de la puce ; stock -1 = illimité. livraison : durée en secondes d'une livraison par drone. "
                + "Après modification : /rebirth argent recharger.");
        r.addProperty("monnaie", "crédits"); r.addProperty("symbole", "cr"); r.addProperty("depart", 1000); r.addProperty("livraison", 45);
        JsonArray t = new JsonArray();
        Object[][] ts = {{"demuni", "Démuni", 0, "#B06A5A"}, {"precaire", "Précaire", 200, "#C98A5A"}, {"modeste", "Modeste", 500, "#C9A86A"},
                {"aise", "Aisé", 3000, "#6AB8A0"}, {"riche", "Riche", 8000, "#5AA8E0"}, {"magnat", "Magnat", 25000, "#E0C05A"}};
        for (Object[] x : ts) {
            JsonObject o = new JsonObject();
            o.addProperty("cle", (String) x[0]); o.addProperty("nom", (String) x[1]); o.addProperty("depart", (Integer) x[2]); o.addProperty("couleur", (String) x[3]);
            t.add(o);
        }
        r.add("niveaux", t);
        JsonArray shops = new JsonArray();
        shops.add(shop("Magasin de bord", new Object[][]{{"minecraft:bread", 4, 12}, {"minecraft:baked_potato", 4, 10}, {"minecraft:cooked_chicken", 2, 18},
                {"minecraft:honey_bottle", 1, 9}, {"minecraft:cookie", 8, 8}}));
        r.add("boutiques", shops);
        return r;
    }

    private static JsonObject shop(String name, Object[][] items) {
        JsonObject o = new JsonObject();
        o.addProperty("nom", name);
        JsonArray a = new JsonArray();
        for (Object[] x : items) {
            JsonObject i = new JsonObject();
            i.addProperty("objet", (String) x[0]); i.addProperty("nombre", (Integer) x[1]); i.addProperty("prix", (Integer) x[2]); i.addProperty("stock", -1);
            a.add(i);
        }
        o.add("articles", a);
        return o;
    }
}
