package fr.wecraft.rebirth.client.sign;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.ui.Ui;
import fr.wecraft.rebirth.sign.SignData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Dessin d'un panneau dans son plan : x vers la droite (0..W), y vers le haut (0..H), face visible vers +z. Fond et
 * liseré de la couleur choisie, pictogramme et flèche (textures/gui/sign_icons.png), deux lignes de texte en Barlow.
 */
public final class SignPainter {
    private SignPainter() {}

    public static final ResourceLocation ICONS = RebirthMod.id("textures/gui/sign_icons.png");
    /** Un point blanc plein de l'atlas (centre de la croix médicale) : sert aux aplats de couleur. */
    private static final float WU = (2 * 64 + 32) / 256f, WV = 32 / 256f;

    public static float height(SignData d) {
        return switch (d.kind) {
            case MEMORIAL -> 0.72f;
            case NOM -> 0.3f;
            default -> 0.46f;
        };
    }

    public static void draw(PoseStack pose, MultiBufferSource buffers, SignData d, float W, float H, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.text(ICONS));
        Matrix4f m = pose.last().pose();
        boolean memo = d.kind == SignData.Kind.MEMORIAL;
        float e = memo ? 0.035f : 0.02f;
        // liseré, puis fond
        rect(vc, m, 0, 0, W, H, 0f, d.edge(), light);
        rect(vc, m, e, e, W - e, H - e, 0.001f, d.bg(), light);
        if (memo) rect(vc, m, 2 * e, 2 * e, W - 2 * e, H - 2 * e, 0.0015f, mix(d.bg(), d.edge(), 0.18f), light);
        float pad = H * 0.12f, x0 = pad, x1 = W - pad;
        // flèche à gauche ou à droite, pictogramme à gauche
        float s = H - 2 * pad;
        if (!memo && d.arrow == 1) { icon(vc, m, 1, x0, pad, s, 180, d.fg(), light); x0 += s + pad * 0.7f; }
        if (!memo && d.arrow >= 2) { icon(vc, m, 1, x1 - s, pad, s, d.arrow == 2 ? 0 : d.arrow == 3 ? 90 : -90, d.fg(), light); x1 -= s + pad * 0.7f; }
        if (!memo && d.icon > 0) {
            float is = d.kind == SignData.Kind.NOM ? s * 0.9f : s;
            icon(vc, m, d.icon - 1, x0, (H - is) / 2, is, 0, d.fg(), light);
            x0 += is + pad * 0.8f;
        }
        Font font = Minecraft.getInstance().font;
        float tw = x1 - x0;
        if (memo) {
            if (d.icon > 0) icon(vc, m, d.icon - 1, W / 2 - H * 0.09f, H - pad - H * 0.18f, H * 0.18f, 0, d.fg(), light);
            text(pose, buffers, font, "À LA MÉMOIRE DE", Ui.LABEL, W / 2, H * 0.62f, W * 0.8f, H * 0.07f, d.edge(), light, true);
            text(pose, buffers, font, d.title, Ui.TITLE, W / 2, H * 0.44f, W * 0.86f, H * 0.14f, d.fg(), light, true);
            text(pose, buffers, font, d.sub, Ui.SEMI, W / 2, H * 0.2f, W * 0.86f, H * 0.08f, d.fg(), light, true);
            return;
        }
        boolean two = !d.sub.isEmpty();
        float th = two ? H * 0.3f : H * 0.4f;
        text(pose, buffers, font, d.title, Ui.TITLE, x0, two ? H * 0.58f : H * 0.5f, tw, th, d.fg(), light, false);
        if (two) text(pose, buffers, font, d.sub, Ui.SEMI, x0, H * 0.25f, tw, H * 0.18f, mix(d.fg(), d.bg(), 0.25f), light, false);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static void rect(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float z, int c, int light) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        vc.addVertex(m, x0, y0, z).setColor(r, g, b, 255).setUv(WU, WV).setLight(light);
        vc.addVertex(m, x1, y0, z).setColor(r, g, b, 255).setUv(WU, WV).setLight(light);
        vc.addVertex(m, x1, y1, z).setColor(r, g, b, 255).setUv(WU, WV).setLight(light);
        vc.addVertex(m, x0, y1, z).setColor(r, g, b, 255).setUv(WU, WV).setLight(light);
    }

    /** Case i de l'atlas, carrée (côté s), coin bas-gauche en (x, y), tournée de rot degrés autour de son centre. */
    private static void icon(VertexConsumer vc, Matrix4f m0, int i, float x, float y, float s, float rot, int c, int light) {
        Matrix4f m = new Matrix4f(m0).translate(x + s / 2, y + s / 2, 0.003f).rotate(Axis.ZP.rotationDegrees(rot));
        float u0 = (i % 4) / 4f, v0 = (i / 4) / 4f, u1 = u0 + 0.25f, v1 = v0 + 0.25f, h = s / 2;
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        vc.addVertex(m, -h, -h, 0).setColor(r, g, b, 255).setUv(u0, v1).setLight(light);
        vc.addVertex(m, h, -h, 0).setColor(r, g, b, 255).setUv(u1, v1).setLight(light);
        vc.addVertex(m, h, h, 0).setColor(r, g, b, 255).setUv(u1, v0).setLight(light);
        vc.addVertex(m, -h, h, 0).setColor(r, g, b, 255).setUv(u0, v0).setLight(light);
    }

    /** Une ligne de texte, centrée verticalement sur cy, hauteur de lettre ≤ h, largeur ≤ maxW (réduite au besoin). */
    private static void text(PoseStack pose, MultiBufferSource buffers, Font font, String s, ResourceLocation f, float x, float cy, float maxW, float h,
                             int color, int light, boolean centered) {
        if (s == null || s.isEmpty()) return;
        Component c = Ui.c(s, f);
        float w = font.width(c);
        float k = Math.min(h / 8f, maxW / Math.max(1, w));
        pose.pushPose();
        pose.translate(centered ? x - w * k / 2 : x, cy + 4 * k, 0.004f);
        pose.scale(k, -k, k);
        font.drawInBatch(c, 0, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }
}
