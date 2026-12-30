package fr.wecraft.rebirth.nav;

import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Commandes de navigation (op niveau 2). */
public final class NavCommands {
    private static final SuggestionProvider<CommandSourceStack> SYSTEMS = (c, b) ->
            SharedSuggestionProvider.suggest(Navigation.catalog().systems.stream().map(s -> s.id), b);
    private static final SuggestionProvider<CommandSourceStack> PLANETS = (c, b) ->
            SharedSuggestionProvider.suggest(Navigation.catalog().systems.stream().flatMap(s -> s.planets.stream()).map(p -> p.id), b);
    private static final SuggestionProvider<CommandSourceStack> HERE_PLANETS = (c, b) -> {
        NavCatalog.StarSystem cur = Navigation.currentSystem();
        return SharedSuggestionProvider.suggest(cur == null ? java.util.stream.Stream.<String>empty() : cur.planets.stream().map(p -> p.id), b);
    };
    private static final SuggestionProvider<CommandSourceStack> DIRS = (c, b) ->
            SharedSuggestionProvider.suggest(new String[] {"north", "south", "east", "west", "up", "down"}, b);

    private static int clock(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, double factor, double advance) {
        Navigation.setClock(factor, advance);
        return clockStatus(c);
    }

    private static int clockStatus(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) {
        double f = NavClock.factor, t = Navigation.time();
        String speed = f == 0 ? "figé" : f == 1 ? "normal (1 s = 1 s)" : String.format(java.util.Locale.ROOT, "×%s (1 s = %s)", fmt(f), human(Math.abs(f)) + (f < 0 ? " à rebours" : ""));
        StringBuilder sb = new StringBuilder("Temps des astres : " + speed + " · horloge " + human(t) + ".");
        NavCatalog.StarSystem sys = Navigation.currentSystem();
        if (sys != null) for (NavCatalog.Planet p : sys.planets) if (p.orbit != null) {
            double turns = t / Math.max(0.01, p.orbit.periodHours * 3600.0);
            sb.append(String.format(java.util.Locale.ROOT, "\n  %s : année %s, %.0f° sur l'orbite", p.name, human(p.orbit.periodHours * 3600), ((p.orbit.angleDeg(t) % 360) + 360) % 360));
            if (sb.length() > 1500) break;
            if (turns < 0) break;
        }
        return ok(c, Component.literal(sb.toString()));
    }

    /** Durée lisible : 42 s, 3 min, 5,2 h, 12 j. */
    private static String human(double s) {
        if (s < 120) return String.format(java.util.Locale.ROOT, "%.0f s", s);
        if (s < 7200) return String.format(java.util.Locale.ROOT, "%.0f min", s / 60);
        if (s < 172800) return String.format(java.util.Locale.ROOT, "%.1f h", s / 3600);
        return String.format(java.util.Locale.ROOT, "%.1f j", s / 86400);
    }

    private static int loadCatalog(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String path, String label) {
        NavCatalog cat = NavCatalog.loadResource(path);
        if (cat.systems.isEmpty()) return fail(c, Component.literal("Catalogue illisible : " + path));
        Navigation.setCatalog(cat, true);
        ShipMotion.reset();
        MeridianNav.changed();
        return ok(c, Component.literal("Catalogue chargé : " + label + ". Le Meridian est dans « " + Navigation.currentSystem().name + " »."));
    }

    private static int galaxy(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, int count, long seed) {
        NavCatalog cat = Navigation.catalog().copy();
        int n = cat.generateGalaxy(count, seed, Navigation.time());
        Navigation.setCatalog(cat, true);
        MeridianNav.changed();
        return ok(c, Component.literal(n + " systèmes générés (graine " + seed + "), visibles sur la carte interstellaire."));
    }

