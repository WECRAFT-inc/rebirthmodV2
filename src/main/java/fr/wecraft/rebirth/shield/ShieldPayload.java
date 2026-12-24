package fr.wecraft.rebirth.shield;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/** Serveur → clients : état du bouclier du Meridian (charge, solidité, impacts récents) et forme (box : centre puis demi-axes ; 0 = aucune). */
public record ShieldPayload(String dimension, float charge, float strength, boolean overload, List<float[]> hits, double[] box) implements CustomPacketPayload {
    public static final Type<ShieldPayload> TYPE = new Type<>(RebirthMod.id("shield"));
    public static final StreamCodec<FriendlyByteBuf, ShieldPayload> CODEC = StreamCodec.ofMember(ShieldPayload::write, ShieldPayload::read);

    private void write(FriendlyByteBuf b) {
        b.writeUtf(dimension);
        b.writeFloat(charge);
        b.writeFloat(strength);
        b.writeBoolean(overload);
        b.writeVarInt(hits.size());
        for (float[] h : hits) { b.writeFloat(h[0]); b.writeFloat(h[1]); b.writeFloat(h[2]); }
        for (int i = 0; i < 6; i++) b.writeDouble(box[i]);
    }

    private static ShieldPayload read(FriendlyByteBuf b) {
        String d = b.readUtf();
        float c = b.readFloat(), s = b.readFloat();
        boolean o = b.readBoolean();
        int n = b.readVarInt();
        List<float[]> h = new ArrayList<>();
        for (int i = 0; i < n; i++) h.add(new float[]{b.readFloat(), b.readFloat(), b.readFloat()});
        double[] bx = new double[6];
        for (int i = 0; i < 6; i++) bx[i] = b.readDouble();
        return new ShieldPayload(d, c, s, o, h, bx);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
