package fr.wecraft.rebirth.client;

import java.util.Map;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.safeline.ClientSafelines;
import fr.wecraft.rebirth.safeline.Safeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Dessine les câbles SAFELINE (rayures jaunes et noires) entre les poignées et les entités attachées. */
public final class SafelineRenderer {
    private static final int SEGMENTS = 24;
    private static final float HALF_WIDTH = 0.04f;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SafelineRenderer::onRender);
    }

    private static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ClientSafelines.TETHERS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Map.Entry<Integer, BlockPos> en : ClientSafelines.TETHERS.entrySet()) {
            Entity e = level.getEntity(en.getKey());
            if (e == null) continue;
            Vec3 a = Safeline.anchorPoint(level, en.getValue());
            Vec3 interp = e.getPosition(partial);
            Vec3 b = e.getBoundingBox().getCenter().add(interp.subtract(e.position()));
            if (e == mc.player && mc.options.getCameraType().isFirstPerson()) {
                // En vue subjective, le câble part de la taille, un peu sous le regard
                b = b.add(mc.player.getLookAngle().scale(0.3));
            }
            pose.pushPose();
            pose.translate(-cam.x, -cam.y, -cam.z);
            drawCable(pose.last().pose(), buffers.getBuffer(RenderType.leash()), level, a, b);
            pose.popPose();
            buffers.endBatch(RenderType.leash());
        }
    }

    /**
     * Câble tressé : tube à 6 pans, rayures jaunes et noires en hélice (aspect de corde tressée), chaînette
     * naturelle quand il n'est pas tendu, ombré selon l'orientation de chaque pan.
     */
    private static void drawCable(Matrix4f m, VertexConsumer vc, ClientLevel level, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1e-3) return;
        Vec3 dir = d.scale(1 / len);
        Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = dir.cross(ref).normalize(), v = dir.cross(u).normalize();
        double slack = Math.max(0, 8.0 - len) * 0.07;
        int segs = Math.max(SEGMENTS, Math.min(160, (int) (len * 6)));
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(a.add(d.scale(0.5))));
        Vec3[] centers = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) {
            double t = i / (double) segs;
            centers[i] = a.add(d.scale(t)).add(0, -slack * 4 * t * (1 - t), 0);
        }
        final int SIDES = 6;
        for (int k = 0; k < SIDES; k++) {
            double a0 = k * Math.PI * 2 / SIDES, a1 = (k + 1) * Math.PI * 2 / SIDES;
            Vec3 o0 = u.scale(Math.cos(a0) * HALF_WIDTH).add(v.scale(Math.sin(a0) * HALF_WIDTH));
            Vec3 o1 = u.scale(Math.cos(a1) * HALF_WIDTH).add(v.scale(Math.sin(a1) * HALF_WIDTH));
            // éclairage de pan : vers le haut = clair
            Vec3 n = o0.add(o1).normalize();
            float shade = (float) (0.62 + 0.38 * (0.5 + 0.5 * n.y));
            for (int i = 0; i <= segs; i++) {
                double along = i / (double) segs * len;
                boolean yellow = ((int) Math.floor(along * 5 + k / (double) SIDES * 2)) % 2 == 0;
                int r = (int) ((yellow ? 245 : 34) * shade), g = (int) ((yellow ? 196 : 34) * shade), bl = (int) ((yellow ? 36 : 38) * shade);
                Vec3 p0 = centers[i].add(o0), p1 = centers[i].add(o1);
                if (i == 0) vertex(m, vc, p0, r, g, bl, light);   // sommet dégénéré : sépare les pans
                vertex(m, vc, p0, r, g, bl, light);
                vertex(m, vc, p1, r, g, bl, light);
                if (i == segs) vertex(m, vc, p1, r, g, bl, light);
            }
        }
    }

    private static void vertex(Matrix4f m, VertexConsumer vc, Vec3 p, int r, int g, int b, int light) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, 255).setLight(light);
    }

    private SafelineRenderer() {}
}
