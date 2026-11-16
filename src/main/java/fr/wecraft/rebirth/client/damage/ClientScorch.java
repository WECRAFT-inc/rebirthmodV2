package fr.wecraft.rebirth.client.damage;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Suie des incendies : un voile noirci posé sur les faces visibles des blocs brûlés, jusqu'à leur réparation. */
public final class ClientScorch {
    private ClientScorch() {}

    private static final ResourceLocation TEX = RebirthMod.id("textures/misc/scorch.png");
    private static final Long2ByteMap BLOCKS = new Long2ByteOpenHashMap();
    private static final float[] ALPHA = {0f, .5f, .75f, .95f};

    public static void init() { NeoForge.EVENT_BUS.addListener(ClientScorch::onRender); }

    public static void onSync(long[] pos, byte[] lvl) {
        BLOCKS.clear();
        for (int i = 0; i < pos.length; i++) BLOCKS.put(pos[i], lvl[i]);
    }

    public static void clear() { BLOCKS.clear(); }

    private static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || BLOCKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TEX));
        BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        for (var e : BLOCKS.long2ByteEntrySet()) {
            long k = e.getLongKey();
            int x = BlockPos.getX(k), y = BlockPos.getY(k), z = BlockPos.getZ(k);
            double dx = x + .5 - cam.x, dy = y + .5 - cam.y, dz = z + .5 - cam.z;
            if (dx * dx + dy * dy + dz * dz > 56 * 56) continue;
            BlockPos p = BlockPos.of(k);
            if (!level.getBlockState(p).isSolidRender(level, p)) continue;
            float a = ALPHA[Math.max(0, Math.min(3, e.getByteValue()))];
            int ia = (int) (a * 255);
            // variante de texture (un quart de 64×64) selon la position
            int v = (int) ((k * 0x9E3779B97F4A7C15L) >>> 62);
            float u0 = (v & 1) * .5f, v0 = (v >> 1) * .5f;
            for (Direction d : Direction.values()) {
                n.setWithOffset(p, d);
                if (level.getBlockState(n).isSolidRender(level, n)) continue;
                int light = LevelRenderer.getLightColor(level, n);
                face(vc, m, last, x, y, z, d, u0, v0, ia, light);
            }
        }
        pose.popPose();
        buffers.endBatch(RenderType.entityTranslucent(TEX));
    }

    private static void face(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, int x, int y, int z, Direction d, float u0, float v0, int a, int light) {
        final float o = 0.003f;
        float x0 = x - o, y0 = y - o, z0 = z - o, x1 = x + 1 + o, y1 = y + 1 + o, z1 = z + 1 + o;
        float[][] q = switch (d) {
            case UP -> new float[][] {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case DOWN -> new float[][] {{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            case NORTH -> new float[][] {{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case SOUTH -> new float[][] {{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case WEST -> new float[][] {{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case EAST -> new float[][] {{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
        };
        float[][] uv = {{u0, v0}, {u0, v0 + .5f}, {u0 + .5f, v0 + .5f}, {u0 + .5f, v0}};
        for (int i = 0; i < 4; i++)
            vc.addVertex(m, q[i][0], q[i][1], q[i][2]).setColor(255, 255, 255, a).setUv(uv[i][0], uv[i][1])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, d.getStepX(), d.getStepY(), d.getStepZ());
    }
}
