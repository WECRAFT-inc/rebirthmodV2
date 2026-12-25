package fr.wecraft.rebirth.meridian;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Branche le serveur (dédié ou monde solo) sur l'ordinateur de bord Meridian.
 * Enregistré sur NeoForge.EVENT_BUS dans RebirthMod.
 */
public final class MeridianService {
    private static final String NBT_KEY = "rebirth_meridian_name";

    private static MeridianService instance;
    private MinecraftServer server;
    private MeridianLink link;
    private final ShipSnapshot snapshot = new ShipSnapshot();
    private int ticks;

    public MeridianService() { instance = this; }
    public static MeridianService get() { return instance; }
    public MeridianLink link() { return link; }
    public ShipSnapshot snapshot() { return snapshot; }

    /* ------------------------------ Cycle de vie ------------------------------ */

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent e) {
        server = e.getServer();
        fr.wecraft.rebirth.craft.CraftRules.load(server);
        connect();
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
        if (link != null) link.stop();
        link = null;
        server = null;
    }

    private void connect() {
        if (link != null) { link.stop(); link = null; }
        if (!MeridianConfig.configured()) {
            RebirthMod.LOGGER.info("Meridian : liaison inactive (url ou token vide dans serverconfig/rebirth-server.toml).");
            return;
        }
        link = new MeridianLink(MeridianConfig.URL.get(), MeridianConfig.TOKEN.get(), new Control(), server);
        link.start();
        ticks = 0;
        sendStructure(true);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) register(p);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post e) {
        if (link == null) return;
        ticks++;
        if (ticks % 100 == 0) sendStructure(false);                     // toutes les 5 s, seulement si le plan a changé
        if (ticks % MeridianConfig.TELEMETRY_TICKS.get() == 0) { link.sendTelemetry(snapshot.telemetry(e.getServer())); fr.wecraft.rebirth.nav.MeridianNav.flush(); }
    }

    /** Renvoie la structure tout de suite (pièce nommée ajoutée ou supprimée). */
    public void resync() { if (link != null && server != null) sendStructure(true); }

    private void sendStructure(boolean force) {
        JsonObject s = snapshot.structureIfChanged(server, force);
        if (s != null) link.sendStructure(s);
    }

    /* -------------------------------- Joueurs --------------------------------- */

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || link == null) return;
        register(p);
        fr.wecraft.rebirth.screen.Screens.sendDisplayUrl(p);
        if (chosenName(p) == null)
            p.sendSystemMessage(Component.literal("[MERIDIAN] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal("Bienvenue à bord. Choisissez votre nom : ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("/meridian nom <votre nom>").withStyle(s -> s.withColor(ChatFormatting.YELLOW)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/meridian nom ")))));
    }

    private void register(ServerPlayer p) {
        link.registerPlayer(p.getUUID(), chosenName(p), p.getGameProfile().getName());
    }

    /** Nom à bord, ou pseudo Minecraft à défaut. */
    public static String displayName(ServerPlayer p) {
        String n = chosenName(p);
        return n != null ? n : p.getGameProfile().getName();
    }

    private static String chosenName(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        return t.contains(NBT_KEY) ? t.getString(NBT_KEY) : null;
    }

    /* -------------------------------- Commande -------------------------------- */

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("meridian")
            .then(Commands.literal("nom").then(Commands.argument("nom", StringArgumentType.greedyString()).executes(this::cmdName)))
            .then(Commands.literal("console").executes(this::cmdConsole))
            .then(Commands.literal("statut").executes(this::cmdStatus))
            .then(Commands.literal("sync").requires(s -> s.hasPermission(2)).executes(c -> { if (link != null) sendStructure(true); return reply(c, "Structure renvoyée.", false); }))
            .then(Commands.literal("reconnecter").requires(s -> s.hasPermission(2)).executes(c -> { connect(); return reply(c, link != null ? "Reconnexion lancée." : "Liaison inactive : renseignez url et token dans serverconfig/rebirth-server.toml.", link == null); })));
    }

    private int cmdName(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String name = StringArgumentType.getString(c, "nom").trim();
        if (name.isEmpty() || name.length() > 32) return reply(c, "Le nom doit faire entre 1 et 32 caractères.", true);
        boolean first = !p.getPersistentData().contains(NBT_KEY);
        p.getPersistentData().putString(NBT_KEY, name);
        fr.wecraft.rebirth.identity.Identity.onNamed(p);
        if (first) p.sendSystemMessage(Component.literal("[MERIDIAN] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal("Les alarmes du bord sont fortes : ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("[régler leur volume]").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/alarmes")))));
        if (first) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new fr.wecraft.rebirth.identity.IdPayloads.Panel("alarms", "{}"));
        if (link == null) return reply(c, "Nom enregistré. Il sera transmis dès que la liaison sera active.", false);
        link.registerPlayer(p.getUUID(), name, p.getGameProfile().getName());
        return reply(c, "Vous êtes enregistré sous le nom « " + name + " ». Un responsable doit maintenant vous affecter un poste.", false);
    }

    private int cmdConsole(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (link == null) return reply(c, "Liaison inactive.", true);
        boolean admin = p.hasPermissions(2);
        // La console s'ouvre au nom de la puce portée (celle d'un autre si on l'a prise) ; le staff garde son accès.
        java.util.UUID who = fr.wecraft.rebirth.identity.Identity.shipIdentity(p);
        if (who == null && !admin) return reply(c, "Aucune puce valide sur vous : la console refuse l'accès.", true);
        String name = who != null ? fr.wecraft.rebirth.identity.Identity.shipName(p) : displayName(p);
        link.requestConsoleUrl(who != null ? who : p.getUUID(), name, null, admin).whenComplete((url, err) -> server.execute(() -> {
            if (err != null) { p.sendSystemMessage(Component.literal("[MERIDIAN] Console indisponible : " + err.getMessage()).withStyle(ChatFormatting.RED)); return; }
            MutableComponent linkText = Component.literal("[ouvrir la console" + (admin ? " admin" : "") + "]").withStyle(Style.EMPTY
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Lien personnel, valable 8 h. Ne le partagez pas."))));
            p.sendSystemMessage(Component.literal("[MERIDIAN] ").withStyle(ChatFormatting.AQUA).append(linkText));
        }));
        return 1;
    }

    private int cmdStatus(CommandContext<CommandSourceStack> c) {
        if (!MeridianConfig.configured()) return reply(c, "Liaison non configurée (serverconfig/rebirth-server.toml).", true);
        return reply(c, link != null && link.online() ? "Liaison avec l'ordinateur de bord : en ligne." : "Liaison configurée, connexion en cours ou impossible (voir les logs).", false);
    }

    private static int reply(CommandContext<CommandSourceStack> c, String msg, boolean error) {
        Component m = Component.literal("[MERIDIAN] " + msg).withStyle(error ? ChatFormatting.RED : ChatFormatting.AQUA);
        if (error) c.getSource().sendFailure(m); else c.getSource().sendSuccess(() -> m, false);
        return error ? 0 : 1;
    }

    private void broadcast(String msg, ChatFormatting color) {
        if (server != null) server.getPlayerList().broadcastSystemMessage(Component.literal("[MERIDIAN] " + msg).withStyle(color), false);
    }

    /* ---------------------- Commandes reçues du site ---------------------- */
    /** Première version : agit sur l'atmosphère des compartiments et prévient les joueurs. Portes et vannes viendront avec leurs blocs. */
    private final class Control implements ShipControl {
        private Compartment room(String id) {
            Compartment c = snapshot.room(id);
            if (c == null) throw new IllegalArgumentException("Compartiment inconnu : " + id);
            return c;
        }
        @Override public String setDoor(String doorId, Boolean open, Boolean locked, Boolean lockdown) { return fr.wecraft.rebirth.door.Doors.set(server, doorId, open, locked, lockdown); }
        @Override public String setValve(String valveId, boolean open) { return "Vannes pas encore gérées par le mod"; }
        @Override public String pressurize(String roomId, boolean force) {
            Compartment c = room(roomId);
            if (force) {
                c.setPartialPressures(21.2, 79.1, 0.04);
                broadcast("Pressurisation : " + roomId + ".", ChatFormatting.AQUA);
                return null;
            }
            // Pas de création d'air : les bouches de la pièce passent en remplissage rapide depuis les réserves centrales.
            String err = fr.wecraft.rebirth.netview.AirControl.setMode(server, roomId, "fill");
            if (err != null) return "Aucune bouche dans cette pièce : impossible de la remplir depuis les réserves.";
            broadcast("Remplissage rapide : " + roomId + ".", ChatFormatting.AQUA);
            return null;
        }
        @Override public String vent(String roomId) {
            // Les bouches aspirent l'air vers les réserves ; sans bouche, vidage brutal (ouverture sur le vide).
            if (fr.wecraft.rebirth.netview.AirControl.setMode(server, roomId, "drain") != null) room(roomId).setPartialPressures(0, 0, 0);
            broadcast("Vidage de l'air : " + roomId + " !", ChatFormatting.RED);
            return null;
        }
        @Override public String suppressFire(String roomId) {
            Compartment c = room(roomId);
            long now = server.overworld().getGameTime();
            if (!fr.wecraft.rebirth.fire.ShipFires.hasSuppressor(c, now)) return "Aucun diffuseur anti-incendie dans cette pièce.";
            fr.wecraft.rebirth.fire.ShipFires.suppress(c, now + 20L * 60);
            broadcast("Extinction à l'azote déclenchée : " + roomId + ".", ChatFormatting.RED);
            return null;
        }
        private net.minecraft.server.level.ServerLevel levelOf(Compartment c) {
            for (net.minecraft.server.level.ServerLevel l : server.getAllLevels())
                if (fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).all().contains(c)) return l;
            return null;
        }
        @Override public String stopCycle(String roomId) {
            Compartment c = snapshot.room(roomId);
            if (c != null) fr.wecraft.rebirth.atmosphere.O2Boost.stop(c);
            fr.wecraft.rebirth.netview.AirControl.setMode(server, roomId, "normal");
            return null;
        }
        @Override public String setAlarm(String roomId, boolean on, String level) {
            if (on) broadcast("ALERTE " + (level == null ? "" : level.toUpperCase()) + (roomId == null ? " GÉNÉRALE" : " · " + roomId), ChatFormatting.GOLD);
            else broadcast("Fin d'alerte" + (roomId == null ? "." : " · " + roomId + "."), ChatFormatting.GRAY);
            return null;
        }
        @Override public String announce(String text, String from) { broadcast(from + " : " + text, ChatFormatting.WHITE); return null; }
        @Override public String countdown(String sectionId, long ms, boolean cancel) {
            String ez = fr.wecraft.rebirth.eject.Ejection.zoneForSection(server, sectionId);
            if (ez != null) return cancel ? fr.wecraft.rebirth.eject.Ejection.abort(server, ez) : null;
            broadcast(cancel ? "Éjection de " + sectionId + " annulée." : "Éjection de " + sectionId + " dans " + ms / 1000 + " s.", ChatFormatting.RED);
            return null;
        }
        @Override public String ejectSection(String sectionId) {
            String ez = fr.wecraft.rebirth.eject.Ejection.zoneForSection(server, sectionId);
            if (ez != null) return fr.wecraft.rebirth.eject.Ejection.start(server, ez);
            return "Seules les pièces et sections déclarées par /ejectable peuvent être éjectées";
        }
        @Override public String fault(String faultId, String key, JsonObject target, boolean on, boolean silent) {
            var srv = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            String at = target != null && target.has("id") ? target.get("id").getAsString() : "", what = target != null && target.has("kind") ? target.get("kind").getAsString() : "";
            switch (key) {
                case "computer.reboot" -> { return fr.wecraft.rebirth.atlas.Atlas.fault(srv, on); }
                case "reactor.heat" -> { return fr.wecraft.rebirth.giant.Machines.Fusion.overheat(srv, on); }
                case "bio.pathogen" -> { return fr.wecraft.rebirth.health.Outbreaks.virus(srv, "room".equals(what) ? snapshot.room(at) : null, on); }
                case "airlock.open" -> {
                    var door = "door".equals(what) ? fr.wecraft.rebirth.door.Doors.find(srv, at) : null;
                    if (door == null) return on ? "Porte introuvable dans le monde." : null;
                    door.setLoose(on);
                    return null;
                }
                default -> {}
            }
            {
                Compartment room = target != null && "room".equals(target.has("kind") ? target.get("kind").getAsString() : "") ? snapshot.room(target.get("id").getAsString()) : null;
                String r = fr.wecraft.rebirth.damage.Damage.fault(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer(), key, target, on, room);
                if (!fr.wecraft.rebirth.damage.Damage.SKIP.equals(r)) return r;
            }
            {
                Compartment room = target != null && "room".equals(target.has("kind") ? target.get("kind").getAsString() : "") ? snapshot.room(target.get("id").getAsString()) : null;
                String r = fr.wecraft.rebirth.damage.SystemFaults.fault(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer(), key, room, on);
                if (!fr.wecraft.rebirth.damage.Damage.SKIP.equals(r)) return r;
            }
            if (target != null && "fire".equals(key) && "room".equals(target.has("kind") ? target.get("kind").getAsString() : "")) {
                Compartment c = snapshot.room(target.get("id").getAsString());
                net.minecraft.server.level.ServerLevel lvl = c == null ? null : levelOf(c);
                if (lvl == null) return "Pièce introuvable dans le monde.";
                if (on) return fr.wecraft.rebirth.fire.ShipFires.ignite(lvl, c, 3) > 0 ? null : "Aucun endroit où allumer un feu dans cette pièce (pas de sol libre).";
                fr.wecraft.rebirth.fire.ShipFires.extinguishRoom(lvl, c);
                return null;
            }
            if (target != null && ("power.deck".equals(key) || "power.fire".equals(key))) {
                var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
                String id = target.has("id") ? target.get("id").getAsString() : "";
                if ("power.fire".equals(key) && "room".equals(target.has("kind") ? target.get("kind").getAsString() : "")) {
                    for (var e : fr.wecraft.rebirth.power.PowerGrid.get(server).panelsInRoom(id)) { if (on) return fr.wecraft.rebirth.power.PowerGrid.get(server).fault(server, key, id, true); }
                }
                return fr.wecraft.rebirth.power.PowerGrid.get(server).fault(server, key, id, on);
            }
            if (target != null && "room".equals(target.has("kind") ? target.get("kind").getAsString() : "")
                    && ("machine.short".equals(key) || "machine.fail".equals(key) || "power.surge".equals(key) || "power.breaker".equals(key))) {
                String roomId = target.get("id").getAsString();
                var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
                var grid = fr.wecraft.rebirth.power.PowerGrid.get(server);
                var dmg = fr.wecraft.rebirth.damage.Damage.get(server);
                if ("power.breaker".equals(key)) return grid.fault(server, "power.breaker", roomId, on);
                var devs = grid.devicesInRoom(roomId);
                if (!on) { for (String k : devs) dmg.clear(k); return null; }
                if (devs.isEmpty()) return "Aucune machine branchée dans cette pièce.";
                String k = devs.get(new java.util.Random().nextInt(devs.size()));
                var lv = fr.wecraft.rebirth.power.PowerGrid.levelAt(server, k);
                if (lv == null) return "Machine introuvable.";
                var kind = "machine.fail".equals(key) ? fr.wecraft.rebirth.damage.Damage.Kind.WORN : fr.wecraft.rebirth.damage.Damage.Kind.SHORT;
                dmg.inflict(lv, fr.wecraft.rebirth.power.PowerGrid.posAt(k), kind, "machine.fail".equals(key) ? "panne soudaine" : "court-circuit");
                return null;
            }
            if (target != null && "room".equals(target.has("kind") ? target.get("kind").getAsString() : "") && on) {
                Compartment c = snapshot.room(target.get("id").getAsString());
                if (c != null && ("hull.breach".equals(key) || "o2.drop".equals(key))) { c.setPartialPressures(c.o2KPa() * 0.5, c.n2KPa() * 0.5, c.co2KPa()); return null; }
            }
            return "Avarie « " + key + " » pas encore gérée par le mod";
        }
        @Override public String forceEnv(String roomId, JsonObject env) {
            Compartment c = room(roomId);
            double p = env.has("p") ? env.get("p").getAsDouble() : c.pressureKPa();
            double o2 = env.has("o2") ? env.get("o2").getAsDouble() : (p > 0 ? c.o2KPa() / Math.max(0.01, c.pressureKPa()) * 100 : 21);
            double co2 = env.has("co2") ? env.get("co2").getAsDouble() : 0.04;
            c.setPartialPressures(p * o2 / 100, Math.max(0, p * (100 - o2 - co2) / 100), p * co2 / 100);
            return null;
        }
        @Override public String setStocks(JsonObject stocks) { return null; }
    }
}
