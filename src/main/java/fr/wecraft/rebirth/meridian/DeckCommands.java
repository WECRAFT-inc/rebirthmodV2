package fr.wecraft.rebirth.meridian;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.wecraft.rebirth.command.RebirthCommand;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Locale;

/**
 * /rebirth pont definir <id> <y0> <y1> [nom]   tranche de hauteur d'un pont (blocs du sol au plafond inclus)
 * /rebirth pont sol <id>                       y0 = bloc sous vos pieds
 * /rebirth pont plafond <id>                   y1 = bloc visé
 * /rebirth pont renommer <id> <nom> | supprimer <id> | liste
 * Entre deux ponts consécutifs, l'espace restant devient automatiquement une coursive d'entretien.
 *
 * /rebirth anneau definir <id> <sections> <rayonInterieur> [nom]
 *     sur la sélection pos1/pos2 (/rebirth lisser pos1|pos2) = boîte extérieure de l'anneau : axe = côté le plus
 *     court, centre et rayon extérieur déduits de la boîte.
 * /rebirth anneau supprimer <id> | liste
 */
public final class DeckCommands {
    private DeckCommands() {}

    private static final SuggestionProvider<CommandSourceStack> DECKS = (c, b) ->
            SharedSuggestionProvider.suggest(DeckLayout.get(c.getSource().getServer()).decks().stream().map(DeckLayout.Deck::id), b);
    private static final SuggestionProvider<CommandSourceStack> RINGS = (c, b) ->
            SharedSuggestionProvider.suggest(DeckLayout.get(c.getSource().getServer()).rings().stream().map(DeckLayout.Ring::id), b);

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("pont")
                        .then(Commands.literal("definir").then(Commands.argument("id", StringArgumentType.word()).suggests(DECKS)
                                .then(Commands.argument("y0", IntegerArgumentType.integer()).then(Commands.argument("y1", IntegerArgumentType.integer())
                                        .executes(c -> define(c, null))
                                        .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> define(c, StringArgumentType.getString(c, "nom"))))))))
                        .then(Commands.literal("sol").then(Commands.argument("id", StringArgumentType.word()).suggests(DECKS).executes(c -> edge(c, true))))
                        .then(Commands.literal("plafond").then(Commands.argument("id", StringArgumentType.word()).suggests(DECKS).executes(c -> edge(c, false))))
                        .then(Commands.literal("renommer").then(Commands.argument("id", StringArgumentType.word()).suggests(DECKS)
                                .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(DeckCommands::rename))))
                        .then(Commands.literal("supprimer").then(Commands.argument("id", StringArgumentType.word()).suggests(DECKS).executes(DeckCommands::delete)))
                        .then(Commands.literal("liste").executes(DeckCommands::list)))
                .then(Commands.literal("anneau")
                        .then(Commands.literal("definir").then(Commands.argument("id", StringArgumentType.word()).suggests(RINGS)
                                .then(Commands.argument("sections", IntegerArgumentType.integer(1, 64)).then(Commands.argument("rayonInterieur", DoubleArgumentType.doubleArg(0))
                                        .executes(c -> ring(c, null))
                                        .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> ring(c, StringArgumentType.getString(c, "nom"))))))))
                        .then(Commands.literal("supprimer").then(Commands.argument("id", StringArgumentType.word()).suggests(RINGS).executes(DeckCommands::delete)))
                        .then(Commands.literal("liste").executes(DeckCommands::list))));
    }

    private static String dim(CommandContext<CommandSourceStack> c) { return c.getSource().getLevel().dimension().location().toString(); }

    private static int done(CommandContext<CommandSourceStack> c, String msg) {
        MeridianService svc = MeridianService.get();
        if (svc != null) svc.resync();
        c.getSource().sendSuccess(() -> Component.literal("[MERIDIAN] " + msg).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendFailure(Component.literal("[MERIDIAN] " + msg));
        return 0;
    }

    private static int define(CommandContext<CommandSourceStack> c, String name) {
        String id = StringArgumentType.getString(c, "id");
        int a = IntegerArgumentType.getInteger(c, "y0"), b = IntegerArgumentType.getInteger(c, "y1");
        DeckLayout l = DeckLayout.get(c.getSource().getServer());
        DeckLayout.Deck old = l.deck(id);
        String n = name != null ? name : old != null ? old.name() : "Pont " + id;
        DeckLayout.Deck d = new DeckLayout.Deck(id, n, dim(c), Math.min(a, b), Math.max(a, b));
        String clash = overlap(l, d);
        if (clash != null) return fail(c, "Le pont " + clash + " occupe déjà une partie de cette hauteur.");
        l.putDeck(d);
        return done(c, String.format(Locale.ROOT, "Pont %s « %s » : Y %d à %d.", id, n, d.y0(), d.y1()));
    }

    private static String overlap(DeckLayout l, DeckLayout.Deck d) {
        for (DeckLayout.Deck o : l.decks()) if (!o.id().equals(d.id()) && o.dim().equals(d.dim()) && o.y0() <= d.y1() && d.y0() <= o.y1()) return o.id();
        return null;
    }

    private static int edge(CommandContext<CommandSourceStack> c, boolean floor) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        int y;
        if (floor) y = p.blockPosition().getY() - 1;
        else {
            HitResult hit = p.pick(64, 0, false);
            if (hit.getType() != HitResult.Type.BLOCK) return fail(c, "Visez le bloc du plafond.");
            y = ((BlockHitResult) hit).getBlockPos().getY();
        }
        String id = StringArgumentType.getString(c, "id");
        DeckLayout l = DeckLayout.get(c.getSource().getServer());
        DeckLayout.Deck old = l.deck(id);
        int y0 = floor ? y : old != null ? old.y0() : y - 15, y1 = floor ? (old != null ? old.y1() : y + 15) : y;
        if (y1 < y0) return fail(c, "Le plafond doit être au-dessus du sol (Y " + y0 + ").");
        DeckLayout.Deck d = new DeckLayout.Deck(id, old != null ? old.name() : "Pont " + id, dim(c), y0, y1);
        String clash = overlap(l, d);
        if (clash != null) return fail(c, "Le pont " + clash + " occupe déjà une partie de cette hauteur.");
        l.putDeck(d);
        return done(c, String.format(Locale.ROOT, "Pont %s : %s à Y %d (pont de Y %d à %d).", id, floor ? "sol" : "plafond", y, y0, y1));
    }

    private static int rename(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "id"), n = StringArgumentType.getString(c, "nom").trim();
        DeckLayout l = DeckLayout.get(c.getSource().getServer());
        DeckLayout.Deck d = l.deck(id);
        if (d == null) return fail(c, "Pont inconnu : " + id);
        l.putDeck(new DeckLayout.Deck(id, n, d.dim(), d.y0(), d.y1()));
        return done(c, "Pont " + id + " renommé « " + n + " ».");
    }

    private static int delete(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "id");
        if (!DeckLayout.get(c.getSource().getServer()).remove(id)) return fail(c, "Inconnu : " + id);
        return done(c, id + " supprimé.");
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        DeckLayout l = DeckLayout.get(c.getSource().getServer());
        String dim = dim(c);
        var hull = l.hullDecks(dim);
        if (hull.isEmpty() && l.rings().isEmpty()) return done(c, "Aucun pont défini : tranches automatiques de " + MeridianConfig.DECK_HEIGHT.get() + " blocs.");
        for (int i = hull.size() - 1; i >= 0; i--) {
            DeckLayout.Deck d = hull.get(i);
            c.getSource().sendSystemMessage(Component.literal(String.format(Locale.ROOT, " %s  %s  Y %d → %d", d.id(), d.name(), d.y0(), d.y1())).withStyle(ChatFormatting.GRAY));
            if (i > 0 && hull.get(i - 1).y1() + 1 < d.y0())
                c.getSource().sendSystemMessage(Component.literal(String.format(Locale.ROOT, "    coursives d'entretien  Y %d → %d", hull.get(i - 1).y1() + 1, d.y0() - 1)).withStyle(ChatFormatting.DARK_GRAY));
        }
        for (DeckLayout.Ring r : l.rings())
            c.getSource().sendSystemMessage(Component.literal(String.format(Locale.ROOT, " %s  %s  anneau sur %s %d → %d, centre (%.1f ; %.1f), rayons %.1f → %.1f, %d sections",
                    r.id(), r.name(), r.axis(), r.a0(), r.a1(), r.c1(), r.c2(), r.r0(), r.r1(), r.sections())).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int ring(CommandContext<CommandSourceStack> c, String name) {
        BlockPos[] sel = RebirthCommand.selection(c.getSource());
        if (sel == null || sel[0] == null || sel[1] == null)
            return fail(c, "Sélectionnez d'abord la boîte extérieure de l'anneau : /rebirth lisser pos1 puis pos2 (deux coins opposés).");
        int x0 = Math.min(sel[0].getX(), sel[1].getX()), x1 = Math.max(sel[0].getX(), sel[1].getX());
        int y0 = Math.min(sel[0].getY(), sel[1].getY()), y1 = Math.max(sel[0].getY(), sel[1].getY());
        int z0 = Math.min(sel[0].getZ(), sel[1].getZ()), z1 = Math.max(sel[0].getZ(), sel[1].getZ());
        char axis = (x1 - x0) <= (z1 - z0) ? 'x' : 'z';
        double cy = (y0 + y1 + 1) / 2.0, ch = axis == 'x' ? (z0 + z1 + 1) / 2.0 : (x0 + x1 + 1) / 2.0;
        double rOut = Math.max((y1 - y0 + 1) / 2.0, axis == 'x' ? (z1 - z0 + 1) / 2.0 : (x1 - x0 + 1) / 2.0);
        double rIn = DoubleArgumentType.getDouble(c, "rayonInterieur");
        if (rIn >= rOut) return fail(c, String.format(Locale.ROOT, "Le rayon intérieur doit être plus petit que le rayon extérieur (%.1f).", rOut));
        String id = StringArgumentType.getString(c, "id");
        int sections = IntegerArgumentType.getInteger(c, "sections");
        DeckLayout l = DeckLayout.get(c.getSource().getServer());
        DeckLayout.Ring old = l.ring(id);
        String n = name != null ? name : old != null ? old.name() : "Anneau " + id;
        int a0 = axis == 'x' ? x0 : z0, a1 = axis == 'x' ? x1 : z1;
        l.putRing(new DeckLayout.Ring(id, n, dim(c), axis, a0, a1, cy, ch, rIn, rOut, sections));
        return done(c, String.format(Locale.ROOT, "Anneau %s « %s » : axe %s de %d à %d, centre Y %.1f / %s %.1f, rayons %.1f → %.1f, %d sections.",
                id, n, axis, a0, a1, cy, axis == 'x' ? "Z" : "X", ch, rIn, rOut, sections));
    }
}
