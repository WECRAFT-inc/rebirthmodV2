package fr.wecraft.rebirth.client.chip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Charte de l'interface de puce : verre sombre teinté, filets cyan, équerres d'angle, petites capitales, pictogrammes
 * dessinés au pixel. Tout est dessiné ici (pas de boutons du jeu).
 */
public final class ChipUi {
    private ChipUi() {}

    public static final int GLASS = 0xD0071219, GLASS_HI = 0xE00B1D27, ROW = 0x40143440, ROW_HI = 0x6020505F,
            EDGE = 0xFF1E4450, CY = 0xFF5FE3F0, CY_DIM = 0xFF2B8A96, AMB = 0xFFF2B33D, RED = 0xFFFF4D4D, GREEN = 0xFF5CF28B,
            TXT = 0xFFE3F4F7, MUTED = 0xFF7FA1A9, FAINT = 0xFF4B6B73;

    static Font font() { return Minecraft.getInstance().font; }

    /** Panneau de verre avec filet, équerres d'angle et liseré d'accent à gauche. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
        g.fill(x, y, x + w, y + h, GLASS);
        g.fill(x, y, x + w, y + 1, (EDGE & 0xFFFFFF) | 0xC0000000);
        g.fill(x, y + h - 1, x + w, y + h, (EDGE & 0xFFFFFF) | 0x80000000);
        g.fill(x, y, x + 1, y + h, EDGE); g.fill(x + w - 1, y, x + w, y + h, (EDGE & 0xFFFFFF) | 0x80000000);
        int c = 5;
        g.fill(x - 1, y - 1, x + c, y, accent); g.fill(x - 1, y - 1, x, y + c, accent);
        g.fill(x + w - c, y - 1, x + w + 1, y, accent); g.fill(x + w, y - 1, x + w + 1, y + c, accent);
        g.fill(x - 1, y + h, x + c, y + h + 1, accent); g.fill(x - 1, y + h - c, x, y + h + 1, accent);
        g.fill(x + w - c, y + h, x + w + 1, y + h + 1, accent); g.fill(x + w, y + h - c, x + w + 1, y + h + 1, accent);
    }

    /** Titre en petites capitales espacées. */
    public static int caps(GuiGraphics g, String s, int x, int y, int color) {
        Font f = font();
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        int cx = 0;
        for (char ch : s.toUpperCase().toCharArray()) { String c = String.valueOf(ch); g.drawString(f, c, cx, 0, color, false); cx += f.width(c) + 1; }
        g.pose().popPose();
        return Math.round(cx * 0.75f);
    }

    public static void text(GuiGraphics g, String s, int x, int y, int color) { g.drawString(font(), s, x, y, color, false); }

    public static void small(GuiGraphics g, String s, int x, int y, int color) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font(), s, 0, 0, color, false);
        g.pose().popPose();
    }

    public static int smallWidth(String s) { return Math.round(font().width(s) * 0.75f); }

    public static String trim(String s, int w) {
        Font f = font();
        if (f.width(s) <= w) return s;
        while (s.length() > 1 && f.width(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    public static List<FormattedCharSequence> wrap(String s, int w) { return font().split(Component.literal(s), w); }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        g.fill(x, y, x + w, y + h, 0x60000000);
        int fw = Math.round(w * Math.max(0, Math.min(1, frac)));
        g.fill(x, y, x + fw, y + h, color);
        for (int k = x + 4; k < x + w; k += 4) g.fill(k, y, k + 1, y + h, 0x30000000);
    }

    /** Bouton de l'interface : renvoie vrai si la souris est dessus. */
    public static boolean button(GuiGraphics g, int x, int y, int w, int h, String label, int color, int mx, int my, boolean enabled) {
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        int c = enabled ? color : FAINT;
        g.fill(x, y, x + w, y + h, hover ? (c & 0xFFFFFF) | 0x50000000 : (c & 0xFFFFFF) | 0x1C000000);
        g.fill(x, y, x + w, y + 1, (c & 0xFFFFFF) | (hover ? 0xFF000000 : 0x90000000));
        g.fill(x, y + h - 1, x + w, y + h, (c & 0xFFFFFF) | 0x60000000);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, (c & 0xFFFFFF) | 0x60000000);
        int tw = smallWidth(label.toUpperCase()) + label.length() / 2;
        caps(g, label, x + (w - tw) / 2, y + (h - 6) / 2, hover ? TXT : c);
        return hover;
    }

    /** Point lumineux. */
    public static void dot(GuiGraphics g, int x, int y, int color) {
        g.fill(x - 1, y, x + 3, y + 2, color); g.fill(x, y - 1, x + 2, y + 3, color);
        g.fill(x - 2, y - 2, x + 4, y + 4, (color & 0xFFFFFF) | 0x30000000);
    }

    /* ------------------------------------------------------------ pictogrammes 8×8 */
    private static final String[] PHONE = {"..##....", ".###....", ".##.....", ".##.....", ".###....", "..###.##", "...#####", "....###."};
    private static final String[] PIN = {"..####..", ".##..##.", ".#....#.", ".##..##.", "..####..", "...##...", "...##...", "........"};
    private static final String[] CHAT = {"########", "#......#", "#.####.#", "#......#", "#.###..#", "########", ".##.....", "#......."};
    private static final String[] ALERT = {"...##...", "...##...", "..#..#..", "..#..#..", ".#.##.#.", ".#....#.", "#..##..#", "########"};
    private static final String[] USER = {"..####..", ".#....#.", ".#....#.", "..####..", "........", ".######.", "#......#", "#......#"};
    private static final String[] CHIP = {"#.#.#.#.", "########", ".#....#.", "##.##.##", ".#.##.#.", "##....##", "########", ".#.#.#.#"};
    private static final String[] CAM = {"........", "######..", "#....#.#", "#.##.###", "#.##.###", "#....#.#", "######..", "........"};
    private static final String[] CLOCK = {"..####..", ".#..#.#.", "#...#..#", "#...###.", "#......#", ".#....#.", "..####..", "........"};

    public enum Icon { PHONE, PIN, CHAT, ALERT, USER, CHIP, CLOCK, CAM }

    public static void icon(GuiGraphics g, Icon i, int x, int y, int color) {
        String[] m = switch (i) { case PHONE -> PHONE; case PIN -> PIN; case CHAT -> CHAT; case ALERT -> ALERT; case USER -> USER; case CHIP -> CHIP; case CLOCK -> CLOCK; case CAM -> CAM; };
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) if (m[r].charAt(c) == '#') g.fill(x + c, y + r, x + c + 1, y + r + 1, color);
    }

    /** Libellé réel d'une touche (selon les réglages du joueur). */
    public static String key(net.minecraft.client.KeyMapping k) { return k.getTranslatedKeyMessage().getString().toUpperCase(); }
}
