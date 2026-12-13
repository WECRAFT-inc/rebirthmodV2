package fr.wecraft.rebirth.local;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/** Panneau mural de sas. Clic : cycle vers l'autre côté. Accroupi + clic : état. */
public class AirlockPanelBlock extends BaseEntityBlock {
    public static final MapCodec<AirlockPanelBlock> CODEC = simpleCodec(AirlockPanelBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape N = box(3, 2, 14, 13, 14, 16), S = box(3, 2, 0, 13, 14, 2), E = box(0, 2, 3, 2, 14, 13), W = box(14, 2, 3, 16, 14, 13);

    public AirlockPanelBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, f);
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(FACING)) { case SOUTH -> S; case EAST -> E; case WEST -> W; default -> N; };
    }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AirlockPanelBlockEntity(pos, state); }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.AIRLOCK_PANEL.get(), AirlockPanelBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof AirlockPanelBlockEntity be) || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        ServerLevel sl = (ServerLevel) level;
        if (fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity.find(sl, pos) == null) {
            // Panneau posé dans un sas construit à la main : on le reconnaît au premier clic
            fr.wecraft.rebirth.airlock.AirlockScan.Result r = fr.wecraft.rebirth.airlock.AirlockScan.fromInside(sl, pos);
            if (r.geo() != null) {
                fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity c = fr.wecraft.rebirth.airlock.AirlockScan.create(sl, r.geo());
                if (c != null) {
                    fr.wecraft.rebirth.airlock.AirlockScan.autoLift(sl, c);
                    sp.displayClientMessage(Component.literal("Sas reconnu : " + r.geo().w() + "×" + r.geo().h() + "×" + r.geo().d() + ". Posez les portes de sas sur ses parois.").withStyle(net.minecraft.ChatFormatting.AQUA), false);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (!player.isShiftKeyDown()) {
            String err = be.cycle(sl, sp, null);
            if (err != null) { sp.displayClientMessage(Component.literal(err).withStyle(net.minecraft.ChatFormatting.RED), true); return InteractionResult.CONSUME; }
        }
        sp.displayClientMessage(be.status(sl), true);
        return InteractionResult.CONSUME;
    }
}
