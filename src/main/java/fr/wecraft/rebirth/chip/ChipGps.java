package fr.wecraft.rebirth.chip;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlock;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * GPS de puce : plus court chemin à pied dans le vaisseau (couloirs, escaliers, échelles existants), en ne passant que
 * par les portes que la puce du joueur peut ouvrir. A* sur les cases où l'on tient debout.
 */
public final class ChipGps {
    private ChipGps() {}

    public static final int MAX_NODES = 160_000;

    public record Result(List<BlockPos> path, String status) {}

    /** Cible : une pièce du vaisseau (id Meridian). */
    public static Result toRoom(ServerPlayer p, String roomId) {
        for (ServerLevel level : p.server.getAllLevels()) {
            for (Compartment c : CompartmentManager.get(level).all()) {
                if (!ShipSnapshot.roomId(level, c).equals(roomId)) continue;
                if (level != p.level()) return new Result(List.of(), "Destination sur un autre niveau du monde.");
                CompartmentManager cm = CompartmentManager.get(level);
                long sx = 0, sy = 0, sz = 0; int n = 0;
                for (long l : c.cells()) { if ((n++ & 7) != 0) continue; sx += BlockPos.getX(l); sy += BlockPos.getY(l); sz += BlockPos.getZ(l); }
                int k = Math.max(1, (n + 7) / 8);
                BlockPos center = new BlockPos((int) (sx / k), (int) (sy / k), (int) (sz / k));
                return search(p, level, center, q -> cm.at(q) == c, 0);
            }
        }
        return new Result(List.of(), "Pièce introuvable dans le vaisseau.");
    }

    /** Cible : un point (une personne). */
    public static Result toPoint(ServerPlayer p, BlockPos target) {
        return search(p, p.serverLevel(), target, q -> q.distManhattan(target) <= 2, 0);
    }

    /** Trajet d'un drone de livraison : les mêmes couloirs, toutes les portes comprises (il ouvre les publiques, traverse les autres). */
    public static List<BlockPos> fly(ServerLevel level, BlockPos from, BlockPos to) {
        return search(null, from, level, to, q -> q.distManhattan(to) <= 1, 0).path();
    }

    static Result search(ServerPlayer who, ServerLevel level, BlockPos center, Predicate<BlockPos> goal, int unused) { return search(who, who.blockPosition(), level, center, goal, unused); }

    private static Result search(@javax.annotation.Nullable ServerPlayer who, BlockPos start, ServerLevel level, BlockPos center, Predicate<BlockPos> goal, int unused) {
        Walk w = new Walk(level, who);
        if (!w.standable(start)) { if (w.standable(start.above())) start = start.above(); else if (w.standable(start.below())) start = start.below(); }
        if (goal.test(start)) return new Result(List.of(start), "Vous êtes arrivé.");
        Long2DoubleOpenHashMap g = new Long2DoubleOpenHashMap(); g.defaultReturnValue(Double.MAX_VALUE);
        Long2LongOpenHashMap from = new Long2LongOpenHashMap();
        LongOpenHashSet closed = new LongOpenHashSet();
        PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        long s = start.asLong();
        g.put(s, 0);
        open.add(new double[]{h(start, center), s});
        int expanded = 0;
        int minY = Math.min(start.getY(), center.getY()) - 48, maxY = Math.max(start.getY(), center.getY()) + 48;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        while (!open.isEmpty()) {
            double[] cur = open.poll();
            long cl = (long) cur[1];
            if (!closed.add(cl)) continue;
            BlockPos cp = BlockPos.of(cl);
            if (goal.test(cp)) return new Result(rebuild(from, cl, s), "");
            if (++expanded > MAX_NODES) return new Result(List.of(), "Itinéraire trop long ou introuvable.");
            double gc = g.get(cl);
            for (long[] nb : w.neighbours(cp)) {
                long nl = nb[0];
                BlockPos np = BlockPos.of(nl);
                if (np.getY() < minY || np.getY() > maxY || closed.contains(nl)) continue;
                double ng = gc + nb[1] / 10.0 + (who == null && w.shut.contains(nl) ? 6 : 0);   // drone : plutôt les portes qui s'ouvrent à lui
                if (ng < g.get(nl)) { g.put(nl, ng); from.put(nl, cl); open.add(new double[]{ng + h(np, center), nl}); }
            }
        }
        return new Result(List.of(), w.blockedDoor ? "Aucun itinéraire autorisé : une porte vous est fermée." : "Aucun itinéraire à pied.");
    }

    private static double h(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX(), dy = a.getY() - b.getY(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dy * dy * 2 + dz * dz) * 0.95;
    }

    private static List<BlockPos> rebuild(Long2LongOpenHashMap from, long end, long start) {
        ArrayList<BlockPos> out = new ArrayList<>();
        long c = end; int guard = 0;
        while (guard++ < 100000) { out.add(BlockPos.of(c)); if (c == start || !from.containsKey(c)) break; c = from.get(c); }
        java.util.Collections.reverse(out);
        return out;
    }

