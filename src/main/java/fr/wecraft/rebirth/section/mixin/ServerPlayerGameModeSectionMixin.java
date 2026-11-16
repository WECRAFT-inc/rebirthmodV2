package fr.wecraft.rebirth.section.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.wecraft.rebirth.section.ProjectedInteraction;
import fr.wecraft.rebirth.section.Section;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Redirige clic droit et casse visant un bloc projeté vers le vrai bloc de la section (dimension de stockage). */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeSectionMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Shadow
    protected ServerLevel level;

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void rebirth$useOnProjected(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
                                        CallbackInfoReturnable<InteractionResult> cir) {
        if (!(level instanceof ServerLevel world)) return;
        Section s = ProjectedInteraction.sectionAt(world, hit.getBlockPos());
        if (s != null) cir.setReturnValue(ProjectedInteraction.useItemOn(player, s, stack, hand, hit));
    }

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void rebirth$breakProjected(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face, int maxBuildHeight,
                                        int sequence, CallbackInfo ci) {
        Section s = ProjectedInteraction.sectionAt(this.level, pos);
        if (s == null) return;
        if (!this.player.canInteractWithBlock(pos, 1.0)) {
            ci.cancel();
            return;
        }
        ProjectedInteraction.handleBreakAction(this.player, s, pos, action);
        ci.cancel();
    }
}
