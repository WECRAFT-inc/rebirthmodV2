package fr.wecraft.rebirth.screen;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Messages réseau des écrans et ordinateurs. */
public final class ScreenPayloads {

    /** Serveur → client : adresse de lecture seule des écrans (vide = pas d'ordinateur de bord). */
    public record DisplayUrl(String url) implements CustomPacketPayload {
        public static final Type<DisplayUrl> TYPE = new Type<>(RebirthMod.id("display_url"));
        public static final StreamCodec<ByteBuf, DisplayUrl> CODEC = ByteBufCodecs.stringUtf8(2048).map(DisplayUrl::new, DisplayUrl::url);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Serveur → client : ouvrir l'ordinateur (console personnelle + état des relais). */
    public record OpenComputer(BlockPos pos, String url, String mode, String page, String text, int relays, int screens)
            implements CustomPacketPayload {
        public static final Type<OpenComputer> TYPE = new Type<>(RebirthMod.id("open_computer"));
        public static final StreamCodec<ByteBuf, OpenComputer> CODEC = StreamCodec.of((buf, p) -> {
            BlockPos.STREAM_CODEC.encode(buf, p.pos());
            ByteBufCodecs.stringUtf8(2048).encode(buf, p.url());
            ByteBufCodecs.stringUtf8(16).encode(buf, p.mode());
            ByteBufCodecs.stringUtf8(32).encode(buf, p.page());
            ByteBufCodecs.stringUtf8(1024).encode(buf, p.text());
            ByteBufCodecs.VAR_INT.encode(buf, p.relays());
            ByteBufCodecs.VAR_INT.encode(buf, p.screens());
        }, buf -> new OpenComputer(BlockPos.STREAM_CODEC.decode(buf), ByteBufCodecs.stringUtf8(2048).decode(buf), ByteBufCodecs.stringUtf8(16).decode(buf),
                ByteBufCodecs.stringUtf8(32).decode(buf), ByteBufCodecs.stringUtf8(1024).decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client → serveur : mode des relais reliés à l'ordinateur (recopie : page affichée). */
    public record SetMode(BlockPos pos, String mode, String page, String text) implements CustomPacketPayload {
        public static final Type<SetMode> TYPE = new Type<>(RebirthMod.id("relay_mode"));
        public static final StreamCodec<ByteBuf, SetMode> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, SetMode::pos,
                ByteBufCodecs.stringUtf8(16), SetMode::mode,
                ByteBufCodecs.stringUtf8(32), SetMode::page,
                ByteBufCodecs.stringUtf8(1024), SetMode::text,
                SetMode::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client → serveur : ouvrir la console Meridian depuis un ordinateur Refurbished Furniture. */
    public record RequestComputer(BlockPos pos) implements CustomPacketPayload {
        public static final Type<RequestComputer> TYPE = new Type<>(RebirthMod.id("request_computer"));
        public static final StreamCodec<ByteBuf, RequestComputer> CODEC = BlockPos.STREAM_CODEC.map(RequestComputer::new, RequestComputer::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private ScreenPayloads() {}

    /** Serveur → client : ouvrir le réglage d'un relais d'écran. */
    public record OpenRelay(BlockPos pos, String id, String computer, int screens, String mode, String page, String text) implements CustomPacketPayload {
        public static final Type<OpenRelay> TYPE = new Type<>(RebirthMod.id("open_relay"));
        public static final StreamCodec<ByteBuf, OpenRelay> CODEC = StreamCodec.of((buf, p) -> {
            BlockPos.STREAM_CODEC.encode(buf, p.pos()); ByteBufCodecs.stringUtf8(64).encode(buf, p.id()); ByteBufCodecs.stringUtf8(64).encode(buf, p.computer());
            ByteBufCodecs.VAR_INT.encode(buf, p.screens()); ByteBufCodecs.stringUtf8(16).encode(buf, p.mode()); ByteBufCodecs.stringUtf8(32).encode(buf, p.page());
            ByteBufCodecs.stringUtf8(1024).encode(buf, p.text());
        }, buf -> new OpenRelay(BlockPos.STREAM_CODEC.decode(buf), ByteBufCodecs.stringUtf8(64).decode(buf), ByteBufCodecs.stringUtf8(64).decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.stringUtf8(16).decode(buf), ByteBufCodecs.stringUtf8(32).decode(buf), ByteBufCodecs.stringUtf8(1024).decode(buf)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client → serveur : réglage d'un relais (depuis le relais lui-même). */
    public record SetRelay(BlockPos pos, String mode, String page, String text) implements CustomPacketPayload {
        public static final Type<SetRelay> TYPE = new Type<>(RebirthMod.id("set_relay"));
        public static final StreamCodec<ByteBuf, SetRelay> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, SetRelay::pos, ByteBufCodecs.stringUtf8(16), SetRelay::mode,
                ByteBufCodecs.stringUtf8(32), SetRelay::page, ByteBufCodecs.stringUtf8(1024), SetRelay::text, SetRelay::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void handleSetRelay(net.minecraft.server.level.ServerPlayer p, SetRelay m) {
        if (p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(m.pos())) > 8 * 8 && !fr.wecraft.rebirth.nav.SableCompat.onSubLevel(p.level(), net.minecraft.world.phys.Vec3.atCenterOf(m.pos()))) return;
        if (p.level().getBlockEntity(m.pos()) instanceof ScreenRelayBlockEntity r) r.setMode(m.mode(), m.page(), m.text(), p.getUUID().toString());
    }
}
