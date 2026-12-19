package fr.wecraft.rebirth.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.window.WindowBlockEntity;
import fr.wecraft.rebirth.window.WindowGeometry;
import fr.wecraft.rebirth.window.WindowGeometry.Box;
import fr.wecraft.rebirth.window.WindowGeometry.Layer;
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
 * Fenêtres en relief : cadre et rebord saillant, chanfrein en gradins vers la vitre, croisillons ou rayons, rivets,
 * vitre transparente (teintée au colorant), rideau de lamelles qui descend à la forme de l'ouverture.
 */
public class WindowRenderer implements BlockEntityRenderer<WindowBlockEntity> {
    public WindowRenderer(BlockEntityRendererProvider.Context c) {}

    private static TextureAtlasSprite sprite(String n) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(RebirthMod.id("block/" + n));
    }

    private static int shade(float k) {
        int c = Math.round(255 * Math.max(0, Math.min(1, k)));
        return 0xFF000000 | c << 16 | c << 8 | c;
    }

    @Override
    public void render(WindowBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.isController()) return;
        WindowGeometry geo = WindowGeometry.of(be.kind());
        Direction r = be.right(), u = be.up(), n = be.normal();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Matrix4f(r.getStepX(), r.getStepY(), r.getStepZ(), 0, u.getStepX(), u.getStepY(), u.getStepZ(), 0,
                n.getStepX(), n.getStepY(), n.getStepZ(), 0, 0, 0, 0, 1));
        pose.translate(-0.5, -0.5, -0.5);
        int lt = be.getLevel() == null ? light : LevelRenderer.getLightColor(be.getLevel(), be.part(be.width() / 2, be.height() / 2));
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        TextureAtlasSprite frame = sprite(be.finish().texture);
        draw(solid, pose, geo.layers.get(Layer.LIP), frame, shade(0.86f), lt);
        draw(solid, pose, geo.layers.get(Layer.FRAME), frame, shade(1f), lt);
        draw(solid, pose, geo.layers.get(Layer.BEVEL1), frame, shade(0.8f), lt);
        draw(solid, pose, geo.layers.get(Layer.BEVEL2), frame, shade(0.68f), lt);
        draw(solid, pose, geo.layers.get(Layer.BEVEL3), frame, shade(0.56f), lt);
        draw(solid, pose, geo.layers.get(Layer.DECO), frame, shade(0.74f), lt);
        draw(solid, pose, geo.layers.get(Layer.BOLT), frame, shade(1.15f), lt);
        // rideau : descend du haut de l'ouverture
        List<Box> inner = geo.layers.get(Layer.INTERIOR);
        float closed = 1f - be.progress(partial);
        if (closed > 0.005f && !inner.isEmpty()) {
            float top = 0, bottom = Float.MAX_VALUE;
            for (Box b : inner) { top = Math.max(top, b.y1()); bottom = Math.min(bottom, b.y0()); }
            float edge = top - closed * (top - bottom);
            TextureAtlasSprite slats = sprite("exterior_shutter_slats");
            for (Box b : inner) {
                if (b.y1() <= edge) continue;
                float y0 = Math.max(b.y0(), edge);
                float fu = (float) Math.floor(b.x0() + 1e-4f);
                PressureDoorRenderer.boxUv(solid, pose, b.x0(), y0, b.z0(), b.x1(), b.y1(), b.z1(), slats,
                        b.x0() - fu, b.x1() - fu, wrap(y0 - edge), wrap(y0 - edge) + (b.y1() - y0), shade(0.95f), lt);
            }
        }
        // vitre transparente, teintée au colorant
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        int tint = be.tint();
        int color = tint < 0 ? 0x70FFFFFF : 0xFF000000 | tint;
        draw(glass, pose, geo.layers.get(Layer.GLASS), sprite("window_glass"), color, lt);
        pose.popPose();
    }

    private static float wrap(float v) { return v - (float) Math.floor(v); }

    private static void draw(VertexConsumer vc, PoseStack pose, List<Box> boxes, TextureAtlasSprite sp, int color, int lt) {
        for (Box b : boxes) {
            float fu = (float) Math.floor(b.x0() + 1e-4f), fv = (float) Math.floor(b.y0() + 1e-4f);
            PressureDoorRenderer.boxUv(vc, pose, b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), sp,
                    b.x0() - fu, b.x1() - fu, b.y0() - fv, b.y1() - fv, color, lt);
        }
    }

    @Override public boolean shouldRenderOffScreen(WindowBlockEntity be) { return true; }
    @Override public AABB getRenderBoundingBox(WindowBlockEntity be) { return be.box().inflate(1); }
}
