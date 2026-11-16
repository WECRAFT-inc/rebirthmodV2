package fr.wecraft.rebirth.gravity;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.wecraft.rebirth.network.ClientGravityZones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zones de gravité : les formes des blocs (collision, contour, visée) tournent comme leur affichage, le bas du bloc
 * vers le nouveau sol. Commun au serveur (zones enregistrées) et au client (copie reçue).
 */
public final class GravityShapes {
    /** Zones côté serveur par dimension (copie tenue à jour par GravityZoneManager, lue sans verrou). */
    private static final Map<ResourceKey<Level>, List<GravityZone>> SERVER = new ConcurrentHashMap<>();
    private static final Map<Direction, Map<VoxelShape, VoxelShape>> CACHE = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.values()) CACHE.put(d, Collections.synchronizedMap(new WeakHashMap<>()));
    }

    static void setServerZones(ResourceKey<Level> dim, List<GravityZone> zones) {
        if (zones.isEmpty()) SERVER.remove(dim);
        else SERVER.put(dim, List.copyOf(zones));
    }

    public static void clearServer() {
        SERVER.clear();
    }

    @Nullable
    private static Level levelOf(BlockGetter g) {
        if (g instanceof Level l) return l;
        if (g instanceof LevelChunk c) return c.getLevel();
        return null;
    }

    /** Nouveau « bas » d'un bloc en zone de gravité, ou null (bas normal / hors zone / monde inconnu). */
    @Nullable
    public static Direction downAt(BlockGetter getter, BlockPos pos) {
        Level level = levelOf(getter);
        if (level == null) return null;
        GravityZone z;
        Vec3 c = Vec3.atCenterOf(pos);
        if (level.isClientSide()) z = ClientGravityZones.zoneAt(level.dimension().location(), c);
        else {
            List<GravityZone> l = SERVER.get(level.dimension());
            if (l == null) return null;
            z = GravityZoneManager.findZone(l, c);
        }
        if (z == null) return null;
        Direction d = Direction.getNearest(z.direction().x, z.direction().y, z.direction().z);
        return d == Direction.DOWN ? null : d;
    }

    /** Rotation (autour du centre du bloc) qui amène le bas (0,-1,0) sur « down ». */
    public static Quaternionf rotation(Direction down) {
        if (down == Direction.DOWN) return new Quaternionf();
        if (down == Direction.UP) return new Quaternionf().rotationX((float) Math.PI);
        Vector3f axis = new Vector3f(0, -1, 0).cross(down.getStepX(), down.getStepY(), down.getStepZ()).normalize();
        return new Quaternionf().rotationAxis((float) (Math.PI / 2), axis);
    }

    public static VoxelShape rotate(VoxelShape shape, Direction down) {
        if (down == Direction.DOWN || shape.isEmpty() || shape == Shapes.block()) return shape;
        return CACHE.get(down).computeIfAbsent(shape, s -> compute(s, down));
    }

    private static VoxelShape compute(VoxelShape s, Direction down) {
        Quaternionf q = rotation(down);
        VoxelShape[] out = {Shapes.empty()};
        s.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
            Vector3f a = q.transform(new Vector3f((float) x0 - 0.5f, (float) y0 - 0.5f, (float) z0 - 0.5f));
            Vector3f b = q.transform(new Vector3f((float) x1 - 0.5f, (float) y1 - 0.5f, (float) z1 - 0.5f));
            out[0] = Shapes.joinUnoptimized(out[0], Shapes.box(r(Math.min(a.x, b.x)), r(Math.min(a.y, b.y)), r(Math.min(a.z, b.z)),
                    r(Math.max(a.x, b.x)), r(Math.max(a.y, b.y)), r(Math.max(a.z, b.z))), net.minecraft.world.phys.shapes.BooleanOp.OR);
        });
        return out[0].optimize();
    }

    /** Retour au repère du bloc, arrondi au 1/1024 (les quarts de tour donnent des valeurs exactes à l'erreur près). */
    private static double r(float v) {
        return Math.max(0, Math.min(1, Math.round((v + 0.5) * 1024) / 1024.0));
    }

    private GravityShapes() {}
}
