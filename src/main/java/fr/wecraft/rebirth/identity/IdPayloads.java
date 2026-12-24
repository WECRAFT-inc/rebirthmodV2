package fr.wecraft.rebirth.identity;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Messages réseau des identités (contenu en JSON). */
public final class IdPayloads {
    private IdPayloads() {}

    /** Serveur → client : nom affiché de chaque joueur pour ce client (uuid → nom). */
    public record Names(String json) implements CustomPacketPayload {
        public static final Type<Names> TYPE = new Type<>(RebirthMod.id("id_names"));
        public static final StreamCodec<ByteBuf, Names> CODEC = ByteBufCodecs.stringUtf8(262144).map(Names::new, Names::json);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Serveur → client : données d'un écran (« menu », « menu-refresh », « admin »). */
    public record Panel(String kind, String json) implements CustomPacketPayload {
        public static final Type<Panel> TYPE = new Type<>(RebirthMod.id("id_panel"));
        public static final StreamCodec<ByteBuf, Panel> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), Panel::kind, ByteBufCodecs.stringUtf8(900_000), Panel::json, Panel::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client → serveur : action d'un écran. */
    public record Action(String json) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(RebirthMod.id("id_action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = ByteBufCodecs.stringUtf8(8192).map(Action::new, Action::json);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
