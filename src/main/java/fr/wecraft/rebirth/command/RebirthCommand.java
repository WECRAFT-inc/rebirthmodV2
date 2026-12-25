package fr.wecraft.rebirth.command;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Airtightness;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.Gas;
import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.gravity.GravityZoneManager;
import fr.wecraft.rebirth.section.Section;
import fr.wecraft.rebirth.section.SectionManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * /rebirth info | list | rescan
 * /rebirth atmo fill | vacuum | set <O2> <N2> <CO2>
 * /rebirth generator <pos> <g>
 * /rebirth gravzone pos1 [pos] | pos2 [pos]
 * /rebirth gravzone create <nom> <direction> [g]          direction : up/down/north/south/east/west
 * /rebirth gravzone direction <nom> <direction>
 * /rebirth gravzone strength <nom> <g> | generateur      (generateur : suit la gravité produite par le générateur)
 * /rebirth gravzone remove <nom> | list | clear
 * /rebirth section create <nom> <sol> [rotation 0-3]     (volume pos1/pos2 ; sol = direction de la gravité)
 * /rebirth section remove <nom> [restore] | list | goto <nom> | back
 */
public final class RebirthCommand {
    private static final SimpleCommandExceptionType NO_SELECTION =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.gravzone.no_selection"));
    private static final SimpleCommandExceptionType UNKNOWN_ZONE =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.gravzone.unknown"));
    private static final SimpleCommandExceptionType BAD_DIRECTION =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.gravzone.bad_direction"));
    private static final SimpleCommandExceptionType NOT_GENERATOR =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.generator.not_found"));

    /** Sélections pos1/pos2 en cours, par joueur (ou console). */
    private static final Map<UUID, BlockPos[]> SELECTIONS = new HashMap<>();
    private static final UUID CONSOLE = new UUID(0, 0);

    private static final SuggestionProvider<CommandSourceStack> DIRECTIONS = (ctx, b) ->
            SharedSuggestionProvider.suggest(new String[]{"up", "down", "north", "south", "east", "west"}, b);
    private static final SuggestionProvider<CommandSourceStack> ZONE_NAMES = (ctx, b) ->
            SharedSuggestionProvider.suggest(GravityZoneManager.get(ctx.getSource().getLevel()).zones().stream().map(GravityZone::name), b);

