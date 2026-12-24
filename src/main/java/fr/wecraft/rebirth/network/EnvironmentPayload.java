package fr.wecraft.rebirth.network;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Environment;
import fr.wecraft.rebirth.gravity.GravityZone;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur → client : conditions ambiantes autour du joueur, pour le HUD. */
public record EnvironmentPayload(boolean managed, boolean inCompartment, int status, int volume,
                                 float o2KPa, float n2KPa, float co2KPa, float gravity, String gravityDirection, float tempC) implements CustomPacketPayload {

    public static final Type<EnvironmentPayload> TYPE = new Type<>(RebirthMod.id("environment"));

    public static final StreamCodec<FriendlyByteBuf, EnvironmentPayload> CODEC =
            StreamCodec.ofMember(EnvironmentPayload::write, EnvironmentPayload::read);

    /** @param gravity vecteur gravité en g, ou null si non géré */
    public static EnvironmentPayload of(Environment env, @Nullable Vec3 gravity, net.minecraft.server.level.ServerLevel level) {
        Compartment c = env.compartment();
        boolean managed = env.managed() || gravity != null;
        float g = gravity == null ? 1f : (float) gravity.length();
        String dir = gravity == null || gravity.lengthSqr() < 1e-9 ? "" : GravityZone.label(gravity.normalize());
        return new EnvironmentPayload(managed, c != null,
                c != null ? c.status().ordinal() : -1, c != null ? c.volume() : 0,
                (float) env.o2KPa(), (float) env.n2KPa(), (float) env.co2KPa(), g, dir, c != null ? (float) c.temperature() : outside(level));
    }

    /** Température au sol de la planète (fiche de navigation), NaN ailleurs : le client applique alors le vide ou le climat du lieu. */
    private static float outside(net.minecraft.server.level.ServerLevel level) {
        var e = fr.wecraft.rebirth.nav.PlanetEnv.of(level);
        return e == null ? Float.NaN : (float) e.t;
    }

    public float pressureKPa() {
        return o2KPa + n2KPa + co2KPa;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(managed);
        buf.writeBoolean(inCompartment);
        buf.writeVarInt(status + 1);
        buf.writeVarInt(volume);
        buf.writeFloat(o2KPa);
        buf.writeFloat(n2KPa);
        buf.writeFloat(co2KPa);
        buf.writeFloat(gravity);
        buf.writeUtf(gravityDirection, 64);
        buf.writeFloat(tempC);
    }

    private static EnvironmentPayload read(FriendlyByteBuf buf) {
        return new EnvironmentPayload(buf.readBoolean(), buf.readBoolean(), buf.readVarInt() - 1, buf.readVarInt(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readUtf(64), buf.readFloat());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
