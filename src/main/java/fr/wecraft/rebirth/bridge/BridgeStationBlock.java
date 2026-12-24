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
public class BridgeStationBlock extends HorizontalDirectionalBlock implements fr.wecraft.rebirth.block.VivantBlockEntity.Porteur {
    public static final MapCodec<BridgeStationBlock> CODEC = simpleCodec(p -> new BridgeStationBlock(BridgeStation.NAVIGATION, p));
    public final BridgeStation station;

    /** Poste simple, ou bureau double : moitié principale (le poste) et moitié secondaire (à gauche de l'opérateur). */
    public enum Part implements net.minecraft.util.StringRepresentable {
        SINGLE, MAIN, SIDE;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Part> PART =
            net.minecraft.world.level.block.state.properties.EnumProperty.create("part", Part.class);

    public BridgeStationBlock(BridgeStation station, Properties p) {
        super(p);
        this.station = station;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.SINGLE));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PART); }

    /** Côté de la moitié secondaire (à gauche de l'opérateur qui fait face au poste). */
    public static Direction sideDir(BlockState s) { return s.getValue(FACING).getCounterClockWise(); }

    /** Position du poste principal (pour la moitié secondaire, sa voisine). */
    public static BlockPos mainPos(BlockState s, BlockPos pos) {
        return s.getValue(PART) == Part.SIDE ? pos.relative(sideDir(s).getOpposite()) : pos;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        Part part = state.getValue(PART);
        if (part != Part.SINGLE) {
            BlockPos other = part == Part.MAIN ? pos.relative(sideDir(state)) : pos.relative(sideDir(state).getOpposite());
            BlockState os = level.getBlockState(other);
            if (os.is(this) && os.getValue(PART) != Part.SINGLE) {
                level.setBlock(other, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, other, Block.getId(os));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (!level.isClientSide && state.getValue(PART) == Part.MAIN)
            level.setBlock(pos.relative(sideDir(state)), state.setValue(PART, Part.SIDE), 3);
    }

    /** FACING = côté de l'opérateur (vers le joueur qui le pose). */
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        if (s.getValue(PART) == Part.SIDE) return Block.box(0, 0, 1, 16, 15, 15);
        return switch (station) {
            case COMMAND -> Block.box(2, 0, 2, 14, 15, 14);
            case HOLOTABLE -> Block.box(0, 0, 0, 16, 13, 16);
            default -> Block.box(1, 0, 1, 15, 16, 15);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (station == BridgeStation.COMMAND && !player.isShiftKeyDown()) {
            if (!level.isClientSide) SeatEntity.sit(level, pos, player, state.getValue(FACING));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) Client.open(mainPos(state, pos), station);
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

    /** Bureau double : pose la moitié principale et vérifie qu'il y a la place à côté. */
    public static class WideStationItem extends StationItem {
        public WideStationItem(BridgeStationBlock b, Item.Properties p) { super(b, p); }

        @Override
        public String getDescriptionId() { return getOrCreateDescriptionId(); }

        @Override
        protected BlockState getPlacementState(BlockPlaceContext c) {
            BlockState s = super.getPlacementState(c);
            if (s == null) return null;
            s = s.setValue(PART, Part.MAIN);
            BlockPos side = c.getClickedPos().relative(sideDir(s));
            return c.getLevel().getBlockState(side).canBeReplaced(c) && c.getLevel().getWorldBorder().isWithinBounds(side) ? s : null;
        }

        @Override
        public void registerBlocks(java.util.Map<Block, Item> map, Item item) { /* l'objet simple reste celui du bloc */ }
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
