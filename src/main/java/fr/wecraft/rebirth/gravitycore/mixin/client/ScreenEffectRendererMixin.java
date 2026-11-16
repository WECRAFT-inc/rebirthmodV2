package fr.wecraft.rebirth.gravitycore.mixin.client;

import org.apache.commons.lang3.tuple.Pair;
import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import fr.wecraft.rebirth.gravitycore.util.RotationUtil;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    /**
     * [Rebirth] NeoForge appelle getOverlayBlock (et non plus getViewBlockingState) pour le filtre « tête dans un bloc ».
     * Les 8 points testés autour des yeux sont pivotés avec la gravité ; sinon, couché sur un mur, la caméra
     * se croit enfoncée dans la paroi. (Corrige aussi l'original, qui écrasait toujours son résultat par null.)
     */
    @Inject(
        method = "getOverlayBlock(Lnet/minecraft/world/entity/player/Player;)Lorg/apache/commons/lang3/tuple/Pair;",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void inject_getOverlayBlock(Player player, CallbackInfoReturnable<Pair<BlockState, BlockPos>> cir) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(player);
        if (gravityDirection == Direction.DOWN) return;

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        Vec3 eyePos = player.getEyePosition();
        Vector3f multipliers = RotationUtil.vecPlayerToWorld(player.getBbWidth() * 0.8F, 0.1F, player.getBbWidth() * 0.8F, gravityDirection);
        for (int i = 0; i < 8; ++i) {
            double d = eyePos.x + (((i) % 2) - 0.5F) * multipliers.x();
            double e = eyePos.y + (((i >> 1) % 2) - 0.5F) * multipliers.y();
            double f = eyePos.z + (((i >> 2) % 2) - 0.5F) * multipliers.z();
            mutable.set(d, e, f);
            BlockState blockState = player.level().getBlockState(mutable);
            if (blockState.getRenderShape() != RenderShape.INVISIBLE && blockState.isViewBlocking(player.level(), mutable)) {
                cir.setReturnValue(Pair.of(blockState, mutable.immutable()));
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
