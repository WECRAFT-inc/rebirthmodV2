package fr.wecraft.rebirth.screen;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Écran Meridian. Trois variantes : bloc plein, écran plat (2 px) et écran transparent (1 px, sans fond).
 * Les écrans identiques, côte à côte et orientés pareil, forment un seul grand écran rectangulaire.
 * FACING = direction vers laquelle regarde la face d'affichage.
 */
public class ScreenBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final MapCodec<ScreenBlock> CODEC = simpleCodec(p -> new ScreenBlock(Kind.SCREEN, p));

    public enum Kind {
        SCREEN("screen", 16), FLAT("flatscreen", 2), TRANSPARENT("transparent", 1);

        public final String id;
        /** Épaisseur en pixels, posée contre la face arrière. */
        public final int depth;

        Kind(String id, int depth) {
            this.id = id;
            this.depth = depth;
        }

        public double thickness() {
            return depth / 16.0;
        }
    }

    private final Kind kind;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public ScreenBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        int d = kind.depth;
        shapes.put(Direction.NORTH, Block.box(0, 0, 16 - d, 16, 16, 16));
        shapes.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, d));
        shapes.put(Direction.WEST, Block.box(16 - d, 0, 0, 16, 16, 16));
        shapes.put(Direction.EAST, Block.box(0, 0, 0, d, 16, 16));
    }

    public Kind kind() {
        return kind;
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
        // La face d'affichage regarde le joueur qui pose le bloc.
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    /** Écrans plats et transparents côte à côte : pas de tranche visible entre eux, ils forment une seule vitre. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction dir) {
        if (kind != Kind.SCREEN && adjacent.is(this) && adjacent.getValue(FACING) == state.getValue(FACING)
                && dir.getAxis() != state.getValue(FACING).getAxis()) return true;
        return super.skipRendering(state, adjacent, dir);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return kind != Kind.SCREEN;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ScreenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SCREEN.get(), ScreenBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ScreenBlockEntity be) {
            be.ensureId(level);
            ScreenFormation.recompute(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        boolean gone = !newState.is(state.getBlock()) || newState.getValue(FACING) != state.getValue(FACING);
        if (gone && !level.isClientSide && level.getBlockEntity(pos) instanceof ScreenBlockEntity be) Screens.forget(level, be);
        super.onRemove(state, level, pos, newState, moved);
        if (gone && !level.isClientSide) {
            Direction right = state.getValue(FACING).getCounterClockWise();
            for (Direction d : new Direction[] {right, right.getOpposite(), Direction.UP, Direction.DOWN}) {
                BlockPos n = pos.relative(d);
                if (level.getBlockState(n).is(state.getBlock())) ScreenFormation.recompute(level, n);
            }
        }
    }
}
