package fr.wecraft.rebirth.client.sign;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.sign.ShipSignBlock;
import fr.wecraft.rebirth.sign.ShipSignBlockEntity;
import fr.wecraft.rebirth.sign.SignData;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** Panneau de bord ou plaque mémorielle plaqué contre le mur, centré sur son bloc (jusqu'à 4 blocs de large). */
public class ShipSignRenderer implements BlockEntityRenderer<ShipSignBlockEntity> {
    public ShipSignRenderer(BlockEntityRendererProvider.Context c) {}

    @Override
    public void render(ShipSignBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        SignData d = be.data();
        Direction f = be.getBlockState().getValue(ShipSignBlock.FACING);
        float W = d.kind == SignData.Kind.MEMORIAL ? 0.62f * d.width + 0.3f : d.width - 0.06f, H = SignPainter.height(d);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(switch (f) { case NORTH -> 180; case EAST -> 90; case WEST -> -90; default -> 0; }));
        pose.translate(-W / 2, -H / 2, -0.5 + 0.02);
        SignPainter.draw(pose, buffers, d, W, H, light);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(ShipSignBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(2, 0.5, 2);
    }
}