    private static int tpNear(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String id = StringArgumentType.getString(c, "planete");
        NavCatalog.StarSystem cur = Navigation.currentSystem();
        NavCatalog.Planet target = null;
        if (cur != null) for (NavCatalog.Planet p : cur.planets) if (p.id.equalsIgnoreCase(id) || p.name.equalsIgnoreCase(id)) target = p;
        if (target == null) {
            c.getSource().sendFailure(Component.literal("« " + id + " » n'est pas dans le système actuel (" + (cur == null ? "?" : cur.name) + "). Sautez d'abord, ou /rebirth nav system <système>."));
            return 0;
        }
        net.minecraft.server.level.ServerPlayer pl = c.getSource().getPlayerOrException();
        net.minecraft.server.level.ServerLevel space = Navigation.spaceLevel(c.getSource().getServer());
        if (space == null) { c.getSource().sendFailure(Component.literal("Dimension du vaisseau introuvable.")); return 0; }
        net.minecraft.world.phys.Vec3 at = Navigation.nearPlanet(target);
        pl.teleportTo(space, at.x, at.y, at.z, pl.getYRot(), 60f);
        return ok(c, Component.literal("Téléporté au-dessus de " + target.name + " (" + Math.round(at.x) + ", " + Math.round(at.y) + ", " + Math.round(at.z) + ")."));
    }

