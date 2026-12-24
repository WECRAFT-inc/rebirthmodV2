package fr.wecraft.rebirth.client.giant;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;

/** Rendu des machines géantes à partir de leur modèle en boîtes, avec parties tournantes et lumineuses. */
public class GiantRenderer<T extends GiantCoreBlockEntity> implements BlockEntityRenderer<T> {
    public GiantRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(T be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) return;
        GiantMesh mesh = GiantMesh.get(be.spec().id());
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(be.facing()));
        float a = be.animLevel;
        float spin = be.prevSpin + (be.spin - be.prevSpin) * pt;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot()));
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        if (mesh != null) {
            var cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            float dist = (float) Math.sqrt(be.renderBox().distanceToSqr(cam));
            mesh.render(pose, buffers, lit, a, spin, be.getLevel().getGameTime() % 24000 + pt, dist);
            pose.popPose();
            return;
        }
        BoxModel m = BoxModel.get(be.spec().id());
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(m.texture));
        for (BoxModel.El el : m.elements) {
            pose.pushPose();
            BoxModel.Group g = el.group == null ? null : m.groups.get(el.group);
            if (g != null) rotate(pose, g.axis, spin * g.speed, g.pivot);
            if (el.rotOrigin != null) rotate(pose, el.rotAxis, el.rotAngle, el.rotOrigin);
            int l = lit;
            float r = el.color[0], gg = el.color[1], b = el.color[2];
            if (el.glow) {
                float k = 0.25f + 0.75f * a;
                if (a > 0.05f) l = LightTexture.FULL_BRIGHT;
                r *= k; gg *= k; b *= k;
            }
            box(vc, pose.last(), el, l, r, gg, b);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void rotate(PoseStack pose, char axis, float deg, float[] o) {
        pose.translate(o[0], o[1], o[2]);
        pose.mulPose(axis == 'x' ? Axis.XP.rotationDegrees(deg) : axis == 'y' ? Axis.YP.rotationDegrees(deg) : Axis.ZP.rotationDegrees(deg));
        pose.translate(-o[0], -o[1], -o[2]);
    }

    public static void box(VertexConsumer vc, PoseStack.Pose p, BoxModel.El e, int light, float r, float g, float b) {
        float x0 = e.from[0], y0 = e.from[1], z0 = e.from[2], x1 = e.to[0], y1 = e.to[1], z1 = e.to[2];
        face(vc, p, e, "north", new float[] {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, 0, 0, -1, light, r, g, b);
        face(vc, p, e, "south", new float[] {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, 0, 0, 1, light, r, g, b);
        face(vc, p, e, "east", new float[] {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, 1, 0, 0, light, r, g, b);
        face(vc, p, e, "west", new float[] {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, -1, 0, 0, light, r, g, b);
        face(vc, p, e, "up", new float[] {x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, 0, 1, 0, light, r, g, b);
        face(vc, p, e, "down", new float[] {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, 0, -1, 0, light, r, g, b);
    }

    /** c : coins BL, BR, TR, TL (vus de l'extérieur). Pavage si e.tile > 0. */
    private static void face(VertexConsumer vc, PoseStack.Pose p, BoxModel.El e, String name, float[] c, float nx, float ny, float nz, int light, float r, float g, float b) {
        float[] uv = e.faces.get(name);
        if (uv == null) return;
        float[] bl = {c[0], c[1], c[2]}, br = {c[3], c[4], c[5]}, tl = {c[9], c[10], c[11]};
        float[] du = {br[0] - bl[0], br[1] - bl[1], br[2] - bl[2]}, dv = {tl[0] - bl[0], tl[1] - bl[1], tl[2] - bl[2]};
        float lu = (float) Math.sqrt(du[0] * du[0] + du[1] * du[1] + du[2] * du[2]), lv = (float) Math.sqrt(dv[0] * dv[0] + dv[1] * dv[1] + dv[2] * dv[2]);
        int nu = e.tile > 0 ? Math.max(1, (int) Math.ceil(lu / e.tile - 1e-3)) : 1, nv = e.tile > 0 ? Math.max(1, (int) Math.ceil(lv / e.tile - 1e-3)) : 1;
        Matrix4f mat = p.pose();
        for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
            float a0 = e.tile > 0 ? i * e.tile / lu : 0, a1 = e.tile > 0 ? Math.min(1, (i + 1) * e.tile / lu) : 1;
            float b0 = e.tile > 0 ? j * e.tile / lv : 0, b1 = e.tile > 0 ? Math.min(1, (j + 1) * e.tile / lv) : 1;
            float fu = e.tile > 0 ? (a1 - a0) * lu / e.tile : 1, fv = e.tile > 0 ? (b1 - b0) * lv / e.tile : 1;
            float u1 = uv[0], v1 = uv[1], u2 = uv[0] + (uv[2] - uv[0]) * fu, v2 = uv[1] + (uv[3] - uv[1]) * fv;
            float[][] pts = {pt(bl, du, dv, a0, b0), pt(bl, du, dv, a1, b0), pt(bl, du, dv, a1, b1), pt(bl, du, dv, a0, b1)};
            float[][] uvs = {{u1, v2}, {u2, v2}, {u2, v1}, {u1, v1}};
            for (int k = 0; k < 4; k++)
                vc.addVertex(mat, pts[k][0], pts[k][1], pts[k][2]).setColor(r, g, b, 1f).setUv(uvs[k][0] / 16f, uvs[k][1] / 16f)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        }
    }

    private static float[] pt(float[] o, float[] du, float[] dv, float a, float b) {
        return new float[] {o[0] + du[0] * a + dv[0] * b, o[1] + du[1] * a + dv[1] * b, o[2] + du[2] * a + dv[2] * b};
    }

    @Override public boolean shouldRenderOffScreen(T be) { return true; }
    @Override public int getViewDistance() { return 128; }
    @Override public AABB getRenderBoundingBox(T be) { return be.renderBox(); }

    @SuppressWarnings("unused") private static final Quaternionf Q = new Quaternionf();
    @SuppressWarnings("unused") private static final Vector3f V = new Vector3f();
}
