package fr.wecraft.rebirth.gasnet;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.chem.GasMix;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/**
 * Réseaux de tuyaux de gaz d'une dimension. Un réseau = un ensemble de tuyaux reliés + les volumes (pièces, cuves,
 * ports de machines) branchés dessus. Les tuyaux sont passifs : à chaque échange (toutes les 5 ticks) les pressions
 * s'égalisent partiellement et les compositions se brassent. Seules les machines (tuyau directionnel, compresseurs...)
 * déplacent le gaz contre la pression. Le gaz est conservé exactement, sauf vers un réservoir infini (le vide).
 */
public final class GasNetworks {
    public static final int EXCHANGE_INTERVAL = 5;
    private static final Map<ResourceKey<Level>, GasNetworks> BY_LEVEL = new HashMap<>();

    private final LongSet nodes = new LongOpenHashSet();
    private final List<Network> networks = new ArrayList<>();
    private boolean dirty = true;

    public record Endpoint(BlockPos pos, Direction side) {}

    public static final class Network {
        public final LongSet pipes = new LongOpenHashSet();
        public final List<Endpoint> endpoints = new ArrayList<>();
    }

    public static GasNetworks get(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level.dimension(), k -> new GasNetworks());
    }

    public static void clearAll() {
        BY_LEVEL.clear();
    }

    public void register(BlockPos pos) {
        if (nodes.add(pos.asLong())) dirty = true;
    }

    public void unregister(BlockPos pos) {
        if (nodes.remove(pos.asLong())) dirty = true;
    }

    public void markDirty() {
        dirty = true;
    }

    public List<Network> networks(ServerLevel level) {
        if (dirty) rebuild(level);
        return networks;
    }

    // ------------------------------------------------------------------ topologie

    /** Vrai si un tuyau ou un autre nœud est raccordé à la face {@code side} du bloc en {@code pos}. */
    public static boolean isConnected(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos n = pos.relative(side);
        if (level.getBlockState(n).getBlock() instanceof GasPipeBlock) return true;
        return level.getBlockEntity(n) instanceof GasNode node && node.connectsGas(side.getOpposite());
    }

    @Nullable
    private static GasNode node(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        return level.getBlockEntity(pos) instanceof GasNode n ? n : null;
    }

    private void rebuild(ServerLevel level) {
        dirty = false;
        networks.clear();
        LongSet visitedPipes = new LongOpenHashSet();
        Set<String> directPairs = new java.util.HashSet<>();
        for (long l : nodes.toLongArray()) {
            BlockPos pos = BlockPos.of(l);
            GasNode node = node(level, pos);
            if (node == null) {
                if (level.isLoaded(pos)) nodes.remove(l);
                continue;
            }
            for (Direction side : Direction.values()) {
                if (!node.connectsGas(side)) continue;
                BlockPos n = pos.relative(side);
                if (!level.isLoaded(n)) continue;
                if (level.getBlockState(n).getBlock() instanceof GasPipeBlock) {
                    if (fr.wecraft.rebirth.netview.PipeBlocks.isBlocked(level, n)) continue;
                    if (!visitedPipes.contains(n.asLong())) networks.add(flood(level, n, visitedPipes));
                } else {
                    GasNode other = node(level, n);
                    if (other != null && other.connectsGas(side.getOpposite())) {
                        // Deux nœuds collés : petit réseau à deux extrémités (compté une seule fois)
                        long a = pos.asLong(), b = n.asLong();
                        String key = Math.min(a, b) + ":" + Math.max(a, b);
                        if (directPairs.add(key)) {
                            Network net = new Network();
                            net.endpoints.add(new Endpoint(pos, side));
                            net.endpoints.add(new Endpoint(n, side.getOpposite()));
                            networks.add(net);
                        }
                    }
                }
            }
        }
    }

    private static Network flood(ServerLevel level, BlockPos start, LongSet visited) {
        Network net = new Network();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start.asLong());
        int limit = 50_000;
        while (!queue.isEmpty() && limit-- > 0) {
            BlockPos p = queue.poll();
            net.pipes.add(p.asLong());
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!level.isLoaded(n)) continue;
                if (level.getBlockState(n).getBlock() instanceof GasPipeBlock) {
                    if (fr.wecraft.rebirth.netview.PipeBlocks.isBlocked(level, n)) continue;
                    if (visited.add(n.asLong())) queue.add(n);
                } else {
                    GasNode other = node(level, n);
                    if (other != null && other.connectsGas(d.getOpposite())) net.endpoints.add(new Endpoint(n, d.getOpposite()));
                }
            }
        }
        return net;
    }

    /** Réseau qui contient ce tuyau, ou null. */
    @Nullable
    public Network networkOfPipe(ServerLevel level, BlockPos pipe) {
        for (Network n : networks(level)) if (n.pipes.contains(pipe.asLong())) return n;
        return null;
    }

    /** Volumes distincts actuellement branchés sur un réseau. */
    public static List<GasHolder> holders(ServerLevel level, Network net) {
        Map<Object, GasHolder> unique = new LinkedHashMap<>();
        for (Endpoint e : net.endpoints) {
            GasNode node = node(level, e.pos());
            if (node == null) continue;
            GasHolder h = node.gasHolder(e.side());
            if (h != null) unique.putIfAbsent(h.key(), h);
        }
        return new ArrayList<>(unique.values());
    }

    // ------------------------------------------------------------------ échanges

    public void tick(ServerLevel level) {
        if (level.getGameTime() % EXCHANGE_INTERVAL != 0) return;
        for (Network net : networks(level)) {
            List<GasHolder> holders = holders(level, net);
            if (holders.size() >= 2) exchange(holders, EXCHANGE_INTERVAL / 20.0);
        }
    }

    /** Égalisation des pressions + brassage, sur {@code dt} secondes. */
    public static void exchange(List<GasHolder> holders, double dt) {
        double f = RebirthConfig.PIPE_FLOW_FRACTION.get();
        double maxFlow = RebirthConfig.PIPE_MAX_MOL_PER_SECOND.get() * dt;
        List<GasHolder> finite = new ArrayList<>();
        GasHolder ambient = null;
        for (GasHolder h : holders) {
            if (!h.infinite()) finite.add(h);
            else if (ambient == null || h.ambientPerM3().total() < ambient.ambientPerM3().total()) ambient = h;
        }
        if (finite.isEmpty()) return;

        // 1. Réservoir infini (vide spatial / atmosphère) : chaque volume tend vers sa densité
        if (ambient != null) {
            GasMix perM3 = ambient.ambientPerM3();
            double dAmb = perM3.total();
            for (GasHolder h : finite) {
                double move = f * (h.gas().total() - dAmb * h.volume());
                move = Math.max(-maxFlow, Math.min(maxFlow, move));
                if (move > 1e-9) {
                    h.gas().takeMoles(move); // perdu dans l'espace
                } else if (move < -1e-9 && dAmb > 0) {
                    GasMix in = perM3.copy();
                    in.scale(-move / dAmb);
                    h.gas().addAll(in);
                }
            }
        }

        if (finite.size() >= 2) {
            // 2. Pression : les volumes en excès cèdent du gaz (composition conservée) aux volumes en déficit
            double totalN = 0, totalV = 0;
            for (GasHolder h : finite) {
                totalN += h.gas().total();
                totalV += h.volume();
            }
            double d = totalN / totalV;
            double sumExcess = 0, sumDeficit = 0;
            double[] delta = new double[finite.size()];
            for (int i = 0; i < finite.size(); i++) {
                GasHolder h = finite.get(i);
                delta[i] = h.gas().total() - d * h.volume();
                if (delta[i] > 0) sumExcess += delta[i];
                else sumDeficit -= delta[i];
            }
            if (sumExcess > 1e-9) {
                double scale = f * Math.min(1.0, maxFlow / (f * sumExcess));
                GasMix pool = new GasMix();
                for (int i = 0; i < finite.size(); i++) {
                    if (delta[i] > 0) pool.addAll(finite.get(i).gas().takeMoles(delta[i] * scale));
                }
                double poolTotal = pool.total();
                for (int i = 0; i < finite.size(); i++) {
                    if (delta[i] < 0) {
                        double share = -delta[i] / sumDeficit;
                        finite.get(i).gas().addAll(pool.takeFraction(Math.min(1.0, share * poolTotal / Math.max(1e-12, pool.total()))));
                    }
                }
                // Reliquat d'arrondi : rendu au premier volume en déficit
                if (!pool.isEmpty()) {
                    for (int i = 0; i < finite.size(); i++) {
                        if (delta[i] < 0) {
                            finite.get(i).gas().addAll(pool);
                            break;
                        }
                    }
                }
            }

            // 3. Brassage : chaque volume échange une part de son gaz (quantité conservée, composition moyennée)
            double m = RebirthConfig.PIPE_MIXING_FRACTION.get();
            if (m > 0) {
                GasMix pool = new GasMix();
                double[] given = new double[finite.size()];
                for (int i = 0; i < finite.size(); i++) {
                    GasMix g = finite.get(i).gas();
                    GasMix part = g.takeMoles(Math.min(g.total() * m, maxFlow));
                    given[i] = part.total();
                    pool.addAll(part);
                }
                double poolTotal = pool.total();
                if (poolTotal > 0) {
                    for (int i = 0; i < finite.size(); i++) {
                        if (i == finite.size() - 1) finite.get(i).gas().addAll(pool);
                        else finite.get(i).gas().addAll(pool.takeMoles(given[i]));
                    }
                }
            }
        }
        IdentityHashMap<GasHolder, Boolean> seen = new IdentityHashMap<>();
        for (GasHolder h : finite) if (seen.put(h, true) == null) h.changed();
    }
}
