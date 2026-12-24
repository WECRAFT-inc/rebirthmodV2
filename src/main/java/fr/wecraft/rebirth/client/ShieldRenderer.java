package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.wecraft.rebirth.shield.ShieldPayload;
import fr.wecraft.rebirth.space.ClientHyperspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Bouclier du Meridian vu du client : ellipsoïde pavé d'alvéoles cyan (ShieldMesh), discrètes de face et
 * soulignées sur les bords (effet de Fresnel), qui s'allume alvéole par alvéole à la montée en charge. Chaque impact
 * fait flamber les alvéoles autour du point touché ; en hyperespace, les éclairs du tunnel viennent s'y briser.
 */
public final class ShieldRenderer {
    private ShieldRenderer() {}

    /** Nombre d'alvéoles : une trentaine de blocs de large chacune sur le Meridian. */
    private static final int CELLS = 1500;
    private static volatile List<ShieldMesh.Cell> mesh = List.of();
    private static Vec3 meshFor;
    private static String dim = "";
    private static float charge, strength, shownCharge;
    private static boolean overload;
    private static Vec3 center, radii;
    /** Impacts : x, y, z, instant (ms). */
    private static final List<double[]> hits = new ArrayList<>();
    private static boolean lastFlash;

    public static void update(ShieldPayload p) {
        dim = p.dimension();
        charge = p.charge();
        strength = p.strength();
        overload = p.overload();
        double[] q = p.box();
        center = q[3] < 1 ? null : new Vec3(q[0], q[1], q[2]);
        radii = new Vec3(q[3], q[4], q[5]);
        long now = System.currentTimeMillis();
        for (float[] h : p.hits()) hits.add(new double[]{h[0], h[1], h[2], now});
    }

    public static boolean up() { return charge > 0.05f; }
    public static String debug() {
        var mc = Minecraft.getInstance();
        return "dim=" + dim + " level=" + (mc.level == null ? "-" : mc.level.dimension().location()) + " centre=" + center + " rayons=" + radii + " alveoles=" + mesh.size() + " shown=" + shownCharge + " drawn=" + drawn;
    }
    private static int drawn;

