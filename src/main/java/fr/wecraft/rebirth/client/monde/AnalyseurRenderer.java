package fr.wecraft.rebirth.client.monde;

import java.util.List;
import java.util.Locale;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.GiantRenderer;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.monde.Analyseur;
import fr.wecraft.rebirth.monde.Mondes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;

/** Analyseur de terrain : la machine, puis ce que dit son écran : la coupe du sol pendant le forage, l'air, enfin le verdict. */
public class AnalyseurRenderer extends GiantRenderer<Analyseur> {
    private static final int LW = 192, LH = 98, CY = 0xFF62E6F2, TX = 0xFFD6E4E9, MU = 0xFF8FA8B0, AMB = 0xFFFFB648, VE = 0xFF6FE3A8;
    public AnalyseurRenderer(BlockEntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(Analyseur be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        super.render(be, pt, ps, buf, light, overlay); if (be.getLevel() == null) return;
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); if (cam.distanceToSqr(be.getBlockPos().getCenter()) > 400) return;
        ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot())); ps.scale(1 / 16f, 1 / 16f, 1 / 16f); ps.translate(0, 13.6f, -3.4f); ps.mulPose(Axis.XP.rotationDegrees(-44)); ps.translate(-9.6f, 10.6f, 1.40f); ps.scale(0.1f, -0.1f, 0.1f);
        Mondes.Monde m = Mondes.de(be.getLevel()); Font f = Minecraft.getInstance().font; float t = be.getLevel().getGameTime() + pt;
        rect(ps, buf, 0, 0, LW, LH, 0xFF050D13, 0); rect(ps, buf, 0, 0, LW, 13, 0xFF0C2530, 1); mot(ps, buf, f, "RELEVÉ DE TERRAIN", 6, 3, CY, true); if (m != null) mot(ps, buf, f, m.planete, LW - 6 - f.width(Gfx.ui(m.planete)), 3, TX, false);
        if (m == null) { mot(ps, buf, f, "Posez-moi sur un monde.", 6, 26, MU, false); ps.popPose(); return; }
        if (!be.fini()) enCours(be, ps, buf, f, t); else verdict(be, m, ps, buf, f, t);
        ps.popPose();
    }

    /** La coupe du sol défile à gauche ; à droite la profondeur, puis les gaz un à un. */
    private static void enCours(Analyseur be, PoseStack ps, MultiBufferSource buf, Font f, float t) {
        double fond = be.fond(); int[] c = {0xFF6B5A3E, 0xFF8A6B45, 0xFF4E4A52, 0xFF7A4A38, 0xFF3C4A55, 0xFF5E5470, 0xFF86785A}; float h = LH - 24;
        for (int i = 0; i < 24; i++) { float y = 18 + i * h / 24; long g = be.getBlockPos().asLong() * 31 + i / 2; int k = (int) Math.floorMod(g * 7 + i * 5L, c.length); boolean vu = i < fond; rect(ps, buf, 8, y, 40, h / 24 - 0.4f, vu ? c[k] : 0xFF0D1A22, 1); if (vu && Math.floorMod(g * 13, 5) == 0) rect(ps, buf, 12 + Math.floorMod(g * 3, 24), y + 0.6f, 5, 1.6f, AMB, 2); }
        float yt = 18 + (float) (fond / 24) * h; rect(ps, buf, 5, yt - 0.7f, 46, 1.4f, CY, 3);
        if (be.avance() < Analyseur.FORAGE) { mot(ps, buf, f, "Forage", 60, 20, MU, false); gros(ps, buf, f, String.format(Locale.FRANCE, "%.1f m", fond), 60, 32, 2.2f, 0xFFFFFFFF); mot(ps, buf, f, "Air : en attente", 60, 60, MU, false); }
        else { mot(ps, buf, f, "Sol lu. L'air :", 60, 20, MU, false); String a = be.air(); int n = Math.min(a.length(), (int) ((be.avance() - Analyseur.FORAGE + t % 1) / 380f * a.length()) + 1); int y = 33; for (var q : f.split(Gfx.ui(a.substring(0, n)), LW - 68)) { ligne(ps, buf, f, q, 60, y, TX); y += 10; } }
        float k = be.avance() / (float) Analyseur.DUREE; rect(ps, buf, 60, LH - 13, LW - 68, 3, 0xFF16303B, 1); rect(ps, buf, 60, LH - 13, (LW - 68) * k, 3, CY, 2); mot(ps, buf, f, Math.max(1, (Analyseur.DUREE - be.avance()) / 20) + " s", 60, LH - 25, MU, false);
    }
    /** Trois pages qui tournent : le prix à payer, ce que le sol donne ou refuse, l'air. */
    private static void verdict(Analyseur be, Mondes.Monde m, PoseStack ps, MultiBufferSource buf, Font f, float t) {
        for (int i = 0; i < 5; i++) rect(ps, buf, 6 + i * 13, 18, 11, 4, i < m.note ? m.note >= 3 ? VE : AMB : 0xFF1B3340, 1); mot(ps, buf, f, "habitabilité " + m.note + " sur 5", 74, 16, MU, false);
        int p = (int) (t / 130) % 3, y = 29;
        if (p == 0) { mot(ps, buf, f, "S'y installer", 6, y, CY, true); para(ps, buf, f, m.habitable, y + 12, LH - 10, TX); }
        else if (p == 1) { mot(ps, buf, f, "Abonde", 6, y, VE, true); y = para(ps, buf, f, m.abonde, y + 10, y + 32, TX) + 2; mot(ps, buf, f, "Manque", 6, y, AMB, true); para(ps, buf, f, m.manque, y + 10, LH - 7, TX); }
        else { mot(ps, buf, f, "Air", 6, y, CY, true); y = para(ps, buf, f, be.air(), y + 10, y + 32, TX) + 2; mot(ps, buf, f, "Ce qui tue", 6, y, 0xFFFF7A6B, true); para(ps, buf, f, m.danger, y + 10, LH - 7, TX); }
        for (int i = 0; i < 3; i++) rect(ps, buf, LW / 2f - 12 + i * 9, LH - 5, 6, 1.6f, i == p ? CY : 0xFF1B3340, 1);
    }
