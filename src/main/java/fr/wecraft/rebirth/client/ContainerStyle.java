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

    public static boolean enabledPublic() { return enabled(); }
    static boolean enabled() { return !RebirthClientConfig.SPEC.isLoaded() || RebirthClientConfig.REBIRTH_INVENTORIES.get(); }

    static boolean styled(AbstractContainerScreen<?> s) {
        return s instanceof InventoryScreen || s instanceof CraftingScreen || s instanceof ContainerScreen || s instanceof ShulkerBoxScreen
                || s instanceof DispenserScreen || s instanceof HopperScreen;
    }

    static final int BG = 0xF4060E14, CY = 0xFF62E6F2, CY_SOFT = 0x6062E6F2, CELL = 0xB00A141B, LABEL = 0xFF62E6F2;

    /** Cache les titres d'origine (on dessine les nôtres, en capitales cyan). */
    public static void onInit(net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) {
        if (!enabled() || !(e.getScreen() instanceof AbstractContainerScreen<?> s) || !styled(s) && !fr.wecraft.rebirth.client.ui.MachineStyle.handles(s)) return;
        try {
            for (String f : new String[]{"titleLabelY", "inventoryLabelY"}) {
                var fld = AbstractContainerScreen.class.getDeclaredField(f);
                fld.setAccessible(true);
                LABEL_Y.put(s.getClass().getName() + f, fld.getInt(s));
                fld.setInt(s, -10000);
            }
        } catch (ReflectiveOperationException ignored) {}
    }
    private static final java.util.Map<String, Integer> LABEL_Y = new java.util.HashMap<>();

    public static void onBackground(ContainerScreenEvent.Render.Background e) {
        AbstractContainerScreen<?> s = e.getContainerScreen();
        if (!enabled() || !styled(s)) return;
        if (fr.wecraft.rebirth.client.ui.InventoryLayout.background(e) || fr.wecraft.rebirth.client.ui.ContainerLayout.background(e)) return;
        GuiGraphics g = e.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        int x = s.getGuiLeft(), y = s.getGuiTop(), w = s.getXSize(), h = s.getYSize();
        panel(g, x, y, w, h);
        // en-tête : titre et remplissage du sac
        String head = s instanceof InventoryScreen ? "INVENTAIRE" : s.getTitle().getString().toUpperCase(java.util.Locale.ROOT);
        spaced(g, font, head, x + 2, y - 12, LABEL);
        fr.wecraft.rebirth.client.ui.Gfx.line(g, x, y - 2, x + w, y - 2, Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f), 0xB05FD6E6, 0x005FD6E6);
        // emplacements
        Slot hot = null, main = null;
        for (Slot sl : s.getMenu().slots) {
            if (!sl.isActive()) continue;
            boolean big = sl.index == 0 && (s instanceof InventoryScreen || s instanceof CraftingScreen);
            cell(g, x + sl.x - 1, y + sl.y - 1, big);
            if (sl.container instanceof net.minecraft.world.entity.player.Inventory) {
                int k = sl.getContainerSlot();
                if (k < 9 && hot == null) hot = sl;
                if (k >= 9 && k < 36 && main == null) main = sl;
            }
        }
        // étiquettes de sections
        if (main != null) small(g, font, "SAC", x + main.x + 163, y + main.y + 1);
        if (hot != null && main != null) {
            int ly = y + hot.y - 3;
            g.fill(x + hot.x - 1, ly, x + hot.x + 161, ly + 1, CY_SOFT);
            small(g, font, "CEINTURE", x + hot.x + 163, y + hot.y + 1);
        }
        if (s instanceof InventoryScreen || s instanceof CraftingScreen) {
            Slot result = s.getMenu().slots.get(0);
            arrow(g, x + result.x - 26, y + result.y + 4);
            Slot first = s.getMenu().slots.get(1);
            spaced(g, font, "FABRICATION", x + first.x - 1, y + first.y - 11, LABEL);
        } else if (!(s instanceof InventoryScreen)) {
            Slot c0 = s.getMenu().slots.isEmpty() ? null : s.getMenu().slots.get(0);
            if (c0 != null && !(c0.container instanceof net.minecraft.world.entity.player.Inventory)) spaced(g, font, "CONTENU", x + c0.x - 1, y + c0.y - 11, LABEL);
        }
        if (s instanceof InventoryScreen && Minecraft.getInstance().player != null) {
            int x0 = x + 26, y0 = y + 8, x1 = x + 75, y1 = y + 78;
            g.fill(x0, y0, x1, y1, 0xC0050B10);
            for (int yy = y0 + 2; yy < y1; yy += 3) g.fill(x0, yy, x1, yy + 1, 0x1262E6F2);
            brackets(g, x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, 5, CY_SOFT);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, 30, 0.0625f, e.getMouseX(), e.getMouseY(), Minecraft.getInstance().player);
            // équipement Rebirth : étiquettes
            for (Slot sl : s.getMenu().slots) {
                int gi = fr.wecraft.rebirth.health.Gear.gearIndex(sl);
                if (gi < 0 || !sl.isActive() || sl.x < -100) continue;
                if (sl.hasItem()) continue;
                String t = gi == fr.wecraft.rebirth.health.Gear.CHIP ? "PUCE" : "O₂";
                g.pose().pushPose(); g.pose().translate(x + sl.x + 8 - font.width(t) * 0.3f, y + sl.y + 5.5f, 0); g.pose().scale(0.6f, 0.6f, 1);
                g.drawString(font, t, 0, 0, 0xFF6F8794, false);
                g.pose().popPose();
            }
        }
    }

    /** Remplissage du sac, dessiné au premier plan (rien ne passe par-dessus). */
    public static void onForeground(ContainerScreenEvent.Render.Foreground e) {
        AbstractContainerScreen<?> s = e.getContainerScreen();
        var pl = Minecraft.getInstance().player;
        if (true) return;   // compteur « x / 36 » retiré (demande de l'utilisateur)
        if (!enabled() || !styled(s) || pl == null || s instanceof InventoryScreen) return;
        int used = 0;
        for (var st : pl.getInventory().items) if (!st.isEmpty()) used++;
        String c = used + " / " + pl.getInventory().items.size();
        var font = Minecraft.getInstance().font;
        e.getGuiGraphics().drawString(font, c, s.getXSize() - 2 - font.width(c), -12, 0xFFA8BCC6, false);
    }

    /** Fond nuit translucide à crochets cyan aux coins (style des écrans de bord). */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        float px = Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f);
        fr.wecraft.rebirth.client.ui.Gfx.glow(g, x - 5, y - 17, w + 10, h + 22, 7, 0x205FD6E6, 7);
        fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x - 5, y - 17, w + 10, h + 22, 7, 0x880C1720, 0xA0050A0E);
        fr.wecraft.rebirth.client.ui.Gfx.roundStroke(g, x - 5, y - 17, w + 10, h + 22, 7, px, 0x605FD6E6);
        fr.wecraft.rebirth.client.ui.Hud.brackets(g, x - 8, y - 20, w + 16, h + 28, 11, CY);
    }

    static void brackets(GuiGraphics g, int x, int y, int w, int h, int l, int c) {
        g.fill(x, y, x + l, y + 1, c); g.fill(x, y, x + 1, y + l, c);
        g.fill(x + w - l, y, x + w, y + 1, c); g.fill(x + w - 1, y, x + w, y + l, c);
        g.fill(x, y + h - 1, x + l, y + h, c); g.fill(x, y + h - l, x + 1, y + h, c);
        g.fill(x + w - l, y + h - 1, x + w, y + h, c); g.fill(x + w - 1, y + h - l, x + w, y + h, c);
    }

    static void small(GuiGraphics g, net.minecraft.client.gui.Font f, String s, int x, int y) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(0.6f, 0.6f, 1);
        fr.wecraft.rebirth.client.ui.Gfx.text(g, f, s, 0, 0, LABEL, true);
        g.pose().popPose();
    }

    static void spaced(GuiGraphics g, net.minecraft.client.gui.Font f, String s, int x, int y, int c) {
        int cx = x;
        fr.wecraft.rebirth.client.ui.Hud.title(g, f, s, x, y, c);
    }

    static void cell(GuiGraphics g, int x, int y, boolean big) {
        int s = 18;
        if (big) { x -= 3; y -= 3; s = 24; }
        fr.wecraft.rebirth.client.ui.Hud.cell(g, x, y, s, big);
    }

    static void arrow(GuiGraphics g, int x, int y) {
        g.fill(x, y + 3, x + 12, y + 5, CY_SOFT);
        for (int i = 0; i < 5; i++) g.fill(x + 12 + i, y + i - 1, x + 13 + i, y + 9 - i, CY_SOFT);
    }

    /** Infobulles : fond nuit, bordure cyan. */
    public static void onTooltip(RenderTooltipEvent.Color e) {
        if (!enabled()) return;
        e.setBackground(0xF0081016);
        e.setBorderStart(0xC02FA9B8);
        e.setBorderEnd(0x602FA9B8);
    }
}
