package fr.wecraft.rebirth.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.chip.ChipData;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Lumière du bord vue par ce joueur. Le serveur dit seulement dans quel régime il se trouve (chip/ShipLights) ; ici, la table de
 * lumière du jeu est teintée et modulée : toutes les sources proches suivent, celles de Minecraft comprises, sans recalculer un bloc.
 */
public final class Lueurs {
    private Lueurs() {}

    private static String regime = "";
    private static int modules; private static boolean usure;
    private static long finAt;
    /** Alerte de la base où l'on se trouve (0 à 2), ou -1 ailleurs. */
    private static int base = -1;
    /** Teinte et intensité affichées, qui rejoignent en douceur celles du régime. */
    private static float r = 1, v = 1, b = 1, i = 1;
    private static long avant;
    /** Creux bref d'un réacteur mal en point. */
    private static long creuxAt, creuxFin;

    public static void on(JsonObject o) {
        regime = ChipData.str(o, "r", ""); modules = o.has("m") ? o.get("m").getAsInt() : 0; usure = o.has("u"); base = o.has("b") ? o.get("b").getAsInt() : -1;
        finAt = o.has("t") ? Util.getMillis() + o.get("t").getAsInt() * 1000L : 0;
    }
    public static void clear() { base = -1; regime = ""; usure = false; r = v = b = i = 1; }
    /** Alerte à montrer : celle de la base quand on y est, sinon celle du vaisseau. */
    public static String alerte() { return base < 0 ? ClientBridge.alert : base > 1 ? "rouge" : base > 0 ? "jaune" : "verte"; }
    public static String regime() { return regime; }

    /** Couleur de l'air ambiant et force de la teinte. */
    private static int couleur(String k) {
        return switch (k) {
            case "a1", "a2", "z1", "z2" -> 0xFFD23A; case "a3", "z3" -> 0xFF8A2A; case "a4", "a5", "z4", "z5" -> 0xFF3A30;
            case "feu" -> 0xFF6A2A; case "azote" -> 0xA8F0FF; case "fuite", "vide" -> 0x5A86FF; case "secours" -> 0xFF4A38;
            case "atlas" -> 0xF02A58; case "manuel" -> 0x9FB2C8; case "briefing", "releve" -> 0xFFCB8C; case "rapport" -> 0xFFBE86; case "nuit" -> 0x7F98FF; default -> 0xFFFFFF;
        };
    }
    private static float force(String k) {
        return switch (k) {
            case "a1" -> .22f; case "a2", "z1", "z2" -> .3f; case "a3", "z3" -> .45f; case "a4", "z4" -> .58f; case "a5", "z5" -> .68f;
            case "feu" -> .5f; case "azote" -> .4f; case "fuite", "vide" -> .5f; case "secours" -> .5f; case "atlas" -> .55f; case "manuel" -> .35f;
            case "nuit" -> .3f; case "briefing", "releve", "rapport" -> .2f; default -> 0;
        };
    }
    private static float fond(String k) { return switch (k) { case "secours" -> .82f; case "manuel" -> .66f; case "atlas" -> .95f - .06f * modules; default -> 1; }; }

