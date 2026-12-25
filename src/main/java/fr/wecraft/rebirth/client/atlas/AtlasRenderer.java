package fr.wecraft.rebirth.client.atlas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.atlas.AtlasCore;
import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.client.giant.GiantRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/** Noyau A.T.L.A.S. : l'armoire, puis les pièces que l'extinction fait bouger (six modules, œil, pales de l'iris). */
public class AtlasRenderer extends GiantRenderer<AtlasCore> {
    public AtlasRenderer(BlockEntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(AtlasCore be, float pt, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        super.render(be, pt, pose, buf, light, overlay);
        if (be.getLevel() == null) return;
        GiantMesh mod = GiantMesh.get("atlas_module"), eye = GiantMesh.get("atlas_eye"), blade = GiantMesh.get("atlas_blade");
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above().relative(be.facing()));
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot()));
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        int col = ClientAtlas.eye();
        if (mod != null) for (int i = 0; i < AtlasCore.AT.length; i++) {
            float s = Mth.lerp(pt, be.slideO[i], be.slide[i]);
            pose.pushPose();
            pose.translate(AtlasCore.AT[i][0], AtlasCore.AT[i][1], s * 9);
            mod.part(pose.last(), buf, lit, 0, s > 0.8f ? 0x2A1210 : col);   // voyant : la couleur de l'œil, éteint une fois sorti
            pose.popPose();
        }
        float o = Mth.lerp(pt, be.irisO, be.iris);
        pose.translate(0, 26, 0);
        if (eye != null && o > 0.02f) { pose.pushPose(); float k = 0.35f + 0.65f * o; pose.scale(k, k, 1); eye.limb(pose.last(), buf, lit, 0, col); pose.popPose(); }
        if (eye != null && eye.groups() > 1) eye.limb(pose.last(), buf, lit, 1, col);
        // huit pales qui pivotent en fermant
        if (blade != null) for (int i = 0; i < 8; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 45 + (1 - o) * 38));
            pose.translate(0, 9.4f, 0); pose.scale(1, 0.12f + 0.88f * (1 - o), 1);
            blade.part(pose.last(), buf, lit, 0, -1);
            pose.popPose();
        }
        pose.popPose();
    }
}
