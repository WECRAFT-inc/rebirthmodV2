package fr.wecraft.rebirth.health;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Matériel de laboratoire, branché au réseau électrique. Clic : écran de l'appareil (clic avec un prélèvement : il s'y place). */
public class LabBlock extends BaseEntityBlock {
    public enum Kind {
        MICROSCOPE("Microscope", 250, 10, Block.box(3, 0, 3, 13, 14, 13)),
        ANALYZER("Analyseur sanguin", 1200, 30, Block.box(1, 0, 2, 15, 12, 14)),
        SYNTHESIZER("Synthétiseur pharmaceutique", 2500, 60, Block.box(0, 0, 0, 16, 16, 16)),
        INCUBATOR("Incubateur", 900, 40, Block.box(1, 0, 1, 15, 15, 15)),
        BENCH("Banc d'essais", 700, 12, Block.box(0, 0, 1, 16, 15, 15));
        public final String label; public final double watts; public final int seconds; final VoxelShape shape;
        Kind(String l, double w, int s, VoxelShape sh) { label = l; watts = w; seconds = s; shape = sh; }
    }
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public final Kind kind;

    public LabBlock(Properties p, Kind kind) { super(p); this.kind = kind; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return MapCodec.unit(this); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return kind.shape; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LabBlockEntity(pos, state); }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.LAB.get(), LabBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack st, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (st.isEmpty() || st.getItem() instanceof fr.wecraft.rebirth.power.ToolkitItem) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof LabBlockEntity be) || !(player instanceof ServerPlayer sp)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return be.insert((ServerLevel) level, sp, st) ? ItemInteractionResult.CONSUME : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof LabBlockEntity be && player instanceof ServerPlayer sp) { if (sp.isShiftKeyDown()) be.eject(sp); else be.open(sp); }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!s.is(n.getBlock()) && level.getBlockEntity(pos) instanceof LabBlockEntity be) be.dropAll(level);
        super.onRemove(s, level, pos, n, moving);
    }
}
