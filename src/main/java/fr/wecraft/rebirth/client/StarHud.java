package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import fr.wecraft.rebirth.nav.StarHazard;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Alerte visuelle de proximité stellaire : voile orange qui s'épaissit, puis rouge clignotant. */
public class StarHud implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        PlanetsPayload data = ClientPlanets.current;
        if (!mc.level.dimension().location().toString().equals(data.dimension())) return;
        Vec3 p = mc.player.position();
        double q = Double.MAX_VALUE;
        for (PlanetsPayload.Visual v : data.planets()) {
            if (!"star".equals(v.style())) continue;
            net.minecraft.world.phys.Vec3 c = data.framed() && ClientShipPose.ready() ? ClientShipPose.world(v.x(), v.y(), v.z(), 0) : new net.minecraft.world.phys.Vec3(v.x(), v.y(), v.z());
            q = Math.min(q, Math.sqrt(p.distanceToSqr(c)) / Math.max(50, v.size() / 2));
        }
        if (q >= StarHazard.WARN) return;
        int w = g.guiWidth(), h = g.guiHeight();
        double k = Math.min(1, (StarHazard.WARN - q) / (StarHazard.WARN - StarHazard.LETHAL));
        long t = mc.level.getGameTime();
        boolean red = q < StarHazard.ALERT;
        float pulse = red ? 0.75f + 0.25f * (float) Math.sin(t * 0.6) : 1f;
        int a = (int) (Math.min(200, 30 + 170 * k) * pulse);
        int col = red ? 0xFF2A10 : 0xFF9A30;
        // Voile sur les bords (plus épais quand on approche)
        int band = (int) (h * (0.08 + 0.32 * k));
        for (int i = 0; i < band; i += 2) {
            int al = (int) (a * (1 - i / (double) band));
            int c = (al << 24) | col;
            g.fill(0, i, w, i + 2, c);
            g.fill(0, h - i - 2, w, h - i, c);
            g.fill(i, 0, i + 2, h, c);
            g.fill(w - i - 2, 0, w - i, h, c);
        }
        if (q < StarHazard.LETHAL) g.fill(0, 0, w, h, ((int) (90 * pulse) << 24) | 0xFF5020);
        Component msg = Component.translatable(q < StarHazard.LETHAL ? "star.rebirth.hud_lethal" : red ? "star.rebirth.hud_alert" : "star.rebirth.hud_warn");
        int tw = mc.font.width(msg);
        g.drawString(mc.font, msg, (w - tw) / 2, h / 5, red ? 0xFFFF4030 : 0xFFFFC060, true);
    }
}
