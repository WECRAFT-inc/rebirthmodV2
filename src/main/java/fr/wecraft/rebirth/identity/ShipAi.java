package fr.wecraft.rebirth.identity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.datafixers.util.Pair;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.nav.ShipMotion;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ordinateur de bord incarné par un joueur. Le grade vient de la console (« Ordinateur de bord ») ou de la commande
 * /rebirth ia. Il ouvre tout, porte un uniforme ou un corps holographique, et peut se diffuser : son image animée
 * apparaît en haut à gauche chez tous ceux qui sont à bord ou dans l'overworld, avec sa voix.
 */
public final class ShipAi {
    private ShipAi() {}

    /** Donné par commande (sans console) ; tenue choisie avec /uniforme. */
    static final String GIVEN = "rebirth_ia", LOOK = "rebirth_ia_tenue";
    public static final String CLASSIC = "ia_bord", HOLO = "ia_holo";
    private static final Set<UUID> GIVEN_ONLINE = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> LIVE = ConcurrentHashMap.newKeySet();
    /** Qui entend la diffusion (recalculé chaque demi-seconde, lu par le fil de la voix). */
    private static volatile Set<UUID> hearers = Set.of();
    /** Volume de la voix, 0 à 1, posé par le module vocal. */
    private static final ConcurrentHashMap<UUID, Float> LEVEL = new ConcurrentHashMap<>();

    public static boolean is(UUID id) {
        if (GIVEN_ONLINE.contains(id)) return true;
        var s = Uniforms.spec(id);
        return s != null && s.has("ai");
    }
    public static boolean is(ServerPlayer p) { return is(p.getUUID()); }
    public static boolean live(UUID id) { return LIVE.contains(id); }
    public static Set<UUID> hearers() { return hearers; }
    public static void voice(UUID id, float v) { LEVEL.merge(id, v, Math::max); }

    /** Tenue suivante : uniforme, hologramme, civil. */
    static String cycle(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        String now = t.getBoolean("rebirth_uniform_off") ? "" : look(p), next = now.equals(CLASSIC) ? HOLO : now.equals(HOLO) ? "" : CLASSIC;
        t.putBoolean("rebirth_uniform_off", next.isEmpty());
        if (!next.isEmpty()) t.putString(LOOK, next);
        return next.equals(HOLO) ? "Corps holographique." : next.equals(CLASSIC) ? "Uniforme de l'ordinateur de bord." : "Tenue civile.";
    }

    /** Tenue portée : celle choisie en jeu, sinon celle de la console, sinon l'uniforme. */
    static String look(ServerPlayer p) {
        String t = p.getPersistentData().getString(LOOK);
        if (!t.isEmpty()) return t;
        var s = Uniforms.spec(p.getUUID());
        return s != null && s.has("t") && !s.get("t").getAsString().equals("civil") ? s.get("t").getAsString() : CLASSIC;
    }

    /* ------------------------------------------------------------ diffusion */

