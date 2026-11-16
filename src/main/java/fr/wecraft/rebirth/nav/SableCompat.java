package fr.wecraft.rebirth.nav;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Pont optionnel vers Sable (navettes = « sub-levels ») et Dimensional Sable (changement de dimension).
 * Tout passe par réflexion : Rebirth fonctionne sans ces mods, les navettes ne traversent alors pas les portails.
 */
public final class SableCompat {
    private static boolean initDone, sable, warper;
    private static Object helper;
    private static Method getAllIntersecting, projectOut, getContaining, getUniqueId, getName, boundingBox, warp, runIncluding;
    private static Class<?> serverSubLevel, bbox3d, vector3d;
    private static java.lang.reflect.Constructor<?> bboxFromAabb, vecCtor;
    private static java.lang.invoke.MethodHandle warpHandle;

    private static void init() {
        if (initDone) return;
        initDone = true;
        if (!ModList.get().isLoaded("sable")) return;
        try {
            Class<?> sableCls = Class.forName("dev.ryanhcode.sable.Sable");
            helper = sableCls.getField("HELPER").get(null);
            bbox3d = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3d");
            Class<?> bboxc = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3dc");
            bboxFromAabb = bbox3d.getConstructor(AABB.class);
            getAllIntersecting = helper.getClass().getMethod("getAllIntersecting", Level.class, bboxc);
            projectOut = helper.getClass().getMethod("projectOutOfSubLevel", Level.class, Vec3.class);
            getContaining = helper.getClass().getMethod("getContaining", Level.class, net.minecraft.core.Position.class);
            serverSubLevel = Class.forName("dev.ryanhcode.sable.sublevel.ServerSubLevel");
            try { runIncluding = helper.getClass().getMethod("runIncludingSubLevels", Level.class, net.minecraft.core.Position.class, boolean.class, Class.forName("dev.ryanhcode.sable.companion.SubLevelAccess"), java.util.function.BiFunction.class); }
            catch (Throwable t) { RebirthMod.LOGGER.warn("Sable : projection vers les navettes indisponible ({})", t.toString()); }
            Class<?> access = Class.forName("dev.ryanhcode.sable.companion.SubLevelAccess");
            getUniqueId = access.getMethod("getUniqueId");
            getName = access.getMethod("getName");
            boundingBox = access.getMethod("boundingBox");
            sable = true;
            RebirthMod.LOGGER.info("Sable détecté : les navettes sont suivies et traversent les planètes.");
        } catch (Throwable t) {
            RebirthMod.LOGGER.warn("Sable présent mais API inattendue : compatibilité navettes désactivée ({})", t.toString());
        }
        if (sable && ModList.get().isLoaded("dimensional_sable")) {
            try {
                vector3d = Class.forName("org.joml.Vector3d");
                vecCtor = vector3d.getConstructor(double.class, double.class, double.class);
                var L = java.lang.invoke.MethodHandles.publicLookup();
                ClassLoader cl = SableCompat.class.getClassLoader();
                // Dimensional Sable 1.1 : SubLevelWarper.warpConnectedSubLevels(ServerSubLevel, ServerLevel, Vector3d) → int
                // (la navette et tout ce qui y est accroché). Avant : dev.egg.SubLevelWarper.WarpSubLevel(…, Level, …).
                // Recherche par signature exacte : getMethod() charge des classes du client et échoue sur serveur dédié.
                java.lang.invoke.MethodHandle h = null;
                try {
                    Class<?> w = Class.forName("dev.egg.dimensionalsable.SubLevelWarper", false, cl);
                    h = L.findStatic(w, "warpConnectedSubLevels", java.lang.invoke.MethodType.methodType(int.class, serverSubLevel, net.minecraft.server.level.ServerLevel.class, vector3d));
                } catch (ReflectiveOperationException e1) {
                    Class<?> w = Class.forName("dev.egg.SubLevelWarper", false, cl);
                    for (Class<?> r : new Class<?>[] {void.class, boolean.class, int.class, serverSubLevel})
                        try { h = L.findStatic(w, "WarpSubLevel", java.lang.invoke.MethodType.methodType(r, serverSubLevel, Level.class, vector3d)); break; } catch (ReflectiveOperationException ignored) {}
                    if (h == null) throw e1;
                }
                warpHandle = h;
                warper = true;
                RebirthMod.LOGGER.info("Dimensional Sable détecté : les navettes changent de dimension avec leurs passagers.");
            } catch (Throwable t) {
                RebirthMod.LOGGER.warn("Dimensional Sable présent mais API inattendue ({})", t.toString());
            }
        }
    }

