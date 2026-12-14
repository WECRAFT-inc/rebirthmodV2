package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.wecraft.rebirth.nav.EntryPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.Locale;

/**
 * Cinématique d'entrée atmosphérique, jouée pour les gens à bord d'une navette qui plonge vers une planète :
 *  1. bandes noires, la navette s'embrase : lueur de plasma orange-blanc sur les bords de l'écran, filets de feu
 *     qui fusent vers l'arrière, tremblement qui s'amplifie, grondement ;
 *  2. éclair blanc teinté de l'atmosphère (la bascule vers la planète a lieu dessous) ;
 *  3. l'atmosphère s'ouvre : une couche de nuées à la couleur du ciel se déchire depuis le centre et s'écarte en
 *     volutes, le titre de la planète apparaît, les bandes se retirent.
 */
public final class EntryCinematic implements net.minecraft.client.gui.LayeredDraw.Layer {

    private static long start = -1;
    private static int heatMs = 3000;
    private static String planet = "";
    private static int atmo = 0x9cc8ff;
    private static boolean rethium;
    private static final int FLASH_MS = 1300, OPEN_MS = 6500;
    private static int soundStep;

    public static void start(EntryPayload p) {
        start = System.currentTimeMillis();
        heatMs = p.delayTicks() * 50;
        planet = p.planet();
        atmo = p.rethium() ? 0x7a3fb0 : p.atmosphere();
        rethium = p.rethium();
        soundStep = 0;
    }

    public static boolean active() { return start >= 0 && System.currentTimeMillis() - start < heatMs + FLASH_MS + OPEN_MS; }

    private static float t() { return (System.currentTimeMillis() - start) / 1000f; }

