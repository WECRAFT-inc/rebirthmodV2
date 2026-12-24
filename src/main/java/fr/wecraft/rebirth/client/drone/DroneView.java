package fr.wecraft.rebirth.client.drone;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.chip.ChipUi;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.drone.DroneEntity;
import fr.wecraft.rebirth.drone.DronePilots;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Pilotage d'un drone côté client : vue de la caméra, commandes envoyées à chaque tick, affichage de vol. */
public final class DroneView {
    private DroneView() {}

    public static final ResourceLocation LAYER = RebirthMod.id("drone");
    private static DroneEntity drone;
    private static CameraType before = CameraType.FIRST_PERSON;
    private static float yaw, pitch;
    private static byte act;

    public static boolean active() { return drone != null; }

    public static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(fr.wecraft.rebirth.registry.ModEntities.DRONE.get(), DroneRenderer::new));
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(LAYER, DroneView::hud));
        DroneEntity.localView = d -> { var p = Minecraft.getInstance().player; return d == drone && p != null ? new float[]{p.getYRot(), p.getXRot()} : null; };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderHandEvent e) -> { if (active()) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> { if (active()) { e.setSwingHand(false); e.setCanceled(true); } });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening e) -> { if (active() && e.getNewScreen() instanceof PauseScreen) { e.setCanceled(true); act = 2; send(); stop(); } });
    }

    /** Ordre du serveur : prendre les commandes de cette entité, ou les rendre (-1). */
    public static void on(int id) {
        Minecraft mc = Minecraft.getInstance();
        stop();
        if (id < 0 || mc.level == null || mc.player == null || !(mc.level.getEntity(id) instanceof DroneEntity d)) return;
        drone = d;
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        yaw = mc.player.getYRot(); pitch = mc.player.getXRot();
        mc.player.setYRot(d.getYRot()); mc.player.setXRot(10);
        mc.setCameraEntity(d);
    }

    /** Auto-test : affichage de vol sans serveur. */
    public static void forTest(DroneEntity d) { Minecraft mc = Minecraft.getInstance(); drone = d; if (d != null) mc.setCameraEntity(d); else mc.setCameraEntity(mc.player); }

    private static void stop() {
        if (drone == null) return;
        Minecraft mc = Minecraft.getInstance();
        drone = null;
        mc.options.setCameraType(before);
        if (mc.player != null) { mc.player.setYRot(yaw); mc.player.setXRot(pitch); mc.player.yRotO = yaw; mc.player.xRotO = pitch; mc.setCameraEntity(mc.player); }
    }

    private static void send() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var o = mc.options;
        boolean free = mc.screen == null;
        float f = free ? (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0) : 0, s = free ? (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0) : 0, l = free ? (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0) : 0;
        PacketDistributor.sendToServer(new DronePilots.Input(f, s, l, mc.player.getYRot(), mc.player.getXRot(), act));
        act = 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (drone == null) return;
        if (drone.isRemoved() || mc.level == null || mc.player == null || drone.level() != mc.level) { stop(); return; }
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON) mc.options.setCameraType(CameraType.FIRST_PERSON);
        while (mc.options.keyDrop.consumeClick()) act = 1;
        while (mc.options.keyInventory.consumeClick()) act = 2;
        boolean quit = act == 2;
        send();
        if (quit) stop();
    }

    private static void hud(GuiGraphics g, DeltaTracker dt) {
        if (drone == null) return;
        Minecraft mc = Minecraft.getInstance();
        float w = g.guiWidth(), h = g.guiHeight(), px = Math.max(1f, Gfx.scale() * 0.4f);
        int c = 0xD0EAF6FA, m = 34;
        // voiles sombres en haut et en bas : l'affichage reste lisible sur un décor clair
        g.fillGradient(0, 0, (int) w, m + 34, 0xB0000000, 0x00000000); g.fillGradient(0, (int) h - m - 78, (int) w, (int) h - m - 38, 0x00000000, 0xA0000000); g.fillGradient(0, (int) h - m - 38, (int) w, (int) h, 0xA0000000, 0xD0000000);
        Gfx.line(g, w / 2 - 15, h / 2, w / 2 - 4, h / 2, px * 3, 0x70000000, 0x70000000); Gfx.line(g, w / 2 + 4, h / 2, w / 2 + 15, h / 2, px * 3, 0x70000000, 0x70000000); Gfx.line(g, w / 2, h / 2 + 4, w / 2, h / 2 + 12, px * 3, 0x70000000, 0x70000000);
        // cadre et réticule
        for (int k = 0; k < 4; k++) {
            float x = k % 2 == 0 ? m : w - m, y = k < 2 ? m : h - m, dx = k % 2 == 0 ? 18 : -18, dy = k < 2 ? 18 : -18;
            Gfx.line(g, x, y, x + dx, y, px * 1.6f, c, c); Gfx.line(g, x, y, x, y + dy, px * 1.6f, c, c);
        }
        Gfx.line(g, w / 2 - 14, h / 2, w / 2 - 5, h / 2, px, c, c); Gfx.line(g, w / 2 + 5, h / 2, w / 2 + 14, h / 2, px, c, c); Gfx.line(g, w / 2, h / 2 + 5, w / 2, h / 2 + 11, px, c, c);
        // horizon : s'incline avec le drone
        double a = Math.toRadians(drone.bank);
        float ex = (float) Math.cos(a) * 46, ey = (float) Math.sin(a) * 46;
        Gfx.line(g, w / 2 - ex, h / 2 - ey, w / 2 - ex * 0.55f, h / 2 - ey * 0.55f, px, 0x90EAF6FA, 0x90EAF6FA); Gfx.line(g, w / 2 + ex * 0.55f, h / 2 + ey * 0.55f, w / 2 + ex, h / 2 + ey, px, 0x90EAF6FA, 0x90EAF6FA);
        boolean blink = (mc.player.tickCount / 10) % 2 == 0;
        if (blink) ChipUi.dot(g, m + 8, m + 9, ChipUi.RED);
        ChipUi.text(g, "DRONE " + drone.code(), m + 15, m + 6, 0xFFFFFFFF);
        // batterie
        float b = drone.battery();
        int bc = b < 0.15f ? ChipUi.RED : b < 0.35f ? ChipUi.AMB : ChipUi.GREEN;
        String bs = Math.round(b * 100) + " %";
        int bx = Math.round(w) - m - 50;
        ChipUi.text(g, bs, bx - 6 - ChipUi.font().width(bs), m + 6, bc);
        Gfx.roundStroke(g, bx, m + 5, 40, 10, 2.5f, px, 0xD0FFFFFF); Gfx.roundRect(g, bx + 40.5f, m + 8, 2, 4, 1, 0xD0FFFFFF, 0xD0FFFFFF);
        Gfx.roundRect(g, bx + 1.5f, m + 6.5f, 37 * b, 7, 1.5f, bc, bc);
        // distance, altitude, vitesse
        double dist = drone.position().distanceTo(mc.player.position());
        float v = (float) Math.sqrt(drone.distanceToSqr(drone.xo, drone.yo, drone.zo)) * 20;
        String[] rows = {String.format("%.0f m", dist), String.format("%+.0f m", drone.getY() - mc.player.getY()), String.format("%.1f m/s", v)};
        String[] keys = {"Distance", "Altitude", "Vitesse"};
        for (int i = 0; i < 3; i++) {
            int y = Math.round(h) - m - 40 + i * 13;
            ChipUi.caps(g, keys[i], m + 6, y + 1, 0xFFCFE3EA);
            ChipUi.text(g, rows[i], m + 56, y, i == 0 && dist > DroneEntity.RANGE * 0.8 ? ChipUi.RED : 0xFFFFFFFF);
        }
        if (dist > DroneEntity.RANGE * 0.8 && blink) { String s = "SIGNAL FAIBLE : revenez vers vous"; ChipUi.text(g, s, Math.round((w - ChipUi.font().width(s)) / 2), m + 24, ChipUi.RED); }
        // soute
        int cx = Math.round(w) - m - 30, cy = Math.round(h) - m - 30;
        Gfx.roundRect(g, cx, cy, 24, 24, 5, 0x70081016, 0x70081016); Gfx.roundStroke(g, cx, cy, 24, 24, 5, px, 0xB0FFFFFF);
        if (!drone.cargo().isEmpty()) { g.renderItem(drone.cargo(), cx + 4, cy + 4); g.renderItemDecorations(mc.font, drone.cargo(), cx + 4, cy + 4); }
        String drop = ChipUi.key(mc.options.keyDrop) + (drone.cargo().isEmpty() ? " : saisir" : " : lâcher");
        ChipUi.small(g, drop, cx - 6 - ChipUi.smallWidth(drop), cy + 9, 0xFFDCEBF0);
        String keysHelp = "Déplacer · " + ChipUi.key(mc.options.keyJump) + " monter · " + ChipUi.key(mc.options.keyShift) + " descendre · Échap rendre la main";
        ChipUi.small(g, keysHelp, Math.round((w - ChipUi.smallWidth(keysHelp)) / 2), Math.round(h) - m + 8, 0xFFDCEBF0);
    }
}
