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
 * à droite le SAC (3 × 9), la CEINTURE (barre d'outils) et les COMPAGNONS. Cases espacées, filets fins, crochets cyan.
 */
public final class InventoryLayout {
    private InventoryLayout() {}

    public static final int W = 318, H = 190;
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
        setInt(s, "topPos", Math.max(5, Math.min((s.height - H) / 2, s.height - 46 - H)));   // petit écran : la fenêtre monte pour laisser voir les jauges du bas
        for (Slot sl : s.getMenu().slots) {
            int i = sl.index, gi = Gear.gearIndex(sl);
            if (gi == Gear.CHIP) move(sl, 99, 25);
            else if (gi == Gear.LIFEPACK) move(sl, 99, 63);
            else if (i == 0) move(sl, 70, 153);
            else if (i >= 1 && i <= 4) move(sl, 9 + ((i - 1) % 2) * 20, 143 + ((i - 1) / 2) * 20);
            else if (i >= 5 && i <= 8) move(sl, 9, 25 + (i - 5) * 25);
            else if (i >= 9 && i <= 35) move(sl, 131 + ((i - 9) % 9) * 20, 31 + ((i - 9) / 9) * 20);
            else if (i >= 36 && i <= 44) move(sl, 131 + (i - 36) * 20, 113);
            else if (i == 45) move(sl, 99, 100);
        }
        recipeBtn = null;
        for (var w : e.getListenersList()) if (w instanceof ImageButton ib) { recipeBtn = ib; ib.visible = false; }
        ourBtn = new AbstractButton(0, 0, 16, 13, Component.literal("Recettes")) {
            @Override public void onPress() { if (recipeBtn != null) recipeBtn.onPress(); }
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
                boolean h = isHoveredOrFocused();
                Hud.button(g, Minecraft.getInstance().font, getX(), getY(), width, height, "", h, true, true);
                book(g, getX() + 3.5f, getY() + 2.5f, h ? 0xFFFFFFFF : Hud.CY);
                if (h) g.renderTooltip(Minecraft.getInstance().font, Gfx.ui("Recettes"), mx, my);
            }
            @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
        };
        e.addListener(ourBtn);
        place(s);
    }

    private static void place(InventoryScreen s) {
        if (ourBtn != null) ourBtn.setPosition(s.getGuiLeft() + 8 + Hud.titleWidth(Minecraft.getInstance().font, "FABRICATION") + 7, s.getGuiTop() + 128);
        if (recipeBtn != null) recipeBtn.visible = false;
    }

    public static void onRenderPre(ScreenEvent.Render.Pre e) {
        if (e.getScreen() instanceof InventoryScreen s && on()) place(s);
    }

    /** Petit livre ouvert (icône des recettes). */
    static void book(GuiGraphics g, float x, float y, int c) {
        float px = Math.max(1f, Gfx.scale() * 0.45f);
        float s = Gfx.begin(g);
        float X = x * s, Y = y * s, w = 9 * s, h = 7.5f * s, m = X + w / 2;
        Gfx.strokePx(g, new float[]{m, X + 0.2f * s, X + 0.2f * s, m}, new float[]{Y + 1.2f * s, Y, Y + h - 1.2f * s, Y + h}, false, px, c, c);
        Gfx.strokePx(g, new float[]{m, X + w - 0.2f * s, X + w - 0.2f * s, m}, new float[]{Y + 1.2f * s, Y, Y + h - 1.2f * s, Y + h}, false, px, c, c);
        Gfx.strokePx(g, new float[]{m, m}, new float[]{Y + 1.2f * s, Y + h}, false, px, c, c);
        Gfx.end(g);
    }

    /** Fond de l'inventaire remis en page ; renvoie vrai si dessiné. */
    public static boolean background(ContainerScreenEvent.Render.Background e) {
        if (!(e.getContainerScreen() instanceof InventoryScreen s) || !on()) return false;
        GuiGraphics g = e.getGuiGraphics();
        Font f = Minecraft.getInstance().font;
        int x = s.getGuiLeft(), y = s.getGuiTop();
        float px = Math.max(1f, Gfx.scale() * 0.4f);
        // verre sombre arrondi, lueur, filet, crochets
        Gfx.glow(g, x, y, W, H, 8, 0x205FD6E6, 8);
        Gfx.roundRect(g, x, y, W, H, 8, 0x880C1720, 0xA0050A0E);
        Gfx.roundStroke(g, x, y, W, H, 8, px, 0x605FD6E6);
        Gfx.line(g, x + 14, y + 1.2f, x + W - 14, y + 1.2f, px, 0x00FFFFFF, 0x30FFFFFF);
        Hud.brackets(g, x - 3, y - 3, W + 6, H + 6, 12, Hud.CY);
        // en-tête
        Hud.title(g, f, "INVENTAIRE", x + 10, y + 6, Hud.CY);
        Gfx.line(g, x + 8, y + 18, x + W / 2f, y + 18, px, 0x005FD6E6, 0xB05FD6E6);
        Gfx.line(g, x + W / 2f, y + 18, x + W - 8, y + 18, px, 0xB05FD6E6, 0x005FD6E6);
        // équipier dans son cadre
        int x0 = x + 30, y0 = y + 23, x1 = x + 92, y1 = y + 122;
        Gfx.roundRect(g, x0, y0, x1 - x0, y1 - y0, 4, 0x3814323C, 0x20050A0E);
        for (int yy = y0 + 3; yy < y1 - 2; yy += 3) Gfx.line(g, x0 + 3, yy, x1 - 3, yy, Math.max(1f, Gfx.scale() * 0.25f), 0x0C5FD6E6, 0x0C5FD6E6);
        Gfx.roundStroke(g, x0, y0, x1 - x0, y1 - y0, 4, px, 0x405FD6E6);
        Gfx.line(g, x0 + 10, y1 - 8.5f, x1 - 10, y1 - 8.5f, px, 0x005FD6E6, 0x605FD6E6);
        var pl = Minecraft.getInstance().player;
        if (pl != null) InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0 + 4, x1, y1, 33, 0.0625f, e.getMouseX(), e.getMouseY(), pl);
        // sections : titre + filet
        section(g, f, "SAC", x + 130, y + 21, x + W - 9);
        section(g, f, "CEINTURE", x + 130, y + 103, x + W - 9);
        section(g, f, "FABRICATION", x + 8, y + 131, x + 112);
        section(g, f, fr.wecraft.rebirth.client.monde.Compagnie.ia() ? "PROJECTION" : "COMPAGNONS", x + 130, y + 138, x + W - 9 - fr.wecraft.rebirth.client.monde.Compagnie.marge());
        // cases
        for (Slot sl : s.getMenu().slots) {
            if (!sl.isActive() || sl.x < -100) continue;
            boolean big = sl.index == 0;
            float cxp = x + sl.x - 1, cyp = y + sl.y - 1, sz = 18;
            if (big) { cxp -= 3; cyp -= 3; sz = 24; }
            Hud.cell(g, cxp, cyp, sz, big);
        }
        // flèche de fabrication
        float ax = x + 50, ay = y + 160.5f;
        Gfx.line(g, ax, ay, ax + 12, ay, px * 1.2f, 0x205FD6E6, Hud.CY);
        Gfx.line(g, ax + 9, ay - 3, ax + 12.4f, ay, px * 1.2f, Hud.CY, Hud.CY);
        Gfx.line(g, ax + 9, ay + 3, ax + 12.4f, ay, px * 1.2f, Hud.CY, Hud.CY);
        fr.wecraft.rebirth.client.monde.Compagnie.dessiner(g, f, s, e.getMouseX(), e.getMouseY());
        return true;
    }

    static void section(GuiGraphics g, Font f, String t, int x, int y, int x1) {
        Hud.title(g, f, t, x, y, 0xFF9FE4EE);
        int tw = Hud.titleWidth(f, t) + (t.equals("FABRICATION") ? 24 : 0);
        Gfx.line(g, x + tw + 6, y + 4.5f, x1, y + 4.5f, Math.max(1f, Gfx.scale() * 0.35f), 0x505FD6E6, 0x005FD6E6);
    }
}
