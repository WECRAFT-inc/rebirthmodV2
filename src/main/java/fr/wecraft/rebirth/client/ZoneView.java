package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.zone.Protected;
import fr.wecraft.rebirth.zone.ZoneMarkerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Marqueur ou découpeur en main : contours des zones incassables proches, et de celle en cours de pose. */
public final class ZoneView {
    private ZoneView() {}

    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        boolean marker = mc.player.getMainHandItem().is(ModItems.ZONE_MARKER.get());
        if (!marker) ZoneMarkerItem.clientFirst = null;
        if (!marker && !mc.player.getMainHandItem().is(ModItems.HULL_CUTTER.get())) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        var buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        String dim = mc.level.dimension().location().toString();
        for (Protected.Zone z : Protected.client) {
            if (!z.dim().equals(dim)) continue;
            AABB b = AABB.encapsulatingFullBlocks(z.a(), z.b()).inflate(0.01);
            if (b.distanceToSqr(cam) > 192 * 192) continue;
            boolean in = mc.hitResult instanceof BlockHitResult h && z.has(h.getBlockPos());
            LevelRenderer.renderLineBox(ps, vc, b, in ? 1f : 0.95f, in ? 0.85f : 0.52f, in ? 0.35f : 0.12f, 1f);
        }
        BlockPos f = ZoneMarkerItem.clientFirst;
        if (f != null && mc.hitResult instanceof BlockHitResult h) LevelRenderer.renderLineBox(ps, vc, AABB.encapsulatingFullBlocks(f, h.getBlockPos()).inflate(0.012), 0.37f, 0.84f, 0.9f, 1f);
        ps.popPose();
        buf.endBatch(RenderType.lines());
    }
}
