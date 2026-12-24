package fr.wecraft.rebirth.gravitycore.mixin.client;

import fr.wecraft.rebirth.client.uniform.HoloSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Le corps holographique se dessine en translucide. */
@Mixin(LivingEntityRenderer.class)
public abstract class HoloRenderTypeMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void rebirth$holo(LivingEntity e, boolean visible, boolean ghost, boolean outline, CallbackInfoReturnable<RenderType> cir) {
        if (visible && !outline && e instanceof AbstractClientPlayer p && HoloSkin.on(p))
            cir.setReturnValue(HoloSkin.body(((EntityRenderer<LivingEntity>) (Object) this).getTextureLocation(e)));
    }
}
