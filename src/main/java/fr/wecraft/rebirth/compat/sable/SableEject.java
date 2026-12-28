package fr.wecraft.rebirth.compat.sable;

import java.lang.reflect.Constructor;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Éjection d'une pièce en entité physique Sable (Create Aeronautics) : assemblage des blocs, poussée, freinage,
 * puis suppression. Tout passe par réflexion : sans Sable, {@link #available()} est faux et l'éjection
 * se rabat sur une simple disparition des blocs.
 */
public final class SableEject {
    private SableEject() {}

    private static boolean initDone, ok, findWarned;
    /** Entités créées pendant cette session (la recherche par identifiant ne sert qu'après un redémarrage). */
    private static final java.util.Map<UUID, Object> LIVE = new java.util.concurrent.ConcurrentHashMap<>();
    private static java.lang.invoke.MethodHandle assemble, handleOf, addVel, linVel, angVel, isValid, getContainer, getSub, getPlot, destroyAll, markRemoved,
            isRemoved, uniqueId, logicalPose, posePosition, setName, plotChunks, holderChunk;
    private static Constructor<?> bbox;
    private static final java.lang.invoke.MethodHandles.Lookup L = java.lang.invoke.MethodHandles.publicLookup();

    /*
     * Recherche d'une méthode par sa signature exacte (MethodHandles). Surtout pas getMethod()/getMethods() : sur un
     * serveur dédié, ils chargent la signature de toutes les méthodes de la classe, dont celles qui citent des classes
     * du client (ClientLevel), ce qui échoue et désactivait l'éjection en entité.
     */
    private static Class<?> cls(String n, ClassLoader cl) {
        return switch (n) {
            case "void" -> void.class; case "boolean" -> boolean.class;
            default -> { try { yield Class.forName(n, false, cl); } catch (ClassNotFoundException e) { yield null; } }
        };
    }

    private static java.lang.invoke.MethodHandle find(Class<?> owner, String name, boolean stat, Class<?>[] params, String... returns) throws NoSuchMethodException {
        for (String r : returns) {
            Class<?> rc = cls(r, owner.getClassLoader());
            if (rc == null) continue;
            try {
                var t = java.lang.invoke.MethodType.methodType(rc, params);
                return stat ? L.findStatic(owner, name, t) : L.findVirtual(owner, name, t);
            } catch (NoSuchMethodException | IllegalAccessException ignored) {}
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }

    private static final String SSL = "dev.ryanhcode.sable.sublevel.ServerSubLevel";
    private static final String[] SUBLEVELS = {SSL, "dev.ryanhcode.sable.sublevel.SubLevel", "dev.ryanhcode.sable.api.sublevel.SubLevel"};
    private static final String[] CONTAINERS = {"dev.ryanhcode.sable.sublevel.storage.ServerSubLevelContainer", "dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer",
            "dev.ryanhcode.sable.sublevel.ServerSubLevelContainer", "dev.ryanhcode.sable.sublevel.storage.SubLevelContainer", "dev.ryanhcode.sable.api.sublevel.SubLevelContainer"};
    private static final String[] PLOTS = {"dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot", "dev.ryanhcode.sable.sublevel.plot.LevelPlot",
            "dev.ryanhcode.sable.api.sublevel.plot.LevelPlot", "dev.ryanhcode.sable.sublevel.storage.ServerLevelPlot", "dev.ryanhcode.sable.sublevel.storage.LevelPlot",
            "dev.ryanhcode.sable.plot.ServerLevelPlot", "dev.ryanhcode.sable.plot.LevelPlot"};
    private static final String[] POSES = {"dev.ryanhcode.sable.companion.math.Pose3d", "dev.ryanhcode.sable.companion.math.Pose3dc", "dev.ryanhcode.sable.api.math.Pose3d"};
    private static final String[] VECS = {"org.joml.Vector3dc", "org.joml.Vector3d"};

    private static void init() {
        if (initDone) return;
        initDone = true;
        if (!ModList.get().isLoaded("sable")) return;
        String step = "classes";
        try {
            ClassLoader cl = SableEject.class.getClassLoader();
            Class<?> helper = Class.forName("dev.ryanhcode.sable.api.SubLevelAssemblyHelper", false, cl);
            Class<?> bboxc = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3ic", false, cl);
            Class<?> bboxCls = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3i", false, cl);
            Class<?> sub = Class.forName(SSL, false, cl);
            Class<?> handle = Class.forName("dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle", false, cl);
            Class<?> cont = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer", false, cl);
            step = "BoundingBox3i"; bbox = bboxCls.getConstructor(int.class, int.class, int.class, int.class, int.class, int.class);
            step = "assembleBlocks"; assemble = find(helper, "assembleBlocks", true, new Class<?>[] {ServerLevel.class, BlockPos.class, Iterable.class, bboxc}, SUBLEVELS);
            step = "RigidBodyHandle.of"; handleOf = find(handle, "of", true, new Class<?>[] {sub}, handle.getName());
            step = "addLinearAndAngularVelocity"; addVel = find(handle, "addLinearAndAngularVelocity", false, new Class<?>[] {Vector3dc.class, Vector3dc.class}, "void", handle.getName());
            step = "getLinearVelocity"; linVel = find(handle, "getLinearVelocity", false, new Class<?>[0], VECS);
            step = "getAngularVelocity"; angVel = find(handle, "getAngularVelocity", false, new Class<?>[0], VECS);
            step = "isValid"; isValid = find(handle, "isValid", false, new Class<?>[0], "boolean");
            step = "getContainer"; getContainer = find(cont, "getContainer", true, new Class<?>[] {ServerLevel.class}, CONTAINERS);
            Class<?> contType = getContainer.type().returnType();
            step = "getSubLevel"; getSub = find(contType, "getSubLevel", false, new Class<?>[] {UUID.class}, SUBLEVELS);
            step = "getPlot"; getPlot = find(sub, "getPlot", false, new Class<?>[0], PLOTS);
            step = "destroyAllBlocks"; destroyAll = find(getPlot.type().returnType(), "destroyAllBlocks", false, new Class<?>[0], "void");
            step = "markRemoved"; markRemoved = find(sub, "markRemoved", false, new Class<?>[0], "void");
            step = "isRemoved"; isRemoved = find(sub, "isRemoved", false, new Class<?>[0], "boolean");
            step = "getUniqueId"; uniqueId = find(sub, "getUniqueId", false, new Class<?>[0], "java.util.UUID");
            step = "logicalPose"; logicalPose = find(sub, "logicalPose", false, new Class<?>[0], POSES);
            step = "position"; posePosition = find(logicalPose.type().returnType(), "position", false, new Class<?>[0], "org.joml.Vector3d", "org.joml.Vector3dc");
            try { setName = find(sub, "setName", false, new Class<?>[] {String.class}, "void", sub.getName()); } catch (NoSuchMethodException ignored) {}
            // blocs d'une navette : sa parcelle, ses morceaux de carte (facultatif)
            try {
                plotChunks = L.findVirtual(getPlot.type().returnType(), "getLoadedChunks", java.lang.invoke.MethodType.methodType(java.util.Collection.class));
                Class<?> h = Class.forName("dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder", false, cl);
                holderChunk = L.findVirtual(h, "getChunk", java.lang.invoke.MethodType.methodType(net.minecraft.world.level.chunk.LevelChunk.class));
            } catch (ReflectiveOperationException e) { plotChunks = null; RebirthMod.LOGGER.warn("Sable : réservoirs des navettes illisibles, elles décolleront sans carburant ({})", e.toString()); }
            ok = true;
            RebirthMod.LOGGER.info("Sable détecté : les pièces éjectées deviennent des entités physiques.");
        } catch (Throwable t) {
            RebirthMod.LOGGER.warn("Sable présent mais API d'assemblage inattendue à l'étape « {} » : les pièces éjectées seront simplement détruites ({})", step, t.toString());
        }
    }

    public static boolean available() { init(); return ok; }
    /** Peut-on lire ce que contient une navette ? */
    public static boolean lisible() { init(); return ok && plotChunks != null; }
    /** Cette entité est-elle une pièce éjectée (et non une navette) ? */
    public static boolean ejected(UUID id) { return LIVE.containsKey(id); }

    /** Les blocs à contenu d'une navette (objet Sable). */
    public static List<net.minecraft.world.level.block.entity.BlockEntity> blockEntities(Object sub) {
        List<net.minecraft.world.level.block.entity.BlockEntity> out = new java.util.ArrayList<>();
        if (!lisible() || sub == null) return out;
        try {
            for (Object h : (java.util.Collection<?>) plotChunks.invoke(getPlot.invoke(sub))) {
                var c = (net.minecraft.world.level.chunk.LevelChunk) holderChunk.invoke(h); if (c != null) out.addAll(c.getBlockEntities().values());
            }
        } catch (Throwable t) { if (!findWarned) { findWarned = true; RebirthMod.LOGGER.warn("Sable : lecture d'une navette impossible", t); } }
        return out;
    }

    /** Vitesse d'un sous-niveau déjà en main (blocs/s), ou null. */
    @Nullable public static Vec3 velocityOf(Object sub) {
        if (!available() || sub == null) return null;
        try {
            Object h = handleOf.invoke(sub); if (h == null || !(boolean) isValid.invoke(h)) return null;
            Vector3dc v = (Vector3dc) linVel.invoke(h); return new Vec3(v.x(), v.y(), v.z());
        } catch (Throwable t) { return null; }
    }

    /** Assemble les blocs en entité physique ; renvoie son identifiant, ou null en cas d'échec. */
    @Nullable
    public static UUID assemble(ServerLevel level, BlockPos anchor, List<BlockPos> blocks, BlockPos min, BlockPos max, String name) {
        if (!available() || blocks.isEmpty()) return null;
        try {
            Object box = bbox.newInstance(min.getX() - 1, min.getY() - 1, min.getZ() - 1, max.getX() + 1, max.getY() + 1, max.getZ() + 1);
            Object sub = assemble.invoke(level, anchor, blocks, box);
            if (sub == null) return null;
            if (setName != null) try { setName.invoke(sub, name); } catch (Throwable ignored) {}
            UUID id = (UUID) uniqueId.invoke(sub);
            LIVE.put(id, sub);
            RebirthMod.LOGGER.info("Éjection : entité Sable {} créée ({} blocs, retirée={})", id, blocks.size(), (boolean) isRemoved.invoke(sub));
            return id;
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("Éjection : assemblage Sable impossible", t);
            return null;
        }
    }

    @Nullable
    private static Object find(ServerLevel level, UUID id) {
        if (!available() || id == null) return null;
        try {
            Object s = LIVE.get(id);
            if (s != null) {
                if (!(boolean) isRemoved.invoke(s)) return s;
                LIVE.remove(id);
            }
            Object c = getContainer.invoke(level);
            if (c == null) return null;
            s = getSub.invoke(c, id);
            if (s != null && !(boolean) isRemoved.invoke(s)) { LIVE.put(id, s); return s; }
            return null;
        } catch (Throwable t) {
            if (!findWarned) { findWarned = true; RebirthMod.LOGGER.warn("Éjection : recherche de l'entité Sable impossible", t); }
            return null;
        }
    }

    /** L'objet Sable de cette entité (pour Dimensional Sable), ou null. */
    @Nullable
    public static Object object(ServerLevel level, UUID id) { return find(level, id); }

    /** Diagnostic (tests) : état brut de l'entité. */
    public static String debug(ServerLevel level, UUID id) {
        StringBuilder sb = new StringBuilder();
        try {
            Object s = LIVE.get(id);
            sb.append("live=").append(s != null);
            if (s != null) {
                sb.append(" removed=").append((boolean) isRemoved.invoke(s));
                try { Object pose = logicalPose.invoke(s); sb.append(" pose=").append(pose); sb.append(" pos=").append(posePosition.invoke(pose)); } catch (Throwable t) { sb.append(" poseErr=").append(t); }
                try { Object h = handleOf.invoke(s); sb.append(" handle=").append(h != null); if (h != null) sb.append(" valid=").append((boolean) isValid.invoke(h)); } catch (Throwable t) { sb.append(" handleErr=").append(t); }
            }
            Object c = getContainer.invoke(level);
            sb.append(" container=").append(c != null);
            if (c != null) sb.append(" byId=").append(getSub.invoke(c, id) != null);
        } catch (Throwable t) { sb.append(" err=").append(t); }
        return sb.toString();
    }

    public static boolean loaded(ServerLevel level, UUID id) { return find(level, id) != null; }

    @Nullable
    public static Vec3 position(ServerLevel level, UUID id) {
        Object s = find(level, id);
        if (s == null) return null;
        try {
            Vector3dc p = (Vector3dc) posePosition.invoke(logicalPose.invoke(s));
            return new Vec3(p.x(), p.y(), p.z());
        } catch (Throwable t) { return null; }
    }

    @Nullable
    private static Object handle(ServerLevel level, UUID id) {
        Object s = find(level, id);
        if (s == null) return null;
        try {
            Object h = handleOf.invoke(s);
            return h != null && (boolean) isValid.invoke(h) ? h : null;
        } catch (Throwable t) { return null; }
    }

    /** Ajoute une vitesse (blocs/s) et une rotation (rad/s). Faux si le corps physique n'est pas encore prêt. */
    public static boolean push(ServerLevel level, UUID id, Vec3 lin, Vec3 ang) {
        Object h = handle(level, id);
        if (h == null) return false;
        try { addVel.invoke(h, new Vector3d(lin.x, lin.y, lin.z), new Vector3d(ang.x, ang.y, ang.z)); return true; }
        catch (Throwable t) { return false; }
    }

    /** Ajoute une vitesse (blocs/s) et une rotation (rad/s) à un sous-niveau déjà en main (objet Sable). */
    public static boolean pushSub(Object sub, Vec3 lin, Vec3 ang) {
        if (!available() || sub == null) return false;
        try {
            Object h = handleOf.invoke(sub);
            if (h == null || !(boolean) isValid.invoke(h)) return false;
            addVel.invoke(h, new Vector3d(lin.x, lin.y, lin.z), new Vector3d(ang.x, ang.y, ang.z));
            return true;
        } catch (Throwable t) { return false; }
    }

    /** Vitesse actuelle (blocs/s), ou null. */
    @Nullable
    public static Vec3 velocity(ServerLevel level, UUID id) {
        Object h = handle(level, id);
        if (h == null) return null;
        try { Vector3dc v = (Vector3dc) linVel.invoke(h); return new Vec3(v.x(), v.y(), v.z()); } catch (Throwable t) { return null; }
    }

    /** Freine : retire une fraction de la vitesse et de la rotation au-delà des plafonds donnés. */
    public static void damp(ServerLevel level, UUID id, double maxSpeed, double maxSpin, double k) {
        Object h = handle(level, id);
        if (h == null) return;
        try {
            Vector3dc v = (Vector3dc) linVel.invoke(h), w = (Vector3dc) angVel.invoke(h);
            Vector3d dv = new Vector3d(), dw = new Vector3d();
            if (v.length() > maxSpeed) v.mul(-k, dv);
            if (w.length() > maxSpin) w.mul(-k, dw);
            if (dv.lengthSquared() > 0 || dw.lengthSquared() > 0) addVel.invoke(h, dv, dw);
        } catch (Throwable ignored) {}
    }

    /** Supprime l'entité et tous ses blocs. Faux si elle n'est pas chargée. */
    public static boolean remove(ServerLevel level, UUID id) {
        Object s = find(level, id);
        if (s == null) return false;
        try {
            destroyAll.invoke(getPlot.invoke(s));
            markRemoved.invoke(s);
            return true;
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("Éjection : suppression Sable impossible", t);
            return false;
        }
    }
}
