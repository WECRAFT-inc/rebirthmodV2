package fr.wecraft.rebirth.camera;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Textures des blocs pour les caméras. Le serveur n'a pas les images du jeu : il demande aux clients connectés
 * (qui les ont) un échantillon 16 × 16 du dessus, du dessous et du côté de chaque bloc vu par une caméra, puis
 * les garde dans le monde. En attendant, la caméra utilise la couleur de carte du bloc.
 */
public final class CamTextures {
    private CamTextures() {}

    public static final int UP = 0, DOWN = 1, SIDE = 2;
    /** Bloc → 3 faces × 256 pixels ARVB (alpha 0 = transparent). */
    private static final Map<Block, int[][]> TEX = new ConcurrentHashMap<>();
    private static final Set<Block> MISSING = ConcurrentHashMap.newKeySet();
    private static final Map<Block, Long> ASKED = new ConcurrentHashMap<>();
    private static boolean loaded, dirty;
    private static int rr;

    public record Need(List<String> ids) implements CustomPacketPayload {
        public static final Type<Need> TYPE = new Type<>(RebirthMod.id("cam_tex_need"));
        public static final StreamCodec<ByteBuf, Need> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(128).apply(ByteBufCodecs.list(64)), Need::ids, Need::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Réponse d'un client : un bloc, ses trois faces (3 × 256 entiers ARVB). */
    public record Data(String id, int[] px) implements CustomPacketPayload {
        public static final Type<Data> TYPE = new Type<>(RebirthMod.id("cam_tex_data"));
        public static final StreamCodec<ByteBuf, Data> CODEC = StreamCodec.of((buf, d) -> {
            ByteBufCodecs.stringUtf8(128).encode(buf, d.id);
            for (int i = 0; i < 768; i++) buf.writeInt(i < d.px.length ? d.px[i] : 0);
        }, buf -> {
            String id = ByteBufCodecs.stringUtf8(128).decode(buf);
            int[] px = new int[768];
            for (int i = 0; i < 768; i++) px[i] = buf.readInt();
            return new Data(id, px);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Texel ARVB de la face d'un bloc en (u, v) ∈ [0,1[, ou 0 si la texture n'est pas encore connue. */
    public static int texel(Block b, Direction face, double u, double v) {
        int[][] t = TEX.get(b);
        if (t == null) { MISSING.add(b); return 0; }
        int[] f = t[face == Direction.UP ? UP : face == Direction.DOWN ? DOWN : SIDE];
        int x = Math.min(15, Math.max(0, (int) (u * 16))), y = Math.min(15, Math.max(0, (int) (v * 16)));
        return f[y * 16 + x];
    }

    public static void receive(ServerPlayer from, Data d) {
        ResourceLocation id = ResourceLocation.tryParse(d.id);
        if (id == null) return;
        Block b = BuiltInRegistries.BLOCK.get(id);
        if (!ASKED.containsKey(b)) return;          // seulement ce qui a été demandé
        int[][] t = new int[3][256];
        for (int f = 0; f < 3; f++) System.arraycopy(d.px, f * 256, t[f], 0, 256);
        TEX.put(b, t);
        ASKED.remove(b); MISSING.remove(b);
        dirty = true;
    }

    private static Path file(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("rebirth_cam_textures.dat"); }

    private static void load(MinecraftServer s) {
        loaded = true;
        try {
            Path f = file(s);
            if (!Files.exists(f)) return;
            CompoundTag root = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
            for (String k : root.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(k);
                int[] all = root.getIntArray(k);
                if (id == null || all.length != 768 || !BuiltInRegistries.BLOCK.containsKey(id)) continue;
                int[][] t = new int[3][256];
                for (int f2 = 0; f2 < 3; f2++) System.arraycopy(all, f2 * 256, t[f2], 0, 256);
                TEX.put(BuiltInRegistries.BLOCK.get(id), t);
            }
            RebirthMod.LOGGER.info("Caméras : {} textures de blocs chargées", TEX.size());
        } catch (Exception e) { RebirthMod.LOGGER.warn("Caméras : textures illisibles", e); }
    }

    private static void save(MinecraftServer s) {
        dirty = false;
        try {
            CompoundTag root = new CompoundTag();
            for (var e : TEX.entrySet()) {
                int[] all = new int[768];
                for (int f = 0; f < 3; f++) System.arraycopy(e.getValue()[f], 0, all, f * 256, 256);
                root.putIntArray(BuiltInRegistries.BLOCK.getKey(e.getKey()).toString(), all);
            }
            NbtIo.writeCompressed(root, file(s));
        } catch (Exception e) { RebirthMod.LOGGER.warn("Caméras : textures non enregistrées", e); }
    }

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (!loaded) load(s);
        if (s.getTickCount() % 40 != 0) return;
        if (dirty && s.getTickCount() % 1200 == 0) save(s);
        if (MISSING.isEmpty()) return;
        List<ServerPlayer> ps = s.getPlayerList().getPlayers();
        if (ps.isEmpty()) return;
        long now = System.currentTimeMillis();
        List<String> ask = new ArrayList<>();
        for (Block b : MISSING) {
            Long t = ASKED.get(b);
            if (t != null && now - t < 30_000) continue;
            ASKED.put(b, now);
            ask.add(BuiltInRegistries.BLOCK.getKey(b).toString());
            if (ask.size() >= 64) break;
        }
        if (ask.isEmpty()) return;
        ServerPlayer p = ps.get(rr++ % ps.size());
        PacketDistributor.sendToPlayer(p, new Need(ask));
    }

    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppingEvent e) { if (dirty) save(e.getServer()); loaded = false; TEX.clear(); }

    @Nullable public static int[][] get(Block b) { return TEX.get(b); }
}
