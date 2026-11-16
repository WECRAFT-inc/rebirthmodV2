package fr.wecraft.rebirth.chip;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Interface de puce : état (serveur → client), itinéraire GPS (serveur → client), actions (client → serveur). */
public final class ChipPayloads {
    private ChipPayloads() {}

    public record Sync(String json) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(RebirthMod.id("chip_sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 19), Sync::json, Sync::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Model(String json) implements CustomPacketPayload {
        public static final Type<Model> TYPE = new Type<>(RebirthMod.id("chip_model"));
        public static final StreamCodec<ByteBuf, Model> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 21), Model::json, Model::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Itinéraire : points (x, y, z) du sol à suivre, à plat ; vide = pas d'itinéraire. */
    public record Path(String target, String status, float[] pts) implements CustomPacketPayload {
        public static final Type<Path> TYPE = new Type<>(RebirthMod.id("chip_path"));
        private static final StreamCodec<ByteBuf, float[]> FLOATS = new StreamCodec<>() {
            @Override public float[] decode(ByteBuf b) { int n = Math.min(ByteBufCodecs.VAR_INT.decode(b), 30000); float[] f = new float[n]; for (int i = 0; i < n; i++) f[i] = b.readFloat(); return f; }
            @Override public void encode(ByteBuf b, float[] f) { ByteBufCodecs.VAR_INT.encode(b, f.length); for (float v : f) b.writeFloat(v); }
        };
        public static final StreamCodec<ByteBuf, Path> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(200), Path::target, ByteBufCodecs.stringUtf8(200), Path::status, FLOATS, Path::pts, Path::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Action(String json) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(RebirthMod.id("chip_action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(4096), Action::json, Action::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
