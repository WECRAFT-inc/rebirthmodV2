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

    /** Demi-axes de l'ellipsoïde autour de la zone du vaisseau. */
    public static Vec3 radii(AABB z) {
        return new Vec3(z.getXsize() * 0.72 + 6, z.getYsize() * 0.72 + 6, z.getZsize() * 0.72 + 6);
    }

    public static boolean inside(AABB z, Vec3 p) {
        Vec3 c = z.getCenter(), r = radii(z);
        double x = (p.x - c.x) / r.x, y = (p.y - c.y) / r.y, zz = (p.z - c.z) / r.z;
        return x * x + y * y + zz * zz <= 1;
    }

    public static void tick(MinecraftServer srv) {
        ServerLevel space = Navigation.spaceLevel(srv);
        if (space == null) return;
        long now = srv.getTickCount();
        boolean powered = generators(srv) > 0 && now >= overloadUntil;
        // Montée en charge ~6 s, extinction ~1,5 s ; solidité : +4 %/s quand le bouclier tient
        charge = powered ? Math.min(1f, charge + 1f / 80f) : Math.max(0f, charge - 1f / 30f);
        if (powered && charge >= 1f) strength = Math.min(1f, strength + 0.04f / 20f);
        AABB z = hull(srv);
        if (up() && z != null) {
            Vec3 r = radii(z);
            AABB outer = new AABB(z.getCenter(), z.getCenter()).inflate(r.x + 4, r.y + 4, r.z + 4);
            for (Entity e : space.getEntities((Entity) null, outer, en -> en instanceof Projectile)) {
                Vec3 p = e.position(), prev = p.subtract(e.getDeltaMovement());
                if (inside(z, p) && !inside(z, prev)) {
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
            double[] bx = z == null ? new double[6] : new double[]{z.minX, z.minY, z.minZ, z.maxX, z.maxY, z.maxZ};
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
