package fr.wecraft.rebirth.block;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.command.CompartmentInfo;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bouche de ventilation. Se place dans une paroi, face avant tournée vers la pièce (vers le joueur qui la pose).
 * Le compartiment est le volume d'air étanche accessible depuis cette face.
 */
public class VentBlock extends BaseEntityBlock {
    public static final MapCodec<VentBlock> CODEC = simpleCodec(VentBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Volets fermés : à la main (console), ou verrouillage automatique d'une pièce qui se dépressurise. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty CLOSED = net.minecraft.world.level.block.state.properties.BooleanProperty.create("closed");

    public VentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CLOSED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLOSED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().getOpposite());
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VentBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.VENT.get(), VentBlockEntity::serverTick);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel server && oldState.is(this) && oldState.getValue(FACING) != state.getValue(FACING)) {
            // Rotation de la bouche : re-scan
            Compartment c = CompartmentManager.get(server).byVent(pos);
            if (c != null) CompartmentManager.get(server).markDirty(c);
            fr.wecraft.rebirth.gasnet.GasNetworks.get(server).markDirty();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!newState.is(this) && level instanceof ServerLevel server) {
            CompartmentManager.get(server).removeVent(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity be) {
            var mode = be.cycleMode();
            player.displayClientMessage(Component.translatable("info.rebirth.vent.mode." + mode.name().toLowerCase(java.util.Locale.ROOT)), true);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel server) {
            Compartment c = CompartmentManager.get(server).byVent(pos);
            if (level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity be)
            {
                player.sendSystemMessage(Component.translatable("info.rebirth.vent.mode." + be.mode().name().toLowerCase(java.util.Locale.ROOT)));
                if (be.isFailed()) player.sendSystemMessage(Component.literal("§c⚠ Ventilation de la pièce en panne : trousse à outils sur la bouche qui fume (accroupi + clic droit, 1 lot de pièces)."));
                if (be.isLocked()) player.sendSystemMessage(Component.literal("§c⚠ Grille verrouillée : la pièce se dépressurise. Elle se rouvrira une fois la pièce étanche."));
                else if (be.isManuallyClosed()) player.sendSystemMessage(Component.literal("§6Grille fermée depuis la console d'administration."));
            }
            if (c == null) {
                player.sendSystemMessage(Component.translatable("info.rebirth.vent.unregistered"));
            } else {
                for (Component line : CompartmentInfo.describe(c, server)) player.sendSystemMessage(line);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
