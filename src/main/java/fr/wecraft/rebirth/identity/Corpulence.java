package fr.wecraft.rebirth.identity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Corpulence des joueurs (0 mince, 1 moyenne, 2 forte), diffusée à tous pour le rendu (carrure). */
public final class Corpulence {
    private Corpulence() {}

    public record Payload(Map<UUID, Integer> builds) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(RebirthMod.id("corpulence"));
        public static final StreamCodec<FriendlyByteBuf, Payload> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.builds.size()); p.builds.forEach((k, v) -> { b.writeUUID(k); b.writeVarInt(v); }); },
                b -> { int n = b.readVarInt(); Map<UUID, Integer> m = new HashMap<>(); for (int i = 0; i < n; i++) m.put(b.readUUID(), b.readVarInt()); return new Payload(m); });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Côté client : carrure de chaque joueur connu. */
    public static final Map<UUID, Integer> CLIENT = new HashMap<>();

    public static void broadcast(ServerPlayer any) {
        Map<UUID, Integer> m = new HashMap<>();
        for (ServerPlayer p : any.server.getPlayerList().getPlayers())
            if (IdentitySheet.has(p)) m.put(p.getUUID(), IdentitySheet.get(p).getInt("build"));
        PacketDistributor.sendToAllPlayers(new Payload(m));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) broadcast(p);
    }
}