    /** Début ou fin d'une diffusion. */
    public record Cast(UUID id, String name, boolean on) implements CustomPacketPayload {
        public static final Type<Cast> TYPE = new Type<>(RebirthMod.id("ai_cast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cast> CODEC = StreamCodec.of(
                (b, c) -> { b.writeUUID(c.id); b.writeUtf(c.name, 64); b.writeBoolean(c.on); }, b -> new Cast(b.readUUID(), b.readUtf(64), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Mouvement, dix fois par seconde. */
    public record Move(UUID id, float body, float head, float pitch, float limb, float scale, byte flags, short swing, byte voice) implements CustomPacketPayload {
        public static final Type<Move> TYPE = new Type<>(RebirthMod.id("ai_cast_move"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Move> CODEC = StreamCodec.of(
                (b, m) -> { b.writeUUID(m.id); b.writeFloat(m.body); b.writeFloat(m.head); b.writeFloat(m.pitch); b.writeFloat(m.limb); b.writeFloat(m.scale); b.writeByte(m.flags); b.writeShort(m.swing); b.writeByte(m.voice); },
                b -> new Move(b.readUUID(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte(), b.readShort(), b.readByte()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Posture, couches de peau, objet utilisé (données synchronisées du joueur) et équipement. */
    public record Look(UUID id, ClientboundSetEntityDataPacket data, ClientboundSetEquipmentPacket gear) implements CustomPacketPayload {
        public static final Type<Look> TYPE = new Type<>(RebirthMod.id("ai_cast_look"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.of(
                (b, l) -> { b.writeUUID(l.id); ClientboundSetEntityDataPacket.STREAM_CODEC.encode(b, l.data); ClientboundSetEquipmentPacket.STREAM_CODEC.encode(b, l.gear); },
                b -> new Look(b.readUUID(), ClientboundSetEntityDataPacket.STREAM_CODEC.decode(b), ClientboundSetEquipmentPacket.STREAM_CODEC.decode(b)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static final class Live {
        final Set<UUID> seen = new java.util.HashSet<>();
        double x, z; short swings; boolean swinging; int state;
    }
    private static final ConcurrentHashMap<UUID, Live> LIVES = new ConcurrentHashMap<>();

    private static String name(ServerPlayer p) { String n = fr.wecraft.rebirth.meridian.MeridianService.displayName(p); return n.length() > 60 ? n.substring(0, 60) : n; }

    static int toggle(ServerPlayer p) {
        if (!is(p)) { p.displayClientMessage(Component.literal("Réservé à l'ordinateur de bord.").withStyle(ChatFormatting.GOLD), true); return 0; }
        if (LIVE.contains(p.getUUID())) stop(p.server, p.getUUID());
        else if (fr.wecraft.rebirth.atlas.Atlas.frozen(p.getUUID())) return 0;
        else {
            Live l = new Live(); l.x = p.getX(); l.z = p.getZ();
            LIVES.put(p.getUUID(), l); LIVE.add(p.getUUID()); listeners(p.server);
        }
        boolean on = LIVE.contains(p.getUUID());
        p.displayClientMessage(Component.literal(on ? "Diffusion ouverte : tout le vaisseau vous voit et vous entend." : "Diffusion terminée.").withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static void stop(MinecraftServer srv, UUID id) {
        LIVE.remove(id); LEVEL.remove(id);
        Live l = LIVES.remove(id);
        if (l != null) for (UUID u : l.seen) { ServerPlayer q = srv.getPlayerList().getPlayer(u); if (q != null) PacketDistributor.sendToPlayer(q, new Cast(id, "", false)); }
    }

    /** Coupe sa diffusion (ordinateur éteint). */
    public static void silence(ServerPlayer p) { if (LIVE.contains(p.getUUID())) stop(p.server, p.getUUID()); }

    private static boolean receives(MinecraftServer srv, ServerPlayer q) {
        return q.level().dimension() == Level.OVERWORLD || ShipMotion.aboard(srv, q.serverLevel(), q.position());
    }

    private static void listeners(MinecraftServer srv) {
        Set<UUID> s = new java.util.HashSet<>();
        for (ServerPlayer q : srv.getPlayerList().getPlayers()) if (receives(srv, q)) s.add(q.getUUID());
        hearers = Set.copyOf(s);
    }

    private static Look lookOf(ServerPlayer p) {
        List<SynchedEntityData.DataValue<?>> v = p.getEntityData().getNonDefaultValues();
        List<Pair<EquipmentSlot, ItemStack>> gear = new ArrayList<>();
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) gear.add(Pair.of(s, p.getItemBySlot(s).copy()));
        return new Look(p.getUUID(), new ClientboundSetEntityDataPacket(p.getId(), v == null ? List.of() : v), new ClientboundSetEquipmentPacket(p.getId(), gear));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (LIVE.isEmpty()) return;
        MinecraftServer srv = e.getServer();
        int t = srv.getTickCount();
        if (t % 10 == 0) listeners(srv);
        for (UUID id : LIVE) {
            ServerPlayer p = srv.getPlayerList().getPlayer(id);
            Live l = LIVES.get(id);
            if (p == null || l == null || !is(p)) { stop(srv, id); continue; }
            // nouveau coup de main : compté, pour qu'aucun geste ne se perde entre deux envois
            boolean sw = p.swinging && p.swingTime <= 1;
            if (sw && !l.swinging) l.swings++;
            l.swinging = sw;
            if (t % 2 != 0) continue;
            double dx = p.getX() - l.x, dz = p.getZ() - l.z; l.x = p.getX(); l.z = p.getZ();
            float speed = p.isPassenger() ? 0 : (float) Math.min(1, Math.sqrt(dx * dx + dz * dz) / 2 * 4);
            // marche latérale ou arrière : même calcul que le jeu, seule la vitesse compte
            byte flags = (byte) ((p.isSprinting() ? 1 : 0) | (p.onGround() ? 2 : 0) | (p.isPassenger() ? 4 : 0));
            float lv = LEVEL.getOrDefault(id, 0f); LEVEL.put(id, lv * 0.6f);
            Move m = new Move(id, p.yBodyRot, p.getYHeadRot(), p.getXRot(), speed, p.getScale(), flags, l.swings, (byte) Math.round(Math.min(1, lv) * 100));
            int state = p.getPose().ordinal() * 31 + (p.isUsingItem() ? 7 : 0) + ItemStack.hashItemAndComponents(p.getMainHandItem()) + 3 * ItemStack.hashItemAndComponents(p.getOffhandItem()) + (p.isSprinting() ? 1 << 20 : 0);
            boolean full = state != l.state || t % 40 == 0; l.state = state;
            Look look = null;
            Set<UUID> now = hearers;
            for (ServerPlayer q : srv.getPlayerList().getPlayers()) {
                UUID u = q.getUUID();
                boolean in = now.contains(u) || u.equals(id);
                if (!in) { if (l.seen.remove(u)) PacketDistributor.sendToPlayer(q, new Cast(id, "", false)); continue; }
                boolean fresh = l.seen.add(u);
                if (fresh) { PacketDistributor.sendToPlayer(q, new Cast(id, name(p), true)); PacketDistributor.sendToPlayer(q, new Emotes.Sync(id.toString(), Emotes.stance(p), false)); }
                if (fresh || full) { if (look == null) look = lookOf(p); PacketDistributor.sendToPlayer(q, look); }
                PacketDistributor.sendToPlayer(q, m);
            }
        }
    }

    /** Geste d'une IA à l'antenne : aussi pour ceux qui ne la voient qu'en hologramme. */
    static void emote(ServerPlayer p, Emotes.Sync s) {
        Live l = LIVES.get(p.getUUID());
        if (l == null) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, s); return; }
        PacketDistributor.sendToAllPlayers(s);
    }

    /* ------------------------------------------------------------ vie du joueur */

    /** Identité gardée à la mort : fiche, nom, écusson, tenue et grade d'IA (Minecraft les effacerait). */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag from = e.getOriginal().getPersistentData(), to = e.getEntity().getPersistentData();
        for (String k : new String[]{IdentitySheet.TAG, "rebirth_meridian_name", Uniforms.PATCH, "rebirth_uniform_off", GIVEN, LOOK})
            if (from.contains(k)) to.put(k, from.get(k).copy());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.getPersistentData().getBoolean(GIVEN)) { GIVEN_ONLINE.add(p.getUUID()); p.server.getCommands().sendCommands(p); }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        if (e.getEntity() instanceof ServerPlayer p) { if (LIVE.contains(id)) stop(p.server, id); for (Live l : LIVES.values()) l.seen.remove(id); }
        GIVEN_ONLINE.remove(id);
    }

    static void give(ServerPlayer p, boolean on) {
        if (on) { p.getPersistentData().putBoolean(GIVEN, true); GIVEN_ONLINE.add(p.getUUID()); }
        else { p.getPersistentData().remove(GIVEN); p.getPersistentData().remove(LOOK); GIVEN_ONLINE.remove(p.getUUID()); if (LIVE.contains(p.getUUID()) && !is(p)) stop(p.server, p.getUUID()); }
        Uniforms.broadcast(p.server);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        fr.wecraft.rebirth.nav.PlanetSheets.register(e.getDispatcher());
        e.getDispatcher().register(Commands.literal("ia").requires(c -> c.getEntity() instanceof ServerPlayer p && is(p))
                .then(Commands.literal("diffuser").executes(c -> toggle(c.getSource().getPlayerOrException()))));
        e.getDispatcher().register(Commands.literal("rebirth").then(Commands.literal("ia").requires(c -> c.hasPermission(2))
                .then(Commands.literal("ajouter").then(Commands.argument("joueur", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "joueur"); give(p, true); p.server.getCommands().sendCommands(p);
                    c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + " est l'ordinateur de bord. /uniforme change sa tenue."), true); return 1;
                })))
                .then(Commands.literal("retirer").then(Commands.argument("joueur", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "joueur"); give(p, false); p.server.getCommands().sendCommands(p);
                    c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + " n'est plus l'ordinateur de bord" + (is(p) ? " par commande, mais la console lui laisse ce grade." : ".")), true); return 1;
                })))));
    }
}
