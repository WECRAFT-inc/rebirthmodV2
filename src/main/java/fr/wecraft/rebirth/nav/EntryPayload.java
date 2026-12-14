package fr.wecraft.rebirth.nav;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur → joueurs à bord d'une navette qui plonge vers une planète : lance la cinématique d'entrée atmosphérique. */
public record EntryPayload(String planet, int atmosphere, boolean rethium, int delayTicks) implements CustomPacketPayload {
    public static final Type<EntryPayload> TYPE = new Type<>(RebirthMod.id("atmo_entry"));
    public static final StreamCodec<FriendlyByteBuf, EntryPayload> CODEC = StreamCodec.ofMember(EntryPayload::write, EntryPayload::read);

    private void write(FriendlyByteBuf b) { b.writeUtf(planet); b.writeInt(atmosphere); b.writeBoolean(rethium); b.writeVarInt(delayTicks); }
    private static EntryPayload read(FriendlyByteBuf b) { return new EntryPayload(b.readUtf(), b.readInt(), b.readBoolean(), b.readVarInt()); }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
