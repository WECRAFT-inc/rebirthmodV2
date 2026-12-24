package fr.wecraft.rebirth.client.drone;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.BoxModel;
import fr.wecraft.rebirth.client.giant.GiantRenderer;
import fr.wecraft.rebirth.drone.DroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Drone : modèle en boîtes « drone », rotors selon le régime, inclinaison en vol, objet tenu sous le ventre. */
public class DroneRenderer extends EntityRenderer<DroneEntity> {
    private static final float K = 0.62f / 16f;

    public DroneRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.4f; }

    @Override public ResourceLocation getTextureLocation(DroneEntity e) { return BoxModel.get("drone").texture; }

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

    /** Dessine le modèle dans le repère courant (px), rotors tournés de {@code spin} degrés. */
    static void model(PoseStack ps, MultiBufferSource buf, int light, float spin, boolean on) {
        BoxModel m = BoxModel.get("drone");
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutout(m.texture));
        for (BoxModel.El el : m.elements) {
            ps.pushPose();
            BoxModel.Group g = el.group == null ? null : m.groups.get(el.group);
            if (g != null) turn(ps, g.axis, spin * g.speed, g.pivot);
            if (el.rotOrigin != null) turn(ps, el.rotAxis, el.rotAngle, el.rotOrigin);
            float k = el.glow && !on ? 0.3f : 1f;
            GiantRenderer.box(vc, ps.last(), el, el.glow && on ? LightTexture.FULL_BRIGHT : light, el.color[0] * k, el.color[1] * k, el.color[2] * k);
            ps.popPose();
        }
    }

    private static void turn(PoseStack ps, char axis, float deg, float[] o) {
        ps.translate(o[0], o[1], o[2]);
        ps.mulPose(axis == 'x' ? Axis.XP.rotationDegrees(deg) : axis == 'y' ? Axis.YP.rotationDegrees(deg) : Axis.ZP.rotationDegrees(deg));
        ps.translate(-o[0], -o[1], -o[2]);
    }
}
