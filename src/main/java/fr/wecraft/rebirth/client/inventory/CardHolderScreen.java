package fr.wecraft.rebirth.client.inventory;

import fr.wecraft.rebirth.door.reader.CardHolderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Porte-carte ouvert : une rangée de 8 cases sombres au-dessus de l'inventaire. */
public class CardHolderScreen extends AbstractContainerScreen<CardHolderMenu> {
    private static final int BG = 0xF00B141B, EDGE = 0xFF62E6F2, CELL = 0xFF16222C, CELL_EDGE = 0xFF2D4352, MUTED = 0xFF8FA3B0;

    public CardHolderScreen(CardHolderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 133;
        inventoryLabelY = 40;
        titleLabelY = 7;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, BG);
        g.fill(x, y, x + imageWidth, y + 1, EDGE);
        g.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF2D4352);
        g.fill(x, y, x + 1, y + imageHeight, 0xFF2D4352);
        g.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF2D4352);
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            boolean card = s.index < fr.wecraft.rebirth.door.reader.CardHolderItem.CAPACITY;
            g.fill(sx, sy, sx + 18, sy + 18, card ? 0xFF2A4A5A : CELL_EDGE);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, CELL);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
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
