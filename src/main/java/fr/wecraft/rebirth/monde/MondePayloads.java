package fr.wecraft.rebirth.monde;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Messages des mondes. */
public final class MondePayloads {
    private MondePayloads() {}

    /** Jauge de la loi du lieu ; titre vide : rien à montrer. */
    public record Jauge(String titre, float v, String texte, int couleur, int alerte) implements CustomPacketPayload {
        public static final Jauge VIDE = new Jauge("", 0, "", 0, 0);
        public static final Type<Jauge> TYPE = new Type<>(RebirthMod.id("monde_jauge"));
        public static final StreamCodec<ByteBuf, Jauge> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(120), Jauge::titre, ByteBufCodecs.FLOAT, Jauge::v, ByteBufCodecs.stringUtf8(240), Jauge::texte, ByteBufCodecs.INT, Jauge::couleur, ByteBufCodecs.VAR_INT, Jauge::alerte, Jauge::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Arrivée sur un monde : carton de présentation. */
    public record Arrivee(String monde) implements CustomPacketPayload {
        public static final Type<Arrivee> TYPE = new Type<>(RebirthMod.id("monde_arrivee"));
        public static final StreamCodec<ByteBuf, Arrivee> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Arrivee::monde, Arrivee::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Le petit que ce joueur porte sur l'épaule ; espèce vide : aucun. humeur : 0 tranquille, 1 inquiet, 2 joyeux, 3 endormi. */
    public record Epaule(int joueur, String espece, int humeur) implements CustomPacketPayload {
        public static final Type<Epaule> TYPE = new Type<>(RebirthMod.id("monde_epaule"));
        public static final StreamCodec<ByteBuf, Epaule> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Epaule::joueur, ByteBufCodecs.stringUtf8(64), Epaule::espece, ByteBufCodecs.VAR_INT, Epaule::humeur, Epaule::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Effet ponctuel : mirage, saisi, libre, sonar, aimant, rembobine, stele (n : face), espece (découverte). */
    public record Signal(String k, BlockPos pos, int n) implements CustomPacketPayload {
        public static final Type<Signal> TYPE = new Type<>(RebirthMod.id("monde_signal"));
        public static final StreamCodec<ByteBuf, Signal> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Signal::k, BlockPos.STREAM_CODEC, Signal::pos, ByteBufCodecs.VAR_INT, Signal::n, Signal::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
