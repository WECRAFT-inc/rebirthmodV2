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
        int x0 = x + 1, y0 = y + 1, w = SLOT - 2;
        g.fill(x0, y0, x0 + w, y0 + w, sel ? 0xC0102A31 : 0xA0070D12);
        fr.wecraft.rebirth.client.ui.Hud.outline(g, x0, y0, w, w, sel ? VitalsHud.CY : 0x809FB4BE);
        if (sel) { fr.wecraft.rebirth.client.ui.Hud.outline(g, x0 - 1, y0 - 1, w + 2, w + 2, 0x505FD6E6); g.fill(x0 + 4, y0 + w + 1, x0 + w - 4, y0 + w + 2, VitalsHud.CY); }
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
