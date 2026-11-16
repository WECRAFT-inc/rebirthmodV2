package fr.wecraft.rebirth.fire;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Appareil anti-incendie fixé sur une paroi (de préférence au plafond) : détecteur ou diffuseur.
 * FACING = direction vers laquelle il est tourné (vers la pièce). ACTIVE = alarme / diffusion en cours.
 */
public class FireDeviceBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    /** Diffuseur : se déclenche seul quand un détecteur de la pièce voit un feu. */
    public static final BooleanProperty AUTO = BooleanProperty.create("auto");
    public static final MapCodec<FireDeviceBlock> CODEC = simpleCodec(p -> new FireDeviceBlock(true, p));
    private final boolean detector;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public FireDeviceBlock(boolean detector, Properties properties) {
        super(properties);
        this.detector = detector;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(ACTIVE, false).setValue(AUTO, true));
        double d = detector ? 2 : 3, w = detector ? 5 : 4;
        shapes.put(Direction.NORTH, Block.box(w, w, 16 - d, 16 - w, 16 - w, 16));
        shapes.put(Direction.SOUTH, Block.box(w, w, 0, 16 - w, 16 - w, d));
        shapes.put(Direction.WEST, Block.box(16 - d, w, w, 16, 16 - w, 16 - w));
        shapes.put(Direction.EAST, Block.box(0, w, w, d, 16 - w, 16 - w));
        shapes.put(Direction.UP, Block.box(w, 0, w, 16 - w, d, 16 - w));
        shapes.put(Direction.DOWN, Block.box(w, 16 - d, w, 16 - w, 16, 16 - w));
    }

    public boolean isDetector() { return detector; }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ACTIVE, AUTO); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return shapes.get(state.getValue(FACING)); }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return detector ? new FireDetectorBlockEntity(pos, state) : new FireSuppressorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return detector ? createTickerHelper(type, ModBlockEntities.FIRE_DETECTOR.get(), FireDetectorBlockEntity::serverTick)
                : createTickerHelper(type, ModBlockEntities.FIRE_SUPPRESSOR.get(), FireSuppressorBlockEntity::serverTick);
    }

    /* Le détecteur donne un signal redstone tant qu'il voit un feu. */
    @Override
    protected boolean isSignalSource(BlockState state) { return detector; }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
        return detector && state.getValue(ACTIVE) ? 15 : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (detector) {
            player.displayClientMessage(Component.translatable(state.getValue(ACTIVE) ? "info.rebirth.fire_detector.alarm" : "info.rebirth.fire_detector.ok"), true);
        } else {
            player.displayClientMessage(Component.translatable(state.getValue(ACTIVE) ? "info.rebirth.fire_suppressor.on" : "info.rebirth.fire_suppressor.off"), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        if (!state.getValue(ACTIVE)) return;
        Direction f = state.getValue(FACING);
        double x = pos.getX() + 0.5 + f.getStepX() * 0.3, y = pos.getY() + 0.5 + f.getStepY() * 0.3, z = pos.getZ() + 0.5 + f.getStepZ() * 0.3;
        if (detector) {
            if (rnd.nextInt(4) == 0) level.addParticle(net.minecraft.core.particles.DustParticleOptions.REDSTONE, x, y, z, 0, 0, 0);
            return;
        }
        // Diffusion d'azote : jet de « brouillard » vers la pièce
        for (int i = 0; i < 6; i++) {
            double s = 0.25 + rnd.nextDouble() * 0.25;
            level.addParticle(ParticleTypes.CLOUD, x, y, z,
                    f.getStepX() * s + (rnd.nextDouble() - 0.5) * 0.3, f.getStepY() * s + (rnd.nextDouble() - 0.5) * 0.3, f.getStepZ() * s + (rnd.nextDouble() - 0.5) * 0.3);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        super.onRemove(state, level, pos, newState, moved);
        if (detector && !newState.is(state.getBlock()) && level instanceof ServerLevel) level.updateNeighborsAt(pos, this);
    }
}
