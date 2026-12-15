package fr.wecraft.rebirth.client.identity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Fenêtres en jeu au style des consoles du Meridian : panneau sombre à liseré, bandeau de titre, coins cyan,
 * boutons plats à bordure colorée, champs de saisie encadrés, étiquettes espacées en capitales.
 */
public abstract class MeridianPanel extends Screen {
    public static final int BG = 0xF2071319, BG2 = 0xFF0B1E27, CARD = 0x8C030A0E, LINE = 0xFF22505E, LINE2 = 0xFF2E6A7A,
            CY = 0xFF62E6F2, CY2 = 0xFF2FB3C2, TX = 0xFFD3EBEF, MU = 0xFF7F9FA9, DIM = 0xFF4F6B74,
            AMB = 0xFFF5A83A, RED = 0xFFFF5266, OK = 0xFF43D9A8, VIO = 0xFFA88DFF;
    protected int pw = 360, ph = 240, px, py;
    /** Sous-titre affiché à droite du bandeau. */
    protected String tag = "";
    private final List<int[]> frames = new ArrayList<>();
    private final List<EditBox> fields = new ArrayList<>();

    protected MeridianPanel(String title) { super(Component.literal(title)); }

    @Override
    protected void init() {
        frames.clear();
        fields.clear();
        pw = Math.min(pw, width - 12); ph = Math.min(ph, height - 12);
        px = (width - pw) / 2; py = (height - ph) / 2;
    }

