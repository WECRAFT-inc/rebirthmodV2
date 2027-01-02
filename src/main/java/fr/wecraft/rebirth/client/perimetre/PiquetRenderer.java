package fr.wecraft.rebirth.client.perimetre;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.client.PlanetTextures;
import fr.wecraft.rebirth.perimetre.Perimetres;
import fr.wecraft.rebirth.perimetre.PiquetBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** La barrière, d'un piquet au suivant : cinq faisceaux tendus, un voile à peine visible, une onde qui court de l'un à l'autre. */
public class PiquetRenderer implements BlockEntityRenderer<PiquetBlockEntity> {
    private static final int CYAN = 0x62E6F2;
    public PiquetRenderer(BlockEntityRendererProvider.Context c) {}

    @Override
    public void render(PiquetBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos n = be.suivant(); if (n == null || !be.actif() || be.getLevel() == null) return;
        BlockPos a = be.getBlockPos(); float dx = n.getX() - a.getX(), dy = n.getY() - a.getY(), dz = n.getZ() - a.getZ(), L = (float) Math.sqrt(dx * dx + dz * dz); if (L < 0.5f) return;
        float t = (be.getLevel().getGameTime() % 24000 + pt) / 20f, nx = -dz / L, nz = dx / L; int pas = Math.max(1, Math.round(L / 1.5f));
        pose.pushPose(); pose.translate(0.5, 0, 0.5); PoseStack.Pose P = pose.last(); VertexConsumer v = buffers.getBuffer(RenderType.entityTranslucentEmissive(PlanetTextures.white()));
        for (int i = 0; i < pas; i++) {
            float k0 = i / (float) pas, k1 = (i + 1) / (float) pas; int c0 = voile(k0 * L, t), c1 = voile(k1 * L, t);
            quad(v, P, dx * k0, dy * k0, dz * k0, dx * k1, dy * k1, dz * k1, 0.05f, Perimetres.HAUT, c0, c1, nx, nz);
            for (int b = 0; b < 5; b++) { float y = 0.45f + b * (Perimetres.HAUT - 0.7f) / 4f, f = 0.5f + 0.5f * (float) Math.sin(t * 7 + b * 1.9 + k0 * L * 0.9); int al = (int) (120 + 100 * f); quad(v, P, dx * k0, dy * k0, dz * k0, dx * k1, dy * k1, dz * k1, y - 0.022f, y + 0.022f, al << 24 | 0xC8FAFF, al << 24 | 0xC8FAFF, nx, nz); quad(v, P, dx * k0, dy * k0, dz * k0, dx * k1, dy * k1, dz * k1, y - 0.09f, y + 0.09f, al / 4 << 24 | CYAN, al / 4 << 24 | CYAN, nx, nz); }
        }
        pose.popPose();
    }
    private static int voile(float s, float t) { double o = Math.pow(0.5 + 0.5 * Math.sin(s * 0.55 - t * 3.2), 6); return (int) (20 + 46 * o) << 24 | CYAN; }
    private static void quad(VertexConsumer v, PoseStack.Pose P, float x0, float y0, float z0, float x1, float y1, float z1, float b, float h, int c0, int c1, float nx, float nz) {
        sommet(v, P, x0, y0 + b, z0, c0, 0, 1, nx, nz); sommet(v, P, x1, y1 + b, z1, c1, 1, 1, nx, nz); sommet(v, P, x1, y1 + h, z1, c1, 1, 0, nx, nz); sommet(v, P, x0, y0 + h, z0, c0, 0, 0, nx, nz);
    }
    private static void sommet(VertexConsumer v, PoseStack.Pose P, float x, float y, float z, int c, float u, float w, float nx, float nz) { v.addVertex(P, x, y, z).setColor(c).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(P, nx, 0, nz); }

    @Override public boolean shouldRenderOffScreen(PiquetBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 128; }
    @Override public boolean shouldRender(PiquetBlockEntity be, Vec3 c) { return Vec3.atCenterOf(be.getBlockPos()).closerThan(c, 128); }
    @Override public AABB getRenderBoundingBox(PiquetBlockEntity be) { AABB b = new AABB(be.getBlockPos()).expandTowards(0, Perimetres.HAUT, 0); return be.suivant() == null ? b : b.minmax(new AABB(be.suivant()).expandTowards(0, Perimetres.HAUT, 0)); }
}
