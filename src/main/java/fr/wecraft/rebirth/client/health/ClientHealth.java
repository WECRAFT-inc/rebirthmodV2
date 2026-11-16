package fr.wecraft.rebirth.client.health;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.gui.GuiGraphics;

/** Fiches médicales reçues du serveur (la sienne, et celles des patients examinés). */
public final class ClientHealth {
    private ClientHealth() {}
    static final Map<Integer, JsonObject> DATA = new HashMap<>();

    public static void update(int entity, String json) { DATA.put(entity, JsonParser.parseString(json).getAsJsonObject()); }
    public static JsonObject get(int entity) { return DATA.get(entity); }
    public static void clear() { DATA.clear(); }

    /** Couleur d'une partie selon sa vie restante. */
    public static int color(double f) {
        if (f <= 0.001) return 0xFF30363A;
        if (f > 0.75) return 0xFF43D9A8;
        if (f > 0.45) return 0xFFE8D13A;
        if (f > 0.2) return 0xFFF08A2E;
        return 0xFFFF4A5E;
    }

    /** Rectangles de la silhouette (unités de 1/8 de la largeur), dans l'ordre des parties : tête, torse, bras G, bras D, jambe G, jambe D. */
    public static final int[][] RECTS = {{2, 0, 4, 4}, {2, 4, 4, 6}, {6, 4, 2, 6}, {0, 4, 2, 6}, {4, 10, 2, 6}, {2, 10, 2, 6}};

    /** Silhouette de face : le bras droit du patient est à gauche à l'écran. */
    public static void drawBody(GuiGraphics g, int x, int y, int u, JsonArray parts, int hover, long time) {
        for (int i = 0; i < RECTS.length && i < parts.size(); i++) {
            int[] r = RECTS[i];
            JsonObject p = parts.get(i).getAsJsonObject();
            double f = p.get("hp").getAsDouble() / p.get("max").getAsDouble();
            int x0 = x + r[0] * u, y0 = y + r[1] * u, x1 = x0 + r[2] * u - 1, y1 = y0 + r[3] * u - 1;
            int c = color(f);
            g.fill(x0, y0, x1, y1, 0xFF0A1418);
            int h = (int) Math.round((y1 - y0) * Math.max(0, Math.min(1, f)));
            g.fill(x0, y1 - h, x1, y1, c);
            g.fill(x0, y0, x1, y1 - h, (c & 0x00FFFFFF) | 0x40000000);
            int edge = hover == i ? 0xFFFFFFFF : 0xFF22505E;
            g.fill(x0, y0, x1, y0 + 1, edge); g.fill(x0, y1 - 1, x1, y1, edge); g.fill(x0, y0, x0 + 1, y1, edge); g.fill(x1 - 1, y0, x1, y1, edge);
            if (p.get("fracture").getAsBoolean()) {
                int col = p.get("splint").getAsBoolean() ? 0xFFB8C4CA : 0xFFFFFFFF;
                for (int k = 0; k < Math.min(x1 - x0, y1 - y0) - 2; k++) g.fill(x0 + 1 + k, y0 + (y1 - y0) / 2 - (x1 - x0) / 2 + k, x0 + 2 + k, y0 + (y1 - y0) / 2 - (x1 - x0) / 2 + k + 1, col);
                if (p.get("splint").getAsBoolean()) { g.fill(x0 - 1, y0 + 1, x0, y1 - 1, 0xFF9C7A4A); g.fill(x1, y0 + 1, x1 + 1, y1 - 1, 0xFF9C7A4A); }
            }
            int bl = p.get("bleed").getAsInt();
            if (bl > 0 && (time / 8) % 2 == 0) {
                for (int k = 0; k < bl; k++) { int dx = x0 + 1 + k * 3, dy = y1 - 3; g.fill(dx, dy, dx + 2, dy + 2, 0xFFD0152B); }
            }
        }
    }

    /** Partie survolée, ou -1. */
    public static int hit(int x, int y, int u, double mx, double my) {
        for (int i = 0; i < RECTS.length; i++) {
            int[] r = RECTS[i];
            if (mx >= x + r[0] * u && mx < x + (r[0] + r[2]) * u && my >= y + r[1] * u && my < y + (r[1] + r[3]) * u) return i;
        }
        return -1;
    }
}
