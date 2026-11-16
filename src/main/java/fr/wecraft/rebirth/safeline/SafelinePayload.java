package fr.wecraft.rebirth.safeline;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur → client : une entité est attachée (ou détachée) à une poignée SAFELINE. */
public record SafelinePayload(int entityId, boolean attached, BlockPos anchor) implements CustomPacketPayload {
    public static final Type<SafelinePayload> TYPE = new Type<>(RebirthMod.id("safeline"));
    public static final StreamCodec<FriendlyByteBuf, SafelinePayload> CODEC = StreamCodec.ofMember(SafelinePayload::write, SafelinePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBoolean(attached);
        buf.writeBlockPos(anchor);
    }

    private static SafelinePayload read(FriendlyByteBuf buf) {
        return new SafelinePayload(buf.readVarInt(), buf.readBoolean(), buf.readBlockPos());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
