package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.gravitycore.mixin.SlotPosAccessor;
import fr.wecraft.rebirth.health.Gear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Inventaire du joueur entièrement remis en page (refonte du 23/12) : en-tête « INVENTAIRE » avec remplissage du sac et
 * bouton RECETTES ; à gauche l'armure, l'équipier en grand, puce / O₂ / main secondaire ; dessous la fabrication ;
 * à droite le SAC (3 × 9) et la CEINTURE (barre d'outils). Cases espacées, filets fins, crochets cyan.
 */
public final class InventoryLayout {
    private InventoryLayout() {}

    public static final int W = 318, H = 170;
    private static final Map<Slot, int[]> ORIGINAL = new WeakHashMap<>();
    private static ImageButton recipeBtn;
    private static AbstractWidget ourBtn;

    static boolean on() { return fr.wecraft.rebirth.client.ContainerStyle.enabledPublic(); }

    private static void setInt(Object o, String f, int v) {
        try { var fld = AbstractContainerScreen.class.getDeclaredField(f); fld.setAccessible(true); fld.setInt(o, v); } catch (ReflectiveOperationException ignored) {}
    }

    private static void move(Slot s, int x, int y) {
        ORIGINAL.computeIfAbsent(s, k -> new int[]{k.x, k.y});
        ((SlotPosAccessor) s).rebirth$setX(x);
        ((SlotPosAccessor) s).rebirth$setY(y);
    }

    public static void onInitPre(ScreenEvent.Init.Pre e) {
        if (!(e.getScreen() instanceof InventoryScreen s)) return;
        if (on()) { setInt(s, "imageWidth", W); setInt(s, "imageHeight", H); }
        else { setInt(s, "imageWidth", 176); setInt(s, "imageHeight", 166); for (var en : ORIGINAL.entrySet()) { ((SlotPosAccessor) en.getKey()).rebirth$setX(en.getValue()[0]); ((SlotPosAccessor) en.getKey()).rebirth$setY(en.getValue()[1]); } ORIGINAL.clear(); }
    }

    public static void onInitPost(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof InventoryScreen s) || !on()) return;
        for (Slot sl : s.getMenu().slots) {
            int i = sl.index, gi = Gear.gearIndex(sl);
            if (gi == Gear.CHIP) move(sl, 99, 25);
            else if (gi == Gear.LIFEPACK) move(sl, 99, 53);
            else if (i == 0) move(sl, 70, 133);
            else if (i >= 1 && i <= 4) move(sl, 9 + ((i - 1) % 2) * 20, 123 + ((i - 1) / 2) * 20);
            else if (i >= 5 && i <= 8) move(sl, 9, 25 + (i - 5) * 20);
            else if (i >= 9 && i <= 35) move(sl, 131 + ((i - 9) % 9) * 20, 31 + ((i - 9) / 9) * 20);
            else if (i >= 36 && i <= 44) move(sl, 131 + (i - 36) * 20, 113);
            else if (i == 45) move(sl, 99, 85);
        }
        recipeBtn = null;
        for (var w : e.getListenersList()) if (w instanceof ImageButton ib) { recipeBtn = ib; ib.visible = false; }
        ourBtn = new AbstractButton(0, 0, 58, 13, Component.literal("RECETTES")) {
            @Override public void onPress() { if (recipeBtn != null) recipeBtn.onPress(); }
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
                Hud.button(g, Minecraft.getInstance().font, getX(), getY(), width, height, "RECETTES", isHoveredOrFocused(), true, true);
            }
            @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
        };
        e.addListener(ourBtn);
        place(s);
    }

    private static void place(InventoryScreen s) {
        if (ourBtn != null) ourBtn.setPosition(s.getGuiLeft() + W - 8 - 58, s.getGuiTop() + 3);
        if (recipeBtn != null) recipeBtn.visible = false;
    }

    public static void onRenderPre(ScreenEvent.Render.Pre e) {
        if (e.getScreen() instanceof InventoryScreen s && on()) place(s);
    }

    /** Fond de l'inventaire remis en page ; renvoie vrai si dessiné. */
    public static boolean background(ContainerScreenEvent.Render.Background e) {
        if (!(e.getContainerScreen() instanceof InventoryScreen s) || !on()) return false;
        GuiGraphics g = e.getGuiGraphics();
        Font f = Minecraft.getInstance().font;
        int x = s.getGuiLeft(), y = s.getGuiTop();
        g.fill(x, y, x + W, y + H, 0xFF060C11);
        Hud.brackets(g, x - 3, y - 3, W + 6, H + 6, 11, Hud.CY);
        // en-tête
        Hud.title(g, f, "INVENTAIRE", x + 8, y + 6, Hud.CY);
        var pl = Minecraft.getInstance().player;
        if (pl != null) {
            int used = 0;
            for (var st : pl.getInventory().items) if (!st.isEmpty()) used++;
            String c = used + " / " + pl.getInventory().items.size();
            g.drawString(f, c, x + W - 8 - 58 - 8 - f.width(c), y + 6, 0xFFB4C6CF, false);
        }
        g.fill(x + 8, y + 18, x + W - 8, y + 19, 0x505FD6E6);
        // équipier
        int x0 = x + 30, y0 = y + 23, x1 = x + 92, y1 = y + 103;
        g.fill(x0, y0, x1, y1, 0xA0030709);
        for (int yy = y0 + 2; yy < y1; yy += 3) g.fill(x0 + 1, yy, x1 - 1, yy + 1, 0x0E5FD6E6);
        Hud.brackets(g, x0, y0, x1 - x0, y1 - y0, 6, Hud.CY_SOFT);
        if (pl != null) InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0 + 4, x1, y1, 27, 0.0625f, e.getMouseX(), e.getMouseY(), pl);
        // sections
        Hud.title(g, f, "SAC", x + 130, y + 21 - 1, Hud.CY);
        Hud.title(g, f, "CEINTURE", x + 130, y + 103 - 1, Hud.CY);
        Hud.title(g, f, "FABRICATION", x + 8, y + 111, Hud.CY);
        // cases
        for (Slot sl : s.getMenu().slots) {
            if (!sl.isActive() || sl.x < -100) continue;
            boolean big = sl.index == 0;
            int cxp = x + sl.x - 1, cyp = y + sl.y - 1, sz = 18;
            if (big) { cxp -= 3; cyp -= 3; sz = 24; }
            g.fill(cxp, cyp, cxp + sz, cyp + sz, 0xB0091117);
            Hud.outline(g, cxp, cyp, sz, sz, big ? Hud.CY : 0x709FB4BE);
            int gi = Gear.gearIndex(sl);
            if (gi >= 0) {
                String t = gi == Gear.CHIP ? "PUCE" : "O₂";
                g.drawString(f, t, x + sl.x + 8 - f.width(t) / 2, y + sl.y + 19, 0xFFB4C6CF, false);
            }
        }
        // flèche de fabrication
        int ax = x + 50, ay = y + 137;
        g.fill(ax, ay + 3, ax + 10, ay + 4, Hud.CY_SOFT);
        for (int i = 0; i < 4; i++) g.fill(ax + 10 + i, ay + i, ax + 11 + i, ay + 7 - i, Hud.CY_SOFT);
        return true;
    }
}
