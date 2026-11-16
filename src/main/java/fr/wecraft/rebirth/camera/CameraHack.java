package fr.wecraft.rebirth.camera;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Piratage du flux d'une caméra : boîtier d'intrusion sur la caméra, puis rester à côté (accroupi, sans bouger loin)
 * pendant le transfert. Le flux reste ensuite accessible en continu depuis la puce (onglet Caméras).
 * A.T.L.A.S. peut repérer l'accès et le consigner au journal de sécurité.
 */
public final class CameraHack {
    private CameraHack() {}

    private static final String TAG = "rebirth_hacked_cams";
    private static final int TICKS = 240;

    private record Session(BlockPos pos, String cam, long start) {}
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    /** Joueur → caméra regardée dans la puce. */
    static final Map<UUID, String> WATCH = new HashMap<>();

    /* ------------------------------------------------------------ paquets */

    public record Cams(String json) implements CustomPacketPayload {
        public static final Type<Cams> TYPE = new Type<>(RebirthMod.id("chip_cams"));
        public static final StreamCodec<ByteBuf, Cams> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(8192), Cams::json, Cams::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Frame(String id, int w, int h, byte[] px) implements CustomPacketPayload {
        public static final Type<Frame> TYPE = new Type<>(RebirthMod.id("chip_cam_frame"));
        public static final StreamCodec<ByteBuf, Frame> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Frame::id, ByteBufCodecs.VAR_INT, Frame::w,
                ByteBufCodecs.VAR_INT, Frame::h, ByteBufCodecs.BYTE_ARRAY, Frame::px, Frame::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Watch(String id) implements CustomPacketPayload {
        public static final Type<Watch> TYPE = new Type<>(RebirthMod.id("chip_cam_watch"));
        public static final StreamCodec<ByteBuf, Watch> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Watch::id, Watch::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /* ------------------------------------------------------------ piratage */

    public static void start(ServerPlayer p, BlockPos pos) {
        if (!(p.level().getBlockEntity(pos) instanceof CameraBlockEntity cam) || cam.id().isEmpty()) return;
        if (hacked(p).contains(cam.id())) { p.displayClientMessage(Component.literal("Flux de " + cam.name() + " déjà détourné vers votre puce.").withStyle(ChatFormatting.GRAY), true); return; }
        SESSIONS.put(p.getUUID(), new Session(pos.immutable(), cam.id(), p.level().getGameTime()));
        p.level().playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, .4f, 1.6f);
        p.displayClientMessage(Component.literal("Raccordement au boîtier de " + cam.name() + "… restez à côté.").withStyle(ChatFormatting.DARK_GREEN), true);
    }

    public static List<String> hacked(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        for (Tag t : p.getPersistentData().getList(TAG, Tag.TAG_STRING)) out.add(t.getAsString());
        return out;
    }

    private static void add(ServerPlayer p, String id) {
        ListTag l = p.getPersistentData().getList(TAG, Tag.TAG_STRING);
        l.add(StringTag.valueOf(id));
        while (l.size() > 20) l.remove(0);
        p.getPersistentData().put(TAG, l);
    }

    public static void onTick(ServerTickEvent.Post e) {
        if (SESSIONS.isEmpty()) return;
        MinecraftServer server = e.getServer();
        for (var it = SESSIONS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            Session s = en.getValue();
            if (p == null) { it.remove(); continue; }
            if (p.distanceToSqr(s.pos.getCenter()) > 3.5 * 3.5 || !(p.level().getBlockEntity(s.pos) instanceof CameraBlockEntity cam)) {
                p.displayClientMessage(Component.literal("Piratage interrompu : vous vous êtes éloigné de la caméra.").withStyle(ChatFormatting.RED), true);
                it.remove(); continue;
            }
            long t = p.level().getGameTime() - s.start;
            if (t % 10 == 0) p.displayClientMessage(Component.literal(String.format("Détournement du flux %s : %d %%", cam.name(), t * 100 / TICKS)).withStyle(ChatFormatting.GREEN), true);
            if (t % 30 == 0) p.level().playSound(null, s.pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, .15f, 1.8f);
            if (t < TICKS) continue;
            it.remove();
            add(p, cam.id());
            p.displayClientMessage(Component.literal("Flux de " + cam.name() + " détourné : visible dans votre puce (onglet Caméras).").withStyle(ChatFormatting.GREEN), true);
            sendList(p);
            if (p.getRandom().nextFloat() < 0.35f) {
                var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
                if (svc != null && svc.link() != null) svc.link().event("A.T.L.A.S.", "Accès non autorisé détecté sur le flux de " + cam.name() + " (" + cam.id() + ").", "crit");
            }
        }
    }

    public static void sendList(ServerPlayer p) {
        JsonArray a = new JsonArray();
        for (String id : hacked(p)) {
            CameraBlockEntity c = Cameras.find(id);
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("name", c == null ? id : c.name());
            o.addProperty("ok", c != null);
            a.add(o);
        }
        PacketDistributor.sendToPlayer(p, new Cams(a.toString()));
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sendList(p); }
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { WATCH.remove(e.getEntity().getUUID()); SESSIONS.remove(e.getEntity().getUUID()); }

    /** La puce demande le flux d'une caméra (vide : arrêt). */
    public static void watch(ServerPlayer p, String id) {
        if (id.isEmpty() || !hacked(p).contains(id)) WATCH.remove(p.getUUID());
        else WATCH.put(p.getUUID(), id);
    }

    /** Envoie une image fraîche aux puces qui regardent cette caméra. */
    static void deliver(MinecraftServer server, String id, byte[] px) {
        for (var en : WATCH.entrySet()) {
            if (!en.getValue().equals(id)) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p != null) PacketDistributor.sendToPlayer(p, new Frame(id, CameraRender.W, CameraRender.H, px));
        }
    }

    static List<String> watched() { return new ArrayList<>(new java.util.LinkedHashSet<>(WATCH.values())); }
}
