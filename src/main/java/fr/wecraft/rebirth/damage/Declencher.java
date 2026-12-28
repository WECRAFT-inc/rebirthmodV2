package fr.wecraft.rebirth.damage;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import fr.wecraft.rebirth.atlas.Atlas;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.fire.Incendies;
import fr.wecraft.rebirth.fire.ShipFires;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.power.PowerGrid;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Les coups de théâtre de l'orga, au même endroit : {@code /rebirth declencher plombs | incendie | rebellion | machine | coque}, et
 * {@code /rebirth arreter plombs | incendie | rebellion | avaries} pour tout remettre d'aplomb.
 */
public final class Declencher {
    private Declencher() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("rebirth").then(Commands.literal("declencher").requires(s -> s.hasPermission(2))
                .then(Commands.literal("plombs").executes(c -> {
                    MinecraftServer s = c.getSource().getServer(); PowerGrid g = PowerGrid.get(s);
                    if (g.plombsSautes()) return non(c.getSource(), "Les plombs ont déjà sauté.");
                    g.sauter(s, "surtension"); String ou = PowerGrid.auReacteur(s);
                    return oui(c.getSource(), ou != null ? ou : "Plombs sautés. Aucun réacteur chargé à bord : ils se réarment sur un compteur.");
                }))
                .then(Commands.literal("incendie").executes(c -> hasard(c.getSource()))
                        .then(Commands.literal("hasard").executes(c -> hasard(c.getSource())))
                        .then(Commands.literal("ici").executes(c -> ici(c.getSource())))
                        .then(Commands.literal("piece").then(Commands.argument("nom", StringArgumentType.greedyString())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(noms(c.getSource().getServer()), b))
                                .executes(c -> piece(c.getSource(), StringArgumentType.getString(c, "nom"))))))
                .then(Commands.literal("rebellion").executes(c -> {
                    String e = Atlas.fault(c.getSource().getServer(), true);
                    return e != null ? non(c.getSource(), e) : oui(c.getSource(), "L'ordinateur de bord se rebelle. Pour l'éteindre, l'équipage doit débrancher les six modules de sa mémoire, au noyau A.T.L.A.S.");
                }))
                .then(Commands.literal("machine").executes(c -> Rythme.tirer(c.getSource(), false)))
                .then(Commands.literal("coque").executes(c -> Rythme.tirer(c.getSource(), true)))));
        d.register(Commands.literal("rebirth").then(Commands.literal("arreter").requires(s -> s.hasPermission(2))
                .then(Commands.literal("plombs").executes(c -> PowerGrid.get(c.getSource().getServer()).rearmer(c.getSource().getServer(), null) ? oui(c.getSource(), "Plombs réarmés.") : non(c.getSource(), "Les plombs n'ont pas sauté.")))
                .then(Commands.literal("incendie").executes(c -> { int n = Incendies.toutEteindre(c.getSource().getServer()); return n == 0 ? non(c.getSource(), "Aucun feu à bord.") : oui(c.getSource(), n + " foyer(s) éteint(s)."); }))
                .then(Commands.literal("rebellion").executes(c -> { Atlas.fault(c.getSource().getServer(), false); return oui(c.getSource(), "L'ordinateur de bord obéit de nouveau."); }))
                .then(Commands.literal("avaries").executes(c -> { Damage x = Damage.get(c.getSource().getServer()); int n = x.count(); for (String k : new ArrayList<>(x.faults.keySet())) x.clear(k); return oui(c.getSource(), n + " avarie(s) réparée(s)."); }))));
    }

    private static int oui(CommandSourceStack s, String t) { s.sendSuccess(() -> Component.literal(t), true); return 1; }
    private static int non(CommandSourceStack s, String t) { s.sendFailure(Component.literal(t)); return 0; }

    private static int hasard(CommandSourceStack s) {
        String n = Incendies.hasard(s.getServer(), 3, "lancé par commande");
        return n == null ? non(s, "Aucune pièce du vaisseau où allumer un feu.") : oui(s, "Incendie : " + n + ".");
    }
    private static int ici(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        return Incendies.depart(p.serverLevel(), p.blockPosition().relative(p.getDirection(), 2), 3, null, "lancé par commande") ? oui(s, "Feu allumé devant vous.") : non(s, "Il faut être dans une pièce close du vaisseau, avec de l'air et du sol libre.");
    }
    private static List<String> noms(MinecraftServer s) {
        List<String> l = new ArrayList<>(); ServerLevel v = Navigation.spaceLevel(s); if (v == null) return l;
        for (Compartment c : CompartmentManager.get(v).all()) if (c.status() == Compartment.Status.SEALED && l.size() < 200) { String n = Incendies.nom(v, c); if (!l.contains(n)) l.add(n); }
        return l;
    }
    private static int piece(CommandSourceStack s, String nom) {
        ServerLevel v = Navigation.spaceLevel(s.getServer()); if (v == null) return non(s, "Vaisseau introuvable.");
        for (Compartment c : new ArrayList<>(CompartmentManager.get(v).all())) if (c.status() == Compartment.Status.SEALED && Incendies.nom(v, c).equalsIgnoreCase(nom.trim()))
            return ShipFires.ignite(v, c, 3) > 0 ? oui(s, "Incendie : " + nom.trim() + ".") : non(s, "Pas de sol libre dans cette pièce.");
        return non(s, "Pièce inconnue ou non étanche : " + nom + ".");
    }
}
