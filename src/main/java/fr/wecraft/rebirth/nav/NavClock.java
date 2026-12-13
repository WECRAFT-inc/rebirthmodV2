package fr.wecraft.rebirth.nav;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Horloge des astres (orbites, rotation des planètes, ciel des planètes), commune au serveur et au client.
 * Par défaut elle suit le temps de jeu (1 s = 1 s) ; /rebirth temps peut l'accélérer, la figer ou la faire avancer
 * pour vérifier les mouvements. temps(t) = origine + (tick − tick d'origine) / 20 × facteur.
 */
public final class NavClock {
    private NavClock() {}

    public static volatile double factor = 1, anchorTime = 0;
    public static volatile long anchorTick = 0;

    /** Temps des astres (s) au tick de jeu donné (fractionnaire pour le rendu). */
    public static double at(double gameTicks) {
        return anchorTime + (gameTicks - anchorTick) / 20.0 * factor;
    }

    public static void set(double f, long tick, double time) {
        factor = f; anchorTick = tick; anchorTime = time;
    }

    /** Serveur → clients : réglage de l'horloge des astres. */
    public record Payload(double factor, long anchorTick, double anchorTime) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(RebirthMod.id("nav_clock"));
        public static final StreamCodec<FriendlyByteBuf, Payload> CODEC = StreamCodec.ofMember(Payload::write, Payload::read);

        private void write(FriendlyByteBuf b) { b.writeDouble(factor); b.writeLong(anchorTick); b.writeDouble(anchorTime); }
        private static Payload read(FriendlyByteBuf b) { return new Payload(b.readDouble(), b.readLong(), b.readDouble()); }

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
