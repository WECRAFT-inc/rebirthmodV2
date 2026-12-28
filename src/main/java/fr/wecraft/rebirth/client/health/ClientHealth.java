package fr.wecraft.rebirth.client.health;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Corps reçus du serveur (le sien, et celui des blessés qu'on examine), la silhouette qui les montre, et la touche K qui ouvre la fiche. */
public final class ClientHealth {
    private ClientHealth() {}
    public static final KeyMapping BODY_KEY = new KeyMapping("key.rebirth.body", org.lwjgl.glfw.GLFW.GLFW_KEY_K, "key.categories.rebirth");
    static final Map<Integer, JsonObject> DATA = new HashMap<>();

    public static void update(int entity, String json) { DATA.put(entity, JsonParser.parseString(json).getAsJsonObject()); }
    public static JsonObject get(int entity) { return DATA.get(entity); }
    public static void clear() { DATA.clear(); }
    public static void tick() { Minecraft mc = Minecraft.getInstance(); while (BODY_KEY.consumeClick()) if (mc.player != null && mc.screen == null) ClientHealthHooks.openBody(mc.player.getId(), -1); }

    /** Couleur d'une partie selon sa vie restante. */
    public static int color(double f) { return f <= 0.001 ? 0xFF4A5258 : f > 0.75 ? 0xFF43D9A8 : f > 0.45 ? 0xFFE8D13A : f > 0.2 ? 0xFFF08A2E : 0xFFFF4A5E; }

    /** Hauteur de la silhouette, en unités ; sa largeur est de 8. */
    public static final float H = 17;
    /** Tête, torse, bras gauche, bras droit, jambe gauche, jambe droite (de face : le bras droit est à gauche de l'écran). x, y, largeur, hauteur, arrondi. */
    private static final float[][] R = {{2.7f, 0, 2.6f, 3.1f, 1.2f}, {2, 3.5f, 4, 6.1f, .9f}, {6.35f, 3.7f, 1.25f, 5.9f, .6f}, {.4f, 3.7f, 1.25f, 5.9f, .6f}, {4.1f, 10, 1.75f, 6.8f, .7f}, {2.15f, 10, 1.75f, 6.8f, .7f}};

    /** Contours à facettes de la tête, du torse, du bras et de la jambe gauches (à droite de l'écran) ; l'autre côté est leur miroir. */
    private static final float[][] TETE = {{3.5f, .3f}, {4.5f, .3f}, {4.95f, .75f}, {5.02f, 1.6f}, {4.85f, 2.4f}, {4.35f, 3.05f}, {3.65f, 3.05f}, {3.15f, 2.4f}, {2.98f, 1.6f}, {3.05f, .75f}},
            TORSE = {{3.5f, 3.35f}, {4.5f, 3.35f}, {4.75f, 3.8f}, {5.85f, 4.2f}, {6, 5.2f}, {5.65f, 6.9f}, {5.5f, 8.2f}, {5.8f, 9.6f}, {4, 10.35f}, {2.2f, 9.6f}, {2.5f, 8.2f}, {2.35f, 6.9f}, {2, 5.2f}, {2.15f, 4.2f}, {3.25f, 3.8f}},
            BRAS = {{6.15f, 4.25f}, {6.85f, 4.6f}, {7.2f, 5.5f}, {7.25f, 6.9f}, {7.6f, 8.7f}, {7.65f, 9.7f}, {7.3f, 10.4f}, {6.85f, 10.15f}, {6.7f, 8.9f}, {6.3f, 7.1f}, {6.2f, 5.6f}},
            JAMBE = {{4.15f, 10.55f}, {5.85f, 9.85f}, {6.05f, 11.6f}, {5.75f, 13.2f}, {5.75f, 14.6f}, {5.45f, 16.1f}, {6, 16.95f}, {4.6f, 16.95f}, {4.6f, 16}, {4.45f, 13.9f}, {4.2f, 12.3f}};
    private static float[][] miroir(float[][] p) { float[][] m = new float[p.length][]; for (int i = 0; i < p.length; i++) { float[] q = p[p.length - 1 - i]; m[i] = new float[]{8 - q[0], q[1]}; } return m; }
    private static final float[][][] FORMES = {TETE, TORSE, BRAS, miroir(BRAS), JAMBE, miroir(JAMBE)};

    /** Silhouette de face, à l'échelle u ; {@code vise} : partie entourée. */
    public static void drawBody(GuiGraphics g, float x, float y, float u, JsonArray parts, int vise, long time) {
        float trait = Math.max(.5f, u * .07f);
        for (int i = 0; i < R.length && i < parts.size(); i++) {
            JsonObject p = parts.get(i).getAsJsonObject(); float[] r = R[i];
            double f = p.get("hp").getAsDouble() / p.get("max").getAsDouble(); int c = color(f);
            float X = x + r[0] * u, Y = y + r[1] * u, w = r[2] * u, h = r[3] * u;
            if (b(p, "bleed") && time / 8 % 2 == 0 || b(p, "soin") && time / 10 % 2 == 0) Gfx.glow(g, X, Y, w, h, r[4] * u, b(p, "bleed") ? 0x60FF2038 : 0x5043D9A8, u * .6f);
            forme(g, FORMES[i], x, y, u, c, vise == i);
            if (b(p, "fracture")) {   // trait brisé, ou attelle
                float cx = X + w / 2, cy = Y + h / 2, k = Math.min(w, h) * .55f;
                if (b(p, "splint")) for (int d = -1; d < 2; d += 2) Gfx.line(g, cx + d * w * .62f, Y + h * .12f, cx + d * w * .62f, Y + h * .88f, trait * 1.8f * Gfx.scale() / 2, 0xFFD9C9A0, 0xFFD9C9A0);
                else { float e = trait * 1.7f * Gfx.scale() / 2; Gfx.line(g, cx - k, cy - k * .7f, cx + k * .2f, cy, e, 0xFFFFFFFF, 0xFFFFFFFF); Gfx.line(g, cx + k * .2f, cy, cx - k * .2f, cy + k * .2f, e, 0xFFFFFFFF, 0xFFFFFFFF); Gfx.line(g, cx - k * .2f, cy + k * .2f, cx + k, cy + k * .9f, e, 0xFFFFFFFF, 0xFFFFFFFF); }
            }
        }
    }
    private static boolean b(JsonObject o, String k) { return o.has(k) && o.get(k).getAsBoolean(); }
    /** Une partie : remplie d'un voile de sa couleur, qui s'éteint vers le bas, et cernée d'un trait net. */
    private static void forme(GuiGraphics g, float[][] p, float x, float y, float u, int c, boolean vise) {
        float s = Gfx.begin(g); int n = p.length; float[] xs = new float[n], ys = new float[n]; int[] cs = new int[n]; float a = 1e9f, b = -1e9f;
        for (float[] q : p) { a = Math.min(a, q[1]); b = Math.max(b, q[1]); }
        for (int i = 0; i < n; i++) { xs[i] = (x + p[i][0] * u) * s; ys[i] = (y + p[i][1] * u) * s; float t = (p[i][1] - a) / (b - a); cs[i] = Gfx.a(c, (vise ? .85f : .62f) - .38f * t); }
        Gfx.poly(g, xs, ys, cs);
        int l = vise ? 0xFFFFFFFF : Gfx.mix(c, 0xFFFFFFFF, .12f); Gfx.strokePx(g, xs, ys, true, Math.max(1, u * s * (vise ? .13f : .085f)), l, l);
        Gfx.end(g);
    }

    /** Partie survolée, ou −1. */
    public static int hit(float x, float y, float u, double mx, double my) {
        for (int i = 0; i < R.length; i++) { float[] r = R[i]; if (mx >= x + (r[0] - .2f) * u && mx < x + (r[0] + r[2] + .2f) * u && my >= y + r[1] * u && my < y + (r[1] + r[3] + .3f) * u) return i; }
        return -1;
    }
}
