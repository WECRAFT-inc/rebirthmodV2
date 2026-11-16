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
    private static final SuggestionProvider<CommandSourceStack> DIRS = (c, b) ->
            SharedSuggestionProvider.suggest(new String[] {"north", "south", "east", "west", "up", "down"}, b);

    public static void register(CommandDispatcher<CommandSourceStack> d) {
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
                                .executes(NavCommands::visit))))
                .then(Commands.literal("forcehyperspace").requires(s -> s.hasPermission(2)).then(Commands.argument("destination", StringArgumentType.word()).suggests(SYSTEMS)
                        .executes(c -> force(c, null, null))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 86400))
                                .executes(c -> force(c, IntegerArgumentType.getInteger(c, "seconds"), null))
                                .then(Commands.argument("direction", StringArgumentType.word()).suggests(DIRS)
                                        .executes(c -> force(c, IntegerArgumentType.getInteger(c, "seconds"),
                                                Direction.byName(StringArgumentType.getString(c, "direction").toLowerCase(Locale.ROOT))))))))
                .then(Commands.literal("antimatter").requires(s -> s.hasPermission(2)).then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("grams", DoubleArgumentType.doubleArg(0, 1.0e6)).executes(c -> {
                            BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
                            if (!(c.getSource().getLevel().getBlockState(pos).getBlock() instanceof fr.wecraft.rebirth.block.AntimatterTankBlock)) {
                                return fail(c, Component.translatable("nav.rebirth.not_tank"));
                            }
                            Navigation.setTank(c.getSource().getLevel(), pos, DoubleArgumentType.getDouble(c, "grams"));
                            MeridianNav.changed();
                            return ok(c, Component.translatable("info.rebirth.antimatter.level", fmt(Navigation.tank(c.getSource().getLevel(), pos)),
                                    fmt(fr.wecraft.rebirth.RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get())));
                        })))));
    }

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
