package fr.wecraft.rebirth.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.power.PowerPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Côté client du réseau électrique : tableau des panneaux, bandeau d'alimentation des appareils, liaisons de la trousse. */
public final class ClientPower {
    private ClientPower() {}

    private static PowerPayloads.Appliance appliance;
    private static long applianceAt;
    private static final List<int[]> LINKS = new ArrayList<>();
    private static long linksAt;

    public static void panel(PowerPayloads.PanelInfo p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof fr.wecraft.rebirth.client.identity.PowerPanelScreen s && s.pos().equals(p.pos())) s.update(p.json());
        else mc.setScreen(new fr.wecraft.rebirth.client.identity.PowerPanelScreen(p.pos(), p.json()));
    }

    public static void appliance(PowerPayloads.Appliance a) { appliance = a; applianceAt = System.currentTimeMillis(); }

    public static void links(PowerPayloads.Links l) {
        LINKS.clear();
        for (String s : l.data().split(";")) {
            if (s.isBlank()) continue;
            String[] t = s.trim().split(" ");
            if (t.length < 7) continue;
            int[] v = new int[7];
            for (int i = 0; i < 7; i++) v[i] = Integer.parseInt(t[i]);
            LINKS.add(v);
        }
        linksAt = System.currentTimeMillis();
    }

    /** Bandeau en haut des interfaces de four, établi… : alimenté ou non, et par quel panneau. */
    public static void onScreen(ScreenEvent.Render.Post e) {
        if (!(e.getScreen() instanceof AbstractContainerScreen<?> scr) || appliance == null || System.currentTimeMillis() - applianceAt > 120_000) return;
        GuiGraphics g = e.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        boolean on = appliance.linked();
        String txt = !on ? "⏻ Éteint"
                : appliance.powered() ? "⚡ Alimenté · " + appliance.panel() + (appliance.watts() > 0 ? String.format(" · %.0f W", appliance.watts()) : "")
                : "⚡ Hors tension · " + appliance.panel() + " — plomb, pièce coupée ou délestage";
        int col = !on ? 0xFF8FA3AD : appliance.powered() ? 0xFF43D9A8 : 0xFFFF5266;
        String btn = on ? "Éteindre" : "Allumer";
        int bw = font.width(btn) + 10;
        int w = font.width(txt) + 12 + bw + 6, x = (scr.width - w) / 2, y = Math.max(2, scr.getGuiTop() - 16);
        g.pose().pushPose(); g.pose().translate(0, 0, 400);
        g.fill(x, y, x + w, y + 13, 0xE0071319);
        g.fill(x, y + 12, x + w, y + 13, col);
        g.drawString(font, txt, x + 6, y + 3, col, false);
        int bx = x + w - bw - 2;
        boolean hov = e.getMouseX() >= bx && e.getMouseX() < bx + bw && e.getMouseY() >= y + 1 && e.getMouseY() < y + 12;
        g.fill(bx, y + 1, bx + bw, y + 12, hov ? 0xFF1E3A44 : 0xFF12262E);
        g.drawString(font, btn, bx + 5, y + 3, on ? 0xFFFFB36B : 0xFF43D9A8, false);
        g.pose().popPose();
        BTN[0] = bx; BTN[1] = y + 1; BTN[2] = bw; BTN[3] = 11;
    }

    private static final int[] BTN = new int[4];

    /** Clic sur le bouton marche/arrêt du bandeau. */
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre e) {
        if (!(e.getScreen() instanceof AbstractContainerScreen<?>) || appliance == null || BTN[2] == 0) return;
        if (e.getMouseX() >= BTN[0] && e.getMouseX() < BTN[0] + BTN[2] && e.getMouseY() >= BTN[1] && e.getMouseY() < BTN[1] + BTN[3]) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new PowerPayloads.Toggle(appliance.pos()));
            e.setCanceled(true);
        }
    }

    public static void onScreenClose() { appliance = null; BTN[2] = 0; }

    /** Liaisons : appareil → panneau (jaune), sas/diffuseur → cibles (cyan), sélection (blanc). */
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || LINKS.isEmpty() || System.currentTimeMillis() - linksAt > 2500) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof fr.wecraft.rebirth.power.ToolkitItem || mc.player.getOffhandItem().getItem() instanceof fr.wecraft.rebirth.power.ToolkitItem)) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        PoseStack.Pose pose = ps.last();
        for (int[] l : LINKS) {
            int c = l[6] == 0 ? 0xFFF5D13A : l[6] == 1 ? 0xFF62E6F2 : 0xFFFFFFFF;
            float ax = l[0] + .5f, ay = l[1] + .5f, az = l[2] + .5f, bx = l[3] + .5f, by = l[4] + .5f, bz = l[5] + .5f;
            if (l[6] == 2) { box(vc, pose, l[0], l[1], l[2], c); continue; }
            float dx = bx - ax, dy = by - ay, dz = bz - az; float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-4f;
            vc.addVertex(pose, ax, ay, az).setColor(c).setNormal(pose, dx / len, dy / len, dz / len);
            vc.addVertex(pose, bx, by, bz).setColor(c).setNormal(pose, dx / len, dy / len, dz / len);
        }
        buf.endBatch(RenderType.lines());
        ps.popPose();
    }

    private static void box(VertexConsumer vc, PoseStack.Pose pose, int x, int y, int z, int c) {
        float a = -0.02f, b = 1.02f;
        float[][] p = {{a, a, a}, {b, a, a}, {b, a, b}, {a, a, b}, {a, b, a}, {b, b, a}, {b, b, b}, {a, b, b}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : edges) {
            float[] u = p[ed[0]], v = p[ed[1]];
            float nx = v[0] - u[0], ny = v[1] - u[1], nz = v[2] - u[2]; float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            vc.addVertex(pose, x + u[0], y + u[1], z + u[2]).setColor(c).setNormal(pose, nx / len, ny / len, nz / len);
            vc.addVertex(pose, x + v[0], y + v[1], z + v[2]).setColor(c).setNormal(pose, nx / len, ny / len, nz / len);
        }
    }
}
