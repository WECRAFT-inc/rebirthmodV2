package fr.wecraft.rebirth.client.hud;

import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Barre d'outils de bord : cases de verre arrondies à filet fin ; la case choisie s'éclaire (lueur, filet cyan,
 * trait dessous) ; usure en pointillés sous l'objet ; nombre en police vectorielle ; main secondaire à part.
 */
public final class HotbarHud implements LayeredDraw.Layer {
    public static final int SLOT = 20;

    /** Largeur des coins coupés (la hauteur suit Gfx.CHAMFER). */
    public static final float CUT = 4f;
    /** Hauteur de la case centrale (plus courte : l'onglet d'alerte loge dessous). */
    public static final float CENTER_H = 13.5f;

    /**
     * Case de la barre d'outils, symétrique autour du centre : à gauche coins haut-gauche et bas-droit coupés, à droite
     * le miroir, au centre une case droite et plus courte.
     */
    static void cell(GuiGraphics g, float x, float y, boolean sel, int idx) {
        float w = SLOT - 2, h = idx == 4 ? CENTER_H : w, px = Math.max(1f, Gfx.scale() * 0.4f), c = CUT;
        Gfx.cutMode(idx < 4 ? 0 : idx > 4 ? 1 : 2);
        if (sel) {
            Gfx.cutRect(g, x, y, w, h, c, 0xC0153A46, 0xC00B2128);
            Gfx.cutStroke(g, x, y, w, h, c, px * 1.4f, VitalsHud.CY);
        } else {
            Gfx.cutRect(g, x, y, w, h, c, 0xA00E161C, 0xB00A1016);
            Gfx.cutStroke(g, x, y, w, h, c, px, 0x40FFFFFF);
        }
        Gfx.cutMode(0);
    }

    /** Nombre d'objets et usure en pointillés (à la place de la barre d'usure d'origine). */
    static void decorations(GuiGraphics g, Font f, ItemStack s, float x, float y) {
        if (s.isBarVisible()) {
            int n = 6, on = Math.round(s.getBarWidth() / 13f * n);
            int col = 0xFF000000 | s.getBarColor();
            for (int i = 0; i < n; i++) Gfx.roundRect(g, x + 2.2f + i * 2.25f, y + 14.9f, 1.5f, 1.2f, 0.5f, i < on ? col : 0x60B6CCD6, i < on ? col : 0x60B6CCD6);
        }
        if (s.getCount() > 1) {
            String c = Integer.toString(s.getCount());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            float w = Gfx.width(f, c, true);
            Gfx.text(g, f, c, x + 17.4f - w, y + 9.4f, 0xA0000000, true);
            Gfx.text(g, f, c, x + 17 - w, y + 9, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!VitalsHud.enabled() || p == null || mc.options.hideGui || p.isSpectator()) return;
        int sw = g.guiWidth(), sh = g.guiHeight(), cx = sw / 2, y = sh - 27;   // cases de sh-26 à sh-8 : le carburant passe dessous
        float off = fr.wecraft.rebirth.client.RebirthHud.hotbarOffsetPublic(delta.getGameTimeDeltaPartialTick(false));
        g.pose().pushPose();
        g.pose().translate(0, off, 0);
        int sel = p.getInventory().selected;
        for (int i = 0; i < 9; i++) cell(g, cx - 90 + i * SLOT + 1, y + 1, i == sel, i);
        ItemStack off2 = p.getOffhandItem();
        int ox = p.getMainArm() == HumanoidArm.RIGHT ? cx - 156 - SLOT : cx + 156;   // au-delà de l'aile : ne couvre ni le creux ni les libellés
        if (!off2.isEmpty()) cell(g, ox + 1, y + 1, false, ox < cx ? 0 : 8);
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().items.get(i);
            if (s.isEmpty()) continue;
            int x = cx - 90 + i * SLOT + 2;
            if (i == 4) {   // case centrale plus courte : objet un peu réduit
                g.pose().pushPose();
                g.pose().translate(x + 8, y + 1 + CENTER_H / 2f, 0);
                g.pose().scale(0.78f, 0.78f, 1);
                g.renderItem(p, s, -8, -8, i + 1);
                decorations(g, mc.font, s, -8, -8);
                g.pose().popPose();
                continue;
            }
            g.renderItem(p, s, x, y + 2, i + 1);
            decorations(g, mc.font, s, x, y + 2);
        }
        if (!off2.isEmpty()) { g.renderItem(p, off2, ox + 2, y + 2, 10); decorations(g, mc.font, off2, ox + 2, y + 2); }
        g.pose().popPose();
    }
}
