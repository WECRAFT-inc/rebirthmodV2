package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.shield.ShieldPayload;
import fr.wecraft.rebirth.space.ClientHyperspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Bouclier du Meridian vu du client : ellipsoïde en alvéoles hexagonales cyan, presque invisible de face et
 * soulignée sur les bords (effet de Fresnel), qui s'allume alvéole par alvéole à la montée en charge. Chaque impact
 * fait flamber les alvéoles autour du point touché ; en hyperespace, les éclairs du tunnel viennent s'y briser.
 */
public final class ShieldRenderer {
    private ShieldRenderer() {}

    private static final ResourceLocation HEX = RebirthMod.id("dynamic/shield_hex");
    private static boolean texReady;
    private static String dim = "";
    private static float charge, strength, shownCharge;
    private static boolean overload;
    private static AABB box;
    /** Impacts : x, y, z, instant (ms). */
    private static final List<double[]> hits = new ArrayList<>();
    private static boolean lastFlash;

    public static void update(ShieldPayload p) {
        dim = p.dimension();
        charge = p.charge();
        strength = p.strength();
        overload = p.overload();
        double[] q = p.box();
        box = q[3] - q[0] < 1 ? null : new AABB(q[0], q[1], q[2], q[3], q[4], q[5]);
        long now = System.currentTimeMillis();
        for (float[] h : p.hits()) hits.add(new double[]{h[0], h[1], h[2], now});
    }

