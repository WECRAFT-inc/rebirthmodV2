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
 * à la fois (réglable). Une séance de 2 h 30 en voit une, parfois deux. Le temps ne compte que quand on joue, réserves non figées.
 */
public final class Rythme {
    private Rythme() {}
    private static long delai() { return (long) (RebirthConfig.AVARIES_MINUTES.get() * 60); }

    /** Appelé chaque seconde. */
    static void seconde(MinecraftServer s, Damage d) {
        ShipStores st = ShipStores.get(s);
        if (!st.temps() || RebirthConfig.AVARIES_MAX.get() <= 0) return;
        if (d.derniere < 0 || d.derniere > st.joue()) { d.derniere = st.joue() - delai() / 2; d.setDirty(); }
        if (d.count() >= RebirthConfig.AVARIES_MAX.get() || st.joue() - d.derniere < delai()) return;
        var r = s.overworld().random;
        if (r.nextDouble() >= 3.0 / delai()) return;   // passé le délai, elle vient en moyenne au bout du tiers
        provoquer(s, d, r.nextInt(100) < RebirthConfig.AVARIES_COQUE.get());
    }
    /** Une avarie au hasard ; coque d'abord si {@code coque}, sinon une machine, et l'autre à défaut. */
    static boolean provoquer(MinecraftServer s, Damage d, boolean coque) {
        Damage.Fault f = coque ? d.coqueAuHasard(s, "micro-météorite") : d.panneAuHasard(s, "usure");
        if (f == null) f = coque ? d.panneAuHasard(s, "usure") : d.coqueAuHasard(s, "micro-météorite");
        d.derniere = ShipStores.get(s).joue(); d.setDirty();
        return f != null;
    }

    /** {@code /rebirth avaries} : lit ou règle le rythme, répare tout, en provoque une. */
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("avaries").executes(c -> dire(c.getSource()))
                .then(Commands.literal("rythme").then(Commands.argument("minutes", IntegerArgumentType.integer(1, 1440)).executes(c -> regler(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), RebirthConfig.AVARIES_MAX.get()))
                        .then(Commands.argument("ouvertes", IntegerArgumentType.integer(0, 100)).executes(c -> regler(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), IntegerArgumentType.getInteger(c, "ouvertes"))))))
                .then(Commands.literal("machine").executes(c -> tirer(c.getSource(), false)))
                .then(Commands.literal("coque").executes(c -> tirer(c.getSource(), true)))
                .then(Commands.literal("reparer").executes(c -> { Damage d = Damage.get(c.getSource().getServer()); int n = d.count(); for (String k : new java.util.ArrayList<>(d.faults.keySet())) d.clear(k); c.getSource().sendSuccess(() -> Component.literal(n + " avarie(s) réparée(s)."), true); return n; }));
    }
    private static int tirer(CommandSourceStack s, boolean coque) {
        Damage d = Damage.get(s.getServer()); Damage.Fault f = coque ? d.coqueAuHasard(s.getServer(), "choc extérieur") : d.panneAuHasard(s.getServer(), "panne soudaine");
        if (f == null) { s.sendFailure(Component.literal(coque ? "Aucune paroi du vaisseau ne donne sur l'espace." : "Aucune machine en état à bord.")); return 0; }
        s.sendSuccess(() -> Component.literal(f.label + " : " + f.kind.label.toLowerCase() + " (" + f.pos().toShortString() + ")."), true); return 1;
    }
    private static int regler(CommandSourceStack s, int minutes, int max) {
        RebirthConfig.AVARIES_MINUTES.set((double) minutes); RebirthConfig.AVARIES_MAX.set(max); RebirthConfig.SPEC.save(); return dire(s);
    }
    private static int dire(CommandSourceStack s) {
        Damage d = Damage.get(s.getServer()); int n = d.count(), max = RebirthConfig.AVARIES_MAX.get(); long r = Math.max(0, d.derniere + delai() - ShipStores.get(s.getServer()).joue()) / 60;
        s.sendSuccess(() -> Component.literal(max == 0 ? "Avaries spontanées coupées. Ouvertes : " + n + "." : "Avaries spontanées : " + Math.round(RebirthConfig.AVARIES_MINUTES.get()) + " min de jeu au moins entre deux, " + max + " ouverte(s) à la fois. Ouvertes : " + n
                + (n >= max ? " (aucune autre ne viendra seule)." : ". Prochaine possible dans " + r + " min.")), false);
        return n;
    }
}
