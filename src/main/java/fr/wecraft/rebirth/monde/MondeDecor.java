package fr.wecraft.rebirth.monde;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Formes de décor des planètes, communes aux blocs d'un monde et à la palette : lianes, chutes, tapis, colonnes, grappes de cristal, matières simples. */
public final class MondeDecor {
    private MondeDecor() {}
    /** Dernier maillon d'une liane ; pied d'une chute. */
    public static final BooleanProperty BOUT = BooleanProperty.create("bout"), BAS = BooleanProperty.create("bas");

    /** Matière pleine ou translucide, sans comportement. */
    public static class Matiere extends Block implements Mondes.Vivant {
        private final Mondes.Bloc b;
        public Matiere(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override public boolean skipRendering(BlockState s, BlockState n, Direction d) { return b.k.equals("verre") && n.is(this) || super.skipRendering(s, n, d); }
        @Override protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return b.k.equals("verre") ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getVisualShape(s, l, p, c); }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return b.k.equals("verre") ? 1f : super.getShadeBrightness(s, l, p); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return b.k.equals("verre") || super.propagatesSkylightDown(s, l, p); }
    }

    /** Fût couché ou dressé. */
    public static final class Colonne extends RotatedPillarBlock implements Mondes.Vivant {
        private final Mondes.Bloc b;
        public Colonne(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; }
        @Override public Mondes.Bloc bloc() { return b; }
    }

    /** Grappe de cristal modélisée, sur les six faces, sous l'eau aussi. */
    public static final class Grappe extends AmethystClusterBlock implements Mondes.Vivant {
        private final Mondes.Bloc b;
        public Grappe(BlockBehaviour.Properties p, Mondes.Bloc b) { super(9f, 3f, p); this.b = b; }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (b.l > 0 && r.nextInt(22) == 0) l.addParticle(ParticleTypes.END_ROD, p.getX() + 0.2 + r.nextDouble() * 0.6, p.getY() + 0.2 + r.nextDouble() * 0.6, p.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.004, 0); }
    }

    /** Couche mince posée au sol. */
    public static final class Tapis extends Block implements Mondes.Vivant {
        private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 1, 16);
        private final Mondes.Bloc b;
        public Tapis(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORME; }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return !l.isEmptyBlock(p.below()); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { return !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : super.updateShape(s, d, n, l, p, q); }
    }

    /** Ce qui pend : tient sous un bloc plein, des feuilles ou un autre maillon ; coupé, tout le bas tombe, un maillon après l'autre. */
    private abstract static class Pendant extends Block implements Mondes.Vivant {
        final Mondes.Bloc b;
        Pendant(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { BlockState h = l.getBlockState(p.above()); return h.getBlock() instanceof Liane || h.getBlock() instanceof Feuillage || h.getBlock() instanceof Ramille || h.is(net.minecraft.tags.BlockTags.LEAVES) || Block.canSupportCenter(l, p.above(), Direction.DOWN); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { if (d == Direction.UP && !canSurvive(s, l, p)) l.scheduleTick(p, this, 1); return super.updateShape(s, d, n, l, p, q); }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (!canSurvive(s, l, p)) l.destroyBlock(p, true); }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (b.l > 0 && r.nextInt(30) == 0) l.addParticle(ParticleTypes.GLOW, p.getX() + 0.3 + r.nextDouble() * 0.4, p.getY() + r.nextDouble(), p.getZ() + 0.3 + r.nextDouble() * 0.4, 0, -0.01, 0); }
    }
    /** Liane : on y grimpe. */
    public static final class Liane extends Pendant {
        private static final VoxelShape LONG = Block.box(4, 0, 4, 12, 16, 12), COURT = Block.box(4, 5, 4, 12, 16, 12);
        public Liane(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p, b); registerDefaultState(stateDefinition.any().setValue(BOUT, true)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(BOUT); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(BOUT) ? COURT : LONG; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BOUT, !(c.getLevel().getBlockState(c.getClickedPos().below()).getBlock() instanceof Pendant)); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { BlockState r = super.updateShape(s, d, n, l, p, q); return d == Direction.DOWN && r.is(this) ? r.setValue(BOUT, !(n.getBlock() instanceof Pendant)) : r; }
    }
    /** Fruit lumineux au bout d'une liane. */
    public static final class Lampion extends Pendant {
        private static final VoxelShape FORME = Block.box(4, 0, 4, 12, 16, 12);
        public Lampion(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p, b); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORME; }
    }

    /** Vingt-six sens, plus « rien » : b ou h (bas, haut), puis n ou s, puis e ou o. Mêmes noms que tools/mondes/fin.py. */
    public enum Vers implements StringRepresentable {
        RIEN(0, 0, 0), B(0, -1, 0), H(0, 1, 0), N(0, 0, -1), S(0, 0, 1), E(1, 0, 0), O(-1, 0, 0), NE(1, 0, -1), NO(-1, 0, -1), SE(1, 0, 1), SO(-1, 0, 1), BN(0, -1, -1), BS(0, -1, 1), BE(1, -1, 0), BO(-1, -1, 0),
        BNE(1, -1, -1), BNO(-1, -1, -1), BSE(1, -1, 1), BSO(-1, -1, 1), HN(0, 1, -1), HS(0, 1, 1), HE(1, 1, 0), HO(-1, 1, 0), HNE(1, 1, -1), HNO(-1, 1, -1), HSE(1, 1, 1), HSO(-1, 1, 1);
        public final int x, y, z; private final String nom = name().toLowerCase(java.util.Locale.ROOT);
        Vers(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
        @Override public String getSerializedName() { return nom; }
        public static Vers de(int x, int y, int z) { for (Vers v : values()) if (v.x == x && v.y == y && v.z == z) return v; return RIEN; }
    }
    /** Quatre tailles, de la plus petite à la plus grosse. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty TAILLE = net.minecraft.world.level.block.state.properties.IntegerProperty.create("taille", 1, 4);

    /** Ramille ou filament : une tige mince qui part de la case d'où elle a poussé, en diagonale s'il le faut. On passe au travers ; coupée, la suite tombe. */
    public static final class Ramille extends Tige {
        public static final BooleanProperty GROS = BooleanProperty.create("gros");
        private static final VoxelShape FORME = Block.box(4, 4, 4, 12, 12, 12), DEBOUT = Block.box(5, 0, 5, 11, 12, 11);
        public Ramille(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p, b); registerDefaultState(stateDefinition.any().setValue(EAU, false).setValue(GROS, false).setValue(VERS, Vers.B)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(VERS, GROS, EAU); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(VERS) == Vers.B ? DEBOUT : FORME; }
        /** Posée à la main, elle part de la face touchée ; accroupi, on la pose épaisse. */
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return partant(c).setValue(GROS, c.isSecondaryUseActive()); }
    }
    /** Branche : même tracé que la ramille, de six à treize pixels de section. Les deux plus grosses arrêtent le marcheur. */
    public static final class Branche extends Tige {
        private static final VoxelShape[] FORMES = new VoxelShape[4], DEBOUT = new VoxelShape[4];
        static { double[] e = {3, 4.2, 5.4, 6.7}; for (int i = 0; i < 4; i++) { FORMES[i] = Block.box(8 - e[i], 8 - e[i], 8 - e[i], 8 + e[i], 8 + e[i], 8 + e[i]); DEBOUT[i] = Block.box(8 - e[i], 0, 8 - e[i], 8 + e[i], Math.min(16, 8 + e[i]), 8 + e[i]); } }
        public Branche(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p, b); registerDefaultState(stateDefinition.any().setValue(EAU, false).setValue(TAILLE, 2).setValue(VERS, Vers.B)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(VERS, TAILLE, EAU); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return (s.getValue(VERS) == Vers.B ? DEBOUT : FORMES)[s.getValue(TAILLE) - 1]; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(TAILLE) < 3 ? Shapes.empty() : getShape(s, l, p, c); }
        /** Elle prend la taille de la branche qui la porte, un cran de moins si l'on est accroupi ; sur autre chose, la plus grosse. */
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockState q = c.getLevel().getBlockState(c.getClickedPos().relative(c.getClickedFace().getOpposite())); int t = q.hasProperty(TAILLE) ? q.getValue(TAILLE) : 4; return partant(c).setValue(TAILLE, Math.max(1, c.isSecondaryUseActive() ? t - 1 : t)); }
    }
    /** Houppe de feuillage ou bulbe, en quatre tailles, tournés vers ce qui les porte. On passe au travers. Reposer le même bloc dessus le fait grossir. */
    public static final class Paquet extends Tige {
        public static final EnumProperty<Vers> VERS6 = EnumProperty.create("vers", Vers.class, Vers.RIEN, Vers.B, Vers.H, Vers.N, Vers.S, Vers.E, Vers.O);
        private static final VoxelShape[] FORMES = {Block.box(4, 2, 4, 12, 10, 12), Block.box(3, 1, 3, 13, 11, 13), Block.box(2, 1, 2, 14, 13, 14), Block.box(1, 0, 1, 15, 15, 15)};
        public Paquet(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p, b); registerDefaultState(stateDefinition.any().setValue(EAU, false).setValue(TAILLE, 2).setValue(VERS6, Vers.B)); }
        @Override protected EnumProperty<Vers> vers() { return VERS6; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(VERS6, TAILLE, EAU); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMES[s.getValue(TAILLE) - 1]; }
        @Override protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) { return grossit(this, s, c); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockState q = c.getLevel().getBlockState(c.getClickedPos()); return q.is(this) ? q.setValue(TAILLE, Math.min(4, q.getValue(TAILLE) + 1)) : partant(c).setValue(TAILLE, 1 + c.getLevel().random.nextInt(3)); }
    }
    static boolean grossit(Block b, BlockState s, BlockPlaceContext c) { return !c.isSecondaryUseActive() && c.getItemInHand().is(b.asItem()) && s.getValue(TAILLE) < 4; }
    /** Pierres posées au sol, du gravier au rocher d'une case ; les deux petites se traversent, la troisième s'enjambe. */
    public static final class Rocaille extends Block implements Mondes.Vivant, SimpleWaterloggedBlock {
        public static final BooleanProperty EAU = BlockStateProperties.WATERLOGGED;
        private static final VoxelShape[] FORMES = {Block.box(2, 0, 2, 14, 3, 14), Block.box(2, 0, 2, 14, 5, 14), Block.box(2, 0, 2, 14, 8, 14), Block.box(1, 0, 1, 15, 13, 15)};
        private final Mondes.Bloc b;
        public Rocaille(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; registerDefaultState(stateDefinition.any().setValue(EAU, false).setValue(TAILLE, 2)); }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(TAILLE, EAU); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMES[s.getValue(TAILLE) - 1]; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(TAILLE) < 3 ? Shapes.empty() : getShape(s, l, p, c); }
        @Override protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) { return grossit(this, s, c); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockState q = c.getLevel().getBlockState(c.getClickedPos()); return q.is(this) ? q.setValue(TAILLE, Math.min(4, q.getValue(TAILLE) + 1)) : defaultBlockState().setValue(TAILLE, 1).setValue(EAU, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER); }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return !l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty(); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { if (s.getValue(EAU)) l.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(l)); return d == Direction.DOWN && !canSurvive(s, l, p) ? (s.getValue(EAU) ? Blocks.WATER : Blocks.AIR).defaultBlockState() : s; }
        @Override protected FluidState getFluidState(BlockState s) { return s.getValue(EAU) ? Fluids.WATER.getSource(false) : super.getFluidState(s); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return !s.getValue(EAU); }
    }
    /** Ce qui part d'une case voisine et tombe avec elle. */
    public abstract static class Tige extends Block implements Mondes.Vivant, SimpleWaterloggedBlock {
        public static final BooleanProperty EAU = BlockStateProperties.WATERLOGGED; public static final EnumProperty<Vers> VERS = EnumProperty.create("vers", Vers.class);
        protected final Mondes.Bloc b;
        protected Tige(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; }
        protected EnumProperty<Vers> vers() { return VERS; }
        @Override public Mondes.Bloc bloc() { return b; }
        protected BlockState partant(BlockPlaceContext c) { Direction d = c.getClickedFace().getOpposite(); return defaultBlockState().setValue(EAU, c.getLevel().getFluidState(c.getClickedPos()).getType() == Fluids.WATER).setValue(vers(), Vers.de(d.getStepX(), d.getStepY(), d.getStepZ())); }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { Vers v = s.getValue(vers()); return v == Vers.RIEN || !l.getBlockState(p.offset(v.x, v.y, v.z)).isAir(); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { if (s.getValue(EAU)) l.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(l)); if (!canSurvive(s, l, p)) l.scheduleTick(p, this, 2); return s; }
        /** Les voisines en diagonale ne reçoivent pas d'avis de voisinage : on leur en donne un. */
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
            if (!n.is(this) && !l.isClientSide) for (Vers v : Vers.values()) if (v != Vers.RIEN) { BlockPos q = p.offset(v.x, v.y, v.z); BlockState k = l.getBlockState(q); if (k.getBlock() instanceof Tige t) { Vers w = k.getValue(t.vers()); if (w.x == -v.x && w.y == -v.y && w.z == -v.z) l.scheduleTick(q, k.getBlock(), 2); } }
            super.onRemove(s, l, p, n, m);
        }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (!canSurvive(s, l, p)) l.destroyBlock(p, r.nextInt(4) == 0); }
        @Override protected FluidState getFluidState(BlockState s) { return s.getValue(EAU) ? Fluids.WATER.getSource(false) : super.getFluidState(s); }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return !s.getValue(EAU); }
        @Override protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) { Vers v = s.getValue(vers()); return s.setValue(vers(), switch (r) { case CLOCKWISE_90 -> Vers.de(-v.z, v.y, v.x); case CLOCKWISE_180 -> Vers.de(-v.x, v.y, -v.z); case COUNTERCLOCKWISE_90 -> Vers.de(v.z, v.y, -v.x); default -> v; }); }
        @Override protected BlockState mirror(BlockState s, net.minecraft.world.level.block.Mirror m) { Vers v = s.getValue(vers()); return s.setValue(vers(), switch (m) { case LEFT_RIGHT -> Vers.de(v.x, v.y, -v.z); case FRONT_BACK -> Vers.de(-v.x, v.y, v.z); default -> v; }); }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (b.l > 0 && r.nextInt(40) == 0) l.addParticle(ParticleTypes.GLOW, p.getX() + r.nextDouble(), p.getY() + r.nextDouble(), p.getZ() + r.nextDouble(), 0, 0.005, 0); }
    }

    /** Feuillage : on marche dessus, on passe au travers en ralentissant un peu ; il amortit les chutes. */
    public static final class Feuillage extends Block implements Mondes.Vivant {
        private final Mondes.Bloc b;
        public Feuillage(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return c.isAbove(Shapes.block(), p, true) && !c.isDescending() ? Shapes.block() : Shapes.empty(); }
        @Override protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
        @Override protected VoxelShape getBlockSupportShape(BlockState s, BlockGetter l, BlockPos p) { return Shapes.empty(); }
        @Override public boolean skipRendering(BlockState s, BlockState n, Direction d) { return n.getBlock() instanceof Feuillage; }
        @Override protected int getLightBlock(BlockState s, BlockGetter l, BlockPos p) { return 1; }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 0.55f; }
        @Override public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float h) { super.fallOn(l, s, p, e, h * 0.4f); }
        @Override protected void entityInside(BlockState s, Level l, BlockPos p, Entity e) { if (e instanceof LivingEntity && !(e instanceof Bete) && !e.isShiftKeyDown()) { var v = e.getDeltaMovement(); e.setDeltaMovement(v.x * 0.86, v.y < -0.3 ? v.y * 0.8 : v.y, v.z * 0.86); if (v.y < -0.3) e.fallDistance *= 0.8f; } }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (b.l > 0 && r.nextInt(90) == 0 && l.isEmptyBlock(p.below())) l.addParticle(ParticleTypes.GLOW, p.getX() + r.nextDouble(), p.getY() - 0.1, p.getZ() + r.nextDouble(), 0, -0.02, 0); }
    }

    /** Nappe qui tombe d'une falaise : on passe au travers ; celles de feu brûlent. */
    public static final class Chute extends Block implements Mondes.Vivant {
        private static final VoxelShape FORME = Block.box(1, 0, 1, 15, 16, 15);
        private final Mondes.Bloc b;
        public Chute(BlockBehaviour.Properties p, Mondes.Bloc b) { super(p); this.b = b; registerDefaultState(stateDefinition.any().setValue(BAS, false)); }
        @Override public Mondes.Bloc bloc() { return b; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(BAS); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORME; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BAS, c.getLevel().getBlockState(c.getClickedPos().below()).isFaceSturdy(c.getLevel(), c.getClickedPos().below(), Direction.UP)); }
        @Override public boolean skipRendering(BlockState s, BlockState n, Direction d) { return false; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1f; }
        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
            if (e instanceof Bete || !(e instanceof LivingEntity)) return;
            if (b.x.equals("feu")) { if (!l.isClientSide && !e.fireImmune()) { e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 80)); e.hurt(l.damageSources().inFire(), 2); } }
            else if (b.x.equals("onde")) { e.clearFire(); if (e.getDeltaMovement().y < -0.35) e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0.75, 1)); e.resetFallDistance(); }
        }
        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (!s.getValue(BAS)) return; boolean feu = b.x.equals("feu");
            for (int i = 0; i < 2; i++) l.addParticle(feu ? ParticleTypes.LAVA : b.l > 0 ? ParticleTypes.GLOW : ParticleTypes.CLOUD, p.getX() + r.nextDouble(), p.getY() + 0.2, p.getZ() + r.nextDouble(), (r.nextDouble() - 0.5) * 0.06, 0.03, (r.nextDouble() - 0.5) * 0.06);
            if (r.nextInt(90) == 0) l.playLocalSound(p, feu ? SoundEvents.LAVA_AMBIENT : SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.7f, b.x.equals("onde") ? 1f : 1.6f, false);
        }
    }
}
