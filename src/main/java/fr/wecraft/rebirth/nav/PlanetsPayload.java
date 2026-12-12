package fr.wecraft.rebirth.nav;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur → client : planètes visibles dans l'espace (système actuel), pour le rendu. */
/** here : planète où se trouve le joueur (ciel vu depuis la surface), sinon "".
 * framed : positions dans le repère du système, à placer autour du Meridian mobile (voir ShipFrame). */
public record PlanetsPayload(String dimension, String system, List<Visual> planets, boolean framed, String here) implements CustomPacketPayload {
    public static final Type<PlanetsPayload> TYPE = new Type<>(RebirthMod.id("planets"));
    public static final StreamCodec<FriendlyByteBuf, PlanetsPayload> CODEC = StreamCodec.ofMember(PlanetsPayload::write, PlanetsPayload::read);

    /** orbit : null ou {cx, cy, cz, rayon, période (h), phase (°), inclinaison (°)}. */
    public record Visual(String id, String name, double x, double y, double z, float size, String style, int atmosphere,
                         float spin, boolean ring, boolean rethium, double[] orbit) {
        /** Position dans le système à l'instant t (s de jeu). */
        public double[] at(double t) {
            if (orbit == null) return new double[] {x, y, z};
            return NavCatalog.Orbit.at(orbit[0], orbit[1], orbit[2], orbit[3], orbit[4], orbit[5], orbit[6], t);
        }
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(dimension);
        buf.writeUtf(system);
        buf.writeBoolean(framed);
        buf.writeUtf(here == null ? "" : here);
        buf.writeVarInt(planets.size());
        for (Visual v : planets) {
            buf.writeUtf(v.id());
            buf.writeUtf(v.name());
            buf.writeDouble(v.x());
            buf.writeDouble(v.y());
            buf.writeDouble(v.z());
            buf.writeFloat(v.size());
            buf.writeUtf(v.style());
            buf.writeInt(v.atmosphere());
            buf.writeFloat(v.spin());
            buf.writeBoolean(v.ring());
            buf.writeBoolean(v.rethium());
            buf.writeBoolean(v.orbit() != null);
            if (v.orbit() != null) for (double d : v.orbit()) buf.writeDouble(d);
        }
    }

    private static PlanetsPayload read(FriendlyByteBuf buf) {
        String dim = buf.readUtf(), sys = buf.readUtf();
        boolean framed = buf.readBoolean();
        String here = buf.readUtf();
        int n = buf.readVarInt();
        List<Visual> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String id = buf.readUtf(), name = buf.readUtf();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
            float size = buf.readFloat();
            String style = buf.readUtf();
            int atm = buf.readInt();
            float spin = buf.readFloat();
            boolean ring = buf.readBoolean(), reth = buf.readBoolean();
            double[] orbit = null;
            if (buf.readBoolean()) { orbit = new double[7]; for (int k = 0; k < 7; k++) orbit[k] = buf.readDouble(); }
            list.add(new Visual(id, name, x, y, z, size, style, atm, spin, ring, reth, orbit));
        }
        return new PlanetsPayload(dim, sys, list, framed, here);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