/** Écrit aussi grand que la place le permet, entre deux hauteurs. */
    private static int para(PoseStack ps, MultiBufferSource buf, Font f, String s, int y, int bas, int c) {
        float k = 1.5f; var l = f.split(Gfx.ui(s), (int) ((LW - 12) / k)); while (k > 0.7f && l.size() * 10 * k > bas - y) { k -= 0.08f; l = f.split(Gfx.ui(s), (int) ((LW - 12) / k)); }
        ps.pushPose(); ps.translate(6, y, 0); ps.scale(k, k, 1); for (int i = 0; i < l.size(); i++) ligne(ps, buf, f, l.get(i), 0, i * 10, c); ps.popPose(); return y + Math.round(l.size() * 10 * k);
    }
    private static void mot(PoseStack ps, MultiBufferSource buf, Font f, String s, float x, float y, int c, boolean gras) { Component q = gras ? Gfx.bold(s) : Gfx.ui(s); ligne(ps, buf, f, q.getVisualOrderText(), x, y, c); }
    private static void gros(PoseStack ps, MultiBufferSource buf, Font f, String s, float x, float y, float k, int c) { ps.pushPose(); ps.translate(x, y, 0); ps.scale(k, k, 1); mot(ps, buf, f, s, 0, 0, c, true); ps.popPose(); }
    private static void ligne(PoseStack ps, MultiBufferSource buf, Font f, net.minecraft.util.FormattedCharSequence s, float x, float y, int c) { ps.pushPose(); ps.translate(0, 0, 0.7f); f.drawInBatch(s, x, y, c, false, ps.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT); ps.popPose(); }
    private static void rect(PoseStack ps, MultiBufferSource buf, float x, float y, float w, float h, int c, int plan) {
        VertexConsumer v = buf.getBuffer(RenderType.textBackground()); Matrix4f m = ps.last().pose(); float z = 0.12f + plan * 0.12f; int l = LightTexture.FULL_BRIGHT;
        v.addVertex(m, x, y + h, z).setColor(c).setLight(l); v.addVertex(m, x + w, y + h, z).setColor(c).setLight(l); v.addVertex(m, x + w, y, z).setColor(c).setLight(l); v.addVertex(m, x, y, z).setColor(c).setLight(l);
    }
}
