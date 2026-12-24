package fr.wecraft.rebirth.shield;

import fr.wecraft.rebirth.nav.MeridianNav;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.ShipMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bouclier du Meridian : un ellipsoïde qui enveloppe la zone du vaisseau, tenu par les générateurs de champ de
 * force alimentés. Il monte en charge en quelques secondes, arrête les projectiles venus de l'extérieur, s'use à
 * chaque impact et se recharge ; vidé, il s'effondre (surcharge) pendant 20 s.
 */
public final class ForceField {
    private ForceField() {}

    /** Générateurs vus récemment : clé niveau|pos → dernier tick où ils étaient alimentés et en marche. */
    private static final Map<String, Long> generators = new HashMap<>();
    private static float charge, strength = 1f;
    private static long overloadUntil;
    private static final List<float[]> pendingHits = new ArrayList<>();
    private static int sendCooldown;
    private static boolean wasUp;

    public static void report(ServerLevel l, BlockPos pos) {
        generators.put(l.dimension().location() + "|" + pos.asLong(), l.getServer().getTickCount() + 0L);
    }

    public static int generators(MinecraftServer srv) {
        long now = srv.getTickCount();
        generators.values().removeIf(t -> now - t > 40);
        return generators.size();
    }

    /** Auto-test : bouclier maintenu sans générateur. */
    public static boolean testHold;
    public static boolean up() { return charge > 0.05f; }
    /** Tests : bouclier chargé d'emblée. */
    public static void forceCharge() { charge = 1f; strength = 1f; }
    public static float charge() { return charge; }
    public static float strength() { return strength; }
    public static boolean overloaded(MinecraftServer srv) { return srv.getTickCount() < overloadUntil; }

    /** Volume protégé : zone réglée par commande, sinon enveloppe apprise du Meridian, sinon zone par défaut. */
    public static AABB hull(MinecraftServer srv) {
        if (ShipMotion.zoneIsSet()) return ShipMotion.zone(srv);
        AABB hb = fr.wecraft.rebirth.ship.ShipPlacement.box(srv);
        if (hb != null) return hb;
        AABB e = ShipEnvelope.get(srv).box();
        return e != null ? e : ShipMotion.zone(srv);
    }

    /** Forme du bouclier : centre et demi-axes de l'ellipsoïde. */
    public record Shape(Vec3 c, Vec3 r) {
        public boolean inside(Vec3 p) {
            double x = (p.x - c.x) / r.x, y = (p.y - c.y) / r.y, z = (p.z - c.z) / r.z;
            return x * x + y * y + z * z <= 1;
        }
    }

    /** Ellipsoïde ajusté à la coque réelle, en coordonnées du schematic : {cx, cy, cz, rx, ry, rz}. */
    private static double[] fitted;

