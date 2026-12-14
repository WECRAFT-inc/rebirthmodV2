package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Plateforme d'ascenseur en mouvement : une dalle par case, avec bande de danger, et des vérins dessous. */
public class AirlockCoreRenderer implements BlockEntityRenderer<AirlockCoreBlockEntity> {
    public AirlockCoreRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static TextureAtlasSprite sprite(String n) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(RebirthMod.id("block/" + n));
    }

    @Override
    public void render(AirlockCoreBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.liftMoving() || be.getLevel() == null) return;
        List<BlockPos> home = be.platformHome();
        if (home.isEmpty()) return;
        double at = be.liftAt(partial);
        int sgn = be.liftNormal() == net.minecraft.core.Direction.UP ? 1 : -1;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        TextureAtlasSprite top = sprite("airlock_platform"), side = sprite("airlock_frame"), ram = sprite("airlock_hull");
        BlockPos o = be.getBlockPos();
        pose.pushPose();
        for (BlockPos q : home) {
            float x = q.getX() - o.getX(), y = (float) (q.getY() - o.getY() + sgn * at), z = q.getZ() - o.getZ();
            int lt = LevelRenderer.getLightColor(be.getLevel(), BlockPos.containing(q.getX(), q.getY() + sgn * at + 1, q.getZ()));
            box(vc, pose, x, y, z, x + 1, y + 3 / 16f, z + 1, top, side, lt);
        }
        // Rails de guidage aux quatre coins, du plancher d'origine à la plateforme
        AABB f = be.footprint();
        float base = (float) (home.get(0).getY() - o.getY()), y1 = (float) (base + sgn * at + 3 / 16f);
        float a = Math.min(base, y1), b = Math.max(base + 1, y1);
        float[][] corners = {{(float) f.minX, (float) f.minZ}, {(float) f.maxX - 0.25f, (float) f.minZ}, {(float) f.minX, (float) f.maxZ - 0.25f}, {(float) f.maxX - 0.25f, (float) f.maxZ - 0.25f}};
        for (float[] c : corners) {
            float px = c[0] - o.getX(), pz = c[1] - o.getZ();
            if (b - a > 0.05f) box(vc, pose, px, a, pz, px + 0.25f, b, pz + 0.25f, side, side, light);
        }
        pose.popPose();
    }

    private static void box(VertexConsumer vc, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite topS, TextureAtlasSprite sideS, int light) {
        PoseStack.Pose m = pose.last();
        float u0 = topS.getU0(), u1 = topS.getU1(), v0 = topS.getV0(), v1 = topS.getV1();
        q(vc, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, light);
        q(vc, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, light);
        float s0 = sideS.getU0(), s1 = sideS.getU1(), t0 = sideS.getV0(), t1 = sideS.getV(Math.min(1, (y1 - y0)));
        q(vc, m, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0, s0, t0, s1, t1, 0, 0, -1, light);
        q(vc, m, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1, s0, t0, s1, t1, 0, 0, 1, light);
        q(vc, m, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1, s0, t0, s1, t1, -1, 0, 0, light);
        q(vc, m, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0, s0, t0, s1, t1, 1, 0, 0, light);
    }

    private static void q(VertexConsumer vc, PoseStack.Pose m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                          float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz, int light) {
        vc.addVertex(m, ax, ay, az).setColor(-1).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(-1).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(-1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(-1).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
    }

    @Override public boolean shouldRenderOffScreen(AirlockCoreBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 128; }

    @Override
    public AABB getRenderBoundingBox(AirlockCoreBlockEntity be) {
        return be.geo() == null ? new AABB(be.getBlockPos()) : be.geo().box().inflate(2).expandTowards(0, be.liftNormal() == net.minecraft.core.Direction.UP ? 4 : -50, 0);
    }
}
