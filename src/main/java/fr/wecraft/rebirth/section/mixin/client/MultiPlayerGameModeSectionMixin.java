package fr.wecraft.rebirth.section.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.wecraft.rebirth.client.ClientProjection;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Le client voit de l'air à l'emplacement des blocs projetés : on court-circuite ses prédictions
 * (le serveur fait le vrai travail) et on gère nous-mêmes la progression de la casse.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeSectionMixin {

    @Inject(method = "performUseItemOn", at = @At("HEAD"), cancellable = true)
    private void rebirth$useProjected(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (ClientProjection.isProjected(hit.getBlockPos())) cir.setReturnValue(InteractionResult.SUCCESS);
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void rebirth$startProjected(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (ClientProjection.isProjected(pos)) cir.setReturnValue(ClientProjection.startDestroy(pos, face));
    }

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void rebirth$continueProjected(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (ClientProjection.isProjected(pos)) cir.setReturnValue(ClientProjection.continueDestroy(pos, face));
    }

    @Inject(method = "stopDestroyBlock", at = @At("HEAD"))
    private void rebirth$stopProjected(CallbackInfo ci) {
        ClientProjection.abortDestroy();
    }
}
