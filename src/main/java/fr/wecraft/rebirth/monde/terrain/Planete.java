package fr.wecraft.rebirth.monde.terrain;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.monde.Mondes;
import fr.wecraft.rebirth.monde.gen.Arrivee;
import fr.wecraft.rebirth.monde.gen.Genese;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Une planète prête à servir : son générateur, partagé par tous les fils, et ses états de blocs dans l'ordre de sa palette.
 * La graine est dans la fiche : une planète est la même d'un monde de jeu à l'autre, on peut donc la repérer avant une partie.
 */
public final class Planete {
    private static final Map<String, Planete> TOUTES = new ConcurrentHashMap<>();
    /** États que le jeu ne connaît pas : vide, sauf erreur dans tools/mondes. */
    public static final List<String> INCONNUS = new ArrayList<>();

    public final Genese g;
    @Nullable private volatile BlockState[] etats;

    private Planete(String id) {
        g = new Genese(new String(lire("/data/rebirth/genese/" + id + ".json"), StandardCharsets.UTF_8), n -> lire("/data/rebirth/genese/actifs/" + n + ".act"));
    }

    public static Planete de(String id) { return TOUTES.computeIfAbsent(id, Planete::new); }
    @Nullable public static Planete de(Level l) { Mondes.Monde m = Mondes.de(l); return m == null ? null : de(m.id); }
    /** À l'arrêt du serveur : le terrain se recalcule, la mémoire non. */
    public static void oublier() { for (Planete p : TOUTES.values()) { p.g.oublier(); p.lieux.clear(); } }

    /** Plus personne sur cette planète : ses calculs intermédiaires s'effacent, les points d'arrivée restent. */
    public static void reposer(Level l) { Mondes.Monde m = Mondes.de(l); Planete p = m == null ? null : TOUTES.get(m.id); if (p != null) p.g.oublier(); }

    /** Un fil à part : chercher un point d'arrivée prend une seconde, et le serveur ne doit pas la sentir. */
    private static final Executor VEILLE = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Rebirth-arrivees"); t.setDaemon(true); return t; });
    private final Map<Long, CompletableFuture<List<Arrivee.Lieu>>> lieux = new ConcurrentHashMap<>();
    /** Les meilleurs points d'arrivée autour d'ici ; calculés une fois par carré de soixante-quatre blocs. Demandés à l'approche, ils sont prêts à l'arrivée. */
    public CompletableFuture<List<Arrivee.Lieu>> lieux(double x, double z, boolean haut, double voit) {
        int i = (int) Math.floor(x / 64), k = (int) Math.floor(z / 64); if (lieux.size() > 400) lieux.clear();
        return lieux.computeIfAbsent((long) i << 32 | k & 0xFFFFFFFFL, c -> CompletableFuture.supplyAsync(() -> Arrivee.autour(g, i * 64 + 32, k * 64 + 32, haut, voit), VEILLE));
    }

    private static byte[] lire(String chemin) {
        try (var in = Planete.class.getResourceAsStream(chemin)) { if (in == null) throw new FileNotFoundException(chemin); return in.readAllBytes(); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public BlockState[] etats() {
        BlockState[] e = etats;
        if (e == null) synchronized (this) {
            if ((e = etats) == null) { List<String> p = g.palette(); e = new BlockState[p.size()]; for (int i = 0; i < e.length; i++) e[i] = etat(p.get(i)); etats = e; }
        }
        return e;
    }

    private static BlockState etat(String s) {
        try {
            BlockState b = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
            return b.hasProperty(BlockStateProperties.PERSISTENT) ? b.setValue(BlockStateProperties.PERSISTENT, true) : b;   // pas d'automne sur les planètes
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException x) {
            synchronized (INCONNUS) { INCONNUS.add(s); } RebirthMod.LOGGER.error("Bloc inconnu dans une planète : {}", s); return Blocks.STONE.defaultBlockState();
        }
    }

    /** Hauteur du premier bloc libre au-dessus du terrain, sans les arbres ; dessus : sur les îles ou le toit, quand la planète a deux étages. 0 dans le vide. */
    public int sol(int x, int z, boolean dessus) { return g.sol(x, z, dessus ? 1 : 0) + 1; }
}
