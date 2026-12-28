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

    /** Silhouette de face, à l'échelle u ; {@code vise} : partie entourée. */
    public static void drawBody(GuiGraphics g, float x, float y, float u, JsonArray parts, int vise, long time) {
        float trait = Math.max(.5f, u * .07f);
        for (int i = 0; i < R.length && i < parts.size(); i++) {
            JsonObject p = parts.get(i).getAsJsonObject(); float[] r = R[i];
            double f = p.get("hp").getAsDouble() / p.get("max").getAsDouble(); int c = color(f);
            float X = x + r[0] * u, Y = y + r[1] * u, w = r[2] * u, h = r[3] * u, a = r[4] * u;
            if (b(p, "bleed") && time / 8 % 2 == 0 || b(p, "soin") && time / 10 % 2 == 0) Gfx.glow(g, X, Y, w, h, a, b(p, "bleed") ? 0x60FF2038 : 0x5043D9A8, u * .6f);
            Gfx.roundRect(g, X, Y, w, h, a, Gfx.mix(c, 0xFFFFFFFF, .12f), Gfx.mix(c, 0xFF05090C, .38f));
            Gfx.roundStroke(g, X, Y, w, h, a, trait, vise == i ? 0xFFFFFFFF : 0x9005090C);
            if (b(p, "fracture")) {   // trait brisé, ou attelle
                float cx = X + w / 2, cy = Y + h / 2, k = Math.min(w, h) * .55f;
                if (b(p, "splint")) for (int d = -1; d < 2; d += 2) Gfx.line(g, cx + d * w * .62f, Y + h * .12f, cx + d * w * .62f, Y + h * .88f, trait * 1.8f, 0xFFD9C9A0, 0xFFD9C9A0);
                else { Gfx.line(g, cx - k, cy - k * .7f, cx + k * .2f, cy, trait * 1.7f, 0xFFFFFFFF, 0xFFFFFFFF); Gfx.line(g, cx + k * .2f, cy, cx - k * .2f, cy + k * .2f, trait * 1.7f, 0xFFFFFFFF, 0xFFFFFFFF); Gfx.line(g, cx - k * .2f, cy + k * .2f, cx + k, cy + k * .9f, trait * 1.7f, 0xFFFFFFFF, 0xFFFFFFFF); }
            }
        }
    }
    private static boolean b(JsonObject o, String k) { return o.has(k) && o.get(k).getAsBoolean(); }

    /** Partie survolée, ou −1. */
    public static int hit(float x, float y, float u, double mx, double my) {
        for (int i = 0; i < R.length; i++) { float[] r = R[i]; if (mx >= x + (r[0] - .2f) * u && mx < x + (r[0] + r[2] + .2f) * u && my >= y + r[1] * u && my < y + (r[1] + r[3] + .3f) * u) return i; }
        return -1;
    }
}
