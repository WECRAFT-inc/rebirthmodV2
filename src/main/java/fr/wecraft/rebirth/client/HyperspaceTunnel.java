package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.wecraft.rebirth.space.ClientHyperspace;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Tunnel d'hyperespace procédural : des traînées de lumière filent le long de l'axe du saut, rouges d'un côté,
 * cyan de l'autre, en spirale lente, avec une lueur blanche droit devant. Le Meridian, lui, reste visible tout
 * autour du joueur (c'est le ciel qui change, pas le vaisseau).
 */
public final class HyperspaceTunnel {
    private HyperspaceTunnel() {}

    private static final float R = 100f;
    private static final int STREAKS = 900;

    /** Intensité 0..1 selon la phase (montée à l'entrée, descente à l'arrivée). */
    static float intensity(long t) {
        ClientHyperspace.Phase ph = ClientHyperspace.phase(t);
        long arrival = Hyperspace.TIMER_DELAY_MS + ClientHyperspace.durationMillis();
        return switch (ph) {
            case INTRO -> Math.min(1f, t / (float) Hyperspace.INTRO_MS);
            case LOOP -> 1f;
            case ARRIVAL -> Math.max(0f, 1f - (t - arrival) / (float) Hyperspace.ARRIVAL_MS);
            default -> 0f;
        };
    }

    public static boolean render(Matrix4f mv, Direction axisDir, long t) {
        float k = intensity(t);
        if (k <= 0) return false;
        float e = k * k * (3 - 2 * k);
        Vector3f axis = new Vector3f(axisDir.getStepX(), axisDir.getStepY(), axisDir.getStepZ());
        Vector3f ref = Math.abs(axis.y) > 0.9f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        Vector3f bAx = new Vector3f(ref).cross(axis).normalize();
        Vector3f cAx = new Vector3f(axis).cross(bAx).normalize();
        float time = t / 1000f;

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // Fond : voile sombre, rougeâtre d'un côté, bleuté de l'autre
        for (int i = 0; i < 24; i++) for (int j = 0; j < 32; j++) {
            float t0 = (float) Math.PI * i / 24, t1 = (float) Math.PI * (i + 1) / 24;
            float p0 = (float) (2 * Math.PI * j / 32), p1 = (float) (2 * Math.PI * (j + 1) / 32);
            quadSphere(b, mv, axis, bAx, cAx, t0, t1, p0, p1, e, time);
        }
        // Traînées
        for (int i = 0; i < STREAKS; i++) {
            float h1 = hash(i * 12.9898f), h2 = hash(i * 78.233f), h3 = hash(i * 37.719f), h4 = hash(i * 4.581f);
            float phi = (float) (h1 * 2 * Math.PI) + time * 0.25f + (h4 - 0.5f) * 0.4f;
            float speed = 0.35f + h3 * 0.5f;
            float s = fract(h2 + time * speed * (0.3f + 0.7f * e));          // 0 = devant, 1 = derrière
            float th = (float) (Math.PI * (0.03 + 0.94 * s * s));
            float len = (0.04f + 0.55f * e) * (0.3f + s);
            float th2 = Math.min((float) Math.PI * 0.995f, th + len);
            float[] c = color(phi, h4);
            float a = e * (0.25f + 0.75f * h3) * (float) Math.sin(Math.PI * s);
            float w = 0.004f + 0.01f * h1 * (0.3f + s);
            streak(b, mv, axis, bAx, cAx, th, th2, phi, w, c, a);
        }
        // Lueur droit devant
        float g = e * (0.6f + 0.15f * (float) Math.sin(time * 3));
        for (int j = 0; j < 32; j++) {
            float p0 = (float) (2 * Math.PI * j / 32), p1 = (float) (2 * Math.PI * (j + 1) / 32);
            Vector3f c0 = dir(axis, bAx, cAx, 0f, p0), a0 = dir(axis, bAx, cAx, 0.22f, p0), a1 = dir(axis, bAx, cAx, 0.22f, p1);
            vert(b, mv, c0, 1f, 1f, 1f, g);
            vert(b, mv, c0, 1f, 1f, 1f, g);
            vert(b, mv, a1, 0.6f, 0.85f, 1f, 0f);
            vert(b, mv, a0, 0.6f, 0.85f, 1f, 0f);
        }
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        return true;
    }

    /** Rouge d'un côté, cyan de l'autre, quelques traînées blanches. */
    private static float[] color(float phi, float h) {
        if (h > 0.9f) return new float[]{1f, 1f, 1f};
        float m = 0.5f + 0.5f * (float) Math.cos(phi);
        return new float[]{0.15f + 0.85f * m, 0.25f + 0.6f * (1 - m) + 0.1f * m, 0.35f + 0.65f * (1 - m)};
    }

    private static void quadSphere(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float t0, float t1, float p0, float p1, float e, float time) {
        float[] q0 = bg(t0, p0, time), q1 = bg(t1, p0, time), q2 = bg(t1, p1, time), q3 = bg(t0, p1, time);
        vert(b, mv, dir(ax, bx, cx, t0, p0), q0[0], q0[1], q0[2], e * 0.55f);
        vert(b, mv, dir(ax, bx, cx, t1, p0), q1[0], q1[1], q1[2], e * 0.55f);
        vert(b, mv, dir(ax, bx, cx, t1, p1), q2[0], q2[1], q2[2], e * 0.55f);
        vert(b, mv, dir(ax, bx, cx, t0, p1), q3[0], q3[1], q3[2], e * 0.55f);
    }

    private static float[] bg(float th, float phi, float time) {
        float m = 0.5f + 0.5f * (float) Math.cos(phi + time * 0.25f);
        float ring = 0.5f + 0.5f * (float) Math.sin(th * 9 - time * 4);
        float f = (float) Math.sin(th) * (0.25f + 0.2f * ring);
        return new float[]{(0.05f + 0.35f * m) * f, 0.03f * f, (0.08f + 0.3f * (1 - m)) * f};
    }

    private static void streak(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float th, float th2, float phi, float w, float[] c, float a) {
        Vector3f p0 = dir(ax, bx, cx, th, phi - w), p1 = dir(ax, bx, cx, th2, phi - w), p2 = dir(ax, bx, cx, th2, phi + w), p3 = dir(ax, bx, cx, th, phi + w);
        vert(b, mv, p0, c[0], c[1], c[2], 0f);
        vert(b, mv, p1, c[0], c[1], c[2], a);
        vert(b, mv, p2, c[0], c[1], c[2], a);
        vert(b, mv, p3, c[0], c[1], c[2], 0f);
    }

    private static Vector3f dir(Vector3f ax, Vector3f bx, Vector3f cx, float th, float phi) {
        float st = (float) Math.sin(th), ct = (float) Math.cos(th), cp = (float) Math.cos(phi), sp = (float) Math.sin(phi);
        return new Vector3f(ax.x * ct + (bx.x * cp + cx.x * sp) * st, ax.y * ct + (bx.y * cp + cx.y * sp) * st, ax.z * ct + (bx.z * cp + cx.z * sp) * st).mul(R);
    }

    private static void vert(BufferBuilder b, Matrix4f mv, Vector3f p, float r, float g, float bl, float a) {
        b.addVertex(mv, p.x, p.y, p.z).setColor(r, g, bl, Math.max(0, Math.min(1, a)));
    }

    private static float hash(float x) { return fract((float) Math.sin(x) * 43758.5453f); }
    private static float fract(float x) { return x - (float) Math.floor(x); }
}
