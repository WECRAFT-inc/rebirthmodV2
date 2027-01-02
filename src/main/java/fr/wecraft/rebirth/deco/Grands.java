package fr.wecraft.rebirth.deco;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.giant.GiantCoreBlock;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Grandes pièces de décor : turbines, silos, éolienne, grand arbre… Elles tiennent plusieurs blocs, bougent et s'éclairent, mais ne font
 * rien marcher et ne consomment rien. Un clic les arrête ou les remet en route. Tout vient de data/rebirth/grands.json (tools/kit/giants5.py).
 */
public final class Grands {
    private Grands() {}
    public static final class Fiche {
        public final String id, nom, son; public final GiantSpec spec;
        /** Volume solide de chaque case, pour les quatre façades (rang : Direction.get2DDataValue). */
        private final Map<Long, VoxelShape[]> formes = new HashMap<>();
        Fiche(JsonObject o) {
            id = o.get("id").getAsString(); nom = o.get("nom").getAsString(); son = o.get("son").getAsString(); spec = new GiantSpec(id, o.get("w").getAsInt(), o.get("h").getAsInt(), o.get("d").getAsInt());
            for (var e : o.getAsJsonObject("formes").entrySet()) {
                String[] k = e.getKey().split(","); JsonArray a = e.getValue().getAsJsonArray(); double[] q = new double[6]; for (int i = 0; i < 6; i++) q[i] = a.get(i).getAsDouble();
                VoxelShape[] v = new VoxelShape[4]; for (Direction d : Direction.Plane.HORIZONTAL) v[d.get2DDataValue()] = tourner(q, d);
                formes.put(cle(Integer.parseInt(k[0]), Integer.parseInt(k[1]), Integer.parseInt(k[2])), v);
            }
        }
        private static long cle(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
        private static VoxelShape tourner(double[] q, Direction f) {
            return switch (f) {
                case WEST -> Block.box(16 - q[5], q[1], q[0], 16 - q[2], q[4], q[3]);
                case NORTH -> Block.box(16 - q[3], q[1], 16 - q[5], 16 - q[0], q[4], 16 - q[2]);
                case EAST -> Block.box(q[2], q[1], 16 - q[3], q[5], q[4], 16 - q[0]);
                default -> Block.box(q[0], q[1], q[2], q[3], q[4], q[5]);
            };
        }
        VoxelShape forme(Direction f, int x, int y, int z) { VoxelShape[] v = formes.get(cle(x, y, z)); return v == null ? Shapes.empty() : v[f.get2DDataValue()]; }
        int lueur() { return switch (id) { case "grand_planetaire", "grand_aquarium" -> 12; case "grand_monument", "grand_sommeil" -> 9; case "grand_calcul", "grand_arbre" -> 7; default -> 4; }; }
        SoundType matiere() { return switch (id) { case "grand_arbre" -> SoundType.AZALEA; case "grand_aquarium" -> SoundType.GLASS; default -> SoundType.NETHERITE_BLOCK; }; }
    }
    public static final Map<String, Fiche> TOUS = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<Bloc>> BLOCS = new LinkedHashMap<>();
    static {
        try (var in = new InputStreamReader(Grands.class.getResourceAsStream("/data/rebirth/grands.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonArray()) { Fiche f = new Fiche(e.getAsJsonObject()); TOUS.put(f.id, f); }
        } catch (Exception ex) { throw new IllegalStateException("grands.json illisible", ex); }
    }
    public static void register() {
        for (Fiche f : TOUS.values()) {
            DeferredBlock<Bloc> d = ModBlocks.BLOCKS.register(f.id, () -> new Bloc(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 12f).sound(f.matiere()).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).lightLevel(s -> f.lueur()), f));
            BLOCS.put(f.id, d); ModItems.ITEMS.register(f.id, () -> new Objet(d.get(), f));
        }
    }
    public static List<Block> blocs() { return BLOCS.values().stream().map(b -> (Block) b.get()).toList(); }

    public static final class Bloc extends GiantCoreBlock {
        public final Fiche fiche;
        Bloc(Properties p, Fiche f) { super(p, f.spec, () -> ModBlockEntities.GRAND_DECO.get(), Decor::new); fiche = f; }
        @Override public VoxelShape forme(BlockState s, int lx, int ly, int lz) { return fiche.forme(s.getValue(FACING), lx, ly, lz); }
    }
    public static final class Objet extends BlockItem {
        private final Fiche f;
        Objet(Block b, Fiche f) { super(b, new Item.Properties().stacksTo(16)); this.f = f; }
        @Override public void appendHoverText(ItemStack st, TooltipContext c, List<Component> t, TooltipFlag g) {
            t.add(Component.literal(f.spec.w() + " × " + f.spec.h() + " × " + f.spec.d() + " blocs (largeur, hauteur, profondeur)").withStyle(ChatFormatting.DARK_AQUA));
            t.add(Component.literal(f.id.equals("grand_arbre") ? "Un vrai chêne, dans un parterre posé au sol." : "Décor : ne consomme rien. Clic : arrêt ou marche.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
    public static final class Decor extends GiantCoreBlockEntity {
        private boolean marche = true;
        public Decor(BlockPos p, BlockState s) { super(ModBlockEntities.GRAND_DECO.get(), p, s); }
        private Fiche fiche() { return ((Bloc) getBlockState().getBlock()).fiche; }
        @Override public GiantSpec spec() { return fiche().spec; }
        @Nullable @Override public String runSound() { String s = fiche().son; return s.isEmpty() ? null : s; }
        /** Le grand arbre est un vrai arbre : sitôt posé (ou retrouvé dans un ancien monde), le modèle laisse place à du bois et des feuilles. */
        private void pousser(ServerLevel l) {
            BlockPos c = worldPosition.relative(facing().getOpposite(), spec().d() / 2); l.removeBlock(worldPosition, false);
            l.getServer().execute(() -> Bacs.arbre(l, c));
        }
        @Override protected void serverTick(ServerLevel l) { if (fiche().id.equals("grand_arbre")) { pousser(l); return; } running = marche; intensity = marche ? 1 : 0; }
        @Override protected void info(List<Component> l) {}
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            marche = !marche; setChanged(); level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, marche ? 1.2f : 0.8f);
            p.displayClientMessage(Component.literal(fiche().nom + (marche ? " : en marche" : " : à l'arrêt")).withStyle(marche ? ChatFormatting.AQUA : ChatFormatting.GRAY), true); return InteractionResult.CONSUME;
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putBoolean("arret", !marche); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); marche = !t.getBoolean("arret"); }
    }
}
