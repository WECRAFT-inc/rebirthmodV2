package fr.wecraft.rebirth.section.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.wecraft.rebirth.section.Section;
import fr.wecraft.rebirth.section.SectionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Les menus (coffres, machines, y compris moddées) vérifient la distance joueur ↔ bloc en coordonnées de stockage :
 * on la recalcule depuis la position projetée du bloc dans le vaisseau.
 */
@Mixin(Player.class)
public abstract class PlayerSectionMixin {

    @Inject(method = "canInteractWithBlock", at = @At("RETURN"), cancellable = true)
    private void rebirth$reachProjected(BlockPos pos, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        Player self = (Player) (Object) this;
        if (self.level().isClientSide() || self.level().dimension() == SectionManager.STORAGE) return;
        SectionManager m = SectionManager.current();
        if (m == null) return;
        Section s = m.atStorage(pos);
        if (s == null || !s.dimension.equals(self.level().dimension())) return;
        BlockPos worldPos = s.storageToWorld(pos);
        double reach = self.blockInteractionRange() + distance;
        if (new AABB(worldPos).distanceToSqr(self.getEyePosition()) < reach * reach) cir.setReturnValue(true);
    }
}
