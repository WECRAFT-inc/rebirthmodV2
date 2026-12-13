package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.bridge.HoloTableBlock;
import fr.wecraft.rebirth.bridge.HoloTableBlockEntity;
import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Projection holographique du système en cours au-dessus de la table : étoile, orbites, planètes (à leur place réelle sur
 * l'orbite) et le Meridian. Échelle logarithmique pour que Mercure et Neptune tiennent ensemble sur 1,4 bloc de rayon.
 */
public class HoloTableRenderer implements BlockEntityRenderer<HoloTableBlockEntity> {
    private static final float R = 1.35f;

    public HoloTableRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override public boolean shouldRenderOffScreen(HoloTableBlockEntity be) { return true; }
    @Override public AABB getRenderBoundingBox(HoloTableBlockEntity be) { return be.renderBox(); }

    @Override
    public void render(HoloTableBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        PlanetsPayload data = ClientPlanets.current;
        if (data == null || be.getLevel() == null) return;
        int zoom = be.getBlockState().hasProperty(HoloTableBlock.ZOOM) ? be.getBlockState().getValue(HoloTableBlock.ZOOM) : 0;
        double t = fr.wecraft.rebirth.nav.NavClock.at(be.getLevel().getGameTime() + pt), tr = (be.getLevel().getGameTime() + pt) / 20.0;
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        ps.pushPose();
        ps.translate(0.5, 1.25, 0.5);
        Matrix4f m = ps.last().pose();
        float flicker = 0.85f + 0.15f * (float) Math.sin(tr * 7.3) * (float) Math.sin(tr * 2.1);

        // Centre : l'étoile (centre des orbites) ; échelle selon le zoom
        double cx = 0, cy = 100, cz = 0, rmax = 1;
        boolean found = false;
        for (PlanetsPayload.Visual p : data.planets()) {
            if (p.orbit() != null && !found) { cx = p.orbit()[0]; cy = p.orbit()[1]; cz = p.orbit()[2]; found = true; }
        }
        Vec3 ship = ClientShipPose.ready() ? ClientShipPose.ship(pt) : null;
        java.util.List<Double> radii = new java.util.ArrayList<>();
        for (PlanetsPayload.Visual p : data.planets()) {
            double[] q = p.at(t);
            radii.add(Math.hypot(q[0] - cx, q[2] - cz));
        }
        radii.sort(Double::compare);
        if (!radii.isEmpty()) rmax = radii.get(radii.size() - 1);
        if (ship != null) rmax = Math.max(rmax, Math.hypot(ship.x - cx, ship.z - cz));
        if (zoom == 1 && radii.size() > 1) rmax = radii.get(Math.max(0, radii.size() / 2 - 1)) * 1.15;
        if (zoom == 2 && ship != null) { cx = ship.x; cz = ship.z; double near = Double.MAX_VALUE; for (PlanetsPayload.Visual p : data.planets()) { double[] q = p.at(t); near = Math.min(near, Math.hypot(q[0] - cx, q[2] - cz)); } rmax = Math.max(500, near * 1.6); }
        double r0 = rmax / 120;
        final double fcx = cx, fcz = cz, frmax = rmax;
        java.util.function.DoubleUnaryOperator scale = d -> R * Math.log1p(d / r0) / Math.log1p(frmax / r0);

        // Socle lumineux et anneau de balayage
        ring(vc, m, 0, -0.02f, 0, R + 0.06f, 0.012f, 0.2f, 0.8f, 0.9f, 0.55f * flicker);
        float sweep = (float) ((tr * 0.6) % 1.0);
        ring(vc, m, 0, -0.02f, 0, R * sweep, 0.01f, 0.3f, 0.9f, 1f, 0.35f * (1 - sweep));
        // Étoile (vue d'ensemble seulement)
        if (zoom < 2 && found) cube(vc, m, 0, 0.0f, 0, 0.07f, 1f, 0.85f, 0.45f, 0.95f);
        // Orbites
        if (zoom < 2) for (PlanetsPayload.Visual p : data.planets()) {
            if (p.orbit() == null) continue;
            double rr = scale.applyAsDouble(p.orbit()[3]);
            if (rr > R * 1.02) continue;
            ring(vc, m, 0, 0, 0, (float) rr, 0.004f, 0.35f, 0.85f, 1f, 0.28f);
        }
        // Planètes
        for (PlanetsPayload.Visual p : data.planets()) {
            double[] q = p.at(t);
            double dx = q[0] - fcx, dz = q[2] - fcz, d = Math.hypot(dx, dz);
            double sd = scale.applyAsDouble(d);
            if (sd > R * 1.02) continue;
            float px = (float) (d < 1e-6 ? 0 : dx / d * sd), pz = (float) (d < 1e-6 ? 0 : dz / d * sd);
            float size = (float) Math.max(0.025, Math.min(0.07, 0.018 * Math.log10(10 + p.size())));
            int a = p.atmosphere();
            float rr = ((a >> 16) & 255) / 255f, gg = ((a >> 8) & 255) / 255f, bb = (a & 255) / 255f;
            float bob = (float) Math.sin(tr * 1.3 + p.id().hashCode()) * 0.01f;
            cube(vc, m, px, 0.02f + bob, pz, size, rr, gg, bb, 0.9f * flicker);
            if (p.rethium()) ring(vc, m, px, 0.02f + bob, pz, size * 1.8f, 0.004f, 0.75f, 0.45f, 1f, 0.6f);
            if (p.ring()) ring(vc, m, px, 0.02f + bob, pz, size * 2.2f, 0.006f, rr, gg, bb, 0.5f);
        }
        // Le Meridian : flèche cyan dans le sens de la marche, et colonne pour le repérer
        if (ship != null) {
            double dx = ship.x - fcx, dz = ship.z - fcz, d = Math.hypot(dx, dz), sd = scale.applyAsDouble(d);
            float sx = (float) (d < 1e-6 ? 0 : dx / d * sd), sz = (float) (d < 1e-6 ? 0 : dz / d * sd);
            Vec3 h = fr.wecraft.rebirth.nav.ShipFrame.heading(ClientShipPose.forward(), ClientShipPose.yaw(pt));
            double hl = Math.max(1e-9, Math.hypot(h.x, h.z));
            float hx = (float) (h.x / hl), hz = (float) (h.z / hl);
            float L = 0.09f, Wd = 0.045f, y = 0.05f;
            float tipx = sx + hx * L, tipz = sz + hz * L, bx = sx - hx * L * 0.6f, bz = sz - hz * L * 0.6f;
            float rx = -hz * Wd, rz = hx * Wd;
            tri(vc, m, tipx, y, tipz, bx + rx, y, bz + rz, bx - rx, y, bz - rz, 0.4f, 1f, 1f, 1f);
            tri(vc, m, tipx, y, tipz, bx - rx, y, bz - rz, bx + rx, y, bz + rz, 0.4f, 1f, 1f, 1f);
            column(vc, m, sx, sz, -0.02f, 0.05f, 0.4f, 1f, 1f, 0.5f);
        }
        ps.popPose();
    }

    private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
        vc.addVertex(m, x, y, z).setColor(r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float[] p, float r, float g, float b, float a) {
        for (int i = 0; i < 4; i++) v(vc, m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], r, g, b, a);
        for (int i = 3; i >= 0; i--) v(vc, m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], r, g, b, a);
    }

    private static void tri(VertexConsumer vc, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float r, float g, float b, float a) {
        quad(vc, m, new float[] {x1, y1, z1, x2, y2, z2, x3, y3, z3, x3, y3, z3}, r, g, b, a);
    }

    /** Anneau horizontal (bande plate de demi-largeur w). */
    private static void ring(VertexConsumer vc, Matrix4f m, float cx, float y, float cz, float rad, float w, float r, float g, float b, float a) {
        if (rad <= 0.001f) return;
        int n = Math.max(24, (int) (rad * 80));
        for (int i = 0; i < n; i++) {
            double a0 = 2 * Math.PI * i / n, a1 = 2 * Math.PI * (i + 1) / n;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            quad(vc, m, new float[] {cx + c0 * (rad - w), y, cz + s0 * (rad - w), cx + c0 * (rad + w), y, cz + s0 * (rad + w),
                    cx + c1 * (rad + w), y, cz + s1 * (rad + w), cx + c1 * (rad - w), y, cz + s1 * (rad - w)}, r, g, b, a);
        }
    }

    private static void cube(VertexConsumer vc, Matrix4f m, float x, float y, float z, float s, float r, float g, float b, float a) {
        float x0 = x - s, x1 = x + s, y0 = y - s, y1 = y + s, z0 = z - s, z1 = z + s;
        quad(vc, m, new float[] {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1}, r, g, b, a);
        quad(vc, m, new float[] {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, r * .6f, g * .6f, b * .6f, a);
        quad(vc, m, new float[] {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0}, r * .8f, g * .8f, b * .8f, a);
        quad(vc, m, new float[] {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, r * .8f, g * .8f, b * .8f, a);
        quad(vc, m, new float[] {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, r * .7f, g * .7f, b * .7f, a);
        quad(vc, m, new float[] {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0}, r * .7f, g * .7f, b * .7f, a);
    }

    private static void column(VertexConsumer vc, Matrix4f m, float x, float z, float y0, float y1, float r, float g, float b, float a) {
        float s = 0.004f;
        quad(vc, m, new float[] {x - s, y0, z, x + s, y0, z, x + s, y1, z, x - s, y1, z}, r, g, b, a);
        quad(vc, m, new float[] {x, y0, z - s, x, y0, z + s, x, y1, z + s, x, y1, z - s}, r, g, b, a);
    }
}
