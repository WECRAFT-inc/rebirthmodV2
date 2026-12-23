package fr.wecraft.rebirth.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Style commun des écrans de bord (refonte du 23/12) : verre sombre translucide, filets fins tracés au pixel réel,
 * coins coupés, crochets cyan, lueur au survol.
 */
public final class Hud {
    private Hud() {}

    public static final int GLASS = 0xA8060B10, GLASS_HI = 0xB80A141B, CY = 0xFF5FD6E6, CY_SOFT = 0x805FD6E6, LINE = 0xA0B6CCD6,
            LINE_DIM = 0x50B6CCD6, TXT = 0xFFE6EEF2, MU = 0xFF8EA3AD;

    static float scale() { return (float) Minecraft.getInstance().getWindow().getGuiScale(); }

    /** Épaisseur d'un filet en pixels réels. */
    static int hair() { return Math.max(1, Math.round(scale() / 2.5f)); }

    /** Rectangle en pixels réels (coordonnées d'interface fractionnaires admises). */
    public static void fillF(GuiGraphics g, float x0, float y0, float x1, float y1, int c) {
        float s = scale();
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        g.fill(Math.round(x0 * s), Math.round(y0 * s), Math.round(x1 * s), Math.round(y1 * s), c);
        g.pose().popPose();
    }

    /** Contour fin à coins coupés (k = coupe en px d'interface). */
    public static void frame(GuiGraphics g, float x, float y, float w, float h, float k, int c) {
        float s = scale();
        int t = hair();
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round(w * s), H = Math.round(h * s), K = Math.round(k * s);
        g.fill(X + K, Y, X + W - K, Y + t, c);
        g.fill(X + K, Y + H - t, X + W - K, Y + H, c);
        g.fill(X, Y + K, X + t, Y + H - K, c);
        g.fill(X + W - t, Y + K, X + W, Y + H - K, c);
        for (int i = 0; i < K; i++) {   // diagonales des coins
            g.fill(X + K - i - t, Y + i, X + K - i, Y + i + t, c);
            g.fill(X + W - K + i, Y + i, X + W - K + i + t, Y + i + t, c);
            g.fill(X + K - i - t, Y + H - i - t, X + K - i, Y + H - i, c);
            g.fill(X + W - K + i, Y + H - i - t, X + W - K + i + t, Y + H - i, c);
        }
        g.pose().popPose();
    }

    /** Fond à coins coupés. */
    public static void plate(GuiGraphics g, float x, float y, float w, float h, float k, int top, int bottom) {
        float s = scale();
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round(w * s), H = Math.round(h * s), K = Math.round(k * s);
        g.fillGradient(X, Y + K, X + W, Y + H - K, top, bottom);
        for (int i = 0; i < K; i++) {
            g.fill(X + K - i, Y + i, X + W - K + i, Y + i + 1, top);
            g.fill(X + K - i, Y + H - i - 1, X + W - K + i, Y + H - i, bottom);
        }
        g.pose().popPose();
    }

    /** Crochets fins aux quatre coins. */
    public static void brackets(GuiGraphics g, float x, float y, float w, float h, float l, int c) {
        float t = hair() / scale();
        fillF(g, x, y, x + l, y + t, c); fillF(g, x, y, x + t, y + l, c);
        fillF(g, x + w - l, y, x + w, y + t, c); fillF(g, x + w - t, y, x + w, y + l, c);
        fillF(g, x, y + h - t, x + l, y + h, c); fillF(g, x, y + h - l, x + t, y + h, c);
        fillF(g, x + w - l, y + h - t, x + w, y + h, c); fillF(g, x + w - t, y + h - l, x + w, y + h, c);
    }

    /** Filet horizontal qui s'éteint aux deux bouts. */
    public static void rule(GuiGraphics g, float x0, float x1, float y, int c) {
        float t = hair() / scale(), m = (x0 + x1) / 2, q = (x1 - x0) * 0.25f;
        int clear = c & 0x00FFFFFF;
        float s = scale();
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        int Y = Math.round(y * s), T = Math.max(1, Math.round(t * s));
        hgrad(g, Math.round(x0 * s), Y, Math.round((x0 + q) * s), Y + T, clear, c);
        g.fill(Math.round((x0 + q) * s), Y, Math.round((x1 - q) * s), Y + T, c);
        hgrad(g, Math.round((x1 - q) * s), Y, Math.round(x1 * s), Y + T, c, clear);
        g.pose().popPose();
    }

    static void hgrad(GuiGraphics g, int x0, int y0, int x1, int y1, int a, int b) {
        int n = Math.max(1, x1 - x0);
        for (int i = 0; i < n; i += 2) {
            float f = i / (float) n;
            int al = (int) (((a >>> 24) & 255) * (1 - f) + ((b >>> 24) & 255) * f);
            g.fill(x0 + i, y0, Math.min(x1, x0 + i + 2), y1, (al << 24) | (b & 0x00FFFFFF));
        }
    }

    /** Fenêtre : verre sombre, filet discret, crochets cyan. */
    public static void window(GuiGraphics g, float x, float y, float w, float h) {
        plate(g, x, y, w, h, 4, 0xC00A1319, 0xC8050A0E);
        frame(g, x, y, w, h, 4, 0x305FD6E6);
        brackets(g, x - 3, y - 3, w + 6, h + 6, 10, CY);
    }

    /** Petit titre en capitales, lettres espacées. */
    public static void title(GuiGraphics g, Font f, String s, int x, int y, int c) {
        int cx = x;
        for (char ch : s.toCharArray()) { String t = String.valueOf(ch); g.drawString(f, t, cx, y, c, false); cx += f.width(t) + 1; }
    }

    public static int titleWidth(Font f, String s) { int w = 0; for (char ch : s.toCharArray()) w += f.width(String.valueOf(ch)) + 1; return w - 1; }

    /** Bouton de verre : coins coupés, filet fin, lueur cyan au survol. */
    public static void button(GuiGraphics g, Font f, int x, int y, int w, int h, String label, boolean hover, boolean active, boolean centered) {
        boolean on = hover && active;
        plate(g, x, y, w, h, 3, on ? 0xC0163640 : 0x90101A21, on ? 0xC00D252D : 0x900A1218);
        frame(g, x, y, w, h, 3, !active ? LINE_DIM : on ? CY : LINE);
        if (on) { frame(g, x - 1, y - 1, w + 2, h + 2, 3.5f, 0x305FD6E6); fillF(g, x + 3, y + h - 1.4f, x + w - 3, y + h - 0.6f, 0x705FD6E6); }
        int col = !active ? 0xFF5E707A : on ? 0xFFFFFFFF : TXT;
        int tx = centered ? x + (w - f.width(label)) / 2 : x + 7;
        g.drawString(f, label, tx, y + (h - 8) / 2, col, false);
    }

    /** Case d'inventaire : verre, coins coupés, filet fin. */
    public static void cell(GuiGraphics g, float x, float y, float sz, boolean strong) {
        plate(g, x, y, sz, sz, 2, 0x70142029, 0x700A1218);
        frame(g, x, y, sz, sz, 2, strong ? CY : 0x60B6CCD6);
    }
}
