package fr.wecraft.rebirth.client.display;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.display.HangingDesigns;
import fr.wecraft.rebirth.display.HangingDisplayBlock;
import fr.wecraft.rebirth.display.HangingDisplayBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** Dessine la toile qui pend sous son attache : tige, recto, verso, léger balancement. */
public class HangingDisplayRenderer implements BlockEntityRenderer<HangingDisplayBlockEntity> {
    private static final ResourceLocation ROD = RebirthMod.id("textures/hanging/rod.png");

    public HangingDisplayRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(HangingDisplayBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        HangingDesigns.Design d = HangingDesigns.get(be.design());
        if (d == null || be.getLevel() == null) return;
        Direction facing = be.getBlockState().getValue(HangingDisplayBlock.FACING);
        boolean floor = be.getBlockState().getValue(HangingDisplayBlock.MOUNT) == HangingDisplayBlock.Mount.FLOOR;
        int mid = LevelRenderer.getLightColor(be.getLevel(), floor ? be.getBlockPos().above(Math.max(1, d.h() / 2)) : be.getBlockPos().below(Math.max(1, d.h() / 2)));
        int lit = Math.max(light & 0xFFFF, mid & 0xFFFF) | Math.max(light >>> 16, mid >>> 16) << 16;
        float w = d.w(), h = d.h(), hw = w / 2f;
        HangingDisplayBlock.Mount mount = be.getBlockState().getValue(HangingDisplayBlock.MOUNT);
        float t = be.getLevel().getGameTime() + partial;
        float sway = (float) Math.sin(t * 0.045 + be.getBlockPos().asLong() % 97) * 1.2f;
        pose.pushPose();
        VertexConsumer rod = buffers.getBuffer(RenderType.entityCutoutNoCull(ROD));
        switch (mount) {
            case WALL -> {
                // Potence : bras horizontal qui sort du mur, la toile pend dessous, perpendiculaire au mur
                pose.translate(0.5, 15 / 16.0, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
                pose.translate(0, 0, -0.5 + 0.15 + hw);
                pose.mulPose(Axis.YP.rotationDegrees(90));
                pose.mulPose(Axis.XP.rotationDegrees(sway));
                PoseStack.Pose m = pose.last();
                box(rod, m, -hw - 0.15f, -0.05f, -0.035f, hw + 0.15f, 0.02f, 0.035f, lit);
                box(rod, m, hw + 0.08f, -0.05f, -0.05f, hw + 0.15f, 0.12f, 0.05f, lit);
            }
            case FLOOR -> {
                // Pied : mât vertical et traverse en haut, la toile pend devant le mât
                float top = h + 0.5f;
                pose.translate(0.5, 0, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
                PoseStack.Pose m0 = pose.last();
                box(rod, m0, -0.035f, 0.1f, -0.11f, 0.035f, top + 0.08f, -0.04f, lit);
                box(rod, m0, -0.07f, top + 0.08f, -0.12f, 0.07f, top + 0.14f, -0.03f, lit);
                pose.translate(0, top, 0);
                PoseStack.Pose m = pose.last();
                box(rod, m, -hw - 0.06f, -0.05f, -0.035f, hw + 0.06f, 0.02f, 0.035f, lit);
                box(rod, m, -0.03f, -0.05f, -0.11f, 0.03f, 0.02f, -0.035f, lit);
            }
            default -> {
                pose.translate(0.5, 13 / 16.0, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
                pose.mulPose(Axis.XP.rotationDegrees(sway));
                PoseStack.Pose m = pose.last();
                box(rod, m, -hw - 0.06f, -0.05f, -0.035f, hw + 0.06f, 0.02f, 0.035f, lit);
                box(rod, m, -0.03f, 0.02f, -0.03f, 0.03f, 0.19f, 0.03f, lit);
            }
        }
        PoseStack.Pose m = pose.last();
        // Toile : recto et verso
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(RebirthMod.id(d.texture())));
        float top = -0.04f, bot = top - h;
        quad(vc, m, -hw, bot, hw, top, 0.006f, 0, 1, 1, 0, 1, lit);
        quad(vc, m, hw, bot, -hw, top, -0.006f, 0, 1, 1, 0, -1, lit);
        pose.popPose();
    }

    /** Quadrilatère vertical en z, de (x0, y0) à (x1, y1), normale nz. */
    private static void quad(VertexConsumer vc, PoseStack.Pose m, float x0, float y0, float x1, float y1, float z,
                             float u0, float v0, float u1, float v1, float nz, int light) {
        v(vc, m, x0, y0, z, u0, v0, nz, light);
        v(vc, m, x1, y0, z, u1, v0, nz, light);
        v(vc, m, x1, y1, z, u1, v1, nz, light);
        v(vc, m, x0, y1, z, u0, v1, nz, light);
    }

    private static void v(VertexConsumer vc, PoseStack.Pose m, float x, float y, float z, float u, float vv, float nz, int light) {
        vc.addVertex(m, x, y, z).setColor(-1).setUv(u, vv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, 0, nz);
    }

    private static void box(VertexConsumer vc, PoseStack.Pose m, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        float[][] f = {
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1}, {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1},
                {x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0}, {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0},
                {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0}, {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0}};
        float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
        for (float[] q : f) for (int i = 0; i < 4; i++)
            vc.addVertex(m, q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).setColor(-1).setUv(uv[i][0], uv[i][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, q[12], q[13], q[14]);
    }

    @Override public boolean shouldRenderOffScreen(HangingDisplayBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 128; }

    @Override
    public AABB getRenderBoundingBox(HangingDisplayBlockEntity be) {
        HangingDesigns.Design d = HangingDesigns.get(be.design());
        int w = d == null ? 1 : d.w(), h = d == null ? 1 : d.h();
        var p = be.getBlockPos();
        return new AABB(p.getX() - w - 1, p.getY() - h - 1, p.getZ() - w - 1, p.getX() + w + 2, p.getY() + h + 2, p.getZ() + w + 2);
    }
}
