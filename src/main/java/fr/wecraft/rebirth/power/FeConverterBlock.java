package fr.wecraft.rebirth.power;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class FeConverterBlock extends BaseEntityBlock {
    public static final MapCodec<FeConverterBlock> CODEC = simpleCodec(FeConverterBlock::new);
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    private static final net.minecraft.world.phys.shapes.VoxelShape[] SHAPES = {
            box(2, 0, 0, 14, 15, 9), box(7, 0, 2, 16, 15, 14), box(2, 0, 7, 14, 15, 16), box(0, 0, 2, 9, 15, 14) };
    public FeConverterBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
        net.minecraft.core.Direction f = c.getClickedFace().getAxis().isHorizontal() ? c.getClickedFace() : c.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, f);
    }
    @Override protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    /** Coffret mural : le dos contre le mur, la face avant vers la pièce. */
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
        return SHAPES[s.getValue(FACING).get2DDataValue()];
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FeConverterBlockEntity(pos, state); }
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.FE_CONVERTER.get(), FeConverterBlockEntity::serverTick);
    }
    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!level.isClientSide && !n.is(this)) PowerGrid.get(level.getServer()).forget(level, pos);
        super.onRemove(s, level, pos, n, moving);
    }
}
