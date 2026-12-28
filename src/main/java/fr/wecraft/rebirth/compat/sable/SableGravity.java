package fr.wecraft.rebirth.compat.sable;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3d;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.gravity.GravityZoneManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gravité des navettes Create Aeronautics (moteur Sable).
 * <ul>
 * <li>Sur une planète : la gravité de la planète.</li>
 * <li>Dans l'espace : rien, la navette dérive.</li>
 * <li>Dans le vaisseau (zone de gravité ou compartiment) : la gravité du vaisseau, à son niveau, et rien quand elle est coupée.</li>
 * </ul>
 * Sable compte 11 m/s² pour 1 g ; tout passe par réflexion (Sable reste optionnel).
 */
public final class SableGravity {
    private SableGravity() {}
    static final double SABLE_G = 11.0;

    /** Gravité de base (m/s², positive vers le bas) d'une dimension gérée par Rebirth, ou NaN pour laisser Sable décider. */
    public static double baseGravity(Level level) {
        if (!(level instanceof ServerLevel sl)) return Double.NaN;
        try {
            if (fr.wecraft.rebirth.nav.PlanetEnv.isPlanet(sl)) return CompartmentManager.defaultGravity(sl) * SABLE_G;
            if (CompartmentManager.isZeroGravityDimension(sl) || CompartmentManager.isVacuumDimension(sl)) return 0;
        } catch (Throwable t) {
            return Double.NaN;
        }
        return Double.NaN;
    }

    /** Gravité (g, vers le bas) là où se trouve une navette : celle du vaisseau à bord, sinon 0. */
    public static double pull(ServerLevel level, Vec3 at) { Vec3 g = desired(level, at); return g == null ? 0 : -g.y; }

    private static Method getLevel, logicalPose, position, getMassTracker, getMass, applyLinearImpulse;
    private static boolean failed;
    private static final Map<Object, double[]> CACHE = new WeakHashMap<>();

    private static void init(Object sub, Object handle) throws ReflectiveOperationException {
        if (getLevel != null) return;
        getLevel = sub.getClass().getMethod("getLevel");
        logicalPose = sub.getClass().getMethod("logicalPose");
        getMassTracker = sub.getClass().getMethod("getMassTracker");
        applyLinearImpulse = handle.getClass().getMethod("applyLinearImpulse", org.joml.Vector3dc.class);
    }

    /** Appelé avant chaque pas de physique d'une navette. */
    public static void physicsTick(Object sub, Object handle, double dt) {
        if (failed || handle == null) return;
        try {
            init(sub, handle);
            if (!(getLevel.invoke(sub) instanceof ServerLevel level)) return;
            double base = baseGravity(level);
            if (Double.isNaN(base)) return;
            double[] c = CACHE.get(sub);
            long now = level.getGameTime();
            if (c == null || now - (long) c[3] > 10) {
                Object pose = logicalPose.invoke(sub);
                if (position == null) position = pose.getClass().getMethod("position");
                Object p = position.invoke(pose);
                Vec3 at = new Vec3(((org.joml.Vector3dc) p).x(), ((org.joml.Vector3dc) p).y(), ((org.joml.Vector3dc) p).z());
                Vec3 want = desired(level, at);
                // supplément = voulu − ce que Sable applique déjà (la gravité de base de la dimension, vers le bas)
                c = want == null ? new double[] {0, 0, 0, now} : new double[] {want.x * SABLE_G, want.y * SABLE_G + base, want.z * SABLE_G, now};
                CACHE.put(sub, c);
            }
            if (c[0] == 0 && c[1] == 0 && c[2] == 0) return;
            Object mass = getMassTracker.invoke(sub);
            if (mass == null) return;
            if (getMass == null) getMass = mass.getClass().getMethod("getMass");
            double m = ((Number) getMass.invoke(mass)).doubleValue();
            if (!(m > 0)) return;
            applyLinearImpulse.invoke(handle, new Vector3d(c[0] * m * dt, c[1] * m * dt, c[2] * m * dt));
        } catch (Throwable t) {
            failed = true;
            RebirthMod.LOGGER.warn("Sable : gravité des navettes désactivée ({})", t.toString());
        }
    }

    /** Gravité voulue (en g, vecteur) à cet endroit du monde : zone du vaisseau, compartiment, sinon celle de la dimension. */
    static Vec3 desired(ServerLevel level, Vec3 at) {
        GravityZone z = GravityZoneManager.get(level).zoneAt(at);
        if (z != null) return z.vector();
        Compartment c = CompartmentManager.get(level).at(BlockPos.containing(at));
        if (c != null) return new Vec3(0, -c.gravity(), 0);
        return null;
    }
}
