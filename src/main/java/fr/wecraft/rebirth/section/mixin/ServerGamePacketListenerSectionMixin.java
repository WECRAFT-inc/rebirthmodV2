package fr.wecraft.rebirth.section.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.wecraft.rebirth.section.SectionCollisions;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;

/** Un joueur debout sur un bloc projeté n'est pas « en vol » : évite l'expulsion pour vol. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerSectionMixin {

    @Inject(method = "noBlocksAround", at = @At("HEAD"), cancellable = true)
    private void rebirth$projectedBlocksAround(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        // En apesanteur, flotter est normal : pas d'expulsion pour « vol »
        if (entity instanceof net.minecraft.world.entity.LivingEntity living
                && living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) < 0.01) {
            cir.setReturnValue(false);
            return;
        }
        if (SectionCollisions.touchesProjectedBlock(entity.level(), entity.getBoundingBox().inflate(0.0625).expandTowards(0.0, -0.55, 0.0).inflate(0.55))) {
            cir.setReturnValue(false);
        }
    }
}
