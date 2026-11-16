package fr.wecraft.rebirth.gravitycore.mixin.client;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Réglages « volume SFX » et « volume des alarmes » du mod, appliqués à tous ses sons. */
@Mixin(AbstractSoundInstance.class)
public abstract class SoundVolumeMixin {
    @Shadow @Final protected ResourceLocation location;

    @Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
    private void rebirth$volume(CallbackInfoReturnable<Float> cir) {
        float k = fr.wecraft.rebirth.client.RebirthClientConfig.factor(location);
        if (k != 1f) cir.setReturnValue(cir.getReturnValue() * k);
    }
}
