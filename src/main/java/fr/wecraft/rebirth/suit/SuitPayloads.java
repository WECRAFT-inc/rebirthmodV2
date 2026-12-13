package fr.wecraft.rebirth.suit;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Paquets de la combinaison : lampe (client → serveur), poussée du jetpack, état visible des autres. */
public final class SuitPayloads {
    private SuitPayloads() {}

    public record Lamp() implements CustomPacketPayload {
        public static final Type<Lamp> TYPE = new Type<>(RebirthMod.id("suit_lamp"));
        public static final StreamCodec<FriendlyByteBuf, Lamp> CODEC = StreamCodec.unit(new Lamp());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Thrust(double x, double y, double z) implements CustomPacketPayload {
        public static final Type<Thrust> TYPE = new Type<>(RebirthMod.id("jet_thrust"));
        public static final StreamCodec<FriendlyByteBuf, Thrust> CODEC = StreamCodec.ofMember(Thrust::write, Thrust::read);
        private void write(FriendlyByteBuf b) { b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); }
        private static Thrust read(FriendlyByteBuf b) { return new Thrust(b.readDouble(), b.readDouble(), b.readDouble()); }
        public Vec3 dir() { return new Vec3(x, y, z); }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record State(int entity, boolean lamp, boolean jetpack, boolean thrusting) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(RebirthMod.id("suit_state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.ofMember(State::write, State::read);
        private void write(FriendlyByteBuf b) { b.writeVarInt(entity); b.writeBoolean(lamp); b.writeBoolean(jetpack); b.writeBoolean(thrusting); }
        private static State read(FriendlyByteBuf b) { return new State(b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readBoolean()); }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
