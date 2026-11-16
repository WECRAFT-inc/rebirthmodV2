package fr.wecraft.rebirth.space;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur → client : état du saut hyperespace.
 * @param elapsedMillis temps déjà écoulé depuis le début du saut (pour les joueurs qui arrivent en cours de route)
 * @param axis          direction de déplacement du vaisseau (centre du tunnel)
 */
public record HyperspacePayload(boolean active, int durationSeconds, long elapsedMillis, Direction axis) implements CustomPacketPayload {
    public static final Type<HyperspacePayload> TYPE = new Type<>(RebirthMod.id("hyperspace"));
    public static final StreamCodec<FriendlyByteBuf, HyperspacePayload> CODEC = StreamCodec.ofMember(HyperspacePayload::write, HyperspacePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeVarInt(durationSeconds);
        buf.writeVarLong(elapsedMillis);
        buf.writeEnum(axis);
    }

    private static HyperspacePayload read(FriendlyByteBuf buf) {
        return new HyperspacePayload(buf.readBoolean(), buf.readVarInt(), buf.readVarLong(), buf.readEnum(Direction.class));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
