package fr.wecraft.rebirth.salle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Volée d'escalier de passerelle : monte d'un bloc vers FACING. Une rampe de chaque côté, sauf entre deux volées accolées. */
public class EscalierPasserelle extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty GAUCHE = BooleanProperty.create("gauche"), DROITE = BooleanProperty.create("droite");
    private static final VoxelShape[] F = new VoxelShape[16];
    static {
        for (Direction d : Direction.Plane.HORIZONTAL) for (int k = 0; k < 4; k++) {
            VoxelShape v = Shapes.empty();
            for (int i = 0; i < 4; i++) {
                double y = 4 + 4 * i;
                v = Shapes.or(v, boite(d, 0, 0, i * 4, 16, y, i * 4 + 4));
                if ((k & 1) != 0) v = Shapes.or(v, boite(d, 0, 0, i * 4, 1.4, y + 18, i * 4 + 4));
                if ((k & 2) != 0) v = Shapes.or(v, boite(d, 14.6, 0, i * 4, 16, y + 18, i * 4 + 4));
            }
            F[d.get2DDataValue() * 4 + k] = v.optimize();
        }
    }
    /** Boîte vue en montant : x de gauche à droite, z du bas vers le haut de la volée. */
    private static VoxelShape boite(Direction d, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (d) { case NORTH -> Block.box(x0, y0, 16 - z1, x1, y1, 16 - z0); case SOUTH -> Block.box(16 - x1, y0, z0, 16 - x0, y1, z1); case EAST -> Block.box(z0, y0, x0, z1, y1, x1); default -> Block.box(16 - z1, y0, 16 - x1, 16 - z0, y1, 16 - x0); };
    }
    public EscalierPasserelle(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GAUCHE, true).setValue(DROITE, true)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, GAUCHE, DROITE); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F[s.getValue(FACING).get2DDataValue() * 4 + (s.getValue(GAUCHE) ? 1 : 0) + (s.getValue(DROITE) ? 2 : 0)]; }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1f; }
    private static boolean voisine(LevelAccessor l, BlockPos p, Direction f) { BlockState n = l.getBlockState(p); return n.getBlock() instanceof EscalierPasserelle && n.getValue(FACING) == f; }
    public static BlockState regler(BlockState s, LevelAccessor l, BlockPos p) { Direction f = s.getValue(FACING); return s.setValue(GAUCHE, !voisine(l, p.relative(f.getCounterClockWise()), f)).setValue(DROITE, !voisine(l, p.relative(f.getClockWise()), f)); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return regler(defaultBlockState().setValue(FACING, c.getHorizontalDirection()), c.getLevel(), c.getClickedPos()); }
    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) { return regler(s, l, p); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
}
