package fr.wecraft.rebirth.client.salle;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.salle.Montage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Montage de la pièce centrale d'une colonie : chaque bloc sort du cœur, s'élève en tournant, grandit, et se range à sa place. */
public final class ClientMontage {
    private ClientMontage() {}
    private record Vol(Vec3 de, BlockPos a, BlockState s, long t0, float phase) {}
    private static final List<Vol> VOLS = new ArrayList<>();

    public static void recevoir(Montage m) {
        var l = Minecraft.getInstance().level; if (l == null) return; Vec3 c = Vec3.atBottomCenterOf(m.coeur()).add(0, 2.6, 0);
        for (int i = 0; i < m.cases().length; i++) VOLS.add(new Vol(c, BlockPos.of(m.cases()[i]), Block.stateById(m.etats()[i]), l.getGameTime(), l.random.nextFloat()));
    }

    public static void rendre(RenderLevelStageEvent e) {
        if (VOLS.isEmpty() || e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null) { VOLS.clear(); return; }
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false); long now = mc.level.getGameTime(); VOLS.removeIf(v -> now - v.t0 > Montage.VOL + 2 || now < v.t0 - 40);
        Vec3 cam = e.getCamera().getPosition(); PoseStack p = e.getPoseStack(); var buf = mc.renderBuffers().bufferSource(); var r = mc.getBlockRenderer();
        for (Vol v : VOLS) {
            if (v.s.getRenderShape() != RenderShape.MODEL) continue;
            float f = Math.min(1, Math.max(0, (now - v.t0 + pt) / Montage.VOL)), k = f * f * (3 - 2 * f); Vec3 b = v.a.getCenter(), q = v.de.lerp(b, k);
            double arc = Math.sin(Math.PI * f) * (1.2 + 1.4 * v.phase), tour = (1 - k) * (2.4 + 2 * v.phase), d = Math.sin(Math.PI * f) * 0.9;
            p.pushPose(); p.translate(q.x - cam.x + Math.cos(tour * 3) * d, q.y - cam.y + arc, q.z - cam.z + Math.sin(tour * 3) * d);
            float g = 0.16f + 0.84f * k; p.mulPose(Axis.YP.rotationDegrees((1 - k) * (260 + 180 * v.phase))); p.mulPose(Axis.XP.rotationDegrees((1 - k) * 140 * (v.phase - .5f))); p.scale(g, g, g); p.translate(-.5, -.5, -.5);
            r.renderSingleBlock(v.s, p, buf, LevelRenderer.getLightColor(mc.level, BlockPos.containing(q)) | 0x000000B0, OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
            p.popPose();
        }
        buf.endBatch();
    }
}
