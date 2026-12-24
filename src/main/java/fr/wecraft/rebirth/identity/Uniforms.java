package fr.wecraft.rebirth.identity;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Uniformes : le Meridian dit quel uniforme et quel insigne porte chaque membre d'équipage (selon son grade) ;
 * le serveur le transmet à tous les clients, qui le dessinent par-dessus le skin et à la place des armures.
 * /uniforme : passer en tenue civile (ou remettre l'uniforme).
 */
public final class Uniforms {
    private Uniforms() {}

    private static final String OFF = "rebirth_uniform_off";
    /** Écusson d'unité porté (dessin, voir UniformPainter.cleanPatch). */
    public static final String PATCH = "rebirth_unit_patch";
    private static final Map<String, JsonObject> SPECS = new java.util.concurrent.ConcurrentHashMap<>();

    public record Sync(String json) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(RebirthMod.id("uniforms"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 20), Sync::json, Sync::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void update(MinecraftServer server, JsonObject u) {
        java.util.Set<java.util.UUID> before = new java.util.HashSet<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (ShipAi.is(p)) before.add(p.getUUID());
        SPECS.clear();
        for (Map.Entry<String, JsonElement> e : u.entrySet()) if (e.getValue().isJsonObject()) SPECS.put(e.getKey(), e.getValue().getAsJsonObject());
        // grade d'ordinateur de bord donné ou retiré : sa commande de diffusion apparaît ou disparaît
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (ShipAi.is(p) != before.contains(p.getUUID())) server.getCommands().sendCommands(p);
        broadcast(server);
    }

    private static Sync payload(MinecraftServer server) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, JsonObject> e : SPECS.entrySet()) {
            ServerPlayer p;
            try { p = server.getPlayerList().getPlayer(java.util.UUID.fromString(e.getKey())); } catch (IllegalArgumentException ex) { continue; }
            if (p != null && p.getPersistentData().getBoolean(OFF)) continue;
            JsonObject v = e.getValue().deepCopy();
            if (p != null && ShipAi.is(p)) v.addProperty("t", ShipAi.look(p));
            if (v.has("t") && v.get("t").getAsString().equals("civil")) continue;
            if (p != null && !p.getPersistentData().getString(PATCH).isEmpty()) v.addProperty("up", p.getPersistentData().getString(PATCH));
            o.add(e.getKey(), v);
        }
        // ordinateur de bord nommé par commande, inconnu de la console
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (o.has(p.getUUID().toString()) || SPECS.containsKey(p.getUUID().toString()) || !ShipAi.is(p) || p.getPersistentData().getBoolean(OFF)) continue;
            JsonObject v = new JsonObject();
            v.addProperty("t", ShipAi.look(p)); v.addProperty("k", "star"); v.addProperty("n", 3); v.addProperty("c", "#40dcff"); v.addProperty("g", "IA"); v.addProperty("nm", "");
            if (!p.getPersistentData().getString(PATCH).isEmpty()) v.addProperty("up", p.getPersistentData().getString(PATCH));
            o.add(p.getUUID().toString(), v);
        }
        return new Sync(o.toString());
    }

    /** Uniforme et grade d'un joueur (t, k, n, c, g, nm), tels que transmis par la console ; null s'il n'en a pas. */
    @javax.annotation.Nullable
    public static JsonObject spec(java.util.UUID player) { return SPECS.get(player.toString()); }

    public static void broadcast(MinecraftServer server) { PacketDistributor.sendToAllPlayers(payload(server)); }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) broadcast(p.server);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("uniforme").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (ShipAi.is(p)) {
                String said = ShipAi.cycle(p);
                broadcast(p.server);
                p.displayClientMessage(Component.literal(said).withStyle(ChatFormatting.AQUA), true);
                return 1;
            }
            boolean off = !p.getPersistentData().getBoolean(OFF);
            p.getPersistentData().putBoolean(OFF, off);
            broadcast(p.server);
            boolean has = SPECS.containsKey(p.getUUID().toString());
            p.displayClientMessage(Component.literal(off ? "Tenue civile." : has ? "Uniforme remis." : "Aucun uniforme attribué par le Meridian (grade ou tenue).")
                    .withStyle(off || has ? ChatFormatting.AQUA : ChatFormatting.GOLD), true);
            return 1;
        }));
    }
}
