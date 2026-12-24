package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.client.ContainerStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Fours, enclume, table de forge, meule, scie, cartographie, métier à tisser, enchantement, alambic et fabricateur au
 * style de verre du vaisseau. Les emplacements gardent leur place d'origine (boutons et zones cliquables compris) :
 * seule la planche grise est remplacée, avec un tracé qui explique la machine (entrée, combustible, résultat).
 */
public final class MachineStyle {
    private MachineStyle() {}
    private static final int CY = 0xFF5FD6E6, DIM = 0x485FD6E6, SOFT = 0x285FD6E6;

    public static boolean handles(AbstractContainerScreen<?> s) {
        return ContainerStyle.enabledPublic() && (s instanceof AbstractFurnaceScreen<?> || s instanceof ItemCombinerScreen<?> || s instanceof GrindstoneScreen || s instanceof StonecutterScreen || s instanceof CartographyTableScreen
                || s instanceof LoomScreen || s instanceof EnchantmentScreen || s instanceof BrewingStandScreen || s instanceof CrafterScreen);
    }

    /** Dessine la planche ; renvoie faux si cet écran garde son fond d'origine. */
    public static boolean draw(AbstractContainerScreen<?> s, GuiGraphics g) {
        if (!handles(s)) return false;
        Font f = Minecraft.getInstance().font;
        int x = s.getGuiLeft(), y = s.getGuiTop(), w = s.getXSize(), h = s.getYSize();
        float px = Math.max(1f, Gfx.scale() * 0.4f);
        Hud.window(g, x - 5, y - 19, w + 10, h + 24);
        Hud.title(g, f, s.getTitle().getString().toUpperCase(java.util.Locale.ROOT), x + 7, y - 12, Hud.CY);
        Gfx.line(g, x + 7, y - 0.5f, x + w - 7, y - 0.5f, px, 0xA05FD6E6, 0x005FD6E6);
        Slot main = null, hot = null;
        for (Slot sl : s.getMenu().slots) {
            if (!sl.isActive()) continue;
            boolean bag = sl.container instanceof Inventory;
            Hud.cell(g, x + sl.x - 1, y + sl.y - 1, 18, false);
            if (bag && sl.getContainerSlot() < 9 && hot == null) hot = sl;
            if (bag && sl.getContainerSlot() >= 9 && main == null) main = sl;
        }
        if (main != null) InventoryLayout.section(g, f, "SAC", x + main.x - 1, y + main.y - 11, x + w - 8);
        if (main != null && hot != null) { float ly = y + hot.y - 2.5f; Gfx.line(g, x + hot.x, ly, x + hot.x + 160, ly, px, 0x605FD6E6, 0x105FD6E6); }
        switch (s) {
            case AbstractFurnaceScreen<?> ignored -> { out(g, s, 2); arrow(g, x + 79, y + 34, 23); flame(g, x + 56, y + 36); tag(g, f, "COMBUSTIBLE", x + 50, y + 57); }
            case AnvilScreen ignored -> { out(g, s, 2); plus(g, x + 57, y + 55); arrow(g, x + 103, y + 48, 21); tag(g, f, "NOM", x + 54, y + 24); }
            case SmithingScreen ignored -> { out(g, s, 3); arrow(g, x + 68, y + 49, 21); box(g, x + 121, y + 12, 46, 66); tag(g, f, "", 0, 0); }
            case GrindstoneScreen ignored -> { out(g, s, 2); arrow(g, x + 92, y + 34, 24); }
            case StonecutterScreen ignored -> { out(g, s, 1); box(g, x + 51, y + 14, 66, 56); box(g, x + 118, y + 14, 14, 56); }
            case CartographyTableScreen ignored -> { out(g, s, 2); plus(g, x + 23, y + 42); arrow(g, x + 35, y + 39, 22); box(g, x + 66, y + 12, 68, 68); }
            case LoomScreen ignored -> { out(g, s, 3); box(g, x + 59, y + 12, 58, 58); box(g, x + 118, y + 12, 14, 58); box(g, x + 138, y + 5, 26, 46); }
            case EnchantmentScreen ignored -> { box(g, x + 59, y + 13, 110, 59); }
            case BrewingStandScreen ignored -> { box(g, x + 59, y + 43, 20, 6); for (int i = 0; i < 3; i++) Gfx.line(g, x + 87, y + 34, x + (i == 0 ? 64 : i == 1 ? 87 : 110), y + 50, px * 2, DIM, SOFT); tag(g, f, "ÉNERGIE", x + 26, y + 36); }
            case CrafterScreen ignored -> arrow(g, x + 88, y + 33, 24);
            default -> {}
        }
        return true;
    }

    /** Emplacement du résultat, mis en valeur. */
    private static void out(GuiGraphics g, AbstractContainerScreen<?> s, int i) {
        if (i >= s.getMenu().slots.size()) return;
        Slot r = s.getMenu().slots.get(i); int x = s.getGuiLeft() + r.x - 4, y = s.getGuiTop() + r.y - 4;
        Gfx.glow(g, x, y, 24, 24, 4, 0x205FD6E6, 5); Hud.cell(g, x, y, 24, true);
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h) {
        Gfx.roundRect(g, x, y, w, h, 3, 0x90060B0F, 0x90060B0F); Gfx.roundStroke(g, x, y, w, h, 3, Math.max(1f, Gfx.scale() * 0.4f), DIM);
    }

    /** Flèche fine à pointe ; la progression d'origine se dessine par-dessus. */
    private static void arrow(GuiGraphics g, float x, float y, int w) {
        float cy = y + 8, px = Math.max(1f, Gfx.scale() * 0.5f);
        Gfx.line(g, x + 1, cy, x + w - 4, cy, px * 2, SOFT, CY & 0x88FFFFFF);
        Gfx.line(g, x + w - 8, cy - 5, x + w - 3, cy, px * 2, CY & 0x88FFFFFF, CY & 0x88FFFFFF); Gfx.line(g, x + w - 8, cy + 5, x + w - 3, cy, px * 2, CY & 0x88FFFFFF, CY & 0x88FFFFFF);
    }

    private static void plus(GuiGraphics g, int x, int y) { g.fill(x - 4, y, x + 5, y + 1, 0x885FD6E6); g.fill(x, y - 4, x + 1, y + 5, 0x885FD6E6); }

    private static void flame(GuiGraphics g, int x, int y) {
        float px = Math.max(1f, Gfx.scale() * 0.5f); float[][] p = {{7, 0}, {10, 4}, {9, 6}, {12, 6}, {12, 10}, {9, 13}, {5, 13}, {2, 10}, {2, 6}, {5, 4}, {7, 0}};
        for (int i = 0; i + 1 < p.length; i++) Gfx.line(g, x + p[i][0], y + p[i][1], x + p[i + 1][0], y + p[i + 1][1], px, DIM, DIM);
    }

    private static void tag(GuiGraphics g, Font f, String s, int rx, int y) {
        if (s.isEmpty()) return;
        g.pose().pushPose(); g.pose().translate(rx - f.width(s) * 0.55f, y, 0); g.pose().scale(0.55f, 0.55f, 1); Gfx.text(g, f, s, 0, 0, 0xFF6F98A4, true); g.pose().popPose();
    }
}
