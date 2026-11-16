package fr.wecraft.rebirth.gravitycore.mixin.client;

import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.client.GravityVisuals;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Zones de gravité : chaque bloc du monde est dessiné tourné vers le nouveau sol (affichage seulement, les blocs
 * ne changent pas). Les faces ne sont plus masquées par leurs voisines, puisqu'elles ne regardent plus le même côté.
 */
@Mixin(BlockRenderDispatcher.class)
public abstract class BlockRenderDispatcherGravityMixin {
    @Unique
    private static final ThreadLocal<Boolean> rebirth$inside = ThreadLocal.withInitial(() -> false);

    @Inject(method = "renderBatched(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V",
            at = @At("HEAD"), cancellable = true)
    private void rebirth$rotateInGravityZone(BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack pose, VertexConsumer consumer,
                                             boolean checkSides, RandomSource random, ModelData data, RenderType type, CallbackInfo ci) {
        if (rebirth$inside.get()) return;
        Quaternionf q = GravityVisuals.rotationAt(pos);
        if (q == null) return;
        ci.cancel();
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(q);
        pose.translate(-0.5f, -0.5f, -0.5f);
        rebirth$inside.set(true);
        try {
            ((BlockRenderDispatcher) (Object) this).renderBatched(state, pos, level, pose, consumer, false, random, data, type);
        } finally {
            rebirth$inside.set(false);
            pose.popPose();
        }
    }
}
