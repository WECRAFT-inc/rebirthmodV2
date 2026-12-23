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

    /** Fenêtre : verre sombre arrondi, lueur cyan, filet fin, crochets. */
    public static void window(GuiGraphics g, float x, float y, float w, float h) {
        Gfx.glow(g, x, y, w, h, 7, 0x285FD6E6, 7);
        Gfx.roundRect(g, x, y, w, h, 7, 0x9C0D1820, 0xB4060B0F);
        Gfx.roundStroke(g, x, y, w, h, 7, Math.max(1f, Gfx.scale() * 0.4f), 0x805FD6E6);
        Gfx.line(g, x + 12, y + 1.2f, x + w - 12, y + 1.2f, Math.max(1f, Gfx.scale() * 0.4f), 0x00FFFFFF, 0x40FFFFFF);
        brackets(g, x - 3, y - 3, w + 6, h + 6, 10, CY);
    }

    /** Petit titre en capitales (police vectorielle grasse, lettres espacées). */
    public static void title(GuiGraphics g, Font f, String s, int x, int y, int c) { Gfx.spaced(g, f, s, x, y, c, 1.2f, true); }

    public static int titleWidth(Font f, String s) { return Math.round(Gfx.spacedWidth(f, s, 1.2f, true)); }

    /** Bouton de verre arrondi, filet fin, lueur cyan au survol. */
    public static void button(GuiGraphics g, Font f, int x, int y, int w, int h, String label, boolean hover, boolean active, boolean centered) {
        boolean on = hover && active;
        float px = Math.max(1f, Gfx.scale() * 0.4f);
        if (on) Gfx.glow(g, x, y, w, h, 4, 0x405FD6E6, 4);
        Gfx.roundRect(g, x, y, w, h, 4, on ? 0xB0173A45 : 0x70141F27, on ? 0xB00C252D : 0x780A1218);
        Gfx.roundStroke(g, x, y, w, h, 4, px, !active ? LINE_DIM : on ? CY : LINE);
        int col = !active ? 0xFF5E707A : on ? 0xFFFFFFFF : TXT;
        float tw = Gfx.width(f, label, false);
        Gfx.text(g, f, label, centered ? x + (w - tw) / 2f : x + 8, y + (h - 9) / 2f + 0.5f, col, false);
    }

    /** Case d'inventaire : verre arrondi, filet fin. */
    public static void cell(GuiGraphics g, float x, float y, float sz, boolean strong) {
        float px = Math.max(1f, Gfx.scale() * 0.4f);
        if (strong) Gfx.glow(g, x, y, sz, sz, 3, 0x305FD6E6, 3);
        Gfx.roundRect(g, x, y, sz, sz, 3, 0x50182630, 0x600A1218);
        Gfx.roundStroke(g, x, y, sz, sz, 3, px, strong ? CY : 0x609FC0CC);
    }
}
