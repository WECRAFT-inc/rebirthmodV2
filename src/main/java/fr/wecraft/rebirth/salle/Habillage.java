package fr.wecraft.rebirth.salle;

import fr.wecraft.rebirth.chip.ShipLightBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Parois à grandes plaques, chemins de câbles et câbles pendants. */
public final class Habillage {
    private Habillage() {}
    /** Part de la plaque de 3 × 3 × 3 blocs montrée par ce bloc : elle vient de sa place dans le monde, les plaques se raccordent donc partout. */
    public static final IntegerProperty PX = IntegerProperty.create("px", 0, 2), PY = IntegerProperty.create("py", 0, 2), PZ = IntegerProperty.create("pz", 0, 2);

    private static BlockState tourne(BlockState s, Rotation r) {
        int n = switch (r) { case CLOCKWISE_90 -> 1; case CLOCKWISE_180 -> 2; case COUNTERCLOCKWISE_90 -> 3; default -> 0; };
        for (int i = 0; i < n; i++) { int x = s.getValue(PX), z = s.getValue(PZ); s = s.setValue(PX, 2 - z).setValue(PZ, x); }
        return s;
    }

    public static class Paroi extends Block {
        public Paroi(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(PX, 1).setValue(PY, 1).setValue(PZ, 1)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PX, PY, PZ); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockPos p = c.getClickedPos(); return defaultBlockState().setValue(PX, Math.floorMod(p.getX(), 3)).setValue(PY, Math.floorMod(p.getY(), 3)).setValue(PZ, Math.floorMod(p.getZ(), 3)); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return tourne(s, r); }
    }

    /** Ligne de lumière prise dans la paroi : même comportement que l'éclairage de bord (cycle, alertes, coupures). */
    public static class ParoiEclairee extends ShipLightBlock {
        public ParoiEclairee(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(AMBIANCE, Ambiance.JOUR).setValue(PX, 1).setValue(PZ, 1)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(PX, PZ); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockPos p = c.getClickedPos(); return super.getStateForPlacement(c).setValue(PX, Math.floorMod(p.getX(), 3)).setValue(PZ, Math.floorMod(p.getZ(), 3)); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.block(); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return tourne(s, r).setValue(FACING, r.rotate(s.getValue(FACING))); }
    }

    public static class CheminDeCables extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape X = Block.box(0, 8, 2, 16, 16, 14), Z = Block.box(2, 8, 0, 14, 16, 16);
        public CheminDeCables(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(AXIS, c.getHorizontalDirection().getAxis()); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(AXIS) == Direction.Axis.X ? X : Z; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? s.cycle(AXIS) : s; }
    }

    public static class CablesPendants extends Block {
        private static final VoxelShape F = Block.box(3, 0, 3, 13, 16, 13);
        public CablesPendants(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    }
}
