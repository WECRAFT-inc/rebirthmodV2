package fr.wecraft.rebirth.monde;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Les quarante mondes : chacun a son sol, sa loi (une mécanique qui ne se joue que là) et ses formes de vie. Tout vient de
 * data/rebirth/mondes.json, écrit par tools/mondes ; cette classe le lit une fois, des deux côtés, et enregistre les blocs.
 */
public final class Mondes {
    private Mondes() {}

    public static final class Bloc {
        public String id, nom, c1, c2, k, s, x; public int l; public float h;
        /** Plante, cristal ou roche remarquable : ce qui vaut une photo. */
        public boolean remarquable() { return switch (k) { case "plante", "touffe", "cristal", "grappe" -> true; case "plein", "verre" -> !x.isEmpty(); default -> false; }; }
    }
    public static final class Monde {
        public String id, planete, titre, loi, brume, brins, texte, danger, conseil, butin;
        /** Qui pourrait s'installer là, et à quel prix ; ce que le sol donne à foison ; ce qu'on n'y trouve pas. */
        public String habitable = "", abonde = "", manque = "";
        /** Ce qu'on ressent en arrivant ; la merveille du lieu et la raison qui la fait tenir. */
        public String impression = "", merveille = "", raison = "";
        public boolean nuit, vie;
        /** Habitabilité, de 0 (on n'y passe que des minutes) à 5 (on peut s'y arrêter). */
        public int note;
        /** Biomes : identifiant → nom. */
        public Map<String, String> biomes = new LinkedHashMap<>();
        public int mer;
        public List<Bloc> blocs = new ArrayList<>();
        public JsonArray deco = new JsonArray();
        /** Bloc qui porte ce comportement dans ce monde. */
        @Nullable public Block avec(String x) { for (Bloc b : blocs) if (b.x.equals(x)) return bloc(b.id); return null; }
    }
    public static final class Espece {
        public String id, nom, monde, corps, teinte, conduite, vu, observe;
        /** Ce qu'elle accepte de manger dans la main ; vide : elle ne s'apprivoise pas. Petite : elle voyage sur l'épaule. */
        public String ami = "";
        public boolean petit;
        public float taille, vitesse;
        public int vie;
        public int couleur() { return Integer.parseInt(teinte.substring(1), 16); }
        public boolean vole() { return conduite.equals("volant") || conduite.equals("flotteur") || conduite.equals("petit_vol") || corps.equals("guepe"); }
        public boolean nage() { return conduite.equals("nageur"); }
    }

    public static final Map<String, Monde> MONDES = new LinkedHashMap<>();
    public static final Map<String, Espece> ESPECES = new LinkedHashMap<>();
    private static final Map<String, DeferredBlock<Block>> BLOCS = new LinkedHashMap<>();
    /** Plantes et roches remarquables, à photographier elles aussi : identifiant du bloc → monde. */
    public static final Map<String, Monde> FLORE = new LinkedHashMap<>();

    static {
        try (var in = new InputStreamReader(Mondes.class.getResourceAsStream("/data/rebirth/mondes.json"), StandardCharsets.UTF_8)) {
            JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
            Gson g = new Gson();
            for (var e : o.getAsJsonArray("mondes")) { Monde m = g.fromJson(e, Monde.class); MONDES.put(m.id, m); for (Bloc b : m.blocs) if (b.remarquable()) FLORE.put(b.id, m); }
            for (var e : o.getAsJsonArray("especes")) { Espece s = g.fromJson(e, Espece.class); ESPECES.put(s.id, s); }
        } catch (Exception ex) { throw new IllegalStateException("mondes.json illisible", ex); }
    }

    private static SoundType son(String s) {
        return switch (s) {
            case "sable" -> SoundType.SAND; case "terre" -> SoundType.ROOTED_DIRT; case "neige" -> SoundType.SNOW; case "bois" -> SoundType.STEM; case "mousse" -> SoundType.MOSS;
            case "laine" -> SoundType.WOOL; case "herbe" -> SoundType.GRASS; case "verre" -> SoundType.AMETHYST; case "metal" -> SoundType.COPPER; default -> SoundType.DEEPSLATE;
        };
    }

