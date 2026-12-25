package fr.wecraft.rebirth.client.uniform;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Dessine l'uniforme comme une armure (mêmes volumes), à la place des armures masquées, plus quelques pièces en
 * relief : casquette, pattes d'épaule, étui, sacoche, sac. Le bras gauche a sa propre texture (écusson de mission),
 * le droit porte l'écusson du service.
 */
public class UniformLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final HumanoidModel<AbstractClientPlayer> inner, outer;
    private final ModelPart crown, band, visor, epauR, epauL, holster, pouch, pack;

    public UniformLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        inner = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        outer = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 0).addBox(-5F, -11.2F, -5F, 10, 2, 10, new CubeDeformation(0.1F)), PartPose.ZERO);
        root.addOrReplaceChild("band", CubeListBuilder.create().texOffs(0, 12).addBox(-4.5F, -9.6F, -4.5F, 9, 2, 9, new CubeDeformation(0.2F)), PartPose.ZERO);
        root.addOrReplaceChild("visor", CubeListBuilder.create().texOffs(40, 0).addBox(-4F, -7.9F, -7.4F, 8, 1, 3), PartPose.ZERO);
        // Pattes d'épaule : un peu plus larges et profondes que la manche (±2,5) pour qu'aucune face ne se confonde avec elle
        root.addOrReplaceChild("epau_r", CubeListBuilder.create().texOffs(0, 24).addBox(-4.3F, -3.2F, -2.5F, 5, 1, 5, new CubeDeformation(0.18F)), PartPose.ZERO);
        root.addOrReplaceChild("epau_l", CubeListBuilder.create().texOffs(20, 24).addBox(-0.7F, -3.2F, -2.5F, 5, 1, 5, new CubeDeformation(0.18F)), PartPose.ZERO);
        root.addOrReplaceChild("holster", CubeListBuilder.create().texOffs(40, 24).addBox(-6.3F, 9.5F, -1.5F, 2, 4, 3), PartPose.ZERO);
        root.addOrReplaceChild("pouch", CubeListBuilder.create().texOffs(50, 24).addBox(4.3F, 9.5F, -1.5F, 2, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(0, 32).addBox(-3.5F, 1F, 3.1F, 7, 8, 3), PartPose.ZERO);
        ModelPart baked = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        crown = baked.getChild("crown"); band = baked.getChild("band"); visor = baked.getChild("visor");
        epauR = baked.getChild("epau_r"); epauL = baked.getChild("epau_l");
        holster = baked.getChild("holster"); pouch = baked.getChild("pouch"); pack = baked.getChild("pack");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limbSwing, float limbAmount,
                       float partial, float age, float yaw, float pitch) {
        if (!p.isInvisible() && !HoloSkin.on(p)) {
            fr.wecraft.rebirth.client.ClientSuit.Look look = fr.wecraft.rebirth.client.ClientSuit.look(p);
            if (look.jetpack() || look.lamp()) SuitGear.renderExtras(pose, buffers, light, getParentModel(), look.lamp(), look.jetpack(), look.thrusting(), age, ClientUniforms.suit(p));
        }
        ClientUniforms.Spec s = ClientUniforms.get(p.getUUID());
        if (s == null || p.isInvisible()) return;
        if (HoloSkin.on(p)) { HoloSkin.render(pose, buffers, getParentModel(), p); HoloSkin.uniform(pose, buffers, getParentModel()); return; }
        String tier = ClientUniforms.tier(p), t = s.template();
        String suit = ClientUniforms.suit(p);
        boolean eva = !suit.isEmpty();
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        if (eva) {   // combinaison complète : son maillage habille tout le corps
            patches(pose, buffers, light, p, m, s, t);
            SuitGear.render(pose, buffers, light, m, suit, ClientUniforms.accent(s, suit), s.kind(), s.count(), s.color());
            return;
        }
        fr.wecraft.rebirth.client.giant.GiantMesh relief = UniformGear.mesh(t);
        if (relief != null) {   // uniforme en volume
            patches(pose, buffers, light, p, m, s, t);
            UniformGear.backName(pose, buffers, light, m, s);
            UniformGear.render(pose, buffers, light, m, relief, s, tier);
            return;
        }
        // Pantalon (volume intérieur)
        m.copyPropertiesTo(inner);
        inner.setAllVisible(false);
        inner.body.visible = true; inner.rightLeg.visible = true; inner.leftLeg.visible = true;
        draw(pose, buffers, light, inner, ClientUniforms.texture(s, tier, suit, ClientUniforms.Part.LEGS));
        // Manches : volume intérieur, plus fines que le buste, qui reste ainsi entièrement visible de face
        ResourceLocation right = ClientUniforms.texture(s, tier, suit, ClientUniforms.Part.RIGHT);
        inner.setAllVisible(false);
        inner.rightArm.visible = true;
        draw(pose, buffers, light, inner, right);
        inner.setAllVisible(false);
        inner.leftArm.visible = true;
        draw(pose, buffers, light, inner, ClientUniforms.texture(s, tier, suit, ClientUniforms.Part.LEFT));
        // Veste et bottes (volume extérieur)
        m.copyPropertiesTo(outer);
        outer.setAllVisible(false);
        outer.body.visible = true; outer.rightLeg.visible = true; outer.leftLeg.visible = true;
        draw(pose, buffers, light, outer, right);
        // Pièces en relief
        int ov = OverlayTexture.NO_OVERLAY;
        // écussons d'abord : ils ouvrent d'autres tampons, qui fermeraient celui des pièces en relief
        patches(pose, buffers, light, p, m, s, t);
        var vc = buffers.getBuffer(RenderType.armorCutoutNoCull(ClientUniforms.texture(s, tier, suit, ClientUniforms.Part.PARTS)));
        if (UniformPainter.cap(t)) for (ModelPart part : new ModelPart[] {crown, band, visor}) { part.copyFrom(m.head); part.render(pose, vc, light, ov); }
        if (UniformPainter.epaulettes(t)) {
            epauR.copyFrom(m.rightArm); epauR.render(pose, vc, light, ov);
            epauL.copyFrom(m.leftArm); epauL.render(pose, vc, light, ov);
        }
        if (UniformPainter.holster(t)) { holster.copyFrom(m.body); holster.render(pose, vc, light, ov); }
        if (UniformPainter.pouch(t)) { pouch.copyFrom(m.body); pouch.render(pose, vc, light, ov); }
        if (UniformPainter.pack(t)) { pack.copyFrom(m.body); pack.render(pose, vc, light, ov); }
    }

    /**
     * Écussons (service à droite, mission puis unité à gauche) en décalques posés sur la face extérieure de la
     * manche, au-dessus de la peau, de la veste, de l'armure et de la combinaison : ils ne passent plus dessous.
     */
    private static void patches(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<AbstractClientPlayer> m,
                                ClientUniforms.Spec s, String t) {
        boolean slim = p.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        // l'armure est masquée par l'uniforme : on passe juste au-dessus de la couche extérieure de la peau (+0,25 px)
        boolean eva = !ClientUniforms.suit(p).isEmpty();
        // en combinaison, ils sont cousus sur la plaque latérale du bras, entre l'épaulière et le poignet : plus petits
        boolean bulky = ClientUniforms.suit(p).equals("eva");   // scaphandre : sur la coque d'épaule, puis sur l'avant-bras
        boolean relief = !eva && UniformGear.mesh(t) != null, ia = relief && t.startsWith("ia_");
        float side = relief ? UniformGear.side(t) : bulky ? 4.86f : eva ? 4.12f : (slim ? 2f : 3f) + 0.32f;
        float k = ia ? 0.6f : relief ? 0.92f : bulky ? 0.68f : eva ? 0.74f : 1f, top1 = ia ? -0.9f : bulky ? -1.1f : eva ? 1.5f : -2 + 7 / 8f, top2 = ia ? 2.6f : bulky ? 5.6f : eva ? 5.1f : -2 + 42 / 8f;
        if (m.rightArm.visible) decal(pose, buffers, light, m.rightArm, ClientUniforms.decal("service:" + t), -side, top1, false, k);
        if (m.leftArm.visible) {
            decal(pose, buffers, light, m.leftArm, ClientUniforms.decal("mission"), side, top1, true, k);
            if (s.unit() != null && !s.unit().isEmpty()) decal(pose, buffers, light, m.leftArm, ClientUniforms.decal("unit:" + s.unit()), relief && UniformGear.shortSleeves(t) ? (slim ? 2f : 3f) + 0.34f : side, top2, true, k);   // manche courte : à même le bras
        }
    }

    /** Un décalque sur la face de côté d'un bras (x = côté, en pixels du modèle), haut à {@code top}. */
    private static void decal(PoseStack pose, MultiBufferSource buffers, int light, ModelPart arm, ClientUniforms.Decal d, float x, float top, boolean left, float k) {
        if (d == null) return;
        float w = d.w() / 8f * k, h = d.h() / 8f * k, z0 = -w / 2, z1 = w / 2, y0 = top, y1 = top + h;
        pose.pushPose();
        arm.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        var e = pose.last();
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(d.id()));
        float nx = left ? 1 : -1;
        // vu de côté, l'avant du joueur (-z) est à gauche de l'image sur le bras gauche, à droite sur le bras droit
        float ua = left ? 0 : 1, ub = left ? 1 : 0;
        v(vc, e, x, y0, z0, ua, 0, nx, light); v(vc, e, x, y1, z0, ua, 1, nx, light);
        v(vc, e, x, y1, z1, ub, 1, nx, light); v(vc, e, x, y0, z1, ub, 0, nx, light);
        pose.popPose();
    }

    private static void v(com.mojang.blaze3d.vertex.VertexConsumer vc, PoseStack.Pose e, float x, float y, float z, float u, float vv, float nx, int light) {
        vc.addVertex(e, x, y, z).setColor(-1).setUv(u, vv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, nx, 0, 0);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<AbstractClientPlayer> m, ResourceLocation tex) {
        m.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(tex)), light, OverlayTexture.NO_OVERLAY, -1);
    }
}
