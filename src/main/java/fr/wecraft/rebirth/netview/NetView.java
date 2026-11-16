package fr.wecraft.rebirth.netview;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.water.WaterNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Topologie des réseaux pour les vues du site : tuyaux de gaz (gaz dominant, sens de circulation, tronçons fermés),
 * conduites d'eau, panneaux électriques et appareils branchés. Coordonnées du plan (comme les pièces), par pont.
 */
public final class NetView {
    private NetView() {}
    private static final int MAX = 8000;

    public static JsonObject build(MinecraftServer server) {
        JsonObject decks = new JsonObject();
        int[] count = {0};
        for (ServerLevel level : server.getAllLevels()) {
            // ----- gaz
            for (GasNetworks.Network net : GasNetworks.get(level).networks(level)) {
                if (net.pipes.isEmpty()) continue;
                List<GasHolder> hs = GasNetworks.holders(level, net);
                GasMix sum = new GasMix();
                double minP = Double.MAX_VALUE; BlockPos sink = null; double maxP = -1;
                for (GasNetworks.Endpoint e : net.endpoints) {
                    if (!(level.getBlockEntity(e.pos()) instanceof GasNode n)) continue;
                    GasHolder h = n.gasHolder(e.side());
                    if (h == null) continue;
                    if (!h.infinite()) sum.addAll(h.gas().copy());
                    double p = h.pressureKPa();
                    if (p < minP) { minP = p; sink = e.pos(); }
                    maxP = Math.max(maxP, p);
                }
                String dom = dominant(sum);
                Map<Long, Integer> dir = maxP - minP > 2 && sink != null ? directions(net.pipes, sink) : Map.of();
                for (long l : net.pipes) {
                    if (count[0]++ > MAX) break;
                    BlockPos p = BlockPos.of(l);
                    JsonArray arr = entry(server, level, p, decks, "gas");
                    if (arr == null) continue;
                    JsonArray a = new JsonArray();
                    double[] xz = ShipSnapshot.planXZ(server, level, p.getX() + .5, p.getY() + .5, p.getZ() + .5);
                    a.add(r(xz[0])); a.add(r(xz[1])); a.add(dir.getOrDefault(l, -1)); a.add(dom); a.add(0); a.add(PipeBlocks.key(level, p));
                    arr.add(a);
                }
            }
            // ----- eau
            for (WaterNetworks.Net net : WaterNetworks.get(level).nets(level)) {
                for (long l : net.pipes) {
                    if (count[0]++ > MAX) break;
                    BlockPos p = BlockPos.of(l);
                    JsonArray arr = entry(server, level, p, decks, "water");
                    if (arr == null) continue;
                    JsonArray a = new JsonArray();
                    double[] xz = ShipSnapshot.planXZ(server, level, p.getX() + .5, p.getY() + .5, p.getZ() + .5);
                    a.add(r(xz[0])); a.add(r(xz[1])); a.add(net.dir.getOrDefault(l, -1)); a.add("H2O"); a.add(0); a.add(PipeBlocks.key(level, p));
                    arr.add(a);
                }
            }
        }
        // ----- tronçons fermés
        for (String k : PipeBlocks.get(server).all()) {
            String[] s = k.split("\\|");
            ServerLevel level = server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(s[0])));
            if (level == null) continue;
            BlockPos p = new BlockPos(Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3]));
            boolean water = level.getBlockState(p).getBlock() instanceof fr.wecraft.rebirth.water.WaterPipeBlock;
            JsonArray arr = entry(server, level, p, decks, water ? "water" : "gas");
            if (arr == null) continue;
            JsonArray a = new JsonArray();
            double[] xz = ShipSnapshot.planXZ(server, level, p.getX() + .5, p.getY() + .5, p.getZ() + .5);
            a.add(r(xz[0])); a.add(r(xz[1])); a.add(-1); a.add(water ? "H2O" : "?"); a.add(1); a.add(PipeBlocks.key(level, p));
            arr.add(a);
        }
        // ----- électricité
        JsonObject pw = PowerGrid.get(server).planJson(server);
        for (var e : pw.entrySet()) {
            JsonObject d = deck(decks, e.getKey());
            JsonObject src = e.getValue().getAsJsonObject();
            d.add("panels", src.get("panels")); d.add("devices", src.get("devices"));
        }
        JsonObject o = new JsonObject();
        o.add("decks", decks);
        return o;
    }

    private static double r(double v) { return Math.round(v * 10) / 10.0; }

    private static JsonObject deck(JsonObject decks, String id) {
        if (!decks.has(id)) {
            JsonObject d = new JsonObject();
            d.add("gas", new JsonArray()); d.add("water", new JsonArray()); d.add("panels", new JsonArray()); d.add("devices", new JsonArray());
            decks.add(id, d);
        }
        return decks.getAsJsonObject(id);
    }

    private static JsonArray entry(MinecraftServer server, ServerLevel level, BlockPos p, JsonObject decks, String kind) {
        String deck = ShipSnapshot.deckIdAt(server, level, p.getX() + .5, p.getY() + .5, p.getZ() + .5);
        if (deck == null) return null;
        return deck(decks, deck).getAsJsonArray(kind);
    }

    static String dominant(GasMix m) {
        if (m.isEmpty()) return "vide";
        Substance best = null; double bf = 0;
        for (Substance s : Substance.VALUES) { double f = m.fraction(s); if (f > bf) { bf = f; best = s; } }
        if (best == Substance.N2 && m.fraction(Substance.O2) > 0.15) return "AIR";
        return best == null ? "?" : best.name();
    }

    /** Chaque tronçon pointe vers son voisin le plus proche du point bas (là où va le gaz). */
    static Map<Long, Integer> directions(it.unimi.dsi.fastutil.longs.LongSet pipes, BlockPos sink) {
        Map<Long, Integer> dir = new HashMap<>(), dist = new HashMap<>();
        ArrayDeque<Long> q = new ArrayDeque<>();
        for (Direction d : Direction.values()) { long p = sink.relative(d).asLong(); if (pipes.contains(p)) { dist.put(p, 0); dir.put(p, d.getOpposite().ordinal()); q.add(p); } }
        while (!q.isEmpty()) {
            long c = q.poll(); BlockPos cp = BlockPos.of(c);
            for (Direction d : Direction.values()) {
                long nb = cp.relative(d).asLong();
                if (pipes.contains(nb) && !dist.containsKey(nb)) { dist.put(nb, dist.get(c) + 1); dir.put(nb, d.getOpposite().ordinal()); q.add(nb); }
            }
        }
        return dir;
    }
}
