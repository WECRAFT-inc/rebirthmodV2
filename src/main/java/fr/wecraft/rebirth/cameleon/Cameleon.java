package fr.wecraft.rebirth.cameleon;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.extensions.IBlockExtension;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Blocs caméléons : des formes fines (dalle debout, panneau, marche, poutre, pente, coin…) qui prennent l'aspect du bloc plein qu'on leur
 * présente. Ils en prennent aussi le son et la lumière. Le bloc montré n'est pas consommé ; accroupi, main vide, on l'enlève.
 */
public interface Cameleon extends EntityBlock, IBlockExtension {
    Map<String, DeferredBlock<Block>> TOUS = new LinkedHashMap<>();
    DirectionProperty FACING = BlockStateProperties.FACING, COTE = BlockStateProperties.HORIZONTAL_FACING;
    EnumProperty<Direction.Axis> AXE = BlockStateProperties.AXIS; EnumProperty<Half> MOITIE = BlockStateProperties.HALF;
    IntegerProperty COIN = IntegerProperty.create("coin", 0, 7), COUCHES = BlockStateProperties.LAYERS;

    @Nullable @Override default BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CameleonBlockEntity(p, s); }
    /** L'état du bloc montré, ou null. */
    @Nullable static BlockState matiere(BlockGetter l, BlockPos p) { return l.getBlockEntity(p) instanceof CameleonBlockEntity b ? b.matiere() : null; }
    @Override default boolean hasDynamicLightEmission(BlockState s) { return true; }
    @Override default int getLightEmission(BlockState s, BlockGetter l, BlockPos p) { BlockState m = matiere(l, p); return m == null ? 0 : m.getLightEmission(); }
    @Override default SoundType getSoundType(BlockState s, LevelReader l, BlockPos p, @Nullable Entity e) { BlockState m = matiere(l, p); return m == null ? SoundType.NETHERITE_BLOCK : m.getSoundType(); }

    /* ======================================================== les formes */

    static VoxelShape tranche(Direction d, double e) {
        return switch (d) { case DOWN -> Block.box(0, 0, 0, 16, e, 16); case UP -> Block.box(0, 16 - e, 0, 16, 16, 16); case NORTH -> Block.box(0, 0, 0, 16, 16, e); case SOUTH -> Block.box(0, 0, 16 - e, 16, 16, 16); case WEST -> Block.box(0, 0, 0, e, 16, 16); default -> Block.box(16 - e, 0, 0, 16, 16, 16); };
    }
    static VoxelShape barre(Direction.Axis a, double r) { double x = 8 - r, y = 8 + r; return switch (a) { case X -> Block.box(0, x, x, 16, y, y); case Y -> Block.box(x, 0, x, y, 16, y); default -> Block.box(x, x, 0, y, y, 16); }; }
    static VoxelShape marche(Direction d, Half h) { VoxelShape v = tranche(d, 8); return net.minecraft.world.phys.shapes.Shapes.join(v, h == Half.BOTTOM ? Block.box(0, 0, 0, 16, 8, 16) : Block.box(0, 8, 0, 16, 16, 16), net.minecraft.world.phys.shapes.BooleanOp.AND); }
    /** Pente : pour le corps, huit gradins ; le dessin, lui, est lisse. */
    static VoxelShape pente(Direction d, Half h) { VoxelShape v = Shapes.empty(); for (int i = 0; i < 8; i++) { double e = 16 - 2 * i; VoxelShape t = tranche(d, e); v = Shapes.or(v, Shapes.join(t, h == Half.BOTTOM ? Block.box(0, 2 * i, 0, 16, 2 * i + 2, 16) : Block.box(0, 14 - 2 * i, 0, 16, 16 - 2 * i, 16), net.minecraft.world.phys.shapes.BooleanOp.AND)); } return v.optimize(); }

    /** Forme simple : son volume et sa pose ne dépendent que de quelques propriétés. */
    class Forme extends Block implements Cameleon {
        public final String genre; private final Map<BlockState, VoxelShape> formes = new java.util.IdentityHashMap<>();
        private static String enCours;
        private static Properties note(Properties p, String g) { enCours = g; return p; }
        public Forme(Properties p, String genre) {
            super(note(p, genre)); this.genre = genre; BlockState s = stateDefinition.any(); if (s.hasProperty(MOITIE)) s = s.setValue(MOITIE, Half.BOTTOM); if (s.hasProperty(AXE)) s = s.setValue(AXE, Direction.Axis.Y); if (s.hasProperty(FACING)) s = s.setValue(FACING, Direction.DOWN); registerDefaultState(s);
            for (BlockState q : stateDefinition.getPossibleStates()) formes.put(q, forme(q));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) {
            switch (enCours) { case "dalle", "panneau", "plaque" -> d.add(FACING); case "poutre", "tige" -> d.add(AXE); case "marche", "pente" -> d.add(COTE, MOITIE); case "coin" -> d.add(COIN); case "couche" -> d.add(COUCHES); default -> {} }
        }
        private VoxelShape forme(BlockState s) {
            return switch (genre) {
                case "dalle" -> tranche(s.getValue(FACING), 8); case "panneau" -> tranche(s.getValue(FACING), 3); case "plaque" -> tranche(s.getValue(FACING), 1); case "poutre" -> barre(s.getValue(AXE), 4); case "tige" -> barre(s.getValue(AXE), 2);
                case "marche" -> marche(s.getValue(COTE), s.getValue(MOITIE)); case "pente" -> pente(s.getValue(COTE), s.getValue(MOITIE)); case "couche" -> Block.box(0, 0, 0, 16, 2 * s.getValue(COUCHES), 16);
                case "coin" -> { int c = s.getValue(COIN); double x = (c & 1) * 8, y = (c >> 1 & 1) * 8, z = (c >> 2 & 1) * 8; yield Block.box(x, y, z, x + 8, y + 8, z + 8); } default -> Shapes.block();
            };
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return formes.getOrDefault(s, Shapes.block()); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState(); Vec3 v = c.getClickLocation().subtract(Vec3.atLowerCornerOf(c.getClickedPos())); Direction f = c.getClickedFace(); boolean haut = f == Direction.DOWN || f != Direction.UP && v.y > 0.5;
            switch (genre) {
                case "dalle", "panneau", "plaque" -> s = s.setValue(FACING, c.isSecondaryUseActive() ? c.getNearestLookingDirection() : f.getOpposite());
                case "poutre", "tige" -> s = s.setValue(AXE, f.getAxis()); case "marche", "pente" -> s = s.setValue(COTE, c.getHorizontalDirection()).setValue(MOITIE, haut ? Half.TOP : Half.BOTTOM);
                case "coin" -> { Vec3 q = v.subtract(Vec3.atLowerCornerOf(f.getNormal()).scale(-0.01)); s = s.setValue(COIN, (q.x > 0.5 ? 1 : 0) | (q.y > 0.5 ? 2 : 0) | (q.z > 0.5 ? 4 : 0)); }
                case "couche" -> { BlockState ici = c.getLevel().getBlockState(c.getClickedPos()); if (ici.is(this)) return ici.setValue(COUCHES, Math.min(8, ici.getValue(COUCHES) + 1)); s = s.setValue(COUCHES, 1); } default -> {}
            }
            return s;
        }
        @Override protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) { return genre.equals("couche") && c.getItemInHand().is(asItem()) && s.getValue(COUCHES) < 8 && (!c.replacingClickedOnBlock() || c.getClickedFace() == Direction.UP) || super.canBeReplaced(s, c); }
        @Override protected BlockState rotate(BlockState s, Rotation r) {
            if (s.hasProperty(FACING)) return s.setValue(FACING, r.rotate(s.getValue(FACING))); if (s.hasProperty(COTE)) return s.setValue(COTE, r.rotate(s.getValue(COTE)));
            if (s.hasProperty(AXE) && (r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90)) return switch (s.getValue(AXE)) { case X -> s.setValue(AXE, Direction.Axis.Z); case Z -> s.setValue(AXE, Direction.Axis.X); default -> s; };
            if (s.hasProperty(COIN)) { int c = s.getValue(COIN), x = c & 1, y = c & 2, z = c >> 2 & 1; for (int i = 0; i < r.ordinal(); i++) { int t = x; x = 1 - z; z = t; } return s.setValue(COIN, x | y | z << 2); } return s;
        }
        @Override protected BlockState mirror(BlockState s, Mirror m) { if (s.hasProperty(COIN)) { int c = s.getValue(COIN); return s.setValue(COIN, m == Mirror.LEFT_RIGHT ? c ^ 4 : m == Mirror.FRONT_BACK ? c ^ 1 : c); } return s.hasProperty(FACING) ? s.setValue(FACING, m.mirror(s.getValue(FACING))) : s.hasProperty(COTE) ? s.setValue(COTE, m.mirror(s.getValue(COTE))) : s; }
        @Override protected boolean useShapeForLightOcclusion(BlockState s) { return !genre.equals("cube"); }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return genre.equals("cube") ? super.getShadeBrightness(s, l, p) : 1; }
    }
    class Escalier extends StairBlock implements Cameleon { public Escalier(BlockState b, Properties p) { super(b, p); } }
    class Muret extends WallBlock implements Cameleon { public Muret(Properties p) { super(p); } }
    class Barriere extends FenceBlock implements Cameleon { public Barriere(Properties p) { super(p); } }
    class Trappe extends TrapDoorBlock implements Cameleon { public Trappe(Properties p) { super(BlockSetType.OAK, p); } }

    String[][] LISTE = {{"cube", "Bloc caméléon"}, {"dalle", "Dalle caméléon"}, {"panneau", "Panneau caméléon"}, {"plaque", "Plaque fine caméléon"}, {"marche", "Marche caméléon"}, {"pente", "Pente caméléon"}, {"escalier", "Escalier caméléon"}, {"coin", "Petit cube caméléon"}, {"poutre", "Poutre caméléon"}, {"tige", "Tige caméléon"}, {"couche", "Couche caméléon"}, {"muret", "Muret caméléon"}, {"barriere", "Barrière caméléon"}, {"trappe", "Trappe caméléon"}};
    static void register() {
        for (String[] q : LISTE) {
            Function<BlockBehaviour.Properties, Block> f = switch (q[0]) { case "escalier" -> p -> new Escalier(ModBlocks.PAROI_BORD.get().defaultBlockState(), p); case "muret" -> Muret::new; case "barriere" -> Barriere::new; case "trappe" -> Trappe::new; default -> p -> new Forme(p, q[0]); };
            DeferredBlock<Block> d = ModBlocks.BLOCKS.register("cameleon_" + q[0], () -> f.apply(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2f, 12f).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));
            TOUS.put(q[0], d); ModItems.ITEMS.register("cameleon_" + q[0], () -> new BlockItem(d.get(), new Item.Properties()) {
                @Override public void appendHoverText(ItemStack st, TooltipContext c, List<Component> t, TooltipFlag g) { t.add(Component.literal("Clic avec un bloc plein : il en prend l'aspect.").withStyle(ChatFormatting.DARK_AQUA)); t.add(Component.literal("Accroupi, main vide : il l'oublie.").withStyle(ChatFormatting.DARK_GRAY)); }
            });
        }
    }
    static Block[] blocs() { return TOUS.values().stream().map(DeferredBlock::get).toArray(Block[]::new); }

    /* ======================================================== l'habiller */

    class Gestes {
        /** Un bloc plein qu'un caméléon peut montrer : un cube entier, sans entité. */
        @Nullable static BlockState montrable(Level l, BlockPos p, ItemStack st, PlayerInteractEvent.RightClickBlock e) {
            if (!(st.getItem() instanceof BlockItem b) || b.getBlock() instanceof Cameleon) return null; BlockState s = b.getBlock().getStateForPlacement(new BlockPlaceContext(l, e.getEntity(), e.getHand(), st, e.getHitVec()));
            if (s == null) s = b.getBlock().defaultBlockState(); return s.hasBlockEntity() || !Block.isShapeFullBlock(s.getShape(l, p)) ? null : s;
        }
        @SubscribeEvent public static void onUse(PlayerInteractEvent.RightClickBlock e) {
            Level l = e.getLevel(); BlockPos p = e.getPos(); Player j = e.getEntity(); if (!(l.getBlockState(p).getBlock() instanceof Cameleon) || !(l.getBlockEntity(p) instanceof CameleonBlockEntity b) || j.isSpectator() || !j.mayBuild()) return;
            ItemStack st = e.getItemStack(); BlockState m = b.matiere();
            if (st.isEmpty()) { if (!j.isShiftKeyDown() || m == null || e.getHand() != InteractionHand.MAIN_HAND) return; if (!l.isClientSide) b.montrer(null); }
            else { BlockState n = montrable(l, p, st, e); if (n == null || n == m || m != null && !j.isShiftKeyDown()) return; if (!l.isClientSide) b.montrer(n); m = n; }   // déjà habillé : le clic pose normalement, accroupi il change l'aspect
            SoundType s = m.getSoundType(); l.playSound(j, p, s.getPlaceSound(), SoundSource.BLOCKS, (s.getVolume() + 1) / 2, s.getPitch() * 0.9f); e.setCancellationResult(InteractionResult.sidedSuccess(l.isClientSide)); e.setCanceled(true);
        }
    }
}
