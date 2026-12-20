package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.space.ClientHyperspace;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Tunnel d'hyperespace (« warp ») : parois de nuées violettes et magenta qui tourbillonnent et déferlent vers le
 * vaisseau, vortex sombre droit devant cerclé de lumière, filaments orangés, éclairs qui zèbrent le tunnel. À la fin
 * du saut, le fond du vortex s'éclaire en blanc bleuté : la sortie. On garde des traînées rouges et cyan de l'ancien
 * tunnel. Le Meridian reste visible tout autour du joueur (c'est le ciel qui change, pas le vaisseau).
 */
public final class HyperspaceTunnel {
    private HyperspaceTunnel() {}

    private static final float R = 100f;
    private static final int STREAKS = 420, RINGS = 56, SEGS = 64;
    static final ResourceLocation CLOUDS = RebirthMod.id("dynamic/hyperspace_clouds");
    private static boolean cloudsReady;
    static final ResourceLocation PUFFS = RebirthMod.id("dynamic/hyperspace_puffs");

    /** Intensité 0..1 selon la phase (montée à l'entrée, descente à l'arrivée). */
    static float intensity(long t) {
        ClientHyperspace.Phase ph = ClientHyperspace.phase(t);
        long arrival = Hyperspace.TIMER_DELAY_MS + ClientHyperspace.durationMillis();
        return switch (ph) {
            // le portail s'ouvre d'abord devant le vaisseau, le tunnel n'arrive qu'au moment de le franchir
            case INTRO -> Math.max(0f, Math.min(1f, (t - (HyperspacePortal.CROSS - 400f)) / (HyperspacePortal.CROSS_END - HyperspacePortal.CROSS + 400f)));
            case LOOP -> 1f;
            case ARRIVAL -> Math.max(0f, 1f - (t - arrival) / (float) Hyperspace.ARRIVAL_MS);
            default -> 0f;
        };
    }

    /** Ouverture de la sortie 0..1 : le fond du vortex s'éclaire dans les 6 dernières secondes et pendant l'arrivée. */
    static float exit(long t) {
        long arrival = Hyperspace.TIMER_DELAY_MS + ClientHyperspace.durationMillis();
        if (t >= arrival) return 1f;
        return Math.max(0f, Math.min(1f, 1f - (arrival - t) / 6000f));
    }

    /** Éclair en cours (0..1) : un par fenêtre de 1,7 s, une fois sur deux environ. */
    static float lightning(float time) {
        int w = (int) Math.floor(time / 1.7f);
        if (hash(w * 3.17f) < 0.45f) return 0f;
        float in = time - w * 1.7f;
        if (in > 0.35f) return 0f;
        return (1f - in / 0.35f) * (0.6f + 0.4f * (float) Math.abs(Math.sin(in * 70)));
    }

    public static boolean render(Matrix4f mv, Direction axisDir, long t) {
        float k = intensity(t);
        if (k <= 0) return false;
        ensureClouds();
        float e = k * k * (3 - 2 * k), x = exit(t), time = t / 1000f, flash = lightning(time) * e;
        Vector3f axis = new Vector3f(axisDir.getStepX(), axisDir.getStepY(), axisDir.getStepZ());
        Vector3f ref = Math.abs(axis.y) > 0.9f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        Vector3f bAx = new Vector3f(ref).cross(axis).normalize();
        Vector3f cAx = new Vector3f(axis).cross(bAx).normalize();
        RenderSystem.enableBlend();

        // 1. Fond violet très sombre (opaque à pleine intensité) : masque les étoiles
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        sphere(b, mv, axis, bAx, cAx, (th, ph) -> new float[]{0.03f, 0.035f + 0.03f * smooth(1.2f, 0f, th), 0.07f, e});
        draw(b);

        // 2. Nuées : deux couches de texture, la première mêlée, la seconde ajoutée (crêtes lumineuses)
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, CLOUDS);
        Minecraft.getInstance().getTextureManager().getTexture(CLOUDS).bind();
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        float flow = time * (0.25f + 0.55f * e);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        clouds(b, mv, axis, bAx, cAx, 2f, 0.32f, flow, time * 0.035f, (th) -> {
            float[] g = grad(th, 0.55f);                             // bleu-vert vers la bouche, rouge sur les côtés
            return new float[]{g[0], g[1], g[2], e * 0.95f * smooth(0.12f, 0.5f, th)};
        });
        draw(b);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        clouds(b, mv, axis, bAx, cAx, 3f, 0.5f, flow * 1.4f + 0.37f, -time * 0.05f, (th) -> {
            float rim = (float) Math.exp(-Math.pow((th - 0.55f) / 0.35f, 2));   // crêtes vives près de la bouche du vortex
            float a = e * (0.22f + 0.45f * rim + 0.5f * flash);
            float[] g = grad(th, 1f);
            return new float[]{g[0], g[1] + 0.2f * flash, g[2], a * smooth(0.2f, 0.45f, th)};
        });
        draw(b);

        // 2b. Fumée en volume : bouffées qui filent le long du tunnel, à des distances différentes (parallaxe)
        smoke(mv, axis, bAx, cAx, time, e, flash);

        // 3. Vortex : cœur sombre (puis lumière de sortie) et anneau de lumière qui pulse
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        cap(b, mv, axis, bAx, cAx, 0f, 0.42f, new float[]{0.05f + 0.75f * x, 0.12f + 0.8f * x, 0.16f + 0.8f * x, e * 0.85f}, new float[]{0.05f, 0.1f, 0.14f, 0f});
        draw(b);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float pulse = 0.75f + 0.25f * (float) Math.sin(time * 2.3f);
        // cœur : étoile éblouissante bleu-blanc, halo cyan et anneau qui pulse
        cap(b, mv, axis, bAx, cAx, 0f, 0.16f, new float[]{0.9f, 1f, 1f, e * (0.75f + 0.25f * pulse)}, new float[]{0.3f, 0.85f, 0.95f, 0f});
        cap(b, mv, axis, bAx, cAx, 0f, 0.55f, new float[]{0.25f, 0.8f, 0.9f, e * 0.45f}, new float[]{0.1f, 0.4f, 0.6f, 0f});
        for (int ri = 0; ri < 4; ri++) streak(b, mv, axis, bAx, cAx, 0.001f, 0.32f + 0.08f * pulse, ri * (float) Math.PI / 2 + 0.3f, 0.004f, new float[]{0.85f, 1f, 1f}, e * 0.8f);
        ring(b, mv, axis, bAx, cAx, 0.3f, 0.4f, 0.52f, new float[]{0.4f, 0.95f, 1f}, e * 0.4f * pulse);
        if (x > 0) cap(b, mv, axis, bAx, cAx, 0f, 0.3f, new float[]{0.85f, 0.95f, 1f, e * x * 0.9f}, new float[]{0.5f, 0.6f, 1f, 0f});

        // 4. Filaments orangés et traînées rouges/cyan qui filent vers l'arrière
        for (int i = 0; i < STREAKS; i++) {
            float h1 = hash(i * 12.9898f), h2 = hash(i * 78.233f), h3 = hash(i * 37.719f), h4 = hash(i * 4.581f);
            float phi = (float) (h1 * 2 * Math.PI) + time * 0.3f + (h4 - 0.5f) * 0.4f;
            float s = fract(h2 + time * (0.35f + h3 * 0.5f) * (0.3f + 0.7f * e));
            float th = (float) (0.38 + 2.6 * s * s);
            float len = (0.05f + 0.5f * e) * (0.3f + s);
            float th2 = Math.min((float) Math.PI * 0.995f, th + len);
            float[] g = grad(th, 1f);   // traits de lumière : cyan près du cœur, rouge-rose au loin, quelques-uns blancs
            float[] c = h4 > 0.93f ? new float[]{1f, 1f, 1f} : new float[]{Math.min(1, g[0] * 1.25f + 0.06f), Math.min(1, g[1] * 1.25f + 0.06f), Math.min(1, g[2] * 1.25f + 0.06f)};
            float a = e * (0.2f + 0.6f * h3) * (float) Math.sin(Math.PI * s);
            streak(b, mv, axis, bAx, cAx, th, th2, phi, 0.003f + 0.008f * h1 * (0.3f + s), c, a);
        }

        // 5. Éclairs : ligne brisée blanc rosé, épaisse au cœur
        if (flash > 0) {
            int w = (int) Math.floor(time / 1.7f);
            float th = 0.7f + hash(w * 1.31f) * 1.1f, ph = hash(w * 7.7f) * 6.283f;
            for (int sgm = 0; sgm < 14; sgm++) {
                float th2 = th + (hash(w * 91f + sgm) - 0.35f) * 0.16f, ph2 = ph + (hash(w * 17f + sgm * 3.3f) - 0.5f) * 0.14f + 0.03f;
                segment(b, mv, axis, bAx, cAx, th, ph, th2, ph2, 0.012f, new float[]{0.45f, 0.9f, 1f}, flash * 0.5f);
                segment(b, mv, axis, bAx, cAx, th, ph, th2, ph2, 0.004f, new float[]{1f, 0.95f, 1f}, flash);
                th = th2; ph = ph2;
            }
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        return true;
    }

    /**
     * Dégradé de la référence : bleu-vert au cœur du tunnel, rouge-cramoisi sur les bords.
     * {@code th} = angle depuis l'axe (0 = droit devant), {@code k} = luminosité.
     */
    static float[] grad(float th, float k) {
        float m = smooth(0.22f, 0.8f, th);   // à l'écran (champ ~70°), les bords sont vers 0,6-0,9 rad : ils doivent virer au rouge
        float r = 0.12f + (0.95f - 0.12f) * m, g = 0.78f + (0.22f - 0.78f) * m, b = 0.82f + (0.32f - 0.82f) * m;
        return new float[]{r * k, g * k, b * k};
    }

    /** Nombre de bouffées de fumée selon la qualité (« qualité des planètes » : 0 aucune, 1 quelques-unes, 2 dense). */
    private static int smokeCount() {
        int q = RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.PLANET_QUALITY.get() : 1;
        return q <= 0 ? 40 : q == 1 ? 140 : 360;
    }

    /**
     * Bouffées de nuée (sprites tirés de la texture des nuées) réparties en couronne autour de l'axe, de 12 à 60 blocs, qui
     * arrivent de la bouche du vortex et passent derrière le vaisseau. Les proches sont grandes et rapides : le tunnel prend
     * de l'épaisseur. Dessinées de la plus lointaine à la plus proche.
     */
    private static void smoke(Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float time, float e, float flash) {
        int n = smokeCount();
        if (n == 0 || e <= 0.02f) return;
        float[][] puffs = new float[n][];
        for (int i = 0; i < n; i++) {
            float h1 = hash(i * 3.71f + 1), h2 = hash(i * 9.13f + 2), h3 = hash(i * 5.27f + 3), h4 = hash(i * 1.91f + 4);
            float rad = 5 + 55 * h2 * h2;                                    // beaucoup de bouffées tout près : on est dedans
            float speed = (18 + 40 * (1 - h2)) * (0.35f + 0.65f * e);        // proches = rapides
            float z = 85 - ((h3 * 170 + time * speed) % 170);                // de +85 (devant) à -85 (derrière)
            float phi = (float) (h1 * 2 * Math.PI) + time * 0.08f * (h4 - 0.5f);
            float cp = (float) Math.cos(phi), sp = (float) Math.sin(phi);
            Vector3f p = new Vector3f(ax).mul(z).add(new Vector3f(bx).mul(cp * rad)).add(new Vector3f(cx).mul(sp * rad));
            float size = (4 + 14 * h4) * (0.5f + rad / 50f);
            float fade = smooth(85, 60, Math.abs(z)) * e * smooth(4, 16, p.length());   // pas de voile collé à l'œil
            puffs[i] = new float[]{p.x, p.y, p.z, size, fade, h1, h4, p.lengthSquared()};
        }
        java.util.Arrays.sort(puffs, (a, b2) -> Float.compare(b2[7], a[7]));
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFFS);
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Vector3f up = new Vector3f(ax);
        for (float[] q : puffs) {
            if (q[4] <= 0.01f) continue;
            Vector3f p = new Vector3f(q[0], q[1], q[2]);
            Vector3f u = new Vector3f(p).cross(up);
            if (u.lengthSquared() < 1e-4f) u.set(bx);
            u.normalize();
            Vector3f v = new Vector3f(u).cross(p).normalize();
            float rot = q[5] * 6.283f + time * 0.15f * (q[6] - 0.5f);
            float cr = (float) Math.cos(rot) * q[3], sr = (float) Math.sin(rot) * q[3];
            Vector3f a1 = new Vector3f(u).mul(cr).add(new Vector3f(v).mul(sr)), a2 = new Vector3f(v).mul(cr).sub(new Vector3f(u).mul(sr));
            float u0 = (float) Math.floor(q[5] * 4) / 4f, v0 = (float) Math.floor(q[6] * 4) / 4f;
            // Volume : chaque bouffée est éclairée par le cœur du tunnel (face tournée vers l'axe et l'avant plus claire)
            float th = (float) Math.acos(Math.max(-1, Math.min(1, p.dot(up) / p.length())));
            float[] g = grad(th, 0.8f);
            float dens = q[4] * (0.35f + 0.25f * q[6]);
            float[] lit = {Math.min(1, g[0] * 1.35f + 0.3f * flash), Math.min(1, g[1] * 1.35f + 0.3f * flash), Math.min(1, g[2] * 1.35f + 0.3f * flash), dens};
            float[] dark = {g[0] * 0.35f, g[1] * 0.3f, g[2] * 0.35f, dens};
            // côté éclairé = celui qui regarde l'axe vers l'avant
            Vector3f toLight = new Vector3f(up).mul(80).sub(p).normalize();
            float l00 = shade(toLight, new Vector3f(a1).add(a2).negate()), l01 = shade(toLight, new Vector3f(a1).negate().add(a2));
            float l11 = shade(toLight, new Vector3f(a1).add(a2)), l10 = shade(toLight, new Vector3f(a1).sub(a2));
            float[] c = lit;
            tvert3(b, mv, new Vector3f(p).sub(a1).sub(a2), u0, v0, mix(dark, lit, l00));
            tvert3(b, mv, new Vector3f(p).sub(a1).add(a2), u0, v0 + 0.25f, mix(dark, lit, l01));
            tvert3(b, mv, new Vector3f(p).add(a1).add(a2), u0 + 0.25f, v0 + 0.25f, mix(dark, lit, l11));
            tvert3(b, mv, new Vector3f(p).add(a1).sub(a2), u0 + 0.25f, v0, mix(dark, lit, l10));

        }
        draw(b);
    }

    private static float shade(Vector3f toLight, Vector3f corner) {
        corner.normalize();
        return Math.max(0, Math.min(1, 0.5f + 0.5f * corner.dot(toLight)));
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, a[3] + (b[3] - a[3]) * t};
    }

    private static void tvert3(BufferBuilder b, Matrix4f mv, Vector3f p, float u, float v, float[] c) {
        b.addVertex(mv, p.x, p.y, p.z).setUv(u, v).setColor(c[0], c[1], c[2], Math.max(0, Math.min(1, c[3])));
    }

    // --------------------------------------------------------------------------------------------- géométrie

    interface Shade { float[] at(float th, float ph); }
    interface Band { float[] at(float th); }

    private static void sphere(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, Shade s) {
        for (int i = 0; i < 24; i++) for (int j = 0; j < 32; j++) {
            float t0 = (float) Math.PI * i / 24, t1 = (float) Math.PI * (i + 1) / 24;
            float p0 = (float) (2 * Math.PI * j / 32), p1 = (float) (2 * Math.PI * (j + 1) / 32);
            float[] c = s.at(t0, p0);
            vert(b, mv, dir(ax, bx, cx, t0, p0), c);
            vert(b, mv, dir(ax, bx, cx, t1, p0), c);
            vert(b, mv, dir(ax, bx, cx, t1, p1), c);
            vert(b, mv, dir(ax, bx, cx, t0, p1), c);
        }
    }

    /**
     * Couche de nuées : u = tour du tunnel (rep fois), v = 1/θ (perspective d'un tube : les nuées grossissent et
     * accélèrent en approchant du vaisseau) décalé par le flux ; swirl fait tourner la couche.
     */
    private static void clouds(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float rep, float depth, float flow, float swirl, Band band) {
        for (int i = 0; i < RINGS; i++) {
            float t0 = th(i), t1 = th(i + 1);
            float v0 = depth / (t0 + 0.06f) + flow, v1 = depth / (t1 + 0.06f) + flow;   // les nuées viennent du cœur vers nous
            float[] c0 = band.at(t0), c1 = band.at(t1);
            for (int j = 0; j < SEGS; j++) {
                float p0 = (float) (2 * Math.PI * j / SEGS), p1 = (float) (2 * Math.PI * (j + 1) / SEGS);
                // la torsion augmente vers le fond : effet de tourbillon
                float u00 = rep * j / SEGS + swirl + 0.25f / (t0 + 0.3f), u01 = rep * (j + 1) / SEGS + swirl + 0.25f / (t0 + 0.3f);
                float u10 = rep * j / SEGS + swirl + 0.25f / (t1 + 0.3f), u11 = rep * (j + 1) / SEGS + swirl + 0.25f / (t1 + 0.3f);
                tvert(b, mv, dir(ax, bx, cx, t0, p0), u00, v0, c0);
                tvert(b, mv, dir(ax, bx, cx, t1, p0), u10, v1, c1);
                tvert(b, mv, dir(ax, bx, cx, t1, p1), u11, v1, c1);
                tvert(b, mv, dir(ax, bx, cx, t0, p1), u01, v0, c0);
            }
        }
    }

    /** Anneaux resserrés près du vortex. */
    private static float th(int i) {
        float f = i / (float) RINGS;
        return (float) Math.PI * f * f * 0.9f + (float) Math.PI * 0.1f * f;
    }

    private static void cap(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float th0, float th1, float[] in, float[] out) {
        for (int j = 0; j < SEGS; j++) {
            float p0 = (float) (2 * Math.PI * j / SEGS), p1 = (float) (2 * Math.PI * (j + 1) / SEGS);
            vert(b, mv, dir(ax, bx, cx, th0, p0), in);
            vert(b, mv, dir(ax, bx, cx, th1, p0), out);
            vert(b, mv, dir(ax, bx, cx, th1, p1), out);
            vert(b, mv, dir(ax, bx, cx, th0, p1), in);
        }
    }

    private static void ring(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float a0, float mid, float a1, float[] c, float a) {
        float[] z = {c[0], c[1], c[2], 0f}, m = {c[0], c[1], c[2], a};
        for (int j = 0; j < SEGS; j++) {
            float p0 = (float) (2 * Math.PI * j / SEGS), p1 = (float) (2 * Math.PI * (j + 1) / SEGS);
            vert(b, mv, dir(ax, bx, cx, a0, p0), z); vert(b, mv, dir(ax, bx, cx, mid, p0), m);
            vert(b, mv, dir(ax, bx, cx, mid, p1), m); vert(b, mv, dir(ax, bx, cx, a0, p1), z);
            vert(b, mv, dir(ax, bx, cx, mid, p0), m); vert(b, mv, dir(ax, bx, cx, a1, p0), z);
            vert(b, mv, dir(ax, bx, cx, a1, p1), z); vert(b, mv, dir(ax, bx, cx, mid, p1), m);
        }
    }

    private static void streak(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float th, float th2, float phi, float w, float[] c, float a) {
        vert(b, mv, dir(ax, bx, cx, th, phi - w), new float[]{c[0], c[1], c[2], 0f});
        vert(b, mv, dir(ax, bx, cx, th2, phi - w), new float[]{c[0], c[1], c[2], a});
        vert(b, mv, dir(ax, bx, cx, th2, phi + w), new float[]{c[0], c[1], c[2], a});
        vert(b, mv, dir(ax, bx, cx, th, phi + w), new float[]{c[0], c[1], c[2], 0f});
    }

    private static void segment(BufferBuilder b, Matrix4f mv, Vector3f ax, Vector3f bx, Vector3f cx, float t0, float p0, float t1, float p1, float w, float[] c, float a) {
        float[] col = {c[0], c[1], c[2], a};
        vert(b, mv, dir(ax, bx, cx, t0 - w, p0 - w), col);
        vert(b, mv, dir(ax, bx, cx, t1 - w, p1 - w), col);
        vert(b, mv, dir(ax, bx, cx, t1 + w, p1 + w), col);
        vert(b, mv, dir(ax, bx, cx, t0 + w, p0 + w), col);
    }

    private static Vector3f dir(Vector3f ax, Vector3f bx, Vector3f cx, float th, float phi) {
        float st = (float) Math.sin(th), ct = (float) Math.cos(th), cp = (float) Math.cos(phi), sp = (float) Math.sin(phi);
        return new Vector3f(ax.x * ct + (bx.x * cp + cx.x * sp) * st, ax.y * ct + (bx.y * cp + cx.y * sp) * st, ax.z * ct + (bx.z * cp + cx.z * sp) * st).mul(R);
    }

    private static void vert(BufferBuilder b, Matrix4f mv, Vector3f p, float[] c) {
        b.addVertex(mv, p.x, p.y, p.z).setColor(c[0], c[1], c[2], Math.max(0, Math.min(1, c[3])));
    }

    private static void tvert(BufferBuilder b, Matrix4f mv, Vector3f p, float u, float v, float[] c) {
        b.addVertex(mv, p.x, p.y, p.z).setUv(u, v).setColor(c[0], c[1], c[2], Math.max(0, Math.min(1, c[3])));
    }

    private static void draw(BufferBuilder b) {
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
    }

    // --------------------------------------------------------------------------------------------- texture

    /** Nuées procédurales (bruit fractal raccordable, 256×256) : gris clair = crête, alpha = densité. */
    static void ensureClouds() {
        if (cloudsReady) return;
        cloudsReady = true;
        int n = 256;
        NativeImage img = new NativeImage(n, n, false);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            float v = 0, amp = 0.55f, tot = 0;
            for (int o = 0, per = 8; o < 5; o++, per *= 2) {
                v += amp * tileNoise(x / (float) n * per, y / (float) n * per, per, o);
                tot += amp;
                amp *= 0.5f;
            }
            v /= tot;
            // nuées tranchées : contraste en S, filaments sombres là où le bruit plonge
            float d = smooth(0.32f, 0.72f, v), lum = 0.35f + 0.65f * smooth(0.45f, 0.85f, v);
            int l = (int) (255 * lum), a = (int) (255 * (0.15f + 0.85f * d));
            img.setPixelRGBA(x, y, (a << 24) | (l << 16) | (l << 8) | l);
        }
        DynamicTexture tex = new DynamicTexture(img);
        tex.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(CLOUDS, tex);
        // Bouffées : 4×4 sprites de 64 px, la même nuée bordée d'un fondu radial bosselé
        NativeImage puff = new NativeImage(256, 256, false);
        for (int y = 0; y < 256; y++) for (int x = 0; x < 256; x++) {
            int cxp = x % 64, cyp = y % 64, cell = (x / 64) + 4 * (y / 64);
            float dx = (cxp - 31.5f) / 32f, dy = (cyp - 31.5f) / 32f;
            double ang = Math.atan2(dy, dx);
            float edge = 0.72f + 0.16f * (float) Math.sin(ang * 3 + cell) + 0.1f * (float) Math.sin(ang * 7 + cell * 2.3);
            float r = (float) Math.sqrt(dx * dx + dy * dy) / edge;
            float v = 0, amp = 0.5f, tot = 0;
            for (int o = 0, per = 4; o < 4; o++, per *= 2) {
                v += amp * tileNoise(x / 256f * per * 2, y / 256f * per * 2, per * 2, o + 7);
                tot += amp; amp *= 0.5f;
            }
            v /= tot;
            float d = smooth(1f, 0.35f, r) * (0.45f + 0.55f * smooth(0.3f, 0.75f, v));
            int l = (int) (255 * (0.55f + 0.45f * v)), a = (int) (255 * Math.max(0, Math.min(1, d)));
            puff.setPixelRGBA(x, y, (a << 24) | (l << 16) | (l << 8) | l);
        }
        DynamicTexture pt = new DynamicTexture(puff);
        pt.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(PUFFS, pt);
    }

    private static float tileNoise(float x, float y, int per, int seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        float fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        float a = lattice(x0, y0, per, seed), b = lattice(x0 + 1, y0, per, seed), c = lattice(x0, y0 + 1, per, seed), d = lattice(x0 + 1, y0 + 1, per, seed);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }

    private static float lattice(int x, int y, int per, int seed) {
        x = Math.floorMod(x, per); y = Math.floorMod(y, per);
        return hash(x * 127.1f + y * 311.7f + seed * 74.7f);
    }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static float hash(float x) { return fract((float) Math.sin(x) * 43758.5453f); }
    private static float fract(float x) { return x - (float) Math.floor(x); }
}
