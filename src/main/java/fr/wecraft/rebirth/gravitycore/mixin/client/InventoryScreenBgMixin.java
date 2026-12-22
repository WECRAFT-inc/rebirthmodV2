package fr.wecraft.rebirth.gravitycore.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inventaire remis en page : le fond et l'équipier d'origine ne sont plus dessinés (Rebirth dessine les siens). */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenBgMixin {
    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void rebirth$skipBg(GuiGraphics g, float pt, int mx, int my, CallbackInfo ci) {
        if (fr.wecraft.rebirth.client.ContainerStyle.enabledPublic()) ci.cancel();
    }
}
