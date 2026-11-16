package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Porte pressurisée : cadre et panneaux coulissants (deux battants qui rentrent dans le cadre, ou un seul pour
 * les portes d'un bloc de large), avec un voyant d'état de chaque côté.
 */
public class PressureDoorRenderer implements BlockEntityRenderer<PressureDoorBlockEntity> {
    private static final float F = 2f / 16, PN0 = 6f / 16, PN1 = 10f / 16, FN0 = 5f / 16, FN1 = 11f / 16;

    public PressureDoorRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(RebirthMod.id("block/" + name));
    }

    @Override
    public void render(PressureDoorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.isController() || be.doorId().isEmpty()) return;
        int w = be.width(), h = be.height();
        float p = be.progress(partial);
        Direction r = be.right(), u = be.up(), n = be.normal();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Matrix4f(r.getStepX(), r.getStepY(), r.getStepZ(), 0, u.getStepX(), u.getStepY(), u.getStepZ(), 0,
                n.getStepX(), n.getStepY(), n.getStepZ(), 0, 0, 0, 0, 1));
        pose.translate(-0.5, -0.5, -0.5);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        TextureAtlasSprite panel = sprite("door_panel"), frame = sprite("door_frame");
        int lt = light(be, w / 2, h / 2);

        // Cadre
        box(vc, pose, 0, 0, FN0, F, h, FN1, frame, -1, lt);
        box(vc, pose, w - F, 0, FN0, w, h, FN1, frame, -1, lt);
        box(vc, pose, F, h - F, FN0, w - F, h, FN1, frame, -1, lt);
        box(vc, pose, F, 0, FN0, w - F, F, FN1, frame, -1, lt);

        // Panneaux, coupés au bord intérieur du cadre
        if (p < 0.999f) {
            if (w >= 2) {
                float half = w / 2f, s = p * (half - F);
                panelPart(vc, pose, be, F - s, half - s, F, h - F, panel);
                panelPart(vc, pose, be, half + s, w - F + s, F, h - F, panel);
            } else {
                float s = p * (h - 2 * F);
                panelPart(vc, pose, be, F, w - F, F + s, h - F + s, panel);
            }
        }

        // Voyants : vert ouvert, blanc fermé, orange verrouillé, rouge scellé
        int col = be.isLockedDown() ? 0xFFFF3030 : be.isLocked() ? 0xFFFFA020 : be.isOpen() ? 0xFF40FF70 : 0xFFE8F4FF;
        float cx = w / 2f;
        box(vc, pose, cx - 0.12f, h - F * 0.75f, FN0 - 0.01f, cx + 0.12f, h - F * 0.25f, FN1 + 0.01f, frame, col, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** Panneau découpé par case (texture répétée bloc par bloc), limité à l'ouverture. */
    private void panelPart(VertexConsumer vc, PoseStack pose, PressureDoorBlockEntity be, float u0, float u1, float v0, float v1, TextureAtlasSprite sp) {
        int w = be.width(), h = be.height();
        float a0 = Math.max(u0, F), a1 = Math.min(u1, w - F), b0 = Math.max(v0, F), b1 = Math.min(v1, h - F);
        if (a1 - a0 < 1e-3 || b1 - b0 < 1e-3) return;
        for (int cu = (int) Math.floor(a0); cu < Math.ceil(a1); cu++)
            for (int cv = (int) Math.floor(b0); cv < Math.ceil(b1); cv++) {
                float x0 = Math.max(a0, cu), x1 = Math.min(a1, cu + 1), y0 = Math.max(b0, cv), y1 = Math.min(b1, cv + 1);
                if (x1 - x0 < 1e-3 || y1 - y0 < 1e-3) continue;
                // La texture suit le panneau (elle glisse avec lui).
                float shift = u0 - F;
                boxUv(vc, pose, x0, y0, PN0, x1, y1, PN1, sp, x0 - shift, x1 - shift, y0, y1, -1, light(be, cu, cv));
            }
    }

    private static int light(PressureDoorBlockEntity be, int u, int v) {
        if (be.getLevel() == null) return LightTexture.FULL_BRIGHT;
        BlockPos q = be.part(Math.max(0, Math.min(be.width() - 1, u)), Math.max(0, Math.min(be.height() - 1, v)));
        int a = LevelRenderer.getLightColor(be.getLevel(), q.relative(be.normal())), b = LevelRenderer.getLightColor(be.getLevel(), q.relative(be.normal().getOpposite()));
        return Math.max(a & 0xFFFF, b & 0xFFFF) | Math.max(a >>> 16, b >>> 16) << 16;
    }

    private static void box(VertexConsumer vc, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp, int color, int light) {
        boxUv(vc, pose, x0, y0, z0, x1, y1, z1, sp, x0, x1, y0, y1, color, light);
    }

    /** Pavé texturé ; (su0..su1, sv0..sv1) = position dans la texture, en blocs (repliée dans [0, 1]). */
    private static void boxUv(VertexConsumer vc, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp,
                              float su0, float su1, float sv0, float sv1, int color, int light) {
        float fu = (float) Math.floor(su0), fv = (float) Math.floor(sv0);
        float ua = sp.getU(Math.max(0, Math.min(1, su0 - fu))), ub = sp.getU(Math.max(0, Math.min(1, su1 - fu))),
              va = sp.getV(Math.max(0, Math.min(1, 1 - (sv1 - fv)))), vb = sp.getV(Math.max(0, Math.min(1, 1 - (sv0 - fv))));
        float eu = sp.getU(Math.min(1, z1 - z0)), e0 = sp.getU0(), ev = sp.getV(Math.min(1, z1 - z0)), f0 = sp.getV0();
        PoseStack.Pose m = pose.last();
        // Face avant (+n) et arrière (-n)
        quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, ua, vb, ub, va, 0, 0, 1, color, light);
        quad(vc, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, ub, vb, ua, va, 0, 0, -1, color, light);
        // Côtés
        quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, e0, vb, eu, va, -1, 0, 0, color, light);
        quad(vc, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, e0, vb, eu, va, 1, 0, 0, color, light);
        quad(vc, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, ua, f0, ub, ev, 0, 1, 0, color, light);
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, ua, f0, ub, ev, 0, -1, 0, color, light);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz, int color, int light) {
        vert(vc, m, ax, ay, az, u0, v0, nx, ny, nz, color, light);
        vert(vc, m, bx, by, bz, u1, v0, nx, ny, nz, color, light);
        vert(vc, m, cx, cy, cz, u1, v1, nx, ny, nz, color, light);
        vert(vc, m, dx, dy, dz, u0, v1, nx, ny, nz, color, light);
    }

    private static void vert(VertexConsumer vc, PoseStack.Pose m, float x, float y, float z, float u, float v, float nx, float ny, float nz, int color, int light) {
        vc.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen(PressureDoorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(PressureDoorBlockEntity be) {
        return be.box().inflate(1);
    }
}
