package fr.wecraft.rebirth.block;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.blockentity.PoweredMachineBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Bloc de machine générique : affiche son état au clic droit et fait tourner sa BlockEntity côté serveur. */
public abstract class MachineBlock<T extends PoweredMachineBlockEntity> extends BaseEntityBlock {

    protected MachineBlock(Properties properties) {
        super(properties);
    }

    protected abstract BlockEntityType<T> machineType();

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return machineType().create(pos, state);
    }

    @Nullable
    @Override
    public <E extends BlockEntity> BlockEntityTicker<E> getTicker(Level level, BlockState state, BlockEntityType<E> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, machineType(), PoweredMachineBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PoweredMachineBlockEntity be) {
            List<Component> lines = new ArrayList<>();
            be.appendInfo(lines);
            player.sendSystemMessage(getName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            for (Component line : lines) player.sendSystemMessage(line);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
