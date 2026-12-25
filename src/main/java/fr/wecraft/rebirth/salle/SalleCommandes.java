package fr.wecraft.rebirth.salle;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /rebirth salle poser <salle> [equipement_seul] : monte une salle devant soi ; /rebirth salle demonter : retire celle où l'on se trouve. */
public final class SalleCommandes {
    private SalleCommandes() {}
    public static void enregistrer(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rebirth").then(Commands.literal("salle").requires(s -> s.hasPermission(2))
                .then(Commands.literal("poser").then(Commands.argument("salle", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Salle.IDS, b))
                        .executes(c -> poser(c, false)).then(Commands.argument("equipement_seul", BoolArgumentType.bool()).executes(c -> poser(c, BoolArgumentType.getBool(c, "equipement_seul"))))))
                .then(Commands.literal("demonter").executes(SalleCommandes::demonter))));
    }
    private static int poser(CommandContext<CommandSourceStack> c, boolean nue) {
        Salle s = Salle.de(StringArgumentType.getString(c, "salle")); if (s == null) { c.getSource().sendFailure(Component.literal("Salles : " + String.join(", ", Salle.IDS))); return 0; }
        ServerLevel l = c.getSource().getLevel(); var p = c.getSource().getEntity(); BlockPos o = BlockPos.containing(c.getSource().getPosition()); var d = p == null ? net.minecraft.core.Direction.NORTH : p.getDirection();
        Salle.Lieu g = new Salle.Lieu(o.relative(d, 2), d); BlockPos b = Chantiers.gene(l, s, g, nue, true);
        if (b != null) { c.getSource().sendFailure(Component.literal("La salle sort du monde en " + b.toShortString() + ".")); return 0; }
        Chantiers.de(l).commencer(l, s, g, nue, c.getSource().getTextName(), p == null ? new java.util.UUID(0, 0) : p.getUUID());
        c.getSource().sendSuccess(() -> Component.literal(s.nom + " : montage en cours."), true); return 1;
    }
    private static int demonter(CommandContext<CommandSourceStack> c) {
        ServerLevel l = c.getSource().getLevel(); Chantiers.Pose q = Chantiers.de(l).a(BlockPos.containing(c.getSource().getPosition()));
        if (q == null) { c.getSource().sendFailure(Component.literal("Aucune salle préfabriquée ici.")); return 0; }
        Chantiers.de(l).demonter(l, q); c.getSource().sendSuccess(() -> Component.literal(q.salle.nom + " démontée."), true); return 1;
    }
}
