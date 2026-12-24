package fr.wecraft.rebirth.client.drone;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.drone.DroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Drone : maillage « drone », rotors selon le régime, inclinaison en vol, objet tenu sous le ventre. */
public class DroneRenderer extends EntityRenderer<DroneEntity> {
    private static final float K = 0.62f / 16f;

    public DroneRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.4f; }

    @Override public ResourceLocation getTextureLocation(DroneEntity e) { return fr.wecraft.rebirth.RebirthMod.id("textures/giant/kit.png"); }

    @Override
    public void render(DroneEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        float bob = e.power * Mth.sin((e.tickCount + pt) * 0.13f) * 0.02f;
        ps.translate(0, bob, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, e.yRotO, e.getYRot())));
        ps.translate(0, 0.2, 0);
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pt, e.prevNose, e.nose)));
        ps.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(pt, e.prevBank, e.bank)));
        ps.translate(0, -0.2, 0);
        ps.pushPose();
        ps.scale(K, K, K);
        model(ps, buf, light, Mth.lerp(pt, e.prevRotor, e.rotor), e.battery() > 0 || e.courier());
        ps.popPose();
        if (!e.cargo().isEmpty()) {
            ps.pushPose();
            ps.translate(0, -0.06, 0);
            ps.scale(0.75f, 0.75f, 0.75f);
            Minecraft.getInstance().getItemRenderer().renderStatic(e.cargo(), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, ps, buf, e.level(), e.getId());
            ps.popPose();
        }
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    /** Dessine le maillage dans le repère courant (px), rotors tournés de {@code spin} degrés. */
    static void model(PoseStack ps, MultiBufferSource buf, int light, float spin, boolean on) {
        GiantMesh m = GiantMesh.get("drone");
        if (m != null) m.render(ps, buf, light, on ? 1f : 0f, spin, 0, 0);
    }
}
