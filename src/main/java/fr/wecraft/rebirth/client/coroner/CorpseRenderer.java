package fr.wecraft.rebirth.client.coroner;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.coroner.CorpseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** Corps allongé sur le dos, avec l'apparence du défunt ; il pâlit puis verdit en se décomposant. */
public class CorpseRenderer extends EntityRenderer<CorpseEntity> {
    private final PlayerModel<?> wide, slim;

    public CorpseRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        shadowRadius = 0.6f;
    }

    private static net.minecraft.client.resources.PlayerSkin skin(CorpseEntity e) {
        var id = e.skin().orElse(null);
        if (id == null) return DefaultPlayerSkin.get(new java.util.UUID(0L, 0L));
        var con = Minecraft.getInstance().getConnection();
        PlayerInfo info = con == null ? null : con.getPlayerInfo(id);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
    }

    @Override
    public ResourceLocation getTextureLocation(CorpseEntity e) { return skin(e).texture(); }

    @Override
    public void render(CorpseEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        var sk = skin(e);
        PlayerModel<?> m = sk.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? slim : wide;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot()));
        ps.translate(0, 0.14, 0.72);        // allongé, centré sur la position du corps
        ps.mulPose(Axis.XP.rotationDegrees(-90));
        ps.scale(-0.9375f, -0.9375f, 0.9375f);
        ps.translate(0, -1.501, 0);
        m.young = false; m.crouching = false;
        m.head.xRot = 0; m.head.yRot = 0.25f; m.head.zRot = 0;
        m.rightArm.xRot = 0; m.rightArm.zRot = 0.18f; m.leftArm.xRot = 0; m.leftArm.zRot = -0.12f;
        m.rightLeg.xRot = 0; m.rightLeg.zRot = 0.05f; m.leftLeg.xRot = 0; m.leftLeg.zRot = -0.07f;
        m.body.xRot = 0;
        m.hat.copyFrom(m.head); m.jacket.copyFrom(m.body); m.leftSleeve.copyFrom(m.leftArm); m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg); m.rightPants.copyFrom(m.rightLeg);
        m.head.visible = m.hat.visible = !e.headless();
        int d = e.decay();
        int color = d == 0 ? 0xFFD8D8D8 : d == 1 ? 0xFFB8C0A8 : d == 2 ? 0xFF98A882 : 0xFF7C8C66;
        m.renderToBuffer(ps, buf.getBuffer(RenderType.entityTranslucent(sk.texture())), light, OverlayTexture.NO_OVERLAY, color);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
