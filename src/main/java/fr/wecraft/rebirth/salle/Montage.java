package fr.wecraft.rebirth.salle;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur → client : blocs qui quittent le cœur d'une colonie pour gagner leur place ; ils y sont posés VOL ticks plus tard. */
public record Montage(BlockPos coeur, long[] cases, int[] etats) implements CustomPacketPayload {
    public static final int VOL = 18;
    public static final Type<Montage> TYPE = new Type<>(RebirthMod.id("montage"));
    public static final StreamCodec<FriendlyByteBuf, Montage> CODEC = StreamCodec.of((b, m) -> { b.writeBlockPos(m.coeur); b.writeLongArray(m.cases); b.writeVarIntArray(m.etats); }, b -> new Montage(b.readBlockPos(), b.readLongArray(), b.readVarIntArray()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