    /** Hauteur du sol (en blocs, absolue) sur la case des pieds. */
    public static float floorY(ServerLevel level, BlockPos p) {
        // une porte (fermée, elle remplit la case) n'est pas un sol : on cherche dessous, sinon la bande grimpe au battant
        for (int k = 0; k < 4; k++) {
            BlockPos b = p.below(k);
            BlockState st = level.getBlockState(b);
            if (st.getBlock() instanceof PressureDoorBlock || st.getBlock() instanceof DoorBlock || st.getBlock() instanceof FenceGateBlock) continue;
            VoxelShape sh = st.getCollisionShape(level, b);
            if (sh.isEmpty()) continue;
            double top = sh.max(Direction.Axis.Y);
            if (k == 0 && top > 0.75) continue;
            return (float) (b.getY() + top);
        }
        return p.getY();
    }

    /** Règles de marche, avec cache des cases et des portes pour une recherche. */
    static final class Walk {
        final ServerLevel level; final ServerPlayer who;
        final Map<Long, Byte> pass = new HashMap<>();
        final Map<String, Boolean> doors = new HashMap<>();
        boolean blockedDoor;
        /** Drone : cases de portes qu'il devra traverser sans les ouvrir. */
        final LongOpenHashSet shut = new LongOpenHashSet();
        Walk(ServerLevel l, ServerPlayer w) { level = l; who = w; }

        boolean loaded(BlockPos p) { return level.isLoaded(p); }

        boolean passable(BlockPos p) {
            long k = p.asLong();
            Byte c = pass.get(k);
            if (c != null) return c == 1;
            boolean r = computePassable(p);
            pass.put(k, (byte) (r ? 1 : 0));
            return r;
        }

        private boolean computePassable(BlockPos p) {
            if (!loaded(p)) return false;
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof PressureDoorBlock) {
                if (level.getBlockEntity(p) instanceof PressureDoorBlockEntity be) {
                    PressureDoorBlockEntity ctl = be.controller();
                    if (ctl == null) return false;
                    if (who == null) { if (!ctl.isOpen() && !Doors.everyone(ctl)) shut.add(p.asLong()); return true; }
                    if (ctl.isOpen() && !ctl.isLockedDown()) return true;
                    String id = ctl.doorId();
                    boolean ok = doors.computeIfAbsent(id == null ? "" : id, k -> !k.isEmpty() && !ctl.isLockedDown() && Doors.canOpen(who, k));
                    if (!ok) blockedDoor = true;
                    return ok;
                }
                return false;
            }
            if (who == null && st.getBlock() instanceof DoorBlock) return true;
            if (st.getBlock() instanceof DoorBlock) return st.getValue(BlockStateProperties.OPEN) || st.is(BlockTags.WOODEN_DOORS);
            if (st.getBlock() instanceof TrapDoorBlock) return st.getValue(BlockStateProperties.OPEN) || st.getCollisionShape(level, p).isEmpty();
            if (st.getBlock() instanceof FenceGateBlock) return true;
            if (!st.getFluidState().isEmpty() && st.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) return false;
            if (st.is(BlockTags.FIRE)) return false;
            VoxelShape sh = st.getCollisionShape(level, p);
            return sh.isEmpty() || sh.max(Direction.Axis.Y) <= 0.1875;
        }

        boolean climbable(BlockPos p) {
            BlockState st = level.getBlockState(p);
            return st.getBlock() instanceof LadderBlock || st.is(BlockTags.CLIMBABLE);
        }

        boolean support(BlockPos b) {
            if (!loaded(b)) return false;
            BlockState st = level.getBlockState(b);
            if (st.getBlock() instanceof PressureDoorBlock || st.getBlock() instanceof DoorBlock) return false;
            VoxelShape sh = st.getCollisionShape(level, b);
            return !sh.isEmpty() && sh.max(Direction.Axis.Y) >= 0.4;
        }

        boolean standable(BlockPos p) {
            if (!passable(p) || !passable(p.above())) return false;
            VoxelShape own = level.getBlockState(p).getCollisionShape(level, p);
            return !own.isEmpty() || support(p.below()) || climbable(p);
        }

        /** Voisins : {position, coût×10}. */
        List<long[]> neighbours(BlockPos p) {
            List<long[]> out = new ArrayList<>(8);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                if (standable(q)) { out.add(new long[]{q.asLong(), 10}); continue; }
                BlockPos up = q.above();
                if (standable(up) && passable(p.above(2))) { out.add(new long[]{up.asLong(), 15}); continue; }
                if (passable(q) && passable(q.above())) {
                    for (int k = 1; k <= 3; k++) {
                        BlockPos dn = q.below(k);
                        if (standable(dn)) { out.add(new long[]{dn.asLong(), 10 + 5 * k}); break; }
                        if (!passable(dn)) break;
                    }
                }
            }
            if (climbable(p) || climbable(p.above())) {
                BlockPos u = p.above();
                if (passable(u) && passable(u.above())) out.add(new long[]{u.asLong(), 12});
            }
            BlockPos d = p.below();
            if (climbable(d) && passable(d)) out.add(new long[]{d.asLong(), 12});
            return out;
        }
    }
}
