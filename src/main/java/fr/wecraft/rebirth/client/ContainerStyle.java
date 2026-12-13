package fr.wecraft.rebirth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/**
 * Inventaires aux couleurs du vaisseau : plaque d'acier brossé à liseré cyan, alvéoles sombres, rivets, écran de
 * l'équipier dans l'inventaire. Dessiné par-dessus le fond d'origine (positions exactes des emplacements du menu),
 * pour l'inventaire, l'établi, les coffres, boîtes de Shulker, distributeurs et entonnoirs. Désactivable (/interface).
 */
public final class ContainerStyle {
    private ContainerStyle() {}

    static final int PLATE = 0xFF7E8995, PLATE_HI = 0xFFB9C3CE, PLATE_LO = 0xFF46505C, EDGE = 0xFF2FA9B8,
            WELL = 0xFF1A2129, WELL_HI = 0xFF5E6A77, WELL_LO = 0xFF0D1217, BOLT = 0xFF5A6471;

    static boolean enabled() { return !RebirthClientConfig.SPEC.isLoaded() || RebirthClientConfig.REBIRTH_INVENTORIES.get(); }

    static boolean styled(AbstractContainerScreen<?> s) {
        return s instanceof InventoryScreen || s instanceof CraftingScreen || s instanceof ContainerScreen || s instanceof ShulkerBoxScreen
                || s instanceof DispenserScreen || s instanceof HopperScreen;
    }

    public static void onBackground(ContainerScreenEvent.Render.Background e) {
        AbstractContainerScreen<?> s = e.getContainerScreen();
        if (!enabled() || !styled(s)) return;
        GuiGraphics g = e.getGuiGraphics();
        int x = s.getGuiLeft(), y = s.getGuiTop(), w = s.getXSize(), h = s.getYSize();
        plate(g, x, y, w, h);
        for (Slot sl : s.getMenu().slots) if (sl.isActive()) well(g, x + sl.x - 1, y + sl.y - 1, sl.index == 0 && (s instanceof InventoryScreen || s instanceof CraftingScreen));
        if (s instanceof InventoryScreen || s instanceof CraftingScreen) {
            Slot result = s.getMenu().slots.get(0);
            arrow(g, x + result.x - 26, y + result.y + 4);
        }
        if (s instanceof InventoryScreen && Minecraft.getInstance().player != null) {
            int x0 = x + 26, y0 = y + 8, x1 = x + 75, y1 = y + 78;
            g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, EDGE);
            g.fill(x0, y0, x1, y1, 0xFF0A1218);
            for (int yy = y0 + 2; yy < y1; yy += 3) g.fill(x0, yy, x1, yy + 1, 0x1A62E6F2);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, 30, 0.0625f, e.getMouseX(), e.getMouseY(), Minecraft.getInstance().player);
        }
    }

    /** Plaque d'acier : biseau, liseré cyan en haut, rivets aux coins. */
    static void plate(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PLATE_LO);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PLATE);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, PLATE_HI);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, PLATE_HI);
        g.fill(x + 3, y + 3, x + w - 3, y + 4, EDGE);
        // brossage horizontal discret
        for (int yy = y + 6; yy < y + h - 2; yy += 2) g.fill(x + 2, yy, x + w - 2, yy + 1, 0x08FFFFFF);
        for (int[] c : new int[][]{{x + 3, y + 6}, {x + w - 6, y + 6}, {x + 3, y + h - 6}, {x + w - 6, y + h - 6}}) {
            g.fill(c[0], c[1], c[0] + 3, c[1] + 3, BOLT);
            g.fill(c[0], c[1], c[0] + 2, c[1] + 1, PLATE_HI);
        }
    }

    static void well(GuiGraphics g, int x, int y, boolean big) {
        int s = 18;
        if (big) { x -= 4; y -= 4; s = 26; }
        g.fill(x, y, x + s, y + s, WELL_LO);
        g.fill(x + 1, y + 1, x + s, y + s, WELL_HI);
        g.fill(x + 1, y + 1, x + s - 1, y + s - 1, WELL);
        if (big) g.renderOutline(x - 1, y - 1, s + 2, s + 2, EDGE);
    }

    static void arrow(GuiGraphics g, int x, int y) {
        g.fill(x, y + 3, x + 12, y + 5, EDGE);
        for (int i = 0; i < 5; i++) g.fill(x + 12 + i, y + i - 1, x + 13 + i, y + 9 - i, EDGE);
    }

    /** Infobulles : fond nuit, bordure cyan. */
    public static void onTooltip(RenderTooltipEvent.Color e) {
        if (!enabled()) return;
        e.setBackground(0xF0081016);
        e.setBorderStart(0xC02FA9B8);
        e.setBorderEnd(0x602FA9B8);
    }
}
