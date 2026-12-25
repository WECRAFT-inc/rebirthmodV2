package fr.wecraft.rebirth.damage;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import fr.wecraft.rebirth.RebirthConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * Le rythme des avaries qui arrivent toutes seules. Chaque appareil, chaque paroi et chaque conduite tire au sort dans son coin :
 * sur un grand vaisseau, l'équipage ne suivait plus. Ici, une seule règle pour tout le bord : un délai entre deux pannes, et jamais
 * plus de quelques-unes ouvertes en même temps. Ce que l'on provoque (console, sabotage, explosion) n'est pas concerné.
 */
public final class Rythme {
    private Rythme() {}
    private static MinecraftServer vu;
    private static long derniere, surcharge;

    private static void suivre(MinecraftServer s) { if (vu == s) return; vu = s; derniere = s.overworld().getGameTime() - delai() / 2; surcharge = 0; }
    private static long delai() { return (long) (RebirthConfig.AVARIES_MINUTES.get() * 1200); }

    /** Une avarie spontanée peut-elle arriver maintenant ? */
    public static boolean libre(MinecraftServer s) {
        suivre(s); return RebirthConfig.AVARIES_MAX.get() > 0 && Damage.get(s).count() < RebirthConfig.AVARIES_MAX.get() && s.overworld().getGameTime() - derniere >= delai();
    }
    /** Elle est arrivée. */
    public static void noter(MinecraftServer s) { suivre(s); derniere = s.overworld().getGameTime(); }

    /** Un appareil grille parce que son panneau est surchargé : la faute est à bord, mais un seul à la fois, et pas plus d'un par quart d'heure. */
    public static boolean grille(MinecraftServer s) {
        suivre(s); long t = s.overworld().getGameTime(); if (surcharge != 0 && t - surcharge < 18_000 || Damage.get(s).count() >= RebirthConfig.AVARIES_MAX.get() + 2) return false;
        surcharge = t; return true;
    }

    /** {@code /rebirth avaries} : lit ou règle le rythme. */
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("avaries").executes(c -> dire(c.getSource()))
                .then(Commands.literal("rythme").then(Commands.argument("minutes", IntegerArgumentType.integer(1, 1440)).executes(c -> regler(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), RebirthConfig.AVARIES_MAX.get()))
                        .then(Commands.argument("ouvertes", IntegerArgumentType.integer(0, 100)).executes(c -> regler(c.getSource(), IntegerArgumentType.getInteger(c, "minutes"), IntegerArgumentType.getInteger(c, "ouvertes"))))))
                .then(Commands.literal("reparer").executes(c -> { Damage d = Damage.get(c.getSource().getServer()); int n = d.count(); for (String k : new java.util.ArrayList<>(d.faults.keySet())) d.clear(k); c.getSource().sendSuccess(() -> Component.literal(n + " avarie(s) réparée(s)."), true); return n; }));
    }
    private static int regler(CommandSourceStack s, int minutes, int max) {
        RebirthConfig.AVARIES_MINUTES.set((double) minutes); RebirthConfig.AVARIES_MAX.set(max); RebirthConfig.SPEC.save(); return dire(s);
    }
    private static int dire(CommandSourceStack s) {
        int n = Damage.get(s.getServer()).count(), max = RebirthConfig.AVARIES_MAX.get(); long r = Math.max(0, derniere + delai() - s.getServer().overworld().getGameTime()) / 1200;
        s.sendSuccess(() -> Component.literal(max == 0 ? "Avaries spontanées coupées. Ouvertes : " + n + "." : "Avaries spontanées : une toutes les " + Math.round(RebirthConfig.AVARIES_MINUTES.get()) + " min au plus, " + max + " ouvertes à la fois. Ouvertes : " + n + (n >= max ? " (aucune autre n'arrivera avant réparation)." : ". Pas avant " + r + " min.")), false); return n;
    }
}
