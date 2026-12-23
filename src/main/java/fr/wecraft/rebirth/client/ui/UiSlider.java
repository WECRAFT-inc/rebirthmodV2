package fr.wecraft.rebirth.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** Curseur au style des écrans de bord : rail de verre rempli, poignée ronde. */
public abstract class UiSlider extends AbstractSliderButton {
    protected UiSlider(int x, int y, int w, int h, Component label, double value) { super(x, y, w, h, label, value); }

    @Override
    public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        Font f = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hot = active && isHoveredOrFocused();
        float px = Math.max(1f, Gfx.scale() * 0.4f), fw = 10 + (float) value * (w - 10);
        Gfx.roundRect(g, x, y, w, h, 5, 0x50060B0F, 0x70060B0F);
        Gfx.roundRect(g, x, y, fw, h, 5, active ? 0x905FD6E6 : 0x30BFE4EC, active ? 0x503FB0C0 : 0x20BFE4EC);
        Gfx.roundStroke(g, x, y, w, h, 5, px, hot ? 0xFF5FD6E6 : 0x70A8CCD6);
        if (active) Gfx.roundRect(g, x + fw - 6, y + 4, 2.4f, h - 8, 1.2f, 0xFFFFFFFF, 0xFFFFFFFF);
        String s = getMessage().getString();
        Gfx.text(g, f, s, x + (w - Gfx.width(f, s, false)) / 2f, y + (h - 8) / 2f, active ? 0xFFFFFFFF : 0xFF6E858F, false);
    }
}
