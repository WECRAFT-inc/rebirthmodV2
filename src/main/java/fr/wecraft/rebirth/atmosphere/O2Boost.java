package fr.wecraft.rebirth.atmosphere;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Pressurisation demandée depuis le Meridian (hors poste admin) : on ne crée pas d'air, on pousse les électrolyseurs
 * qui alimentent la pièce à un débit plus élevé (et ils consomment d'autant plus d'eau et d'énergie).
 */
public final class O2Boost {
    private O2Boost() {}

    public static final int FACTOR = 4;
    private static final long DURATION = 20L * 60 * 10;
    private static final Map<Compartment, Long> UNTIL = new WeakHashMap<>();
    private static final Map<Compartment, Long> SERVED = new WeakHashMap<>();
    /** Électrolyseurs centraux poussés (position empaquetée → fin du débit accru). */
    private static final Map<Long, Long> MACHINES = new java.util.HashMap<>();

    public static boolean machineBoosted(net.minecraft.core.BlockPos pos, long now) {
        Long u = MACHINES.get(pos.asLong());
        if (u == null) return false;
        if (u < now) { MACHINES.remove(pos.asLong()); return false; }
        return true;
    }

    /**
     * Électrolyseurs qui alimentent la pièce par les tuyaux (distribution centralisée) : on remonte depuis les bouches
     * de la pièce, à travers les réseaux, les cuves et les tuyaux directionnels.
     */
    public static java.util.List<net.minecraft.core.BlockPos> suppliers(net.minecraft.server.level.ServerLevel level, Compartment c) {
        var out = new java.util.ArrayList<net.minecraft.core.BlockPos>();
        var gn = fr.wecraft.rebirth.gasnet.GasNetworks.get(level);
        var seen = new java.util.HashSet<Long>();
        var queue = new java.util.ArrayDeque<net.minecraft.core.BlockPos>();
        for (long v : c.vents()) { queue.add(net.minecraft.core.BlockPos.of(v)); seen.add(v); }
        int budget = 96;
        while (!queue.isEmpty() && budget-- > 0) {
            var pos = queue.poll();
            if (!(level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.gasnet.GasNode node)) continue;
            for (var side : net.minecraft.core.Direction.values()) {
                if (!node.connectsGas(side)) continue;
                var n = pos.relative(side);
                var ends = new java.util.ArrayList<net.minecraft.core.BlockPos>();
                if (level.getBlockState(n).getBlock() instanceof fr.wecraft.rebirth.block.GasPipeBlock) {
                    var net = gn.networkOfPipe(level, n);
                    if (net != null) for (var e : net.endpoints) ends.add(e.pos());
                } else ends.add(n);
                for (var e : ends) {
                    if (!seen.add(e.asLong())) continue;
                    var be = level.getBlockEntity(e);
                    if (be instanceof fr.wecraft.rebirth.giant.Machines.Electrolyzer) out.add(e);
                    else if (be instanceof fr.wecraft.rebirth.giant.GiantPartBlockEntity gp && gp.coreBe() instanceof fr.wecraft.rebirth.giant.Machines.Electrolyzer el) { if (seen.add(el.getBlockPos().asLong() ^ 0x5A5A5A5AL)) out.add(el.getBlockPos()); }
                    else if (fr.wecraft.rebirth.giant.Cuves.gaz(level, e) != null) { queue.add(e); for (var q : fr.wecraft.rebirth.giant.Cuves.gaz(level, e).raccords()) if (seen.add(q.asLong())) queue.add(q); }
                    else if (be instanceof fr.wecraft.rebirth.blockentity.GasTankBlockEntity || be instanceof fr.wecraft.rebirth.blockentity.DirectionalPipeBlockEntity) queue.add(e);
                }
            }
        }
        return out;
    }

    /** Pressurisation demandée : tous les électrolyseurs qui desservent la pièce passent en débit accru. Renvoie leur nombre. */
    public static int boostSuppliers(net.minecraft.server.level.ServerLevel level, Compartment c, long now) {
        int n = 0;
        for (var p : suppliers(level, c)) { MACHINES.put(p.asLong(), now + DURATION); n++; }
        return n;
    }

    public static void start(Compartment c, long now) { UNTIL.put(c, now + DURATION); }

    public static void stop(Compartment c) { UNTIL.remove(c); }

    public static boolean active(Compartment c, long now) {
        Long u = UNTIL.get(c);
        if (u == null) return false;
        if (u < now) { UNTIL.remove(c); return false; }
        return true;
    }

    /** Un électrolyseur signale qu'il alimente cette pièce. */
    public static void served(Compartment c, long now) { SERVED.put(c, now); }

    /** Un électrolyseur a-t-il alimenté (ou tenté d'alimenter) cette pièce dans les 10 dernières secondes ? */
    public static boolean hasSupply(Compartment c, long now) {
        Long t = SERVED.get(c);
        return t != null && now - t < 200;
    }
}
