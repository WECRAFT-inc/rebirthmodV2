package fr.wecraft.rebirth.deco;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.bridge.SeatEntity;
import fr.wecraft.rebirth.chip.ShipLightBlock;
import fr.wecraft.rebirth.chip.ShipLights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Comportements de la déco : ce qui se tourne, ce qui se raccorde à ses voisins, ce qui s'allume, ce sur quoi on s'assied. */
public final class Meubles {
    private Meubles() {}
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty GAUCHE = BooleanProperty.create("gauche"), DROITE = BooleanProperty.create("droite"), ALLUME = BooleanProperty.create("allume");
    /** Bloc où l'on peut s'asseoir : l'assise disparaît avec lui. */
    public interface Siege { float assise(); }

    /** Meuble posé au sol, façade vers celui qui le pose. */
    public static class Meuble extends Block implements Siege {
        protected final Deco.Bloc b;
        private final Map<Direction, VoxelShape> formes = new EnumMap<>(Direction.class);
        private static Deco.Bloc enCours;
        private static Properties note(Properties p, Deco.Bloc b) { enCours = b; return p; }
        public Meuble(Properties p, Deco.Bloc b) {
            super(note(p, b)); this.b = b; BlockState s = stateDefinition.any(); if (s.hasProperty(FACING)) s = s.setValue(FACING, Direction.NORTH); if (s.hasProperty(ALLUME)) s = s.setValue(ALLUME, true); if (s.hasProperty(ShipLightBlock.AMBIANCE)) s = s.setValue(ShipLightBlock.AMBIANCE, ShipLightBlock.Ambiance.JOUR); registerDefaultState(s);
            for (Direction d : Direction.Plane.HORIZONTAL) formes.put(d, Deco.forme(b, 0, 0, 0, d));
        }
        @Override public float assise() { return b.assise; }
        /** L'ajout de l'interrupteur dépend du bloc, que le constructeur parent ne connaît pas encore. */
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(FACING); if (enCours != null && enCours.inter) d.add(ALLUME); if (enCours != null && enCours.eclaire()) d.add(ShipLightBlock.AMBIANCE); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean m) { super.onPlace(s, l, p, old, m); ShipLights.pose(s, l, p, old); }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean m) { ShipLights.retire(s, l, p, now); super.onRemove(s, l, p, now, m); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return formes.get(s.getValue(FACING)); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
            if (b.assise > 0 && !j.isShiftKeyDown()) { if (!l.isClientSide) SeatEntity.asseoir(l, p, j, s.getValue(FACING), b.assise / 16); return InteractionResult.sidedSuccess(l.isClientSide); }
            if (b.inter) { if (!l.isClientSide) { l.setBlock(p, s.cycle(ALLUME), 3); l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, s.getValue(ALLUME) ? 0.9f : 1.3f); } return InteractionResult.sidedSuccess(l.isClientSide); }
            return InteractionResult.PASS;
        }
    }

    /** Accroché à un mur : façade du côté où l'on a cliqué. */
    public static class Mural extends Meuble {
        public Mural(Properties p, Deco.Bloc b) { super(p, b); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { Direction f = c.getClickedFace(); return defaultBlockState().setValue(FACING, f.getAxis().isHorizontal() ? f : c.getHorizontalDirection().getOpposite()); }
        @Override public boolean isLadder(BlockState s, LevelReader l, BlockPos p, LivingEntity e) { return b.id.startsWith("echelle"); }
    }

    /** Se prolonge avec les mêmes blocs posés à sa gauche et à sa droite : joues, pieds et coins ne se montrent qu'aux deux bouts. */
    public static class Rang extends Meuble {
        public Rang(Properties p, Deco.Bloc b) { super(p, b); registerDefaultState(defaultBlockState().setValue(GAUCHE, false).setValue(DROITE, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { super.createBlockStateDefinition(d); d.add(GAUCHE, DROITE); }
        private BlockState regler(BlockState s, LevelAccessor l, BlockPos p) { Direction f = s.getValue(FACING), d = f.getCounterClockWise(); return s.setValue(DROITE, suite(s, l.getBlockState(p.relative(d)))).setValue(GAUCHE, suite(s, l.getBlockState(p.relative(d.getOpposite())))); }
        private boolean suite(BlockState s, BlockState v) { return v.is(this) && v.getValue(FACING) == s.getValue(FACING); }
        protected BlockState place(BlockPlaceContext c) { return super.getStateForPlacement(c); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = place(c); LevelAccessor l = c.getLevel(); BlockPos p = c.getClickedPos();   // dans l'alignement d'un voisin, on prend son sens
            if (!c.isSecondaryUseActive()) for (Direction d : Direction.Plane.HORIZONTAL) { BlockState v = l.getBlockState(p.relative(d)); if (v.is(this) && v.getValue(FACING).getAxis() != d.getAxis()) { s = s.setValue(FACING, v.getValue(FACING)); break; } }
            return regler(s, l, p);
        }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { return d.getAxis().isHorizontal() ? regler(s, l, p) : s; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return super.rotate(s, r); }
    }
    public static class RangMural extends Rang {
        public RangMural(Properties p, Deco.Bloc b) { super(p, b); }
        @Override protected BlockState place(BlockPlaceContext c) { Direction f = c.getClickedFace(); return defaultBlockState().setValue(FACING, f.getAxis().isHorizontal() ? f : c.getHorizontalDirection().getOpposite()); }
    }

    /** Deux blocs de haut : le bas porte le modèle entier. */
    public static class Haut extends Meuble {
        public static final EnumProperty<DoubleBlockHalf> MOITIE = BlockStateProperties.DOUBLE_BLOCK_HALF;
        private final Map<Direction, VoxelShape> hauts = new EnumMap<>(Direction.class);
        public Haut(Properties p, Deco.Bloc b) { super(p, b); registerDefaultState(defaultBlockState().setValue(MOITIE, DoubleBlockHalf.LOWER)); for (Direction d : Direction.Plane.HORIZONTAL) hauts.put(d, Deco.forme(b, 0, -16, 0, d)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { super.createBlockStateDefinition(d); d.add(MOITIE); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockPos u = c.getClickedPos().above(); return u.getY() < c.getLevel().getMaxBuildHeight() && c.getLevel().getBlockState(u).canBeReplaced(c) ? super.getStateForPlacement(c) : null; }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) { l.setBlock(p.above(), s.setValue(MOITIE, DoubleBlockHalf.UPPER), 3); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(MOITIE) == DoubleBlockHalf.LOWER ? super.getShape(s, l, p, c) : hauts.get(s.getValue(FACING)); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) {
            boolean bas = s.getValue(MOITIE) == DoubleBlockHalf.LOWER; return d == (bas ? Direction.UP : Direction.DOWN) && !(n.is(this) && n.getValue(MOITIE) != s.getValue(MOITIE)) ? Blocks.AIR.defaultBlockState() : s;
        }
        @Override public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) {   // en créatif, la moitié du bas ne doit rien lâcher
            if (!l.isClientSide && j.isCreative() && s.getValue(MOITIE) == DoubleBlockHalf.UPPER && l.getBlockState(p.below()).is(this)) l.setBlock(p.below(), Blocks.AIR.defaultBlockState(), 35); return super.playerWillDestroy(l, p, s, j);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) { return s.getValue(MOITIE) == DoubleBlockHalf.LOWER ? super.useWithoutItem(s, l, p, j, h) : InteractionResult.PASS; }
    }

    /** Deux blocs de long, le pied devant soi, la tête plus loin. */
    public static class Long extends Meuble {
        public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
        private final Map<Direction, VoxelShape> tetes = new EnumMap<>(Direction.class);
        public Long(Properties p, Deco.Bloc b) { super(p, b); registerDefaultState(defaultBlockState().setValue(PART, BedPart.FOOT)); for (Direction d : Direction.Plane.HORIZONTAL) tetes.put(d, Deco.forme(b, 0, 0, 16, d)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { super.createBlockStateDefinition(d); d.add(PART); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return c.getLevel().getBlockState(c.getClickedPos().relative(c.getHorizontalDirection())).canBeReplaced(c) ? super.getStateForPlacement(c) : null; }
        private static Direction autre(BlockState s) { return s.getValue(PART) == BedPart.FOOT ? s.getValue(FACING).getOpposite() : s.getValue(FACING); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) { l.setBlock(p.relative(autre(s)), s.setValue(PART, BedPart.HEAD), 3); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(PART) == BedPart.FOOT ? super.getShape(s, l, p, c) : tetes.get(s.getValue(FACING)); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { return d == autre(s) && !(n.is(this) && n.getValue(PART) != s.getValue(PART)) ? Blocks.AIR.defaultBlockState() : s; }
        @Override public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) { if (!l.isClientSide && j.isCreative() && s.getValue(PART) == BedPart.HEAD && l.getBlockState(p.relative(autre(s))).is(this)) l.setBlock(p.relative(autre(s)), Blocks.AIR.defaultBlockState(), 35); return super.playerWillDestroy(l, p, s, j); }
    }

    /** Poutres, gaines, conduites : couchées ou debout, dans l'axe de la face visée. */
    public static class Axe extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
        private final VoxelShape x, y, z;
        public Axe(Properties p, Deco.Bloc b) {   // modèle debout ; on le couche
            super(p); registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y)); double[] q = b.f[0]; double r = Math.max(Math.max(-q[0], q[3]), Math.max(-q[2], q[5])); r = Math.min(8, r);
            y = Block.box(8 - r, 0, 8 - r, 8 + r, 16, 8 + r); x = Block.box(0, 8 - r, 8 - r, 16, 8 + r, 8 + r); z = Block.box(8 - r, 8 - r, 0, 8 + r, 8 + r, 16);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(AXIS); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(AXIS, c.getClickedFace().getAxis()); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (s.getValue(AXIS)) { case X -> x; case Y -> y; default -> z; }; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { Direction.Axis a = s.getValue(AXIS); return a == Direction.Axis.Y || r == Rotation.NONE || r == Rotation.CLOCKWISE_180 ? s : s.setValue(AXIS, a == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X); }
    }

    /** Colonne : sa base et son chapiteau n'apparaissent qu'à ses deux bouts. */
    public static class Colonne extends Block {
        public static final BooleanProperty HAUT = BooleanProperty.create("haut"), BAS = BooleanProperty.create("bas");
        private final VoxelShape f;
        public Colonne(Properties p, Deco.Bloc b) { super(p); registerDefaultState(stateDefinition.any().setValue(HAUT, false).setValue(BAS, false)); f = Deco.forme(b, 0, 0, 0, Direction.NORTH); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(HAUT, BAS); }
        private BlockState regler(BlockState s, LevelAccessor l, BlockPos p) { return s.setValue(HAUT, l.getBlockState(p.above()).is(this)).setValue(BAS, l.getBlockState(p.below()).is(this)); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return regler(defaultBlockState(), c.getLevel(), c.getClickedPos()); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { return regler(s, l, p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return f; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    }

    /** Conduite qui se raccorde d'elle-même dans les six directions ; seule, elle suit la face visée. */
    public static class Tuyau extends Block {
        static final Map<Direction, BooleanProperty> COTES = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
        private final VoxelShape[] formes = new VoxelShape[64];
        public Tuyau(Properties p, Deco.Bloc b) {
            super(p); BlockState s = stateDefinition.any(); for (var c : COTES.values()) s = s.setValue(c, false); registerDefaultState(s); double r = Math.min(8, b.f[0][3]), a = 8 - r, z = 8 + r;
            for (int i = 0; i < 64; i++) { VoxelShape v = Block.box(a, a, a, z, z, z); for (Direction d : Direction.values()) if ((i & 1 << d.ordinal()) != 0) v = Shapes.or(v, switch (d) { case DOWN -> Block.box(a, 0, a, z, a, z); case UP -> Block.box(a, z, a, z, 16, z); case NORTH -> Block.box(a, a, 0, z, z, a); case SOUTH -> Block.box(a, a, z, z, z, 16); case WEST -> Block.box(0, a, a, a, z, z); default -> Block.box(z, a, a, 16, z, z); }); formes[i] = v; }
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN); }
        private boolean suite(LevelAccessor l, BlockPos p, Direction d) { return l.getBlockState(p.relative(d)).is(this); }
        private static int nombre(BlockState s) { int n = 0; for (var c : COTES.values()) if (s.getValue(c)) n++; return n; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState(); for (Direction d : Direction.values()) s = s.setValue(COTES.get(d), suite(c.getLevel(), c.getClickedPos(), d)); Direction f = c.getClickedFace();
            if (nombre(s) == 0) s = s.setValue(COTES.get(f), true).setValue(COTES.get(f.getOpposite()), true); else if (nombre(s) == 1) for (Direction d : Direction.values()) if (suite(c.getLevel(), c.getClickedPos(), d)) s = s.setValue(COTES.get(d.getOpposite()), true); return s;
        }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) {
            boolean v = n.is(this); if (v == s.getValue(COTES.get(d))) return s; if (!v) return nombre(s) > 2 ? s.setValue(COTES.get(d), false) : s;   // un tronçon garde ses deux bouts
            BlockState t = s.setValue(COTES.get(d), true); for (Direction e : Direction.values()) if (e != d && t.getValue(COTES.get(e)) && !suite(l, p, e)) { boolean droit = e == d.getOpposite() && nombre(t) == 2; if (!droit) t = t.setValue(COTES.get(e), false); } if (nombre(t) == 1) t = t.setValue(COTES.get(d.getOpposite()), true); return t;
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { int i = 0; for (Direction d : Direction.values()) if (s.getValue(COTES.get(d))) i |= 1 << d.ordinal(); return formes[i]; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { BlockState n = s; for (Direction d : Direction.Plane.HORIZONTAL) n = n.setValue(COTES.get(r.rotate(d)), s.getValue(COTES.get(d))); return n; }
    }

    /** Garde-corps au bord de la case : chaque clic avec l'objet en ajoute un côté. */
    public static class GardeCorps extends Block {
        private final VoxelShape[] vues = new VoxelShape[16], corps = new VoxelShape[16];
        public GardeCorps(Properties p, Deco.Bloc b) {
            super(p); BlockState s = stateDefinition.any(); for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(Tuyau.COTES.get(d), d == Direction.NORTH); registerDefaultState(s);
            for (int i = 0; i < 16; i++) { VoxelShape v = Shapes.empty(), c = Shapes.empty(); for (Direction d : Direction.Plane.HORIZONTAL) if ((i & 1 << d.get2DDataValue()) != 0) { v = Shapes.or(v, Deco.forme(b, 0, 0, 0, d)); c = Shapes.or(c, bord(d)); } vues[i] = v.isEmpty() ? Shapes.block() : v; corps[i] = c; }
        }
        private static VoxelShape bord(Direction d) { return switch (d) { case NORTH -> Block.box(0, 0, 0, 16, 24, 2); case SOUTH -> Block.box(0, 0, 14, 16, 24, 16); case WEST -> Block.box(0, 0, 0, 2, 24, 16); default -> Block.box(14, 0, 0, 16, 24, 16); }; }
        private static int masque(BlockState s) { int i = 0; for (Direction d : Direction.Plane.HORIZONTAL) if (s.getValue(Tuyau.COTES.get(d))) i |= 1 << d.get2DDataValue(); return i; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST); }
        /** Côté le plus proche du point visé, ou celui vers lequel on regarde. */
        private static Direction cote(BlockPlaceContext c) { var v = c.getClickLocation().subtract(c.getClickedPos().getCenter()); return Math.max(Math.abs(v.x), Math.abs(v.z)) < 0.2 || c.getClickedFace().getAxis().isHorizontal() ? c.getHorizontalDirection() : Direction.getNearest(v.x, 0, v.z); }
        @Override protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) { return !c.isSecondaryUseActive() && c.getItemInHand().is(asItem()) && !s.getValue(Tuyau.COTES.get(cote(c))); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockState a = c.getLevel().getBlockState(c.getClickedPos()); Direction d = cote(c); return a.is(this) ? a.setValue(Tuyau.COTES.get(d), true) : defaultBlockState().setValue(BlockStateProperties.NORTH, false).setValue(Tuyau.COTES.get(d), true); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return vues[masque(s)]; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return corps[masque(s)]; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { BlockState n = s; for (Direction d : Direction.Plane.HORIZONTAL) n = n.setValue(Tuyau.COTES.get(r.rotate(d)), s.getValue(Tuyau.COTES.get(d))); return n; }
    }

    /** Se fixe sur n'importe quelle face : sol, mur ou plafond. Modèle debout sur le sol. */
    public static class Libre extends Block {
        public static final DirectionProperty FACE = BlockStateProperties.FACING;
        private final Map<Direction, VoxelShape> formes = new EnumMap<>(Direction.class); private final Deco.Bloc b; private static Deco.Bloc enCours;
        private static Properties note(Properties p, Deco.Bloc b) { enCours = b; return p; }
        public Libre(Properties p, Deco.Bloc b) {
            super(note(p, b)); this.b = b; BlockState s = stateDefinition.any().setValue(FACE, Direction.UP); if (s.hasProperty(ALLUME)) s = s.setValue(ALLUME, true); if (s.hasProperty(ShipLightBlock.AMBIANCE)) s = s.setValue(ShipLightBlock.AMBIANCE, ShipLightBlock.Ambiance.JOUR); registerDefaultState(s); double[] q = b.f[0]; double r = Math.min(8, Math.max(q[3], q[5])), h = Math.min(16, q[4]), a = 8 - r, z = 8 + r;
            formes.put(Direction.UP, Block.box(a, 0, a, z, h, z)); formes.put(Direction.DOWN, Block.box(a, 16 - h, a, z, 16, z)); formes.put(Direction.NORTH, Block.box(a, a, 16 - h, z, z, 16)); formes.put(Direction.SOUTH, Block.box(a, a, 0, z, z, h)); formes.put(Direction.WEST, Block.box(16 - h, a, a, 16, z, z)); formes.put(Direction.EAST, Block.box(0, a, a, h, z, z));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(FACE); if (enCours != null && enCours.inter) d.add(ALLUME); if (enCours != null && enCours.eclaire()) d.add(ShipLightBlock.AMBIANCE); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean m) { super.onPlace(s, l, p, old, m); ShipLights.pose(s, l, p, old); }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean m) { ShipLights.retire(s, l, p, now); super.onRemove(s, l, p, now, m); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACE, c.getClickedFace()); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return formes.get(s.getValue(FACE)); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACE, r.rotate(s.getValue(FACE))); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) { if (!b.inter) return InteractionResult.PASS; if (!l.isClientSide) { l.setBlock(p, s.cycle(ALLUME), 3); l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, 1.1f); } return InteractionResult.sidedSuccess(l.isClientSide); }
    }
}