    /** Tremblement : monte pendant la chauffe, culmine à l'éclair, s'éteint à l'ouverture. */
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        if (!active()) return;
        float t = t(), h = heatMs / 1000f;
        float k = t < h ? (t / h) * (t / h) : Math.max(0, 1 - (t - h) / 1.6f);
        float a = 1.4f * k;
        double s = t * 37;
        e.setRoll(e.getRoll() + (float) (Math.sin(s) * Math.cos(s * 0.71)) * a);
        e.setPitch(e.getPitch() + (float) Math.sin(s * 1.37) * a * 0.6f);
        e.setYaw(e.getYaw() + (float) Math.cos(s * 0.93) * a * 0.5f);
    }

    @Override
    public void render(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
        if (start < 0) return;
        if (!active()) { start = -1; return; }
        Minecraft mc = Minecraft.getInstance();
        int W = g.guiWidth(), H = g.guiHeight();
        float t = t(), h = heatMs / 1000f, fl = FLASH_MS / 1000f, op = OPEN_MS / 1000f;
        sounds(mc, t, h);
        float r = ((atmo >> 16) & 255) / 255f, gg = ((atmo >> 8) & 255) / 255f, b = (atmo & 255) / 255f;
        String name = planet.toUpperCase(Locale.ROOT);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        float cx = W / 2f, cy = H / 2f, R = (float) Math.hypot(cx, cy) * 1.05f;

        if (t < h) {
            // 1. Rentrée : la coque chauffe. Vignette orange qui se resserre, plasma qui lèche les bords, lignes de vitesse.
            float k = t / h, kk = smooth(0f, 1f, k);
            BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            radial(bb, m, cx, cy, R * (0.85f - 0.4f * kk), R * 1.1f, 1f, 0.35f + 0.3f * kk, 0.1f + 0.2f * kk, 0f, 0.55f + 0.35f * kk, 64, t, 0.1f);
            for (int i = 0; i < 90; i++) {
                float hh = hash(i * 1.7f), a = hash(i * 9.1f) * 6.283f;
                float f = fract(hh + t * (0.5f + hh) * (0.6f + 1.6f * kk));
                float r0 = R * (0.18f + 0.8f * f), r1 = r0 + R * (0.04f + 0.14f * kk) * f;
                float al = kk * (float) Math.sin(Math.PI * f) * (0.35f + 0.5f * hash(i * 5.5f));
                streak(bb, m, cx, cy, a, 0.002f + 0.004f * hash(i * 3.3f), r0, r1, 1f, 0.75f + 0.2f * hh, 0.5f, al);
            }
            draw(bb);
            HyperspaceTunnel.ensureClouds();
            RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, HyperspaceTunnel.CLOUDS);
            bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            radialTex(bb, m, cx, cy, R * (0.9f - 0.45f * kk), R * 1.1f, W, 1f, 0.5f + 0.3f * kk, 0.2f + 0.35f * kk, 0.85f * kk, t * 5f, 0f);
            draw(bb);
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            float white = smooth(h - 0.8f, h, t);
            if (white > 0) g.fill(0, 0, W, H, argb(white, 1f, 0.96f, 0.9f));
            // panneau d'information : ce qui se passe, en clair
            float pa = smooth(0.2f, 0.8f, t) * (1 - white);
            if (pa > 0.03f) {
                int px = W / 2 - 110, py = (int) (H * 0.13f) + 6;
                g.fill(px, py, px + 220, py + 52, argb(0.55f * pa, 0.02f, 0.03f, 0.05f));
                g.fill(px, py, px + 220, py + 1, argb(pa, 1f, 0.6f, 0.25f));
                g.drawCenteredString(mc.font, Component.literal("ENTRÉE ATMOSPHÉRIQUE · " + name), W / 2, py + 5, argbI(pa, 1f, 0.75f, 0.45f));
                int temp = Math.round(180 + 1500 * kk), alt = Math.round(120 - 95 * kk);
                g.drawString(mc.font, "Coque", px + 8, py + 19, argbI(pa, 0.7f, 0.75f, 0.8f));
                g.drawString(mc.font, temp + " °C", px + 212 - mc.font.width(temp + " °C"), py + 19, argbI(pa, 1f, 0.55f + 0.4f * (1 - kk), 0.3f));
                g.drawString(mc.font, "Altitude", px + 8, py + 30, argbI(pa, 0.7f, 0.75f, 0.8f));
                g.drawString(mc.font, alt + " km", px + 212 - mc.font.width(alt + " km"), py + 30, argbI(pa, 0.9f, 0.95f, 1f));
                g.fill(px + 8, py + 43, px + 212, py + 46, argb(0.6f * pa, 0.2f, 0.2f, 0.25f));
                g.fill(px + 8, py + 43, px + 8 + (int) (204 * k), py + 46, argb(pa, 1f, 0.55f, 0.2f));
            }
        } else if (t < h + fl) {
            // 2. Traversée de la couche nuageuse : voile blanc teinté du ciel
            float k = (t - h) / fl;
            g.fill(0, 0, W, H, argb(1f, 1f - 0.45f * k * (1 - r), 1f - 0.45f * k * (1 - gg), 1f - 0.45f * k * (1 - b)));
            g.drawCenteredString(mc.font, "Traversée de la couche nuageuse…", W / 2, H / 2 - 4, argbI(0.8f, 0.25f, 0.28f, 0.35f));
        } else {
            // 3. Le ciel s'ouvre : nuées aux couleurs de l'atmosphère, trouées depuis le centre ; titre et altitude
            float k = (t - h - fl) / op, open = smooth(0f, 0.6f, k);
            float hole = R * (0.06f + 1.15f * open);
            float lum = 0.8f + 0.2f * (1 - k), fade = 1 - smooth(0.6f, 1f, k);
            BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            radial(bb, m, cx, cy, hole * 1.1f, Math.max(hole + 1, R * 1.2f), r * lum, gg * lum, b * lum, 0.8f * fade, 0.95f * fade, 96, t, 0.3f);
            draw(bb);
            HyperspaceTunnel.ensureClouds();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, HyperspaceTunnel.CLOUDS);
            bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            radialTex(bb, m, cx, cy, hole * 0.9f, R * 1.2f, W, Math.min(1, r * lum + 0.35f), Math.min(1, gg * lum + 0.35f), Math.min(1, b * lum + 0.35f), fade, t, k);
            draw(bb);
            float ta = smooth(0.05f, 0.25f, k) * (1 - smooth(0.8f, 1f, k));
            if (ta > 0.02f) {
                g.pose().pushPose();
                g.pose().translate(cx, H * 0.2f, 0);
                g.pose().scale(3f, 3f, 1);
                g.drawCenteredString(mc.font, Component.literal(name), 0, 0, argbI(ta, 1f, 1f, 1f));
                g.pose().popPose();
                String l1 = rethium ? "Zone Rethium · visibilité nulle · descente ralentie" : "Atmosphère traversée · descente vers la surface";
                g.drawCenteredString(mc.font, l1, (int) cx, (int) (H * 0.2f) + 30, argbI(ta, rethium ? 0.85f : 0.65f, rethium ? 0.55f : 0.9f, 1f));
                g.drawCenteredString(mc.font, "Altitude " + Math.round(25 - 22 * k) + " km", (int) cx, (int) (H * 0.2f) + 42, argbI(ta * 0.8f, 0.85f, 0.9f, 1f));
            }
        }
        // bandes de cinéma
        float bars = t < 0.8f ? smooth(0, 0.8f, t) : 1f - smooth(h + fl + op * 0.75f, h + fl + op, t);
        int bh = (int) (H * 0.1f * bars);
        if (bh > 0) { g.fill(0, 0, W, bh, 0xFF000000); g.fill(0, H - bh, W, H, 0xFF000000); }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void sounds(Minecraft mc, float t, float h) {
        var sm = mc.getSoundManager();
        if (soundStep == 0) { sm.play(SimpleSoundInstance.forUI(SoundEvents.ELYTRA_FLYING, 0.6f, 0.45f)); soundStep = 1; }
        if (soundStep == 1 && t > h * 0.5f) { sm.play(SimpleSoundInstance.forUI(SoundEvents.FIRECHARGE_USE, 0.5f, 0.6f)); soundStep = 2; }
        if (soundStep == 2 && t > h) { sm.play(SimpleSoundInstance.forUI(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 0.7f)); soundStep = 3; }
        if (soundStep == 3 && t > h + 1.2f) { sm.play(SimpleSoundInstance.forUI(SoundEvents.ELYTRA_FLYING, 0.4f, 1.0f)); soundStep = 4; }
    }

    /** Couronne de rayon intérieur r0 (bord irrégulier, qui ondule) à r1 ; alpha a0 au bord intérieur, a1 dehors. */
    private static void radial(BufferBuilder b, Matrix4f m, float cx, float cy, float r0, float r1, float r, float g, float bl, float a0, float a1, int segs, float t, float rough) {
        for (int i = 0; i < segs; i++) {
            float p0 = (float) (2 * Math.PI * i / segs), p1 = (float) (2 * Math.PI * (i + 1) / segs);
            float n0 = 1 + rough * (noise(p0 * 3 + t * 0.7f) - 0.5f), n1 = 1 + rough * (noise(p1 * 3 + t * 0.7f) - 0.5f);
            if (i == segs - 1) n1 = 1 + rough * (noise(t * 0.7f) - 0.5f);
            float ri0 = r0 * n0, ri1 = r0 * n1, soft = Math.max(8, r0 * 0.25f);
            // bord doux : de transparent à a0 sur « soft » pixels, puis a0 → a1 jusqu'au rayon extérieur
            quad(b, m, cx, cy, p0, p1, ri0 - soft * 0.5f, ri1 - soft * 0.5f, ri0 + soft, ri1 + soft, r, g, bl, 0f, a0);
            quad(b, m, cx, cy, p0, p1, ri0 + soft, ri1 + soft, r1, r1, r, g, bl, a0, a1);
        }
    }

    /** Couronne de nuées texturées : la texture s'étire vers l'extérieur à mesure que l'atmosphère s'ouvre. */
    private static void radialTex(BufferBuilder b, Matrix4f m, float cx, float cy, float r0, float r1, int W, float r, float g, float bl, float a, float t, float k) {
        int segs = 72, rings = 6;
        for (int i = 0; i < segs; i++) for (int j = 0; j < rings; j++) {
            float p0 = (float) (2 * Math.PI * i / segs), p1 = (float) (2 * Math.PI * (i + 1) / segs);
            float ra = r0 + (r1 - r0) * j / rings, rb = r0 + (r1 - r0) * (j + 1) / rings;
            float aa = a * (j == 0 ? 0f : 1f), ab = a;
            for (int q = 0; q < 4; q++) {
                float pp = q < 2 ? p0 : p1, rr = (q == 0 || q == 3) ? ra : rb, al = (q == 0 || q == 3) ? aa : ab;
                float x = cx + (float) Math.cos(pp) * rr, y = cy + (float) Math.sin(pp) * rr;
                // u : autour, v : vers l'extérieur (glisse avec l'ouverture)
                float u = pp / 6.283f * 3f, v = rr / W * 1.4f - k * 0.6f + t * 0.03f;
                b.addVertex(m, x, y, 0).setUv(u, v).setColor(r, g, bl, al);
            }
        }
    }

    private static void quad(BufferBuilder b, Matrix4f m, float cx, float cy, float p0, float p1, float ra0, float ra1, float rb0, float rb1, float r, float g, float bl, float ai, float ao) {
        float c0 = (float) Math.cos(p0), s0 = (float) Math.sin(p0), c1 = (float) Math.cos(p1), s1 = (float) Math.sin(p1);
        b.addVertex(m, cx + c0 * Math.max(0, ra0), cy + s0 * Math.max(0, ra0), 0).setColor(r, g, bl, ai);
        b.addVertex(m, cx + c0 * rb0, cy + s0 * rb0, 0).setColor(r, g, bl, ao);
        b.addVertex(m, cx + c1 * rb1, cy + s1 * rb1, 0).setColor(r, g, bl, ao);
        b.addVertex(m, cx + c1 * Math.max(0, ra1), cy + s1 * Math.max(0, ra1), 0).setColor(r, g, bl, ai);
    }

    private static void streak(BufferBuilder b, Matrix4f m, float cx, float cy, float a, float w, float r0, float r1, float r, float g, float bl, float al) {
        float ca = (float) Math.cos(a - w), sa = (float) Math.sin(a - w), cb = (float) Math.cos(a + w), sb = (float) Math.sin(a + w);
        // filet effilé : étroit côté centre, plus large et plus vif vers le bord
        float w0 = w * 0.25f;
        float c0a = (float) Math.cos(a - w0), s0a = (float) Math.sin(a - w0), c0b = (float) Math.cos(a + w0), s0b = (float) Math.sin(a + w0);
        float A = Math.max(0, Math.min(1, al));
        b.addVertex(m, cx + c0a * r0, cy + s0a * r0, 0).setColor(r, g, bl, 0f);
        b.addVertex(m, cx + ca * r1, cy + sa * r1, 0).setColor(r, g, bl, A);
        b.addVertex(m, cx + cb * r1, cy + sb * r1, 0).setColor(r, g, bl, A);
        b.addVertex(m, cx + c0b * r0, cy + s0b * r0, 0).setColor(r, g, bl, 0f);
    }

    private static void draw(BufferBuilder b) {
        MeshData d = b.build();
        if (d != null) BufferUploader.drawWithShader(d);
    }

    private static float noise(float x) {
        int i = (int) Math.floor(x);
        float f = x - i, u = f * f * (3 - 2 * f);
        return hash(i * 1.37f) * (1 - u) + hash((i + 1) * 1.37f) * u;
    }

    private static int argb(float a, float r, float g, float b) {
        return ((int) (Math.max(0, Math.min(1, a)) * 255) << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    private static int argbI(float a, float r, float g, float b) { return argb(Math.max(0.02f, a), r, g, b); }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static float hash(float x) { float v = (float) Math.sin(x * 12.9898f) * 43758.5453f; return v - (float) Math.floor(v); }
    private static float fract(float x) { return x - (float) Math.floor(x); }
}
