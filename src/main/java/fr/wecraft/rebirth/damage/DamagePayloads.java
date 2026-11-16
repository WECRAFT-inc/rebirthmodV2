package fr.wecraft.rebirth.damage;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Panneaux extérieurs avariés (position, face, ouvert ou non) pour l'animation côté client. */
public final class DamagePayloads {
    private DamagePayloads() {}

    public record Panels(String json) implements CustomPacketPayload {
        public static final Type<Panels> TYPE = new Type<>(RebirthMod.id("damage_panels"));
        public static final StreamCodec<ByteBuf, Panels> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 16), Panels::json, Panels::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static String json(Damage d, String dim) {
        JsonArray a = new JsonArray();
        for (Damage.Fault f : d.panels(dim)) {
            var p = f.pos();
            JsonObject j = new JsonObject();
            j.addProperty("x", p.getX()); j.addProperty("y", p.getY()); j.addProperty("z", p.getZ());
            j.addProperty("f", f.face); j.addProperty("o", f.open); j.addProperty("k", f.kind.id);
            a.add(j);
        }
        return a.toString();
    }

    static void sendPanels(MinecraftServer server, Damage d) {
        for (ServerLevel lv : server.getAllLevels()) {
            if (lv.players().isEmpty()) continue;
            Panels p = new Panels(json(d, lv.dimension().location().toString()));
            for (ServerPlayer sp : lv.players()) PacketDistributor.sendToPlayer(sp, p);
        }
    }
}
