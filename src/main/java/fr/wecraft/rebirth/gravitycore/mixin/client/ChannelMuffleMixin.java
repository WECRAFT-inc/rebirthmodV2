package fr.wecraft.rebirth.gravitycore.mixin.client;

import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sons étouffés dans le vide et à travers les cloisons : filtre passe-bas OpenAL (EFX) sur chaque source positionnelle au démarrage. */
@Mixin(Channel.class)
public abstract class ChannelMuffleMixin {
    @Shadow @Final private int source;
    @Unique private boolean rebirth$relative;
    @Unique private double rebirth$x = Double.NaN, rebirth$y, rebirth$z;

    @Inject(method = "setSelfPosition", at = @At("HEAD"))
    private void rebirth$pos(net.minecraft.world.phys.Vec3 pos, CallbackInfo ci) {
        rebirth$x = pos.x; rebirth$y = pos.y; rebirth$z = pos.z;
    }

    @Inject(method = "setRelative", at = @At("HEAD"))
    private void rebirth$relative(boolean relative, CallbackInfo ci) {
        rebirth$relative = relative;
    }

    @Inject(method = "play", at = @At("HEAD"))
    private void rebirth$muffle(CallbackInfo ci) {
        fr.wecraft.rebirth.client.sound.Muffle.apply(source, rebirth$relative, rebirth$x, rebirth$y, rebirth$z);
    }
}
