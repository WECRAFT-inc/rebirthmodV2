package fr.wecraft.rebirth.pa;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Appareil de diffusion fixé sur une paroi (sol, mur ou plafond) : haut-parleur ou micro.
 * FACING = direction vers laquelle il est tourné (opposée à la paroi qui le porte).
 */
public class PaDeviceBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<PaDeviceBlock> CODEC = simpleCodec(p -> new PaDeviceBlock(true, p));
    private final boolean speaker;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public PaDeviceBlock(boolean speaker, Properties properties) {
        super(properties);
        this.speaker = speaker;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        double d = speaker ? 4 : 3, w = speaker ? 3 : 4;
        shapes.put(Direction.NORTH, Block.box(w, w, 16 - d, 16 - w, 16 - w, 16));
        shapes.put(Direction.SOUTH, Block.box(w, w, 0, 16 - w, 16 - w, d));
        shapes.put(Direction.WEST, Block.box(16 - d, w, w, 16, 16 - w, 16 - w));
        shapes.put(Direction.EAST, Block.box(0, w, w, d, 16 - w, 16 - w));
        shapes.put(Direction.UP, Block.box(w, 0, w, 16 - w, d, 16 - w));
        shapes.put(Direction.DOWN, Block.box(w, 16 - d, w, 16 - w, 16, 16 - w));
    }

    public boolean isSpeaker() {
        return speaker;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PaDeviceBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.PA_DEVICE.get(), PaDeviceBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PaDeviceBlockEntity be) {
            be.ensureId(level);
            PublicAddress.report(level, be);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof PaDeviceBlockEntity be) || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        be.ensureId(level);
        if (speaker) PublicAddress.describe(sp, be);
        else PublicAddress.toggleOnAir(sp, be);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(state.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof PaDeviceBlockEntity be) PublicAddress.forget(be);
        super.onRemove(state, level, pos, newState, moved);
    }
}
