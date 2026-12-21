package fr.wecraft.rebirth.restraint;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquets de la contrainte (taser, menottes). */
public final class RestraintPayloads {
    private RestraintPayloads() {}

    /**
     * Serveur → clients : état d'un joueur. stun : ticks de paralysie restants ; cuffed ; leader : entité qui tient la
     * laisse (-1) ; post : poteau d'attache (Long.MIN_VALUE si aucun) ; wear : usure des menottes (0..1).
     */
    public record State(int entity, int stun, boolean cuffed, int leader, long post, float wear) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(RebirthMod.id("restraint_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::entity, ByteBufCodecs.VAR_INT, State::stun, ByteBufCodecs.BOOL, State::cuffed,
                ByteBufCodecs.INT, State::leader, ByteBufCodecs.VAR_LONG, State::post, ByteBufCodecs.FLOAT, State::wear, State::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client → serveur : le joueur menotté tente d'utiliser une clé de menottes de son inventaire. */
    public record UseKey(boolean unused) implements CustomPacketPayload {
        public static final Type<UseKey> TYPE = new Type<>(RebirthMod.id("restraint_key"));
        public static final StreamCodec<ByteBuf, UseKey> CODEC = ByteBufCodecs.BOOL.map(UseKey::new, UseKey::unused);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
