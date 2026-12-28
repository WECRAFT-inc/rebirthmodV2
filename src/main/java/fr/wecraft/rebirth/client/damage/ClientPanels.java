package fr.wecraft.rebirth.client.damage;

import java.util.HashMap;
import java.util.Map;

import org.joml.Quaternionf;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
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

/** Dommage de coque : tôle froissée sur trois blocs, dessinée sur la face intérieure de la paroi. */
public final class ClientPanels {
    private ClientPanels() {}

    private static final ResourceLocation DENT = RebirthMod.id("textures/misc/hull_dent.png");
    private static final Map<BlockPos, Integer> DENTS = new HashMap<>();
    public static void init() { NeoForge.EVENT_BUS.addListener(ClientPanels::onRender); }

    public static void onSync(String json) {
        DENTS.clear();
        try {
            for (JsonElement e : JsonParser.parseString(json).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                if (o.get("f").getAsInt() >= 0) DENTS.put(new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()), o.get("f").getAsInt());
            }
        } catch (RuntimeException ignored) {}
    }

    public static void clear() { DENTS.clear(); }
    /** Captures de contrôle. */
    public static void demoDent(BlockPos p, Direction f) { DENTS.put(p, f.get3DDataValue()); }

    private static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || DENTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (var h : DENTS.entrySet()) {
            BlockPos hp = h.getKey();
            if (hp.distToCenterSqr(cam) > 96 * 96 || level.getBlockState(hp).isAir()) continue;
            Direction f = Direction.from3DDataValue(h.getValue());
            // repère local de getRotation() : la face regarde +Y, X et Z suivent
            Quaternionf q = f.getRotation();
            org.joml.Vector3f rx = new org.joml.Vector3f(1, 0, 0).rotate(q), rz = new org.joml.Vector3f(0, 0, 1).rotate(q);
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(DENT));
            for (int u = -1; u < 2; u++) for (int v = -1; v < 2; v++) {
                BlockPos c = hp.offset(Math.round(rx.x * u + rz.x * v), Math.round(rx.y * u + rz.y * v), Math.round(rx.z * u + rz.z * v)), front = c.relative(f);
                if (!level.getBlockState(c).isFaceSturdy(level, c, f) || level.getBlockState(front).isFaceSturdy(level, front, f.getOpposite())) continue;
                pose.pushPose();
                pose.translate(c.getX() - cam.x + .5, c.getY() - cam.y + .5, c.getZ() - cam.z + .5);
                pose.mulPose(q);
                cell(pose, vc, LevelRenderer.getLightColor(level, front), (u + 1) / 3f, (v + 1) / 3f);
                pose.popPose();
            }
        }
        buffers.endBatch(RenderType.entityCutout(DENT));
    }

    /** Un neuvième de la tôle froissée. */
    private static void cell(PoseStack pose, VertexConsumer vc, int light, float u, float v) {
        PoseStack.Pose last = pose.last();
        float y = .5f + 0.005f, a = -.5f, b = .5f, k = 1 / 3f;
        float[][] p = {{a, a, u, v}, {a, b, u, v + k}, {b, b, u + k, v + k}, {b, a, u + k, v}};
        for (float[] c : p) vc.addVertex(last.pose(), c[0], y, c[1]).setColor(255, 255, 255, 255).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0, 1, 0);
    }
}
