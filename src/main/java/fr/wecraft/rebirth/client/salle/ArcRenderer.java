package fr.wecraft.rebirth.client.salle;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.client.giant.GiantRenderer;
import fr.wecraft.rebirth.giant.Accessoires;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bobine haute tension : le modèle, puis ses arcs. Chaque arc est une ligne brisée redessinée tous les deux ticks, un cœur blanc dans un halo bleu. */
public class ArcRenderer extends GiantRenderer<Accessoires.Bobine> {
    public ArcRenderer(BlockEntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(Accessoires.Bobine b, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.render(b, pt, pose, buffers, light, overlay);
        if (b.arcs.isEmpty()) return;
        Vec3 o = Vec3.atLowerCornerOf(b.getBlockPos()), cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(o);
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning()); Matrix4f m = pose.last().pose();
        for (var a : b.arcs) {
            float age = (b.ticks() - a.ne() + pt) / a.vie(); if (age >= 1) continue;
            float f = (age < 0.15f ? age / 0.15f : 1 - (age - 0.15f) / 0.85f) * a.force();
            RandomSource r = RandomSource.create(a.graine() + (b.ticks() - a.ne()) / 2 * 7919L);
            Vec3 p = a.a().subtract(o), q = a.b().subtract(o); eclair(vc, m, cam, p, q, r, f, 1f, 2);
        }
    }
    @Override public AABB getRenderBoundingBox(Accessoires.Bobine b) { return b.renderBox().inflate(12); }

    /** Une décharge de p à q, avec quelques branches. */
    public static void eclair(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 p, Vec3 q, RandomSource r, float force, float ep, int branches) {
        Vec3 d = q.subtract(p); double L = d.length(); if (L < 0.05) return;
        int n = (int) Math.max(5, Math.min(26, L * 2.6)); Vec3 u = d.scale(1 / L), v = Math.abs(u.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), w = u.cross(v).normalize(); v = w.cross(u);
        Vec3[] s = new Vec3[n + 1]; double x = 0, y = 0;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, env = Math.sin(Math.PI * t); x = x * 0.55 + (r.nextDouble() - .5) * 0.5; y = y * 0.55 + (r.nextDouble() - .5) * 0.5;
            s[i] = p.add(d.scale(t)).add(w.scale(x * env * Math.min(1.1, 0.35 + L * 0.07))).add(v.scale(y * env * Math.min(1.1, 0.35 + L * 0.07) + env * L * 0.05));
        }
        for (int i = 0; i < n; i++) { ruban(vc, m, cam, s[i], s[i + 1], 0.13f * ep, 0.24f, 0.48f, 1f, 0.20f * force); ruban(vc, m, cam, s[i], s[i + 1], 0.055f * ep, 0.45f, 0.78f, 1f, 0.45f * force); ruban(vc, m, cam, s[i], s[i + 1], 0.02f * ep, 0.95f, 1f, 1f, 0.95f * force); }
        for (int k = 0; k < branches; k++) { int i = 1 + r.nextInt(n - 1); Vec3 b = s[i].add(u.scale(L * 0.10 * r.nextDouble())).add(w.scale((r.nextDouble() - .5) * L * 0.34)).add(v.scale((r.nextDouble() - .5) * L * 0.34)); eclair(vc, m, cam, s[i], b, r, force * 0.6f, ep * 0.6f, 0); }
    }
    /** Segment large de l, toujours face au regard ; dessiné dans les deux sens. */
    private static void ruban(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, float l, float r, float g, float bl, float al) {
        Vec3 c = b.subtract(a).cross(cam.subtract(a)); double n = c.length(); if (n < 1e-5) return; c = c.scale(l / n / 2);
        float[] X = {(float) (a.x - c.x), (float) (a.x + c.x), (float) (b.x + c.x), (float) (b.x - c.x)}, Y = {(float) (a.y - c.y), (float) (a.y + c.y), (float) (b.y + c.y), (float) (b.y - c.y)}, Z = {(float) (a.z - c.z), (float) (a.z + c.z), (float) (b.z + c.z), (float) (b.z - c.z)};
        for (int i = 0; i < 4; i++) vc.addVertex(m, X[i], Y[i], Z[i]).setColor(r, g, bl, al);
        for (int i = 3; i >= 0; i--) vc.addVertex(m, X[i], Y[i], Z[i]).setColor(r, g, bl, al);
    }
}
