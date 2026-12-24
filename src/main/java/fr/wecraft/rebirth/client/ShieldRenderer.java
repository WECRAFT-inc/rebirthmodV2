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
 * Bouclier du Meridian vu du client : ellipsoïde pavé d'alvéoles cyan (ShieldMesh). Établi, il se devine à peine, pour ne
 * pas gâcher la vue. Il se montre à l'allumage (une onde part du milieu du vaisseau et court vers la proue et la poupe,
 * l'ensemble flamboie puis s'estompe en quelques secondes) et à l'extinction (il réapparaît, clignote et ses alvéoles se
 * referment une à une, des extrémités vers le milieu). Chaque impact fait flamber les alvéoles autour du point touché ; en
 * hyperespace, les éclairs du tunnel viennent s'y briser.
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
    /** Allumage ou extinction en cours, instant où il a fini de monter, et visibilité (0 : établi et discret, 1 : flamboyant). */
    private static boolean falling;
    private static float shine;
    private static long last;

    public static void update(ShieldPayload p) {
        if (dim.isEmpty()) { shownCharge = charge = p.charge(); shine = 0; }   // on arrive en jeu : bouclier déjà établi, pas d'allumage
        dim = p.dimension();
        falling = p.charge() < charge || p.charge() <= 0.001f;
        if (falling && charge > 0.9f || !falling && charge < 0.05f && p.charge() > 0.001f) shine = Math.max(shine, 0.6f);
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
        return "dim=" + dim + " level=" + (mc.level == null ? "-" : mc.level.dimension().location()) + " centre=" + center + " rayons=" + radii + " alveoles=" + mesh.size() + " shown=" + shownCharge + " eclat=" + shine + " drawn=" + drawn;
    }
    private static int drawn;
    /** Auto-test : instantané de l'allumage (charge affichée et éclat imposés). */
    public static void testShow(float shown, float glow, boolean off) { shownCharge = shown; shine = glow; falling = off; }

    public static void onRender(RenderLevelStageEvent e) {
        // Sans pack de shaders : avant les écrans et les vitres, qui passent par-dessus sans le découper. Avec un pack : sur
        // l'image finie, comme le trou de ver, qui se dessine donc toujours avant lui et ne peut pas le courber.
        boolean pack = ClearTypes.shaderPack();
        if (e.getStage() != (pack ? RenderLevelStageEvent.Stage.AFTER_LEVEL : RenderLevelStageEvent.Stage.AFTER_ENTITIES)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().toString().equals(dim)) return;
        Vec3 c = center, r = radii;
        if (c == null) return;
        long now = System.currentTimeMillis();
        hits.removeIf(h -> now - h[3] > 1400);
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        // l'image suit la charge à son rythme : 4,5 s pour s'établir, 2,6 s pour s'éteindre
        shownCharge = shownCharge < charge ? Math.min(charge, shownCharge + dt / 4.5f) : Math.max(charge, shownCharge - dt / 2.6f);
        boolean steady = charge >= 0.995f && shownCharge >= 0.995f;
        shine += steady ? -shine * Math.min(1, dt / 1.7f) : (1 - shine) * Math.min(1, dt * 5);
        if (steady && shine < 0.004f) shine = 0;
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
        if (pack) {
            mc.getMainRenderTarget().bindWrite(false);
            RenderSystem.getModelViewStack().pushMatrix().mul(e.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
        }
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
        int id = 0, long_ = r.x > r.z ? 0 : 2;   // grand axe du vaisseau
        if (falling && shownCharge > 0.02f) flick *= 0.55f + 0.45f * (Math.sin(t * 23) * Math.sin(t * 7.7) > -0.15 ? 1 : 0);   // il vacille avant de lâcher
        for (ShieldMesh.Cell cell : mesh) {
            id++;
            double x = cell.c()[0], y = cell.c()[1], zz = cell.c()[2];
            double vx = x - ox, vy = y - oy, vz = zz - oz, vl = Math.sqrt(vx * vx + vy * vy + vz * vz) + 1e-6;
            double fres = 1 - Math.abs((cell.n()[0] * vx + cell.n()[1] * vy + cell.n()[2] * vz) / vl);
            // l'onde part du milieu et court vers les deux bouts ; à l'extinction elle fait le chemin inverse
            float along = (float) Math.min(1, Math.abs(long_ == 0 ? x / r.x : zz / r.z)), at = (along * 0.82f + hash(id * 7.13f) * 0.18f) * 0.86f;
            float reveal = shownCharge >= 0.995f ? 1f : smooth(at - 0.02f, at + 0.07f, shownCharge);
            float front = shownCharge >= 0.995f ? 0 : reveal * (1 - smooth(at + 0.07f, at + 0.24f, shownCharge));   // éclat du front de l'onde
            float shrink = falling && reveal < 1 ? 1 - reveal : 0;                                                  // l'alvéole se referme
            if (reveal < 0.004f && hits.isEmpty()) continue;
            // rare reflet qui longe la coque : de quoi savoir qu'il est là
            float glint = (float) Math.exp(-sq(((long_ == 0 ? x / r.x : zz / r.z) + y / r.y * 0.25 - (t % 14f) / 14f * 3.4 + 1.7) * 7));
            float hot = 0;
            for (double[] h : hits) {
                double age = (now - h[3]) / 1000.0, dx = c.x + x - h[0], dy = c.y + y - h[1], dz = c.z + zz - h[2];
                double d2 = dx * dx + dy * dy + dz * dz, rad = 22 + age * 60;
                hot += (float) (Math.exp(-d2 / (rad * rad)) * Math.max(0, 1 - age / 1.4) * 1.5);
            }
            float f2 = (float) (fres * fres);
            float loud = 0.30f + 0.62f * f2, calm = 0.018f + 0.075f * f2 * f2 + 0.055f * glint;
            float a = reveal * flick * (calm + (loud - calm) * shine) + front * 0.75f + hot;
            if (a < 0.006f) continue;
            float wr = Math.min(1f, 0.28f + (hot + front) * 0.6f), wg = Math.min(1f, 0.84f + (hot + front) * 0.16f);
            double[] q = cell.corners();
            double sc = 1 - 0.85 * shrink * shrink;
            int n = q.length / 3;
            double half = 0;
            for (int k = 0; k < n; k++) half += Math.sqrt(sq(q[k * 3] - x) + sq(q[k * 3 + 1] - y) + sq(q[k * 3 + 2] - zz)) / n;
            // liseré d'épaisseur constante de près, jamais plus fin que 1,5 pixel de loin (sinon il scintille)
            double rim = Math.min(0.45, Math.max(0.035, 1.5 * Math.min(vl, far) / pxl / half * (vl > far ? vl / far : 1)));
            double in = 1 - 0.012 - rim, deep = Math.max(0.1, in - 0.34);
            float edge = Math.min(1f, a), glow = Math.min(1f, a * (0.12f + 0.22f * Math.min(1, shine + hot + front))), core = Math.min(1f, a * 0.05f * shine + hot * 0.25f + front * 0.12f);
            for (int k = 0; k < n; k++) {
                int m = (k + 1) % n;
                double ax = (q[k * 3] - x) * sc, ay = (q[k * 3 + 1] - y) * sc, az = (q[k * 3 + 2] - zz) * sc, bx = (q[m * 3] - x) * sc, by = (q[m * 3 + 1] - y) * sc, bz = (q[m * 3 + 2] - zz) * sc;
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
        if (pack) { RenderSystem.getModelViewStack().popMatrix(); RenderSystem.applyModelViewMatrix(); }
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