    private static int setVacuum(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, Boolean v) {
        net.minecraft.server.level.ServerLevel level = ctx.getSource().getLevel();
        String dim = level.dimension().location().toString();
        fr.wecraft.rebirth.atmosphere.WorldFlags.get(ctx.getSource().getServer()).setVacuum(dim, v);
        boolean now = fr.wecraft.rebirth.atmosphere.CompartmentManager.isVacuumDimension(level);
        ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal((v == null ? "Réglage par défaut pour " : "Réglage forcé pour ") + dim
                + " : l'extérieur des compartiments est " + (now ? "le VIDE (aucun air)." : "respirable.")), true);
        return 1;
    }

    private static int setDecompression(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, boolean v) {
        fr.wecraft.rebirth.atmosphere.WorldFlags.get(ctx.getSource().getServer()).setDecompression(v);
        ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("Décompression explosive (aspiration des entités) " + (v ? "ACTIVÉE." : "désactivée : les brèches vident l'air sans aspirer.")), true);
        return 1;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("rebirth")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("info").executes(RebirthCommand::info))
                .then(Commands.literal("vide")
                        .then(Commands.literal("on").executes(ctx -> setVacuum(ctx, Boolean.TRUE)))
                        .then(Commands.literal("off").executes(ctx -> setVacuum(ctx, Boolean.FALSE)))
                        .then(Commands.literal("defaut").executes(ctx -> setVacuum(ctx, null))))
                .then(Commands.literal("decompression")
                        .then(Commands.literal("on").executes(ctx -> setDecompression(ctx, true)))
                        .then(Commands.literal("off").executes(ctx -> setDecompression(ctx, false))))
                .then(fr.wecraft.rebirth.damage.Rythme.commande())
                .then(Commands.literal("list").executes(RebirthCommand::list))
                .then(Commands.literal("rescan").executes(RebirthCommand::rescan))
                .then(Commands.literal("atmo")
                        .then(Commands.literal("fill").executes(ctx -> setAtmo(ctx, Gas.STD_O2_KPA, Gas.STD_N2_KPA, Gas.STD_CO2_KPA)))
                        .then(Commands.literal("vacuum").executes(ctx -> setAtmo(ctx, 0, 0, 0)))
                        .then(Commands.literal("set")
                                .then(Commands.argument("o2", DoubleArgumentType.doubleArg(0, 1000))
                                        .then(Commands.argument("n2", DoubleArgumentType.doubleArg(0, 1000))
                                                .then(Commands.argument("co2", DoubleArgumentType.doubleArg(0, 1000))
                                                        .executes(ctx -> setAtmo(ctx,
                                                                DoubleArgumentType.getDouble(ctx, "o2"),
                                                                DoubleArgumentType.getDouble(ctx, "n2"),
                                                                DoubleArgumentType.getDouble(ctx, "co2"))))))))
                .then(Commands.literal("generator")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("g", DoubleArgumentType.doubleArg(0, 12))
                                        .executes(RebirthCommand::setGenerator))))
                .then(gravzone())
                .then(section())
                .then(Commands.literal("hyperspace")
                        .then(Commands.literal("stop").executes(ctx -> {
                            fr.wecraft.rebirth.space.Hyperspace.stop(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.hyperspace.stopped"), true);
                            return 1;
                        }))
                        .then(Commands.argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 86400))
                                .executes(ctx -> hyperspace(ctx, Direction.NORTH))
                                .then(Commands.argument("direction", StringArgumentType.word()).suggests(DIRECTIONS)
                                        .executes(ctx -> hyperspace(ctx, namedDirectionOf(ctx))))))
        );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> gravzone() {
        return Commands.literal("gravzone")
                .then(Commands.literal("pos1")
                        .executes(ctx -> select(ctx, 0, BlockPos.containing(ctx.getSource().getPosition())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> select(ctx, 0, BlockPosArgument.getBlockPos(ctx, "pos")))))
                .then(Commands.literal("pos2")
                        .executes(ctx -> select(ctx, 1, BlockPos.containing(ctx.getSource().getPosition())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> select(ctx, 1, BlockPosArgument.getBlockPos(ctx, "pos")))))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("direction", StringArgumentType.word()).suggests(DIRECTIONS)
                                        .executes(ctx -> create(ctx, namedDirection(ctx), 1.0))
                                        .then(Commands.argument("g", DoubleArgumentType.doubleArg(0, 12))
                                                .executes(ctx -> create(ctx, namedDirection(ctx), DoubleArgumentType.getDouble(ctx, "g")))))))
                .then(Commands.literal("direction")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(ZONE_NAMES)
                                .then(Commands.argument("direction", StringArgumentType.word()).suggests(DIRECTIONS)
                                        .executes(ctx -> modify(ctx, z -> z.withDirection(namedDirection(ctx)))))))
                .then(Commands.literal("strength")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(ZONE_NAMES)
                                .then(Commands.literal("generateur").executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    GravityZoneManager m = GravityZoneManager.get(level);
                                    String name = StringArgumentType.getString(ctx, "name");
                                    if (m.get(name) == null) throw UNKNOWN_ZONE.create();
                                    m.setAuto(level, name, true);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Zone " + name + " : l'intensité suit désormais le générateur de gravité du vaisseau (direction inchangée)."), true);
                                    return 1;
                                }))
                                .then(Commands.argument("g", DoubleArgumentType.doubleArg(0, 12))
                                        .executes(ctx -> {
                                            GravityZoneManager.get(ctx.getSource().getLevel()).setAuto(ctx.getSource().getLevel(), StringArgumentType.getString(ctx, "name"), false);
                                            return modify(ctx, z -> z.withStrength(DoubleArgumentType.getDouble(ctx, "g")));
                                        }))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(ZONE_NAMES)
                                .executes(RebirthCommand::removeZone)))
                .then(Commands.literal("list").executes(RebirthCommand::listZones))
                .then(Commands.literal("clear").executes(ctx -> {
                    int n = GravityZoneManager.get(ctx.getSource().getLevel()).clear(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.gravzone.cleared", n), true);
                    return n;
                }));
    }

    // ------------------------------------------------------------------ Sections pivotées

    private record ReturnPoint(ResourceKey<Level> dim, Vec3 pos, float yRot, float xRot) {}

    private static final Map<UUID, ReturnPoint> RETURN_POINTS = new HashMap<>();
    private static final SimpleCommandExceptionType SECTION_EXISTS =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.section.exists"));
    private static final SimpleCommandExceptionType SECTION_UNKNOWN =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.section.unknown"));
    private static final SimpleCommandExceptionType SECTION_TOO_BIG =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.section.too_big", SectionManager.MAX_SIZE));
    private static final SimpleCommandExceptionType SECTION_OVERLAP =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.section.overlap"));
    private static final SimpleCommandExceptionType NO_STORAGE =
            new SimpleCommandExceptionType(Component.translatable("command.rebirth.section.no_storage"));
    private static final SuggestionProvider<CommandSourceStack> SECTION_NAMES = (ctx, b) ->
            SharedSuggestionProvider.suggest(SectionManager.get(ctx.getSource().getServer()).all().stream().map(sec -> sec.name), b);

    private static LiteralArgumentBuilder<CommandSourceStack> section() {
        return Commands.literal("section")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("floor", StringArgumentType.word()).suggests(DIRECTIONS)
                                        .executes(ctx -> createSection(ctx, 0))
                                        .then(Commands.argument("yaw", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 3))
                                                .executes(ctx -> createSection(ctx, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "yaw")))))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(SECTION_NAMES)
                                .executes(ctx -> removeSection(ctx, false))
                                .then(Commands.literal("restore").executes(ctx -> removeSection(ctx, true)))))
                .then(Commands.literal("list").executes(RebirthCommand::listSections))
                .then(Commands.literal("goto")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(SECTION_NAMES)
                                .executes(RebirthCommand::gotoSection)))
                .then(Commands.literal("back").executes(RebirthCommand::backFromSection));
    }

    private static int createSection(CommandContext<CommandSourceStack> ctx, int yaw) throws CommandSyntaxException {
        BlockPos[] sel = SELECTIONS.get(key(ctx.getSource()));
        if (sel == null || sel[0] == null || sel[1] == null) throw NO_SELECTION.create();
        String name = StringArgumentType.getString(ctx, "name");
        Direction floor = Direction.byName(StringArgumentType.getString(ctx, "floor").toLowerCase(Locale.ROOT));
        if (floor == null) throw BAD_DIRECTION.create();
        var server = ctx.getSource().getServer();
        SectionManager m = SectionManager.get(server);
        if (m.byName(name) != null) throw SECTION_EXISTS.create();
        if (SectionManager.storageLevel(server) == null) throw NO_STORAGE.create();
        BlockPos a = sel[0], b = sel[1];
        if (Math.abs(a.getX() - b.getX()) >= SectionManager.MAX_SIZE || Math.abs(a.getY() - b.getY()) >= SectionManager.MAX_SIZE
                || Math.abs(a.getZ() - b.getZ()) >= SectionManager.MAX_SIZE) throw SECTION_TOO_BIG.create();
        ServerLevel level = ctx.getSource().getLevel();
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(Vec3.atLowerCornerOf(a), Vec3.atLowerCornerOf(b)).expandTowards(1, 1, 1);
        for (Section other : m.inDimension(level.dimension())) if (other.worldBox().intersects(box)) throw SECTION_OVERLAP.create();
        Section created = m.create(server, level, name, a, b, floor, yaw);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.section.created",
                name, created.volume(), floor.getName(), created.sx, created.sy, created.sz), true);
        return 1;
    }

    private static int removeSection(CommandContext<CommandSourceStack> ctx, boolean restore) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, "name");
        if (!SectionManager.get(ctx.getSource().getServer()).remove(ctx.getSource().getServer(), name, restore)) throw SECTION_UNKNOWN.create();
        ctx.getSource().sendSuccess(() -> Component.translatable(restore ? "command.rebirth.section.restored" : "command.rebirth.section.removed", name), true);
        return 1;
    }

    private static int listSections(CommandContext<CommandSourceStack> ctx) {
        var all = SectionManager.get(ctx.getSource().getServer()).all();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.section.list", all.size()), false);
        for (Section sec : all) {
            String line = String.format(Locale.ROOT, "• %s  %s  [%d %d %d → %d %d %d]  sol=%s  rot=%d  %dx%dx%d",
                    sec.name, sec.dimension.location(), sec.worldMin.getX(), sec.worldMin.getY(), sec.worldMin.getZ(),
                    sec.worldMax.getX(), sec.worldMax.getY(), sec.worldMax.getZ(), sec.transform.floor.getName(), sec.transform.yaw,
                    sec.sx, sec.sy, sec.sz);
            ctx.getSource().sendSuccess(() -> Component.literal(line), false);
        }
        return all.size();
    }

    private static int gotoSection(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Section sec = SectionManager.get(ctx.getSource().getServer()).byName(StringArgumentType.getString(ctx, "name"));
        if (sec == null) throw SECTION_UNKNOWN.create();
        ServerLevel storage = SectionManager.storageLevel(ctx.getSource().getServer());
        if (storage == null) throw NO_STORAGE.create();
        if (player.level().dimension() != SectionManager.STORAGE) {
            RETURN_POINTS.put(player.getUUID(), new ReturnPoint(player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
        }
        // Entrée de la section, posée sur son « sol » (bas local)
        double x = sec.storageOrigin.getX() + sec.sx / 2.0, z = sec.storageOrigin.getZ() + sec.sz / 2.0;
        player.teleportTo(storage, x, sec.storageOrigin.getY() + 1, z, player.getYRot(), player.getXRot());
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.section.goto", sec.name), false);
        return 1;
    }

    private static int backFromSection(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ReturnPoint rp = RETURN_POINTS.remove(player.getUUID());
        ServerLevel target = rp == null ? ctx.getSource().getServer().overworld() : ctx.getSource().getServer().getLevel(rp.dim());
        if (target == null) target = ctx.getSource().getServer().overworld();
        Vec3 pos = rp == null ? Vec3.atBottomCenterOf(target.getSharedSpawnPos()) : rp.pos();
        player.teleportTo(target, pos.x, pos.y, pos.z, rp == null ? player.getYRot() : rp.yRot(), rp == null ? player.getXRot() : rp.xRot());
        return 1;
    }

    // ------------------------------------------------------------------ Compartiments

    private static Compartment here(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        CompartmentManager m = CompartmentManager.get(level);
        Compartment c = m.at(BlockPos.containing(ctx.getSource().getPosition().add(0, 1.6, 0)));
        if (c == null) c = m.at(BlockPos.containing(ctx.getSource().getPosition()));
        return c;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        Compartment c = here(ctx);
        if (c == null) {
            ctx.getSource().sendFailure(Component.translatable("command.rebirth.not_in_compartment"));
            return 0;
        }
        for (Component line : CompartmentInfo.describe(c, ctx.getSource().getLevel())) {
            ctx.getSource().sendSuccess(() -> line, false);
        }
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        var all = CompartmentManager.get(level).all();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.list.header", all.size()), false);
        for (Compartment c : all) {
            String line = String.format(Locale.ROOT, "• %s  %s  %d m³  %.1f kPa  O₂ %.1f kPa  %.2f g",
                    c.id.toString().substring(0, 8), c.status(), c.volume(), c.pressureKPa(), c.o2KPa(), c.gravity());
            ctx.getSource().sendSuccess(() -> Component.literal(line), false);
        }
        return all.size();
    }

    private static int rescan(CommandContext<CommandSourceStack> ctx) {
        Airtightness.clearCache();
        CompartmentManager.get(ctx.getSource().getLevel()).markAllDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.rescan"), true);
        return 1;
    }

    private static int setAtmo(CommandContext<CommandSourceStack> ctx, double o2, double n2, double co2) {
        Compartment c = here(ctx);
        if (c == null) {
            ctx.getSource().sendFailure(Component.translatable("command.rebirth.not_in_compartment"));
            return 0;
        }
        c.setPartialPressures(o2, n2, co2);
        CompartmentManager.get(ctx.getSource().getLevel()).setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.atmo.set",
                String.format(Locale.ROOT, "%.1f", c.pressureKPa())), true);
        return 1;
    }

    private static int setGenerator(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        if (!(ctx.getSource().getLevel().getBlockEntity(pos) instanceof fr.wecraft.rebirth.giant.GravityCore be)) throw NOT_GENERATOR.create();
        double wanted = DoubleArgumentType.getDouble(ctx, "g");
        be.setSetpoint(wanted);
        double g = be.getSetpoint();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.generator.set",
                String.format(Locale.ROOT, "%.2f", g), String.format(Locale.ROOT, "%.2f", RebirthConfig.GRAVITY_MAX_G.get())), true);
        return 1;
    }

    // ------------------------------------------------------------------ Zones de gravité

    private static UUID key(CommandSourceStack src) {
        return src.getEntity() != null ? src.getEntity().getUUID() : CONSOLE;
    }

    /** Sélection pos1/pos2 partagée (zones de gravité, sections, lissage). Peut contenir des null. */
    public static BlockPos[] selection(CommandSourceStack src) { return SELECTIONS.get(key(src)); }
    public static void setSelection(CommandSourceStack src, int index, BlockPos pos) {
        SELECTIONS.computeIfAbsent(key(src), k -> new BlockPos[2])[index] = pos.immutable();
    }

    private static int select(CommandContext<CommandSourceStack> ctx, int index, BlockPos pos) {
        BlockPos[] sel = SELECTIONS.computeIfAbsent(key(ctx.getSource()), k -> new BlockPos[2]);
        sel[index] = pos.immutable();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.gravzone.pos" + (index + 1),
                pos.getX(), pos.getY(), pos.getZ()), false);
        return 1;
    }

    /** /rebirth hyperspace <secondes> [direction] : lance le saut pour tous les joueurs. */
    private static int hyperspace(CommandContext<CommandSourceStack> ctx, Direction axis) {
        int seconds = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "seconds");
        fr.wecraft.rebirth.space.Hyperspace.start(ctx.getSource().getServer(), seconds, axis);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.hyperspace.started", seconds, axis.getName()), true);
        return 1;
    }

    private static Direction namedDirectionOf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Direction d = Direction.byName(StringArgumentType.getString(ctx, "direction").toLowerCase(Locale.ROOT));
        if (d == null) throw BAD_DIRECTION.create();
        return d;
    }

    private static Vec3 namedDirection(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Direction d = Direction.byName(StringArgumentType.getString(ctx, "direction").toLowerCase(Locale.ROOT));
        if (d == null) throw BAD_DIRECTION.create();
        return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
    }

    private static int create(CommandContext<CommandSourceStack> ctx, Vec3 direction, double g) throws CommandSyntaxException {
        BlockPos[] sel = SELECTIONS.get(key(ctx.getSource()));
        if (sel == null || sel[0] == null || sel[1] == null) throw NO_SELECTION.create();
        String name = StringArgumentType.getString(ctx, "name");
        ServerLevel level = ctx.getSource().getLevel();
        GravityZone zone = GravityZone.of(name, sel[0], sel[1], direction, g);
        GravityZoneManager.get(level).put(level, zone);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.gravzone.created",
                name, zone.volume(), zone.directionLabel(), String.format(Locale.ROOT, "%.2f", g)), true);
        return 1;
    }

    @FunctionalInterface
    private interface ZoneEdit {
        GravityZone apply(GravityZone z) throws CommandSyntaxException;
    }

    private static int modify(CommandContext<CommandSourceStack> ctx, ZoneEdit edit) throws CommandSyntaxException {
        ServerLevel level = ctx.getSource().getLevel();
        GravityZoneManager m = GravityZoneManager.get(level);
        GravityZone z = m.get(StringArgumentType.getString(ctx, "name"));
        if (z == null) throw UNKNOWN_ZONE.create();
        GravityZone updated = edit.apply(z);
        m.put(level, updated);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.gravzone.updated",
                updated.name(), updated.directionLabel(), String.format(Locale.ROOT, "%.2f", updated.strength())), true);
        return 1;
    }

    private static int removeZone(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerLevel level = ctx.getSource().getLevel();
        String name = StringArgumentType.getString(ctx, "name");
        if (!GravityZoneManager.get(level).remove(level, name)) throw UNKNOWN_ZONE.create();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.gravzone.removed", name), true);
        return 1;
    }

    private static int listZones(CommandContext<CommandSourceStack> ctx) {
        var zones = GravityZoneManager.get(ctx.getSource().getLevel()).zones();
        ctx.getSource().sendSuccess(() -> Component.translatable("command.rebirth.gravzone.list", zones.size()), false);
        for (GravityZone z : zones) {
            String line = String.format(Locale.ROOT, "• %s  [%d %d %d → %d %d %d]  %s  %.2f g",
                    z.name(), z.min().getX(), z.min().getY(), z.min().getZ(),
                    z.max().getX(), z.max().getY(), z.max().getZ(), z.directionLabel(), z.strength());
            ctx.getSource().sendSuccess(() -> Component.literal(line), false);
        }
        return zones.size();
    }

    private RebirthCommand() {}
}
