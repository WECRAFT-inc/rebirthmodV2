package fr.wecraft.rebirth.gravitycore.mixin.client;

import fr.wecraft.rebirth.client.uniform.HoloSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ordinateur de bord en hologramme : skin bleu translucide, y compris le bras vu à la première personne. */
@Mixin(PlayerRenderer.class)
public abstract class HoloPlayerMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/resources/ResourceLocation;", at = @At("RETURN"), cancellable = true)
    private void rebirth$holo(AbstractClientPlayer p, CallbackInfoReturnable<ResourceLocation> cir) {
        if (HoloSkin.on(p)) cir.setReturnValue(HoloSkin.texture(cir.getReturnValue()));
    }

    /** Manche de l'uniforme ou de la combinaison sur le bras vu à la première personne. */
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void rebirth$sleeve(com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buf, int light, AbstractClientPlayer p, net.minecraft.client.model.geom.ModelPart arm, net.minecraft.client.model.geom.ModelPart sleeve, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var m = ((PlayerRenderer) (Object) this).getModel();
        fr.wecraft.rebirth.client.uniform.UniformGear.hand(ps, buf, light, m, p, arm == m.rightArm);
    }

    @Redirect(method = "renderHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;getSkin()Lnet/minecraft/client/resources/PlayerSkin;"))
    private PlayerSkin rebirth$hand(AbstractClientPlayer p) { return HoloSkin.on(p) ? HoloSkin.skin(p.getSkin()) : p.getSkin(); }
}
