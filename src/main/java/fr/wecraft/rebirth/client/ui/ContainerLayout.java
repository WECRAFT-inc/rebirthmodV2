package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.gravitycore.mixin.SlotPosAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Coffres, caisses, boîtes, distributeurs et entonnoirs remis en page comme l'inventaire : contenu en haut (ou à gauche
 * pour un grand coffre sur un petit écran), puis le sac et la ceinture, cases espacées, titres et filets.
 */
public final class ContainerLayout {
    private ContainerLayout() {}

    private static final int STEP = 20, PAD = 11, HEAD = 26;

    /** Géométrie d'un contenant : nombre de colonnes et de lignes du contenu, disposition, taille, origines. */
    private record Geo(int cols, int rows, boolean side, int w, int h, int cx, int cy, int bx, int by) {}

    static boolean handles(AbstractContainerScreen<?> s) {
        return fr.wecraft.rebirth.client.ContainerStyle.enabledPublic() && (s instanceof ContainerScreen || s instanceof ShulkerBoxScreen || s instanceof DispenserScreen || s instanceof HopperScreen);
    }

    private static List<Slot> content(AbstractContainerScreen<?> s) {
        List<Slot> l = new ArrayList<>();
        for (Slot x : s.getMenu().slots) if (!(x.container instanceof Inventory)) l.add(x);
        return l;
    }

    private static Geo geo(AbstractContainerScreen<?> s, int screenH) {
        int n = content(s).size(), cols = s instanceof DispenserScreen ? 3 : s instanceof HopperScreen ? 5 : 9, rows = Math.max(1, (n + cols - 1) / cols);
        int bag = 9 * STEP - 2, cw = cols * STEP - 2, bagH = 15 + 3 * STEP + 6 + STEP + 8;
        int tall = HEAD + rows * STEP + 4 + bagH;
        boolean side = tall > screenH - 24;
        if (side) return new Geo(cols, rows, true, PAD + cw + 14 + bag + PAD, HEAD + Math.max(rows * STEP + 6, bagH), PAD, HEAD, PAD + cw + 14, HEAD);
        return new Geo(cols, rows, false, bag + 2 * PAD, tall, PAD + (bag - cw) / 2, HEAD, PAD, HEAD + rows * STEP + 4 + 13);
    }

    private static void setInt(Object o, String f, int v) {
        try { var fld = AbstractContainerScreen.class.getDeclaredField(f); fld.setAccessible(true); fld.setInt(o, v); } catch (ReflectiveOperationException ignored) {}
    }

    static void move(Slot s, int x, int y) { ((SlotPosAccessor) s).rebirth$setX(x); ((SlotPosAccessor) s).rebirth$setY(y); }

    /** Place une case du sac ou de la ceinture : sac en (x, y), ceinture sous un petit écart. */
    static void bag(Slot s, int x, int y) {
        int k = s.getContainerSlot();
        if (k < 9) move(s, x + k * STEP, y + 3 * STEP + 5);
        else if (k < 36) move(s, x + (k - 9) % 9 * STEP, y + (k - 9) / 9 * STEP);
    }

    public static void onInitPre(ScreenEvent.Init.Pre e) {
        if (!(e.getScreen() instanceof AbstractContainerScreen<?> s) || !handles(s)) return;
        Geo q = geo(s, e.getScreen().height);
        setInt(s, "imageWidth", q.w()); setInt(s, "imageHeight", q.h());
        List<Slot> c = content(s);
        for (int i = 0; i < c.size(); i++) move(c.get(i), q.cx() + i % q.cols() * STEP, q.cy() + i / q.cols() * STEP);
        int by = q.by() + (q.side() ? 0 : 0);
        for (Slot x : s.getMenu().slots) {
            if (!(x.container instanceof Inventory)) continue;
            int k = x.getContainerSlot();
            if (k < 9) move(x, q.bx() + k * STEP, by + 3 * STEP + 6);
            else if (k < 36) move(x, q.bx() + (k - 9) % 9 * STEP, by + (k - 9) / 9 * STEP);
        }
    }

    public static boolean background(ContainerScreenEvent.Render.Background e) {
        AbstractContainerScreen<?> s = e.getContainerScreen();
        if (!handles(s)) return false;
        GuiGraphics g = e.getGuiGraphics();
        Font f = Minecraft.getInstance().font;
        Geo q = geo(s, s.height);
        int x = s.getGuiLeft(), y = s.getGuiTop();
        float px = Math.max(1f, Gfx.scale() * 0.4f);
        Hud.window(g, x, y, q.w(), q.h());
        Hud.title(g, f, s.getTitle().getString().toUpperCase(java.util.Locale.ROOT), x + PAD, y + 8, Hud.CY);
        if (q.side()) {
            InventoryLayout.section(g, f, "SAC", x + q.bx(), y + 8, x + q.w() - PAD);
            Gfx.line(g, x + q.bx() - 8, y + 10, x + q.bx() - 8, y + q.h() - 10, px, 0x405FD6E6, 0x105FD6E6);
        } else {
            Gfx.line(g, x + PAD, y + 19.5f, x + q.w() - PAD, y + 19.5f, px, 0xA05FD6E6, 0x005FD6E6);
            InventoryLayout.section(g, f, "SAC", x + q.bx() - 1, y + q.by() - 12, x + q.w() - PAD);
        }
        float ly = y + q.by() + 3 * STEP + 1;
        Gfx.line(g, x + q.bx(), ly, x + q.bx() + 9 * STEP - 2, ly, px, 0x605FD6E6, 0x105FD6E6);
        for (Slot sl : s.getMenu().slots) if (sl.isActive()) Hud.cell(g, x + sl.x - 1, y + sl.y - 1, 18, false);
        return true;
    }
}
