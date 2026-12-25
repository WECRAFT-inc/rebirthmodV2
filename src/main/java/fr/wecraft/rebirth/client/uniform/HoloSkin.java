package fr.wecraft.rebirth.client.uniform;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Corps holographique de l'ordinateur de bord : le skin du joueur devient bleu et translucide, parcouru de rais de
 * lumière. Les rais suivent le corps entier (et non le dépliage du skin) : ils passent d'un membre à l'autre sans rupture.
 */
public final class HoloSkin {
    private HoloSkin() {}

    private static final Map<ResourceLocation, ResourceLocation> DONE = new HashMap<>();
    private static ResourceLocation rays;

    public static void clear() { DONE.clear(); rays = null; }

    public static boolean on(AbstractClientPlayer p) {
        ClientUniforms.Spec s = ClientUniforms.get(p.getUUID());
        return s != null && s.template().equals("ia_holo");
    }

    public static RenderType body(ResourceLocation tex) { return RenderType.entityTranslucentCull(tex); }

    /** Skin d'origine, le même en main propre (vue à la première personne). */
    public static PlayerSkin skin(PlayerSkin s) {
        return new PlayerSkin(texture(s.texture()), s.textureUrl(), null, null, s.model(), s.secure());
    }

    /** Version bleue d'une texture de skin déjà chargée ; l'originale tant qu'on n'est pas sur le fil de rendu. */
    public static ResourceLocation texture(ResourceLocation src) {
        ResourceLocation r = DONE.get(src);
        if (r != null || !RenderSystem.isOnRenderThread()) return r != null ? r : src;
        Minecraft mc = Minecraft.getInstance();
        mc.getTextureManager().getTexture(src).bind();
        int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH), h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (w < 32 || h < 32 || w > 4096) return src;
        NativeImage in = new NativeImage(w, h, false);
        in.downloadTexture(0, false);
        NativeImage out = new NativeImage(w, h, true);
        boolean any = false;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = in.getPixelRGBA(x, y), a = c >>> 24;
            if (a < 10) continue;
            any = true;
            float l = ((c & 255) * 0.30f + (c >> 8 & 255) * 0.59f + (c >> 16 & 255) * 0.11f) / 255f;
            l = (float) Math.pow(l, 0.75);
            // du bleu profond au cyan presque blanc ; les traits sombres (yeux, lisérés) restent lisibles
            int red = Math.round(14 + 150 * l * l), green = Math.round(58 + 178 * l), blue = Math.round(128 + 127 * l);
            int al = Math.round(120 + 70 * l);
            out.setPixelRGBA(x, y, al << 24 | blue << 16 | green << 8 | red);
        }
        in.close();
        if (!any) { out.close(); return src; }
        ResourceLocation id = RebirthMod.id("dynamic/holo/" + Integer.toHexString(src.hashCode()));
        mc.getTextureManager().register(id, new DynamicTexture(out));
        DONE.put(src, id);
        return id;
    }

    /** Lignes de balayage fines et rais plus larges, dessinés une fois (se répète dans les deux sens). */
    private static ResourceLocation rays() {
        if (rays != null) return rays;
        int W = 64, H = 256;
        NativeImage im = new NativeImage(W, H, true);
        java.util.Random r = new java.util.Random(5);
        float[] col = new float[W];
        for (int x = 0; x < W; x++) col[x] = 0.75f + 0.25f * (float) Math.sin(x * 2 * Math.PI / 32) * (float) Math.cos(x * 2 * Math.PI / 64);
        for (int y = 0; y < H; y++) {
            float v = y % 4 == 0 ? 0.20f : 0.03f;
            for (int[] b : new int[][]{{40, 13}, {92, 5}, {150, 20}, {214, 7}}) {   // rais : front net, traîne douce
                int d = b[0] - y;
                if (d >= 0 && d < b[1] * 2) v += (float) Math.pow(1 - d / (b[1] * 2f), 2) * (b[1] > 10 ? 0.62f : 0.40f);
                else if (d < 0 && d > -2) v += 0.35f;
            }
            for (int x = 0; x < W; x++) {
                float k = Math.min(1, v * col[x] * (0.94f + 0.06f * r.nextFloat()));
                im.setPixelRGBA(x, y, 255 << 24 | Math.round(255 * k) << 16 | Math.round(205 * k) << 8 | Math.round(90 * k));
            }
        }
        rays = RebirthMod.id("dynamic/holo/rays");
        Minecraft.getInstance().getTextureManager().register(rays, new DynamicTexture(im));
        return rays;
    }

    /** Passes lumineuses par-dessus le corps bleu : lueur du skin, puis deux jeux de rais à des vitesses différentes. */
    static void render(PoseStack pose, MultiBufferSource buf, PlayerModel<AbstractClientPlayer> m, AbstractClientPlayer p) {
        float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
        float flick = 0.92f + 0.08f * (float) Math.sin(t * 21) * (float) Math.sin(t * 5.3f);
        int glow = grey(0.34f * flick);
        m.renderToBuffer(pose, buf.getBuffer(RenderType.eyes(texture(p.getSkin().texture()))), 15728880, OverlayTexture.NO_OVERLAY, glow);
        Matrix4f inv = new Matrix4f(pose.last().pose()).invert();
        m.renderToBuffer(pose, new Rays(buf.getBuffer(RenderType.eyes(rays())), inv, 0.55f, 0.42f, -t * 0.16f), 15728880, OverlayTexture.NO_OVERLAY, grey(flick));
        m.renderToBuffer(pose, new Rays(buf.getBuffer(RenderType.eyes(rays())), inv, 1.1f, 0.27f, t * 0.09f), 15728880, OverlayTexture.NO_OVERLAY, grey(0.45f * flick));
    }

    /** L'uniforme de l'ordinateur de bord, en hologramme lui aussi : bleu translucide, circuits vifs et mêmes rais que le corps. */
    static void uniform(PoseStack pose, MultiBufferSource buf, PlayerModel<AbstractClientPlayer> m) {
        fr.wecraft.rebirth.client.giant.GiantMesh u = UniformGear.mesh("ia_bord"); if (u == null) return;
        Matrix4f inv = new Matrix4f(pose.last().pose()).invert(); float t = (System.currentTimeMillis() % 3_600_000L) / 1000f, flick = 0.9f + 0.1f * (float) Math.sin(t * 21) * (float) Math.sin(t * 5.3f);
        VertexConsumer body = buf.getBuffer(RenderType.entityTranslucentCull(texture(u.texture())));
        for (int g = 0; g < 8; g++) part(pose, body, SuitGear.limb(m, g), u, g, 0xFFFFFF);
        VertexConsumer glow = buf.getBuffer(RenderType.eyes(texture(u.texture())));
        for (int g = 0; g < 8; g++) part(pose, glow, SuitGear.limb(m, g), u, g, grey(0.30f * flick));
        VertexConsumer r = new Rays(buf.getBuffer(RenderType.eyes(rays())), inv, 0.55f, 0.42f, -t * 0.16f);
        for (int g = 0; g < 8; g++) part(pose, r, SuitGear.limb(m, g), u, g, grey(0.85f * flick));
    }
    /** Un seul bras (première personne). */
    static void limb(PoseStack pose, MultiBufferSource buf, net.minecraft.client.model.geom.ModelPart arm, fr.wecraft.rebirth.client.giant.GiantMesh u, int g) {
        part(pose, buf.getBuffer(RenderType.entityTranslucentCull(texture(u.texture()))), arm, u, g, 0xFFFFFF);
        part(pose, buf.getBuffer(RenderType.eyes(texture(u.texture()))), arm, u, g, grey(0.35f));
    }
    private static void part(PoseStack pose, VertexConsumer vc, net.minecraft.client.model.geom.ModelPart p, fr.wecraft.rebirth.client.giant.GiantMesh u, int g, int tint) {
        if (!p.visible) return;
        pose.pushPose(); p.translateAndRotate(pose); pose.scale(1 / 16f, 1 / 16f, 1 / 16f); pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180)); u.raw(pose.last(), vc, g, tint); pose.popPose();
    }

    private static int grey(float k) { int v = Math.round(255 * Math.max(0, Math.min(1, k))); return 0xFF000000 | v << 16 | v << 8 | v; }

    /** Remplace le dépliage du skin par la position sur le corps : hauteur pour le défilement, tour du corps pour la largeur. */
    /**
     * Un maillage quelconque en hologramme : corps bleu translucide, lueur, puis les mêmes rais que le corps de l'ordinateur de bord.
     * pose place le groupe demandé dans le repère courant.
     */
    public static void mesh(PoseStack ps, MultiBufferSource buf, fr.wecraft.rebirth.client.giant.GiantMesh u, java.util.function.BiConsumer<PoseStack, Integer> pose) {
        Matrix4f inv = new Matrix4f(ps.last().pose()).invert(); float t = (System.currentTimeMillis() % 3_600_000L) / 1000f, flick = 0.9f + 0.1f * (float) Math.sin(t * 21) * (float) Math.sin(t * 5.3f);
        VertexConsumer[] c = {new Bleu(buf.getBuffer(RenderType.entityTranslucentCull(u.texture())), 1f), null, null};
        for (int k = 0; k < 3; k++) {
            if (k == 1) c[1] = new Bleu(buf.getBuffer(RenderType.eyes(u.texture())), 0.34f * flick); else if (k == 2) c[2] = new Rays(buf.getBuffer(RenderType.eyes(rays())), inv, 0.05f, 0.036f, -t * 0.16f);
            for (int g = 0; g < u.groups(); g++) { ps.pushPose(); pose.accept(ps, g); u.raw(ps.last(), c[k], g, k == 2 ? grey(0.75f * flick) : 0xFFFFFF); ps.popPose(); }
        }
    }
    /** Ramène la couleur de chaque sommet au bleu de l'hologramme : du bleu profond au cyan presque blanc, selon sa clarté. */
    private record Bleu(VertexConsumer to, float k) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { float l = (float) Math.pow((r * 0.30f + g * 0.59f + b * 0.11f) / 255f, 0.7); to.setColor(Math.round((18 + 170 * l * l) * k), Math.round((70 + 180 * l) * k), Math.round((150 + 105 * l) * k), k < 1 ? 255 : Math.round(118 + 84 * l)); return this; }
        @Override public VertexConsumer setUv(float u, float w) { to.setUv(u, w); return this; }
        @Override public VertexConsumer setUv1(int u, int w) { to.setUv1(u, w); return this; }
        @Override public VertexConsumer setUv2(int u, int w) { to.setUv2(u, w); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(x, y, z); return this; }
    }
    private static final class Rays implements VertexConsumer {
        private final VertexConsumer to;
        private final Matrix4f inv;
        private final float ku, kv, shift;
        private final Vector3f v = new Vector3f();

        Rays(VertexConsumer to, Matrix4f inv, float ku, float kv, float shift) { this.to = to; this.inv = inv; this.ku = ku; this.kv = kv; this.shift = shift; }

        @Override public VertexConsumer addVertex(float x, float y, float z) { v.set(x, y, z); inv.transformPosition(v); to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { to.setColor(r, g, b, a); return this; }
        @Override public VertexConsumer setUv(float u, float w) { to.setUv((v.x + v.z) * ku, v.y * kv + shift); return this; }
        @Override public VertexConsumer setUv1(int u, int w) { to.setUv1(u, w); return this; }
        @Override public VertexConsumer setUv2(int u, int w) { to.setUv2(u, w); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(x, y, z); return this; }
    }
}
