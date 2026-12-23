package fr.wecraft.rebirth.client.identity;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.client.ui.Gfx;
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
    public static final int BG = 0xB4070D12, BG2 = 0x600B1E27, CARD = 0x20BFE4EC, LINE = 0x5088B4C0, LINE2 = 0x90A8CCD6,
            CY = 0xFF5FD6E6, CY2 = 0xFF3FB0C0, TX = 0xFFEAF4F7, MU = 0xFF9DB4BD, DIM = 0xFF6E858F,
            AMB = 0xFFF5A83A, RED = 0xFFFF5266, OK = 0xFF43D9A8, VIO = 0xFFA88DFF;
    protected int pw = 360, ph = 240, px, py;
    /** Sous-titre affiché à droite du bandeau. */
    protected String tag = "";
    private final List<int[]> frames = new ArrayList<>();
    private final List<EditBox> fields = new ArrayList<>();

    protected MeridianPanel(String title) { super(Component.literal(title)); }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        frames.clear();
        fields.clear();
        pw = Math.min(pw, width - 12); ph = Math.min(ph, height - 12);
        px = (width - pw) / 2; py = (height - ph) / 2;
    }

    /* ------------------------------------------------------------------ fond */

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x30000000, 0x70000000);
        fr.wecraft.rebirth.client.ui.Hud.window(g, px, py, pw, ph);
        Font f = Minecraft.getInstance().font;
        String t = getTitle().getString().toUpperCase();
        Gfx.roundRect(g, px + 9, py + 8, 2, 8, 1, CY, CY);
        Gfx.spaced(g, f, t, px + 16, py + 8, TX, 1.1f, true);
        if (!tag.isEmpty()) Gfx.text(g, f, tag, px + pw - 12 - Gfx.width(f, tag, false), py + 8, MU, false);
        float hx = Math.max(1f, Gfx.scale() * 0.4f);
        Gfx.line(g, px + 10, py + 22, px + pw / 2f, py + 22, hx, 0xA05FD6E6, 0x505FD6E6);
        Gfx.line(g, px + pw / 2f, py + 22, px + pw - 10, py + 22, hx, 0x505FD6E6, 0x005FD6E6);
        // Cadres des champs de saisie
        for (int i = 0; i < fields.size(); i++) {
            int[] fr = frames.get(i);
            EditBox e = fields.get(i);
            Gfx.roundRect(g, fr[0], fr[1], fr[2], fr[3], 4, 0x90030A0E, 0x90030A0E);
            Gfx.roundStroke(g, fr[0], fr[1], fr[2], fr[3], 4, hx, e.isFocused() ? CY : LINE2);
        }
    }

    /* ------------------------------------------------------------------ dessin */

    public static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        Gfx.roundStroke(g, x, y, w, h, Math.min(4, Math.min(w, h) / 3f), Math.max(1f, Gfx.scale() * 0.4f), c);
    }

    /** Carte : fond sombre et liseré, avec étiquette facultative. */
    protected void card(GuiGraphics g, int x, int y, int w, int h, String label) {
        Gfx.roundRect(g, x, y, w, h, 5, 0x20BFE4EC, 0x12BFE4EC);
        Gfx.roundStroke(g, x, y, w, h, 5, Math.max(1f, Gfx.scale() * 0.4f), LINE);
        if (label != null && !label.isEmpty()) label(g, label, x + 8, y + 6);
    }

    /** Étiquette de section : petites capitales espacées, avec un trait cyan. */
    protected void label(GuiGraphics g, String s, int x, int y) {
        Gfx.spaced(g, Minecraft.getInstance().font, s.toUpperCase(), x, y, CY, 0.6f, true);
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
        int w = font.width(s) + 12;
        Gfx.roundRect(g, x, y, w, 12, 6, (color & 0x00FFFFFF) | 0x40000000, (color & 0x00FFFFFF) | 0x28000000);
        Gfx.roundStroke(g, x, y, w, 12, 6, Math.max(1f, Gfx.scale() * 0.4f), (color & 0x00FFFFFF) | 0xA0000000);
        Gfx.text(g, Minecraft.getInstance().font, s, x + 6, y + 1.5f, color, false);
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

        private int indent = -1;
        /** Libellé aligné à gauche, à cette distance du bord (rail d'onglets avec pictogramme). */
        public MButton left(int px) { indent = px; return this; }

        public MButton selected(boolean s) { selected = s; return this; }

        @Override
        public void onPress() { press.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            Font font = Minecraft.getInstance().font;
            int c = switch (style) {
                case WARN -> AMB;
                case DANGER -> RED;
                case GHOST -> 0xFFA8CCD6;
                default -> CY;
            };
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hot = active && isHoveredOrFocused(), solid = style == Style.SOLID;
            float r = Math.min(5, h / 3.2f), px = Math.max(1f, Gfx.scale() * 0.4f);
            int rgb = c & 0x00FFFFFF, text, top, bottom, edge;
            if (!active) { text = DIM; top = bottom = 0x18BFE4EC; edge = 0x3088B4C0; }
            else if (solid) { text = 0xFF06181D; top = hot ? 0xFF9BEDF7 : 0xE66FDDEB; bottom = hot ? 0xFF6FDDEB : 0xE64ABFCF; edge = 0xFFB8F2F9; }
            else if (style == Style.TAB) { text = selected ? 0xFFFFFFFF : hot ? TX : MU; top = selected ? 0x705FD6E6 : hot ? 0x30BFE4EC : 0; bottom = selected ? 0x405FD6E6 : hot ? 0x20BFE4EC : 0; edge = selected ? CY : 0; }
            else { text = style == Style.GHOST ? TX : Gfx.mix(c, 0xFFFFFFFF, hot ? 0.6f : 0.25f); top = rgb | (hot || selected ? 0x60000000 : 0x26000000); bottom = rgb | (hot || selected ? 0x40000000 : 0x14000000); edge = rgb | (hot || selected ? 0xFF000000 : 0x80000000); }
            if (hot && style != Style.TAB) Gfx.glow(g, x, y, w, h, r, rgb | 0x38000000, 4);
            if (top != 0) Gfx.roundRect(g, x, y, w, h, r, top, bottom);
            if (edge != 0) Gfx.roundStroke(g, x, y, w, h, r, px, edge);
            String s = getMessage().getString();
            int room = w - 6 - Math.max(0, indent);
            if (Gfx.measure(font, s, solid, 1) > room) {
                while (s.length() > 1 && Gfx.measure(font, s + "…", solid, 1) > room) s = s.substring(0, s.length() - 1);
                s += "…";
            }
            Gfx.text(g, font, s, indent >= 0 ? x + indent : x + (w - Gfx.measure(font, s, solid, 1)) / 2f, y + (h - 8) / 2f, text, solid);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
