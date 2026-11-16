package fr.wecraft.rebirth.pa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.meridian.MeridianService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Messages vocaux enregistrés sur le Meridian, joués par les haut-parleurs sans dépendre de Simple Voice Chat :
 * le serveur récupère l'enregistrement, lui applique l'effet intercom, l'envoie une fois à chaque client,
 * puis demande aux clients proches de le jouer à la position de chaque haut-parleur.
 */
public final class PaAudio {
    private PaAudio() {}

    /** PCM 16 bits signé, petit-boutiste, mono 16 kHz, effet intercom appliqué. */
    private static final Map<String, byte[]> CACHE = new HashMap<>();
    private static final Set<String> LOADING = new HashSet<>();
    private static final Map<String, Set<UUID>> SENT = new HashMap<>();
    private static final int CHUNK = 240_000;
    private static final double HEAR = 96;

    public record Data(String id, int index, int total, byte[] bytes) implements CustomPacketPayload {
        public static final Type<Data> TYPE = new Type<>(RebirthMod.id("pa_audio"));
        public static final StreamCodec<ByteBuf, Data> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64), Data::id, ByteBufCodecs.VAR_INT, Data::index, ByteBufCodecs.VAR_INT, Data::total,
                ByteBufCodecs.byteArray(CHUNK + 16), Data::bytes, Data::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Jouer un message : positions à plat (x, y, z, x, y, z…). */
    public record Play(String id, List<Double> pos) implements CustomPacketPayload {
        public static final Type<Play> TYPE = new Type<>(RebirthMod.id("pa_play"));
        public static final StreamCodec<ByteBuf, Play> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64), Play::id, ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list(3 * 512)), Play::pos, Play::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void prefetch(String id) {
        if (id == null || CACHE.containsKey(id) || !LOADING.add(id)) return;
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null) { LOADING.remove(id); return; }
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) { LOADING.remove(id); return; }
        svc.link().requestAudio(id).thenAccept(b64 -> {
            byte[] raw = java.util.Base64.getDecoder().decode(b64);
            short[] s16 = new short[raw.length / 2];
            for (int i = 0; i < s16.length; i++) s16[i] = (short) ((raw[2 * i] & 0xFF) | (raw[2 * i + 1] << 8));
            short[] f48 = new IntercomFilter().process(IntercomFilter.upsample3(s16));
            byte[] out = new byte[(f48.length / 3) * 2];
            for (int i = 0, j = 0; j + 1 < out.length; i += 3, j += 2) {
                short v = f48[i];
                out[j] = (byte) v;
                out[j + 1] = (byte) (v >> 8);
            }
            server.execute(() -> { CACHE.put(id, out); LOADING.remove(id); });
        }).exceptionally(t -> {
            RebirthMod.LOGGER.warn("Diffusion : message {} introuvable ({})", id, t.getMessage());
            server.execute(() -> LOADING.remove(id));
            return null;
        });
    }

    /** Joue le message sur ces haut-parleurs (niveau, centre, id). Renvoie false s'il n'est pas encore chargé. */
    public static boolean play(String id, List<Object[]> speakers) {
        byte[] pcm = CACHE.get(id);
        if (pcm == null) { prefetch(id); return false; }
        Map<ServerLevel, List<Double>> byLevel = new HashMap<>();
        for (Object[] sp : speakers) {
            Vec3 v = (Vec3) sp[1];
            List<Double> l = byLevel.computeIfAbsent((ServerLevel) sp[0], k -> new ArrayList<>());
            l.add(v.x); l.add(v.y); l.add(v.z);
        }
        for (Map.Entry<ServerLevel, List<Double>> e : byLevel.entrySet()) {
            List<Double> pos = e.getValue();
            for (ServerPlayer p : e.getKey().players()) {
                boolean near = false;
                for (int i = 0; i + 2 < pos.size() && !near; i += 3)
                    near = p.distanceToSqr(pos.get(i), pos.get(i + 1), pos.get(i + 2)) < HEAR * HEAR;
                if (!near) continue;
                Set<UUID> got = SENT.computeIfAbsent(id, k -> new HashSet<>());
                if (got.add(p.getUUID())) {
                    int total = (pcm.length + CHUNK - 1) / CHUNK;
                    for (int k = 0; k < total; k++)
                        PacketDistributor.sendToPlayer(p, new Data(id, k, total, Arrays.copyOfRange(pcm, k * CHUNK, Math.min(pcm.length, (k + 1) * CHUNK))));
                }
                PacketDistributor.sendToPlayer(p, new Play(id, pos));
            }
        }
        return true;
    }

    /** Un joueur qui se reconnecte a perdu son cache. */
    public static void forget(UUID player) {
        for (Set<UUID> s : SENT.values()) s.remove(player);
    }

    public static void clear() {
        CACHE.clear();
        LOADING.clear();
        SENT.clear();
    }
}
