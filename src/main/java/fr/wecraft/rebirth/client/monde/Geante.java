package fr.wecraft.rebirth.client.monde;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.monde.gen.Bruit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * La géante d'Alpha : une planète à anneaux, immense, toujours au même endroit du ciel. Elle est peinte une fois, pixel par pixel : bandes
 * de nuages, tempêtes, ombre de l'anneau. Sa face sombre laisse voir le ciel : de jour elle pâlit, de nuit elle éclaire presque.
 */
public final class Geante {
    private Geante() {}
    private static final ResourceLocation TEX = RebirthMod.id("dynamique/geante_d_alpha");
    /** La même, déjà pesée par sa transparence : avec un pack de shaders, elle s'ajoute au ciel au lieu de le recouvrir. */
    private static final ResourceLocation LUE = RebirthMod.id("dynamic/geante_lueur");
    private static final int N = 384;
    private static boolean peinte;

    private static double[] mel(double[] a, double[] b, double t) { return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t}; }
    private static double pas(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    private static void peindre() {
        NativeImage im = new NativeImage(N, N, false), lu = new NativeImage(N, N, false); double R = N * 0.265, c = N / 2.0, cr = Math.cos(-0.42), sr = Math.sin(-0.42); double[] L = {-0.62, 0.50, 0.60};
        double[][] B = {{238, 224, 232}, {196, 176, 216}, {146, 152, 208}, {214, 190, 206}, {112, 128, 194}, {228, 208, 214}, {170, 160, 214}, {126, 116, 184}};
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            double x0 = (i + .5 - c) / R, y0 = (c - j - .5) / R, x = x0 * cr - y0 * sr, y = x0 * sr + y0 * cr, rr = x * x + y * y; double lx = L[0] * cr - L[1] * sr, ly = L[0] * sr + L[1] * cr, lz = L[2]; double[] col = {0, 0, 0}; double a = 0;
            if (rr < 1) {   // le globe
                double z = Math.sqrt(1 - rr), lat = y * .96 + z * .28, lon = Math.atan2(x, z), w = .07 * Bruit.fbm(lon * 2.2, lat * 9, .9, 4, 71) + .04 * Bruit.fbm(lon * 9, lat * 22, .8, 3, 72), t = (lat + 1 + w) * 7.2; int k = (int) Math.floor(t); double f = pas(.35, .75, t - k);
                col = mel(B[Math.floorMod(k * 3, 8)], B[Math.floorMod(k * 3 + 3, 8)], f); double ox = (lon - .38) / .30, oy = (lat + .30) / .10, o = ox * ox + oy * oy; if (o < 1.4) col = mel(new double[]{246, 226, 214}, col, pas(.15, 1.4, o + .3 * Bruit.fbm(ox * 2, oy * 2, .8, 3, 73)));
                double g = Bruit.fbm(lon * 14, lat * 40, .8, 2, 74) * 16; for (int q = 0; q < 3; q++) col[q] += g; double lum = Math.max(0, x * lx + y * ly + z * lz), om = 1; double ey = y - .10 * z + .02; om = 1 - .42 * pas(0, .035, ey) * pas(.17, .13, ey) * (1 - .6 * pas(.02, 0, Math.abs(ey - .075)));   // ombre de l'anneau
                lum = Math.pow(lum, .72) * om; double bord = Math.pow(1 - z, 2.4) * lum; for (int q = 0; q < 3; q++) col[q] = col[q] * Math.min(1, lum * 1.12) + new double[]{150, 190, 255}[q] * bord * .8; a = Math.min(1, lum * 1.5);
            } else { double h = Math.sqrt(rr) - 1; double v = Math.max(0, (x * lx + y * ly) / Math.sqrt(rr) * .7 + .45); if (h < .10) { a = Math.pow(1 - h / .10, 3) * .42 * v; col = new double[]{168, 200, 255}; } }
            // l'anneau, incliné : devant le globe en bas, derrière en haut
            double q = Math.hypot(x, y / .17); if (q > 1.28 && q < 2.02 && (y < 0 || rr > 1)) {
                double d = .5 + .5 * Bruit.fbm(q * 24, 0, .9, 3, 75) - .75 * pas(.03, 0, Math.abs(q - 1.70)) , e = pas(1.28, 1.36, q) * pas(2.02, 1.92, q) * Math.max(0, Math.min(1, d * 1.35)); double ombre = 1 - .8 * pas(.52, .20, Math.abs(Math.atan2(y / .17, x) - .55)); double[] ca = mel(new double[]{224, 210, 226}, new double[]{160, 172, 220}, pas(1.3, 1.95, q)); double k = e * .86; for (int u = 0; u < 3; u++) col[u] = ca[u] * ombre * k + col[u] * (1 - k) * (a > 0 ? 1 : 1); a = Math.max(a, k * .82) ; if (a > 0 && k > 0 && rr > 1) for (int u = 0; u < 3; u++) col[u] = ca[u] * ombre;
            }
            a = Math.max(0, Math.min(1, a)); im.setPixelRGBA(i, j, (int) (a * 255) << 24 | b(col[2]) << 16 | b(col[1]) << 8 | b(col[0])); lu.setPixelRGBA(i, j, 0xFF000000 | b(col[2] * a) << 16 | b(col[1] * a) << 8 | b(col[0] * a));
        }
        DynamicTexture t = new DynamicTexture(im); t.setFilter(true, false); Minecraft.getInstance().getTextureManager().register(TEX, t);
        DynamicTexture u = new DynamicTexture(lu); u.setFilter(true, false); Minecraft.getInstance().getTextureManager().register(LUE, u); peinte = true;
    }
    private static int b(double v) { return (int) Math.max(0, Math.min(255, v)); }

    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return; Minecraft mc = Minecraft.getInstance(); if (mc.level == null || !mc.level.dimension().location().equals(RebirthMod.id("alpha_centauri"))) return;
        double D = Math.max(64, Math.min(600, mc.gameRenderer.getDepthFar() * 0.45)); float jour = 1f - mc.level.getStarBrightness(e.getPartialTick().getGameTimeDeltaPartialTick(false)) * 2f;
        var pile = RenderSystem.getModelViewStack(); pile.pushMatrix(); pile.set(e.getModelViewMatrix()); RenderSystem.applyModelViewMatrix(); float a = RenderSystem.getShaderFogStart(), b = RenderSystem.getShaderFogEnd(); RenderSystem.setShaderFogStart(1.0e6f); RenderSystem.setShaderFogEnd(2.0e6f);
        if (!fr.wecraft.rebirth.client.ClearTypes.shaderPack()) voute(mc.renderBuffers().bufferSource(), (float) (D * 1.75), 1 - Math.max(0, Math.min(1, jour)));   // le pack Rebirth a son propre ciel
        dessiner(new PoseStack(), mc.renderBuffers().bufferSource(), D * 1.02, jour);
        pile.popMatrix(); RenderSystem.applyModelViewMatrix(); RenderSystem.setShaderFogStart(a); RenderSystem.setShaderFogEnd(b);
    }
    private static final int HAUT = 0x080C2C, BAS = 0x10244C;
    /** La nuit d'Alpha n'est jamais noire : une voûte bleue, plus claire au ras de l'horizon, violette du côté de la géante. */
    private static void voute(MultiBufferSource.BufferSource buf, float D, float nuit) {
        if (nuit < 0.02f) return; VertexConsumer v = buf.getBuffer(RenderType.lightning()); Matrix4f m = new PoseStack().last().pose(); int A = 32, E = 9;
        for (int i = 0; i < A; i++) for (int j = -3; j < E; j++) for (int k = 0; k < 4; k++) {
            float a = (i + (k == 1 || k == 2 ? 1 : 0)) * 6.2831855f / A, e = (j + (k >= 2 ? 1 : 0)) * 1.5707964f / E, h = Math.max(0, e / 1.5707964f), t = (float) Math.pow(1 - h, 2.6), g = Math.max(0, 0.71f * (float) Math.cos(a) + 0.56f * (float) Math.sin(a)) * (1 - h);
            int r = (int) (((HAUT >> 16 & 255) * (1 - t) + (BAS >> 16 & 255) * t + 26 * g) * nuit), w = (int) (((HAUT >> 8 & 255) * (1 - t) + (BAS >> 8 & 255) * t) * nuit), b = (int) (((HAUT & 255) * (1 - t) + (BAS & 255) * t + 22 * g) * nuit);
            v.addVertex(m, D * (float) (Math.cos(e) * Math.cos(a)), D * (float) Math.sin(e), D * (float) (Math.cos(e) * Math.sin(a))).setColor(r, w, b, 255);
        }
        buf.endBatch(RenderType.lightning());
    }
    /** La brume suit : bleu nuit au lieu du noir. */
    static void brume(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor e) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || !mc.level.dimension().location().equals(RebirthMod.id("alpha_centauri")) || mc.gameRenderer.getMainCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
        float n = Math.max(0, Math.min(1, mc.level.getStarBrightness((float) e.getPartialTick()) * 2f)); e.setRed(Math.max(e.getRed(), 0.055f * n)); e.setGreen(Math.max(e.getGreen(), 0.12f * n)); e.setBlue(Math.max(e.getBlue(), 0.25f * n));
    }
    /** D : distance du ciel ; jour : 0 la nuit, 1 en plein jour. */
    /** Cap et inclinaison pour la regarder. */
    public static float[] regard() { return new float[]{-52, -25}; }
    private static void dessiner(PoseStack ps, MultiBufferSource.BufferSource buf, double D, float jour) {
        if (!peinte) peindre();
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(-128)); ps.mulPose(Axis.XP.rotationDegrees(25)); ps.translate(0, 0, -D); float s = (float) (D * 0.62); Matrix4f m = ps.last().pose(); int c = 255, a = (int) (255 * (0.96f - 0.44f * Math.max(0, Math.min(1, jour))));
        boolean pack = fr.wecraft.rebirth.client.ClearTypes.shaderPack(); RenderType type = pack ? RenderType.eyes(LUE) : RenderType.entityTranslucent(TEX); if (pack) c = a * 2 / 5; VertexConsumer v = buf.getBuffer(type); float[][] q = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] p : q) v.addVertex(m, p[0] * s, p[1] * s, 0).setColor(c, c, c, pack ? 255 : a).setUv(p[2], p[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        buf.endBatch(type); ps.popPose();
    }
}
