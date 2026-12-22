package fr.wecraft.rebirth.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Barre d'outils aux couleurs de bord : alvéoles sombres à liseré cyan, case choisie éclairée, main secondaire à part. */
public final class HotbarHud implements LayeredDraw.Layer {
    public static final int SLOT = 20;

    static void cell(GuiGraphics g, int x, int y, boolean sel) {
        g.fill(x, y, x + SLOT, y + SLOT, sel ? 0xB0123A44 : 0x9A081016);
        int c = sel ? VitalsHud.CY : 0x7062E6F2;
        g.fill(x, y, x + SLOT, y + 1, c);
        g.fill(x, y + SLOT - 1, x + SLOT, y + SLOT, c);
        g.fill(x, y, x + 1, y + SLOT, c);
        g.fill(x + SLOT - 1, y, x + SLOT, y + SLOT, c);
        if (sel) { g.fill(x + 3, y - 2, x + SLOT - 3, y - 1, VitalsHud.CY); g.fill(x + 1, y + 1, x + SLOT - 1, y + 2, 0x4062E6F2); }
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!VitalsHud.enabled() || p == null || mc.options.hideGui || p.isSpectator()) return;
        int sw = g.guiWidth(), sh = g.guiHeight(), cx = sw / 2, y = sh - 24;
        float off = fr.wecraft.rebirth.client.RebirthHud.hotbarOffsetPublic(delta.getGameTimeDeltaPartialTick(false));
        g.pose().pushPose();
        g.pose().translate(0, off, 0);
        int sel = p.getInventory().selected;
        for (int i = 0; i < 9; i++) cell(g, cx - 90 + i * SLOT, y, i == sel);
        ItemStack off2 = p.getOffhandItem();
        boolean leftHand = p.getMainArm() == HumanoidArm.RIGHT;
        int ox = leftHand ? cx - 90 - SLOT - 5 : cx + 90 + 5;
        if (!off2.isEmpty()) cell(g, ox, y, false);
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().items.get(i);
            if (s.isEmpty()) continue;
            int x = cx - 90 + i * SLOT + 2;
            g.renderItem(p, s, x, y + 2, i + 1);
            g.renderItemDecorations(mc.font, s, x, y + 2);
        }
        if (!off2.isEmpty()) { g.renderItem(p, off2, ox + 2, y + 2, 10); g.renderItemDecorations(mc.font, off2, ox + 2, y + 2); }
        g.pose().popPose();
    }
}
