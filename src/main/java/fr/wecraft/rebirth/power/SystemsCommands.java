package fr.wecraft.rebirth.power;

import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.giant.Machines;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/**
 * Commandes des systèmes centraux : consigne du réacteur, systèmes électriques (priorités), état et réserves de la
 * survie. /rebirth reacteur | systeme | survie | reserve
 */
public final class SystemsCommands {
    private SystemsCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("reacteur")
                        .executes(c -> { c.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Consigne du réacteur : %.0f %%", Machines.Fusion.current() * 100)), false); return 1; })
                        .then(Commands.argument("pourcent", IntegerArgumentType.integer(0, 120)).executes(c -> {
                            int p = IntegerArgumentType.getInteger(c, "pourcent");
                            Machines.Fusion.setAll(p / 100.0);
                            c.getSource().sendSuccess(() -> Component.literal("Consigne du réacteur : " + p + " %" + (p > 100 ? " (surrégime : plus de chaleur, risque de perte de confinement)" : "")), true);
                            return 1;
                        })))
                .then(Commands.literal("systeme")
                        .executes(c -> { status(c.getSource()); return 1; })
                        .then(Commands.argument("nom", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(PowerGrid.Sys.values()).map(x -> x.name().toLowerCase(Locale.ROOT)), b))
                                .then(Commands.literal("on").executes(c -> setSys(c.getSource(), StringArgumentType.getString(c, "nom"), true)))
                                .then(Commands.literal("off").executes(c -> setSys(c.getSource(), StringArgumentType.getString(c, "nom"), false)))))
                .then(Commands.literal("survie").executes(c -> {
                    ShipStores st = ShipStores.get(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal(st.summary(c.getSource().getServer())), false);
                    return 1;
                }))
                .then(Commands.literal("reserve")
                        .then(Commands.argument("gaz", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"o2", "n2", "h2", "co2", "ch4", "nh3"}, b))
                                .then(Commands.argument("mol", DoubleArgumentType.doubleArg(0)).executes(c -> {
                                    Substance s = switch (StringArgumentType.getString(c, "gaz").toLowerCase(Locale.ROOT)) {
                                        case "o2" -> Substance.O2; case "n2" -> Substance.N2; case "h2" -> Substance.H2;
                                        case "co2" -> Substance.CO2; case "ch4" -> Substance.CH4; case "nh3" -> Substance.NH3; default -> null; };
                                    if (s == null) { c.getSource().sendFailure(Component.literal("Gaz inconnu (o2, n2, h2, co2, ch4, nh3).")); return 0; }
                                    ShipStores st = ShipStores.get(c.getSource().getServer());
                                    double v = DoubleArgumentType.getDouble(c, "mol");
                                    st.take(s, st.amount(s));
                                    double put = st.put(s, v);
                                    c.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Réserve de %s : %.0f mol (capacité %.0f).", s.name(), put, st.cap(s))), true);
                                    return 1;
                                })))));
    }

    private static void status(CommandSourceStack src) {
        PowerGrid g = PowerGrid.get(src.getServer());
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "Production %s · demande %s · réacteur %.0f %%",
                PowerGrid.fmt(g.production()), PowerGrid.fmt(g.demandW()), Machines.Fusion.current() * 100));
        for (PowerGrid.Sys x : PowerGrid.Sys.values())
            b.append("\n ").append(x.label).append(" : ").append(PowerGrid.fmt(g.sysDemand(x)))
             .append(g.sysManualOff(x) ? " · COUPÉ" : g.sysShed(x) ? " · délesté" : " · alimenté");
        src.sendSuccess(() -> Component.literal(b.toString()), false);
    }

    private static int setSys(CommandSourceStack src, String name, boolean on) {
        PowerGrid.Sys x = PowerGrid.Sys.of(name);
        if (x == null) { src.sendFailure(Component.literal("Système inconnu.")); return 0; }
        PowerGrid.get(src.getServer()).setSys(x, on);
        src.sendSuccess(() -> Component.literal("Système « " + x.label + " » " + (on ? "remis en service." : "coupé.")), true);
        return 1;
    }
}
