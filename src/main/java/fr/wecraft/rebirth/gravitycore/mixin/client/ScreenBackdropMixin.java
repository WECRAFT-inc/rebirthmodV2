package fr.wecraft.rebirth.gravitycore.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Inventaires et coffres au style de bord : pas de flou ni de voile sombre derrière, juste un léger dégradé, pour que
 * les panneaux de verre restent transparents sur le monde.
 */
@Mixin(Screen.class)
public abstract class ScreenBackdropMixin {
    @Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void rebirth$noBlur(float pt, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?> && fr.wecraft.rebirth.client.ContainerStyle.enabledPublic()) ci.cancel();
    }

    /** Voile propre aux inventaires (dégradé presque noir d'origine) : remplacé par le même dégradé léger. */
    @Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void rebirth$lightContainerVeil(GuiGraphics g, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?> s && fr.wecraft.rebirth.client.ContainerStyle.enabledPublic()) {
            g.fillGradient(0, 0, s.width, s.height, 0x20000000, 0x50000000);
            ci.cancel();
        }
    }

    @Inject(method = "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void rebirth$lightVeil(GuiGraphics g, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?> s && fr.wecraft.rebirth.client.ContainerStyle.enabledPublic()) {
            g.fillGradient(0, 0, s.width, s.height, 0x20000000, 0x50000000);
            ci.cancel();
        }
    }
}
