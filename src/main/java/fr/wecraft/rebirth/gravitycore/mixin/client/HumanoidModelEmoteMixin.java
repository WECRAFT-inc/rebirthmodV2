package fr.wecraft.rebirth.gravitycore.mixin.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gestes militaires (salut, garde-à-vous, marche au pas) appliqués après l'animation vanilla. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelEmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void rebirth$emotes(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        fr.wecraft.rebirth.client.emote.ClientEmotes.apply((HumanoidModel<?>) (Object) this, entity, limbSwing, limbSwingAmount, ageInTicks);
        fr.wecraft.rebirth.client.uniform.SuitGear.flightPose((HumanoidModel<?>) (Object) this, entity, ageInTicks);
    }
}
