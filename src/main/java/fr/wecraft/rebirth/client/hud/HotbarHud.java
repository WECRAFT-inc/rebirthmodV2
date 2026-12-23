package fr.wecraft.rebirth.client.hud;

import fr.wecraft.rebirth.client.ui.Hud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Barre d'outils de bord : cases de verre à coins coupés et filet fin, case choisie cerclée de cyan avec lueur,
 * usure en pointillés sous l'objet, main secondaire à part.
 */
public final class HotbarHud implements LayeredDraw.Layer {
    public static final int SLOT = 20;

    static void cell(GuiGraphics g, float x, float y, boolean sel) {
        float w = SLOT - 2;
        if (sel) {
            Hud.frame(g, x - 1.5f, y - 1.5f, w + 3, w + 3, 3.5f, 0x205FD6E6);
            Hud.frame(g, x - 0.8f, y - 0.8f, w + 1.6f, w + 1.6f, 3, 0x405FD6E6);
            Hud.plate(g, x, y, w, w, 2.5f, 0xB0123A44, 0xB0081D23);
            Hud.frame(g, x, y, w, w, 2.5f, VitalsHud.CY);
        } else {
            Hud.plate(g, x, y, w, w, 2.5f, 0x80121C24, 0x900A1117);
            Hud.frame(g, x, y, w, w, 2.5f, 0x709FB8C4);
        }
    }

    /** Nombre d'objets et usure en pointillés (à la place de la barre d'usure d'origine). */
    static void decorations(GuiGraphics g, Font f, ItemStack s, float x, float y) {
        if (s.isBarVisible()) {
            int n = 6, on = Math.round(s.getBarWidth() / 13f * n);
            int col = 0xFF000000 | s.getBarColor();
            for (int i = 0; i < n; i++) Hud.fillF(g, x + 2.3f + i * 2.25f, y + 14.8f, x + 3.8f + i * 2.25f, y + 16f, i < on ? col : 0x60B6CCD6);
        }
        if (s.getCount() > 1) {
            String c = Integer.toString(s.getCount());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(f, c, (int) (x + 17 - f.width(c)), (int) (y + 9), 0xFFFFFFFF, true);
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
