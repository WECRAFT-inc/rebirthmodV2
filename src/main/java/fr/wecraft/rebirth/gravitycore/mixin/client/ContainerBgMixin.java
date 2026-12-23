package fr.wecraft.rebirth.gravitycore.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Contenants remis en page (ContainerLayout) : la texture d'origine n'est plus dessinée dessous. */
@Mixin({ContainerScreen.class, ShulkerBoxScreen.class, DispenserScreen.class, HopperScreen.class})
public abstract class ContainerBgMixin {
    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void rebirth$skipBg(GuiGraphics g, float pt, int mx, int my, CallbackInfo ci) {
        if (fr.wecraft.rebirth.client.ContainerStyle.enabledPublic()) ci.cancel();
    }
}
