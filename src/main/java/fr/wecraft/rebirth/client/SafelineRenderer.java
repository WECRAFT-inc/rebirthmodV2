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
    private static final float HALF_WIDTH = 0.035f;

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

    /** Deux rubans croisés, légèrement détendus quand le câble n'est pas tendu. */
    private static void drawCable(Matrix4f m, VertexConsumer vc, ClientLevel level, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1e-3) return;
        Vec3 dir = d.scale(1 / len);
        Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side1 = dir.cross(ref).normalize().scale(HALF_WIDTH);
        Vec3 side2 = dir.cross(side1).normalize().scale(HALF_WIDTH);
        double slack = Math.max(0, 6.0 - len) * 0.06;
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(a.add(d.scale(0.5))));
        strip(m, vc, a, d, ref.scale(-slack), side1, light);
        strip(m, vc, a, d, ref.scale(-slack), side2, light);
    }

    private static void strip(Matrix4f m, VertexConsumer vc, Vec3 a, Vec3 d, Vec3 sag, Vec3 side, int light) {
        Vec3 first = null, last = null;
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            Vec3 p = a.add(d.scale(t)).add(sag.scale(4 * t * (1 - t)));
            boolean yellow = (i / 2) % 2 == 0;
            int r = yellow ? 250 : 30, g = yellow ? 200 : 30, bl = yellow ? 30 : 30;
            Vec3 p0 = p.add(side), p1 = p.subtract(side);
            if (i == 0) {
                // Sommet dégénéré : sépare ce ruban du précédent dans la bande de triangles
                vertex(m, vc, p0, r, g, bl, light);
            }
            vertex(m, vc, p0, r, g, bl, light);
            vertex(m, vc, p1, r, g, bl, light);
            if (i == SEGMENTS) vertex(m, vc, p1, r, g, bl, light);
        }
    }

    private static void vertex(Matrix4f m, VertexConsumer vc, Vec3 p, int r, int g, int b, int light) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, 255).setLight(light);
    }

    private SafelineRenderer() {}
}