    /* ------------------------------------------------------------------ fond */

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xB0020A10, 0xE0010407);
        // Ombre portée
        g.fill(px + 4, py + 4, px + pw + 4, py + ph + 4, 0x66000000);
        g.fill(px, py, px + pw, py + ph, BG);
        // Lignes de balayage discrètes
        for (int y = py + 24; y < py + ph; y += 3) g.fill(px + 1, y, px + pw - 1, y + 1, 0x0A62E6F2);
        // Bandeau
        g.fill(px, py, px + pw, py + 22, BG2);
        g.fill(px, py + 22, px + pw, py + 23, LINE);
        border(g, px, py, pw, ph, LINE);
        // Coins
        g.fill(px - 1, py - 1, px + 16, py + 1, CY); g.fill(px - 1, py - 1, px + 1, py + 16, CY);
        g.fill(px + pw - 16, py + ph - 1, px + pw + 1, py + ph + 1, CY); g.fill(px + pw - 1, py + ph - 16, px + pw + 1, py + ph + 1, CY);
        g.fill(px + 8, py + 9, px + 12, py + 13, CY);
        spaced(g, "MERIDIAN", px + 18, py + 8, CY, 1);
        String t = getTitle().getString().toUpperCase();
        int tx = px + 18 + spacedWidth("MERIDIAN", 1) + 10;
        g.fill(tx - 6, py + 7, tx - 5, py + 16, LINE2);
        spaced(g, t, tx, py + 8, TX, 1);
        if (!tag.isEmpty()) spaced(g, tag.toUpperCase(), px + pw - 10 - spacedWidth(tag.toUpperCase(), 1), py + 8, MU, 1);
        // Cadres des champs de saisie
        for (int i = 0; i < fields.size(); i++) {
            int[] f = frames.get(i);
            EditBox e = fields.get(i);
            g.fill(f[0], f[1], f[0] + f[2], f[1] + f[3], 0xFF030A0E);
            border(g, f[0], f[1], f[2], f[3], e.isFocused() ? CY : LINE);
        }
    }

    /* ------------------------------------------------------------------ dessin */

    public static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }

    /** Carte : fond sombre et liseré, avec étiquette facultative. */
    protected void card(GuiGraphics g, int x, int y, int w, int h, String label) {
        g.fill(x, y, x + w, y + h, CARD);
        border(g, x, y, w, h, LINE);
        if (label != null && !label.isEmpty()) label(g, label, x + 8, y + 6);
    }

    /** Étiquette de section : petites capitales espacées, avec un trait cyan. */
    protected void label(GuiGraphics g, String s, int x, int y) {
        g.fill(x, y + 2, x + 2, y + 7, CY2);
        spaced(g, s.toUpperCase(), x + 6, y, MU, 1);
    }

    protected void spaced(GuiGraphics g, String s, int x, int y, int color, int gap) {
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            g.drawString(font, ch, x, y, color, false);
            x += font.width(ch) + gap;
        }
    }

    protected int spacedWidth(String s, int gap) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) w += font.width(String.valueOf(s.charAt(i))) + gap;
        return w;
    }

    /** Pastille d'état : texte encadré de sa couleur. */
    protected int pill(GuiGraphics g, String s, int x, int y, int color) {
        String t = s.toUpperCase();
        int w = spacedWidth(t, 1) + 9;
        g.fill(x, y, x + w, y + 12, (color & 0x00FFFFFF) | 0x22000000);
        border(g, x, y, w, 12, color);
        spaced(g, t, x + 5, y + 2, color, 1);
        return w;
    }

    /** Texte coupé à la largeur ; renvoie la ligne suivante. */
    protected int text(GuiGraphics g, String s, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(Component.literal(s), w)) { g.drawString(font, line, x, y, color, false); y += 10; }
        return y;
    }

    protected String fit(String s, int w) {
        if (font.width(s) <= w) return s;
        while (s.length() > 1 && font.width(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    /* ------------------------------------------------------------------ widgets */

    public enum Style { PRIMARY, SOLID, GHOST, WARN, DANGER, TAB }

    protected MButton button(String label, int x, int y, int w, Style style, Runnable press) {
        return addRenderableWidget(new MButton(x, y, w, 20, label, style, press));
    }

    protected MButton button(String label, int x, int y, int w, Runnable press) {
        return button(label, x, y, w, Style.PRIMARY, press);
    }

    /** Champ de saisie encadré (le cadre est dessiné par le panneau). */
    protected EditBox field(int x, int y, int w, String hint, int max) {
        EditBox e = new EditBox(font, x + 6, y + 6, w - 12, 10, Component.literal(hint));
        e.setBordered(false);
        e.setMaxLength(max);
        e.setTextColor(TX);
        e.setHint(Component.literal(hint).withColor(DIM));
        frames.add(new int[] {x, y, w, 20});
        fields.add(e);
        return addRenderableWidget(e);
    }

    /** Bouton plat du Meridian. */
    public static final class MButton extends AbstractButton {
        private final Style style;
        private final Runnable press;
        public boolean selected;
        public String hint;

        public MButton(int x, int y, int w, int h, String label, Style style, Runnable press) {
            super(x, y, w, h, Component.literal(label));
            this.style = style;
            this.press = press;
        }

        public MButton selected(boolean s) { selected = s; return this; }

        @Override
        public void onPress() { press.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            Font font = Minecraft.getInstance().font;
            int c = switch (style) {
                case GHOST -> LINE2;
                case WARN -> AMB;
                case DANGER -> RED;
                case TAB -> selected ? CY : LINE2;
                default -> CY;
            };
            int text = switch (style) {
                case GHOST, TAB -> selected ? CY : TX;
                case SOLID -> 0xFF04141A;
                default -> c;
            };
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hot = active && isHoveredOrFocused();
            if (!active) { c = 0xFF1B3540; text = DIM; }
            int fill = style == Style.SOLID && active ? (hot ? 0xFF8CF0F8 : CY)
                    : selected ? (c & 0x00FFFFFF) | 0x33000000
                    : hot ? (c & 0x00FFFFFF) | 0x26000000 : 0x55030A0E;
            g.fill(x, y, x + w, y + h, fill);
            border(g, x, y, w, h, c);
            if (style == Style.TAB && selected) g.fill(x, y + h - 2, x + w, y + h, CY);
            // Encoche en bas à droite, comme les boutons de la console
            g.fill(x + w - 5, y + h - 1, x + w, y + h, hot || selected ? c : 0xFF071319);
            String s = getMessage().getString().toUpperCase();
            int sw = 0;
            for (int i = 0; i < s.length(); i++) sw += font.width(String.valueOf(s.charAt(i))) + 1;
            if (sw > w - 6) {
                // trop long : sans espacement
                String t = s;
                while (t.length() > 1 && font.width(t + "…") > w - 6) t = t.substring(0, t.length() - 1);
                if (!t.equals(s)) t += "…";
                g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2, text, false);
            } else {
                int tx = x + (w - sw) / 2 + 1;
                for (int i = 0; i < s.length(); i++) {
                    String ch = String.valueOf(s.charAt(i));
                    g.drawString(font, ch, tx, y + (h - 8) / 2, text, false);
                    tx += font.width(ch) + 1;
                }
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