    /** Appelé depuis ModBlocks : tous les blocs et leurs objets. */
    public static void register() {
        for (Monde m : MONDES.values()) for (Bloc b : m.blocs) BLOCS.put(b.id, poser(m, b));
        for (Bloc b : palette()) PALETTE.put(b.id, poser(null, b));
    }
    private static DeferredBlock<Block> poser(@Nullable Monde m, Bloc b) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().sound(son(b.s)).lightLevel(s -> b.l);
        switch (b.k) {
            case "plante", "touffe" -> p.instabreak().noCollission().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).replaceable();
            case "ras" -> p.instabreak().noCollission().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).replaceable();
            case "ramille" -> p.strength(0.1f).noCollission().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "paquet" -> p.strength(0.1f).noCollission().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "branche" -> p.strength(0.6f).noOcclusion().isValidSpawn((s, l, q, t) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "rocaille" -> p.strength(0.5f).noOcclusion().isValidSpawn((s, l, q, t) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "feuillage" -> p.strength(0.2f).noOcclusion().isValidSpawn((s, l, q, t) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).ignitedByLava();
            case "liane", "lampion" -> p.strength(0.1f).noCollission().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "chute" -> p.strength(0.2f).noCollission().noOcclusion().isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "cristal" -> p.strength(b.h).noCollission().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "grappe" -> p.strength(Math.min(1f, b.h)).noOcclusion().forceSolidOn().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            case "tapis" -> p.strength(0.1f).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
            default -> {
                p.strength(b.h, b.h * 3);
                if (b.k.equals("verre")) p.noOcclusion().isValidSpawn((s, l, q, t) -> false).isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false);
                if (b.x.equals("fluide") || b.x.equals("coque") || b.x.equals("voile")) p.isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false).noCollission();
                if (b.s.equals("pierre") || b.s.equals("metal")) p.requiresCorrectToolForDrops();
            }
        }
        DeferredBlock<Block> d = ModBlocks.BLOCKS.register(b.id, () -> switch (b.k) {
            case "plante", "touffe", "cristal", "ras" -> new MondePlante(p, b);
            case "ramille" -> new MondeDecor.Ramille(p, b); case "branche" -> new MondeDecor.Branche(p, b); case "paquet" -> new MondeDecor.Paquet(p, b); case "rocaille" -> new MondeDecor.Rocaille(p, b); case "feuillage" -> new MondeDecor.Feuillage(p, b);
            case "liane" -> new MondeDecor.Liane(p, b); case "lampion" -> new MondeDecor.Lampion(p, b); case "chute" -> new MondeDecor.Chute(p, b);
            case "grappe" -> new MondeDecor.Grappe(p, b); case "tapis" -> new MondeDecor.Tapis(p, b); case "colonne" -> new MondeDecor.Colonne(p, b);
            default -> m == null ? new MondeDecor.Matiere(p, b) : new MondeBloc(p, m, b);
        });
        ModItems.ITEMS.register(b.id, () -> new BlockItem(d.get(), new Item.Properties()));
        return d;
    }
    /** Matières communes aux planètes : quinze teintes, en roche, velours, verre, lueur, liane, lampion, herbe, cristal, et tout le détail fin de tools/mondes/fin.py (data/rebirth/palette.json). */
    private static List<Bloc> palette() {
        List<Bloc> r = new ArrayList<>();
        try (var in = new InputStreamReader(Mondes.class.getResourceAsStream("/data/rebirth/palette.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("blocs")) {
                JsonObject o = e.getAsJsonObject(); String g = o.get("g").getAsString(); Bloc b = new Bloc();
                b.id = o.get("id").getAsString(); b.nom = o.get("nom").getAsString(); b.c1 = b.c2 = o.get("c").getAsString(); b.l = o.get("l").getAsInt(); b.x = "";
                b.k = switch (g) { case "roche", "velours", "lueur" -> "plein"; case "herbe", "fougerette", "haute", "fleurettes", "bolets", "etoiles", "corolle", "chapeau" -> "plante"; case "galets", "litiere" -> "ras"; case "filament", "penne" -> "ramille"; case "houppe", "bulbe" -> "paquet"; case "liane_vive" -> "liane"; case "feuillage_vif" -> "feuillage"; case "cristal" -> "grappe"; default -> g; };
                b.s = switch (g) { case "roche" -> "pierre"; case "velours" -> "mousse"; case "herbe", "liane", "liane_vive", "lampion", "fougerette", "penne", "haute", "fleurettes", "etoiles", "corolle", "litiere", "feuillage", "feuillage_vif", "houppe" -> "herbe"; case "ramille", "branche" -> "bois"; case "bolets", "chapeau", "bulbe" -> "laine"; case "galets", "rocaille" -> "pierre"; default -> "verre"; };
                b.h = switch (g) { case "roche" -> 1.4f; case "velours" -> 0.5f; default -> 0.4f; }; r.add(b);
            }
        } catch (Exception ex) { throw new IllegalStateException("palette.json illisible", ex); }
        return r;
    }
    private static final Map<String, DeferredBlock<Block>> PALETTE = new LinkedHashMap<>();
    public static Iterable<DeferredBlock<Block>> matieres() { return PALETTE.values(); }

    public static Iterable<DeferredBlock<Block>> blocs() { return BLOCS.values(); }
    public static Block bloc(String id) { var b = BLOCS.get(id); return b == null ? net.minecraft.world.level.block.Blocks.AIR : b.get(); }
    public static BlockState etat(String id) { return bloc(id).defaultBlockState(); }

    @Nullable public static Monde de(Level l) { var d = l.dimension().location(); return d.getNamespace().equals(RebirthMod.MODID) ? MONDES.get(d.getPath()) : null; }
    /** Loi du monde, ou chaîne vide. */
    public static String loi(Level l) { Monde m = de(l); return m == null ? "" : m.loi; }
    /** Comportement du bloc (vide : aucun). */
    public static String x(BlockState s) { return s.getBlock() instanceof Vivant v ? v.bloc().x : ""; }

    /** Bloc d'un monde. */
    public interface Vivant { Bloc bloc(); }

    /** Quelque chose au-dessus de la tête : roche, verre, toit posé. Le verre protège aussi, contrairement à canSeeSky. */
    public static boolean couvert(Level l, net.minecraft.world.entity.Entity e) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        int x = e.getBlockX(), z = e.getBlockZ(), y = net.minecraft.util.Mth.floor(e.getEyeY()) + 1;
        for (int i = 0; i < 48; i++) { BlockState s = l.getBlockState(q.set(x, y + i, z)); if (!s.isAir() && !s.getCollisionShape(l, q).isEmpty()) return true; }
        return false;
    }

    /** Le plus proche bloc au comportement x dans le cube de rayon r, ou null. */
    @Nullable
    public static BlockPos proche(Level l, BlockPos c, int r, String x) {
        BlockPos best = null; double d = 1e9;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) if (x(l.getBlockState(q)).equals(x)) { double k = q.distSqr(c); if (k < d) { d = k; best = q.immutable(); } }
        return best;
    }

    /* ==================================================== horloges : mêmes des deux côtés, tirées de l'heure du jeu */

    /** Un cycle : durée totale, fin de l'annonce et fin de l'action, en ticks (l'action clôt le cycle). */
    public record Cycle(int total, int annonce, int action) {
        /** Ticks restants avant l'action ; 0 ou moins pendant l'action. */
        public long avant(long t) { return total - action - Math.floorMod(t, total); }
        public boolean annonce(long t) { long a = avant(t); return a > 0 && a <= annonce; }
        public boolean actif(long t) { return avant(t) <= 0; }
        /** Avancement de l'action, 0 à 1. */
        public float part(long t) { return actif(t) ? (float) -avant(t) / action : 0; }
        public long numero(long t) { return Math.floorDiv(t, total); }
    }
    public static final Map<String, Cycle> CYCLES = new java.util.HashMap<>(Map.of(
            "miroirs", new Cycle(3000, 240, 200), "minuit", new Cycle(14400, 600, 1800), "pluie_verre", new Cycle(3600, 200, 500), "vents", new Cycle(600, 80, 100),
            "tambour", new Cycle(200, 20, 6), "chronal", new Cycle(2400, 160, 10), "carbone", new Cycle(600, 100, 4), "arrachement", new Cycle(4800, 300, 240), "terminateur", new Cycle(9600, 400, 500)));
    static { CYCLES.put("aurore", new Cycle(5400, 300, 560)); CYCLES.put("debris", new Cycle(4800, 280, 520)); }
    @Nullable public static Cycle cycle(String loi) { return CYCLES.get(loi); }

    /** Vrai la nuit, là où le jour tourne. */
    public static boolean nuit(Level l) { long h = l.getDayTime() % 24000; return !l.dimensionType().hasFixedTime() && h > 13000 && h < 23000; }
    /** Ticks avant la tombée de la nuit (0 pendant la nuit). */
    public static long avantNuit(Level l) { long h = l.getDayTime() % 24000; return nuit(l) ? 0 : h >= 23000 ? 37000 - h : 13000 - h; }
    /** Hauteur de la nappe de gaz lourd : elle monte de vingt-six blocs et redescend en quatre minutes. */
    public static double nappe(int mer, long t) { return mer + 5 + 13 * (1 - Math.cos(2 * Math.PI * (t % 4800) / 4800.0)); }
    /** Vrai tant qu'elle monte. */
    public static boolean nappeMonte(long t) { return t % 4800 < 2400; }

    /** Pesanteur du monde aux marées (0,2 à 1,8 g), période de deux minutes. */
    public static double maree(long t) { return 1.0 + 0.8 * Math.sin(2 * Math.PI * (t % 2400) / 2400.0); }
    /** Température relative d'un point du terminateur : −1 nuit, +1 plein soleil ; la bande glisse de seize blocs par minute. */
    public static double aube(double x, long t) { return Math.sin(2 * Math.PI * (x / 1600.0 - t / 120_000.0)); }
    /** Direction du vent pour cette rafale (toujours horizontale). */
    public static net.minecraft.world.phys.Vec3 vent(long t) { double a = new java.util.Random(CYCLES.get("vents").numero(t) * 7919L).nextDouble() * Math.PI * 2; return new net.minecraft.world.phys.Vec3(Math.cos(a), 0, Math.sin(a)); }
    /** Un évent souffle quarante ticks toutes les douze secondes ; chacun à son heure. */
    public static int geyser(BlockPos p, long t) { return (int) Math.floorMod(t + p.hashCode() * 31L, 240); }
    public static boolean souffle(BlockPos p, long t) { return geyser(p, t) >= 200; }
    /** Hauteur d'un nœud du réseau mycélien : une case de 96 blocs en porte un, à une place fixe. */
    public static BlockPos noeud(int cx, int cz) { long s = cx * 341873128712L + cz * 132897987541L; var r = new java.util.Random(s); return new BlockPos(cx * 96 + 12 + r.nextInt(72), 0, cz * 96 + 12 + r.nextInt(72)); }
}
