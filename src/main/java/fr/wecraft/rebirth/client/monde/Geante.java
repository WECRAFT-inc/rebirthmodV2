package fr.wecraft.rebirth.client.monde;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.CubePeint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * La géante d'Alpha : une planète cubique à anneau carré, immense, toujours au même endroit du ciel. Elle est peinte une fois : bandes
 * de nuages, tempête, ombre de l'anneau. De jour elle pâlit, de nuit elle éclaire presque.
 */
public final class Geante {
    private Geante() {}
    private static final ResourceLocation TEX = RebirthMod.id("dynamique/geante_d_alpha");
    /** La même, déjà pesée par sa transparence : avec un pack de shaders, elle s'ajoute au ciel au lieu de le recouvrir. */
    private static final ResourceLocation LUE = RebirthMod.id("dynamic/geante_lueur");
    private static final int N = 512;
    private static boolean peinte;

    /** Un cube, comme toutes les planètes : bandes de nuages autour des flancs, tempête, anneau carré. Peint une fois. */
    private static void peindre() {
        NativeImage im = new NativeImage(N, N, false), lu = new NativeImage(N, N, false); int C = 40; int[] px = new int[N * N]; int[][] peau = CubePeint.geante(C);
        CubePeint.peindre(px, N, N * 0.193, CubePeint.pose(-36, 22, -12), new double[]{-0.42, 0.46, 0.78}, C, (f, u, v) -> peau[f][v * C + u], 0xA8C8FF, 0.14, CubePeint::anneauGeante, 1.32, 1.86, 2);
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            int c = px[j * N + i], a = c >>> 24, r = c >> 16 & 255, v = c >> 8 & 255, b = c & 255;
            im.setPixelRGBA(i, j, a << 24 | b << 16 | v << 8 | r); lu.setPixelRGBA(i, j, 0xFF000000 | b * a / 255 << 16 | v * a / 255 << 8 | r * a / 255);
        }
        DynamicTexture t = new DynamicTexture(im); t.setFilter(true, false); Minecraft.getInstance().getTextureManager().register(TEX, t);
        DynamicTexture u = new DynamicTexture(lu); u.setFilter(true, false); Minecraft.getInstance().getTextureManager().register(LUE, u); peinte = true;
    }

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
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(-128)); ps.mulPose(Axis.XP.rotationDegrees(25)); ps.translate(0, 0, -D); float s = (float) (D * 0.86); Matrix4f m = ps.last().pose(); int c = 255, a = (int) (255 * (0.96f - 0.44f * Math.max(0, Math.min(1, jour))));
        boolean pack = fr.wecraft.rebirth.client.ClearTypes.shaderPack(); RenderType type = pack ? RenderType.eyes(LUE) : RenderType.entityTranslucent(TEX); if (pack) c = a * 2 / 5; VertexConsumer v = buf.getBuffer(type); float[][] q = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] p : q) v.addVertex(m, p[0] * s, p[1] * s, 0).setColor(c, c, c, pack ? 255 : a).setUv(p[2], p[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        buf.endBatch(type); ps.popPose();
    }
}
