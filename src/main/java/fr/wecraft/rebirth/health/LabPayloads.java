package fr.wecraft.rebirth.health;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Appareils de labo : état (serveur → client) et geste du joueur (client → serveur). */
public final class LabPayloads {
    private LabPayloads() {}

    /** {@code open} : ouvre l'écran ; sinon met seulement à jour celui qui est ouvert. */
    public record State(BlockPos pos, String json, boolean open) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(RebirthMod.id("lab_state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.of((b, p) -> { b.writeBlockPos(p.pos); b.writeUtf(p.json, 1 << 17); b.writeBoolean(p.open); },
                b -> new State(b.readBlockPos(), b.readUtf(1 << 17), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Act(BlockPos pos, String json) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(RebirthMod.id("lab_act"));
        public static final StreamCodec<FriendlyByteBuf, Act> CODEC = StreamCodec.of((b, p) -> { b.writeBlockPos(p.pos); b.writeUtf(p.json, 1024); }, b -> new Act(b.readBlockPos(), b.readUtf(1024)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
