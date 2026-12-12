package fr.wecraft.rebirth.airlock;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Réglage d'un kit de sas (écran client → serveur). */
public record AirlockKitPayload(boolean main, int w, int h, int d, int shape) implements CustomPacketPayload {
    public static final Type<AirlockKitPayload> TYPE = new Type<>(RebirthMod.id("airlock_kit"));
    public static final StreamCodec<FriendlyByteBuf, AirlockKitPayload> CODEC = StreamCodec.ofMember(AirlockKitPayload::write, AirlockKitPayload::read);

    private void write(FriendlyByteBuf b) { b.writeBoolean(main); b.writeVarInt(w); b.writeVarInt(h); b.writeVarInt(d); b.writeVarInt(shape); }
    private static AirlockKitPayload read(FriendlyByteBuf b) { return new AirlockKitPayload(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()); }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(AirlockKitPayload p, Player player) {
        ItemStack st = player.getItemInHand(p.main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (st.getItem() instanceof AirlockKitItem) AirlockKitItem.setDims(st, p.w, p.h, p.d, p.shape);
    }
}
