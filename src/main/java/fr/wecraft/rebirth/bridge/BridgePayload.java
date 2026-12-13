package fr.wecraft.rebirth.bridge;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → serveur : action sur un poste de passerelle (pos du poste, action, argument). */
public record BridgePayload(BlockPos pos, String action, String arg) implements CustomPacketPayload {
    public static final Type<BridgePayload> TYPE = new Type<>(RebirthMod.id("bridge"));
    public static final StreamCodec<FriendlyByteBuf, BridgePayload> CODEC = StreamCodec.ofMember(BridgePayload::write, BridgePayload::read);

    private void write(FriendlyByteBuf b) { b.writeBlockPos(pos); b.writeUtf(action, 32); b.writeUtf(arg, 256); }
    private static BridgePayload read(FriendlyByteBuf b) { return new BridgePayload(b.readBlockPos(), b.readUtf(32), b.readUtf(256)); }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** Serveur → clients : condition d'alerte et pilote automatique. */
    public record State(String alert, String target, String status) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(RebirthMod.id("bridge_state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.ofMember(State::write, State::read);

        private void write(FriendlyByteBuf b) { b.writeUtf(alert); b.writeUtf(target); b.writeUtf(status); }
        private static State read(FriendlyByteBuf b) { return new State(b.readUtf(), b.readUtf(), b.readUtf()); }

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
