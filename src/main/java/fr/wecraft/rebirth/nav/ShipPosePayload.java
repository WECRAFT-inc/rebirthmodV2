package fr.wecraft.rebirth.nav;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur → client : pose du Meridian dans son système (position, cap relatif, vitesses), point d'ancrage dans le
 * monde et volume du vaisseau. Le client extrapole entre deux envois pour un mouvement fluide.
 */
public record ShipPosePayload(double ax, double ay, double az, double sx, double sy, double sz, double yaw, double speed, double yawRate,
                              double fx, double fz, double throttle, double turn, double cruise, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, long gameTime,
                              boolean hull, int hx, int hy, int hz) implements CustomPacketPayload {
    public static final Type<ShipPosePayload> TYPE = new Type<>(RebirthMod.id("ship_pose"));
    public static final StreamCodec<FriendlyByteBuf, ShipPosePayload> CODEC = StreamCodec.ofMember(ShipPosePayload::write, ShipPosePayload::read);

    private void write(FriendlyByteBuf b) {
        for (double d : new double[] {ax, ay, az, sx, sy, sz, yaw, speed, yawRate, fx, fz, throttle, turn, cruise}) b.writeDouble(d);
        for (int i : new int[] {minX, minY, minZ, maxX, maxY, maxZ}) b.writeInt(i);
        b.writeLong(gameTime);
        b.writeBoolean(hull); b.writeInt(hx); b.writeInt(hy); b.writeInt(hz);
    }

    private static ShipPosePayload read(FriendlyByteBuf b) {
        double[] d = new double[14];
        for (int i = 0; i < d.length; i++) d[i] = b.readDouble();
        int[] n = new int[6];
        for (int i = 0; i < n.length; i++) n[i] = b.readInt();
        return new ShipPosePayload(d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7], d[8], d[9], d[10], d[11], d[12], d[13], n[0], n[1], n[2], n[3], n[4], n[5], b.readLong(),
                b.readBoolean(), b.readInt(), b.readInt(), b.readInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
