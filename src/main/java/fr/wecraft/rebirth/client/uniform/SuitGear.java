package fr.wecraft.rebirth.client.uniform;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.giant.BoxModel;
import fr.wecraft.rebirth.client.giant.GiantRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Équipement en relief des combinaisons, dessiné par-dessus le casque et le sac de base : visière, lampes, antenne,
 * module de poitrine, réservoirs du sac, épaulières, genouillères, gants et bottes (EVA) ; grande visière,
 * respirateur à cartouches, bandes adhésives, gants et bottes en caoutchouc (hazmat). Textures : atlas des machines.
 * Coordonnées en pixels dans le repère de chaque membre (y vers le bas, comme les modèles d'entité).
 */
public final class SuitGear {
    private static final ResourceLocation ATLAS = RebirthMod.id("textures/giant/atlas.png");
    private enum P { HEAD, BODY, RARM, LARM, RLEG, LLEG }
    private record Piece(P part, BoxModel.El el) {}

    private static final float[] GLASS = {2, 4, 4, 6}, CHROME = {10, 10, 12, 12}, DARK = {2, 0, 4, 2}, WHITE = {4, 6, 6, 8},
            PDARK = {2, 6, 4, 8}, AMBER = {8, 8, 10, 10}, RUBBER = {8, 4, 10, 6}, VENT = {6, 6, 8, 8}, SCREEN = {8, 10, 10, 12},
            LED = {14, 4, 16, 6}, STEEL = {12, 4, 14, 6}, ORANGE = {10, 6, 12, 8}, BLACK = {12, 10, 14, 12}, BOLTS = {4, 8, 6, 10},
            TANK = {6, 10, 8, 12}, RED = {0, 10, 2, 12};

    private static final List<Piece> EVA = new ArrayList<>(), HAZMAT = new ArrayList<>();

    private static void add(List<Piece> l, P p, float[] uv, float x0, float y0, float z0, float x1, float y1, float z1, float[] color, boolean glow) {
        BoxModel.El e = new BoxModel.El();
        e.from = new float[] {x0, y0, z0};
        e.to = new float[] {x1, y1, z1};
        for (String f : new String[] {"north", "south", "east", "west", "up", "down"}) e.faces.put(f, uv);
        if (color != null) e.color = color;
        e.glow = glow;
        l.add(new Piece(p, e));
    }
    private static void add(List<Piece> l, P p, float[] uv, float x0, float y0, float z0, float x1, float y1, float z1) { add(l, p, uv, x0, y0, z0, x1, y1, z1, null, false); }
    /** Même pièce sur les deux membres (bras ou jambes) : x miroir autour de l'axe du membre gauche. */
    private static void pair(List<Piece> l, P right, P left, float[] uv, float x0, float y0, float z0, float x1, float y1, float z1, float shift, float[] color, boolean glow) {
        add(l, right, uv, x0, y0, z0, x1, y1, z1, color, glow);
        add(l, left, uv, -x1 + shift, y0, z0, -x0 + shift, y1, z1, color, glow);
    }

    static {
        float[] gold = {1.0f, 0.78f, 0.38f}, red = {1f, 0.35f, 0.3f};
        // ---- EVA : casque
        add(EVA, P.HEAD, BOLTS, -5.4f, -0.8f, -5.4f, 5.4f, 0.8f, 5.4f);                       // anneau de cou
        add(EVA, P.HEAD, PDARK, -4.6f, -8.8f, -5.7f, 4.6f, -2.2f, -5.05f);                    // cadre de visière
        add(EVA, P.HEAD, GLASS, -3.9f, -8.1f, -5.9f, 3.9f, -2.9f, -5.6f, gold, false);        // visière dorée
        add(EVA, P.HEAD, WHITE, -1f, -10.7f, -4.5f, 1f, -10f, 4.5f);                          // arête
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 5.0f;
            add(EVA, P.HEAD, DARK, Math.min(x, x + s * 0.9f), -8.2f, -3.4f, Math.max(x, x + s * 0.9f), -5.8f, -0.8f);
            add(EVA, P.HEAD, AMBER, Math.min(x + s * 0.9f, x + s * 1.1f), -7.8f, -3.0f, Math.max(x + s * 0.9f, x + s * 1.1f), -6.2f, -1.2f, null, true);
        }
        add(EVA, P.HEAD, STEEL, 4.7f, -13f, 2f, 5.3f, -6f, 2.6f);                              // antenne
        add(EVA, P.HEAD, AMBER, 4.55f, -13.6f, 1.85f, 5.45f, -12.9f, 2.75f, red, true);
        // ---- EVA : buste et sac
        add(EVA, P.BODY, WHITE, -3f, 2.4f, -3.7f, 3f, 6.6f, -2.1f);                           // module de poitrine
        add(EVA, P.BODY, SCREEN, -2.5f, 2.9f, -3.85f, 0.5f, 5.4f, -3.7f, null, true);
        add(EVA, P.BODY, LED, 1f, 2.9f, -3.85f, 2.5f, 6f, -3.7f, null, true);
        for (int s = -1; s <= 1; s += 2) add(EVA, P.BODY, RUBBER, s < 0 ? -4.6f : 3.8f, 3.2f, -2.2f, s < 0 ? -3.8f : 4.6f, 4.1f, 3.4f);  // tuyaux
        add(EVA, P.BODY, PDARK, -4.4f, 9.4f, -2.5f, 4.4f, 10.6f, 2.5f);                       // ceinture
        add(EVA, P.BODY, STEEL, -1f, 9.2f, -2.7f, 1f, 10.8f, -2.4f);
        add(EVA, P.BODY, CHROME, -3.7f, 1f, 7f, -1.1f, 10f, 8.6f);                            // réservoirs du sac
        add(EVA, P.BODY, CHROME, 1.1f, 1f, 7f, 3.7f, 10f, 8.6f);
        add(EVA, P.BODY, VENT, -3.5f, -0.1f, 3.5f, 3.5f, 0.5f, 6.5f);
        add(EVA, P.BODY, DARK, -1f, 2f, 7f, 1f, 9f, 8f);
        add(EVA, P.BODY, AMBER, -0.6f, 2.5f, 8f, 0.6f, 3.5f, 8.2f, new float[] {0.4f, 1f, 0.5f}, true);
        add(EVA, P.BODY, AMBER, -0.6f, 4f, 8f, 0.6f, 5f, 8.2f, null, true);
        // ---- EVA : bras et jambes (droit, puis miroir pour le gauche : miroir exact)
        pair(EVA, P.RARM, P.LARM, WHITE, -3.7f, -2.7f, -2.7f, 1.4f, 0.7f, 2.7f, 0f, null, false);    // épaulières
        pair(EVA, P.RARM, P.LARM, ORANGE, -3.35f, 6.6f, -2.35f, 1.35f, 7.6f, 2.35f, 0f, null, false); // bagues de poignet
        pair(EVA, P.RARM, P.LARM, PDARK, -3.25f, 7.6f, -2.25f, 1.25f, 10.4f, 2.25f, 0f, null, false); // gants
        pair(EVA, P.RLEG, P.LLEG, WHITE, -2.4f, 3.8f, -2.7f, 2.4f, 6.6f, -1.9f, 0f, null, false);      // genouillères
        pair(EVA, P.RLEG, P.LLEG, PDARK, -2.45f, 8.8f, -2.45f, 2.45f, 12.2f, 2.45f, 0f, null, false);  // bottes
        pair(EVA, P.RLEG, P.LLEG, RUBBER, -2.55f, 12f, -2.9f, 2.55f, 12.6f, 2.55f, 0f, null, false);   // semelles

        // ---- Hazmat
        float[] tint = {0.55f, 0.8f, 0.85f};
        add(HAZMAT, P.HEAD, PDARK, -4.3f, -8f, -5.5f, 4.3f, -2f, -5.05f);
        add(HAZMAT, P.HEAD, GLASS, -3.7f, -7.5f, -5.75f, 3.7f, -2.6f, -5.45f, tint, false);
        add(HAZMAT, P.HEAD, DARK, -1.6f, -3.1f, -6.4f, 1.6f, -0.6f, -5.2f);                    // respirateur
        add(HAZMAT, P.HEAD, VENT, -1.2f, -2.6f, -6.55f, 1.2f, -1.0f, -6.4f);
        for (int s = -1; s <= 1; s += 2) {
            add(HAZMAT, P.HEAD, STEEL, s < 0 ? -4.6f : 2.4f, -3.2f, -6.0f, s < 0 ? -2.4f : 4.6f, -0.9f, -4.4f);   // cartouches
            add(HAZMAT, P.HEAD, RED, s < 0 ? -4.7f : 2.3f, -3.3f, -6.2f, s < 0 ? -2.3f : 4.7f, -2.7f, -5.9f);
        }
        add(HAZMAT, P.BODY, ORANGE, -2.2f, 1.5f, 7f, 2.2f, 9.5f, 9.2f);                          // bouteille dorsale
        add(HAZMAT, P.BODY, STEEL, -0.8f, 0.7f, 7.6f, 0.8f, 1.5f, 8.6f);
        add(HAZMAT, P.BODY, BLACK, -4.35f, 8.9f, -2.35f, 4.35f, 10f, 2.35f);                  // bande de taille
        pair(HAZMAT, P.RARM, P.LARM, BLACK, -3.3f, 7.8f, -2.3f, 1.3f, 8.8f, 2.3f, 0f, null, false);
        pair(HAZMAT, P.RARM, P.LARM, RUBBER, -3.2f, 8.8f, -2.2f, 1.2f, 10.3f, 2.2f, 0f, null, false);
        pair(HAZMAT, P.RLEG, P.LLEG, BLACK, -2.3f, 9.2f, -2.3f, 2.3f, 10.2f, 2.3f, 0f, null, false);
        pair(HAZMAT, P.RLEG, P.LLEG, RUBBER, -2.35f, 10.2f, -2.35f, 2.35f, 12.3f, 2.35f, 0f, null, false);
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<?> m, String suit) {
        List<Piece> list = "hazmat".equals(suit) ? HAZMAT : EVA;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        for (Piece pc : list) {
            ModelPart part = switch (pc.part) {
                case HEAD -> m.head; case BODY -> m.body; case RARM -> m.rightArm; case LARM -> m.leftArm; case RLEG -> m.rightLeg; case LLEG -> m.leftLeg;
            };
            if (!part.visible) continue;
            pose.pushPose();
            part.translateAndRotate(pose);
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            BoxModel.El e = pc.el;
            GiantRenderer.box(vc, pose.last(), e, e.glow ? LightTexture.FULL_BRIGHT : light, e.color[0], e.color[1], e.color[2]);
            pose.popPose();
        }
    }

    private static final List<Piece> JETPACK = new ArrayList<>(), LAMP = new ArrayList<>(), FLAME = new ArrayList<>();
    static {
        // Jetpack : deux tuyères sous un carénage, par-dessus le sac
        add(JETPACK, P.BODY, PDARK, -4.2f, 0.5f, 4.2f, 4.2f, 9.5f, 6.4f);                      // plaque dorsale
        for (int s = -1; s <= 1; s += 2) {
            float x0 = s < 0 ? -4.6f : 1.2f, x1 = s < 0 ? -1.2f : 4.6f;
            add(JETPACK, P.BODY, CHROME, x0, 0.0f, 6.4f, x1, 9.0f, 9.6f);                      // réservoirs
            add(JETPACK, P.BODY, ORANGE, x0 - 0.1f, 2.0f, 6.3f, x1 + 0.1f, 2.8f, 9.7f);        // bandes
            add(JETPACK, P.BODY, DARK, x0 + 0.5f, 9.0f, 6.9f, x1 - 0.5f, 11.2f, 9.1f);          // tuyères
            add(JETPACK, P.BODY, BLACK, x0 + 0.9f, 11.2f, 7.3f, x1 - 0.9f, 11.5f, 8.7f);
            add(FLAME, P.BODY, AMBER, x0 + 1.0f, 11.5f, 7.4f, x1 - 1.0f, 15.5f, 8.6f, new float[] {1f, 0.7f, 0.3f}, true);
            add(FLAME, P.BODY, AMBER, x0 + 1.4f, 15.5f, 7.7f, x1 - 1.4f, 18.0f, 8.3f, new float[] {0.5f, 0.8f, 1f}, true);
        }
        add(JETPACK, P.BODY, SCREEN, -1.0f, 1.5f, 9.6f, 1.0f, 3.5f, 9.8f, null, true);
        // Lampe de casque, sur le côté droit
        add(LAMP, P.HEAD, DARK, -6.4f, -7.4f, -3.6f, -5.0f, -5.0f, 0.2f);
        add(LAMP, P.HEAD, AMBER, -6.3f, -7.1f, -3.8f, -5.1f, -5.3f, -3.6f, new float[] {1f, 0.98f, 0.85f}, true);
    }

    /** Jetpack (et sa flamme pendant la poussée) et lampe de casque allumée, visibles de tous. */
    public static void renderExtras(PoseStack pose, MultiBufferSource buffers, int light, HumanoidModel<?> m, boolean lamp, boolean jet, boolean thrust, float age) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        List<Piece> l = new ArrayList<>();
        if (jet) { l.addAll(JETPACK); if (thrust && ((int) (age * 3)) % 2 == 0 || thrust) l.addAll(FLAME); }
        if (lamp) l.addAll(LAMP);
        for (Piece pc : l) {
            ModelPart part = pc.part == P.HEAD ? m.head : m.body;
            pose.pushPose();
            part.translateAndRotate(pose);
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            BoxModel.El e = pc.el;
            GiantRenderer.box(vc, pose.last(), e, e.glow ? LightTexture.FULL_BRIGHT : light, e.color[0], e.color[1], e.color[2]);
            pose.popPose();
        }
    }

    private SuitGear() {}
}