    /**
     * Plus petit ellipsoïde qui contient la coque : la boîte du vaisseau est surtout vide en haut (mâts, dérives), s'y fier
     * donnait un dôme bien trop haut. La hauteur compte un peu plus que le reste dans le choix, pour rester bas.
     */
    private static double[] fit(fr.wecraft.rebirth.ship.ShipHull hull) {
        if (fitted != null) return fitted;
        int n = hull.samples.length / 3;
        double[] lo = {1e9, 1e9, 1e9}, hi = {-1e9, -1e9, -1e9};
        for (int i = 0; i < n; i++) for (int k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], hull.samples[i * 3 + k]); hi[k] = Math.max(hi[k], hull.samples[i * 3 + k]); }
        double cx = (lo[0] + hi[0]) / 2, cz = (lo[2] + hi[2]) / 2, hx = (hi[0] - lo[0]) / 2 + 1, hz = (hi[2] - lo[2]) / 2 + 1, best = Double.MAX_VALUE;
        double[] out = {cx, (lo[1] + hi[1]) / 2, cz, hx * 1.5, (hi[1] - lo[1]) * 0.75, hz * 1.5};
        for (int q = 0; q <= 20; q++) {
            double cy = lo[1] + (hi[1] - lo[1]) * q / 20;
            for (double kx = 1.03; kx < 1.5; kx += 0.05) for (double kz = 1.03; kz < 1.6; kz += 0.05) {
                double rx = hx * kx, rz = hz * kz, ry = 0;
                for (int i = 0; i < n && ry < 1e8; i++) {
                    double dx = (hull.samples[i * 3] - cx) / rx, dz = (hull.samples[i * 3 + 2] - cz) / rz, d = 1 - dx * dx - dz * dz;
                    ry = d <= 1e-4 ? 1e9 : Math.max(ry, Math.abs(hull.samples[i * 3 + 1] - cy) / Math.sqrt(d));
                }
                double score = rx * rz * Math.pow(ry, 1.4);
                if (ry < 1e8 && score < best) { best = score; out = new double[]{cx, cy, cz, rx, ry, rz}; }
            }
        }
        for (int k = 3; k < 6; k++) out[k] += 8;   // marge autour de la coque
        return fitted = out;
    }

    /** Forme actuelle : ajustée à la coque quand le vaisseau est calé, sinon tirée de la zone. */
    @javax.annotation.Nullable
    public static Shape shape(MinecraftServer srv) {
        var hull = fr.wecraft.rebirth.ship.ShipHull.meridian();
        var pl = fr.wecraft.rebirth.ship.ShipPlacement.get(srv);
        if (!ShipMotion.zoneIsSet() && hull != null && pl.set) {
            double[] f = fit(hull);
            return new Shape(new Vec3(pl.x + f[0], pl.y + f[1], pl.z + f[2]), new Vec3(f[3], f[4], f[5]));
        }
        AABB z = hull(srv);
        return z == null ? null : new Shape(z.getCenter(), new Vec3(z.getXsize() * 0.72 + 6, z.getYsize() * 0.6 + 6, z.getZsize() * 0.72 + 6));
    }

    public static void tick(MinecraftServer srv) {
        ServerLevel space = Navigation.spaceLevel(srv);
        if (space == null) return;
        long now = srv.getTickCount();
        boolean powered = (testHold || generators(srv) > 0) && now >= overloadUntil;
        // Montée en charge ~6 s, extinction ~1,5 s ; solidité : +4 %/s quand le bouclier tient
        charge = powered ? Math.min(1f, charge + 1f / 80f) : Math.max(0f, charge - 1f / 30f);
        if (powered && charge >= 1f) strength = Math.min(1f, strength + 0.04f / 20f);
        Shape z = shape(srv);
        if (up() && z != null) {
            Vec3 r = z.r();
            AABB outer = new AABB(z.c(), z.c()).inflate(r.x + 4, r.y + 4, r.z + 4);
            for (Entity e : space.getEntities((Entity) null, outer, en -> en instanceof Projectile)) {
                Vec3 p = e.position(), prev = p.subtract(e.getDeltaMovement());
                if (z.inside(p) && !z.inside(prev)) {
                    hit(srv, space, p, 0.08f);
                    e.discard();
                }
            }
        }
        if (wasUp != up()) {
            wasUp = up();
            MeridianNav.event("BOUCLIER", up() ? "Bouclier levé." : now < overloadUntil ? "Bouclier effondré (surcharge) : remontée dans 20 s." : "Bouclier abaissé.");
            sendCooldown = 0;
        }
        if (--sendCooldown <= 0 || !pendingHits.isEmpty()) {
            sendCooldown = 10;
            double[] bx = z == null ? new double[6] : new double[]{z.c().x, z.c().y, z.c().z, z.r().x, z.r().y, z.r().z};
            PacketDistributor.sendToAllPlayers(new ShieldPayload(space.dimension().location().toString(), charge, strength, now < overloadUntil, new ArrayList<>(pendingHits), bx));
            pendingHits.clear();
        }
    }

    /** Impact sur le bouclier : éclat visible, son, usure ; surcharge si vidé. */
    public static void hit(MinecraftServer srv, ServerLevel l, Vec3 at, float damage) {
        if (!up()) return;
        pendingHits.add(new float[]{(float) at.x, (float) at.y, (float) at.z});
        l.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 4f, 0.6f);
        strength = Math.max(0f, strength - damage);
        if (strength <= 0f) {
            overloadUntil = srv.getTickCount() + 20 * 20;
            strength = 0.3f;
            l.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 6f, 0.5f);
        }
    }
}
