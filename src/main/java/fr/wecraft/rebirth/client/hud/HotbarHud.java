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

    static void cell(GuiGraphics g, float x, float y, boolean sel) {
        float w = SLOT - 2, px = Math.max(1f, Gfx.scale() * 0.4f), c = 4f;
        if (sel) {
            Gfx.cutRect(g, x, y, w, w, c, 0x80101A20, 0x80101A20);
            Gfx.cutStroke(g, x, y, w, w, c, px * 1.6f, 0xFFF2F6F8);
            // petit coin plein, en haut à gauche
            float s = Gfx.begin(g);
            Gfx.poly(g, new float[]{(x + 1.2f) * s, (x + 5) * s, (x + 1.2f) * s}, new float[]{(y + 1.2f) * s, (y + 1.2f) * s, (y + 5) * s}, new int[]{0xFFF2F6F8, 0xFFF2F6F8, 0xFFF2F6F8});
            Gfx.end(g);
        } else {
            Gfx.cutRect(g, x, y, w, w, c, 0x60050A0E, 0x60050A0E);
            Gfx.cutStroke(g, x, y, w, w, c, px, VitalsHud.HAIR);
        }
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
        int sw = g.guiWidth(), sh = g.guiHeight(), cx = sw / 2, y = sh - 26;
        float off = fr.wecraft.rebirth.client.RebirthHud.hotbarOffsetPublic(delta.getGameTimeDeltaPartialTick(false));
        g.pose().pushPose();
        g.pose().translate(0, off, 0);
        int sel = p.getInventory().selected;
        for (int i = 0; i < 9; i++) cell(g, cx - 90 + i * SLOT + 1, y + 1, i == sel);
        ItemStack off2 = p.getOffhandItem();
        int ox = p.getMainArm() == HumanoidArm.RIGHT ? cx - 90 - SLOT - 6 : cx + 90 + 6;
        if (!off2.isEmpty()) cell(g, ox + 1, y + 1, false);
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().items.get(i);
            if (s.isEmpty()) continue;
            int x = cx - 90 + i * SLOT + 2;
            g.renderItem(p, s, x, y + 2, i + 1);
            decorations(g, mc.font, s, x, y + 2);
        }
        if (!off2.isEmpty()) { g.renderItem(p, off2, ox + 2, y + 2, 10); decorations(g, mc.font, off2, ox + 2, y + 2); }
        g.pose().popPose();
    }
}
