package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.window.WindowBlockEntity;
import fr.wecraft.rebirth.window.WindowStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Fenêtres : cadre (rectangulaire, rond, hexagonal, octogonal ou meurtrière — tracé par rangées de 1/8 de bloc),
 * vitre teintée transparente, croisillons, et rideau de lamelles qui descend du caisson, découpé à la forme.
 */
public class WindowRenderer implements BlockEntityRenderer<WindowBlockEntity> {
    private static final float PX = 1f / 16;

    public WindowRenderer(BlockEntityRendererProvider.Context c) {}

    private static TextureAtlasSprite sprite(String n) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(RebirthMod.id("block/" + n));
    }

    @Override
    public void render(WindowBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.isController()) return;
        int w = be.width(), h = be.height();
        WindowStyle st = be.style();
        Direction r = be.right(), u = be.up(), n = be.normal();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Matrix4f(r.getStepX(), r.getStepY(), r.getStepZ(), 0, u.getStepX(), u.getStepY(), u.getStepZ(), 0,
                n.getStepX(), n.getStepY(), n.getStepZ(), 0, 0, 0, 0, 1));
        pose.translate(-0.5, -0.5, -0.5);
        int lt = be.getLevel() == null ? light : LevelRenderer.getLightColor(be.getLevel(), be.part(w / 2, h / 2));
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        TextureAtlasSprite frame = sprite(st.frame), gl = sprite("door_glass"), slats = sprite("exterior_shutter_slats"), caisson = sprite("exterior_shutter_frame");
        float F = Math.min(st.framepx * PX, Math.min(w, h) * 0.2f);
        float z0 = 5f / 16, z1 = 11f / 16, gz0 = 7.5f / 16, gz1 = 8.5f / 16;
        float cx = w / 2f, ox0 = F, ox1 = w - F, oy0 = F, oy1 = h - F;
        if (st.shape == WindowStyle.Shape.SLIT) { ox0 = cx - Math.max(2 * PX, w * 0.12f); ox1 = cx + Math.max(2 * PX, w * 0.12f); }
        float hw = (ox1 - ox0) / 2, ocx = (ox0 + ox1) / 2;
        // cadre extérieur
        PressureDoorRenderer.box(solid, pose, 0, 0, z0, w, F, z1, frame, -1, lt);
        PressureDoorRenderer.box(solid, pose, 0, h - F, z0, w, h, z1, frame, -1, lt);
        int rows = Math.max(1, Math.round((oy1 - oy0) * 8));
        float rh = (oy1 - oy0) / rows;
        float closed = 1f - be.progress(partial);          // part de l'ouverture couverte par les lamelles (depuis le haut)
        float shutterBottom = oy1 - closed * (oy1 - oy0);
        for (int i = 0; i < rows; i++) {
            float ya = oy0 + i * rh, yb = ya + rh;
            float e = st.rowExtent((i + 0.5f) / rows);
            float xa = ocx - hw * e, xb = ocx + hw * e;
            // cadre de part et d'autre de la vitre
            PressureDoorRenderer.boxUv(solid, pose, 0, ya, z0, Math.max(F * 0.5f, xa), yb, z1, frame, 0, Math.max(F * 0.5f, xa), ya, yb, -1, lt);
            PressureDoorRenderer.boxUv(solid, pose, Math.min(w - F * 0.5f, xb), ya, z0, w, yb, z1, frame, Math.min(w - F * 0.5f, xb), w, ya, yb, -1, lt);
            if (xb - xa > 0.01f) {
                tiled(glass, pose, xa, ya, gz0, xb, yb, gz1, gl, ya, yb, st.tint, lt);
                // lamelles : du haut jusqu'à shutterBottom
                if (closed > 0.01f && yb > shutterBottom) {
                    float sa = Math.max(ya, shutterBottom);
                    tiled(solid, pose, xa, sa, 10.5f / 16, xb, yb, 11.6f / 16, slats, sa - shutterBottom, yb - shutterBottom, -1, lt);
                }
            }
        }
        // caisson du rideau (en haut, côté +n)
        PressureDoorRenderer.box(solid, pose, F * 0.5f, h - F - 3 * PX, 10.5f / 16, w - F * 0.5f, h - F, 12f / 16, caisson, -1, lt);
        // croisillons
        mullions(st, solid, pose, frame, ox0, ox1, oy0, oy1, w, h, lt);
        pose.popPose();
    }

    /** Pavé découpé par colonne de bloc pour que la texture se répète au lieu de s'étirer. */
    private static void tiled(VertexConsumer vc, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp, float sv0, float sv1, int color, int lt) {
        float fv = (float) Math.floor(sv0 + 1e-4f);
        float v0 = sv0 - fv, v1 = Math.min(1f, sv1 - fv);
        for (float a = x0; a < x1 - 1e-4f; ) {
            float b = Math.min(x1, (float) Math.floor(a + 1e-4f) + 1);
            float fu = (float) Math.floor(a + 1e-4f);
            PressureDoorRenderer.boxUv(vc, pose, a, y0, z0, b, y1, z1, sp, a - fu, b - fu, v0, v1, color, lt);
            a = b;
        }
    }

    private static void mullions(WindowStyle st, VertexConsumer vc, PoseStack pose, TextureAtlasSprite frame, float x0, float x1, float y0, float y1, int w, int h, int lt) {
        float t = 1.2f * PX, a = 7f / 16, b = 9f / 16;
        java.util.function.Consumer<Float> vert = x -> PressureDoorRenderer.box(vc, pose, x - t / 2, y0, a, x + t / 2, y1, b, frame, -1, lt);
        java.util.function.Consumer<Float> horz = y -> PressureDoorRenderer.box(vc, pose, x0, y - t / 2, a, x1, y + t / 2, b, frame, -1, lt);
        switch (st.grid) {
            case CELLS -> { for (int i = 1; i < w; i++) vert.accept((float) i); for (int j = 1; j < h; j++) horz.accept((float) j); }
            case VERTICAL -> { for (int i = 1; i < w; i++) vert.accept((float) i); }
            case HORIZONTAL -> { for (int j = 1; j < h; j++) horz.accept((float) j); }
            case CROSS -> { vert.accept(w / 2f); horz.accept(h * 0.6f); }
            case FINE -> { for (float x = 0.5f; x < w - 0.01f; x += 0.5f) vert.accept(x); for (float y = 0.5f; y < h - 0.01f; y += 0.5f) horz.accept(y); }
            case RADIAL -> { vert.accept(w / 2f); horz.accept(h / 2f); }
            case HONEY -> {
                for (float y = y0 + 0.43f; y < y1 - 0.05f; y += 0.43f) horz.accept(y);
                int row = 0;
                for (float y = y0; y < y1 - 0.05f; y += 0.43f, row++)
                    for (float x = (row % 2 == 0 ? 0.5f : 0.75f); x < w - 0.05f; x += 0.5f)
                        PressureDoorRenderer.box(vc, pose, x - t / 2, y, a, x + t / 2, Math.min(y1, y + 0.43f), b, frame, -1, lt);
            }
            default -> { }
        }
    }

    @Override public boolean shouldRenderOffScreen(WindowBlockEntity be) { return true; }
    @Override public AABB getRenderBoundingBox(WindowBlockEntity be) { return be.box().inflate(1); }
}
