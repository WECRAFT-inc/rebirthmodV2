package fr.wecraft.rebirth.deco;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.neoforged.neoforge.common.util.TriState;

/**
 * Bacs et pots de bord : de la terre, et c'est tout. Les plantes qu'on y met sont celles du jeu, jamais des modèles : elles poussent,
 * se coupent et s'accordent à ce qui vit autour. Un bac posé avant ce changement se garnit tout seul d'une vraie plante.
 */
public final class Bacs {
    private Bacs() {}
    /** Vrai : bac d'avant, dont la plante faisait partie du modèle ; il en reçoit une vraie au premier passage du temps. */
    public static final BooleanProperty ANCIEN = BooleanProperty.create("ancien");

    private static BlockState plante(String genre, RandomSource r) {
        return switch (genre) {
            case "culture" -> ((CropBlock) (r.nextInt(3) == 0 ? Blocks.POTATOES : r.nextBoolean() ? Blocks.CARROTS : Blocks.WHEAT)).getStateForAge(7);
            case "arbuste" -> (r.nextBoolean() ? Blocks.AZALEA : Blocks.FLOWERING_AZALEA).defaultBlockState();
            default -> (switch (r.nextInt(6)) { case 0 -> Blocks.OXEYE_DAISY; case 1 -> Blocks.ALLIUM; case 2 -> Blocks.CORNFLOWER; case 3 -> Blocks.AZALEA; default -> Blocks.FERN; }).defaultBlockState();
        };
    }
    private static void garnir(BlockState s, ServerLevel l, BlockPos p, RandomSource r, String genre) {
        BlockPos u = p.above();
        if (l.getBlockState(p.below()).is(s.getBlock())) { l.setBlock(p, plante(genre, r), 3); return; }   // ancienne moitié haute de l'arbuste
        l.setBlock(p, s.setValue(ANCIEN, false), 3); if (l.isEmptyBlock(u)) l.setBlock(u, plante(genre, r), 3);
    }

    public static final class Rang extends Meubles.Rang {
        Rang(Properties p, Deco.Bloc b) { super(p.randomTicks(), b); registerDefaultState(defaultBlockState().setValue(ANCIEN, true)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { super.createBlockStateDefinition(d); d.add(ANCIEN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return super.getStateForPlacement(c).setValue(ANCIEN, false); }
        @Override protected boolean isRandomlyTicking(BlockState s) { return s.getValue(ANCIEN); }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { garnir(s, l, p, r, b.terre); }
        @Override public TriState canSustainPlant(BlockState s, BlockGetter l, BlockPos p, Direction f, BlockState plant) { return f == Direction.UP ? TriState.TRUE : TriState.DEFAULT; }
        @Override public boolean isFertile(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override public boolean onTreeGrow(BlockState s, LevelReader l, BiConsumer<BlockPos, BlockState> f, RandomSource r, BlockPos p, TreeConfiguration c) { return true; }
    }
    public static final class Pot extends Meubles.Meuble {
        Pot(Properties p, Deco.Bloc b) { super(p.randomTicks(), b); registerDefaultState(defaultBlockState().setValue(ANCIEN, true)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { super.createBlockStateDefinition(d); d.add(ANCIEN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return super.getStateForPlacement(c).setValue(ANCIEN, false); }
        @Override protected boolean isRandomlyTicking(BlockState s) { return s.getValue(ANCIEN); }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { garnir(s, l, p, r, b.terre); }
        @Override public TriState canSustainPlant(BlockState s, BlockGetter l, BlockPos p, Direction f, BlockState plant) { return f == Direction.UP ? TriState.TRUE : TriState.DEFAULT; }
        @Override public boolean isFertile(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override public boolean onTreeGrow(BlockState s, LevelReader l, BiConsumer<BlockPos, BlockState> f, RandomSource r, BlockPos p, TreeConfiguration c) { return true; }
    }

    /**
     * Un vrai arbre dans un parterre de 5 × 5 posé sur le sol : bordure de bord, mousse au milieu. Rien n'est creusé, la coque reste entière.
     * Le chêne prend la place qu'il trouve ; sous un plafond trop bas, il reste une azalée en fleur.
     */
    public static void arbre(ServerLevel l, BlockPos c) {
        BlockState bord = Deco.BLOCS.get("dalle_bord").get().defaultBlockState();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos q = c.offset(x, 0, z); if (!l.getBlockState(q).canBeReplaced()) continue;
            l.setBlock(q, Math.max(Math.abs(x), Math.abs(z)) == 2 ? bord : x == 0 && z == 0 ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState(), 3);
        }
        var reg = l.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE); BlockPos u = c.above();
        for (var k : java.util.List.of(TreeFeatures.FANCY_OAK, TreeFeatures.OAK)) for (int i = 0; i < 4; i++) if (reg.getOrThrow(k).place(l, l.getChunkSource().getGenerator(), l.random, u)) return;
        l.setBlock(u, Blocks.FLOWERING_AZALEA.defaultBlockState(), 3);
    }
}
