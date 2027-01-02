package fr.wecraft.rebirth.ascenseur;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class AscenseurPayloads {
    private AscenseurPayloads() {}
    /** Les étages d'une cabine, un par ligne : hauteur, tabulation, nom. */
    public record Etages(int id, float y, String l) implements CustomPacketPayload {
        public static final Type<Etages> TYPE = new Type<>(RebirthMod.id("ascenseur_etages"));
        public static final StreamCodec<ByteBuf, Etages> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Etages::id, ByteBufCodecs.FLOAT, Etages::y, ByteBufCodecs.stringUtf8(8000), Etages::l, Etages::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record Choix(int id, int rang) implements CustomPacketPayload {
        public static final Type<Choix> TYPE = new Type<>(RebirthMod.id("ascenseur_choix"));
        public static final StreamCodec<ByteBuf, Choix> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choix::id, ByteBufCodecs.VAR_INT, Choix::rang, Choix::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public static void choisir(ServerPlayer p, Choix c) {
        if (!(p.serverLevel().getEntity(c.id) instanceof Ascenseur a) || a.distanceToSqr(p) > 12 * 12) return; var l = a.paliers(); if (c.rang >= 0 && c.rang < l.size()) a.demander(p.serverLevel(), l.get(c.rang).y(), p);
    }
}