    public static boolean up() { return charge > 0.05f; }
    public static String debug() {
        var mc = Minecraft.getInstance();
        return "dim=" + dim + " level=" + (mc.level == null ? "-" : mc.level.dimension().location()) + " box=" + box + " shown=" + shownCharge + " drawn=" + drawn;
    }
    private static int drawn;

    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().toString().equals(dim)) return;
        AABB z = box;
        if (z == null) return;
        long now = System.currentTimeMillis();
        hits.removeIf(h -> now - h[3] > 1400);
        shownCharge += (charge - shownCharge) * 0.08f;
        if (Math.abs(charge - shownCharge) < 0.004f) shownCharge = charge;
        Vec3 c = z.getCenter();
        Vec3 r = new Vec3(z.getXsize() * 0.72 + 6, z.getYsize() * 0.72 + 6, z.getZsize() * 0.72 + 6);
        // Éclairs du tunnel d'hyperespace : ils frappent le bouclier par le haut
        float flash = ClientHyperspace.isActive() ? HyperspaceTunnel.lightning(ClientHyperspace.elapsed() / 1000f) : 0f;
        if (flash > 0.5f && !lastFlash && up()) {
            double a = Math.random() * Math.PI * 2, b = 0.3 + Math.random() * 0.9;
            hits.add(new double[]{c.x + r.x * Math.sin(b) * Math.cos(a), c.y + r.y * Math.cos(b), c.z + r.z * Math.sin(b) * Math.sin(a), now});
        }
        lastFlash = flash > 0.5f;
        if (shownCharge < 0.01f && hits.isEmpty()) return;
        ensureTexture();

        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(c.x - cam.x, c.y - cam.y, c.z - cam.z);
        Matrix4f mv = ps.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, HEX);
        mc.getTextureManager().getTexture(HEX).bind();
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);

        float t = (now % 100000L) / 1000f;
        float flick = overload ? 0.5f + 0.5f * (float) Math.abs(Math.sin(t * 31)) : 1f;
        int LAT = 28, LON = 56;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < LAT; i++) for (int j = 0; j < LON; j++) {
            for (int k = 0; k < 4; k++) {
                int ii = i + (k == 1 || k == 2 ? 1 : 0), jj = j + (k >= 2 ? 1 : 0);
                double th = Math.PI * ii / LAT, ph = 2 * Math.PI * jj / LON;
                double ux = Math.sin(th) * Math.cos(ph), uy = Math.cos(th), uz = Math.sin(th) * Math.sin(ph);
                double x = ux * r.x, y = uy * r.y, zz = uz * r.z;
                // normale de l'ellipsoïde et direction de vue → Fresnel
                double nx = ux / r.x, ny = uy / r.y, nz = uz / r.z, nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
                double vx = c.x + x - cam.x, vy = c.y + y - cam.y, vz = c.z + zz - cam.z, vl = Math.sqrt(vx * vx + vy * vy + vz * vz) + 1e-6;
                double fres = 1 - Math.abs((nx * vx + ny * vy + nz * vz) / (nl * vl));
                // montée en charge : les alvéoles s'allument une à une, du bas vers le haut
                float cell = hash((float) Math.floor(ph / (2 * Math.PI) * 14) * 7.1f + (float) Math.floor(th / Math.PI * 9) * 3.3f);
                // seuils entre 0 et 0,85 : à pleine charge, toutes les alvéoles sont allumées
                float at = (cell * 0.8f + (float) (th / Math.PI) * 0.2f) * 0.75f;
                float reveal = shownCharge >= 0.995f ? 1f : smooth(at - 0.05f, at + 0.1f, shownCharge);
                float wave = 0.5f + 0.5f * (float) Math.sin(th * 7 - t * 1.6);
                float a = shownCharge * reveal * flick * (0.1f + 0.7f * (float) Math.pow(fres, 2.2) + 0.08f * wave * wave);
                float hot = 0;
                for (double[] h : hits) {
                    double age = (now - h[3]) / 1000.0, dx = c.x + x - h[0], dy = c.y + y - h[1], dz = c.z + zz - h[2];
                    double d2 = dx * dx + dy * dy + dz * dz, rad = 6 + age * 22;
                    hot += (float) (Math.exp(-d2 / (rad * rad)) * Math.max(0, 1 - age / 1.4) * 1.6);
                }
                a += hot;
                float wr = Math.min(1f, 0.3f + hot * 0.7f), wg = Math.min(1f, 0.85f + hot * 0.15f);
                b.addVertex(mv, (float) x, (float) y, (float) zz).setUv((float) (jj * 6.0 / LON), (float) (ii * 3.0 / LAT))
                        .setColor(wr, wg, 1f, Math.min(1f, a));
            }
        }
        MeshData data = b.build();
        if (data != null) { BufferUploader.drawWithShader(data); drawn++; }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        ps.popPose();
    }

    /** Alvéoles hexagonales (tuile raccordable 128×128) : bords lumineux, intérieur très léger. */
    private static void ensureTexture() {
        if (texReady) return;
        texReady = true;
        int n = 128;
        NativeImage img = new NativeImage(n, n, false);
        // Deux réseaux décalés (astuce classique) ; période 32 × 64 px, hexagones très légèrement étirés pour raccorder
        double rx = n / 4.0, ry = n / 2.0, sq = Math.sqrt(3);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double px = x + 0.5, py = (y + 0.5) * (rx * sq / ry);
            double ryy = rx * sq;
            double ax = mod(px, rx) - rx / 2, ay = mod(py, ryy) - ryy / 2;
            double bx = mod(px - rx / 2, rx) - rx / 2, by = mod(py - ryy / 2, ryy) - ryy / 2;
            double gx, gy;
            if (ax * ax + ay * ay < bx * bx + by * by) { gx = ax; gy = ay; } else { gx = bx; gy = by; }
            gx = Math.abs(gx); gy = Math.abs(gy);
            double d = Math.max(gx * 0.5 + gy * sq / 2, gx);      // distance hexagonale (bord à rx/2)
            double edge = Math.abs(d - rx / 2 * 0.98);
            float line = (float) Math.max(0, 1 - edge / 2.4), glow = (float) Math.max(0, 1 - edge / 10) * 0.45f;
            int a = (int) (255 * Math.min(1, 0.1f + line + glow));
            img.setPixelRGBA(x, y, (a << 24) | 0xFFFFFF);
        }
        DynamicTexture tex = new DynamicTexture(img);
        tex.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(HEX, tex);
    }

    private static double mod(double a, double m) { return a - m * Math.floor(a / m); }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static float hash(float x) { float v = (float) Math.sin(x) * 43758.5453f; return v - (float) Math.floor(v); }
}
