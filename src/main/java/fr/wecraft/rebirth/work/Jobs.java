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
 * Les métiers et qui les occupe, dans deux fichiers que seul le staff modifie (relire : {@code /rebirth metiers recharger}).
 * <ul>
 *   <li>{@code config/rebirth/metiers.json} : la liste des métiers. Pour chacun : nom, catégorie, service, quart, lieu, description, tâches, et les permissions
 *       (niveau d'accès de 0 à 7, étiquettes de porte, chef de service). Sans description ni tâches, la fiche de poste fournie avec le mod sert.</li>
 *   <li>{@code config/rebirth/attributions.json} : pseudo Minecraft → métier. Le joueur le consulte dans sa fiche de poste, il ne le choisit pas.</li>
 * </ul>
 */
public final class Jobs {
    private Jobs() {}

    public record Job(String name, String category, String service, int places, String shift, String place, String description, List<String> tasks, int level, List<String> tags, boolean chief) {}

    /** Pseudo (en minuscules) → nom du métier. */
    private static final java.util.Map<String, String> ATTRIBUTIONS = new java.util.concurrent.ConcurrentHashMap<>();
    private static JsonObject fiches;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final List<Job> JOBS = new ArrayList<>();

    public static Path file() { return FMLPaths.CONFIGDIR.get().resolve("rebirth").resolve("metiers.json"); }
    public static Path attributions() { return FMLPaths.CONFIGDIR.get().resolve("rebirth").resolve("attributions.json"); }

    /** Métier attribué à ce pseudo, ou null. */
    public static String assigned(String pseudo) { all(); return ATTRIBUTIONS.get(pseudo.toLowerCase(Locale.ROOT)); }
    public static int assignedCount() { return ATTRIBUTIONS.size(); }
    /** Attribue un métier (vide : le retire) et l'écrit dans le fichier. */
    public static synchronized void assign(String pseudo, String job) throws java.io.IOException {
        JsonObject root = Files.isRegularFile(attributions()) ? JsonParser.parseString(Files.readString(attributions(), StandardCharsets.UTF_8)).getAsJsonObject() : vide(), a = root.getAsJsonObject("attributions");
        for (String k : new ArrayList<>(a.keySet())) if (k.equalsIgnoreCase(pseudo)) a.remove(k);
        if (job.isEmpty()) ATTRIBUTIONS.remove(pseudo.toLowerCase(Locale.ROOT)); else { a.addProperty(pseudo, job); ATTRIBUTIONS.put(pseudo.toLowerCase(Locale.ROOT), job); }
        Files.writeString(attributions(), GSON.toJson(root), StandardCharsets.UTF_8);
    }
    private static JsonObject vide() {
        JsonObject o = new JsonObject(); o.addProperty("_aide", "Qui fait quoi à bord. Une ligne par joueur : \"PseudoMinecraft\": \"Nom du métier\", tel qu'il est écrit dans metiers.json. Après modification : /rebirth metiers recharger. On peut aussi écrire ce fichier en jeu : /rebirth metiers attribuer <pseudo> <métier>.");
        o.add("attributions", new JsonObject()); return o;
    }
    private static String chargerAttributions() {
        try {
            if (!Files.isRegularFile(attributions())) { Files.createDirectories(attributions().getParent()); Files.writeString(attributions(), GSON.toJson(vide()), StandardCharsets.UTF_8); }
            JsonObject a = JsonParser.parseString(Files.readString(attributions(), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("attributions");
            List<String> inconnus = new ArrayList<>(); ATTRIBUTIONS.clear();
            for (var e : a.entrySet()) {
                String j = e.getValue().getAsString(); if (j.isBlank()) continue; Job x = byName(j);
                if (x == null) inconnus.add(e.getKey() + " (" + j + ")"); else ATTRIBUTIONS.put(e.getKey().toLowerCase(Locale.ROOT), x.name());
            }
            return ATTRIBUTIONS.size() + " joueur(s) avec un métier" + (inconnus.isEmpty() ? "" : ". Métier inconnu pour : " + String.join(", ", inconnus));
        } catch (Exception ex) { RebirthMod.LOGGER.error("Attributions illisibles ({}) : {}", attributions(), ex.toString()); return "attributions.json illisible (" + ex.getMessage() + "), attributions précédentes gardées"; }
    }
    /** Fiche fournie avec le mod pour ce métier. */
    private static JsonObject fiche(String nom) {
        if (fiches == null) try (var in = Jobs.class.getResourceAsStream("/data/rebirth/fiches.json")) { fiches = in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(); } catch (Exception e) { fiches = new JsonObject(); }
        String n = norm(nom); for (var e : fiches.entrySet()) if (norm(e.getKey()).equals(n)) return e.getValue().getAsJsonObject();
        return new JsonObject();
    }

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
            return out.size() + " métier(s) chargé(s), " + chargerAttributions() + ".";
        } catch (Exception ex) {
            RebirthMod.LOGGER.error("Fichier des métiers illisible ({}) : {}", f, ex.toString());
            if (JOBS.isEmpty()) for (JsonElement e : defaults().getAsJsonArray("metiers")) JOBS.add(parse(e.getAsJsonObject()));
            return "Fichier illisible (" + ex.getMessage() + ") : liste précédente gardée.";
        }
    }

    private static Job parse(JsonObject o) {
        JsonObject perm = o.has("permissions") ? o.getAsJsonObject("permissions") : new JsonObject(), f = fiche(str(o, "nom"));
        List<String> t = list(o, "taches");
        return new Job(str(o, "nom"), str(o, "categorie"), str(o, "service"), o.has("places") ? o.get("places").getAsInt() : 1, str(o, "quart"), str(o, "lieu").isEmpty() ? str(f, "lieu") : str(o, "lieu"),
                str(o, "description").isEmpty() ? str(f, "mission") : str(o, "description"), t.isEmpty() ? list(f, "taches") : t, perm.has("niveau") ? Math.max(0, Math.min(7, perm.get("niveau").getAsInt())) : 1, list(perm, "etiquettes"), perm.has("chef") && perm.get("chef").getAsBoolean());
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
                if (n.equals("capitaine")) { level = 7; chief = true; }
                else if (n.equals("second")) { level = 6; chief = true; }
                else if (n.startsWith("responsable rh")) { level = 5; chief = true; }
                else if (n.startsWith("commandant")) { level = 5; chief = true; }
                else if (n.startsWith("chef") || n.equals("medecin de bord") || n.equals("rsg")) { level = 5; chief = true; }
                else if (n.startsWith("officier")) level = 4;
                else if (cat.equals("Équipage") || cat.equals("Armée")) level = 3;
                else if (cat.equals("Travailleurs")) level = 2;
                else level = 1;
                JsonObject perm = new JsonObject();
                perm.addProperty("niveau", level);
                perm.add("etiquettes", tags(n));
                perm.addProperty("chef", chief);
                JsonObject o = new JsonObject();
                o.addProperty("nom", name); o.addProperty("categorie", cat); o.addProperty("service", svc);
                o.addProperty("places", places); o.addProperty("quart", shift);
                JsonObject fi = fiche(name); JsonArray ta = new JsonArray(); list(fi, "taches").forEach(ta::add);
                o.addProperty("lieu", str(fi, "lieu")); o.addProperty("description", desc.isEmpty() ? str(fi, "mission") : desc); o.add("taches", ta);
                o.add("permissions", perm);
                metiers.add(o);
            }
        } catch (Exception ex) {
            RebirthMod.LOGGER.warn("Liste des postes illisible : {}", ex.toString());
        }
        JsonObject root = new JsonObject();
        root.addProperty("_aide", "Les métiers du bord et leur fiche de poste. permissions.niveau : niveau d'accès (0 à 7) ; etiquettes : étiquettes de porte données ; chef : dirige son service. "
                + "Qui occupe quoi se règle dans attributions.json. Après modification : /rebirth metiers recharger.");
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
