package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Portail de saut : il s'ouvre devant le Meridian (anneau qui jaillit d'un point, bras en spirale, couronne de
 * plaques lumineuses qui tourne, arcs électriques), puis grandit jusqu'à engloutir le vaisseau, et le tunnel
 * d'hyperespace prend le relais. Dessiné dans le ciel, dans l'axe du saut, aux couleurs du tunnel.
 */
public final class HyperspacePortal {
    private HyperspacePortal() {}

    /** Fin du portail (ms après le début du saut) : le tunnel est alors installé. */
    public static final long END = 4300;
    private static final float D = 90f;

    public static void render(Matrix4f mv, Direction axisDir, long t) {
        if (t < 0 || t > END) return;
        float time = t / 1000f;
        // ouverture (0 → 1,6 s) puis approche : le rayon angulaire passe de 14° à plus de 100°
        float open = smooth(0f, 1.6f, time);
        float approach = smooth(1.5f, END / 1000f, time);
        float angle = (float) Math.toRadians(2 + 12 * open + 120 * approach * approach);
        float r = (float) Math.tan(Math.min(angle, Math.toRadians(85))) * D;
        float fade = 1f - smooth(3.7f, END / 1000f, time);
        if (fade <= 0) return;

        Vector3f ax = new Vector3f(axisDir.getStepX(), axisDir.getStepY(), axisDir.getStepZ());
        Vector3f ref = Math.abs(ax.y) > 0.9f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        Vector3f b1 = new Vector3f(ref).cross(ax).normalize(), b2 = new Vector3f(ax).cross(b1).normalize();
        Vector3f c = new Vector3f(ax).mul(D);

        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        // 1. Cœur sombre (masque les étoiles)
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        disc(b, mv, c, b1, b2, r * 0.97f, 0.01f, 0.03f, 0.05f, 0.92f * open * fade);
        draw(b);

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        // 2. Bras en spirale (bleu-vert au centre → rouge au bord), qui tournent
        int arms = 7;
        for (int a = 0; a < arms; a++) {
            float base = (float) (a * Math.PI * 2 / arms) + time * 1.9f;
            int seg = 40;
            for (int i = 0; i < seg; i++) {
                float u0 = i / (float) seg, u1 = (i + 1) / (float) seg;
                float th0 = base + u0 * 3.4f, th1 = base + u1 * 3.4f;
                float w0 = 0.09f * (1 - u0) + 0.02f, w1 = 0.09f * (1 - u1) + 0.02f;
                float[] g0 = HyperspaceTunnel.grad(1.0f - u0 * 0.9f, 1f), g1 = HyperspaceTunnel.grad(1.0f - u1 * 0.9f, 1f);
                float al0 = 0.55f * open * fade * (1 - u0 * 0.6f), al1 = 0.55f * open * fade * (1 - u1 * 0.6f);
                float ra0 = r * (0.05f + 0.9f * u0), ra1 = r * (0.05f + 0.9f * u1);
                quad(b, mv, c, b1, b2, ra0, th0 - w0 * (1 + u0 * 3), ra0, th0 + w0 * (1 + u0 * 3), ra1, th1 + w1 * (1 + u1 * 3), ra1, th1 - w1 * (1 + u1 * 3),
                        g0, al0, g1, al1);
            }
        }
        // 3. Bord lumineux (anneau) + halo
        ring(b, mv, c, b1, b2, r * 0.92f, r * 1.0f, new float[]{0.9f, 0.98f, 1f}, 0.9f * open * fade, 0.25f * open * fade);
        ring(b, mv, c, b1, b2, r * 1.0f, r * 1.22f, new float[]{0.95f, 0.3f, 0.35f}, 0.35f * open * fade, 0f);
        // 4. Couronne de plaques qui tourne à contre-sens
        int plates = 16;
        for (int i = 0; i < plates; i++) {
            float th = (float) (i * Math.PI * 2 / plates) - time * 0.6f, half = (float) (Math.PI / plates) * 0.55f;
            boolean lit = ((int) (time * 6) + i) % 4 == 0;
            float[] col = lit ? new float[]{1f, 1f, 1f} : new float[]{0.25f, 0.85f, 0.9f};
            float al = (lit ? 0.95f : 0.6f) * open * fade;
            quad(b, mv, c, b1, b2, r * 1.03f, th - half, r * 1.03f, th + half, r * 1.13f, th + half * 0.8f, r * 1.13f, th - half * 0.8f, col, al, col, al);
        }
        // 5. Onde de choc à l'ouverture
        float sw = smooth(0.15f, 1.3f, time);
        if (sw > 0 && sw < 1) ring(b, mv, c, b1, b2, r * (0.2f + 2.2f * sw), r * (0.26f + 2.3f * sw), new float[]{0.6f, 1f, 1f}, 0.6f * (1 - sw) * fade, 0f);
        // 6. Arcs électriques sur le bord
        for (int k = 0; k < 5; k++) {
            float seed = (float) Math.floor(time * 9) + k * 17.3f;
            if (hash(seed) < 0.45f) continue;
            float th = hash(seed * 1.7f) * 6.283f, len = 0.25f + 0.35f * hash(seed * 2.3f);
            float prevR = r * 1.0f, prevT = th;
            for (int s = 1; s <= 6; s++) {
                float nr = r * (1.0f - s * 0.06f * len * 3), nt = th + (hash(seed + s) - 0.5f) * 0.12f;
                lineQuad(b, mv, c, b1, b2, prevR, prevT, nr, nt, r * 0.006f, new float[]{0.85f, 0.95f, 1f}, 0.9f * open * fade);
                prevR = nr; prevT = nt;
            }
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------ géométrie

    private static Vector3f at(Vector3f c, Vector3f b1, Vector3f b2, float rad, float th) {
        return new Vector3f(c).add(new Vector3f(b1).mul(rad * (float) Math.cos(th))).add(new Vector3f(b2).mul(rad * (float) Math.sin(th)));
    }

    private static void v(BufferBuilder b, Matrix4f mv, Vector3f p, float[] col, float a) {
        b.addVertex(mv, p.x, p.y, p.z).setColor(col[0], col[1], col[2], Math.max(0, Math.min(1, a)));
    }

    private static void quad(BufferBuilder b, Matrix4f mv, Vector3f c, Vector3f b1, Vector3f b2, float r0, float t0, float r1, float t1,
                             float r2, float t2, float r3, float t3, float[] g0, float a0, float[] g1, float a1) {
        Vector3f p0 = at(c, b1, b2, r0, t0), p1 = at(c, b1, b2, r1, t1), p2 = at(c, b1, b2, r2, t2), p3 = at(c, b1, b2, r3, t3);
        v(b, mv, p0, g0, a0); v(b, mv, p1, g0, a0); v(b, mv, p2, g1, a1);
        v(b, mv, p0, g0, a0); v(b, mv, p2, g1, a1); v(b, mv, p3, g1, a1);
    }

    private static void ring(BufferBuilder b, Matrix4f mv, Vector3f c, Vector3f b1, Vector3f b2, float ri, float ro, float[] col, float aIn, float aOut) {
        int n = 96;
        for (int i = 0; i < n; i++) {
            float t0 = (float) (i * Math.PI * 2 / n), t1 = (float) ((i + 1) * Math.PI * 2 / n);
            quad(b, mv, c, b1, b2, ri, t0, ri, t1, ro, t1, ro, t0, col, aIn, col, aOut);
        }
    }

    private static void disc(BufferBuilder b, Matrix4f mv, Vector3f c, Vector3f b1, Vector3f b2, float r, float cr, float cg, float cb, float a) {
        int n = 96;
        float[] col = {cr, cg, cb};
        for (int i = 0; i < n; i++) {
            float t0 = (float) (i * Math.PI * 2 / n), t1 = (float) ((i + 1) * Math.PI * 2 / n);
            v(b, mv, c, col, a); v(b, mv, at(c, b1, b2, r, t0), col, a); v(b, mv, at(c, b1, b2, r, t1), col, a);
        }
    }

    private static void lineQuad(BufferBuilder b, Matrix4f mv, Vector3f c, Vector3f b1, Vector3f b2, float ra, float ta, float rb, float tb, float w, float[] col, float a) {
        Vector3f p = at(c, b1, b2, ra, ta), q = at(c, b1, b2, rb, tb);
        Vector3f d = new Vector3f(q).sub(p), n = new Vector3f(d).cross(new Vector3f(c).normalize()).normalize().mul(w);
        Vector3f p0 = new Vector3f(p).add(n), p1 = new Vector3f(p).sub(n), p2 = new Vector3f(q).sub(n), p3 = new Vector3f(q).add(n);
        v(b, mv, p0, col, a); v(b, mv, p1, col, a); v(b, mv, p2, col, a);
        v(b, mv, p0, col, a); v(b, mv, p2, col, a); v(b, mv, p3, col, a);
    }

    private static void draw(BufferBuilder b) {
        MeshData m = b.build();
        if (m != null) BufferUploader.drawWithShader(m);
    }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static float hash(float x) { float s = (float) Math.sin(x) * 43758.5453f; return s - (float) Math.floor(s); }
}
