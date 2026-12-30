package fr.wecraft.rebirth.chip;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Données de puce poussées par l'ordinateur de bord avec la liste d'accès : déroulé de session (phases et quarts),
 * canaux d'information, mobilisations, fiches du personnel, pièces nommées, alarmes. Même code côté client.
 */
public final class ChipData {
    private ChipData() {}

    private static volatile JsonObject data = new JsonObject();

    private static volatile String modelJson = "{}";
    private static volatile int modelVersion;

    public static void update(JsonObject chip) {
        data = chip == null ? new JsonObject() : chip;
        JsonObject m = new JsonObject();
        m.add("rooms", arr(data, "rooms"));
        JsonObject mod = obj(data, "model");
        m.add("model", mod == null ? new JsonObject() : mod);
        String js = m.toString();
        if (!js.equals(modelJson)) { modelJson = js; modelVersion++; }
    }
    /** Modèle 3D du vaisseau et liste des pièces (envoyés à part, seulement quand ils changent). */
    public static String modelJson() { return modelJson; }
    public static int modelVersion() { return modelVersion; }
    public static JsonObject get() { return data; }

    public static JsonObject person(String id) {
        JsonObject ppl = obj(data, "people");
        return ppl != null && ppl.has(id) && ppl.get(id).isJsonObject() ? ppl.getAsJsonObject(id) : null;
    }

    public static JsonObject obj(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : null; }
    public static JsonArray arr(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray(); }
    public static String str(JsonObject o, String k, String d) { return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : d; }
    public static boolean bool(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean(); }

    /* ------------------------------------------------------------ phases */
    public static final String[] KEYS = {"briefing", "jour", "releve", "nuit", "rapport", "hors"};
    public static final String[] NAMES = {"Briefing", "Quart de jour", "Relève", "Quart de nuit", "Rapport", "Hors session"};
    public static final int[] COLORS = {0xFFD9A0, 0xF2F6FF, 0xFFC27A, 0x4A6CFF, 0xFFB070, 0x9FB3C8};

    public record Phase(String key, String name, int color, int left, double minute, boolean forced, int[] day, int[] night, int cycle) {}

    public static int idx(String key) { for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i; return 5; }

    static int hm(String t) {
        try { String[] p = t.split(":"); return Integer.parseInt(p[0].trim()) * 60 + Integer.parseInt(p[1].trim()); } catch (Exception e) { return 0; }
    }

    /** Déroulé d'une séance, réglé dans la console ; par défaut, de 21 h à 23 h 30. */
    private static JsonArray slots(JsonObject sched) {
        JsonArray slots = arr(sched, "slots");
        if (!slots.isEmpty()) return slots;
        slots = new JsonArray();
        String[][] def = {{"briefing", "21:00"}, {"jour", "21:10"}, {"releve", "22:05"}, {"nuit", "22:15"}, {"rapport", "23:20"}, {"hors", "23:30"}};
        for (String[] d : def) { JsonArray a = new JsonArray(); a.add(d[0]); a.add(d[1]); slots.add(a); }
        return slots;
    }

    /** Part de la séance déjà écoulée, de la première phase à la fin (0 à 1). */
    public static float avancement(JsonObject sched, double minute) {
        JsonArray s = slots(sched);
        int a = hm(s.get(0).getAsJsonArray().get(1).getAsString()), b = hm(s.get(s.size() - 1).getAsJsonArray().get(1).getAsString());
        return b <= a ? 0 : (float) Math.max(0, Math.min(1, (minute - a) / (b - a)));
    }

    /** Même calcul que phaseNow() du site. */
    public static Phase phase(JsonObject sched, long epochMs) {
        String tz = str(sched, "tz", "Europe/Paris");
        ZonedDateTime z;
        try { z = Instant.ofEpochMilli(epochMs).atZone(ZoneId.of(tz)); } catch (Exception e) { z = Instant.ofEpochMilli(epochMs).atZone(ZoneId.of("Europe/Paris")); }
        double m = z.getHour() * 60 + z.getMinute() + z.getSecond() / 60.0;
        JsonArray slots = slots(sched);
        int n = slots.size();
        String[] k = new String[n]; int[] t = new int[n];
        for (int i = 0; i < n; i++) { JsonArray a = slots.get(i).getAsJsonArray(); k[i] = a.get(0).getAsString(); t[i] = hm(a.get(1).getAsString()); }
        String cur = "hors"; double start = t[n - 1] - 1440, end = t[0];
        for (int i = 0; i < n; i++) {
            int e = i + 1 < n ? t[i + 1] : t[0] + 1440;
            if (m >= t[i] && m < e) { cur = k[i]; start = t[i]; end = e; }
        }
        String force = sched != null && sched.has("force") && sched.get("force").isJsonPrimitive() ? sched.get("force").getAsString() : null;
        String key = force != null && idx(force) >= 0 && java.util.Arrays.asList(KEYS).contains(force) ? force : cur;
        int[] day = null, night = null;
        for (int i = 0; i < n; i++) {
            int e = i + 1 < n ? t[i + 1] : t[i];
            if (k[i].equals("jour")) day = new int[]{t[i], e};
            if (k[i].equals("nuit")) night = new int[]{t[i], e};
        }
        int cyc = sched != null && sched.has("cycle") && sched.get("cycle").isJsonPrimitive() ? sched.get("cycle").getAsInt() : 30;
        int i = idx(key);
        return new Phase(key, NAMES[i], COLORS[i], (int) Math.max(0, Math.round(end - m)), m, force != null, day, night, cyc <= 0 ? 30 : cyc);
    }

    public static Phase phaseNow() { return phase(obj(data, "sched"), System.currentTimeMillis()); }

    /** Alerte générale en cours, ou null. */
    public static String alarmShip() { JsonObject al = obj(data, "alarms"); return al != null && al.has("ship") && al.get("ship").isJsonPrimitive() ? al.get("ship").getAsString() : null; }
    /** Alerte en cours pour une pièce : niveau de l'alerte générale, sinon de la pièce (null = aucune). */
    public static String alarmFor(String roomId) {
        JsonObject al = obj(data, "alarms");
        if (al == null) return null;
        if (al.has("ship") && al.get("ship").isJsonPrimitive()) return al.get("ship").getAsString();
        JsonObject rooms = obj(al, "rooms");
        if (roomId != null && rooms != null && rooms.has(roomId)) { JsonElement e = rooms.get(roomId); return e.isJsonPrimitive() ? e.getAsString() : "4"; }
        return null;
    }
}
