package fr.wecraft.rebirth.drone;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Pilotage : qui tient quel drone, et commandes reçues du client. */
public final class DronePilots {
    private DronePilots() {}

    /** Client → serveur, à chaque tick : manches, regard et action (0 rien, 1 saisir/lâcher, 2 rendre la main). */
    public record Input(float fwd, float strafe, float lift, float yaw, float pitch, byte act) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(RebirthMod.id("drone_input"));
        public static final StreamCodec<ByteBuf, Input> CODEC = StreamCodec.of((b, p) -> { b.writeFloat(p.fwd); b.writeFloat(p.strafe); b.writeFloat(p.lift); b.writeFloat(p.yaw); b.writeFloat(p.pitch); b.writeByte(p.act); },
                b -> new Input(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Serveur → client : drone piloté (identifiant d'entité), ou -1 à la fin. */
    public record View(int entity) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(RebirthMod.id("drone_view"));
        public static final StreamCodec<ByteBuf, View> CODEC = StreamCodec.of((b, p) -> b.writeInt(p.entity), b -> new View(b.readInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static final Map<UUID, DroneEntity> BY_PILOT = new HashMap<>();

    static String start(ServerPlayer p, String code) {
        DroneEntity d = DroneEntity.byCode(code);
        if (d == null || d.level() != p.level() || d.distanceToSqr(p) > DroneEntity.RANGE * DroneEntity.RANGE) return "Drone " + code + " hors de portée ou batterie vide.";
        if (d.pilot != null && !d.pilot.equals(p.getUUID())) return "Ce drone est déjà piloté.";
        stop(p, null);
        d.pilot = p.getUUID(); d.fwd = d.strafe = d.lift = 0;
        BY_PILOT.put(p.getUUID(), d);
        PacketDistributor.sendToPlayer(p, new View(d.getId()));
        return null;
    }

    static void stop(ServerPlayer p, String why) {
        if (p == null) return;
        DroneEntity d = BY_PILOT.remove(p.getUUID());
        if (d == null) return;
        d.pilot = null; d.fwd = d.strafe = d.lift = 0;
        PacketDistributor.sendToPlayer(p, new View(-1));
        if (why != null) p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.GOLD), true);
    }

    public static void forget(ServerPlayer p) { DroneEntity d = BY_PILOT.remove(p.getUUID()); if (d != null) d.pilot = null; }

    private static float unit(float v) { return Float.isFinite(v) ? Math.max(-1, Math.min(1, v)) : 0; }

    public static void input(ServerPlayer p, Input in) {
        DroneEntity d = BY_PILOT.get(p.getUUID());
        if (d == null || d.isRemoved()) return;
        d.fwd = unit(in.fwd()); d.strafe = unit(in.strafe()); d.lift = unit(in.lift());
        if (Float.isFinite(in.yaw()) && Float.isFinite(in.pitch())) { d.setYRot(in.yaw() % 360); d.setXRot(Math.max(-90, Math.min(90, in.pitch()))); }
        if (in.act() == 1) d.grab();
        else if (in.act() == 2) stop(p, null);
    }
}