    private static int orbits(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, boolean echelle) {
        NavCatalog cat = Navigation.catalog().copy();
        int n = cat.addOrbits(Navigation.time(), echelle);
        Navigation.setCatalog(cat, true);
        MeridianNav.changed();
        return ok(c, Component.literal(n + " planètes en orbite" + (echelle
                ? String.format(Locale.ROOT, " ; distances à l'échelle : 1 UA = %.0f blocs (30 min à %.0f blocs/s), la Terre fait le tour du Soleil en 48 h.", cat.ship.cruise * 1800, cat.ship.cruise)
                : " (distances inchangées).")));
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // /hyperspace anomalie nextjump : le prochain saut arrive dans un système à mi-chemin (admins)
        d.register(Commands.literal("hyperspace").requires(s -> s.hasPermission(2))
                .then(Commands.literal("anomalie")
                        .then(Commands.literal("nextjump").executes(c -> {
                            Navigation.armAnomaly(true);
                            return ok(c, Component.literal("Anomalie armée : le prochain saut sortira dans un système situé à peu près entre le départ et la destination."));
                        }))
                        .then(Commands.literal("annuler").executes(c -> {
                            Navigation.armAnomaly(false);
                            return ok(c, Component.literal("Anomalie désarmée."));
                        }))
                        .executes(c -> ok(c, Component.literal(Navigation.anomalyArmed() ? "Anomalie armée pour le prochain saut." : "Aucune anomalie armée.")))));
        // Bouclier : enveloppe du vaisseau réapprise (chunks chargés) si elle a été faussée
        d.register(Commands.literal("rebirth")
                .then(Commands.literal("bouclier").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("recalculer").executes(c -> {
                            var srv = c.getSource().getServer();
                            fr.wecraft.rebirth.shield.ShipEnvelope.get(srv).clear();
                            var sp = Navigation.spaceLevel(srv);
                            if (sp != null) fr.wecraft.rebirth.shield.ShipEnvelope.scanLoaded(sp);
                            var b = fr.wecraft.rebirth.shield.ForceField.hull(srv);
                            return ok(c, Component.literal("Enveloppe du vaisseau : " + b + " (elle s'agrandit au fil des chunks chargés ; /rebirth nav vol zone la fixe à la main)."));
                        }))));
        // Horloge des astres : vérifier les orbites et le ciel des planètes en accéléré
        d.register(Commands.literal("rebirth")
                .then(Commands.literal("temps").requires(s -> s.hasPermission(2))
                        .executes(NavCommands::clockStatus)
                        .then(Commands.literal("normal").executes(c -> clock(c, 1, 0)))
                        .then(Commands.literal("pause").executes(c -> clock(c, 0, 0)))
                        .then(Commands.literal("vitesse").then(Commands.argument("facteur", DoubleArgumentType.doubleArg(-1.0e6, 1.0e6))
                                .executes(c -> clock(c, DoubleArgumentType.getDouble(c, "facteur"), 0))))
                        .then(Commands.literal("avance").then(Commands.argument("heures", DoubleArgumentType.doubleArg(-1.0e5, 1.0e5))
                                .executes(c -> clock(c, fr.wecraft.rebirth.nav.NavClock.factor, DoubleArgumentType.getDouble(c, "heures") * 3600))))));
        d.register(Commands.literal("rebirth")
                .then(Commands.literal("nav").requires(s -> s.hasPermission(2))
                        .executes(NavCommands::status)
                        .then(Commands.literal("systems").executes(NavCommands::systems))
                        .then(Commands.literal("jump").then(Commands.argument("system", StringArgumentType.word()).suggests(SYSTEMS)
                                .executes(c -> result(c, Navigation.jump(StringArgumentType.getString(c, "system"), c.getSource().getTextName())))))
                        .then(Commands.literal("system").then(Commands.argument("system", StringArgumentType.word()).suggests(SYSTEMS)
                                .executes(NavCommands::setSystem)))
                        .then(Commands.literal("fuel")
                                .then(Commands.literal("tanks").executes(c -> {
                                    Navigation.setFuelFromTanks();
                                    MeridianNav.changed();
                                    return ok(c, Component.translatable("nav.rebirth.fuel_tanks", fmt(Navigation.fuel())));
                                }))
                                .then(Commands.literal("manual").then(Commands.argument("grams", DoubleArgumentType.doubleArg(0, 1.0e6))
                                        .executes(c -> {
                                            Navigation.setFuelManual(DoubleArgumentType.getDouble(c, "grams"));
                                            MeridianNav.changed();
                                            return ok(c, Component.translatable("nav.rebirth.fuel_manual", fmt(Navigation.fuel())));
                                        }))))
                        .then(Commands.literal("reset").executes(c -> {
                            Navigation.resetCatalog();
                            return ok(c, Component.translatable("nav.rebirth.reset"));
                        }))
                        .then(Commands.literal("planet").then(Commands.argument("planet", StringArgumentType.word()).suggests(PLANETS)
                                .executes(NavCommands::visit)))
                        // Le départ manqué : la charge en Rethium monte, le saut vers Alpha est dévié
                        .then(Commands.literal("depart")
                                .executes(c -> ok(c, Component.literal(Navigation.currentSystem() == null || !Depart.origine(Navigation.currentSystem().id) ? "Le vaisseau a quitté le système de départ." : String.format(Locale.FRANCE, "Charge en Rethium : %.0f %%%s", Depart.charge() * 100, Depart.monte() ? ", départ forcé dans " + Depart.reste() + " s." : ", stable."))))
                                .then(Commands.literal("monter").executes(c -> depart(c, Depart.monter(Depart.MINUTES, c.getSource().getTextName()), "La charge monte : départ forcé dans " + Depart.MINUTES + " minutes."))
                                        .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.2, 600)).executes(c -> depart(c, Depart.monter(DoubleArgumentType.getDouble(c, "minutes"), c.getSource().getTextName()), "La charge monte."))))
                                .then(Commands.literal("calmer").executes(c -> depart(c, Depart.calmer(c.getSource().getTextName()), "La charge retombe.")))
                                .then(Commands.literal("partir").executes(c -> depart(c, Depart.partir(c.getSource().getTextName()), "Départ précipité.")))
                                .then(Commands.literal("arrivee")
                                        .then(Commands.literal("hasard").executes(c -> depart(c, Depart.viser(""), "Le saut dévié ressortira au hasard.")))
                                        .then(Commands.argument("system", StringArgumentType.word()).suggests(SYSTEMS).executes(c -> depart(c, Depart.viser(StringArgumentType.getString(c, "system")), "Point de sortie du saut dévié : " + StringArgumentType.getString(c, "system") + ".")))))
                        // Décret de colonisation : l'accorder (le cœur est remis à qui tape la commande), ou le révoquer
                        .then(Commands.literal("colonie")
                                .then(Commands.literal("decreter").then(Commands.argument("planet", StringArgumentType.word()).suggests(PLANETS).executes(c -> { var p = c.getSource().getPlayer(); String e = fr.wecraft.rebirth.monde.CoeurItem.decreter(c.getSource().getServer(), StringArgumentType.getString(c, "planet"), c.getSource().getTextName(), p == null ? "" : p.getUUID().toString()); if (e != null) { c.getSource().sendFailure(Component.literal(e)); return 0; } return ok(c, Component.literal("Décret enregistré.")); })))
                                .then(Commands.literal("revoquer").then(Commands.argument("planet", StringArgumentType.word()).suggests(PLANETS).executes(c -> { Navigation.revoquer(StringArgumentType.getString(c, "planet")); return ok(c, Component.literal("Décret révoqué.")); }))))
                        // Analyses de terrain : en donner une, ou l'oublier
                        .then(Commands.literal("analyse")
                                .then(Commands.literal("donner").then(Commands.argument("planet", StringArgumentType.word()).suggests(PLANETS).executes(c -> { Navigation.analyser(StringArgumentType.getString(c, "planet"), "A.T.L.A.S."); return ok(c, Component.literal("Analyse de terrain enregistrée.")); })))
                                .then(Commands.literal("oublier").executes(c -> { Navigation.oublier(""); return ok(c, Component.literal("Toutes les analyses de terrain sont oubliées.")); })
                                        .then(Commands.argument("planet", StringArgumentType.word()).suggests(PLANETS).executes(c -> { Navigation.oublier(StringArgumentType.getString(c, "planet")); return ok(c, Component.literal("Analyse oubliée.")); }))))
                        // Essais : entrée / sortie de planète, assis dans une navette Create
                        .then(Commands.literal("simuler")
                                .then(Commands.literal("entree")
                                        .then(Commands.literal("rethium").executes(c -> ok(c, Component.literal(Navigation.simulateEntry(c.getSource().getPlayerOrException(), true)))))
                                        .then(Commands.literal("planete").executes(c -> ok(c, Component.literal(Navigation.simulateEntry(c.getSource().getPlayerOrException(), false))))))
                                .then(Commands.literal("sortie").executes(c -> ok(c, Component.literal(Navigation.simulateExit(c.getSource().getPlayerOrException()))))))
                        // Téléportation dans l'espace, juste au-dessus d'une planète du système actuel
                        .then(Commands.literal("tp").then(Commands.argument("planete", StringArgumentType.word()).suggests(HERE_PLANETS)
                                .executes(NavCommands::tpNear)))
                        // Orbites : les planètes tournent autour de leur étoile (positions actuelles conservées)
                        .then(Commands.literal("orbites")
                                .executes(c -> orbits(c, false))
                                .then(Commands.literal("echelle").executes(c -> orbits(c, true))))
                        .then(Commands.literal("galaxie").then(Commands.literal("generer").then(Commands.argument("nombre", IntegerArgumentType.integer(1, 500))
                                .executes(c -> galaxy(c, IntegerArgumentType.getInteger(c, "nombre"), System.currentTimeMillis()))
                                .then(Commands.argument("graine", com.mojang.brigadier.arguments.LongArgumentType.longArg())
                                        .executes(c -> galaxy(c, IntegerArgumentType.getInteger(c, "nombre"), com.mojang.brigadier.arguments.LongArgumentType.getLong(c, "graine")))))))
                        .then(Commands.literal("catalogue")
                                .then(Commands.literal("reel").executes(c -> loadCatalog(c, NavCatalog.DEFAULT_RESOURCE, "galaxie réelle (45 systèmes, 120 planètes)")))
                                .then(Commands.literal("ancien").executes(c -> loadCatalog(c, "/data/rebirth/nav/ancien.json", "ancien catalogue (systèmes de fiction)"))))
                        // Meridian mobile
                        .then(Commands.literal("vol")
                                .executes(c -> ok(c, Component.literal(String.format(Locale.ROOT, "Vitesse %.1f b/s (consigne %d %%), cap %.0f°, virage %+.2f°/s. %s",
                                        ShipMotion.speed(), Math.round(ShipMotion.throttle() * 100), Math.toDegrees(ShipMotion.yaw()), Math.toDegrees(ShipMotion.yawRate()), ShipMotion.nearest()))))
                                .then(Commands.literal("poussee").then(Commands.argument("pourcent", IntegerArgumentType.integer(-25, 100)).executes(c -> {
                                    ShipMotion.command(IntegerArgumentType.getInteger(c, "pourcent") / 100.0, ShipMotion.turn());
                                    return ok(c, Component.literal("Poussée réglée à " + IntegerArgumentType.getInteger(c, "pourcent") + " %."));
                                })))
                                .then(Commands.literal("virage").then(Commands.argument("taux", DoubleArgumentType.doubleArg(-1, 1)).executes(c -> {
                                    ShipMotion.command(ShipMotion.throttle(), DoubleArgumentType.getDouble(c, "taux"));
                                    return ok(c, Component.literal("Virage réglé (−1 bâbord … 1 tribord)."));
                                })))
                                .then(Commands.literal("stop").executes(c -> { ShipMotion.command(0, 0); return ok(c, Component.literal("Arrêt des moteurs.")); }))
                                .then(Commands.literal("recentrer").executes(c -> { ShipMotion.reset(); Navigation.syncAll(); return ok(c, Component.literal("Le Meridian revient à son point de départ dans le système (arrêt, cap 0).")); }))
                                .then(Commands.literal("avant").then(Commands.argument("direction", StringArgumentType.word()).suggests(DIRS).executes(c -> {
                                    Direction dir = Direction.byName(StringArgumentType.getString(c, "direction").toLowerCase(Locale.ROOT));
                                    if (dir == null || dir.getAxis() == Direction.Axis.Y) return fail(c, Component.literal("Direction horizontale attendue (north, south, east, west)."));
                                    ShipMotion.setForward(dir);
                                    return ok(c, Component.literal("L'avant du Meridian regarde vers " + dir.getName() + "."));
                                })))
                                .then(Commands.literal("zone").then(Commands.argument("pos1", BlockPosArgument.blockPos()).then(Commands.argument("pos2", BlockPosArgument.blockPos()).executes(c -> {
                                    ShipMotion.setZone(BlockPosArgument.getBlockPos(c, "pos1"), BlockPosArgument.getBlockPos(c, "pos2"));
                                    return ok(c, Component.literal("Volume du Meridian enregistré : ce qui s'y trouve voyage avec lui."));
                                }))))
                                .then(Commands.literal("croisiere").then(Commands.argument("blocs_par_s", DoubleArgumentType.doubleArg(1, 2000)).executes(c -> {
                                    Navigation.catalog().ship.cruise = DoubleArgumentType.getDouble(c, "blocs_par_s");
                                    Navigation.setCatalog(Navigation.catalog(), true);
                                    return ok(c, Component.literal("Vitesse de croisière : " + Navigation.catalog().ship.cruise + " blocs/s (20 s pour l'atteindre)."));
                                })))))
                .then(Commands.literal("forcehyperspace").requires(s -> s.hasPermission(2)).then(Commands.argument("destination", StringArgumentType.word()).suggests(SYSTEMS)
                        .executes(c -> force(c, null, null))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 86400))
                                .executes(c -> force(c, IntegerArgumentType.getInteger(c, "seconds"), null))
                                .then(Commands.argument("direction", StringArgumentType.word()).suggests(DIRS)
                                        .executes(c -> force(c, IntegerArgumentType.getInteger(c, "seconds"),
                                                Direction.byName(StringArgumentType.getString(c, "direction").toLowerCase(Locale.ROOT))))))))
                .then(Commands.literal("antimatter").requires(s -> s.hasPermission(2)).then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("grams", DoubleArgumentType.doubleArg(0, 1.0e6)).executes(c -> {
                            BlockPos pos = fr.wecraft.rebirth.giant.Cuves.noire(c.getSource().getLevel(), BlockPosArgument.getLoadedBlockPos(c, "pos"));
                            if (pos == null) {
                                return fail(c, Component.translatable("nav.rebirth.not_tank"));
                            }
                            Navigation.setTank(c.getSource().getLevel(), pos, DoubleArgumentType.getDouble(c, "grams"));
                            MeridianNav.changed();
                            return ok(c, Component.translatable("info.rebirth.antimatter.level", fmt(Navigation.tank(c.getSource().getLevel(), pos)),
                                    fmt(fr.wecraft.rebirth.RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get())));
                        })))));
    }

    private static int depart(CommandContext<CommandSourceStack> c, String err, String fait) { return err != null ? fail(c, Component.literal(err)) : ok(c, Component.literal(fait)); }

    private static int status(CommandContext<CommandSourceStack> c) {
        NavCatalog.StarSystem s = Navigation.currentSystem();
        c.getSource().sendSuccess(() -> Component.translatable("nav.rebirth.status", s == null ? "?" : s.name, fmt(Navigation.fuel()),
                Component.translatable("info.rebirth.antimatter.mode." + Navigation.fuelMode()), Navigation.placedPlanets().size())
                .withStyle(ChatFormatting.AQUA), false);
        if (Navigation.jumping()) {
            NavCatalog.StarSystem to = Navigation.catalog().system(Navigation.jumpTarget());
            c.getSource().sendSuccess(() -> Component.translatable("nav.rebirth.status_jump", to == null ? "?" : to.name, Navigation.jumpSeconds()), false);
        }
        return 1;
    }

    private static int systems(CommandContext<CommandSourceStack> c) {
        for (NavCatalog.StarSystem s : Navigation.catalog().systems) {
            boolean here = s == Navigation.currentSystem();
            String why = here ? null : Navigation.unreachable(s);
            String line = String.format(Locale.ROOT, "%s %s (%s) — %.1f al, %.2f g, %d s%s", here ? "▶" : (why == null ? "✔" : "✖"), s.name, s.id,
                    Navigation.distanceTo(s), Navigation.fuelFor(s), Navigation.durationFor(s), why == null || here ? "" : " · " + why);
            c.getSource().sendSuccess(() -> Component.literal(line).withStyle(here ? ChatFormatting.AQUA : why == null ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int setSystem(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "system");
        if (Navigation.catalog().system(id) == null) return fail(c, Component.translatable("nav.rebirth.unknown_system", id));
        Navigation.setSystem(id);
        return ok(c, Component.translatable("nav.rebirth.arrived", Navigation.currentSystem().name));
    }

    private static int visit(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        NavCatalog.Planet planet = Navigation.catalog().planet(StringArgumentType.getString(c, "planet"));
        if (planet == null || !Navigation.visit(p, planet)) return fail(c, Component.translatable("nav.rebirth.unknown_planet"));
        return 1;
    }

    private static int force(CommandContext<CommandSourceStack> c, Integer seconds, Direction dir) {
        return result(c, Navigation.forceJump(StringArgumentType.getString(c, "destination"), seconds, dir, c.getSource().getTextName()));
    }

    private static int result(CommandContext<CommandSourceStack> c, String error) {
        if (error != null) return fail(c, Component.literal(error));
        return 1;
    }

    private static int ok(CommandContext<CommandSourceStack> c, Component m) {
        c.getSource().sendSuccess(() -> m.copy().withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, Component m) {
        c.getSource().sendFailure(m);
        return 0;
    }

    private static String fmt(double g) {
        return String.format(Locale.ROOT, "%.2f", g);
    }

    private NavCommands() {}
}
