package fr.wecraft.rebirth.section.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.section.SectionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Détecte chaque bloc modifié dans la dimension de stockage, pour mettre à jour la projection chez les clients. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSectionMixin {

    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void rebirth$onBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (self.dimension() != SectionManager.STORAGE) return;
        SectionManager m = SectionManager.current();
        if (m != null) m.onStorageBlockChanged(pos);
    }
}
