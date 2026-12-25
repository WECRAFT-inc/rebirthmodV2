package fr.wecraft.rebirth.giant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.blockentity.DirectionalPipeBlockEntity;
import fr.wecraft.rebirth.blockentity.GasTankBlockEntity;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Pièces desservies par une machine : on suit les tuyaux depuis son port jusqu'aux bouches d'aération. */
public final class PipeReach {
    private PipeReach() {}

    public static List<Compartment> rooms(ServerLevel level, BlockPos port, Direction side) {
        GasNetworks gn = GasNetworks.get(level);
        CompartmentManager cm = CompartmentManager.get(level);
        Set<Compartment> out = new LinkedHashSet<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> pipes = new ArrayDeque<>();
        BlockPos first = port.relative(side);
        if (!(level.getBlockState(first).getBlock() instanceof GasPipeBlock)) return new ArrayList<>();
        pipes.add(first);
        int budget = 64;
        while (!pipes.isEmpty() && budget-- > 0) {
            BlockPos p = pipes.poll();
            var net = gn.networkOfPipe(level, p);
            if (net == null) continue;
            for (var e : net.endpoints) {
                if (!seen.add(e.pos().asLong())) continue;
                var be = level.getBlockEntity(e.pos());
                if (be instanceof VentBlockEntity v) { if (!v.isOpen()) continue; Compartment c = cm.byVent(e.pos()); if (c != null && c.status() == Compartment.Status.SEALED) out.add(c); }
                else if (Cuves.gaz(level, e.pos()) != null) {
                    for (BlockPos c : Cuves.gaz(level, e.pos()).raccords()) for (Direction d : Direction.values()) { BlockPos n = c.relative(d); if (level.getBlockState(n).getBlock() instanceof GasPipeBlock && seen.add(n.asLong() ^ 0x5bd1e995L)) pipes.add(n); }
                }
                else if (be instanceof GasTankBlockEntity || be instanceof DirectionalPipeBlockEntity) {
                    for (Direction d : Direction.values()) {
                        BlockPos n = e.pos().relative(d);
                        if (level.getBlockState(n).getBlock() instanceof GasPipeBlock && seen.add(n.asLong() ^ 0x5bd1e995L)) pipes.add(n);
                    }
                }
            }
        }
        return new ArrayList<>(out);
    }
}
