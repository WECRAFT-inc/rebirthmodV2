package fr.wecraft.rebirth.client.inventory;

import fr.wecraft.rebirth.door.reader.CardHolderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Porte-carte ouvert : une rangée de 8 cases sombres au-dessus de l'inventaire. */
public class CardHolderScreen extends AbstractContainerScreen<CardHolderMenu> {
    private static final int EDGE = 0xFF5FD6E6, MUTED = 0xFF8FA3B0;

    public CardHolderScreen(CardHolderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 133;
        inventoryLabelY = 40;
        titleLabelY = 7;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        fr.wecraft.rebirth.client.ui.Hud.window(g, leftPos - 4, topPos - 4, imageWidth + 8, imageHeight + 8);
        for (Slot s : menu.slots) fr.wecraft.rebirth.client.ui.Hud.cell(g, leftPos + s.x - 1, topPos + s.y - 1, 18, s.index < fr.wecraft.rebirth.door.reader.CardHolderItem.CAPACITY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        var font = fr.wecraft.rebirth.client.ui.UiFont.get();
        g.drawString(font, title, titleLabelX, titleLabelY, EDGE, false);
        g.drawString(font, "Cartes, carte d'identité, puce", titleLabelX + font.width(title) + 6, titleLabelY, MUTED, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
