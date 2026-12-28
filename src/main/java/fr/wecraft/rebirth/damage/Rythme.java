package fr.wecraft.rebirth.damage;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * Le rythme des avaries qui arrivent toutes seules : un délai de jeu au moins entre deux, puis une part de hasard, et jamais plus d'une ouverte
 * à la fois (réglable). Une séance de 2 h 30 voit une panne, parfois deux. Les dommages de coque suivent leur propre délai, bien plus long :
 * deux environ sur tout l'event. Le temps ne compte que quand on joue, réserves non figées.
 */
public final class Rythme {
    private Rythme() {}
    private static long delai() { return (long) (RebirthConfig.AVARIES_MINUTES.get() * 60); }
    private static long delaiCoque() { return (long) (RebirthConfig.COQUE_HEURES.get() * 3600); }

    /** Appelé chaque seconde. */
    static void seconde(MinecraftServer s, Damage d) {
        ShipStores st = ShipStores.get(s); long t = st.joue(), n = delai(), c = delaiCoque();
        if (!st.temps() || RebirthConfig.AVARIES_MAX.get() <= 0) return;
        if (d.derniere < 0 || d.derniere > t) { d.derniere = t - n / 2; d.setDirty(); }
        if (d.derniereCoque < 0 || d.derniereCoque > t) { d.derniereCoque = t - c / 2; d.setDirty(); }
        if (d.count() >= RebirthConfig.AVARIES_MAX.get()) return;
        var r = s.overworld().random;
        // passé le délai, elle vient en moyenne au bout du tiers
        if (c > 0 && t - d.derniereCoque >= c && r.nextDouble() < 3.0 / c && d.coqueAuHasard(s, "micro-météorite") != null) { d.derniereCoque = d.derniere = t; d.setDirty(); return; }
        if (t - d.derniere >= n && r.nextDouble() < 3.0 / n) { d.panneAuHasard(s, "usure"); d.derniere = t; d.setDirty(); }
    }

    /** {@code /rebirth avaries} : lit ou règle le rythme, répare tout, en provoque une. */
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("avaries").executes(c -> dire(c.getSource()))
                .then(Commands.literal("rythme").then(Commands.argument("minutes", IntegerArgumentType.integer(1, 1440)).executes(c -> regler(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), RebirthConfig.AVARIES_MAX.get()))
                        .then(Commands.argument("ouvertes", IntegerArgumentType.integer(0, 100)).executes(c -> regler(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), IntegerArgumentType.getInteger(c, "ouvertes"))))))
                .then(Commands.literal("rythme_coque").then(Commands.argument("heures", IntegerArgumentType.integer(0, 1000)).executes(c -> { RebirthConfig.COQUE_HEURES.set((double) IntegerArgumentType.getInteger(c, "heures")); RebirthConfig.SPEC.save(); return dire(c.getSource()); })))
                .then(Commands.literal("machine").executes(c -> tirer(c.getSource(), false)))
                .then(Commands.literal("coque").executes(c -> tirer(c.getSource(), true)))
                .then(Commands.literal("reparer").executes(c -> { Damage d = Damage.get(c.getSource().getServer()); int n = d.count(); for (String k : new java.util.ArrayList<>(d.faults.keySet())) d.clear(k); c.getSource().sendSuccess(() -> Component.literal(n + " avarie(s) réparée(s)."), true); return n; }));
    }
    static int tirer(CommandSourceStack s, boolean coque) {
        Damage d = Damage.get(s.getServer()); Damage.Fault f = coque ? d.coqueAuHasard(s.getServer(), "choc extérieur") : d.panneAuHasard(s.getServer(), "panne soudaine");
        if (f == null) { s.sendFailure(Component.literal(coque ? "Aucune paroi du vaisseau ne donne sur l'espace." : "Aucune machine en état à bord.")); return 0; }
        s.sendSuccess(() -> Component.literal(f.label + " : " + f.kind.label.toLowerCase() + " (" + f.pos().toShortString() + ")."), true); return 1;
    }
    private static int regler(CommandSourceStack s, int minutes, int max) {
        RebirthConfig.AVARIES_MINUTES.set((double) minutes); RebirthConfig.AVARIES_MAX.set(max); RebirthConfig.SPEC.save(); return dire(s);
    }
    private static int dire(CommandSourceStack s) {
        Damage d = Damage.get(s.getServer()); int n = d.count(), max = RebirthConfig.AVARIES_MAX.get(); long r = Math.max(0, d.derniere + delai() - ShipStores.get(s.getServer()).joue()) / 60;
        s.sendSuccess(() -> Component.literal(max == 0 ? "Avaries spontanées coupées. Ouvertes : " + n + "." : "Avaries spontanées : " + Math.round(RebirthConfig.AVARIES_MINUTES.get()) + " min de jeu au moins entre deux pannes, " + (delaiCoque() <= 0 ? "aucun dommage de coque" : Math.round(RebirthConfig.COQUE_HEURES.get()) + " h entre deux dommages de coque") + ", " + max + " ouverte(s) à la fois. Ouvertes : " + n
                + (n >= max ? " (aucune autre ne viendra seule)." : ". Prochaine possible dans " + r + " min.")), false);
        return n;
    }
}
