package fr.wecraft.rebirth.gravitycore.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Machines de base (four, enclume, scie…) : la planche grise laisse la place au style de verre (MachineStyle). */
@Mixin({AbstractFurnaceScreen.class, ItemCombinerScreen.class, GrindstoneScreen.class, StonecutterScreen.class, CartographyTableScreen.class, LoomScreen.class, EnchantmentScreen.class, BrewingStandScreen.class, CrafterScreen.class})
public abstract class MachineBgMixin {
    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"), require = 0)
    private void rebirth$glass(GuiGraphics g, ResourceLocation tex, int x, int y, int u, int v, int w, int h, Operation<Void> op) {
        if (u == 0 && v == 0 && w >= 160 && fr.wecraft.rebirth.client.ui.MachineStyle.draw((AbstractContainerScreen<?>) (Object) this, g)) return;
        op.call(g, tex, x, y, u, v, w, h);
    }
}
