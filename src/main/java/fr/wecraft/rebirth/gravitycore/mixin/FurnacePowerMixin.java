package fr.wecraft.rebirth.gravitycore.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fours électriques : sous tension, ils chauffent sans combustible ; hors tension, ils s'arrêtent. */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnacePowerMixin {
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void rebirth$power(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        if (!fr.wecraft.rebirth.power.Appliances.furnacePowered(level, pos)) {
            if (state.getValue(AbstractFurnaceBlock.LIT)) level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, false), 3);
            ci.cancel();
            return;
        }
        FurnaceAccessor a = (FurnaceAccessor) be;
        if (!be.getItem(0).isEmpty() && a.rebirth$litTime() < 2) { a.rebirth$setLitTime(200); a.rebirth$setLitDuration(200); }
    }
}
