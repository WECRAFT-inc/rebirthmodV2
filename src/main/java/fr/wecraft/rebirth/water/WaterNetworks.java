package fr.wecraft.rebirth.water;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import fr.wecraft.rebirth.netview.PipeBlocks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Réseaux d'eau : toutes les 10 ticks, l'eau passe des réservoirs raccordés les plus remplis (en proportion) vers
 * les moins remplis, jusqu'à 1 000 mB par échange. Le sens de circulation de chaque tronçon est retenu pour le site.
 */
public final class WaterNetworks {
    public record End(BlockPos pos, Direction side) {}
    public static final class Net {
        public final LongSet pipes = new LongOpenHashSet();
        public final List<End> ends = new ArrayList<>();
        public double flow;
        /** tronçon → direction (index Direction) vers où l'eau s'écoule, -1 si immobile */
        public final Map<Long, Integer> dir = new HashMap<>();
    }

    private static final Map<ServerLevel, WaterNetworks> BY_LEVEL = new WeakHashMap<>();
    private final List<Net> nets = new ArrayList<>();
    private boolean dirty = true;
    private final LongSet seeds = new LongOpenHashSet();

    public static WaterNetworks get(ServerLevel l) { return BY_LEVEL.computeIfAbsent(l, k -> new WaterNetworks()); }
    public void markDirty() { dirty = true; }
    public List<Net> nets(ServerLevel l) { if (dirty) rebuild(l); return nets; }

    public Net netOf(ServerLevel l, BlockPos p) { for (Net n : nets(l)) if (n.pipes.contains(p.asLong())) return n; return null; }

    /** À appeler quand une conduite est posée : sert de point de départ au prochain calcul. */
    void seed(BlockPos p) { seeds.add(p.asLong()); }

    private void rebuild(ServerLevel l) {
        dirty = false;
        nets.clear();
        LongSet seen = new LongOpenHashSet();
        // On repart de toutes les conduites connues des réseaux précédents + des nouvelles
        LongSet starts = new LongOpenHashSet(seeds);
        for (long s : starts.toLongArray()) {
            BlockPos p = BlockPos.of(s);
            if (!l.isLoaded(p) || !(l.getBlockState(p).getBlock() instanceof WaterPipeBlock)) { seeds.remove(s); continue; }
            if (seen.contains(s) || PipeBlocks.isBlocked(l, p)) continue;
            Net n = new Net();
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            q.add(p); seen.add(s);
            int limit = 20000;
            while (!q.isEmpty() && limit-- > 0) {
                BlockPos c = q.poll();
                n.pipes.add(c.asLong());
                for (Direction d : Direction.values()) {
                    BlockPos nb = c.relative(d);
                    if (!l.isLoaded(nb)) continue;
                    if (l.getBlockState(nb).getBlock() instanceof WaterPipeBlock) {
                        if (!PipeBlocks.isBlocked(l, nb) && seen.add(nb.asLong())) q.add(nb);
                    } else if (l.getCapability(Capabilities.FluidHandler.BLOCK, nb, d.getOpposite()) != null) n.ends.add(new End(nb, d.getOpposite()));
                }
            }
            nets.add(n);
        }
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.getGameTime() % 10 != 0) return;
        WaterNetworks w = BY_LEVEL.get(l);
        if (w == null) return;
        for (Net n : w.nets(l)) w.exchange(l, n);
    }

    private void exchange(ServerLevel l, Net n) {
        n.flow = 0;
        if (n.ends.size() < 2) { n.dir.clear(); return; }
        List<IFluidHandler> hs = new ArrayList<>();
        List<Double> frac = new ArrayList<>();
        for (End e : n.ends) {
            IFluidHandler h = l.getCapability(Capabilities.FluidHandler.BLOCK, e.pos(), e.side());
            if (h == null) continue;
            int cap = 0, amt = 0;
            for (int t = 0; t < h.getTanks(); t++) {
                if (!h.isFluidValid(t, new FluidStack(Fluids.WATER, 1))) continue;
                cap += h.getTankCapacity(t);
                FluidStack fs = h.getFluidInTank(t);
                if (fs.getFluid().isSame(Fluids.WATER)) amt += fs.getAmount();
            }
            if (cap <= 0) continue;
            hs.add(h); frac.add(amt / (double) cap);
        }
        if (hs.size() < 2) return;
        int src = 0, dst = 0;
        for (int i = 1; i < hs.size(); i++) { if (frac.get(i) > frac.get(src)) src = i; if (frac.get(i) < frac.get(dst)) dst = i; }
        if (frac.get(src) - frac.get(dst) < 0.01) { n.dir.clear(); return; }
        FluidStack can = hs.get(src).drain(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE);
        int moved = hs.get(dst).fill(can, IFluidHandler.FluidAction.SIMULATE);
        if (moved <= 0) return;
        moved = hs.get(dst).fill(hs.get(src).drain(new FluidStack(Fluids.WATER, moved), IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
        n.flow = moved;
        // Sens : chaque tronçon pointe vers son voisin le plus proche du réservoir qui se remplit
        BlockPos target = n.ends.get(Math.min(dst, n.ends.size() - 1)).pos();
        Map<Long, Integer> dist = new HashMap<>();
        ArrayDeque<Long> q = new ArrayDeque<>();
        for (Direction d : Direction.values()) { long p = target.relative(d).asLong(); if (n.pipes.contains(p)) { dist.put(p, 0); q.add(p); n.dir.put(p, d.getOpposite().ordinal()); } }
        while (!q.isEmpty()) {
            long c = q.poll(); BlockPos cp = BlockPos.of(c);
            for (Direction d : Direction.values()) {
                long nb = cp.relative(d).asLong();
                if (n.pipes.contains(nb) && !dist.containsKey(nb)) { dist.put(nb, dist.get(c) + 1); n.dir.put(nb, d.getOpposite().ordinal()); q.add(nb); }
            }
        }
    }
}
