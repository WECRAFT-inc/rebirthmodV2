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
    /** Baguette de zone : les deux coins choisis, de loin comme de près. */
    private static BlockPos coinA, coinB; private static long geste = -100; private static boolean gauche;
    /** Captures de contrôle : une sélection toute faite. */
    public static void essai(BlockPos a, BlockPos b) { coinA = a; coinB = b; }
    /** Bloc visé jusqu'à 256 blocs ; dans le vide, la case devant soi. */
    private static BlockPos vise(Minecraft mc) {
        var h = mc.player.pick(256, 1, false); if (h instanceof BlockHitResult b && h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) return b.getBlockPos();
        return BlockPos.containing(mc.player.getEyePosition().add(mc.player.getLookAngle().scale(6)));
    }
    /** Clic gauche : premier coin ; clic droit : second coin ; accroupi + clic droit : protéger, ou retirer la zone visée. */
    public static void onInput(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.level == null || !mc.player.getMainHandItem().is(ModItems.ZONE_WAND.get()) || !e.isAttack() && !e.isUseItem()) return;
        e.setCanceled(true); e.setSwingHand(false); if (e.isUseItem() && e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        long t = mc.level.getGameTime(); boolean tenu = t - geste < 7 && t >= geste && gauche == e.isAttack(); geste = t; gauche = e.isAttack(); if (tenu) return;   // un clic maintenu ne compte qu'une fois
        BlockPos p = vise(mc); mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (e.isAttack()) coinA = p; else if (!mc.player.isShiftKeyDown()) coinB = p;
        boolean valider = e.isUseItem() && mc.player.isShiftKeyDown(); BlockPos a = coinA == null ? p : coinA, b = coinB == null ? p : coinB; boolean deux = coinA != null && coinB != null;
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new fr.wecraft.rebirth.zone.BaguetteItem.Geste(valider ? deux ? 1 : 2 : 0, deux || !valider ? a : p, b));
        if (valider && deux) coinA = coinB = null;
    }

    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        boolean marker = mc.player.getMainHandItem().is(ModItems.ZONE_MARKER.get());
        boolean baguette = mc.player.getMainHandItem().is(ModItems.ZONE_WAND.get());
        if (!marker) ZoneMarkerItem.clientFirst = null;
        if (!baguette) coinA = coinB = null;
        if (!marker && !baguette && !mc.player.getMainHandItem().is(ModItems.HULL_CUTTER.get())) return;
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
            if (z.totale()) LevelRenderer.renderLineBox(ps, vc, b, in ? 0.95f : 0.72f, in ? 0.75f : 0.5f, 1f, 1f);
            else LevelRenderer.renderLineBox(ps, vc, b, in ? 1f : 0.95f, in ? 0.85f : 0.52f, in ? 0.35f : 0.12f, 1f);
        }
        if (baguette) {
            BlockPos vise = vise(mc), a = coinA == null ? null : coinA, b = coinB == null ? vise : coinB; LevelRenderer.renderLineBox(ps, vc, new AABB(vise).inflate(0.004), 1f, 1f, 1f, 0.55f);
            if (a == null && coinB != null) { a = coinB; b = vise; }
            if (a != null) { AABB q = AABB.encapsulatingFullBlocks(a, b); LevelRenderer.renderLineBox(ps, vc, q.inflate(0.012), 0.37f, 0.84f, 0.9f, 1f); LevelRenderer.renderLineBox(ps, vc, new AABB(a).inflate(0.02), 0.26f, 0.85f, 0.66f, 1f); if (coinA != null && coinB != null) LevelRenderer.renderLineBox(ps, vc, new AABB(b).inflate(0.02), 0.96f, 0.66f, 0.23f, 1f); }
        }
        BlockPos f = ZoneMarkerItem.clientFirst;
        if (f != null && mc.hitResult instanceof BlockHitResult h) LevelRenderer.renderLineBox(ps, vc, AABB.encapsulatingFullBlocks(f, h.getBlockPos()).inflate(0.012), 0.37f, 0.84f, 0.9f, 1f);
        ps.popPose();
        buf.endBatch(RenderType.lines());
    }
}
