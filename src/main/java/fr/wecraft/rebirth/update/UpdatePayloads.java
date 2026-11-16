package fr.wecraft.rebirth.update;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquets de mise à jour : stables d'une version à l'autre (canal facultatif « update »). */
public final class UpdatePayloads {
    private UpdatePayloads() {}

    /** Serveur → client : version du serveur et empreinte de son .jar. */
    public record Offer(String version, String sha256, int size) implements CustomPacketPayload {
        public static final Type<Offer> TYPE = new Type<>(RebirthMod.id("update_offer"));
        public static final StreamCodec<ByteBuf, Offer> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Offer::version, ByteBufCodecs.stringUtf8(80), Offer::sha256,
                ByteBufCodecs.VAR_INT, Offer::size, Offer::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client → serveur : envoyez-moi le .jar à partir de cet octet. */
    public record Request(String sha256, int from) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(RebirthMod.id("update_request"));
        public static final StreamCodec<ByteBuf, Request> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(80), Request::sha256, ByteBufCodecs.VAR_INT, Request::from, Request::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Serveur → client : un morceau du .jar. */
    public record Chunk(int offset, int total, byte[] data) implements CustomPacketPayload {
        public static final Type<Chunk> TYPE = new Type<>(RebirthMod.id("update_chunk"));
        public static final StreamCodec<ByteBuf, Chunk> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Chunk::offset, ByteBufCodecs.VAR_INT, Chunk::total,
                ByteBufCodecs.byteArray(1 << 20), Chunk::data, Chunk::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
