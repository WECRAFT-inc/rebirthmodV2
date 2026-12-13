package fr.wecraft.rebirth.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** /interface : glisser les jauges et le panneau d'environnement, choisir le style et la barre d'outils escamotable. */
public class HudLayoutScreen extends Screen {
    private int drag = -1, offX, offY;
    private double gx, gy, ax, ay;
    private boolean rebirth, autohide, inv;

    public HudLayoutScreen() {
        super(Component.literal("Interface Rebirth"));
        gx = RebirthClientConfig.GAUGES_X.get(); gy = RebirthClientConfig.GAUGES_Y.get();
        ax = RebirthClientConfig.ALERTS_X.get(); ay = RebirthClientConfig.ALERTS_Y.get();
        rebirth = RebirthClientConfig.HUD_REBIRTH.get(); autohide = RebirthClientConfig.HOTBAR_AUTOHIDE.get(); inv = RebirthClientConfig.REBIRTH_INVENTORIES.get();
    }

    @Override
    protected void init() {
        int cx = width / 2, y = height / 2 - 30;
        addRenderableWidget(Button.builder(label("Jauges", rebirth ? "Rebirth" : "classiques"), b -> { rebirth = !rebirth; b.setMessage(label("Jauges", rebirth ? "Rebirth" : "classiques")); })
                .bounds(cx - 100, y, 200, 20).build());
        addRenderableWidget(Button.builder(label("Barre d'outils", autohide ? "se cache" : "toujours visible"), b -> { autohide = !autohide; b.setMessage(label("Barre d'outils", autohide ? "se cache" : "toujours visible")); })
                .bounds(cx - 100, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(label("Inventaires", inv ? "style Rebirth" : "classiques"), b -> { inv = !inv; b.setMessage(label("Inventaires", inv ? "style Rebirth" : "classiques")); })
                .bounds(cx - 100, y + 48, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Positions par défaut"), b -> { gx = gy = -1; ax = ay = 0; }).bounds(cx - 100, y + 72, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Terminé").withStyle(ChatFormatting.AQUA), b -> onClose()).bounds(cx - 100, y + 100, 200, 20).build());
    }

    private static Component label(String what, String v) { return Component.literal(what + " : " + v); }

    private int[] gaugesRect() {
        var l = RebirthHud.gauges(Minecraft.getInstance().player);
        int[] s = RebirthHud.size(font, Math.max(3, l.size()));
        int x, y;
        if (gx < 0 || gy < 0) { x = Math.min(width - s[0] - 4, width / 2 + 96); y = height - s[1] - 3; }
        else { x = (int) Math.round(gx * (width - s[0])); y = (int) Math.round(gy * (height - s[1])); }
        return new int[]{x, y, s[0], s[1]};
    }

    private int[] alertsRect() {
        int w = 130, h = 58;
        return new int[]{(int) Math.round(ax * (width - w)), (int) Math.round(ay * (height - h)), w, h};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, Component.literal("Glissez les panneaux à la souris").withStyle(ChatFormatting.GRAY), width / 2, height / 2 - 48, 0xFFFFFF);
        int[] a = alertsRect(), b = gaugesRect();
        RebirthHud.panel(g, a[0], a[1], a[2], a[3]);
        g.drawString(font, "ENVIRONNEMENT", a[0] + 6, a[1] + 5, RebirthHud.TEXT, false);
        g.drawString(font, "Pression, O₂, CO₂,", a[0] + 6, a[1] + 18, RebirthHud.DIM, false);
        g.drawString(font, "gravité, alertes", a[0] + 6, a[1] + 30, RebirthHud.DIM, false);
        var l = RebirthHud.gauges(Minecraft.getInstance().player);
        if (l.size() < 3) l = List.of(new RebirthHud.Gauge("FAIM", 0.8, 0xFFE0A030, "16"), new RebirthHud.Gauge("O₂ COMBI", 0.6, 0xFF50C8FF, "60 %"), new RebirthHud.Gauge("BATTERIE", 0.9, 0xFF7CF07C, "90 %"));
        RebirthHud.draw(g, font, l, b[0], b[1], 0);
        for (int[] r : new int[][]{a, b}) g.renderOutline(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 0x80FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int[] a = alertsRect(), b = gaugesRect();
        if (in(a, mx, my)) { drag = 0; offX = (int) mx - a[0]; offY = (int) my - a[1]; return true; }
        if (in(b, mx, my)) { drag = 1; offX = (int) mx - b[0]; offY = (int) my - b[1]; return true; }
        return false;
    }

    private static boolean in(int[] r, double x, double y) { return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]; }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (drag < 0) return super.mouseDragged(mx, my, button, dx, dy);
        int[] r = drag == 0 ? alertsRect() : gaugesRect();
        double fx = Math.max(0, Math.min(1, (mx - offX) / Math.max(1, width - r[2]))), fy = Math.max(0, Math.min(1, (my - offY) / Math.max(1, height - r[3])));
        if (drag == 0) { ax = fx; ay = fy; } else { gx = fx; gy = fy; }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) { drag = -1; return super.mouseReleased(mx, my, button); }

    @Override
    public void onClose() {
        RebirthClientConfig.GAUGES_X.set(gx); RebirthClientConfig.GAUGES_Y.set(gy);
        RebirthClientConfig.ALERTS_X.set(ax); RebirthClientConfig.ALERTS_Y.set(ay);
        RebirthClientConfig.HUD_REBIRTH.set(rebirth); RebirthClientConfig.HOTBAR_AUTOHIDE.set(autohide); RebirthClientConfig.REBIRTH_INVENTORIES.set(inv);
        RebirthClientConfig.SPEC.save();
        super.onClose();
    }

    @Override public boolean isPauseScreen() { return false; }
}