    /** Profondeur du battement, 0 (plein) à 1 (noir), à l'instant {@code t} en secondes. */
    private static float battement(String k, double t) {
        return switch (k) {
            case "a1" -> .10f * onde(t, 5); case "a2" -> .20f * onde(t, 3.4); case "a3" -> .34f * onde(t, 2.4); case "a4" -> .48f * onde(t, 1.6);
            case "a5" -> .62f * coups(t, 1.8, .42);                     // deux éclats, un silence
            case "secours" -> .10f * onde(t, 6);
            case "atlas" -> .45f * coups(t, coeur(), .3) + (bruit(t * 5) > .86 ? .25f : 0);
            default -> 0;
        };
    }
    private static float onde(double t, double p) { return (float) (.5 - .5 * Math.cos(t / p * Mth.TWO_PI)); }
    /** Fond sombre percé de deux coups par période (le second après {@code e} seconde) : cœur ou alarme. */
    private static float coups(double t, double p, double e) { double q = t % p; return 1 - (float) Math.min(1, Math.exp(-Math.pow((q - .16) / .11, 2)) + .75 * Math.exp(-Math.pow((q - .16 - e) / .11, 2))); }
    /** Le cœur de l'ordinateur : il s'emballe hors de contrôle, puis suit celui qu'on entend pendant l'extinction. */
    private static double coeur() { if (finAt == 0) return 1.5; double s = (finAt - Util.getMillis()) / 1000.0; return s > 90 ? 2 : s > 30 ? 1.6 : 1.2; }
    private static double bruit(double x) { double n = Math.sin(Math.floor(x) * 127.1) * 43758.5453; return n - Math.floor(n); }

    private static int niveau() {
        int n = RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.LUEURS.get() : 2;
        return Minecraft.getInstance().options.hideLightningFlash().get() ? Math.min(n, 1) : n;
    }

    /** Applique la lumière du bord à la table de lumière (16 niveaux de blocs × 16 niveaux de ciel), juste avant son envoi. */
    public static void appliquer(NativeImage px) {
        long ms = Util.getMillis(); float dt = Math.min(.5f, (ms - avant) / 1000f); avant = ms;
        int n = niveau(); String k = n == 0 && !regime.startsWith("a") && !regime.equals("secours") && !regime.equals("atlas") ? "" : regime;
        float f = force(k) * (n == 0 ? .5f : 1); int c = couleur(k); float a = Math.min(1, dt * 3.2f);
        r += (Mth.lerp(f, 1, (c >> 16 & 255) / 255f) - r) * a; v += (Mth.lerp(f, 1, (c >> 8 & 255) / 255f) - v) * a; b += (Mth.lerp(f, 1, (c & 255) / 255f) - b) * a; i += (fond(k) - i) * a;
        float bat = battement(k, ms / 1000.0) * (n == 2 ? 1 : n == 1 ? .35f : 0);
        if (usure && n == 2) {
            if (ms > creuxAt) { creuxFin = creuxAt == 0 ? 0 : ms + 130; creuxAt = ms + 6000 + (long) (Math.random() * 16000); }
            if (ms < creuxFin) bat = Math.max(bat, .45f);
        }
        float m = i * (1 - bat); float kr = r * m, kv = v * m, kb = b * m;
        if (kr > .995f && kv > .995f && kb > .995f) return;
        for (int y = 0; y < 16; y++) for (int x = 1; x < 16; x++) {
            float w = x * x / (float) (x * x + y * y);   // part de la lumière qui vient des lampes, le reste vient du ciel
            int q = px.getPixelRGBA(x, y);
            int R = (int) ((q & 255) * Mth.lerp(w, 1, kr)), G = (int) ((q >> 8 & 255) * Mth.lerp(w, 1, kv)), B = (int) ((q >> 16 & 255) * Mth.lerp(w, 1, kb));
            px.setPixelRGBA(x, y, q & 0xFF000000 | B << 16 | G << 8 | R);
        }
    }

    /** Auto-test : aucune variation au repos, et jamais plus de trois éclats par seconde. */
    public static String autoTest() {
        for (String k : new String[]{"", "jour", "nuit", "feu", "vide"}) if (battement(k, 3.3) != 0) return "« " + k + " » varie";
        for (String k : new String[]{"a1", "a2", "a3", "a4", "a5", "secours"}) {
            int eclats = 0; float p2 = battement(k, 0), p1 = battement(k, .02);
            for (int j = 2; j < 500; j++) { float q = battement(k, j * .02); if (q < 0 || q > .7f) return k + " trop profond"; if (p1 < p2 && p1 <= q && p2 > 0) eclats++; p2 = p1; p1 = q; }
            if (eclats > 30) return k + " : " + eclats + " éclats en dix secondes";
        }
        return null;
    }
}
