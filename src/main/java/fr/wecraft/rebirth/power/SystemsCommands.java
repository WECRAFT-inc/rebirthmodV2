package fr.wecraft.rebirth.power;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import fr.wecraft.rebirth.atmosphere.ShipStores;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** {@code /rebirth survie | reserve | figer | trappes | plombs} : l'état du vaisseau et ce que l'orga peut y forcer. */
public final class SystemsCommands {
    private SystemsCommands() {}
    private static final List<String> QUOI = List.of("combustible", "eau", "oxygene", "azote", "reacteur");

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("survie").executes(c -> dire(c.getSource())))
                .then(Commands.literal("reserve").then(Commands.argument("quoi", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(QUOI, b))
                        .then(Commands.argument("pourcent", IntegerArgumentType.integer(0, 100)).executes(c -> {
                            String q = StringArgumentType.getString(c, "quoi");
                            if (!QUOI.contains(q)) { c.getSource().sendFailure(Component.literal("Réserves : " + String.join(", ", QUOI) + ".")); return 0; }
                            ShipStores.get(c.getSource().getServer()).regler(q, IntegerArgumentType.getInteger(c, "pourcent") / 100.0, c.getSource().getServer()); return dire(c.getSource());
                        }))))
                .then(Commands.literal("figer").then(Commands.argument("oui", BoolArgumentType.bool()).executes(c -> { ShipStores.get(c.getSource().getServer()).figer(BoolArgumentType.getBool(c, "oui")); return dire(c.getSource()); })))
                .then(Commands.literal("trappes").then(Commands.literal("ouvrir").executes(c -> trappes(c.getSource(), true))).then(Commands.literal("fermer").executes(c -> trappes(c.getSource(), false))))
                .then(Commands.literal("plombs").then(Commands.literal("sauter").executes(c -> { PowerGrid.get(c.getSource().getServer()).sauter(c.getSource().getServer(), "surtension"); return dire(c.getSource()); }))
                        .then(Commands.literal("rearmer").executes(c -> { PowerGrid.get(c.getSource().getServer()).rearmer(c.getSource().getServer(), null); return dire(c.getSource()); }))));
    }
    private static int trappes(CommandSourceStack s, boolean o) {
        String e = ShipStores.get(s.getServer()).ouvrirTrappes(s.getServer(), o); if (e != null) { s.sendFailure(Component.literal(e)); return 0; } return dire(s);
    }
    private static int dire(CommandSourceStack s) {
        ShipStores st = ShipStores.get(s.getServer()); PowerGrid g = PowerGrid.get(s.getServer());
        String t = "Courant : " + switch (g.mode()) { case "normal" -> "un réacteur tourne, tout est alimenté"; case "plombs" -> "plombs sautés (" + g.plombsCause() + ")"; default -> "secours, aucun réacteur en marche"; }
                + ". Air : " + (st.air() && st.fuites() == 0 ? "produit" : "non assuré, " + st.cause(s.getServer())) + ". " + st.summary(s.getServer()) + ".";
        s.sendSuccess(() -> Component.literal(t), false); return 1;
    }
}
