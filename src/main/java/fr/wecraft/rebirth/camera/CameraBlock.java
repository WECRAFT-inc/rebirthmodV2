package fr.wecraft.rebirth.camera;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Caméra de surveillance : se fixe au mur ou au plafond. Clic droit : tourner (accroupi : incliner). Son image se
 * consulte sur la console (page Caméras) et sur les écrans réglés en mode caméra.
 */
public class CameraBlock extends BaseEntityBlock {
    public static final MapCodec<CameraBlock> CODEC = simpleCodec(CameraBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape[] SHAPES = new VoxelShape[6];
    static {
        SHAPES[Direction.DOWN.ordinal()] = Block.box(4, 6, 4, 12, 16, 12);
        SHAPES[Direction.UP.ordinal()] = Block.box(4, 0, 4, 12, 10, 12);
        SHAPES[Direction.NORTH.ordinal()] = Block.box(4, 4, 6, 12, 12, 16);
        SHAPES[Direction.SOUTH.ordinal()] = Block.box(4, 4, 0, 12, 12, 10);
        SHAPES[Direction.WEST.ordinal()] = Block.box(6, 4, 4, 16, 12, 12);
        SHAPES[Direction.EAST.ordinal()] = Block.box(0, 4, 4, 10, 12, 12);
    }

    public CameraBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getClickedFace()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).ordinal()]; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CameraBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, fr.wecraft.rebirth.registry.ModBlockEntities.CAMERA.get(), (l, p, s, be) -> be.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CameraBlockEntity be) {
            if (player.isShiftKeyDown()) be.move(0, be.pitch() <= -50 ? 80 : -15, 0); else be.move(be.yaw() >= 60 ? -120 : 30, 0, 0);
            player.displayClientMessage(Component.literal(be.id() + " · cap " + Math.round(be.yaw()) + "° · inclinaison " + Math.round(be.pitch()) + "°").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!s.is(n.getBlock())) Cameras.unregister(pos);
        super.onRemove(s, level, pos, n, moving);
    }
}
