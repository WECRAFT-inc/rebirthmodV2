package fr.wecraft.rebirth.client.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.screen.ScreenBlock;
import fr.wecraft.rebirth.screen.ScreenBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Affiche le contenu d'un écran (ou d'un grand écran fusionné) sur sa face avant.
 * Avec MCEF : la console Meridian en lecture seule, réglée depuis le site ou par un relais.
 * Sans MCEF : un affichage texte de secours (identifiant, mode, ou le texte lui-même).
 */
public class ScreenRenderer implements BlockEntityRenderer<ScreenBlockEntity> {
    private static final int PX_PER_BLOCK = 256, MAX_PX = 2048;
    private static final double MAX_DIST = 64;
    private final Font font;

    public ScreenRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(ScreenBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.isController()) return;
        if (be.kind() == ScreenBlock.Kind.TRANSPARENT) pane(be, pose, buffers, light);
        if (be.id().isEmpty()) return;
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (cam.distanceToSqr(be.renderBox().getCenter()) > MAX_DIST * MAX_DIST) return;

        ScreenBlock.Kind kind = be.kind();
        int w = be.width(), h = be.height();
        double margin = kind == ScreenBlock.Kind.TRANSPARENT ? 0.0 : 1.0 / 16;
        float x0 = (float) (-0.5 + margin), y0 = (float) (-0.5 + margin), x1 = (float) (w - 0.5 - margin), y1 = (float) (h - 0.5 - margin);
        float z = (float) (kind.thickness() - 0.5 + 0.004);

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot()));
        Matrix4f m = pose.last().pose();

        boolean drawn = fr.wecraft.rebirth.client.ClientJump.left() > 0;
        if (drawn) jumpCall(kind, pose, buffers, x0, y0, x1, y1, z);
        String url = ClientScreens.displayUrl();
        if (!drawn && !url.isEmpty() && ClientScreens.browserReady()) {
            int pw = (int) Math.min(MAX_PX, (x1 - x0) * PX_PER_BLOCK), ph = (int) Math.min(MAX_PX, (y1 - y0) * PX_PER_BLOCK);
            double k = Math.min(1.0, Math.min((double) MAX_PX / pw, (double) MAX_PX / ph));
            ResourceLocation tex = McefSupport.screenTexture(be.id(), url + "&screen=" + be.id(), kind == ScreenBlock.Kind.TRANSPARENT, (int) (pw * k), (int) (ph * k));
            if (tex != null) {
                VertexConsumer vc = buffers.getBuffer(kind == ScreenBlock.Kind.TRANSPARENT ? fr.wecraft.rebirth.client.ClearTypes.screen(tex) : RenderType.text(tex));
                int full = LightTexture.FULL_BRIGHT;
                vc.addVertex(m, x0, y0, z).setColor(255, 255, 255, 255).setUv(0, 1).setLight(full);
                vc.addVertex(m, x1, y0, z).setColor(255, 255, 255, 255).setUv(1, 1).setLight(full);
                vc.addVertex(m, x1, y1, z).setColor(255, 255, 255, 255).setUv(1, 0).setLight(full);
                vc.addVertex(m, x0, y1, z).setColor(255, 255, 255, 255).setUv(0, 0).setLight(full);
                drawn = true;
            }
        }
        if (!drawn) fallback(be, kind, pose, buffers, x0, y0, x1, y1, z);
        pose.popPose();
    }

    /** Vitre d'un écran transparent : un voile teinté sans épaisseur dans la profondeur, pour voir le bouclier et le ciel au travers. */
    private static void pane(ScreenBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light) {
        var sp = Minecraft.getInstance().getTextureAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).apply(fr.wecraft.rebirth.RebirthMod.id("block/transparent_screen"));
        VertexConsumer vc = buffers.getBuffer(fr.wecraft.rebirth.client.ClearTypes.glass(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS));
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot()));
        var e = pose.last();
        float x1 = be.width() - 0.5f, y1 = be.height() - 0.5f, z = (float) (ScreenBlock.Kind.TRANSPARENT.thickness() - 0.5);
        float[][] q = {{-0.5f, -0.5f, 0, 1}, {x1, -0.5f, 1, 1}, {x1, y1, 1, 0}, {-0.5f, y1, 0, 0}};
        for (float[] v : q) vc.addVertex(e, v[0], v[1], z).setColor(-1).setUv(sp.getU(v[2]), sp.getV(v[3])).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(e, 0, 0, 1);
        pose.popPose();
    }

    /** Départ annoncé : tous les écrans passent au rappel, avec le compte à rebours. */
    private void jumpCall(ScreenBlock.Kind kind, PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z) {
        int full = LightTexture.FULL_BRIGHT, left = fr.wecraft.rebirth.client.ClientJump.left();
        boolean pulse = System.currentTimeMillis() / 500 % 2 == 0;
        VertexConsumer bg = buffers.getBuffer(RenderType.textBackground());
        Matrix4f m = pose.last().pose();
        int a = kind == ScreenBlock.Kind.TRANSPARENT ? 170 : 255;
        float wb = x1 - x0, hb = y1 - y0, band = Math.min(hb * 0.06f, 0.12f);
        float[][] q = {{x0, y0, x1, y1, 0}, {x0, y0, x1, y0 + band, 1}, {x0, y1 - band, x1, y1, 1}};
        for (float[] r : q) {
            int red = r[4] == 0 ? 38 : pulse ? 230 : 120, gr = r[4] == 0 ? 8 : pulse ? 60 : 24, bl = r[4] == 0 ? 10 : 40;
            float zz = z + r[4] * 0.001f;
            bg.addVertex(m, r[0], r[1], zz).setColor(red, gr, bl, a).setLight(full); bg.addVertex(m, r[2], r[1], zz).setColor(red, gr, bl, a).setLight(full);
            bg.addVertex(m, r[2], r[3], zz).setColor(red, gr, bl, a).setLight(full); bg.addVertex(m, r[0], r[3], zz).setColor(red, gr, bl, a).setLight(full);
        }
        String[] text = {"SAUT IMMINENT", "Veuillez regagner le vaisseau", String.format("%d:%02d", left / 60, left % 60)};
        float[] size = {2f, 1f, 3.2f}, at = {0, 21, 36};
        int[] col = {0xFFFFFFFF, 0xFFFFD9CF, left <= 60 ? 0xFFFF6A5A : 0xFFFFC04A};
        float s = Math.min(wb * 0.86f / (font.width(text[1]) + 4), hb * 0.8f / 62f), top = (y0 + y1) / 2 + 31 * s;
        pose.pushPose();
        pose.translate((x0 + x1) / 2, top, z + 0.004f);
        pose.scale(s, -s, s);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.translate(-font.width(text[i]) * size[i] / 2, at[i], 0);
            pose.scale(size[i], size[i], 1);
            font.drawInBatch(text[i], 0, 0, col[i], false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, full);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Affichage de secours : fond sombre (sauf écran transparent) et quelques lignes de texte. */
    private void fallback(ScreenBlockEntity be, ScreenBlock.Kind kind, PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z) {
        int full = LightTexture.FULL_BRIGHT;
        if (kind != ScreenBlock.Kind.TRANSPARENT) {
            VertexConsumer bg = buffers.getBuffer(RenderType.textBackground());
            Matrix4f m = pose.last().pose();
            int a = 255, r = 4, g = 12, b = 18;
            bg.addVertex(m, x0, y0, z).setColor(r, g, b, a).setLight(full);
            bg.addVertex(m, x1, y0, z).setColor(r, g, b, a).setLight(full);
            bg.addVertex(m, x1, y1, z).setColor(r, g, b, a).setLight(full);
            bg.addVertex(m, x0, y1, z).setColor(r, g, b, a).setLight(full);
        }
        // Texte : 1 pixel de police = 1/80 de bloc, mis à l'échelle de la hauteur disponible.
        float wb = x1 - x0, hb = y1 - y0;
        float s = Math.min(hb, wb) / 80f;
        
        String ov = be.effectiveOverride();
        String title, body;
        int bodyColor = 0xA8C6CC;
        JsonObject o = null;
        try {
            if (!ov.isEmpty()) o = JsonParser.parseString(ov).getAsJsonObject();
        } catch (Exception ignored) {
        }
        if (o != null && "text".equals(str(o, "mode"))) {
            title = null;
            body = str(o, "text");
            s *= Math.max(1f, Math.min(1.6f, Math.min(be.width(), be.height() * 2) * 0.4f)); // texte imposé : en grand
            bodyColor = 0x62E6F2;
        } else {
            title = "MERIDIAN";
            String why = ClientScreens.displayUrl().isEmpty() ? Component.translatable("screen.rebirth.display.offline").getString()
                    : !ClientScreens.mcefPresent() ? Component.translatable("screen.rebirth.display.no_mcef").getString()
                    : Component.translatable("screen.rebirth.display.loading").getString();
            body = be.id() + "\n" + (o != null ? Component.translatable("screen.rebirth.display.page", str(o, "page")).getString() + "\n" : "") + why;
        }
        int cols = (int) (wb / s) - 8;
        pose.pushPose();
        pose.translate(x0, y1, z + 0.002f);
        pose.scale(s, -s, s);
        float yy = 6;
        if (title != null) {
            pose.pushPose();
            pose.translate(6, yy, 0);
            pose.scale(1.6f, 1.6f, 1f);
            font.drawInBatch(title, 0, 0, 0x62E6F2, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, full);
            pose.popPose();
            yy += 18;
        }
        for (String para : body.split("\n")) {
            for (FormattedCharSequence line : font.split(Component.literal(para), Math.max(20, cols))) {
                if (yy > hb / s - 9) break;
                font.drawInBatch(line, 6, yy, bodyColor, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, full);
                yy += 10;
            }
        }
        pose.popPose();
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    @Override
    public boolean shouldRenderOffScreen(ScreenBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return (int) MAX_DIST;
    }

    @Override
    public AABB getRenderBoundingBox(ScreenBlockEntity be) {
        return be.renderBox();
    }
}
