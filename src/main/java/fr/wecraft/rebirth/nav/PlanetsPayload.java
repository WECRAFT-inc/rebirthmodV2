package fr.wecraft.rebirth.nav;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur → client : planètes visibles dans l'espace (système actuel), pour le rendu. */
/** framed : positions dans le repère du système, à placer autour du Meridian mobile (voir ShipFrame). */
public record PlanetsPayload(String dimension, String system, List<Visual> planets, boolean framed) implements CustomPacketPayload {
    public static final Type<PlanetsPayload> TYPE = new Type<>(RebirthMod.id("planets"));
    public static final StreamCodec<FriendlyByteBuf, PlanetsPayload> CODEC = StreamCodec.ofMember(PlanetsPayload::write, PlanetsPayload::read);

    public record Visual(String id, String name, double x, double y, double z, float size, String style, int atmosphere,
                         float spin, boolean ring, boolean rethium) {}

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(dimension);
        buf.writeUtf(system);
        buf.writeBoolean(framed);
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
        }
    }

    private static PlanetsPayload read(FriendlyByteBuf buf) {
        String dim = buf.readUtf(), sys = buf.readUtf();
        boolean framed = buf.readBoolean();
        int n = buf.readVarInt();
        List<Visual> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Visual(buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
                    buf.readUtf(), buf.readInt(), buf.readFloat(), buf.readBoolean(), buf.readBoolean()));
        }
        return new PlanetsPayload(dim, sys, list, framed);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
