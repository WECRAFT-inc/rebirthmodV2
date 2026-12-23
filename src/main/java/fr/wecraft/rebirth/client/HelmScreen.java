package fr.wecraft.rebirth.client;

import java.util.Locale;

import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.HelmPayload;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Commande de vol du Meridian : poussée par crans de 10 %, virage bâbord / tribord, arrêt ; vitesse, cap, astre le plus proche. */
public class HelmScreen extends Screen {
    private static final int W = 300, H = 200;
    private final BlockPos pos;
    private double throttle, turn;
    private int x0, y0;

    public HelmScreen(BlockPos pos) {
        super(Component.literal("Poste de pilotage"));
        this.pos = pos;
        this.throttle = ClientShipPose.throttle();
        this.turn = ClientShipPose.turn();
    }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        int bw = 88, gap = 6, bx = x0 + (W - bw * 3 - gap * 2) / 2;
        int ty = y0 + 104, ry = y0 + 150;
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("− 10 %"), b -> send(throttle - 0.1, turn)).bounds(bx, ty, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Arrêt").withStyle(ChatFormatting.RED), b -> send(0, 0)).bounds(bx + bw + gap, ty, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("+ 10 %"), b -> send(throttle + 0.1, turn)).bounds(bx + 2 * (bw + gap), ty, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("‹ Bâbord"), b -> send(throttle, Math.max(-1, turn - 0.5))).bounds(bx, ry, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Cap fixe"), b -> send(throttle, 0)).bounds(bx + bw + gap, ry, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Tribord ›"), b -> send(throttle, Math.min(1, turn + 0.5))).bounds(bx + 2 * (bw + gap), ry, bw, 20).build());
    }

    private void send(double t, double r) {
        throttle = Math.max(-0.25, Math.min(1, Math.round(t * 100) / 100.0));
        turn = Math.max(-1, Math.min(1, r));
        PacketDistributor.sendToServer(new HelmPayload(pos, throttle, turn));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x20000000, 0x50000000);
        fr.wecraft.rebirth.client.ui.Hud.window(g, x0, y0, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int tx = x0 + 12, y = y0 + 10;
        fr.wecraft.rebirth.client.ui.Hud.title(g, minecraft.font, "COMMANDE DE VOL", tx, y, fr.wecraft.rebirth.client.ui.Hud.CY);
        y += 16;
        double v = ClientShipPose.speed(), cruise = ClientShipPose.cruise();
        double heading = Math.floorMod(Math.round(Math.toDegrees(ClientShipPose.yaw(pt))), 360);
        g.drawString(font, String.format(Locale.ROOT, "Vitesse : %.1f blocs/s  (%.0f %% de la croisière)", v, cruise == 0 ? 0 : 100 * v / cruise), tx, y, 0xE0E6F0); y += 12;
        g.drawString(font, String.format(Locale.ROOT, "Cap : %03.0f°   virage : %+.1f°/s", heading, Math.toDegrees(ClientShipPose.yawRate())), tx, y, 0xE0E6F0); y += 12;
        g.drawString(font, String.format(Locale.ROOT, "Consigne : poussée %d %%, %s", Math.round(throttle * 100),
                turn < 0 ? "virage bâbord" : turn > 0 ? "virage tribord" : "cap fixe"), tx, y, 0x62E6F2); y += 12;
        g.drawString(font, nearest(pt), tx, y, 0xFFD24A);
        // jauge de poussée
        int gx = x0 + 12, gy = y0 + 88, gw = W - 24;
        fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, gx, gy, gw, 8, 4, 0x90060B0F, 0x90060B0F);
        int zero = gx + (int) (gw * 0.2);
        int cur = gx + (int) (gw * (0.2 + 0.8 * Math.max(-0.25, Math.min(1, v / Math.max(1, cruise))) ));
        if (Math.abs(cur - zero) > 1) fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, Math.min(zero, cur), gy + 1.5f, Math.abs(cur - zero), 5, 2.5f, v >= 0 ? 0xFF8AF0FA : 0xFFFFC060, v >= 0 ? 0xFF3FB0C0 : 0xFFD98020);
        g.fill(zero, gy - 2, zero + 1, gy + 10, 0xFFFFFFFF);
        g.drawString(font, "Poussée", x0 + 12, y0 + 128, 0x8FA8B0);
        g.drawString(font, "Virage", x0 + 12, y0 + 174, 0x8FA8B0);
    }

    /** Astre le plus proche du vaisseau, distance et délai à la vitesse actuelle. */
    private String nearest(float pt) {
        PlanetsPayload data = ClientPlanets.current;
        if (!data.framed() || !ClientShipPose.ready()) return "Hors de l'espace du vaisseau.";
        Vec3 s = ClientShipPose.ship(pt);
        String best = null;
        double bd = Double.MAX_VALUE;
        double t = net.minecraft.client.Minecraft.getInstance().level == null ? 0 : fr.wecraft.rebirth.nav.NavClock.at(net.minecraft.client.Minecraft.getInstance().level.getGameTime());
        for (PlanetsPayload.Visual p : data.planets()) {
            double[] q = p.at(t);
            double d = Math.max(0, s.distanceTo(new Vec3(q[0], q[1], q[2])) - p.size() / 2);
            if (d < bd) { bd = d; best = p.name(); }
        }
        if (best == null) return "Aucun astre dans ce système.";
        double v = ClientShipPose.speed();
        String eta = v > 0.5 ? String.format(Locale.ROOT, " · ~%d min %02d s", (int) (bd / v) / 60, (int) (bd / v) % 60) : "";
        return String.format(Locale.ROOT, "Plus proche : %s · %.0f blocs%s", best, bd, eta);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
