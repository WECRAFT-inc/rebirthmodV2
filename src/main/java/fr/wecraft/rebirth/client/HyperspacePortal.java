package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;

import fr.wecraft.rebirth.space.ClientHyperspace;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Trou de ver du saut : l'espace se courbe devant le Meridian. L'image réellement vue est déformée comme par une
 * lentille gravitationnelle (les étoiles s'enroulent et s'étirent autour d'un anneau de lumière), le trou s'ouvre sur
 * l'hyperespace (nuées bleu-vert/rouges qui viennent vers nous), grandit à mesure que le vaisseau avance, puis on le
 * franchit : éclair, coup de vitesse (champ de vision qui s'ouvre, secousse), et le tunnel prend le relais.
 *
 * Chronologie de l'intro (ms) : formation 0 → FORM, approche FORM → CROSS, franchissement CROSS → CROSS_END.
 */
public final class HyperspacePortal {
    private HyperspacePortal() {}

    public static final long FORM = 3400, CROSS = 7300, CROSS_END = 8200;
    /** Profondeur du ciel (juste devant le plan lointain) : le trou ne se dessine que là où l'on voit l'espace. */
    private static final float Z = -999.9f;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(HyperspacePortal::onStage);
        NeoForge.EVENT_BUS.addListener(HyperspacePortal::onFov);
        NeoForge.EVENT_BUS.addListener(HyperspacePortal::onAngles);
    }

    private static long now() {
        return ClientHyperspace.isActive() ? ClientHyperspace.elapsed() : -1;
    }

    private static boolean active(long t) { return t >= 0 && t < Hyperspace.INTRO_MS && ClientHyperspace.phase(t) == ClientHyperspace.Phase.INTRO; }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** Coup de vitesse : pic au franchissement, puis un champ de vision un peu ouvert pendant le voyage. */
    static float punch(long t) {
        if (t < CROSS - 900) return 0;
        float up = smooth(CROSS - 900, CROSS + 250, t), down = smooth(CROSS + 250, CROSS_END + 800, t);
        return up * (1 - 0.7f * down);
    }

    private static void onFov(ViewportEvent.ComputeFov e) {
        long t = now();
        if (t < 0) return;
        float p = t < Hyperspace.INTRO_MS ? punch(t) : ClientHyperspace.phase(t) == ClientHyperspace.Phase.LOOP ? 0.3f : 0;
        if (p > 0) e.setFOV(e.getFOV() * (1 + 0.32 * p));
    }

    private static void onAngles(ViewportEvent.ComputeCameraAngles e) {
        long t = now();
        if (!active(t)) return;
        float shake = smooth(CROSS - 700, CROSS, t) * (1 - smooth(CROSS + 200, CROSS_END + 300, t)) + 0.15f * smooth(FORM, CROSS, t);
        if (shake <= 0) return;
        double s = t / 1000.0;
        e.setRoll(e.getRoll() + (float) (Math.sin(s * 47) * 0.7 + Math.sin(s * 83) * 0.4) * shake);
        e.setPitch(e.getPitch() + (float) (Math.sin(s * 61) * 0.35) * shake);
    }

    /**
     * Copie de l'image et de la profondeur juste avant la lentille. Le shader « rebirth:lens » ne déforme que les pixels
     * de ciel (profondeur au plan lointain) : le vaisseau n'est jamais aspiré ni dédoublé. La copie se fait en fin de
     * rendu du monde, ce qui marche aussi avec un pack de shaders (Iris), contrairement à une copie juste après le ciel.
     */
    private static RenderTarget frame;
    private static net.minecraft.client.renderer.ShaderInstance lensShader;

    public static void registerShaders(net.neoforged.neoforge.client.event.RegisterShadersEvent e) {
        try {
            e.registerShader(new net.minecraft.client.renderer.ShaderInstance(e.getResourceProvider(), fr.wecraft.rebirth.RebirthMod.id("lens"), DefaultVertexFormat.POSITION_TEX), s -> lensShader = s);
        } catch (java.io.IOException ex) {
            fr.wecraft.rebirth.RebirthMod.LOGGER.warn("Shader de lentille introuvable", ex);
        }
    }

    private static void copyFrame(RenderTarget main) {
        if (frame == null) frame = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        if (frame.width != main.width || frame.height != main.height) frame.resize(main.width, main.height, Minecraft.ON_OSX);
        if (main.isStencilEnabled() && !frame.isStencilEnabled()) frame.enableStencil();   // même format de profondeur pour la copie
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, frame.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, frame.width, frame.height, GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(false);
    }

    private static void onStage(RenderLevelStageEvent e) {
        var mc = Minecraft.getInstance();
        // Sans pack de shaders, le trou se dessine avant les écrans et les vitres : on le voit au travers, et leur contenu
        // reste lisible par-dessus. Avec un pack, seule l'image de fin de rendu est fiable.
        if (e.getStage() != (ClearTypes.shaderPack() ? RenderLevelStageEvent.Stage.AFTER_LEVEL : RenderLevelStageEvent.Stage.AFTER_ENTITIES)) return;
        long t = now();
        if (!active(t) || lensShader == null) return;
        if (!(mc.level != null && mc.level.effects() instanceof SpaceSkyEffects)) return;
        Direction ax = ClientHyperspace.axis();
        // centre du trou à l'écran
        Vector4f v = new Vector4f(ax.getStepX(), ax.getStepY(), ax.getStepZ(), 0);
        e.getModelViewMatrix().transform(v);
        v.w = 1;
        Vector4f c = new Vector4f(v.x, v.y, v.z, 1);
        e.getProjectionMatrix().transform(c);
        RenderTarget main = mc.getMainRenderTarget();
        int W = main.width, H = main.height;
        boolean behind = c.w <= 0.0001f;
        float cx = behind ? W / 2f : (c.x / c.w * 0.5f + 0.5f) * W, cy = behind ? H / 2f : (1 - (c.y / c.w * 0.5f + 0.5f)) * H;
        // taille du trou : de rien à plus grand que l'écran (le vaisseau avance dedans)
        float ts = t / 1000f;
        float form = smooth(0.3f, FORM / 1000f, ts), approach = smooth(FORM / 1000f, CROSS / 1000f, ts);
        float fovScale = H / (2f * (float) Math.tan(Math.toRadians(mc.options.fov().get() / 2.0)));
        float ang = (float) Math.toRadians(0.5f + 7.5f * form + 95f * approach * approach * approach);
        float R = (float) Math.tan(Math.min(ang, Math.toRadians(80))) * fovScale;
        if (ts > CROSS / 1000f) R *= 1 + 6 * smooth(CROSS / 1000f, CROSS_END / 1000f, ts);
        float strength = form;
        float swirl = (0.6f + 2.2f * approach) * form;
        if (behind) { strength *= 0; }

        copyFrame(main);

        Matrix4f backupProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting backupSort = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, W, H, 0, -1000, 1000), VertexSorting.ORTHOGRAPHIC_Z);
        var mvs = RenderSystem.getModelViewStack();
        mvs.pushMatrix();
        mvs.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        float maxR = (float) Math.max(Math.max(Math.hypot(cx, cy), Math.hypot(W - cx, cy)), Math.max(Math.hypot(cx, H - cy), Math.hypot(W - cx, H - cy))) + 4;
        // 1. Lentille : l'image se courbe autour du trou
        if (strength > 0.001f && R < maxR) {
            RenderSystem.setShader(() -> lensShader);
            RenderSystem.setShaderTexture(0, frame.getColorTextureId());
            RenderSystem.setShaderTexture(1, frame.getDepthTextureId());
            lensShader.safeGetUniform("Center").set(cx / W, 1 - cy / H);
            RenderSystem.disableBlend();
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            int RINGS = 70, SEGS = 128;
            for (int i = 0; i < RINGS; i++) {
                float r0 = rr(i, RINGS, R, maxR), r1 = rr(i + 1, RINGS, R, maxR);
                for (int j = 0; j < SEGS; j++) {
                    float p0 = (float) (2 * Math.PI * j / SEGS), p1 = (float) (2 * Math.PI * (j + 1) / SEGS);
                    lensVert(b, cx, cy, r0, p0, R, strength, swirl, ts, W, H);
                    lensVert(b, cx, cy, r1, p0, R, strength, swirl, ts, W, H);
                    lensVert(b, cx, cy, r1, p1, R, strength, swirl, ts, W, H);
                    lensVert(b, cx, cy, r0, p1, R, strength, swirl, ts, W, H);
                }
            }
            draw(b);
        }
        RenderSystem.enableBlend();
        // 2. L'autre côté : l'hyperespace vu à travers le trou (nuées qui viennent vers nous, cœur lumineux)
        HyperspaceTunnel.ensureClouds();
        float inner = Math.min(R, maxR);
        float showInside = behind ? 0 : form * (1 - smooth(CROSS + 100, CROSS_END, t));   // le tunnel (dans le ciel) prend le relais
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        disc(b, cx, cy, inner, 0.02f, 0.04f, 0.07f, 0.97f * showInside, 0.02f, 0.03f, 0.05f, 0.97f * showInside);
        draw(b);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, HyperspaceTunnel.CLOUDS);
        Minecraft.getInstance().getTextureManager().getTexture(HyperspaceTunnel.CLOUDS).bind();
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        for (int layer = 0; layer < 2; layer++) {
            if (layer == 1) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int RG = 24, SG = 96;
            for (int i = 0; i < RG; i++) {
                float f0 = i / (float) RG, f1 = (i + 1) / (float) RG;
                for (int j = 0; j < SG; j++) {
                    float p0 = (float) (2 * Math.PI * j / SG), p1 = (float) (2 * Math.PI * (j + 1) / SG);
                    inVert(b, cx, cy, inner, f0, p0, ts, layer, showInside);
                    inVert(b, cx, cy, inner, f1, p0, ts, layer, showInside);
                    inVert(b, cx, cy, inner, f1, p1, ts, layer, showInside);
                    inVert(b, cx, cy, inner, f0, p1, ts, layer, showInside);
                }
            }
            draw(b);
        }
        // cœur lumineux + anneau de photons + halo rouge
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float pulse = 0.85f + 0.15f * (float) Math.sin(ts * 5);
        disc(b, cx, cy, inner * 0.22f, 0.9f, 1f, 1f, 0.9f * showInside * pulse, 0.3f, 0.85f, 0.95f, 0f);
        disc(b, cx, cy, inner * 0.6f, 0.25f, 0.8f, 0.9f, 0.35f * showInside, 0.1f, 0.4f, 0.6f, 0f);
        if (R < maxR && !behind) {
            annulus(b, cx, cy, R * 0.97f, R * 1.0f, new float[]{0.6f, 0.95f, 1f}, 0f, 0.95f * form);
            annulus(b, cx, cy, R * 1.0f, R * 1.035f, new float[]{0.9f, 1f, 1f}, 0.95f * form, 0f);
            annulus(b, cx, cy, R * 1.03f, R * 1.6f, new float[]{0.95f, 0.3f, 0.36f}, 0.22f * form, 0f);
        }
        draw(b);
        // 3. Éclair du franchissement
        float flash = smooth(CROSS - 250, CROSS + 150, t) * (1 - smooth(CROSS + 150, CROSS_END, t));
        if (flash > 0.001f) {
            RenderSystem.disableDepthTest();
            RenderSystem.defaultBlendFunc();
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            b.addVertex(0, 0, 0).setColor(0.85f, 1f, 1f, 0.9f * flash);
            b.addVertex(0, H, 0).setColor(0.85f, 1f, 1f, 0.9f * flash);
            b.addVertex(W, H, 0).setColor(0.85f, 1f, 1f, 0.9f * flash);
            b.addVertex(W, 0, 0).setColor(0.85f, 1f, 1f, 0.9f * flash);
            draw(b);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        mvs.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(backupProj, backupSort);
    }

    /** Rayons de la grille : serrés près de l'anneau (là où l'image se plie le plus). */
    private static float rr(int i, int n, float R, float maxR) {
        float f = i / (float) n;
        return R + (maxR - R) * f * f;
    }

    /** Lentille gravitationnelle : on va chercher l'image plus près du centre (r − R²/r) et on l'enroule autour du trou. */
    private static void lensVert(BufferBuilder b, float cx, float cy, float r, float p, float R, float k, float swirl, float ts, int W, int H) {
        float Re = R * 1.9f;                                          // rayon d'Einstein : la courbure se voit loin du bord
        float rs = r - k * Re * Re / Math.max(r, 1e-3f);
        if (rs < 0) rs = -rs * 0.6f;                                 // image en miroir (anneau d'Einstein)
        float q = R / Math.max(r, 1e-3f);
        float ps = p + swirl * q * q + 0.25f * k * q * (float) Math.sin(ts * 0.9f);
        float x = cx + r * (float) Math.cos(p), y = cy + r * (float) Math.sin(p);
        float sx = cx + rs * (float) Math.cos(ps), sy = cy + rs * (float) Math.sin(ps);
        b.addVertex(x, y, Z).setUv(clamp(sx / W), clamp(1 - sy / H));
    }

    private static float clamp(float v) { return Math.max(0.001f, Math.min(0.999f, v)); }

    /** Intérieur du trou : nuées de l'hyperespace en coordonnées polaires, qui sortent du centre vers nous. */
    private static void inVert(BufferBuilder b, float cx, float cy, float R, float f, float p, float ts, int layer, float show) {
        float r = R * f;
        float x = cx + r * (float) Math.cos(p), y = cy + r * (float) Math.sin(p);
        float depth = layer == 0 ? 0.35f : 0.55f;
        float v = depth / (f + 0.08f) + ts * (layer == 0 ? 0.55f : 0.85f);
        float u = (layer == 0 ? 2f : 3f) * p / (float) (2 * Math.PI) + ts * 0.05f + 0.25f / (f + 0.3f);
        float[] g = HyperspaceTunnel.grad(0.08f + f * f * 1.1f, 1f);   // bleu-vert au cœur, rouge seulement vers le bord
        float edge = smooth(1f, 0.82f, f);
        float a = show * edge * (layer == 0 ? 0.9f * smooth(0.05f, 0.35f, f) : 0.5f * smooth(0.2f, 0.6f, f));
        b.addVertex(x, y, Z).setUv(u, v).setColor(g[0], g[1], g[2], a);
    }

    private static void disc(BufferBuilder b, float cx, float cy, float r, float ir, float ig, float ib, float ia, float or, float og, float ob, float oa) {
        int n = 96;
        for (int i = 0; i < n; i++) {
            float p0 = (float) (2 * Math.PI * i / n), p1 = (float) (2 * Math.PI * (i + 1) / n);
            b.addVertex(cx, cy, Z).setColor(ir, ig, ib, ia);
            b.addVertex(cx + r * (float) Math.cos(p0), cy + r * (float) Math.sin(p0), Z).setColor(or, og, ob, oa);
            b.addVertex(cx + r * (float) Math.cos(p1), cy + r * (float) Math.sin(p1), Z).setColor(or, og, ob, oa);
        }
    }

    private static void annulus(BufferBuilder b, float cx, float cy, float r0, float r1, float[] col, float a0, float a1) {
        int n = 128;
        for (int i = 0; i < n; i++) {
            float p0 = (float) (2 * Math.PI * i / n), p1 = (float) (2 * Math.PI * (i + 1) / n);
            float c0 = (float) Math.cos(p0), s0 = (float) Math.sin(p0), c1 = (float) Math.cos(p1), s1 = (float) Math.sin(p1);
            b.addVertex(cx + r0 * c0, cy + r0 * s0, Z).setColor(col[0], col[1], col[2], a0);
            b.addVertex(cx + r1 * c0, cy + r1 * s0, Z).setColor(col[0], col[1], col[2], a1);
            b.addVertex(cx + r1 * c1, cy + r1 * s1, Z).setColor(col[0], col[1], col[2], a1);
            b.addVertex(cx + r0 * c0, cy + r0 * s0, Z).setColor(col[0], col[1], col[2], a0);
            b.addVertex(cx + r1 * c1, cy + r1 * s1, Z).setColor(col[0], col[1], col[2], a1);
            b.addVertex(cx + r0 * c1, cy + r0 * s1, Z).setColor(col[0], col[1], col[2], a0);
        }
    }

    private static void draw(BufferBuilder b) {
        MeshData m = b.build();
        if (m != null) BufferUploader.drawWithShader(m);
    }
}