    public static void onRender(RenderLevelStageEvent e) {
        // Sans pack de shaders : avant les écrans et les vitres, qui passent par-dessus sans le découper
        if (e.getStage() != (ClearTypes.shaderPack() ? RenderLevelStageEvent.Stage.AFTER_WEATHER : RenderLevelStageEvent.Stage.AFTER_ENTITIES)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().toString().equals(dim)) return;
        Vec3 c = center, r = radii;
        if (c == null) return;
        long now = System.currentTimeMillis();
        hits.removeIf(h -> now - h[3] > 1400);
        shownCharge += (charge - shownCharge) * 0.08f;
        if (Math.abs(charge - shownCharge) < 0.004f) shownCharge = charge;
        // Éclairs du tunnel d'hyperespace : ils frappent le bouclier par le haut
        float flash = ClientHyperspace.isActive() ? HyperspaceTunnel.lightning(ClientHyperspace.elapsed() / 1000f) : 0f;
        if (flash > 0.5f && !lastFlash && up()) {
            double a = Math.random() * Math.PI * 2, b = 0.3 + Math.random() * 0.9;
            hits.add(new double[]{c.x + r.x * Math.sin(b) * Math.cos(a), c.y + r.y * Math.cos(b), c.z + r.z * Math.sin(b) * Math.sin(a), now});
        }
        lastFlash = flash > 0.5f;
        if (shownCharge < 0.01f && hits.isEmpty()) return;
        if (!r.equals(meshFor)) {   // nouvelle forme : pavage recalculé à part (une demi-seconde), l'ancien reste en attendant
            meshFor = r;
            Thread th = new Thread(() -> { var m = ShieldMesh.build(r.x, r.y, r.z, CELLS, 25); if (r.equals(meshFor)) mesh = m; }, "rebirth-bouclier");
            th.setDaemon(true);
            th.start();
        }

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
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        float t = (now % 100000L) / 1000f;
        float flick = overload ? 0.5f + 0.5f * (float) Math.abs(Math.sin(t * 31)) : 1f;
        // au-delà du plan lointain, tout serait coupé (un trou ovale au loin) : on ramène ces points le long du regard
        double far = mc.gameRenderer.getDepthFar() * 0.92;
        double pxl = mc.getWindow().getHeight() / (2 * Math.tan(Math.toRadians(mc.options.fov().get() / 2.0)));   // pixels par bloc à 1 bloc
        double ox = cam.x - c.x, oy = cam.y - c.y, oz = cam.z - c.z;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int id = 0;
        for (ShieldMesh.Cell cell : mesh) {
            id++;
            double x = cell.c()[0], y = cell.c()[1], zz = cell.c()[2];
            double vx = x - ox, vy = y - oy, vz = zz - oz, vl = Math.sqrt(vx * vx + vy * vy + vz * vz) + 1e-6;
            double fres = 1 - Math.abs((cell.n()[0] * vx + cell.n()[1] * vy + cell.n()[2] * vz) / vl);
            // montée en charge : les alvéoles s'allument une à une, du bas vers le haut
            float up = (float) (0.5 - 0.5 * y / r.y), at = (hash(id * 7.13f) * 0.6f + (1 - up) * 0.4f) * 0.8f;
            float reveal = shownCharge >= 0.995f ? 1f : smooth(at - 0.04f, at + 0.08f, shownCharge);
            float just = shownCharge >= 0.995f ? 0 : reveal * (1 - smooth(at + 0.08f, at + 0.3f, shownCharge));   // éclat à l'allumage
            float wave = 0.5f + 0.5f * (float) Math.sin(x * 0.02 - t * 1.4 + y * 0.03);
            float hot = 0;
            for (double[] h : hits) {
                double age = (now - h[3]) / 1000.0, dx = c.x + x - h[0], dy = c.y + y - h[1], dz = c.z + zz - h[2];
                double d2 = dx * dx + dy * dy + dz * dz, rad = 22 + age * 60;
                hot += (float) (Math.exp(-d2 / (rad * rad)) * Math.max(0, 1 - age / 1.4) * 1.5);
            }
            float f2 = (float) (fres * fres);
            float a = shownCharge * reveal * flick * (0.26f + 0.6f * f2 + 0.1f * wave) + just * 0.35f + hot;
            if (a < 0.01f) continue;
            float wr = Math.min(1f, 0.28f + (hot + just) * 0.6f), wg = Math.min(1f, 0.84f + hot * 0.16f);
            double[] q = cell.corners();
            int n = q.length / 3;
            double half = 0;
            for (int k = 0; k < n; k++) half += Math.sqrt(sq(q[k * 3] - x) + sq(q[k * 3 + 1] - y) + sq(q[k * 3 + 2] - zz)) / n;
            // liseré d'épaisseur constante de près, jamais plus fin que 1,5 pixel de loin (sinon il scintille)
            double rim = Math.min(0.45, Math.max(0.035, 1.5 * Math.min(vl, far) / pxl / half * (vl > far ? vl / far : 1)));
            double in = 1 - 0.012 - rim, deep = Math.max(0.1, in - 0.34);
            float edge = Math.min(1f, a), glow = Math.min(1f, a * 0.34f), core = Math.min(1f, a * 0.05f + hot * 0.25f);
            for (int k = 0; k < n; k++) {
                int m = (k + 1) % n;
                double ax = q[k * 3] - x, ay = q[k * 3 + 1] - y, az = q[k * 3 + 2] - zz, bx = q[m * 3] - x, by = q[m * 3 + 1] - y, bz = q[m * 3 + 2] - zz;
                ring(b, mv, x, y, zz, ax, ay, az, bx, by, bz, 0.988, in, wr, wg, edge, edge, ox, oy, oz, far);
                ring(b, mv, x, y, zz, ax, ay, az, bx, by, bz, in, deep, wr, wg, glow, core, ox, oy, oz, far);
                if (core > 0.004f) ring(b, mv, x, y, zz, ax, ay, az, bx, by, bz, deep, 0, wr, wg, core, core, ox, oy, oz, far);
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

    private static double sq(double v) { return v * v; }

    /** Un côté d'alvéole entre deux rapports au centre (o vers l'extérieur, i vers l'intérieur). */
    private static void ring(BufferBuilder b, Matrix4f mv, double x, double y, double z, double ax, double ay, double az, double bx, double by, double bz,
                             double o, double i, float cr, float cg, float ao, float ai, double ox, double oy, double oz, double far) {
        vert(b, mv, x + ax * o, y + ay * o, z + az * o, cr, cg, ao, ox, oy, oz, far);
        vert(b, mv, x + bx * o, y + by * o, z + bz * o, cr, cg, ao, ox, oy, oz, far);
        vert(b, mv, x + bx * i, y + by * i, z + bz * i, cr, cg, ai, ox, oy, oz, far);
        vert(b, mv, x + ax * i, y + ay * i, z + az * i, cr, cg, ai, ox, oy, oz, far);
    }

    private static void vert(BufferBuilder b, Matrix4f mv, double x, double y, double z, float cr, float cg, float a, double ox, double oy, double oz, double far) {
        double dx = x - ox, dy = y - oy, dz = z - oz, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > far) { double k = far / d; x = ox + dx * k; y = oy + dy * k; z = oz + dz * k; }
        b.addVertex(mv, (float) x, (float) y, (float) z).setColor(cr, cg, 1f, a);
    }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    private static float hash(float x) { float v = (float) Math.sin(x) * 43758.5453f; return v - (float) Math.floor(v); }
}
