package fr.wecraft.rebirth.network;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.gravity.GravityZone;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Serveur → client : liste complète des zones de gravité de la dimension du joueur. */
public record GravityZonesPayload(ResourceLocation dimension, List<GravityZone> zones) implements CustomPacketPayload {

    public static final Type<GravityZonesPayload> TYPE = new Type<>(RebirthMod.id("gravity_zones"));

    public static final StreamCodec<FriendlyByteBuf, GravityZonesPayload> CODEC =
            StreamCodec.ofMember(GravityZonesPayload::write, GravityZonesPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(dimension);
        buf.writeVarInt(zones.size());
        for (GravityZone z : zones) z.write(buf);
    }

    private static GravityZonesPayload read(FriendlyByteBuf buf) {
        ResourceLocation dim = buf.readResourceLocation();
        int n = buf.readVarInt();
        List<GravityZone> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(GravityZone.read(buf));
        return new GravityZonesPayload(dim, list);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
