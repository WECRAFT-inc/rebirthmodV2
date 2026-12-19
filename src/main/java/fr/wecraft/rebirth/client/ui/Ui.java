package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Petits outils de dessin pour les interfaces « fiches » (police lisse Barlow, coins arrondis, cercles) : utilisés par
 * la fiche et la carte d'identité. Les polices sont déclarées dans assets/rebirth/font.
 */
public final class Ui {
    public static final ResourceLocation UI = RebirthMod.id("ui"), SEMI = RebirthMod.id("ui_semi"), LABEL = RebirthMod.id("ui_label"),
            TITLE = RebirthMod.id("ui_title"), BIG = RebirthMod.id("ui_big"), MONO = RebirthMod.id("ui_mono");

    private Ui() {}

    static Font font() { return Minecraft.getInstance().font; }

    public static Component c(String s, ResourceLocation f) { return Component.literal(s).withStyle(Style.EMPTY.withFont(f)); }

    /** Largeur d'un texte dans une police, avec un espacement supplémentaire entre les lettres. */
    public static float width(String s, ResourceLocation f, float spacing) {
        if (spacing == 0) return font().width(c(s, f));
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += font().width(c(String.valueOf(s.charAt(i)), f)) + (i < s.length() - 1 ? spacing : 0);
        return w;
    }

    public static void text(GuiGraphics g, String s, float x, float y, int color, ResourceLocation f) { text(g, s, x, y, color, f, 0); }

    public static void text(GuiGraphics g, String s, float x, float y, int color, ResourceLocation f, float spacing) {
        g.pose().pushPose();
        g.pose().translate(x - (int) x, y - (int) y, 0);
        if (spacing == 0) g.drawString(font(), c(s, f), (int) x, (int) y, color, false);
        else {
            float cx = 0;
            for (int i = 0; i < s.length(); i++) {
                String ch = String.valueOf(s.charAt(i));
                g.pose().pushPose();
                g.pose().translate(cx, 0, 0);
                g.drawString(font(), c(ch, f), (int) x, (int) y, color, false);
                g.pose().popPose();
                cx += font().width(c(ch, f)) + spacing;
            }
        }
        g.pose().popPose();
    }

    public static void centered(GuiGraphics g, String s, float cx, float y, int color, ResourceLocation f, float spacing) {
        text(g, s, cx - width(s, f, spacing) / 2f, y, color, f, spacing);
    }

    public static void right(GuiGraphics g, String s, float rx, float y, int color, ResourceLocation f, float spacing) {
        text(g, s, rx - width(s, f, spacing), y, color, f, spacing);
    }

    /** Rectangle aux coins arrondis (rayon r en pixels d'interface). */
    public static void rrect(GuiGraphics g, int x0, int y0, int x1, int y1, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min((x1 - x0) / 2, (y1 - y0) / 2)));
        if (r == 0) { g.fill(x0, y0, x1, y1, color); return; }
        g.fill(x0, y0 + r, x1, y1 - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x0 + inset, y0 + i, x1 - inset, y0 + i + 1, color);
            g.fill(x0 + inset, y1 - i - 1, x1 - inset, y1 - i, color);
        }
    }

    /** Cadre arrondi : bordure de couleur edge, intérieur fill. */
    public static void rbox(GuiGraphics g, int x0, int y0, int x1, int y1, int r, int fill, int edge) {
        rrect(g, x0, y0, x1, y1, r, edge);
        rrect(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, Math.max(0, r - 1), fill);
    }

    /** Disque. */
    public static void disc(GuiGraphics g, float cx, float cy, float r, int color) { ring(g, cx, cy, r, r, color, null); }

    /** Anneau d'épaisseur t, éventuellement limité au rectangle clip {x0, y0, x1, y1}. */
    public static void ring(GuiGraphics g, float cx, float cy, float r, float t, int color, int[] clip) {
        int y0 = (int) Math.floor(cy - r), y1 = (int) Math.ceil(cy + r);
        float ri = Math.max(0, r - t);
        for (int y = y0; y < y1; y++) {
            float dy = y + 0.5f - cy;
            if (Math.abs(dy) > r) continue;
            float xo = (float) Math.sqrt(r * r - dy * dy);
            float xi = Math.abs(dy) < ri ? (float) Math.sqrt(ri * ri - dy * dy) : 0;
            if (xi <= 0) span(g, Math.round(cx - xo), Math.round(cx + xo), y, color, clip);
            else {
                span(g, Math.round(cx - xo), Math.round(cx - xi), y, color, clip);
                span(g, Math.round(cx + xi), Math.round(cx + xo), y, color, clip);
            }
        }
    }

    private static void span(GuiGraphics g, int a, int b, int y, int color, int[] clip) {
        if (clip != null) {
            if (y < clip[1] || y >= clip[3]) return;
            a = Math.max(a, clip[0]); b = Math.min(b, clip[2]);
        }
        if (b > a) g.fill(a, y, b, y + 1, color);
    }

    /** Couleur avec alpha. */
    public static int a(int rgb, float alpha) { return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF); }
}
