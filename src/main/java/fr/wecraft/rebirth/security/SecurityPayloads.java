package fr.wecraft.rebirth.security;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Échanges des systèmes de sécurité : ouverture d'un écran côté client, action côté serveur (JSON). */
public final class SecurityPayloads {
    private SecurityPayloads() {}

    /** Ouvre un écran : « keypad », « config », « hack », « session »… */
    public record Open(String kind, BlockPos pos, String json) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(RebirthMod.id("security_open"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.of(
                (b, p) -> { b.writeUtf(p.kind); b.writeBlockPos(p.pos); b.writeUtf(p.json, 1 << 16); },
                b -> new Open(b.readUtf(), b.readBlockPos(), b.readUtf(1 << 16)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Action d'un joueur sur un dispositif (code saisi, réglage, fin de piratage…). */
    public record Action(BlockPos pos, String json) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(RebirthMod.id("security_action"));
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC = StreamCodec.of(
                (b, p) -> { b.writeBlockPos(p.pos); b.writeUtf(p.json, 1 << 14); },
                b -> new Action(b.readBlockPos(), b.readUtf(1 << 14)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
