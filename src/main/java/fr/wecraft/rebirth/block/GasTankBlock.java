package fr.wecraft.rebirth.block;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.blockentity.GasTankBlockEntity;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.item.GasCylinderItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Cuve de gaz. Clic droit : état ; accroupi + clic droit : vanne ; clic droit avec une bouteille de gaz : équilibrage. */
public class GasTankBlock extends BaseEntityBlock {
    public static final MapCodec<GasTankBlock> CODEC = simpleCodec(GasTankBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public GasTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasTankBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof GasCylinderItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GasTankBlockEntity tank) {
            Holders.Buffer bottle = new Holders.Buffer(GasCylinderItem.volume(), () -> {});
            bottle.gas().addAll(GasCylinderItem.getGas(stack));
            Holders.equalize(tank.buffer(), bottle);
            GasCylinderItem.setGas(stack, bottle.gas());
            player.displayClientMessage(Component.translatable("info.rebirth.tank.cylinder",
                    String.format(java.util.Locale.ROOT, "%.0f", tank.buffer().pressureKPa())), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof GasTankBlockEntity tank) {
            if (player.isShiftKeyDown()) {
                boolean open = !state.getValue(OPEN);
                level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
                GasNetworks.get(server).markDirty();
                player.displayClientMessage(Component.translatable(open ? "info.rebirth.tank.valve_open" : "info.rebirth.tank.valve_closed"), true);
            } else {
                List<Component> lines = new ArrayList<>();
                tank.appendInfo(lines);
                player.sendSystemMessage(getName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                for (Component l : lines) player.sendSystemMessage(l);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Cuve cassée : son contenu s'échappe dans la pièce voisine (ou dans l'espace). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof GasTankBlockEntity tank) {
            CompartmentManager m = CompartmentManager.get(server);
            Compartment c = m.adjacentTo(pos);
            if (c != null) {
                c.gas().addAll(tank.gas());
                m.setDirty();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
