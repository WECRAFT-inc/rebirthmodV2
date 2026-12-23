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
        float w = SLOT - 2, px = Math.max(1f, Gfx.scale() * 0.4f), c = 4.5f;
        if (sel) {
            Gfx.glow(g, x, y, w, w, 3, 0x505FD6E6, 4);
            Gfx.cutRect(g, x, y, w, w, c, 0xB01D4652, 0xB00B2128);
            Gfx.cutStroke(g, x, y, w, w, c, px * 1.3f, VitalsHud.CY);
            Gfx.line(g, x + 4, y + w + 1.6f, x + w - 2, y + w + 1.6f, px * 1.4f, VitalsHud.CY, VitalsHud.CY);
        } else {
            Gfx.cutRect(g, x, y, w, w, c, 0x7017222B, 0x800A1117);
            Gfx.cutStroke(g, x, y, w, w, c, px, 0x709FC0CC);
        }
        // reflet en diagonale
        Gfx.line(g, x + w - c - 3.5f, y + 1.4f, x + 1.4f, y + w - c + 0.5f, px, sel ? 0x305FD6E6 : 0x14FFFFFF, 0x00FFFFFF);
        Gfx.line(g, x + w - 1.6f, y + c + 1.6f, x + c + 1.6f, y + w - 1.6f, px, 0x00FFFFFF, sel ? 0x205FD6E6 : 0x10FFFFFF);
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
