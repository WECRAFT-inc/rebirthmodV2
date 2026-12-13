package fr.wecraft.rebirth.bridge;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Poste de passerelle : astrogation, machines, capteurs, communications, alerte, fauteuil du commandant. Posé face au
 * joueur (l'opérateur se tient du côté où il était en le posant). Clic : ouvre l'écran du poste.
 */
public class BridgeStationBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<BridgeStationBlock> CODEC = simpleCodec(p -> new BridgeStationBlock(BridgeStation.NAVIGATION, p));
    public final BridgeStation station;

    public BridgeStationBlock(BridgeStation station, Properties p) {
        super(p);
        this.station = station;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    /** FACING = côté de l'opérateur (vers le joueur qui le pose). */
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (station) {
            case COMMAND -> Block.box(2, 0, 2, 14, 15, 14);
            case HOLOTABLE -> Block.box(0, 0, 0, 16, 13, 16);
            case COMMS, SENSORS -> Block.box(1, 0, 1, 15, 15, 15);
            default -> Block.box(1, 0, 1, 15, 14, 15);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (station == BridgeStation.COMMAND && !player.isShiftKeyDown()) {
            if (!level.isClientSide) SeatEntity.sit(level, pos, player, state.getValue(FACING));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) Client.open(pos, station);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Isolé : jamais chargé sur un serveur dédié. */
    private static final class Client {
        static void open(BlockPos pos, BridgeStation st) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new fr.wecraft.rebirth.client.BridgeScreen(pos, st));
        }
    }

    /** Info-bulle de l'objet. */
    public static void tooltip(BridgeStation st, List<Component> tip) {
        tip.add(Component.literal(st.help).withStyle(ChatFormatting.GRAY));
        if (st == BridgeStation.COMMAND) tip.add(Component.literal("Accroupi + clic : écran d'état.").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Objet du poste avec son info-bulle. */
    public static class StationItem extends net.minecraft.world.item.BlockItem {
        public StationItem(BridgeStationBlock b, Item.Properties p) { super(b, p); }

        @Override
        public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
            tooltip(((BridgeStationBlock) getBlock()).station, tip);
        }
    }
}
