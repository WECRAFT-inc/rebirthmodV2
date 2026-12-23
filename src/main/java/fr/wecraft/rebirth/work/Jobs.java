package fr.wecraft.rebirth.work;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.loading.FMLPaths;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.*;

/**
 * Fichier des métiers du serveur : {@code config/rebirth/metiers.json}. Créé au premier démarrage à partir de la liste
 * des postes du vaisseau, puis modifiable à la main (recharger : {@code /rebirth metiers recharger}).
 *
 * <p>Chaque métier : nom, catégorie (Équipage, Armée, Travailleurs, Colons), service, nombre de places, quart (jour,
 * nuit ou vide), description et permissions :
 * <ul>
 *   <li>{@code niveau} : niveau d'accès donné à l'embauche (0 à 7, comme dans la console) ;</li>
 *   <li>{@code etiquettes} : étiquettes données à l'embauche (les règles de porte « étiquette » s'en servent) ;</li>
 *   <li>{@code chef} : la personne dirige son service (affiché dans « Mon métier ») ;</li>
 *   <li>{@code rh} : ressources humaines du vaisseau : publie les offres (postes et missions) et embauche.</li>
 * </ul>
 */
public final class Jobs {
    private Jobs() {}

    public record Job(String name, String category, String service, int places, String shift, String description,
                      int level, List<String> tags, boolean chief, List<String> hires, boolean rh) {
        /** Ce chef peut-il embaucher dans ce service ? */
        public boolean canHire(String svc) {
            if (!chief) return false;
            if (hires.contains("*")) return true;
            if (hires.isEmpty()) return norm(svc).equals(norm(service));
            for (String h : hires) if (norm(h).equals(norm(svc)) || norm(h).equals(norm(category))) return true;
            return false;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final List<Job> JOBS = new ArrayList<>();

    public static Path file() { return FMLPaths.CONFIGDIR.get().resolve("rebirth").resolve("metiers.json"); }

    public static List<Job> all() { if (JOBS.isEmpty()) load(); return JOBS; }

    public static String norm(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .replace('’', '\'').replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Métier par nom (exact, sinon mêmes deux premiers mots, comme la console). */
    public static Job byName(String name) {
        String n = norm(name);
        if (n.isEmpty()) return null;
        for (Job j : all()) if (norm(j.name()).equals(n)) return j;
        String[] w = n.split(" ");
        if (w.length >= 2) {
            String two = w[0] + " " + w[1];
            for (Job j : all()) if (norm(j.name()).startsWith(two)) return j;
        }
        return null;
    }

    public static List<Job> inService(String service) {
        List<Job> out = new ArrayList<>();
        for (Job j : all()) if (norm(j.service()).equals(norm(service))) out.add(j);
        return out;
    }

    public static List<String> services() {
        LinkedHashSet<String> s = new LinkedHashSet<>();
        for (Job j : all()) s.add(j.service());
        return new ArrayList<>(s);
    }

    public static void onServerStarting(MinecraftServer server) { load(); }

    /** Relit le fichier (le crée d'abord s'il n'existe pas). Renvoie un résumé. */
    public static synchronized String load() {
        Path f = file();
        try {
            if (!Files.isRegularFile(f)) {
                Files.createDirectories(f.getParent());
                Files.writeString(f, GSON.toJson(defaults()), StandardCharsets.UTF_8);
                RebirthMod.LOGGER.info("Fichier des métiers créé : {}", f);
            }
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            List<Job> out = new ArrayList<>();
            for (JsonElement e : root.getAsJsonArray("metiers")) out.add(parse(e.getAsJsonObject()));
            JOBS.clear();
            JOBS.addAll(out);
            return out.size() + " métier(s) chargé(s) depuis " + f.getFileName();
        } catch (Exception ex) {
            RebirthMod.LOGGER.error("Fichier des métiers illisible ({}) : {}", f, ex.toString());
            if (JOBS.isEmpty()) for (JsonElement e : defaults().getAsJsonArray("metiers")) JOBS.add(parse(e.getAsJsonObject()));
            return "Fichier illisible (" + ex.getMessage() + ") : liste précédente gardée.";
        }
    }

    private static Job parse(JsonObject o) {
        JsonObject perm = o.has("permissions") ? o.getAsJsonObject("permissions") : new JsonObject();
        return new Job(str(o, "nom"), str(o, "categorie"), str(o, "service"), o.has("places") ? o.get("places").getAsInt() : 1,
                str(o, "quart"), str(o, "description"), perm.has("niveau") ? Math.max(0, Math.min(7, perm.get("niveau").getAsInt())) : 1,
                list(perm, "etiquettes"), perm.has("chef") && perm.get("chef").getAsBoolean(), list(perm, "embauche"),
                perm.has("rh") ? perm.get("rh").getAsBoolean() : list(perm, "embauche").contains("*"));
    }

    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

    private static List<String> list(JsonObject o, String k) {
        List<String> l = new ArrayList<>();
        if (o.has(k) && o.get(k).isJsonArray()) for (JsonElement e : o.getAsJsonArray(k)) l.add(e.getAsString());
        return List.copyOf(l);
    }

    /** Liste de départ : les postes du vaisseau, avec un niveau et des chefs déduits du nom. */
    static JsonObject defaults() {
        JsonArray metiers = new JsonArray();
        try (var in = Jobs.class.getResourceAsStream("/data/rebirth/posts.json")) {
            if (in != null) for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                JsonArray a = e.getAsJsonArray();
                String cat = a.get(0).getAsString(), svc = a.get(1).getAsString(), name = a.get(2).getAsString();
                int places = a.size() > 3 && a.get(3).isJsonPrimitive() ? a.get(3).getAsInt() : 1;
                String shift = a.size() > 4 ? a.get(4).getAsString() : "";
                String desc = a.size() > 7 ? a.get(7).getAsString() : "";
                String n = norm(name);
                int level;
                boolean chief = false;
                List<String> hires = new ArrayList<>();
                if (n.equals("capitaine")) { level = 7; chief = true; hires.add("*"); }
                else if (n.equals("second")) { level = 6; chief = true; hires.add("*"); }
                else if (n.startsWith("responsable rh")) { level = 5; chief = true; hires.add("*"); }
                else if (n.startsWith("commandant")) { level = 5; chief = true; hires.add("Armée"); }
                else if (n.startsWith("chef") || n.equals("medecin de bord") || n.equals("rsg")) { level = 5; chief = true; }
                else if (n.startsWith("officier")) level = 4;
                else if (cat.equals("Équipage") || cat.equals("Armée")) level = 3;
                else if (cat.equals("Travailleurs")) level = 2;
                else level = 1;
                JsonObject perm = new JsonObject();
                perm.addProperty("niveau", level);
                perm.add("etiquettes", tags(n));
                perm.addProperty("chef", chief);
                perm.addProperty("rh", hires.contains("*"));
                JsonObject o = new JsonObject();
                o.addProperty("nom", name); o.addProperty("categorie", cat); o.addProperty("service", svc);
                o.addProperty("places", places); o.addProperty("quart", shift); o.addProperty("description", desc);
                o.add("permissions", perm);
                metiers.add(o);
            }
        } catch (Exception ex) {
            RebirthMod.LOGGER.warn("Liste des postes illisible : {}", ex.toString());
        }
        JsonObject root = new JsonObject();
        root.addProperty("_aide", "Métiers du serveur. permissions.niveau = niveau d'accès donné à l'embauche (0-7) ; etiquettes = étiquettes de porte données ; "
                + "chef = dirige son service (affiché aux collègues) ; rh = ressources humaines : publie les offres (postes et missions) et embauche. "
                + "Après modification : /rebirth metiers recharger.");
        root.add("metiers", metiers);
        return root;
    }

    private static JsonArray tags(String n) {
        JsonArray t = new JsonArray();
        if (n.contains("soute") || n.contains("magasinier") || n.contains("intendant")) t.add("soute");
        if (n.contains("armur") || n.contains("garde de l")) t.add("armurerie");
        if (n.contains("securite")) t.add("securite");
        if (n.contains("medecin") || n.contains("infirmier")) t.add("infirmerie");
        if (n.contains("reseau")) t.add("reseau");
        if (n.contains("pilote") || n.contains("astrogateur") || n.contains("capteurs")) t.add("passerelle");
        return t;
    }
}
