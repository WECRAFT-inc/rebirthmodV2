package fr.wecraft.rebirth.salle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Passerelle de caillebotis : un garde-corps se dresse de lui-même sur chaque côté qui donne sur le vide. Accroupi + clic : le mettre ou l'ôter à la main. */
public class Passerelle extends Block {
    public static final BooleanProperty AUTO = BooleanProperty.create("auto");
    private static final VoxelShape SOL = Block.box(0, 0, 0, 16, 2.2, 16);
    private static final VoxelShape[] VUES = new VoxelShape[16], CORPS = new VoxelShape[16];
    static {
        for (int i = 0; i < 16; i++) {
            VoxelShape v = SOL, c = SOL;
            for (Direction d : Direction.Plane.HORIZONTAL) if ((i & 1 << d.get2DDataValue()) != 0) { v = Shapes.or(v, bord(d, 17.6)); c = Shapes.or(c, bord(d, 24)); }
            VUES[i] = v; CORPS[i] = c;
        }
    }
    private static VoxelShape bord(Direction d, double h) {
        return switch (d) { case NORTH -> Block.box(0, 2, 0, 16, h, 1.6); case SOUTH -> Block.box(0, 2, 14.4, 16, h, 16); case WEST -> Block.box(0, 2, 0, 1.6, h, 16); default -> Block.box(14.4, 2, 0, 16, h, 16); };
    }
    static BooleanProperty cote(Direction d) { return switch (d) { case NORTH -> BlockStateProperties.NORTH; case SOUTH -> BlockStateProperties.SOUTH; case WEST -> BlockStateProperties.WEST; default -> BlockStateProperties.EAST; }; }
    private static int masque(BlockState s) { int i = 0; for (Direction d : Direction.Plane.HORIZONTAL) if (s.getValue(cote(d))) i |= 1 << d.get2DDataValue(); return i; }

    public Passerelle(Properties p) {
        super(p); BlockState s = stateDefinition.any().setValue(AUTO, true);
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(cote(d), false);
        registerDefaultState(s);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, AUTO); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return VUES[masque(s)]; }
    @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return CORPS[masque(s)]; }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1f; }

    /** Faut-il un garde-corps de ce côté ? Non contre un mur, une autre passerelle, un escalier, une échelle ou un sol de plain-pied. */
    private static boolean vide(LevelAccessor l, BlockPos p, Direction d) {
        BlockPos q = p.relative(d); BlockState a = l.getBlockState(q);
        if (a.getBlock() instanceof Passerelle || a.getBlock() instanceof EscalierPasserelle) return false;
        if (a.is(net.minecraft.tags.BlockTags.CLIMBABLE)) return false;   // on y arrive par une échelle
        if (!a.getCollisionShape(l, q).isEmpty()) return false;
        BlockPos u = q.below(); BlockState b = l.getBlockState(u);
        return !(b.getBlock() instanceof EscalierPasserelle) && !b.isFaceSturdy(l, u, Direction.UP);
    }
    public static BlockState regler(BlockState s, LevelAccessor l, BlockPos p) {
        if (!s.getValue(AUTO)) return s;
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(cote(d), vide(l, p, d));
        return s;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return regler(defaultBlockState(), c.getLevel(), c.getClickedPos()); }
    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { if (s.getValue(AUTO)) l.scheduleTick(p, this, 2); return regler(s, l, p); }
    @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { BlockState n = regler(s, l, p); if (n != s) l.setBlock(p, n, UPDATE_CLIENTS); }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
        if (!j.isShiftKeyDown() || !j.getAbilities().mayBuild) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        Vec3 v = h.getLocation().subtract(Vec3.atCenterOf(p)); Direction d = Direction.getNearest(v.x, 0, v.z); if (d.getAxis().isVertical()) return InteractionResult.PASS;
        l.setBlock(p, s.setValue(AUTO, false).cycle(cote(d)), UPDATE_ALL); l.playSound(null, p, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7f, 1.1f);
        return InteractionResult.CONSUME;
    }
    @Override protected BlockState rotate(BlockState s, Rotation r) { BlockState n = s; for (Direction d : Direction.Plane.HORIZONTAL) n = n.setValue(cote(r.rotate(d)), s.getValue(cote(d))); return n; }
}