    public static boolean available() {
        init();
        return sable;
    }

    public static boolean canWarp() {
        init();
        return warper;
    }

    /** Navettes (côté serveur) dont la boîte englobante touche cette zone. */
    public static List<Object> intersecting(Level level, AABB box) {
        List<Object> out = new ArrayList<>();
        if (!available()) return out;
        try {
            Object it = getAllIntersecting.invoke(helper, level, bboxFromAabb.newInstance(box));
            for (Object o : (Iterable<?>) it) if (serverSubLevel.isInstance(o)) out.add(o);
        } catch (Throwable t) {
            RebirthMod.LOGGER.debug("Sable : requête impossible", t);
        }
        return out;
    }

    @Nullable
    public static UUID id(Object sub) {
        try {
            return (UUID) getUniqueId.invoke(sub);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String name(Object sub) {
        try {
            Object n = getName.invoke(sub);
            return n == null ? "navette" : n.toString();
        } catch (Throwable t) {
            return "navette";
        }
    }

    /** Boîte englobante monde d'une navette. */
    @Nullable
    public static AABB bounds(Object sub) {
        try {
            Object b = boundingBox.invoke(sub);
            return new AABB(get(b, "minX"), get(b, "minY"), get(b, "minZ"), get(b, "maxX"), get(b, "maxY"), get(b, "maxZ"));
        } catch (Throwable t) {
            return null;
        }
    }

    private static double get(Object o, String name) throws ReflectiveOperationException {
        try {
            Method m = o.getClass().getMethod(name);
            return ((Number) m.invoke(o)).doubleValue();
        } catch (NoSuchMethodException e) {
            Field f = o.getClass().getField(name);
            return f.getDouble(o);
        }
    }

    /** Position monde d'un point qui se trouve peut-être dans une navette (bloc posé sur la navette). */
    public static Vec3 projectOut(Level level, Vec3 pos) {
        if (!available()) return pos;
        try {
            return (Vec3) projectOut.invoke(helper, level, pos);
        } catch (Throwable t) {
            return pos;
        }
    }

    /** Le joueur est-il à portée d'un bloc ? Sur une navette, le bloc est dans la parcelle : on compte à bord comme à portée. */
    public static boolean near(net.minecraft.world.entity.player.Player p, net.minecraft.core.BlockPos pos, double r) {
        return p.distanceToSqr(Vec3.atCenterOf(pos)) <= r * r || onSubLevel(p.level(), Vec3.atCenterOf(pos));
    }

    /** Vrai si ce point appartient à une navette. */
    public static boolean onSubLevel(Level level, Vec3 pos) {
        if (!available()) return false;
        try {
            return getContaining.invoke(helper, level, pos) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Applique {@code f} à la position, dans chaque navette qui recouvre ce point du monde (coordonnées de sa parcelle).
     * Premier résultat non nul, sinon null.
     */
    @Nullable
    public static <T> T inShips(Level level, Vec3 worldPos, java.util.function.Function<net.minecraft.core.BlockPos, T> f) {
        if (!available() || runIncluding == null) return null;
        try {
            java.util.function.BiFunction<Object, net.minecraft.core.BlockPos, T> conv = (sub, pos) -> sub == null ? null : f.apply(pos);
            @SuppressWarnings("unchecked") T r = (T) runIncluding.invoke(helper, level, worldPos, false, null, conv);
            return r;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Envoie la navette (et tout ce qui y est attaché, passagers compris) dans une autre dimension. */
    public static boolean warp(Object sub, Level destination, Vec3 position) {
        if (!canWarp()) return false;
        try {
            if (!(destination instanceof net.minecraft.server.level.ServerLevel) && warpHandle.type().parameterType(1) != Level.class) return false;
            Object r = warpHandle.invoke(sub, destination, vecCtor.newInstance(position.x, position.y, position.z));
            if (r instanceof Integer n && n <= 0) { RebirthMod.LOGGER.warn("Dimensional Sable : aucune navette transférée"); return false; }
            if (r instanceof Boolean b && !b) return false;
            return true;
        } catch (Throwable t) {
            RebirthMod.LOGGER.warn("Dimensional Sable : transfert de navette impossible", t);
            return false;
        }
    }

    private SableCompat() {}
}
