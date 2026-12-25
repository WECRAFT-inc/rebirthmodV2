package fr.wecraft.rebirth.client.giant;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.giant.Cadran;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Machine à écran vivant : le modèle, puis ce que sa vitre affiche (titre, grand chiffre, ligne, niveaux en crans obliques). */
public class CadranRenderer<T extends GiantCoreBlockEntity> extends GiantRenderer<T> {
    private static final int TX = 0xFFD6E4E9, MU = 0xFF8FA8B0, FOND = 0xFF050D13, CREUX = 0xFF14262F;
    public CadranRenderer(BlockEntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(T be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        super.render(be, pt, ps, buf, light, overlay); if (be.getLevel() == null || !(be instanceof Cadran cd)) return;
        if (Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(be.getBlockPos().getCenter()) > 576) return;
        float[] v = cd.vitre(); Cadran.Lecture l = cd.lecture(); Font f = Minecraft.getInstance().font; float W = v[3] * 10, H = v[4] * 10, t = be.getLevel().getGameTime() + pt; int c = l.couleur();
        ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot())); ps.scale(1 / 16f, 1 / 16f, 1 / 16f); ps.translate(v[0] - v[3] / 2, v[1] + v[4], v[2]); ps.scale(0.1f, -0.1f, 0.1f);
        rect(ps, buf, 0, 0, W, H, FOND, 0); rect(ps, buf, 0, 0, W, 15, Gfx.mix(c, FOND, 0.78f), 1); rect(ps, buf, 0, 15, W, 0.8f, Gfx.mix(c, FOND, 0.3f), 2); mot(ps, buf, f, l.titre(), 7, 4, 1, c, true);
        rect(ps, buf, W - 12, 5, 5, 5, Gfx.mix(c, FOND, 0.45f + 0.45f * (float) Math.sin(t * 0.12f)), 2);
        int n = l.niveaux().length; float bas = H - 7 - n * 13, y = 22;
        if (!l.gros().isEmpty()) { float k = Math.min(3.4f, (W - 14) / Math.max(1, f.width(Gfx.bold(l.gros())))); mot(ps, buf, f, l.gros(), 7, y, k, 0xFFFFFFFF, true); y += 9 * k + 4; }
        float k = 1.15f; var lg = f.split(Gfx.ui(l.ligne()), (int) ((W - 14) / k)); while (k > 0.7f && y + lg.size() * 10 * k > bas - 2) { k -= 0.08f; lg = f.split(Gfx.ui(l.ligne()), (int) ((W - 14) / k)); }
        ps.pushPose(); ps.translate(7, y, 0); ps.scale(k, k, 1); for (int i = 0; i < lg.size(); i++) ligne(ps, buf, f, lg.get(i), 0, i * 10, TX); ps.popPose();
        int nom = 0; for (String s : l.noms()) nom = Math.max(nom, f.width(Gfx.ui(s))); float x0 = 7 + (nom == 0 ? 0 : nom + 5), bw = W - 7 - x0; int crans = Math.max(8, Math.round(bw / 9));
        for (int i = 0; i < n; i++) {
            float yy = bas + i * 13 + 2, cw = (bw - (crans - 1) * 1.6f) / crans; mot(ps, buf, f, l.noms()[i], 7, yy, 1, MU, false);
            for (int j = 0; j < crans; j++) { double p = Math.max(0, Math.min(1, l.niveaux()[i] * crans - j)); float X = x0 + j * (cw + 1.6f); biais(ps, buf, X, yy, cw, 8, CREUX, 1); if (p > 0.05) biais(ps, buf, X, yy, cw, 8, Gfx.mix(CREUX, l.couleurs()[i], (float) p), 2); }
        }
        ps.popPose();
    }

    private static void mot(PoseStack ps, MultiBufferSource buf, Font f, String s, float x, float y, float k, int c, boolean gras) { if (s.isEmpty()) return; ps.pushPose(); ps.translate(x, y, 0); ps.scale(k, k, 1); Component q = gras ? Gfx.bold(s) : Gfx.ui(s); ligne(ps, buf, f, q.getVisualOrderText(), 0, 0, c); ps.popPose(); }
    private static void ligne(PoseStack ps, MultiBufferSource buf, Font f, FormattedCharSequence s, float x, float y, int c) { ps.pushPose(); ps.translate(0, 0, 0.7f); f.drawInBatch(s, x, y, c, false, ps.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT); ps.popPose(); }
    private static void rect(PoseStack ps, MultiBufferSource buf, float x, float y, float w, float h, int c, int plan) { quad(ps, buf, x, y, w, h, 0, c, plan); }
    private static void biais(PoseStack ps, MultiBufferSource buf, float x, float y, float w, float h, int c, int plan) { quad(ps, buf, x, y, w, h, Math.min(2.2f, w * 0.3f), c, plan); }
    private static void quad(PoseStack ps, MultiBufferSource buf, float x, float y, float w, float h, float b, int c, int plan) {
        VertexConsumer v = buf.getBuffer(RenderType.textBackground()); Matrix4f m = ps.last().pose(); float z = 0.12f + plan * 0.12f; int l = LightTexture.FULL_BRIGHT;
        v.addVertex(m, x, y + h, z).setColor(c).setLight(l); v.addVertex(m, x + w - b, y + h, z).setColor(c).setLight(l); v.addVertex(m, x + w, y, z).setColor(c).setLight(l); v.addVertex(m, x + b, y, z).setColor(c).setLight(l);
    }
}
