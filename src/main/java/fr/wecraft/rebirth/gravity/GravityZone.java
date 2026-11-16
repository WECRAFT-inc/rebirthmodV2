package fr.wecraft.rebirth.gravity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zone cuboïde (pos1 → pos2 inclus) où la gravité a une direction et une intensité imposées.
 *
 * @param direction vecteur unitaire vers lequel on « tombe » (bas = 0,-1,0), toujours aligné sur un axe :
 *                  le moteur de gravité orientée travaille sur les 6 directions.
 * @param strength  intensité en g
 */
public record GravityZone(String name, BlockPos min, BlockPos max, Vec3 direction, double strength) {

    public static GravityZone of(String name, BlockPos a, BlockPos b, Vec3 direction, double strength) {
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        Direction d = direction.lengthSqr() < 1e-9 ? Direction.DOWN : Direction.getNearest(direction.x, direction.y, direction.z);
        Vec3 dir = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
        return new GravityZone(name, min, max, dir, strength);
    }

    public AABB box() {
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1);
    }

    public boolean contains(Vec3 p) {
        return p.x >= min.getX() && p.x < max.getX() + 1
                && p.y >= min.getY() && p.y < max.getY() + 1
                && p.z >= min.getZ() && p.z < max.getZ() + 1;
    }

    public Direction axisDirection() {
        return Direction.getNearest(direction.x, direction.y, direction.z);
    }

    /** Vecteur gravité en g. */
    public Vec3 vector() {
        return direction.scale(strength);
    }

    public GravityZone withDirection(Vec3 dir) {
        return of(name, min, max, dir, strength);
    }

    public GravityZone withStrength(double g) {
        return new GravityZone(name, min, max, direction, g);
    }

    public long volume() {
        return (long) (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
    }

    /** Nom lisible de la direction si elle est alignée sur un axe (ex : "up"), sinon "x,y,z". */
    public String directionLabel() {
        return label(direction);
    }

    public static String label(Vec3 dir) {
        for (Direction d : Direction.values()) {
            if (dir.distanceToSqr(d.getStepX(), d.getStepY(), d.getStepZ()) < 1e-4) return d.getName();
        }
        return String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", dir.x, dir.y, dir.z);
    }

    // --- Persistance ---
    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putLong("min", min.asLong());
        t.putLong("max", max.asLong());
        t.putDouble("dx", direction.x);
        t.putDouble("dy", direction.y);
        t.putDouble("dz", direction.z);
        t.putDouble("g", strength);
        return t;
    }

    public static GravityZone load(CompoundTag t) {
        return new GravityZone(t.getString("name"), BlockPos.of(t.getLong("min")), BlockPos.of(t.getLong("max")),
                new Vec3(t.getDouble("dx"), t.getDouble("dy"), t.getDouble("dz")), t.getDouble("g"));
    }

    // --- Réseau ---
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(name);
        buf.writeLong(min.asLong());
        buf.writeLong(max.asLong());
        buf.writeDouble(direction.x);
        buf.writeDouble(direction.y);
        buf.writeDouble(direction.z);
        buf.writeDouble(strength);
    }

    public static GravityZone read(FriendlyByteBuf buf) {
        return new GravityZone(buf.readUtf(), BlockPos.of(buf.readLong()), BlockPos.of(buf.readLong()),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readDouble());
    }
}
