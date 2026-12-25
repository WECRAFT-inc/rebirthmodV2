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

    /** Carton d'un monde, pour ceux qui y sont : son nom seul tant que le terrain n'est pas analysé ; sa fiche ensuite. neuf : l'analyse vient de finir. */
    public record Arrivee(String monde, boolean connu, boolean neuf) implements CustomPacketPayload {
        public static final Type<Arrivee> TYPE = new Type<>(RebirthMod.id("monde_arrivee"));
        public static final StreamCodec<ByteBuf, Arrivee> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Arrivee::monde, ByteBufCodecs.BOOL, Arrivee::connu, ByteBufCodecs.BOOL, Arrivee::neuf, Arrivee::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Le petit que ce joueur porte sur l'épaule ; espèce vide : aucun. humeur : 0 tranquille, 1 inquiet, 2 joyeux, 3 endormi. holo : une projection de l'ordinateur de bord. */
    public record Epaule(int joueur, String espece, int humeur, boolean holo) implements CustomPacketPayload {
        public static final Type<Epaule> TYPE = new Type<>(RebirthMod.id("monde_epaule"));
        public static final StreamCodec<ByteBuf, Epaule> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Epaule::joueur, ByteBufCodecs.stringUtf8(64), Epaule::espece, ByteBufCodecs.VAR_INT, Epaule::humeur, ByteBufCodecs.BOOL, Epaule::holo, Epaule::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** Mondes dont le terrain a été analysé, séparés par des virgules. */
    public record Analyses(String l) implements CustomPacketPayload {
        public static final Type<Analyses> TYPE = new Type<>(RebirthMod.id("analyses"));
        public static final StreamCodec<ByteBuf, Analyses> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(8000), Analyses::l, Analyses::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** Écran des compagnons, vers le serveur : equiper, ranger, siffler, renommer, liberer, holo, voir. */
    public record Compagnie(String k, int i, String s) implements CustomPacketPayload {
        public static final Type<Compagnie> TYPE = new Type<>(RebirthMod.id("compagnie"));
        public static final StreamCodec<ByteBuf, Compagnie> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Compagnie::k, ByteBufCodecs.VAR_INT, Compagnie::i, ByteBufCodecs.stringUtf8(64), Compagnie::s, Compagnie::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** Écran des compagnons, vers le joueur : sa fiche entière. */
    public record Menagerie(net.minecraft.nbt.CompoundTag f) implements CustomPacketPayload {
        public static final Type<Menagerie> TYPE = new Type<>(RebirthMod.id("menagerie"));
        public static final StreamCodec<ByteBuf, Menagerie> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Menagerie::f, Menagerie::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Effet ponctuel : mirage, saisi, libre, sonar, aimant, rembobine, stele (n : face), espece (découverte). */
    public record Signal(String k, BlockPos pos, int n) implements CustomPacketPayload {
        public static final Type<Signal> TYPE = new Type<>(RebirthMod.id("monde_signal"));
        public static final StreamCodec<ByteBuf, Signal> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Signal::k, BlockPos.STREAM_CODEC, Signal::pos, ByteBufCodecs.VAR_INT, Signal::n, Signal::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
