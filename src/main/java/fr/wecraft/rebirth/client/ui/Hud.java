package fr.wecraft.rebirth.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Style commun des écrans de bord (refonte du 23/12) : fond nuit, crochets cyan aux coins, boutons cerclés. */
public final class Hud {
    private Hud() {}

    public static final int BG = 0xE6060C11, BG_SOFT = 0xC0060C11, CY = 0xFF5FD6E6, CY_SOFT = 0x805FD6E6, LINE = 0xFF9FB4BE,
            LINE_DIM = 0x669FB4BE, TXT = 0xFFE6EEF2, MU = 0xFF8EA3AD, HOVER = 0x2A5FD6E6;

    /** Crochets aux quatre coins (l = longueur des branches). */
    public static void brackets(GuiGraphics g, int x, int y, int w, int h, int l, int c) {
        g.fill(x, y, x + l, y + 1, c); g.fill(x, y, x + 1, y + l, c);
        g.fill(x + w - l, y, x + w, y + 1, c); g.fill(x + w - 1, y, x + w, y + l, c);
        g.fill(x, y + h - 1, x + l, y + h, c); g.fill(x, y + h - l, x + 1, y + h, c);
        g.fill(x + w - l, y + h - 1, x + w, y + h, c); g.fill(x + w - 1, y + h - l, x + w, y + h, c);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y + 1, x + 1, y + h - 1, c); g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
    }

    /** Fenêtre : fond nuit, crochets cyan décollés de 3 px. */
    public static void window(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BG);
        brackets(g, x - 3, y - 3, w + 6, h + 6, 10, CY);
    }

    /** Petit titre en capitales cyan, lettres espacées. */
    public static void title(GuiGraphics g, Font f, String s, int x, int y, int c) {
        int cx = x;
        for (char ch : s.toCharArray()) { String t = String.valueOf(ch); g.drawString(f, t, cx, y, c, false); cx += f.width(t) + 1; }
    }

    public static int titleWidth(Font f, String s) { int w = 0; for (char ch : s.toCharArray()) w += f.width(String.valueOf(ch)) + 1; return w - 1; }

    /** Bouton cerclé : contour clair, fond sombre, survol cyan. */
    public static void button(GuiGraphics g, Font f, int x, int y, int w, int h, String label, boolean hover, boolean active, boolean centered) {
        g.fill(x, y, x + w, y + h, hover && active ? 0xE0142A31 : 0xC0080F14);
        outline(g, x, y, w, h, !active ? LINE_DIM : hover ? CY : LINE);
        int col = !active ? 0xFF5E707A : hover ? 0xFFFFFFFF : TXT;
        int tx = centered ? x + (w - f.width(label)) / 2 : x + 6;
        g.drawString(f, label, tx, y + (h - 8) / 2, col, false);
    }
}
