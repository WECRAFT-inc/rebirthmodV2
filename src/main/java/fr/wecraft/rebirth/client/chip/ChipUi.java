package fr.wecraft.rebirth.client.chip;

import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Charte de l'interface de puce : verre sombre translucide arrondi, filets fins, pictogrammes au trait, police de bord.
 * La couleur d'accent ({@link #CY}) est celle choisie dans les réglages de la puce.
 */
public final class ChipUi {
    private ChipUi() {}

    public static final int ROW = 0x38A8D4DE, ROW_HI = 0x60A8D4DE, EDGE = 0xFF35525C, AMB = 0xFFF2B33D, RED = 0xFFFF5B5B, GREEN = 0xFF5CE69A,
            TXT = 0xFFEAF4F7, MUTED = 0xFF9DB4BD, FAINT = 0xFF6E858F;
    public static int CY = 0xFF5FD6E6, CY_DIM = 0xFF3B97A4;

    static void accent(int rgb) { CY = 0xFF000000 | rgb; CY_DIM = Gfx.mix(CY, 0xFF10181C, 0.4f); }

    public static Font font() { return fr.wecraft.rebirth.client.ui.UiFont.get(); }
    public static float hair() { return Math.max(1f, Gfx.scale() * 0.4f); }
    public static int al(int c, int a) { return (c & 0xFFFFFF) | (a << 24); }

    /** Panneau de verre arrondi, filet teinté et reflet en haut. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
        float r = Math.min(6, h / 2.6f);
        Gfx.glow(g, x, y, w, h, r, al(accent, 0x1C), 5);
        Gfx.roundRect(g, x, y, w, h, r, 0xA00D1820, 0xB4070D12);
        Gfx.roundStroke(g, x, y, w, h, r, hair(), al(accent, 0x78));
    }

    /** Ligne ou carte posée sur un panneau ; accent 0 : sans repère à gauche. */
    public static void row(GuiGraphics g, float x, float y, float w, float h, int accent, boolean hot) {
        float r = Math.min(4, h / 2.6f);
        Gfx.roundRect(g, x, y, w, h, r, hot ? 0x40BFE4EC : 0x20BFE4EC, hot ? 0x30BFE4EC : 0x14BFE4EC);
        if (hot) Gfx.roundStroke(g, x, y, w, h, r, hair(), al(CY, 0x70));
        if (accent != 0) Gfx.roundRect(g, x + 2, y + 3, 1.6f, h - 6, 0.8f, accent, accent);
    }

    private static void scaled(GuiGraphics g, String s, float x, float y, float k, int color, boolean bold) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1);
        Gfx.text(g, Minecraft.getInstance().font, s, 0, 0, color, bold);
        g.pose().popPose();
    }

    /** Petit titre en capitales. */
    public static int caps(GuiGraphics g, String s, int x, int y, int color) {
        String u = s.toUpperCase(java.util.Locale.ROOT);
        scaled(g, u, x, y - 0.5f, 0.72f, color, true);
        return capsWidth(s);
    }

    public static int capsWidth(String s) { return Math.round(Gfx.measure(Minecraft.getInstance().font, s.toUpperCase(java.util.Locale.ROOT), true, 0.72f)); }

    public static void text(GuiGraphics g, String s, int x, int y, int color) { Gfx.text(g, Minecraft.getInstance().font, s, x, y, color, false); }
    public static void bold(GuiGraphics g, String s, float x, float y, float k, int color) { scaled(g, s, x, y, k, color, true); }
    public static float boldWidth(String s, float k) { return Gfx.measure(Minecraft.getInstance().font, s, true, k); }

    public static void small(GuiGraphics g, String s, int x, int y, int color) { scaled(g, s, x, y - 0.5f, 0.8f, color, false); }

    public static int smallWidth(String s) { return (int) Math.ceil(Gfx.measure(Minecraft.getInstance().font, s, false, 0.8f)); }
    /** Coupe un texte destiné à {@link #small}. */
    public static String trimSmall(String s, int w) {
        if (smallWidth(s) <= w) return s;
        while (s.length() > 1 && smallWidth(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    public static String trim(String s, int w) {
        Font f = font();
        if (f.width(s) <= w) return s;
        while (s.length() > 1 && f.width(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    public static List<FormattedCharSequence> wrap(String s, int w) { return font().split(Component.literal(s), w); }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        Gfx.roundRect(g, x, y, w, h, h / 2f, 0x60000000, 0x60000000);
        float fw = w * Math.max(0, Math.min(1, frac));
        if (fw > 1) Gfx.roundRect(g, x, y, Math.max(h, fw), h, h / 2f, color, Gfx.mix(color, 0xFF0A1216, 0.25f));
    }

    /** Bouton de l'interface : renvoie vrai si la souris est dessus. */
    public static boolean button(GuiGraphics g, int x, int y, int w, int h, String label, int color, int mx, int my, boolean enabled) {
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        int c = enabled ? color : FAINT;
        float r = Math.min(4, h / 2.6f);
        if (hover) Gfx.glow(g, x, y, w, h, r, al(c, 0x40), 3);
        Gfx.roundRect(g, x, y, w, h, r, al(c, hover ? 0x70 : 0x30), al(c, hover ? 0x50 : 0x1C));
        Gfx.roundStroke(g, x, y, w, h, r, hair(), al(c, hover ? 0xFF : 0x90));
        String s = trimSmall(label, w - 6);
        small(g, s, x + (w - smallWidth(s)) / 2, y + (h - 6) / 2, hover ? 0xFFFFFFFF : Gfx.mix(c, 0xFFFFFFFF, 0.35f));
        return hover;
    }

    /** Point lumineux. */
    public static void dot(GuiGraphics g, int x, int y, int color) {
        Gfx.glow(g, x - 1, y - 1, 4, 4, 2, al(color, 0x60), 2.5f);
        Gfx.roundRect(g, x - 1, y - 1, 4, 4, 2, color, color);
    }

    public enum Icon { PHONE, PIN, CHAT, ALERT, USER, CHIP, CLOCK, CAM, MSG, FEED, VOTE, PHOTO, GALLERY, MUSIC, BANK, CALC, GEAR, STORE, HEART, HEART_ON, PLAY, PAUSE, BACK, BELL, PLUS, TRASH, GROUP, SAVE, SAVE_ON, SOUND, MUTE, TICKET, SHIELD, DRONE, PARCEL, CHECK, PAW }

    public static void icon(GuiGraphics g, Icon i, int x, int y, int color) { icon(g, i, x - 1f, y - 1f, 10, color); }
    public static void icon(GuiGraphics g, Icon i, float x, float y, float size, int color) { ChipIcons.draw(g, i, x, y, size, color); }

    /** Libellé réel d'une touche (selon les réglages du joueur). */
    public static String key(net.minecraft.client.KeyMapping k) { return k.getTranslatedKeyMessage().getString().toUpperCase(); }
}
