package fr.wecraft.rebirth.gravitycore.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un membre d'équipage en uniforme ne montre pas ses armures : l'uniforme les remplace (la ceinture trahit le matériau). */
@Mixin(HumanoidArmorLayer.class)
public abstract class ArmorLayerUniformMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void rebirth$uniform(PoseStack pose, MultiBufferSource buf, int light, LivingEntity e, float a, float b, float c, float d, float f, float g, CallbackInfo ci) {
        if (e instanceof Player p && fr.wecraft.rebirth.client.uniform.ClientUniforms.active(p.getUUID())) ci.cancel();
        else if (!e.isInvisible() && ((net.minecraft.client.renderer.entity.layers.RenderLayer<?, ?>) (Object) this).getParentModel() instanceof net.minecraft.client.model.HumanoidModel<?> m)
            fr.wecraft.rebirth.client.uniform.SuitGear.renderWorn(pose, buf, light, m, e);   // combinaisons portées sans uniforme : textures d'armure vides, pièces en relief
    }
}
