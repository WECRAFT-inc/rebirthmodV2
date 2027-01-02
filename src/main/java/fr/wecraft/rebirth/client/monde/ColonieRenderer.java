package fr.wecraft.rebirth.client.monde;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.PlanetTextures;
import fr.wecraft.rebirth.client.giant.GiantRenderer;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.monde.Colonie;
import fr.wecraft.rebirth.monde.Mondes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Le Cœur de colonie, et au milieu du méridien l'hologramme de la planète où il est posé : un cube qui tourne, comme elle dans l'espace. */
public class ColonieRenderer extends GiantRenderer<Colonie> {
    private static final int RANGS = 16;
    /** Coins d'une face, vus de l'extérieur, à suivre avec (u, v) ; même ordre que PlanetTextures : haut, bas, nord, sud, est, ouest. */
    private static float[] point(int f, float a, float b) {
        return switch (f) { case 0 -> new float[]{a, 1, b}; case 1 -> new float[]{a, -1, -b}; case 2 -> new float[]{-a, -b, -1}; case 3 -> new float[]{a, -b, 1}; case 4 -> new float[]{1, -b, -a}; default -> new float[]{-1, -b, a}; };
    }
    private static final float[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}};

    public ColonieRenderer(BlockEntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(Colonie be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.render(be, pt, pose, buffers, light, overlay);
        if (be.getLevel() == null) return;
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); double d2 = be.renderBox().distanceToSqr(cam); if (d2 > 96 * 96) return;
        Mondes.Monde m = Mondes.de(be.getLevel()); int air = 0x8CC8FF; try { if (m != null) air = Integer.parseInt(m.brume.replace("#", ""), 16); } catch (NumberFormatException ignored) {}
        float t = (be.getLevel().getGameTime() % 72000 + pt) / 20f, h = 12.6f;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5); pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot())); pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.translate(0, 60 + 0.5f * (float) Math.sin(t * 0.9), -32); pose.mulPose(Axis.ZP.rotationDegrees(14)); pose.mulPose(Axis.YP.rotationDegrees(t * 9 % 360));
        astre(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(PlanetTextures.get(m == null ? "terre" : m.id, "earth", air))), h, t, d2 > 32 * 32 ? 1 : RANGS);
        VertexConsumer v = buffers.getBuffer(RenderType.entityTranslucentEmissive(PlanetTextures.white())); int rgb = Gfx.mix(0xFF000000 | air, 0xFF62E6F2, 0.45f) & 0xFFFFFF;
        for (int f = 0; f < 6; f++) { face(pose, v, f, h * 1.10f, 0x16000000 | rgb); face(pose, v, f, h * 1.19f, 0x0C000000 | rgb); }
        // arêtes : le trait de l'hologramme
        float e = h * 1.012f, k = 0.16f; for (int a = 0; a < 4; a++) { float p = (a & 1) == 0 ? -e : e, q = a < 2 ? -e : e; barre(pose, v, -e, p, q, e, p, q, k, 0xB0000000 | rgb); barre(pose, v, p, -e, q, p, e, q, k, 0xB0000000 | rgb); barre(pose, v, p, q, -e, p, q, e, k, 0xB0000000 | rgb); }
        // le plan de balayage monte et redescend
        float y = e * (float) Math.sin(t * 0.8), w = h * 1.06f; PoseStack.Pose P = pose.last(); int c = 0x38000000 | rgb;
        v.addVertex(P, -w, y, -w).setColor(c).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, 0, 1, 0); v.addVertex(P, -w, y, w).setColor(c).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, 0, 1, 0);
        v.addVertex(P, w, y, w).setColor(c).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, 0, 1, 0); v.addVertex(P, w, y, -w).setColor(c).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, 0, 1, 0);
        pose.popPose();
    }

    /** Les six faces de la planète, en rangs dont la transparence ondule : les lignes de l'hologramme. */
    private static void astre(PoseStack pose, VertexConsumer v, float h, float t, int rangs) {
        PoseStack.Pose P = pose.last();
        for (int f = 0; f < 6; f++) for (int i = 0; i < rangs; i++) {
            float b0 = i * 2f / rangs - 1, b1 = (i + 1) * 2f / rangs - 1; double onde = Math.sin((f < 2 ? 1 : -b0) * 9 - t * 2.4) * 0.5 + 0.5; int al = rangs == 1 ? 205 : (int) (178 + 62 * onde - (i % 2) * 26), c = al << 24 | 0xE4F6FF;
            float v0 = (f + (b0 + 1) / 2) / 6f, v1 = (f + (b1 + 1) / 2) / 6f; float[][] q = {point(f, -1, b0), point(f, -1, b1), point(f, 1, b1), point(f, 1, b0)}; float[][] uv = {{0, v0}, {0, v1}, {1, v1}, {1, v0}};
            for (int k = 0; k < 4; k++) v.addVertex(P, q[k][0] * h, q[k][1] * h, q[k][2] * h).setColor(c).setUv(uv[k][0], uv[k][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, N[f][0], N[f][1], N[f][2]);
        }
    }
    private static void face(PoseStack pose, VertexConsumer v, int f, float h, int c) {
        PoseStack.Pose P = pose.last(); float[][] q = {point(f, -1, -1), point(f, -1, 1), point(f, 1, 1), point(f, 1, -1)};
        for (int k = 0; k < 4; k++) v.addVertex(P, q[k][0] * h, q[k][1] * h, q[k][2] * h).setColor(c).setUv(k > 1 ? 1 : 0, k == 1 || k == 2 ? 1 : 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, N[f][0], N[f][1], N[f][2]);
    }
    /** Arête : une boîte fine le long d'un axe. */
    private static void barre(PoseStack pose, VertexConsumer v, float x0, float y0, float z0, float x1, float y1, float z1, float k, int c) {
        pose.pushPose(); pose.translate((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2); pose.scale((x1 - x0) / 2 + k, (y1 - y0) / 2 + k, (z1 - z0) / 2 + k); for (int f = 0; f < 6; f++) face(pose, v, f, 1, c); pose.popPose();
    }
}
