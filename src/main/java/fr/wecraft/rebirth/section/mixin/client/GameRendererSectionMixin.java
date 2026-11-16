package fr.wecraft.rebirth.section.mixin.client;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.client.ClientProjection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/** Après la visée vanilla, tient compte des blocs projetés des sections (plus proches que la cible actuelle). */
@Mixin(GameRenderer.class)
public abstract class GameRendererSectionMixin {
    @Shadow
    @Final
    Minecraft minecraft;

    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void rebirth$pickProjected(float partialTick, CallbackInfo ci) {
        ClientProjection.pick(this.minecraft, partialTick);
    }
}
