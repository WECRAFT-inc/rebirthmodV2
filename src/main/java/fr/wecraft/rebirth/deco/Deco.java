package fr.wecraft.rebirth.deco;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.salle.Habillage;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * La déco du bord : parois, sols, plafonds, structure, éclairage, mobilier. Tout est décrit dans data/rebirth/deco.json, écrit par
 * tools/deco/deco.py avec les modèles, les textures et les recettes ; ici, chaque genre a son comportement.
 */
public final class Deco {
    private Deco() {}
    public static final class Bloc {
        /** Identifiant, nom, genre, groupe de l'onglet, matière sonore. */
        public String id, nom, g, o, s = "metal", pan = "PLAFOND";
        /** Lumière émise (0 à 15) ; solidité. */
        public int l; public float h = 2;
        /** Bac de terre où l'on plante de vraies plantes : « plante », « arbuste » ou « culture » ; vide sinon. */
        public String terre = "";
        /** Boîtes solides, façade vers +z : x0, y0, z0, x1, y1, z1. */
        public double[][] f = {};
        /** On passe au travers ; hauteur d'assise (0 : on ne s'assied pas) ; s'allume et s'éteint d'un clic. */
        public boolean passe, inter; public float assise;
        /** Éclairage : suit l'ambiance de bord (heure, alertes, avaries, A.T.L.A.S.). */
        public boolean eclaire() { return "lumiere".equals(o); }
        int lueur(BlockState s) {
            if (inter && !s.getValue(Meubles.ALLUME)) return 0;
            int m = g.equals("haut") && s.getValue(Meubles.Haut.MOITIE) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER ? l / 2 : l;
            return eclaire() ? fr.wecraft.rebirth.chip.ShipLightBlock.lueur(s, m) : m;
        }
    }
    public static final Map<String, Bloc> TOUS = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<Block>> BLOCS = new LinkedHashMap<>();
    static {
        try (var in = new InputStreamReader(Deco.class.getResourceAsStream("/data/rebirth/deco.json"), StandardCharsets.UTF_8)) {
            Gson g = new Gson(); for (var e : JsonParser.parseReader(in).getAsJsonArray()) { Bloc b = g.fromJson(e, Bloc.class); TOUS.put(b.id, b); }
        } catch (Exception ex) { throw new IllegalStateException("deco.json illisible", ex); }
    }

    public static void register() { for (Bloc b : TOUS.values()) BLOCS.put(b.id, poser(b)); }

    private static SoundType son(String s) {
        return switch (s) { case "tissu" -> SoundType.WOOL; case "verre" -> SoundType.GLASS; case "plante" -> SoundType.AZALEA; case "grille" -> SoundType.CHAIN; case "caoutchouc" -> SoundType.MUD_BRICKS; case "ceramique" -> SoundType.CALCITE; case "plastique" -> SoundType.BAMBOO_WOOD; default -> SoundType.NETHERITE_BLOCK; };
    }
    private static DeferredBlock<Block> poser(Bloc b) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(son(b.s)).strength(b.h, b.h * 4);
        boolean plein = switch (b.g) { case "mur", "sol", "plafond", "guide", "cube", "dalle", "escalier", "lumineux" -> true; default -> false; };
        if (!plein) p.noOcclusion().isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q) -> false).isValidSpawn((s, l, q, t) -> false);
        if (b.passe) p.noCollission();
        if (b.l > 0) p.lightLevel(b.g.equals("lumineux") ? s -> s.getValue(fr.wecraft.rebirth.chip.ShipLightBlock.AMBIANCE).light : b::lueur);
        DeferredBlock<Block> d = ModBlocks.BLOCKS.register(b.id, () -> switch (b.g) {
            case "mur" -> new Habillage.Paroi(p, Habillage.Pan.MUR); case "sol" -> new Habillage.Paroi(p, Habillage.Pan.SOL); case "plafond" -> new Habillage.Paroi(p, Habillage.Pan.PLAFOND); case "lumineux" -> new Habillage.ParoiEclairee(p, Habillage.Pan.valueOf(b.pan)); case "vitre" -> new Habillage.Vitre(p); case "guide" -> new Habillage.Guide(p);
            case "dalle" -> new SlabBlock(p); case "escalier" -> new StairBlock(ModBlocks.PAROI_BORD.get().defaultBlockState(), p); case "cube" -> new Block(p);
            case "axe" -> new Meubles.Axe(p, b); case "colonne" -> new Meubles.Colonne(p, b); case "tuyau" -> new Meubles.Tuyau(p, b); case "garde" -> new Meubles.GardeCorps(p, b);
            case "rang" -> b.terre.isEmpty() ? new Meubles.Rang(p, b) : new Bacs.Rang(p, b); case "rang_mural" -> new Meubles.RangMural(p, b); case "haut" -> new Meubles.Haut(p, b); case "long" -> new Meubles.Long(p, b); case "mural" -> new Meubles.Mural(p, b); case "libre" -> new Meubles.Libre(p, b);
            default -> b.terre.isEmpty() ? new Meubles.Meuble(p, b) : new Bacs.Pot(p, b);
        });
        ModItems.ITEMS.register(b.id, () -> new BlockItem(d.get(), new Item.Properties()));
        return d;
    }

    /** Boîtes du bloc décalées de (dx, dy, dz) pixels, tournées pour cette façade ; ce qui sort de la case est coupé. */
    static VoxelShape forme(Bloc b, double dx, double dy, double dz, Direction f) {
        VoxelShape r = Shapes.empty();
        for (double[] q : b.f) {
            double x0 = Math.max(-8, q[0] + dx), x1 = Math.min(8, q[3] + dx), y0 = Math.max(0, q[1] + dy), y1 = Math.min(16, q[4] + dy), z0 = Math.max(-8, q[2] + dz), z1 = Math.min(8, q[5] + dz); if (x1 - x0 < .05 || y1 - y0 < .05 || z1 - z0 < .05) continue;
            double[] a = switch (f) { case SOUTH -> new double[]{8 + x0, 8 + z0, 8 + x1, 8 + z1}; case EAST -> new double[]{8 + z0, 8 - x1, 8 + z1, 8 - x0}; case WEST -> new double[]{8 - z1, 8 + x0, 8 - z0, 8 + x1}; default -> new double[]{8 - x1, 8 - z1, 8 - x0, 8 - z0}; };
            r = Shapes.or(r, Block.box(a[0], y0, a[1], a[2], y1, a[3]));
        }
        return r.isEmpty() ? Block.box(2, 0, 2, 14, 2, 14) : r.optimize();
    }
}
