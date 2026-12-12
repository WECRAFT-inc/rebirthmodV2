package fr.wecraft.rebirth.nav;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → serveur : consigne donnée au poste de pilotage en pos (poussée −0,25..1, virage −1..1). */
public record HelmPayload(BlockPos pos, double throttle, double turn) implements CustomPacketPayload {
    public static final Type<HelmPayload> TYPE = new Type<>(RebirthMod.id("helm"));
    public static final StreamCodec<FriendlyByteBuf, HelmPayload> CODEC = StreamCodec.ofMember(HelmPayload::write, HelmPayload::read);

    private void write(FriendlyByteBuf b) { b.writeBlockPos(pos); b.writeDouble(throttle); b.writeDouble(turn); }
    private static HelmPayload read(FriendlyByteBuf b) { return new HelmPayload(b.readBlockPos(), b.readDouble(), b.readDouble()); }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
