package fr.wecraft.rebirth.client.uniform;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.client.giant.GiantMesh;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Combinaisons portées : un maillage par combinaison (tools/kit/armures.py), découpé en groupes qui suivent chacun un
 * membre du modèle. Les liserés prennent la couleur du métier, les bandes et l'insigne celle du grade.
 * Jetpack et lampe de casque s'y ajoutent, avec ou sans combinaison.
 */
public final class SuitGear {
    /** Ordre des groupes du fichier. */
    private static final int HEAD = 0, BODY = 1, RARM = 2, LARM = 3, RLEG = 4, LLEG = 5, RBOOT = 6, LBOOT = 7, RANK = 8, BADGE = 32;
    /** Liseré quand on ne connaît pas le métier du porteur. */
    public static final int PLAIN = 0x3FA9B4;

    private static ModelPart limb(HumanoidModel<?> m, int g) {
        return switch (g) {
            case HEAD -> m.head; case BODY -> m.body; case RARM -> m.rightArm; case LARM -> m.leftArm; case RLEG, RBOOT -> m.rightLeg; default -> m.leftLeg;
        };
    }

    /** Un groupe, dans le repère de son membre (le maillage a y vers le haut et le visage vers +z : demi-tour autour de x). */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<?> m, GiantMesh mesh, int limb, int group, int tint) {
        ModelPart part = limb(m, limb);
        if (!part.visible) return;
        pose.pushPose();
        part.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180));
        mesh.part(pose.last(), buffers, light, group, tint);
        pose.popPose();
    }

    /** Combinaison complète d'un membre d'équipage : liserés du métier, bandes et insigne du grade. */
    public static void render(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<?> m, String suit, int tint, String kind, int count, int color) {
        GiantMesh mesh = GiantMesh.get("armure_" + suit);
        if (mesh == null) return;
        for (int g = HEAD; g <= LBOOT; g++) draw(pose, buffers, light, m, mesh, g, g, tint);
        int n = "none".equals(kind) ? 0 : Math.max(0, Math.min(4, count));
        for (int i = 0; i < n; i++) for (int l = HEAD; l <= LLEG; l++) draw(pose, buffers, light, m, mesh, l, RANK + i * 6 + l - HEAD, color);
        int k = switch (kind) { case "bar" -> 0; case "star" -> 1; case "chevron" -> 2; default -> -1; };
        if (k >= 0 && n > 0) draw(pose, buffers, light, m, mesh, BODY, BADGE + k * 4 + n - 1, color);
    }

    /** Pièce par pièce, sur n'importe quel porteur sans uniforme (joueur sans fiche, porte-armure). */
    public static void renderWorn(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<?> m, net.minecraft.world.entity.LivingEntity e) {
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (slot.getType() != net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR) continue;
            var it = e.getItemBySlot(slot).getItem();
            String suit = it instanceof fr.wecraft.rebirth.item.EvaSuitItem q ? q.kind.name().toLowerCase(java.util.Locale.ROOT) : it instanceof fr.wecraft.rebirth.health.HazmatSuitItem ? "hazmat" : null;
            GiantMesh mesh = suit == null ? null : GiantMesh.get("armure_" + suit);
            if (mesh == null) continue;
            int from = switch (slot) { case HEAD -> HEAD; case CHEST -> BODY; case LEGS -> RLEG; default -> RBOOT; }, to = switch (slot) { case HEAD -> HEAD; case CHEST -> LARM; case LEGS -> LLEG; default -> LBOOT; };
            for (int g = from; g <= to; g++) draw(pose, buffers, light, m, mesh, g, g, PLAIN);
        }
    }

    /** Recul du jetpack derrière le sac de la combinaison, en pixels. */
    private static float back(String suit) { return switch (suit) { case "eva" -> 7.9f; case "et" -> 6.6f; case "hazmat" -> 5.7f; default -> 0f; }; }

    /** Jetpack (et sa flamme pendant la poussée) et lampe de casque allumée, visibles de tous. */
    public static void renderExtras(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<?> m, boolean lamp, boolean jet, boolean thrust, float age, String suit) {
        if (jet) {
            float dz = back(suit);
            GiantMesh mesh = GiantMesh.get("armure_jetpack");
            if (mesh != null && m.body.visible) {
                pose.pushPose();
                m.body.translateAndRotate(pose);
                pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
                pose.translate(0, 0, dz);
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180));
                mesh.part(pose.last(), buffers, light, 0, PLAIN);
                pose.popPose();
            }
            if (thrust) flames(pose, buffers, m, age, dz);
        }
        GiantMesh l = lamp ? GiantMesh.get("armure_lampe") : null;
        if (l != null) draw(pose, buffers, light, m, l, HEAD, 0, PLAIN);
    }

    /**
     * Flamme des tuyères : cônes emboîtés en plans croisés, additifs, cœur bleu-blanc et gaine orange qui s'effiloche ;
     * longueur et largeur vacillent à chaque image, une onde de choc (disques de Mach) brille dans le jet.
     */
    private static void flames(PoseStack pose, MultiBufferSource buffers, HumanoidModel<?> m, float age, float dz) {
        VertexConsumer vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.lightning());
        pose.pushPose();
        m.body.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        org.joml.Matrix4f mat = pose.last().pose();
        for (int s = -1; s <= 1; s += 2) {
            float cx = s * 3.2f, cz = 5.5f + dz, y0 = 11.3f;
            double seed = age * 1.7 + s * 3.1;
            float flick = (float) (0.85 + 0.15 * Math.sin(seed * 5.3) + 0.1 * Math.sin(seed * 13.7));
            // gaine extérieure orange, puis jaune, puis cœur bleuté
            cone(vc, mat, cx, y0, cz, 1.35f, 0.25f, 9.5f * flick, 1.0f, 0.45f, 0.12f, 0.55f, 0f);
            cone(vc, mat, cx, y0, cz, 1.0f, 0.15f, 6.5f * flick, 1.0f, 0.78f, 0.35f, 0.7f, 0.1f);
            cone(vc, mat, cx, y0, cz, 0.6f, 0.05f, 3.6f * flick, 0.55f, 0.8f, 1.0f, 0.95f, 0.3f);
            // disques de Mach
            for (int k = 0; k < 3; k++) {
                float yy = y0 + 1.6f + k * 1.9f * flick, r = 0.5f - k * 0.1f;
                float a = 0.55f - k * 0.15f;
                quadH(vc, mat, cx, yy, cz, r, 1f, 0.9f, 0.7f, a);
            }
        }
        pose.popPose();
    }

    /** Cône en 3 plans croisés, opaque à la base et transparent au bout ; {@code twist} tourne les plans. */
    private static void cone(VertexConsumer vc, org.joml.Matrix4f mat, float cx, float y0, float cz, float r0, float r1, float len,
                             float r, float g, float b, float a0, float twist) {
        float y1 = y0 + len;
        for (int i = 0; i < 3; i++) {
            double ang = twist + i * Math.PI / 3;
            float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
            vc.addVertex(mat, cx - dx * r0, y0, cz - dz * r0).setColor(r, g, b, a0);
            vc.addVertex(mat, cx - dx * r1, y1, cz - dz * r1).setColor(r * 0.8f, g * 0.4f, b * 0.3f, 0f);
            vc.addVertex(mat, cx + dx * r1, y1, cz + dz * r1).setColor(r * 0.8f, g * 0.4f, b * 0.3f, 0f);
            vc.addVertex(mat, cx + dx * r0, y0, cz + dz * r0).setColor(r, g, b, a0);
        }
    }

    private static void quadH(VertexConsumer vc, org.joml.Matrix4f mat, float cx, float y, float cz, float rr, float r, float g, float b, float a) {
        vc.addVertex(mat, cx - rr, y, cz - rr).setColor(r, g, b, a);
        vc.addVertex(mat, cx - rr, y, cz + rr).setColor(r, g, b, a);
        vc.addVertex(mat, cx + rr, y, cz + rr).setColor(r, g, b, a);
        vc.addVertex(mat, cx + rr, y, cz - rr).setColor(r, g, b, a);
    }

    /**
     * Pose en vol au jetpack : jambes pendantes légèrement fléchies qui flottent, bras écartés pour l'équilibre —
     * plus de pas de marche dans le vide.
     */
    public static void flightPose(HumanoidModel<?> m, net.minecraft.world.entity.LivingEntity e, float age) {
        if (!(e instanceof net.minecraft.world.entity.player.Player p) || p.onGround() || p.isInWater() || p.isPassenger() || p.isFallFlying()) return;
        var look = fr.wecraft.rebirth.client.ClientSuit.look(p);
        if (!look.jetpack() || !look.thrusting() && p.getDeltaMovement().y < -0.6) return;
        float sway = (float) Math.sin(age * 0.12) * 0.06f;
        double h = Math.hypot(p.getDeltaMovement().x, p.getDeltaMovement().z);
        float lean = (float) Math.min(0.35, h * 0.9);      // jambes vers l'arrière quand on avance
        m.rightLeg.xRot = 0.12f + lean + sway;
        m.leftLeg.xRot = 0.32f + lean - sway;
        m.rightLeg.zRot = 0.06f;
        m.leftLeg.zRot = -0.06f;
        m.rightLeg.yRot = 0; m.leftLeg.yRot = 0;
        if (m.attackTime <= 0 && m.rightArmPose == HumanoidModel.ArmPose.EMPTY) { m.rightArm.xRot = 0.1f + lean * 0.5f; m.rightArm.zRot = 0.32f + sway; }
        if (m.leftArmPose == HumanoidModel.ArmPose.EMPTY) { m.leftArm.xRot = 0.1f + lean * 0.5f; m.leftArm.zRot = -0.32f - sway; }
    }

    private SuitGear() {}
}
