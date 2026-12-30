package fr.wecraft.rebirth.nav;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Navigation interstellaire : système actuel, carburant (matière noire), sauts en hyperespace,
 * planètes-portails posées dans l'espace et transferts vers leurs dimensions (joueurs, créatures, navettes Sable).
 *
 * Le vaisseau ne se déplace jamais : pendant un saut, les planètes du système de départ disparaissent,
 * celles du système d'arrivée apparaissent à la fin de l'animation.
 */
public final class Navigation {
    /** Facteur de taille et de puissance des explosions au Rethium. */
    private static final float RETHIUM_BLAST = 10f;
    public static final ResourceKey<DamageType> RETHIUM_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, RebirthMod.id("rethium"));
    /** Marge de l'atmosphère autour du cube planétaire (fraction de la taille). */
    public static final double ATMOSPHERE_MARGIN = 0.12;
    private static final int PORTAL_INTERVAL = 4;
    private static final long COOLDOWN_TICKS = 100;

    private static MinecraftServer server;
    private static NavCatalog catalog;
    private static NavState state;
    private static final Map<UUID, Long> cooldown = new HashMap<>();
    /** Planète par laquelle une entité/navette est entrée (pour la ramener au bon endroit). */
    /** Dimension d'attente : là où ressortent ceux qui quittent une planète d'un système que le vaisseau a quitté. */
    public static final String DEEP_SPACE = "rebirth:deep_space";
    /** Arrivée dans la dimension Rethium (tick serveur). */
    private static final Map<UUID, Long> rethiumSince = new HashMap<>();
    private static boolean warnedNoWarp;

    // =================================================================== état

    @Nullable
    static NavState stateOrNull() {
        return state;
    }

    @Nullable
    public static NavCatalog catalogOrNull() {
        return catalog;
    }

    public static NavCatalog catalog() {
        if (catalog == null) catalog = NavCatalog.loadDefault();
        return catalog;
    }

    @Nullable
    public static MinecraftServer server() {
        return server;
    }

    public static NavCatalog.StarSystem currentSystem() {
        NavCatalog.StarSystem s = catalog().system(state == null ? null : state.current);
        return s != null ? s : catalog().system(catalog().start);
    }

    public static boolean jumping() {
        return state != null && state.jumpTo != null;
    }

    @Nullable
    public static String jumpTarget() {
        return state == null ? null : state.jumpTo;
    }

    /** Destination annoncée : un saut dévié n'avoue rien à l'avance. */
    @Nullable
    public static String jumpShown() { return state == null || state.jumpTo == null ? null : state.jumpAnnounced != null && Depart.origine(state.jumpFrom) ? state.jumpAnnounced : state.jumpTo; }

    public static int jumpSeconds() {
        return state == null ? 0 : state.jumpSeconds;
    }

    /** Planètes présentes dans l'espace (aucune pendant un saut). */
    public static List<NavCatalog.Planet> placedPlanets() {
        if (jumping()) return List.of();
        NavCatalog.StarSystem s = currentSystem();
        return s == null ? List.of() : s.planets;
    }

    private static void putOrigin(UUID id, String planet) {
        if (state != null && !planet.equals(state.origins.put(id.toString(), planet))) state.setDirty();
    }

    @Nullable
    public static ServerLevel deepLevel(MinecraftServer srv) {
        return level(srv, DEEP_SPACE);
    }

    /** Système où cette entité (ou navette) est restée en rade, ou null. */
    @Nullable
    public static NavCatalog.StarSystem strandedSystem(UUID id) {
        return state == null ? null : catalog().system(state.stranded.get(id.toString()));
    }

    public static boolean isDeepSpace(Level level) {
        return level.dimension().location().toString().equals(DEEP_SPACE);
    }

    /** Étoiles visibles par cette entité : celles du système du vaisseau, ou de son système d'attente. */
    public static List<NavCatalog.Sun> sunsFor(Entity e) {
        if (isDeepSpace(e.level())) {
            NavCatalog.StarSystem s = strandedSystem(e.getUUID());
            return s == null || s.suns == null ? List.of() : s.suns;
        }
        return placedSuns();
    }

    /** Système d'une planète (par id, sinon par dimension). */
    @Nullable
    private static NavCatalog.StarSystem systemOf(@Nullable NavCatalog.Planet p) {
        if (p == null) return null;
        for (NavCatalog.StarSystem s : catalog().systems) for (NavCatalog.Planet q : s.planets) if (q == p) return s;
        return null;
    }

    public static ServerLevel spaceLevel(MinecraftServer srv) {
        ServerLevel l = level(srv, RebirthConfig.SPACE_DIMENSION.get());
        return l != null ? l : srv.overworld();
    }

    @Nullable
    public static ServerLevel level(MinecraftServer srv, String dimension) {
        ResourceLocation rl = ResourceLocation.tryParse(dimension);
        return rl == null ? null : srv.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
    }

    // =================================================================== carburant

    public static String fuelMode() {
        return state == null ? "tanks" : state.fuelMode;
    }

    /** Matière noire disponible (g). */
    public static double fuel() {
        if (state == null) return 0;
        if ("manual".equals(state.fuelMode)) return state.manualFuel;
        double sum = 0;
        for (double g : state.tanks.values()) sum += g;
        return sum;
    }

    public static void setFuelManual(double grams) {
        state.fuelMode = "manual";
        state.manualFuel = Math.max(0, grams);
        state.setDirty();
        MeridianNav.markDirty();
    }

    public static void setFuelFromTanks() {
        state.fuelMode = "tanks";
        state.setDirty();
        MeridianNav.markDirty();
    }

    public static String tankKey(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public static double tank(Level level, BlockPos pos) {
        if (state == null) return 0;
        return state.tanks.getOrDefault(tankKey(level, pos), 0.0);
    }

    public static void setTank(Level level, BlockPos pos, double grams) {
        if (state == null) return;
        state.tanks.put(tankKey(level, pos), Math.max(0, Math.min(RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get(), grams)));
        state.setDirty();
        MeridianNav.markDirty();
    }

    public static void removeTank(Level level, BlockPos pos) {
        if (state != null && state.tanks.remove(tankKey(level, pos)) != null) { state.setDirty(); MeridianNav.markDirty(); }
    }

    /** Clés des cuves de matière noire connues (« dimension|x,y,z »). */
    public static java.util.List<String> tankKeys() {
        return state == null ? java.util.List.of() : new java.util.ArrayList<>(state.tanks.keySet());
    }

    /** Fuite : retire une fraction du contenu de cette cuve. */
    public static void drainTank(Level level, BlockPos pos, double fraction) {
        if (state == null) return;
        String k = tankKey(level, pos);
        Double g = state.tanks.get(k);
        if (g == null || g <= 0) return;
        state.tanks.put(k, Math.max(0, g * (1 - fraction)));
        state.setDirty();
        MeridianNav.markDirty();
    }

    public static int tankCount() {
        return state == null ? 0 : state.tanks.size();
    }

    /** Prélève la matière noire d'un saut, proportionnellement dans chaque cuve. */
    private static void consume(double grams) {
        if ("manual".equals(state.fuelMode)) {
            state.manualFuel = Math.max(0, state.manualFuel - grams);
        } else {
            double total = fuel();
            if (total <= 0) return;
            double k = Math.max(0, 1 - grams / total);
            state.tanks.replaceAll((key, g) -> g * k);
        }
        state.setDirty();
    }

    // =================================================================== sauts

    public static double distanceTo(NavCatalog.StarSystem to) {
        NavCatalog.StarSystem from = currentSystem();
        return Depart.prevu(from, to) && to.real > 0 ? to.real : NavCatalog.distanceLy(from, to);   // le saut du plan : la vraie distance
    }

    public static double fuelFor(NavCatalog.StarSystem to) {
        return distanceTo(to) * catalog().jump.fuelPerLy;
    }

    public static int durationFor(NavCatalog.StarSystem to) {
        NavCatalog.Jump j = catalog().jump;
        return (int) Math.round(Math.min(j.maxSeconds > 0 ? j.maxSeconds : 3600, j.baseSeconds + j.secondsPerLy * distanceTo(to)));
    }

    /** Le vaisseau est là : on s'en souvient, la carte trace la route parcourue. */
    private static void visit() { if (state != null && state.current != null && state.visited.add(state.current)) { state.setDirty(); MeridianNav.markDirty(); } }
    static java.util.Set<String> visited() { return state == null ? java.util.Set.of() : state.visited; }
    /** Un analyseur de terrain a rendu son verdict sur ce monde : tout le vaisseau en profite. */
    public static void analyser(String planete, String par) { if (state != null && !state.analyses.containsKey(planete)) { state.analyses.put(planete, par); state.setDirty(); MeridianNav.changed(); dire(null); } }
    public static boolean analyse(String planete) { return state != null && state.analyses.containsKey(planete); }
    public static java.util.Map<String, String> analyses() { return state == null ? java.util.Map.of() : java.util.Collections.unmodifiableMap(state.analyses); }
    /** Oublie une analyse, ou toutes (organisateurs). */
    public static void oublier(String planete) { if (state == null) return; if (planete.isEmpty()) state.analyses.clear(); else state.analyses.remove(planete); state.setDirty(); MeridianNav.changed(); dire(null); }
    /* ---------------- colonisation : décrets, cœurs à remettre, colonies posées ---------------- */
    public static java.util.Map<String, String> decrets() { return state == null ? java.util.Map.of() : java.util.Collections.unmodifiableMap(state.decrets); }
    public static java.util.Map<String, String> coeurs() { return state == null ? java.util.Map.of() : java.util.Map.copyOf(state.coeurs); }
    public static java.util.Map<String, net.minecraft.nbt.CompoundTag> colonies() { return state == null ? java.util.Map.of() : java.util.Collections.unmodifiableMap(state.colonies); }
    /** Enregistre un décret ; faux s'il existe déjà : un monde ne donne qu'un seul cœur. */
    public static boolean decreter(String planete, String par, String pour) { if (state == null || state.decrets.containsKey(planete)) return false; state.decrets.put(planete, par); state.coeurs.put(planete, pour); state.setDirty(); MeridianNav.changed(); return true; }
    public static void revoquer(String planete) { if (state == null) return; state.decrets.remove(planete); state.coeurs.remove(planete); state.setDirty(); MeridianNav.changed(); }
    public static void coeurRemis(String planete) { if (state != null && state.coeurs.remove(planete) != null) state.setDirty(); }
    /** État d'une colonie, ou null : le cœur a été retiré. */
    public static void colonie(String planete, @Nullable net.minecraft.nbt.CompoundTag t) { if (state == null || java.util.Objects.equals(state.colonies.get(planete), t)) return; if (t == null) state.colonies.remove(planete); else state.colonies.put(planete, t); state.setDirty(); MeridianNav.changed(); }
    /** Envoie aux clients la liste des mondes analysés ; null : à tous. */
    private static void dire(@Nullable ServerPlayer p) { var m = new fr.wecraft.rebirth.monde.MondePayloads.Analyses(String.join(",", analyses().keySet())); if (p != null) PacketDistributor.sendToPlayer(p, m); else PacketDistributor.sendToAllPlayers(m); }
    /** Raison pour laquelle ce système n'est pas atteignable, ou null. */
    @Nullable
    public static String unreachable(NavCatalog.StarSystem to) {
        if (to == currentSystem()) return "Vous êtes déjà dans ce système.";
        double d = distanceTo(to); NavCatalog.StarSystem from = currentSystem();
        if (from != null && Depart.origine(from.id)) {
            if (!Depart.prevu(from, to)) return "Le plan de vol tient en un saut : " + catalog().system(catalog().prevu.get(1)).name + ". Partout ailleurs, le Rethium ferme le passage.";
            if (Depart.monte()) return null;   // départ précipité : on part avec ce qu'on a
        } else if (Depart.origine(to.id)) return "La charge en Rethium y est hors échelle : plus aucun passage ne mène au système solaire.";
        else if (from != null && !catalog().linked(from.id, to.id)) {
            List<String> via = new ArrayList<>(); for (String q : catalog().neighbours(from.id)) if (catalog().neighbours(q).contains(to.id) && catalog().system(q) != null) via.add(catalog().system(q).name);
            return "Le Rethium ferme le passage." + (via.isEmpty() ? " Aucun couloir ne mène à ce système depuis ici." : " Passez par " + String.join(" ou ", via) + ".");
        }
        if (d > catalog().jump.maxLy + 1e-6) {
            return String.format(Locale.ROOT, "Hors de portée : %.1f al (saut maximal %.0f al).", d, catalog().jump.maxLy);
        }
        double need = fuelFor(to);
        if (fuel() + 1e-9 < need) return String.format(Locale.ROOT, "Matière noire insuffisante : %.2f g requis, %.2f g disponibles.", need, fuel());
        return null;
    }

    /** Saut normal (portée et carburant vérifiés). Renvoie une erreur, ou null si le saut est lancé. */
    @Nullable
    public static String jump(String systemId, String by) {
        if (state == null) return "Navigation non initialisée.";
        if (jumping() || Hyperspace.isActive()) return "Un saut est déjà en cours.";
        NavCatalog.StarSystem to = catalog().system(systemId);
        if (to == null) return "Système inconnu : " + systemId;
        String why = unreachable(to);
        if (why != null) return why;
        String drive = Depart.monte() ? null : fr.wecraft.rebirth.giant.JumpDrive.notReady(server);
        if (drive != null) return drive;
        if (JumpCall.hold(server, to, by)) return null;   // des personnes sont dehors : départ dans cinq minutes au plus
        return depart(systemId, by);
    }

    /** Départ effectif : tout est revérifié, le compte à rebours a pu durer. */
    @Nullable
    static String depart(String systemId, String by) {
        NavCatalog.StarSystem to = catalog().system(systemId);
        if (state == null || to == null) return "Système inconnu : " + systemId;
        if (jumping() || Hyperspace.isActive()) return "Un saut est déjà en cours.";
        String why = unreachable(to), drive = Depart.monte() ? null : fr.wecraft.rebirth.giant.JumpDrive.notReady(server);
        if (why != null) return why;
        if (drive != null) return drive;
        fr.wecraft.rebirth.giant.JumpDrive.discharge();
        consume(fuelFor(to));
        begin(to, durationFor(to), ShipMotion.forwardDirection(), by);
        return null;
    }

    /** Le prochain saut sera détourné vers un système situé à peu près entre le départ et la destination. */
    public static void armAnomaly(boolean on) {
        if (state == null) return;
        state.anomalyNext = on;
        state.setDirty();
    }

    public static boolean anomalyArmed() { return state != null && state.anomalyNext; }

    /**
     * Système d'arrivée d'un saut détourné : le système existant le plus proche du milieu du trajet (hors départ et
     * destination), dans un rayon d'un tiers du trajet ; sinon un système d'anomalie créé à mi-chemin.
     */
    private static NavCatalog.StarSystem anomalyTarget(NavCatalog.StarSystem from, NavCatalog.StarSystem to) {
        java.util.Random r = new java.util.Random();
        double mx = (from.x + to.x) / 2 + (r.nextDouble() - 0.5) * 0.2 * Math.abs(to.x - from.x);
        double my = (from.y + to.y) / 2 + (r.nextDouble() - 0.5) * 0.2 * Math.abs(to.y - from.y);
        double trip = Math.hypot(to.x - from.x, to.y - from.y);
        NavCatalog.StarSystem best = null;
        double bd = trip / 3;
        for (NavCatalog.StarSystem s : catalog().systems) {
            if (s == from || s == to) continue;
            double d = Math.hypot(s.x - mx, s.y - my);
            if (d < bd) { bd = d; best = s; }
        }
        if (best != null) return best;
        NavCatalog cat = catalog().copy();
        NavCatalog.StarSystem made = cat.generateAt(mx, my, System.nanoTime(), time());
        setCatalog(cat, true);
        return catalog().system(made.id);
    }

    /** Saut forcé (admin) : ni portée ni carburant. */
    @Nullable
    public static String forceJump(String systemId, @Nullable Integer seconds, @Nullable Direction direction, String by) {
        if (state == null) return "Navigation non initialisée.";
        NavCatalog.StarSystem to = catalog().system(systemId);
        if (to == null) return "Système inconnu : " + systemId;
        if (jumping()) state.jumpTo = null;
        int s = seconds != null ? seconds : (to == currentSystem() ? 10 : durationFor(to));
        begin(to, Math.max(1, s), direction != null ? direction : ShipMotion.forwardDirection(), by);
        return null;
    }

    /** Vrai si cette personne est sur une planète du système où se trouve le vaisseau. */
    /** Cette planète tourne-t-elle dans le système où se trouve le vaisseau ? */
    public static boolean presente(String dim) { for (NavCatalog.Planet p : placedPlanets()) if (dim.equals(p.dimension)) return true; return false; }
    static boolean inCurrentSystem(ServerPlayer p) { return exitPlanet(p.level().dimension().location().toString(), p.getUUID()) != null; }

    /** Nom de la planète de ce monde, vide ailleurs. */
    static String planetName(ServerLevel l) { NavCatalog.Planet p = anyPlanet(l.dimension().location().toString(), null); return p == null ? "" : p.name; }

    /** Nom affiché du lieu (planète, sinon espace) pour un signal de détresse. */
    public static String placeName(Level l) { String n = l instanceof ServerLevel sl ? planetName(sl) : ""; return n.isEmpty() ? "dans l'espace" : "sur " + n; }

    static void forgetStranded(UUID id) { unstrand(id); if (state != null && state.origins.remove(id.toString()) != null) state.setDirty(); }

    /** Rayon (blocs, autour du volume du vaisseau) dans lequel navettes et scaphandriers sont emportés par un saut. */
    public static final double CARRY_RADIUS = 256;

    /**
     * Au départ d'un saut : ce qui flotte trop loin du Meridian n'est pas emporté et reste dans le système de départ
     * (dimension d'attente, à sa position dans ce système), jusqu'à ce que le vaisseau y revienne.
     */
    private static void leaveBehind(@Nullable NavCatalog.StarSystem from) {
        if (from == null || server == null) return;
        ServerLevel space = spaceLevel(server), deep = deepLevel(server);
        if (space == null || deep == null) return;
        AABB carry = ShipMotion.zone(server).inflate(CARRY_RADIUS);
        long now = server.getTickCount();
        if (SableCompat.available()) {
            for (Object sub : SableCompat.intersecting(space, new AABB(-3.0e7, -2048, -3.0e7, 3.0e7, 4096, 3.0e7))) {
                UUID id = SableCompat.id(sub);
                AABB b = SableCompat.bounds(sub);
                if (id == null || b == null || carry.intersects(b)) continue;
                strand(id, from);
                for (Entity on : space.getEntities((Entity) null, b.inflate(2), Entity::isAlive)) strand(on.getUUID(), from);
                if (SableCompat.warp(sub, deep, ShipMotion.toSystem(b.getCenter())))
                    RebirthMod.LOGGER.info("Navette « {} » laissée dans {} (trop loin du Meridian au saut)", SableCompat.name(sub), from.id);
            }
        }
        List<Entity> left = new ArrayList<>();
        for (Entity e : space.getAllEntities()) {
            if (!e.isAlive() || e.isPassenger() || carry.contains(e.position()) || SableCompat.onSubLevel(space, e.position())) continue;
            left.add(e);
        }
        for (Entity e : left) {
            strand(e.getUUID(), from);
            send(e, deep, ShipMotion.toSystem(e.position()), now);
            if (e instanceof ServerPlayer pl) pl.displayClientMessage(Component.literal("Le Meridian a sauté sans vous : vous restez dans le système " + from.name + ".").withStyle(ChatFormatting.RED), false);
        }
    }

    /** Arrivée immédiate (admin, sans animation). */
    public static void setSystem(String systemId) {
        state.current = systemId; visit();
        state.jumpTo = null;
        state.setDirty();
        syncAll();
        MeridianNav.changed();
    }

    private static Direction headingTo(NavCatalog.StarSystem to) {
        NavCatalog.StarSystem from = currentSystem();
        double dx = to.x - from.x, dy = to.y - from.y;
        if (Math.abs(dx) > Math.abs(dy)) return dx > 0 ? Direction.EAST : Direction.WEST;
        return dy > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /**
     * Le saut ne téléporte rien : derrière l'animation, l'univers se déplace pour placer le Meridian dans le système
     * visé. Tout ce qui est assez près du vaisseau (navettes, scaphandriers, objets) est emporté avec lui ; ce qui est
     * plus loin reste dans le système de départ (dimension d'attente) jusqu'au retour du Meridian.
     */
    private static void begin(NavCatalog.StarSystem to, int seconds, Direction dir, String by) {
        NavCatalog.StarSystem from = currentSystem();
        state.jumpAnnounced = to.id;
        if (Depart.prevu(from, to)) { NavCatalog.StarSystem perdu = Depart.deviation(); if (perdu != null) { RebirthMod.LOGGER.info("Départ précipité : le saut vers {} ressortira dans {}", to.id, perdu.id); to = perdu; state.anomalyNext = false; } }
        if (state.anomalyNext && from != null && to != from) {
            NavCatalog.StarSystem detour = anomalyTarget(from, to);
            if (detour != null) {
                RebirthMod.LOGGER.info("Anomalie : le saut vers {} sera détourné vers {}", to.id, detour.id);
                MeridianNav.event("ADMIN", "Anomalie armée : le saut vers " + to.name + " arrivera dans " + detour.name + ".");
                to = detour;
            }
            state.anomalyNext = false;
        }
        state.jumpFrom = from == null ? null : from.id;
        List<ServerPlayer> behind = from == null || to == from ? List.of() : JumpCall.outside(server);
        JumpCall.reset();
        leaveBehind(from);
        for (ServerPlayer p : behind) {
            if (isPlanetDimension(p.serverLevel())) strand(p.getUUID(), from);
            JumpCall.leftBehind(p, from.name);
        }
        state.jumpTo = to.id;
        state.jumpSeconds = seconds;
        state.jumpDirection = dir.getName();
        state.jumpElapsedMs = 0;
        state.setDirty();
        Hyperspace.start(server, seconds, dir);
        syncAll(); // les planètes de départ disparaissent
        NavCatalog.StarSystem shown = catalog().system(state.jumpAnnounced);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("nav.rebirth.jump_started", shown != null ? shown.name : to.name, seconds)
                .withStyle(ChatFormatting.AQUA), false);
        RebirthMod.LOGGER.info("Saut vers {} ({} s), demandé par {}", to.id, seconds, by);
        MeridianNav.event(by, "lance un saut vers " + (shown != null ? shown.name : to.name) + " (" + seconds + " s).");
        MeridianNav.changed();
    }

    private static void arrive() {
        NavCatalog.StarSystem to = catalog().system(state.jumpTo);
        NavCatalog.StarSystem from = catalog().system(state.jumpFrom);
        boolean detoured = state.jumpAnnounced != null && !state.jumpAnnounced.equals(state.jumpTo);
        state.current = to != null ? to.id : state.current; visit();
        state.jumpTo = null;
        state.jumpFrom = null;
        state.jumpAnnounced = null;
        state.setDirty();
        if (to != null) ShipMotion.arriveIn(to, from);
        else ShipMotion.reset();
        syncAll();
        if (to != null && detoured && from != null && Depart.origine(from.id)) Depart.egare(server, to);
        else if (to != null) {
            server.getPlayerList().broadcastSystemMessage((detoured
                    ? Component.literal("⚠ Anomalie hyperspatiale : sortie de saut imprévue dans le système " + to.name + ".").withStyle(ChatFormatting.GOLD)
                    : Component.translatable("nav.rebirth.arrived", to.name).withStyle(ChatFormatting.AQUA)), false);
            MeridianNav.event("NAVIGATION", (detoured ? "Sortie de saut imprévue (anomalie) dans le système " : "Arrivée dans le système ") + to.name + ".");
        }
        MeridianNav.changed();
    }

    // =================================================================== catalogue

    /** Remplace le catalogue (édition par le Meridian ou commande). */
    public static void setCatalog(NavCatalog c, boolean persist) {
        catalog = c;
        if (state != null) {
            if (persist) state.catalogJson = c.toJson();
            if (c.system(state.current) == null) state.current = c.start;
            state.setDirty();
        }
        syncAll();
    }

    public static void resetCatalog() {
        state.catalogJson = null;
        setCatalog(NavCatalog.loadDefault(), false);
        MeridianNav.changed();
    }

    // =================================================================== liaisons com

    public static Map<String, NavState.ComLinkInfo> comlinks() {
        return state == null ? Map.of() : state.comlinks;
    }

    public static void updateComLink(String id, String name, Level level, Vec3 worldPos, boolean onSubLevel) {
        if (state == null) return;
        NavState.ComLinkInfo c = state.comlinks.computeIfAbsent(id, k -> new NavState.ComLinkInfo());
        c.id = id;
        c.name = name;
        c.dimension = level.dimension().location().toString();
        c.x = worldPos.x;
        c.y = worldPos.y;
        c.z = worldPos.z;
        c.onSubLevel = onSubLevel;
        c.lastSeen = System.currentTimeMillis();
        state.setDirty();
        MeridianNav.markDirty();
    }

    /** Renommages demandés à distance (Meridian), appliqués au bloc à son prochain passage. */
    private static final Map<String, String> PENDING_RENAMES = new java.util.concurrent.ConcurrentHashMap<>();

    public static void renameComLink(String id, String name) {
        NavState.ComLinkInfo c = state == null ? null : state.comlinks.get(id);
        if (c != null) {
            c.name = name;
            state.setDirty();
        }
        PENDING_RENAMES.put(id, name);
        MeridianNav.changed();
    }

    /** Nom imposé à distance pour ce bloc, consommé une fois. */
    @Nullable
    public static String takeRename(String id) {
        return PENDING_RENAMES.remove(id);
    }

    public static void removeComLink(String id) {
        if (state != null && state.comlinks.remove(id) != null) state.setDirty();
    }

    /** Étoiles du système actuel (aucune pendant un saut). */
    public static List<NavCatalog.Sun> placedSuns() {
        if (jumping()) return List.of();
        NavCatalog.StarSystem s = currentSystem();
        return s == null || s.suns == null ? List.of() : s.suns;
    }

    // =================================================================== synchronisation client

    private static PlanetsPayload payload() {
        return payload(jumping() ? null : currentSystem(), RebirthConfig.SPACE_DIMENSION.get(), currentSystem());
    }

    /** Planètes et étoiles de « shown » (aucune si null), affichées dans « dimension ». */
    private static PlanetsPayload payload(@Nullable NavCatalog.StarSystem shown, String dimension, @Nullable NavCatalog.StarSystem named) {
        List<PlanetsPayload.Visual> list = new ArrayList<>();
        for (NavCatalog.Planet p : shown == null ? List.<NavCatalog.Planet>of() : shown.planets) {
            int color = 0xAACCFF;
            try {
                color = Integer.parseInt(p.atmosphere.replace("#", ""), 16);
            } catch (Exception ignored) {
            }
            NavCatalog.Orbit o = p.orbit;
            list.add(new PlanetsPayload.Visual(p.id, p.name, p.x(), p.y(), p.z(), (float) p.size, p.style == null ? "rocky_grey" : p.style,
                    color, (float) p.spin, p.ring, p.rethium,
                    o == null ? null : new double[] {o.center[0], o.center[1], o.center[2], o.radius, o.periodHours, o.phase, o.incl}));
        }
        NavCatalog.StarSystem s = named;
        for (NavCatalog.Sun sun : shown == null || shown.suns == null ? List.<NavCatalog.Sun>of() : shown.suns) {
            int color = 0xFFF0C0;
            try {
                color = Integer.parseInt(sun.color.replace("#", ""), 16);
            } catch (Exception ignored) {
            }
            list.add(new PlanetsPayload.Visual("sun:" + sun.name, sun.name, sun.x(), sun.y(), sun.z(), (float) sun.size, "star", color, 0.05f, false, false, null));
        }
        return new PlanetsPayload(dimension, s == null ? "" : s.name, list, !DEEP_SPACE.equals(dimension), "");
    }

    public static void syncAll() {
        if (server == null) return;
        PlanetsPayload main = payload();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(p, isDeepSpace(p.level()) ? strandedPayload(p) : withHere(main, p));
    }

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, isDeepSpace(p.level()) ? strandedPayload(p) : withHere(payload(), p));
        if (state != null) ShipMotion.sync(server, p);
    }

    /** Ajoute la planète où se trouve le joueur (pour dessiner le ciel vu depuis sa surface). */
    private static PlanetsPayload withHere(PlanetsPayload base, ServerPlayer pl) {
        String dim = pl.level().dimension().location().toString();
        if (dim.equals(base.dimension()) || state == null) return base;
        NavCatalog.Planet here = exitPlanet(dim, pl.getUUID());
        return here == null ? base : new PlanetsPayload(base.dimension(), base.system(), base.planets(), base.framed(), here.id);
    }

    private static PlanetsPayload strandedPayload(ServerPlayer p) {
        NavCatalog.StarSystem s = strandedSystem(p.getUUID());
        return payload(s, DEEP_SPACE, s);
    }

    // =================================================================== événements

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent e) {
        server = e.getServer();
        state = NavState.get(server);
        NavClock.set(state.clockFactor, state.clockTick, state.clockTime);
        NavCatalog c = null;
        if (state.catalogJson != null) {
            try {
                c = NavCatalog.parse(state.catalogJson);
            } catch (Exception ex) {
                RebirthMod.LOGGER.error("Catalogue de navigation sauvegardé illisible, retour au catalogue par défaut", ex);
            }
        }
        NavCatalog def = NavCatalog.loadDefault();
        if (c != null && c.version < def.version) {
            // Nouvelle version du catalogue d'origine (étoiles, orbites…) : on remplace l'ancienne copie.
            RebirthMod.LOGGER.info("Catalogue de navigation : passage de la version {} à {} (catalogue d'origine)", c.version, def.version);
            c = null;
            state.catalogJson = null;
            state.setDirty();
        }
        if (c != null) for (var sy : c.systems) for (var pl : sy.planets) if (pl.info != null && pl.info.stream().noneMatch(i -> "À voir".equals(i.k)))   // catalogue retouché à la console : on lui ajoute seulement les merveilles
            for (var so : def.systems) for (var po : so.planets) if (po.id.equals(pl.id) && po.info != null) for (var i : po.info) if ("À voir".equals(i.k)) pl.info.add(i);
        catalog = c != null ? c : def;
        if (state.current == null || catalog.system(state.current) == null) {
            state.current = catalog.start;
            state.setDirty();
        }
        // Saut interrompu par un arrêt du serveur : on reprend l'animation pour la durée restante
        if (state.jumpTo != null) {
            int remaining = (int) Math.max(5, state.jumpSeconds - state.jumpElapsedMs / 1000);
            state.jumpSeconds = remaining;
            state.jumpElapsedMs = 0;
            Hyperspace.start(server, remaining, Direction.byName(state.jumpDirection) != null ? Direction.byName(state.jumpDirection) : Direction.NORTH);
        }
        RebirthMod.LOGGER.info("Navigation : système {} ({} systèmes au catalogue), matière noire {} g", state.current, catalog.systems.size(),
                String.format(Locale.ROOT, "%.2f", fuel()));
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        server = null;
        state = null;
        catalog = null;
        cooldown.clear();
        rethiumSince.clear();
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer bp) { fr.wecraft.rebirth.bridge.Bridge.sendTo(bp); sendClock(bp); dire(bp); }
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public void onTick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 20 == 7) { Depart.tick(e.getServer()); }
        if (state == null) return;
        MinecraftServer srv = e.getServer();
        long now = srv.getTickCount();

        if (state.jumpTo != null) {
            if (!Hyperspace.isActive()) {
                // Animation interrompue (/rebirth hyperspace stop) : sortie de saut prématurée, on reste au départ
                state.jumpTo = null;
                state.setDirty();
                syncAll();
                MeridianNav.changed();
            } else {
                long elapsed = Hyperspace.elapsedMillis(srv);
                if (now % 20 == 0) {
                    state.jumpElapsedMs = elapsed;
                    state.setDirty();
                }
                if (elapsed >= Hyperspace.TIMER_DELAY_MS + state.jumpSeconds * 1000L) arrive();
            }
        }

        ShipMotion.tick(srv);
        fr.wecraft.rebirth.shield.ForceField.tick(srv);
        fr.wecraft.rebirth.ship.ShipChunkLoader.tick(srv);
        if (srv.getTickCount() % 20 == 0) fr.wecraft.rebirth.bridge.Bridge.sync(srv, srv.getTickCount() % 200 == 0);
        if (now % PORTAL_INTERVAL == 0) {
            portals(srv, now);
            returns(srv, now);
            strandedPortals(srv, now);
        }
        simTick(srv, now);
        if (now % 20 == 7) rescue(srv, now);
        if (now % 6000 == 1200) fr.wecraft.rebirth.ship.ShipCommands.autoCalibrate(srv);
        if (now % 10 == 0) rethium(srv, now);
        if (now % 1200 == 0) cooldown.values().removeIf(t -> t < now);
    }

    // =================================================================== simulations (essais d'organisateur)

    /** Entrée simulée en attente : la navette (ou le joueur seul) passe après la cinématique. */
    private record Sim(Object sub, UUID player, ServerLevel from, NavCatalog.Planet planet, long start) {}
    private static final java.util.List<Sim> sims = new java.util.ArrayList<>();

    @Nullable
    private static Object shipAround(ServerPlayer pl) {
        List<Object> subs = SableCompat.intersecting(pl.level(), pl.getBoundingBox().inflate(4));
        return subs.isEmpty() ? null : subs.get(0);
    }

    /**
     * Essai : comme si la navette Create où l'on est assis plongeait dans une planète (avec ou sans Rethium) —
     * cinématique, puis passage avec tout ce qui est à bord. Sans navette, le joueur passe seul.
     */
    public static String simulateEntry(ServerPlayer pl, boolean rethium) {
        MinecraftServer srv = pl.getServer();
        NavCatalog.Planet target = null;
        java.util.List<NavCatalog.Planet> pool = new java.util.ArrayList<>();
        NavCatalog.StarSystem cur = currentSystem();
        if (cur != null) pool.addAll(cur.planets);
        for (NavCatalog.StarSystem sy : catalog().systems) pool.addAll(sy.planets);
        for (NavCatalog.Planet p : pool) if (p.rethium == rethium && level(srv, p.dimension) != null) { target = p; break; }
        if (target == null) return rethium ? "Aucune planète à Rethium dans le catalogue." : "Aucune planète sans Rethium avec un monde chargeable.";
        Object sub = shipAround(pl);
        AABB near = (sub != null && SableCompat.bounds(sub) != null ? SableCompat.bounds(sub) : pl.getBoundingBox()).inflate(6);
        int col = 0x9cc8ff;
        try { col = Integer.parseInt(target.atmosphere.replace("#", ""), 16); } catch (Exception ignored) {}
        for (ServerPlayer o : ((ServerLevel) pl.level()).players())
            if (near.contains(o.position()))
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(o, new EntryPayload(target.name, col, target.rethium, ENTRY_TICKS));
        if (!rethium) fr.wecraft.rebirth.monde.Lois.prevoir(level(srv, target.dimension), arrivalPoint(target, center(target, true), true));
        sims.add(new Sim(sub, pl.getUUID(), (ServerLevel) pl.level(), target, srv.getTickCount()));
        return (sub != null ? "Navette « " + SableCompat.name(sub) + " »" : "Pas de navette autour : vous passez seul") + " → " + target.name
                + (rethium ? " (Rethium)" : "") + " dans " + ENTRY_TICKS / 20 + " s.";
    }

    /** Essai : sortie de la planète vers l'espace, comme en montant au-dessus du plafond. */
    public static String simulateExit(ServerPlayer pl) {
        MinecraftServer srv = pl.getServer();
        ServerLevel level = (ServerLevel) pl.level();
        if (!isPlanetDimension(level)) return "Vous n'êtes pas sur une planète.";
        ServerLevel space = spaceLevel(srv);
        if (space == null) return "Dimension du vaisseau introuvable.";
        String dim = level.dimension().location().toString();
        long now = srv.getTickCount();
        Object sub = shipAround(pl);
        if (sub != null) {
            UUID id = SableCompat.id(sub);
            AABB b = SableCompat.bounds(sub);
            NavCatalog.Planet p = exitPlanet(dim, id);
            if (id != null && b != null && SableCompat.warp(sub, space, exitPoint(p, b.getCenter()))) {
                cooldown.put(id, now + COOLDOWN_TICKS);
                rethiumSince.remove(id);
                return "Navette « " + SableCompat.name(sub) + " » remontée dans l'espace.";
            }
            return "La navette n'a pas pu être déplacée (Sable absent ?).";
        }
        rethiumSince.remove(pl.getUUID());
        send(pl, space, exitPoint(exitPlanet(dim, pl.getUUID()), pl.position()), now);
        return "Remonté seul dans l'espace.";
    }

    private static void simTick(MinecraftServer srv, long now) {
        if (sims.isEmpty()) return;
        for (java.util.Iterator<Sim> it = sims.iterator(); it.hasNext(); ) {
            Sim sm = it.next();
            if (now - sm.start() < ENTRY_TICKS) continue;
            if (sm.sub() == null && !sm.planet().rethium && now - sm.start() < ENTRY_TICKS + 200 && level(srv, sm.planet().dimension) instanceof ServerLevel d && !fr.wecraft.rebirth.monde.Lois.pret(d, arrivalPoint(sm.planet(), center(sm.planet(), true), true))) continue;
            it.remove();
            NavCatalog.Planet p = sm.planet();
            ServerLevel dest = level(srv, p.dimension);
            if (dest == null) continue;
            if (sm.sub() != null) {
                UUID id = SableCompat.id(sm.sub());
                AABB b = SableCompat.bounds(sm.sub());
                Vec3 at = arrivalPoint(p, center(p, true), true);
                if (!p.rethium) at = above(dest, at, b);
                if (SableCompat.warp(sm.sub(), dest, at) && id != null) {
                    cooldown.put(id, now + COOLDOWN_TICKS);
                    putOrigin(id, p.id);
                    if (p.rethium) rethiumSince.put(id, now);
                }
            } else {
                ServerPlayer pl = srv.getPlayerList().getPlayer(sm.player());
                if (pl == null) continue;
                Vec3 at = arrivalPoint(p, center(p, true), true);
                send(pl, dest, p.rethium ? at : ground(dest, at), now);
                if (p.rethium) pl.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 20 * 60, 0, false, false, true));
                putOrigin(pl.getUUID(), p.id);
                if (p.rethium) rethiumSince.put(pl.getUUID(), now);
            }
        }
    }

    // =================================================================== portails

    public static AABB portalBox(NavCatalog.Planet p) {
        return portalBox(p, true);
    }

    /** Volume d'entrée d'une planète ; framed : planète du système actuel, vue depuis le Meridian mobile. */
    public static AABB portalBox(NavCatalog.Planet p, boolean framed) {
        double h = p.size * (0.5 + ATMOSPHERE_MARGIN);
        Vec3 c = center(p, framed);
        return new AABB(c.x - h, c.y - h, c.z - h, c.x + h, c.y + h, c.z + h);
    }

    /** Centre monde d'une planète (repère du Meridian mobile pour le système actuel, catalogue sinon), orbite comprise. */
    public static Vec3 center(NavCatalog.Planet p, boolean framed) {
        double[] q = p.posAt(time());
        return framed ? ShipMotion.world(q) : new Vec3(q[0], q[1], q[2]);
    }

    /** Temps de jeu partagé (s) : sert aux orbites, identiques sur le serveur et les clients. */
    /** Règle l'horloge des astres : facteur d'écoulement (1 = normal, 0 = figé), saut en avant (s). */
    public static void setClock(double factor, double advanceSeconds) {
        if (server == null || state == null) return;
        long tick = server.overworld().getGameTime();
        double now = time() + advanceSeconds;
        NavClock.set(factor, tick, now);
        state.clockFactor = factor; state.clockTick = tick; state.clockTime = now;
        state.setDirty();
        net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(new NavClock.Payload(factor, tick, now));
        MeridianNav.changed();
    }

    public static void sendClock(ServerPlayer p) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new NavClock.Payload(NavClock.factor, NavClock.anchorTick, NavClock.anchorTime));
    }

    public static double time() {
        return server == null ? 0 : NavClock.at(server.overworld().getGameTime());
    }

    private static boolean onCooldown(UUID id, long now) {
        Long t = cooldown.get(id);
        return t != null && t > now;
    }

    /** Point d'arrivée dans la dimension de la planète, en conservant la disposition des arrivants. */
    private static Vec3 arrivalPoint(NavCatalog.Planet p, Vec3 entry, boolean framed) {
        double half = p.size * 0.5;
        Vec3 c = center(p, framed);
        // Dans le repère de la planète (qui tourne avec l'univers autour du Meridian)
        Vec3 local = framed ? ShipFrame.rotY(entry.subtract(c), ShipMotion.yaw()) : entry.subtract(c);
        double dx = Math.max(-half, Math.min(half, local.x));
        double dz = Math.max(-half, Math.min(half, local.z));
        return new Vec3(dx, RebirthConfig.PLANET_ARRIVAL_Y.get(), dz);
    }

    /** Navettes en cours d'entrée atmosphérique : id → tick du début (la bascule se fait ENTRY_TICKS plus tard). */
    private static final java.util.Map<UUID, Long> entering = new java.util.HashMap<>();
    public static final int ENTRY_TICKS = 140;

    private static void portals(MinecraftServer srv, long now) {
        ServerLevel space = spaceLevel(srv);
        for (NavCatalog.Planet p : placedPlanets()) enter(srv, space, p, now, null);
    }

    /** Dans la dimension d'attente : chaque naufragé voit (et peut rejoindre) les planètes de son propre système. */
    private static void strandedPortals(MinecraftServer srv, long now) {
        ServerLevel deep = deepLevel(srv);
        if (deep == null || state.stranded.isEmpty()) return;
        java.util.Set<String> systems = new java.util.HashSet<>(state.stranded.values());
        for (String sid : systems) {
            NavCatalog.StarSystem s = catalog().system(sid);
            if (s == null) continue;
            for (NavCatalog.Planet p : s.planets) enter(srv, deep, p, now, sid);
        }
    }

    /** Passage vers la planète p depuis « from » ; onlySystem : ne prendre que les naufragés de ce système. */
    private static void enter(MinecraftServer srv, ServerLevel from, NavCatalog.Planet p, long now, @Nullable String onlySystem) {
        {
            boolean framed = onlySystem == null;
            AABB box = portalBox(p, framed);
            ServerLevel dest = level(srv, p.dimension);
            if (dest == null) return;
            ServerLevel space = from;
            // Quelqu'un approche : son point d'arrivée se prépare, pour qu'il se pose sans attente face à un beau lieu
            if (!p.rethium) { AABB near = box.inflate(160); for (ServerPlayer pl : space.players()) if (near.contains(pl.position())) fr.wecraft.rebirth.monde.Lois.prevoir(dest, arrivalPoint(p, pl.position(), framed)); }
            // Navettes Sable : elles passent entières, passagers compris
            java.util.List<AABB> aboard = new java.util.ArrayList<>();
            for (Object sub : SableCompat.intersecting(space, box)) {
                AABB sb = SableCompat.bounds(sub);
                if (sb != null) aboard.add(sb.inflate(4));
            }
            for (Object sub : SableCompat.intersecting(space, box)) {
                UUID id = SableCompat.id(sub);
                if (id == null || onCooldown(id, now)) continue;
                if (onlySystem != null && !onlySystem.equals(state.stranded.get(id.toString()))) continue;
                AABB b = SableCompat.bounds(sub);
                // Entrée atmosphérique : la navette « chauffe » ENTRY_TICKS avant de passer ; les gens à bord voient la cinématique
                Long started = entering.get(id);
                if (started == null || now - started > ENTRY_TICKS + 100) {
                    entering.put(id, now);
                    AABB near = (b != null ? b : box).inflate(6);
                    int col = 0x9cc8ff;
                    try { col = Integer.parseInt(p.atmosphere.replace("#", ""), 16); } catch (Exception ignored) {}
                    for (ServerPlayer pl : space.players())
                        if (near.contains(pl.position()))
                            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(pl, new EntryPayload(p.name, col, p.rethium, ENTRY_TICKS));
                    continue;
                }
                if (now - started < ENTRY_TICKS) continue;
                entering.remove(id);
                Vec3 at = arrivalPoint(p, b != null ? b.getCenter() : center(p, framed), framed);
                // Toujours bien au-dessus du terrain construit (chunk chargé avant de lire la hauteur).
                if (!p.rethium) at = above(dest, at, b);
                if (SableCompat.warp(sub, dest, at)) {
                    cooldown.put(id, now + COOLDOWN_TICKS);
                    putOrigin(id, p.id);
                    if (p.rethium) rethiumSince.put(id, now);
                    RebirthMod.LOGGER.info("Navette « {} » → {}", SableCompat.name(sub), p.dimension);
                } else if (!warnedNoWarp) {
                    warnedNoWarp = true;
                    srv.getPlayerList().broadcastSystemMessage(Component.translatable("nav.rebirth.no_warp").withStyle(ChatFormatting.GOLD), false);
                }
            }
            // Entités (à pied, en scaphandre, objets) : téléportées
            for (Entity ent : space.getEntities((Entity) null, box, en -> en.isAlive() && !en.isSpectator() && !en.isPassenger())) {
                if (onCooldown(ent.getUUID(), now)) continue;
                if (onlySystem != null && !onlySystem.equals(state.stranded.get(ent.getUUID().toString()))) continue;
                // À bord d'une navette : on passe avec elle (sinon on arriverait seul, la navette restant derrière)
                Vec3 ep = ent.position();
                if (aboard.stream().anyMatch(a -> a.contains(ep))) continue;
                if (!p.rethium && !fr.wecraft.rebirth.monde.Lois.pret(dest, arrivalPoint(p, ep, framed))) continue;   // le point d'arrivée se cherche encore : au prochain passage
                // Rethium : monde vide noyé de brume, on arrive en haut et l'on descend lentement
                send(ent, dest, p.rethium ? arrivalPoint(p, ent.position(), framed) : ground(dest, arrivalPoint(p, ent.position(), framed)), now);
                if (p.rethium && ent instanceof net.minecraft.world.entity.LivingEntity le)
                    le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 20 * 60, 0, false, false, true));
                putOrigin(ent.getUUID(), p.id);
                if (p.rethium) rethiumSince.put(ent.getUUID(), now);
                if (ent instanceof ServerPlayer pl) {
                    pl.displayClientMessage(Component.translatable(p.rethium ? "nav.rebirth.entered_rethium" : "nav.rebirth.entered", p.name)
                            .withStyle(p.rethium ? ChatFormatting.RED : ChatFormatting.AQUA), true);
                }
            }
        }
    }

    /** En navette : on arrive au-dessus du relief et de ce qui y pousse. */
    private static Vec3 above(ServerLevel dest, Vec3 at, @Nullable AABB b) {
        double h = b == null ? 0 : b.getYsize();
        if (fr.wecraft.rebirth.monde.Mondes.de(dest) != null) return fr.wecraft.rebirth.monde.Lois.survol(dest, at, b == null ? 4 : Math.max(b.getXsize(), b.getZsize()) / 2, h, exitHeight(dest));
        return new Vec3(at.x, Math.max(at.y, ground(dest, at).y + 48 + h), at.z);
    }

    /** À pied : on arrive posé au sol (les navettes, elles, arrivent en altitude). */
    private static Vec3 ground(ServerLevel dest, Vec3 pos) {
        if (fr.wecraft.rebirth.monde.Mondes.de(dest) != null) return fr.wecraft.rebirth.monde.Lois.arrivee(dest, pos);
        // Sans chunk chargé, la carte des hauteurs renvoie le fond du monde : on arriverait sous terre.
        dest.getChunk(net.minecraft.util.Mth.floor(pos.x) >> 4, net.minecraft.util.Mth.floor(pos.z) >> 4);
        int h = dest.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(pos.x), (int) Math.floor(pos.z));
        return new Vec3(pos.x, Math.max(dest.getMinBuildHeight() + 1, h) + 0.1, pos.z);
    }

    private static void send(Entity ent, ServerLevel dest, Vec3 pos, long now) {
        cooldown.put(ent.getUUID(), now + COOLDOWN_TICKS);
        for (Entity passenger : ent.getIndirectPassengers()) cooldown.put(passenger.getUUID(), now + COOLDOWN_TICKS);
        float[] vue = ent instanceof ServerPlayer && !ent.isPassenger() ? fr.wecraft.rebirth.monde.Lois.regard(dest, pos) : null;   // à pied, on arrive face à ce que le lieu a de plus grand
        ent.changeDimension(new DimensionTransition(dest, pos, ent.getDeltaMovement().scale(0.2), vue == null ? ent.getYRot() : vue[0], vue == null ? ent.getXRot() : vue[1],
                DimensionTransition.DO_NOTHING));
    }

    /** Planète vers laquelle ressortir d'une dimension planétaire. */
    @Nullable
    private static NavCatalog.Planet exitPlanet(String dimension, @Nullable UUID id) {
        String o = id == null ? null : state.origins.get(id.toString());
        for (NavCatalog.Planet p : placedPlanets()) if (p.id.equals(o) && dimension.equals(p.dimension)) return p;
        for (NavCatalog.Planet p : placedPlanets()) if (dimension.equals(p.dimension)) return p;
        return null;
    }

    /** Planète d'origine dans tout le catalogue (le vaisseau a pu changer de système entre-temps). */
    @Nullable
    private static NavCatalog.Planet anyPlanet(String dimension, @Nullable UUID id) {
        String o = id == null ? null : state.origins.get(id.toString());
        NavCatalog.Planet p = o == null ? null : catalog().planet(o);
        if (p != null && dimension.equals(p.dimension)) return p;
        String sys = id == null ? null : state.stranded.get(id.toString());
        NavCatalog.StarSystem s = catalog().system(sys);
        if (s != null) for (NavCatalog.Planet q : s.planets) if (dimension.equals(q.dimension)) return q;
        for (NavCatalog.StarSystem t : catalog().systems) for (NavCatalog.Planet q : t.planets) if (dimension.equals(q.dimension)) return q;
        return null;
    }

    /**
     * Où ressortir d'une planète : dans l'espace du vaisseau si la planète est dans son système (et qu'il ne saute pas),
     * sinon dans la dimension d'attente, au même endroit du système abandonné. Renvoie null pour « espace du vaisseau ».
     */
    @Nullable
    private static NavCatalog.StarSystem leftBehind(String dimension, UUID id) {
        if (exitPlanet(dimension, id) != null) return null;
        NavCatalog.StarSystem s = systemOf(anyPlanet(dimension, id));
        if (s == null || (!jumping() && s.id.equals(currentSystem().id))) return null;
        return s;
    }

    private static void strand(UUID id, NavCatalog.StarSystem s) {
        if (!s.id.equals(state.stranded.put(id.toString(), s.id))) state.setDirty();
    }

    private static void unstrand(UUID id) {
        if (state.stranded.remove(id.toString()) != null) state.setDirty();
    }

    /**
     * Le vaisseau est (de retour) dans le système d'un naufragé : on le ramène dans l'espace du vaisseau,
     * exactement à la même position, avec sa navette.
     */
    private static void rescue(MinecraftServer srv, long now) {
        if (jumping() || state.stranded.isEmpty()) return;
        ServerLevel deep = deepLevel(srv);
        if (deep == null) return;
        String cur = currentSystem().id;
        ServerLevel space = spaceLevel(srv);
        for (Object sub : SableCompat.intersecting(deep, new AABB(-3.0e7, -2048, -3.0e7, 3.0e7, 4096, 3.0e7))) {
            UUID id = SableCompat.id(sub);
            AABB b = SableCompat.bounds(sub);
            if (id == null || b == null || !cur.equals(state.stranded.get(id.toString()))) continue;
            for (Entity on : deep.getEntities((Entity) null, b.inflate(2), Entity::isAlive)) unstrand(on.getUUID());
            // Positions de l'espace profond = repère du système : on les replace autour du Meridian mobile
            if (SableCompat.warp(sub, space, ShipMotion.world(b.getCenter().x, b.getCenter().y, b.getCenter().z))) {
                unstrand(id);
                cooldown.put(id, now + COOLDOWN_TICKS);
                RebirthMod.LOGGER.info("Navette « {} » récupérée dans l'espace profond", SableCompat.name(sub));
            }
        }
        List<Entity> back = new ArrayList<>();
        for (Entity ent : deep.getAllEntities()) {
            if (!ent.isAlive() || ent.isPassenger()) continue;
            String sys = state.stranded.get(ent.getUUID().toString());
            // Passagers d'une navette déjà rapatriée (étiquette effacée) ou naufragés de ce système.
            if (cur.equals(sys)) back.add(ent);
        }
        for (Entity ent : back) {
            unstrand(ent.getUUID());
            send(ent, space, ShipMotion.world(ent.getX(), ent.getY(), ent.getZ()), now);
            if (ent instanceof ServerPlayer pl) pl.displayClientMessage(Component.translatable("nav.rebirth.rescued", currentSystem().name).withStyle(ChatFormatting.AQUA), false);
        }
    }

    /** Point de sortie dans l'espace, juste au-dessus de l'atmosphère de la planète. */
    /** Point dans l'espace juste au-dessus de l'atmosphère d'une planète du système actuel (commande /rebirth nav tp). */
    public static Vec3 nearPlanet(NavCatalog.Planet p) {
        return exitPoint(p, Vec3.ZERO, true);
    }

    private static Vec3 exitPoint(@Nullable NavCatalog.Planet p, Vec3 from) {
        return exitPoint(p, from, true);
    }

    /** framed : sortie dans l'espace du Meridian mobile ; sinon dans la dimension d'attente (positions du catalogue). */
    private static Vec3 exitPoint(@Nullable NavCatalog.Planet p, Vec3 from, boolean framed) {
        if (p == null) {
            NavCatalog.Ship s = catalog().ship;
            return new Vec3(s.x + from.x * 0.2, s.y + 40, s.z + 600 + from.z * 0.2);
        }
        double half = p.size * 0.5;
        double dx = Math.max(-half, Math.min(half, from.x));
        double dz = Math.max(-half, Math.min(half, from.z));
        // Sortie au-dessus de la planète, là où elle se trouve maintenant (autour du Meridian mobile si framed)
        double[] q = p.posAt(time());
        Vec3 c = framed ? ShipMotion.world(q) : new Vec3(q[0], q[1], q[2]);
        Vec3 off = framed ? ShipFrame.rotY(new Vec3(dx, 0, dz), -ShipMotion.yaw()) : new Vec3(dx, 0, dz);
        return new Vec3(c.x + off.x, c.y + p.size * (0.5 + ATMOSPHERE_MARGIN) + 30, c.z + off.z);
    }

    public static boolean isPlanetDimension(ServerLevel level) {
        String dim = level.dimension().location().toString();
        if (NavCatalog.RETHIUM_DIMENSION.equals(dim)) return true;
        for (NavCatalog.StarSystem s : catalog().systems) for (NavCatalog.Planet p : s.planets) if (dim.equals(p.dimension)) return true;
        return false;
    }

    public static int exitHeight(ServerLevel level) {
        return level.getMaxBuildHeight() - 24;
    }

    private static void returns(MinecraftServer srv, long now) {
        ServerLevel space = spaceLevel(srv);
        ServerLevel deep = deepLevel(srv);
        for (ServerLevel level : srv.getAllLevels()) {
            if (level == space || !isPlanetDimension(level)) continue;
            String dim = level.dimension().location().toString();
            int exitY = exitHeight(level);
            AABB top = new AABB(-3.0e7, exitY, -3.0e7, 3.0e7, level.getMaxBuildHeight() + 512, 3.0e7);
            for (Object sub : SableCompat.intersecting(level, top)) {
                UUID id = SableCompat.id(sub);
                AABB b = SableCompat.bounds(sub);
                if (id == null || b == null || b.minY < exitY || onCooldown(id, now)) continue;
                NavCatalog.StarSystem lost = deep == null ? null : leftBehind(dim, id);
                if (lost == null && jumping()) continue; // pas de dimension d'attente : on patiente comme avant
                NavCatalog.Planet p = lost != null ? anyPlanet(dim, id) : exitPlanet(dim, id);
                if (lost != null) {
                    strand(id, lost);
                    // Tout ce qui est à bord reste du même système.
                    for (Entity on : level.getEntities((Entity) null, b.inflate(2), Entity::isAlive)) strand(on.getUUID(), lost);
                } else unstrand(id);
                if (SableCompat.warp(sub, lost != null ? deep : space, exitPoint(p, b.getCenter(), lost == null))) {
                    cooldown.put(id, now + COOLDOWN_TICKS);
                    rethiumSince.remove(id);
                    if (lost != null) RebirthMod.LOGGER.info("Navette « {} » : le vaisseau a quitté {}, sortie dans l'espace profond", SableCompat.name(sub), lost.id);
                }
            }
            List<Entity> leaving = new ArrayList<>();
            for (Entity ent : level.getAllEntities()) {
                if (ent.getY() > exitY && ent.isAlive() && !ent.isPassenger() && !ent.isSpectator() && !onCooldown(ent.getUUID(), now)) leaving.add(ent);
            }
            for (Entity ent : leaving) {
                NavCatalog.StarSystem lost = deep == null ? null : leftBehind(dim, ent.getUUID());
                if (lost == null && jumping()) continue;
                rethiumSince.remove(ent.getUUID());
                if (lost != null) {
                    strand(ent.getUUID(), lost);
                    send(ent, deep, exitPoint(anyPlanet(dim, ent.getUUID()), ent.position(), false), now);
                    if (ent instanceof ServerPlayer pl) pl.sendSystemMessage(Component.translatable("nav.rebirth.stranded", lost.name).withStyle(ChatFormatting.GOLD));
                    continue;
                }
                unstrand(ent.getUUID());
                NavCatalog.Planet p = exitPlanet(dim, ent.getUUID());
                if (p == null && ent instanceof ServerPlayer pl) pl.sendSystemMessage(Component.translatable("nav.rebirth.planet_gone").withStyle(ChatFormatting.GOLD));
                send(ent, space, exitPoint(p, ent.position()), now);
            }
        }
    }

    // =================================================================== Rethium

    private static void rethium(MinecraftServer srv, long now) {
        java.util.Set<String> dims = new java.util.HashSet<>();
        dims.add(NavCatalog.RETHIUM_DIMENSION);
        for (NavCatalog.StarSystem s : catalog().systems) for (NavCatalog.Planet p : s.planets) if (p.rethium) dims.add(p.dimension);
        for (String d : dims) {
            ServerLevel level = level(srv, d);
            if (level != null) rethium(level, now);   // monde vide : boucle sur zéro entité, coût négligeable
        }
    }

    private static void rethium(ServerLevel level, long now) {
        int limit = RebirthConfig.RETHIUM_SECONDS.get() * 20;
        // Navettes : elles explosent
        for (Object sub : SableCompat.intersecting(level, new AABB(-3.0e7, -2048, -3.0e7, 3.0e7, 4096, 3.0e7))) {
            UUID id = SableCompat.id(sub);
            if (id == null) continue;
            long since = rethiumSince.computeIfAbsent(id, k -> now);
            if (now - since >= limit) {
                AABB b = SableCompat.bounds(sub);
                if (b != null) blast(level, b);
                rethiumSince.put(id, now + 20L * 3600); // une seule explosion
            }
        }
        // Êtres vivants : compte à rebours puis explosion
        List<LivingEntity> doomed = new ArrayList<>();
        for (Entity ent : level.getAllEntities()) {
            if (!(ent instanceof LivingEntity le) || !le.isAlive() || le.isSpectator()) continue;
            long since = rethiumSince.computeIfAbsent(ent.getUUID(), k -> now);
            long left = limit - (now - since);
            if (left <= 0) doomed.add(le);
            else if (ent instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("nav.rebirth.rethium_countdown", (left + 19) / 20)
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            }
        }
        for (LivingEntity le : doomed) {
            level.explode(null, le.getX(), le.getY(), le.getZ(), 6.0f * RETHIUM_BLAST, true, Level.ExplosionInteraction.TNT);
            le.hurt(level.damageSources().source(RETHIUM_DAMAGE), Float.MAX_VALUE);
            rethiumSince.remove(le.getUUID());
        }
        // Nettoyage : ceux qui sont partis
        Iterator<Map.Entry<UUID, Long>> it = rethiumSince.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> en = it.next();
            if (now - en.getValue() > limit + 20L * 7200) it.remove();
        }
    }

    /** La coque cède : explosions réparties sur toute la navette. */
    private static void blast(ServerLevel level, AABB b) {
        RebirthMod.LOGGER.info("Rethium : explosion d'une navette ({})", b);
        // Explosion principale ×10, puis la coque est déchiquetée par des charges réparties.
        Vec3 c = b.getCenter();
        level.explode(null, c.x, c.y, c.z, 7.0f * RETHIUM_BLAST, true, Level.ExplosionInteraction.TNT);
        int nx = Math.max(1, (int) Math.ceil(b.getXsize() / 8)), ny = Math.max(1, (int) Math.ceil(b.getYsize() / 8)), nz = Math.max(1, (int) Math.ceil(b.getZsize() / 8));
        for (int i = 0; i < nx; i++) for (int j = 0; j < ny; j++) for (int k = 0; k < nz; k++) {
            double x = b.minX + (i + 0.5) * b.getXsize() / nx, y = b.minY + (j + 0.5) * b.getYsize() / ny, z = b.minZ + (k + 0.5) * b.getZsize() / nz;
            level.explode(null, x, y, z, 7.0f, true, Level.ExplosionInteraction.TNT);
        }
        for (Entity e : level.getEntities((Entity) null, b.inflate(4), en -> en instanceof LivingEntity && en.isAlive())) {
            e.hurt(level.damageSources().source(RETHIUM_DAMAGE), Float.MAX_VALUE);
        }
    }

    /** Envoie un joueur sur une planète (admin, tests). */
    public static boolean visit(ServerPlayer player, NavCatalog.Planet p) {
        ServerLevel dest = level(player.server, p.dimension);
        if (dest == null) return false;
        long now = player.server.getTickCount();
        putOrigin(player.getUUID(), p.id);
        if (p.rethium) rethiumSince.put(player.getUUID(), now);
        Vec3 c = new Vec3(0.5, 0, 0.5); if (fr.wecraft.rebirth.monde.Lois.pret(dest, c)) { send(player, dest, ground(dest, c), now); return true; }
        fr.wecraft.rebirth.monde.Lois.prevoir(dest, c).whenCompleteAsync((r, e) -> { if (!player.hasDisconnected()) send(player, dest, ground(dest, c), player.server.getTickCount()); }, player.server);   // une seconde de calcul, hors du fil du jeu
        return true;
    }
}
