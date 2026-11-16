package fr.wecraft.rebirth.section;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rotation entière (multiples de 90°) entre le repère « debout » d'une section (local, dans la dimension de stockage)
 * et le repère du vaisseau (monde).
 *
 * Le bas local (0,-1,0) est envoyé sur {@code floor} (la direction de la gravité dans la zone) ;
 * {@code yaw} (0..3) fait d'abord tourner la section d'un quart de tour autour de son axe vertical local.
 */
public final class SectionTransform {
    public final Direction floor;
    public final int yaw;
    /** Matrice local → monde (lignes). */
    private final int[][] m;

    public SectionTransform(Direction floor, int yaw) {
        this.floor = floor;
        this.yaw = Math.floorMod(yaw, 4);
        this.m = multiply(floorMatrix(floor), yawMatrix(this.yaw));
    }

    private static int[][] floorMatrix(Direction floor) {
        return switch (floor) {
            case DOWN -> new int[][]{{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
            case UP -> new int[][]{{1, 0, 0}, {0, -1, 0}, {0, 0, -1}};      // 180° autour de X
            case NORTH -> new int[][]{{1, 0, 0}, {0, 0, -1}, {0, 1, 0}};    // (x,y,z) → (x,-z,y)
            case SOUTH -> new int[][]{{1, 0, 0}, {0, 0, 1}, {0, -1, 0}};    // (x,y,z) → (x,z,-y)
            case WEST -> new int[][]{{0, 1, 0}, {-1, 0, 0}, {0, 0, 1}};     // (x,y,z) → (y,-x,z)
            case EAST -> new int[][]{{0, -1, 0}, {1, 0, 0}, {0, 0, 1}};     // (x,y,z) → (-y,x,z)
        };
    }

    private static int[][] yawMatrix(int k) {
        int[][] r = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        int[][] q = {{0, 0, 1}, {0, 1, 0}, {-1, 0, 0}}; // 90° autour de Y : (x,y,z) → (z,y,-x)
        for (int i = 0; i < k; i++) r = multiply(q, r);
        return r;
    }

    private static int[][] multiply(int[][] a, int[][] b) {
        int[][] r = new int[3][3];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                for (int k = 0; k < 3; k++) r[i][j] += a[i][k] * b[k][j];
        return r;
    }

    // ------------------------------------------------------------------ Vecteurs

    public Vec3 toWorld(Vec3 v) {
        return new Vec3(m[0][0] * v.x + m[0][1] * v.y + m[0][2] * v.z,
                m[1][0] * v.x + m[1][1] * v.y + m[1][2] * v.z,
                m[2][0] * v.x + m[2][1] * v.y + m[2][2] * v.z);
    }

    /** Inverse = transposée (rotation orthogonale). */
    public Vec3 toLocal(Vec3 v) {
        return new Vec3(m[0][0] * v.x + m[1][0] * v.y + m[2][0] * v.z,
                m[0][1] * v.x + m[1][1] * v.y + m[2][1] * v.z,
                m[0][2] * v.x + m[1][2] * v.y + m[2][2] * v.z);
    }

    public Direction toWorld(Direction d) {
        Vec3 v = toWorld(Vec3.atLowerCornerOf(d.getNormal()));
        return Direction.getNearest(v.x, v.y, v.z);
    }

    public Direction toLocal(Direction d) {
        Vec3 v = toLocal(Vec3.atLowerCornerOf(d.getNormal()));
        return Direction.getNearest(v.x, v.y, v.z);
    }

    /** Taille du volume local à partir de la taille du volume monde (les axes sont permutés). */
    public int[] localSize(int wx, int wy, int wz) {
        Vec3 s = toLocal(new Vec3(wx, wy, wz));
        return new int[]{(int) Math.abs(s.x), (int) Math.abs(s.y), (int) Math.abs(s.z)};
    }

    /** Matrice 4x4 (colonnes, pour le rendu) de la rotation locale → monde. */
    public org.joml.Matrix3f matrix() {
        return new org.joml.Matrix3f(
                m[0][0], m[1][0], m[2][0],
                m[0][1], m[1][1], m[2][1],
                m[0][2], m[1][2], m[2][2]);
    }

    // ------------------------------------------------------------------ Formes

    private final java.util.Map<VoxelShape, VoxelShape> shapeCache = new java.util.IdentityHashMap<>();

    /** Comme {@link #rotateShape}, avec cache (les formes de blocs sont en général partagées). */
    public VoxelShape rotateShapeCached(VoxelShape shape) {
        if (shape.isEmpty() || isIdentity()) return shape;
        synchronized (shapeCache) {
            VoxelShape r = shapeCache.get(shape);
            if (r == null) {
                if (shapeCache.size() > 8192) shapeCache.clear();
                r = rotateShape(shape);
                shapeCache.put(shape, r);
            }
            return r;
        }
    }

    /** Fait pivoter une forme de bloc (coordonnées 0..1) autour du centre du bloc. */
    public VoxelShape rotateShape(VoxelShape shape) {
        if (shape.isEmpty() || isIdentity()) return shape;
        List<AABB> boxes = shape.toAabbs();
        VoxelShape out = Shapes.empty();
        Vec3 c = new Vec3(0.5, 0.5, 0.5);
        for (AABB b : boxes) {
            Vec3 a = toWorld(new Vec3(b.minX, b.minY, b.minZ).subtract(c)).add(c);
            Vec3 z = toWorld(new Vec3(b.maxX, b.maxY, b.maxZ).subtract(c)).add(c);
            out = Shapes.or(out, Shapes.box(
                    Math.min(a.x, z.x), Math.min(a.y, z.y), Math.min(a.z, z.z),
                    Math.max(a.x, z.x), Math.max(a.y, z.y), Math.max(a.z, z.z)));
        }
        return out.optimize();
    }

    public boolean isIdentity() {
        return floor == Direction.DOWN && yaw == 0;
    }

    /** Boîte monde → boîte locale (rotation autour de l'origine). */
    public AABB toLocal(AABB box) {
        Vec3 a = toLocal(new Vec3(box.minX, box.minY, box.minZ));
        Vec3 b = toLocal(new Vec3(box.maxX, box.maxY, box.maxZ));
        return new AABB(a, b);
    }

    public static BlockPos floorPos(Vec3 v) {
        return BlockPos.containing(v);
    }
}
