package fr.wecraft.rebirth.gravitycore.mixin.client;

import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.wecraft.rebirth.client.GravityVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Zones de gravité : les blocs spéciaux (coffres, panneaux, bannières…) tournent comme les autres blocs. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherGravityMixin {
    @Unique
    private static final ThreadLocal<int[]> rebirth$pushed = ThreadLocal.withInitial(() -> new int[1]);

    @Inject(method = "render", at = @At("HEAD"))
    private void rebirth$rotateIn(BlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, CallbackInfo ci) {
        Quaternionf q = GravityVisuals.blockEntityRotation(be);
        int[] depth = rebirth$pushed.get();
        if (q == null) {
            depth[0] = depth[0] << 1;
            return;
        }
        depth[0] = depth[0] << 1 | 1;
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(q);
        pose.translate(-0.5f, -0.5f, -0.5f);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void rebirth$rotateOut(BlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, CallbackInfo ci) {
        int[] depth = rebirth$pushed.get();
        if ((depth[0] & 1) != 0) pose.popPose();
        depth[0] = depth[0] >>> 1;
    }
}
