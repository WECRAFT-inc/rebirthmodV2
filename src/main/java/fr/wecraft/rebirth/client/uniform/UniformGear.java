package fr.wecraft.rebirth.client.uniform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.GiantMesh;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Uniformes en volume (tools/kit/uniformes.py) : un maillage par métier, huit groupes pour les membres, puis la ceinture (couleur de
 * l'armure portée) et les liserés d'épaule. Galons, étoiles, chevrons, pattes de col et insignes d'épaule viennent d'un maillage commun.
 */
public final class UniformGear {
    private UniformGear() {}
    private static final int BELT = 8, EDGE = 9;
    /** Groupes du maillage des grades. */
    private static final int BAR = 0, BRAID = 10, STAR = 12, CHEVRON = 18, COLLAR = 23, SHOULDER = 32;

    /** null : pas de maillage (pack « uniformes basiques » choisi, ou ressources incomplètes) : anciens uniformes plats. */
    public static GiantMesh mesh(String template) {
        if (ClientUniforms.basic()) return null;
        GiantMesh m = GiantMesh.get("uniforme_" + (template.equals("ia_holo") ? "ia_bord" : template));
        return m != null ? m : GiantMesh.get("uniforme_equipage");
    }
    static boolean shortSleeves(String t) { return t.equals("colon") || t.equals("agronome") || t.equals("infirmier") || t.equals("constructeur"); }
    /** Distance de l'écusson à l'axe du bras : au ras de la manche, ou de l'empiècement d'épaule. */
    static float side(String t) { return switch (t) { case "ia_bord", "ia_holo" -> 4.02f; case "explorateur", "ingenieur", "chercheur", "technicien", "pompier" -> 3.86f; default -> 3.56f; }; }

    private static void draw(PoseStack pose, MultiBufferSource buf, int light, ModelPart part, GiantMesh mesh, int group, int tint, float dy) {
        if (!part.visible || group >= mesh.groups()) return;
        pose.pushPose();
        part.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        if (dy != 0) pose.translate(0, dy, 0);
        mesh.part(pose.last(), buf, light, group, tint);
        pose.popPose();
    }

    static void render(PoseStack pose, MultiBufferSource buf, int light, HumanoidModel<?> m, GiantMesh mesh, ClientUniforms.Spec s, String tier) {
        for (int g = 0; g < 8; g++) draw(pose, buf, light, SuitGear.limb(m, g), mesh, g, 0xFFFFFF, 0);
        int belt = UniformPainter.tierColor(tier) & 0xFFFFFF;
        draw(pose, buf, light, m.body, mesh, BELT, belt == 0 ? s.template().startsWith("ia_") ? 0x2C6E86 : 0x3E3730 : belt, 0);
        int n = "none".equals(s.kind()) ? 0 : Math.max(0, Math.min(5, s.count())), edge = n > 0 ? s.color() : ClientUniforms.accent(s, "eva");
        draw(pose, buf, light, m.rightArm, mesh, EDGE, edge, 0); draw(pose, buf, light, m.leftArm, mesh, EDGE + 1, edge, 0);
        if (n > 0) ranks(pose, buf, light, m, s, n, true, true, true);
    }

    private static void ranks(PoseStack pose, MultiBufferSource buf, int light, HumanoidModel<?> m, ClientUniforms.Spec s, int n, boolean right, boolean left, boolean body) {
        GiantMesh r = GiantMesh.get("uniforme_grades"); if (r == null) return;
        String t = s.template(); boolean court = shortSleeves(t); float dy = court ? 5.6f : 0; int c = s.color(), k = switch (s.kind()) { case "bar" -> 0; case "star" -> 1; default -> 2; };
        for (int q = 0; q < 2; q++) {
            if (q == 0 ? !right : !left) continue;
            ModelPart arm = q == 0 ? m.rightArm : m.leftArm;
            if (k == 0) for (int i = 0; i < n; i++) draw(pose, buf, light, arm, r, BAR + i * 2 + q, c, dy);
            else if (k == 1) { draw(pose, buf, light, arm, r, BRAID + q, c, dy); draw(pose, buf, light, arm, r, STAR + (Math.min(3, n) - 1) * 2 + q, c, dy); }
            else if (q == 0 && !court) for (int i = 0; i < n; i++) draw(pose, buf, light, arm, r, CHEVRON + i, c, 0);
            if (UniformPainter.epaulettes(t) && !t.startsWith("ia_")) draw(pose, buf, light, arm, r, SHOULDER + k * 8 + (Math.min(4, n) - 1) * 2 + q, c, 0);
        }
        if (body && !t.startsWith("ia_")) draw(pose, buf, light, m.body, r, COLLAR + k * 3 + Math.min(3, n) - 1, c, 0);
    }

    /** Manche vue à la première personne : uniforme ou combinaison. */
    public static void hand(PoseStack pose, MultiBufferSource buf, int light, HumanoidModel<?> m, AbstractClientPlayer p, boolean right) {
        ModelPart arm = right ? m.rightArm : m.leftArm; int g = right ? 2 : 3;
        String suit = ClientUniforms.suit(p); ClientUniforms.Spec s = ClientUniforms.get(p.getUUID());
        if (!suit.isEmpty()) { GiantMesh a = GiantMesh.get("armure_" + suit); if (a != null) draw(pose, buf, light, arm, a, g, s == null ? SuitGear.PLAIN : ClientUniforms.accent(s, suit), 0); return; }
        GiantMesh u = s == null ? null : mesh(s.template()); if (u == null) return;
        if (HoloSkin.on(p)) { HoloSkin.limb(pose, buf, arm, u, g); return; }
        draw(pose, buf, light, arm, u, g, 0xFFFFFF, 0);
        int n = "none".equals(s.kind()) ? 0 : Math.max(0, Math.min(5, s.count()));
        draw(pose, buf, light, arm, u, EDGE + (right ? 0 : 1), n > 0 ? s.color() : ClientUniforms.accent(s, "eva"), 0);
        if (n > 0) ranks(pose, buf, light, m, s, n, right, !right, false);
    }

    /** Nom au dos, cousu sur ce que chaque tenue a de plus en arrière. */
    static void backName(PoseStack pose, MultiBufferSource buf, int light, HumanoidModel<?> m, ClientUniforms.Spec s) {
        if (s.name() == null || s.name().isBlank() || !UniformPainter.backName(s.template()) || !m.body.visible) return;
        ClientUniforms.Decal d = ClientUniforms.decal("name:" + s.name()); if (d == null) return;
        float[] at = switch (s.template()) {   // hauteur du centre, recul (px)
            case "armee" -> new float[]{1.75f, 4.1f}; case "securite" -> new float[]{1.7f, 3.95f}; case "explorateur" -> new float[]{6.6f, 8.4f}; case "chercheur" -> new float[]{4f, 3.3f}; case "pompier" -> new float[]{2.9f, 3.45f};
            case "logistique", "mineur" -> new float[]{2.6f, 3.16f}; case "pilote" -> new float[]{2.6f, 3.1f}; default -> new float[]{1.9f, 2.86f};
        };
        float k = s.template().equals("explorateur") ? 0.85f : 1f, w = d.w() / 16f * k, h = d.h() / 16f * k;
        pose.pushPose(); m.body.translateAndRotate(pose); pose.scale(1 / 16f, 1 / 16f, 1 / 16f); var e = pose.last(); VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(d.id())); float z = at[1], y0 = at[0] - h, y1 = at[0] + h;
        vert(vc, e, w, y0, z, 0, 0, light); vert(vc, e, -w, y0, z, 1, 0, light); vert(vc, e, -w, y1, z, 1, 1, light); vert(vc, e, w, y1, z, 0, 1, light);
        pose.popPose();
    }
    private static void vert(VertexConsumer vc, PoseStack.Pose e, float x, float y, float z, float u, float v, int light) { vc.addVertex(e, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, 0, 0, 1); }
    static final int BRIGHT = LightTexture.FULL_BRIGHT;
}
