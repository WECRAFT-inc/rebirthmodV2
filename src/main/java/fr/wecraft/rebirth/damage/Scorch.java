package fr.wecraft.rebirth.damage;

import java.util.HashMap;
import java.util.Map;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Blocs noircis par le feu : chaque foyer noircit le sol sous lui et les parois voisines. La suie reste visible tant
 * qu'on n'a pas réparé (trousse à outils, accroupi : une zone de 3 × 3 × 3 par lot de pièces de rechange).
 * Niveau 1 à 3 : la suie s'épaissit tant que le feu dure.
 */
public final class Scorch extends SavedData {
    private static final String NAME = "rebirth_scorch";
    public static final int MAX_BLOCKS = 6000;
    private final Map<String, Long2ByteMap> byDim = new HashMap<>();
    private boolean dirtySync = true;

    private static Scorch cached; private static MinecraftServer cachedServer;
    public static Scorch get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Scorch::new, Scorch::load), NAME);
        cachedServer = server;
        return cached;
    }

    private Long2ByteMap map(String dim) { return byDim.computeIfAbsent(dim, k -> new Long2ByteOpenHashMap()); }
    private static String dim(ServerLevel l) { return l.dimension().location().toString(); }

    /** Noircit un bloc solide (sans effet sur l'air ou le feu lui-même). */
    public void scorch(ServerLevel level, BlockPos pos, int add) {
        var st = level.getBlockState(pos);
        if (st.isAir() || fr.wecraft.rebirth.fire.ShipFires.isFire(st) || !st.isSolidRender(level, pos)) return;
        Long2ByteMap m = map(dim(level));
        if (!m.containsKey(pos.asLong()) && m.size() >= MAX_BLOCKS) return;
        int v = Math.min(3, m.getOrDefault(pos.asLong(), (byte) 0) + add);
        if (m.put(pos.asLong(), (byte) v) != v) { setDirty(); dirtySync = true; }
    }

    public boolean scorched(ServerLevel level, BlockPos pos) {
        Long2ByteMap m = byDim.get(dim(level));
        return m != null && m.containsKey(pos.asLong());
    }

    /** Nettoie la suie dans un cube de rayon r autour de pos. Renvoie le nombre de blocs nettoyés. */
    public int clean(ServerLevel level, BlockPos pos, int r) {
        Long2ByteMap m = byDim.get(dim(level));
        if (m == null) return 0;
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) if (m.remove(p.asLong()) != m.defaultReturnValue()) n++;
        if (n > 0) { setDirty(); dirtySync = true; }
        return n;
    }

    public int count() { int n = 0; for (Long2ByteMap m : byDim.values()) n += m.size(); return n; }

    /** Bloc cassé ou remplacé : sa suie disparaît avec lui. */
    public void forget(ServerLevel level, BlockPos pos) {
        Long2ByteMap m = byDim.get(dim(level));
        if (m != null && m.containsKey(pos.asLong())) { m.remove(pos.asLong()); setDirty(); dirtySync = true; }
    }

    // ---------------------------------------------------------------- réseau

    public record Sync(long[] pos, byte[] lvl) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(RebirthMod.id("scorch"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.of((buf, s) -> {
            net.minecraft.network.VarInt.write(buf, s.pos.length);
            for (int i = 0; i < s.pos.length; i++) { buf.writeLong(s.pos[i]); buf.writeByte(s.lvl[i]); }
        }, buf -> {
            int n = Math.min(MAX_BLOCKS, net.minecraft.network.VarInt.read(buf));
            long[] p = new long[n]; byte[] l = new byte[n];
            for (int i = 0; i < n; i++) { p[i] = buf.readLong(); l[i] = buf.readByte(); }
            return new Sync(p, l);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private Sync payload(String dim) {
        Long2ByteMap m = byDim.get(dim);
        if (m == null) return new Sync(new long[0], new byte[0]);
        long[] p = new long[m.size()]; byte[] l = new byte[m.size()];
        int i = 0;
        for (var e : m.long2ByteEntrySet()) { p[i] = e.getLongKey(); l[i] = e.getByteValue(); i++; }
        return new Sync(p, l);
    }

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        Scorch s = get(server);
        boolean periodic = server.getTickCount() % 200 == 13;
        if (!s.dirtySync && !periodic) return;
        if (s.dirtySync && server.getTickCount() % 20 != 0) return; // au plus une fois par seconde
        s.dirtySync = false;
        for (ServerLevel lv : server.getAllLevels()) {
            if (lv.players().isEmpty()) continue;
            Sync p = s.payload(dim(lv));
            if (periodic && p.pos.length == 0 && !s.byDim.containsKey(dim(lv))) continue;
            for (ServerPlayer sp : lv.players()) PacketDistributor.sendToPlayer(sp, p);
        }
    }

    // ---------------------------------------------------------------- sauvegarde

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        CompoundTag d = new CompoundTag();
        for (var e : byDim.entrySet()) {
            long[] p = new long[e.getValue().size()]; byte[] l = new byte[p.length];
            int i = 0;
            for (var x : e.getValue().long2ByteEntrySet()) { p[i] = x.getLongKey(); l[i] = x.getByteValue(); i++; }
            CompoundTag t = new CompoundTag(); t.putLongArray("p", p); t.putByteArray("l", l);
            d.put(e.getKey(), t);
        }
        tag.put("dims", d);
        return tag;
    }

    static Scorch load(CompoundTag tag, HolderLookup.Provider reg) {
        Scorch s = new Scorch();
        CompoundTag d = tag.getCompound("dims");
        for (String k : d.getAllKeys()) {
            CompoundTag t = d.getCompound(k);
            long[] p = t.getLongArray("p"); byte[] l = t.getByteArray("l");
            Long2ByteMap m = s.map(k);
            for (int i = 0; i < p.length && i < l.length; i++) m.put(p[i], l[i]);
        }
        return s;
    }
}
