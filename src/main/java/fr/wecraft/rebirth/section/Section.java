package fr.wecraft.rebirth.section;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Section pivotée : un volume du vaisseau (monde) dont les blocs vivent « debout » dans la dimension de stockage
 * et sont projetés pivotés dans le vaisseau.
 *
 * Correspondance des cases : le centre du volume local et celui du volume monde coïncident ;
 * monde = centreMonde + R · (local − centreLocal).
 */
public final class Section {
    public final int id;
    public final String name;
    public final ResourceKey<Level> dimension;
    /** Volume dans le vaisseau (inclus). */
    public final BlockPos worldMin, worldMax;
    /** Coin minimal du volume dans la dimension de stockage. */
    public final BlockPos storageOrigin;
    public final SectionTransform transform;
    /** Taille locale (x, y, z). */
    public final int sx, sy, sz;

    private final Vec3 worldCenter;
    private final Vec3 localCenter;

    public Section(int id, String name, ResourceKey<Level> dimension, BlockPos a, BlockPos b,
                   BlockPos storageOrigin, Direction floor, int yaw) {
        this.id = id;
        this.name = name;
        this.dimension = dimension;
        this.worldMin = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        this.worldMax = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        this.storageOrigin = storageOrigin;
        this.transform = new SectionTransform(floor, yaw);
        int[] s = transform.localSize(worldMax.getX() - worldMin.getX() + 1, worldMax.getY() - worldMin.getY() + 1,
                worldMax.getZ() - worldMin.getZ() + 1);
        this.sx = s[0];
        this.sy = s[1];
        this.sz = s[2];
        this.worldCenter = new Vec3((worldMin.getX() + worldMax.getX() + 1) / 2.0, (worldMin.getY() + worldMax.getY() + 1) / 2.0,
                (worldMin.getZ() + worldMax.getZ() + 1) / 2.0);
        this.localCenter = new Vec3(storageOrigin.getX() + sx / 2.0, storageOrigin.getY() + sy / 2.0, storageOrigin.getZ() + sz / 2.0);
    }

    public int volume() {
        return sx * sy * sz;
    }

    // ------------------------------------------------------------------ Positions

    public Vec3 worldToStorage(Vec3 world) {
        return localCenter.add(transform.toLocal(world.subtract(worldCenter)));
    }

    public Vec3 storageToWorld(Vec3 storage) {
        return worldCenter.add(transform.toWorld(storage.subtract(localCenter)));
    }

    public BlockPos worldToStorage(BlockPos world) {
        return BlockPos.containing(worldToStorage(Vec3.atCenterOf(world)));
    }

    public BlockPos storageToWorld(BlockPos storage) {
        return BlockPos.containing(storageToWorld(Vec3.atCenterOf(storage)));
    }

    public boolean containsWorld(BlockPos p) {
        return p.getX() >= worldMin.getX() && p.getX() <= worldMax.getX()
                && p.getY() >= worldMin.getY() && p.getY() <= worldMax.getY()
                && p.getZ() >= worldMin.getZ() && p.getZ() <= worldMax.getZ();
    }

    public boolean containsWorld(Vec3 p) {
        return p.x >= worldMin.getX() && p.x < worldMax.getX() + 1
                && p.y >= worldMin.getY() && p.y < worldMax.getY() + 1
                && p.z >= worldMin.getZ() && p.z < worldMax.getZ() + 1;
    }

    public boolean containsStorage(BlockPos p) {
        int x = p.getX() - storageOrigin.getX(), y = p.getY() - storageOrigin.getY(), z = p.getZ() - storageOrigin.getZ();
        return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz;
    }

    public AABB worldBox() {
        return new AABB(worldMin.getX(), worldMin.getY(), worldMin.getZ(), worldMax.getX() + 1, worldMax.getY() + 1, worldMax.getZ() + 1);
    }

    /** Index linéaire d'une case locale (0 ≤ x < sx…). */
    public int index(int x, int y, int z) {
        return (y * sz + z) * sx + x;
    }

    @Nullable
    public BlockPos storageFromIndex(int i) {
        if (i < 0 || i >= volume()) return null;
        int x = i % sx, z = (i / sx) % sz, y = i / (sx * sz);
        return storageOrigin.offset(x, y, z);
    }

    public int indexOfStorage(BlockPos p) {
        return index(p.getX() - storageOrigin.getX(), p.getY() - storageOrigin.getY(), p.getZ() - storageOrigin.getZ());
    }

    // ------------------------------------------------------------------ Persistance / réseau

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("id", id);
        t.putString("name", name);
        t.putString("dim", dimension.location().toString());
        t.putLong("min", worldMin.asLong());
        t.putLong("max", worldMax.asLong());
        t.putLong("storage", storageOrigin.asLong());
        t.putString("floor", transform.floor.getName());
        t.putInt("yaw", transform.yaw);
        return t;
    }

    public static Section load(CompoundTag t) {
        Direction floor = Direction.byName(t.getString("floor"));
        return new Section(t.getInt("id"), t.getString("name"),
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))),
                BlockPos.of(t.getLong("min")), BlockPos.of(t.getLong("max")), BlockPos.of(t.getLong("storage")),
                floor == null ? Direction.DOWN : floor, t.getInt("yaw"));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(id);
        buf.writeUtf(name);
        buf.writeResourceLocation(dimension.location());
        buf.writeLong(worldMin.asLong());
        buf.writeLong(worldMax.asLong());
        buf.writeLong(storageOrigin.asLong());
        buf.writeEnum(transform.floor);
        buf.writeVarInt(transform.yaw);
    }

    public static Section read(FriendlyByteBuf buf) {
        return new Section(buf.readVarInt(), buf.readUtf(), ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation()),
                BlockPos.of(buf.readLong()), BlockPos.of(buf.readLong()), BlockPos.of(buf.readLong()),
                buf.readEnum(Direction.class), buf.readVarInt());
    }
}
