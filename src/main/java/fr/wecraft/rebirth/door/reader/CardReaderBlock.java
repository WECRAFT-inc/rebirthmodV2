package fr.wecraft.rebirth.door.reader;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lecteur de carte mural. Posé à moins de 2 blocs d'une porte, il s'y lie. « Délié » : la porte sort du système
 * d'administration (plus de commande à distance). « Administré » : la console la voit et la gère toujours.
 * Clic droit avec une carte liée : ouvre ou ferme. Accroupi + clic droit avec une carte : la lie ou la retire
 * (pour tous les lecteurs de la porte).
 */
public class CardReaderBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = DirectionalBlock.FACING;
    private static final VoxelShape[] SHAPES = new VoxelShape[6];
    static {
        SHAPES[Direction.NORTH.ordinal()] = Block.box(5, 3, 15, 11, 13, 16);
        SHAPES[Direction.SOUTH.ordinal()] = Block.box(5, 3, 0, 11, 13, 1);
        SHAPES[Direction.WEST.ordinal()] = Block.box(15, 3, 5, 16, 13, 11);
        SHAPES[Direction.EAST.ordinal()] = Block.box(0, 3, 5, 1, 13, 11);
        SHAPES[Direction.UP.ordinal()] = Block.box(5, 0, 3, 11, 1, 13);
        SHAPES[Direction.DOWN.ordinal()] = Block.box(5, 15, 3, 11, 16, 13);
    }

    public final boolean managed;

    public CardReaderBlock(Properties p, boolean managed) {
        super(p);
        this.managed = managed;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new CardReaderBlock(p, managed)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getClickedFace()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).ordinal()]; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CardReaderBlockEntity(pos, state); }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (!(level instanceof ServerLevel sl) || !(level.getBlockEntity(pos) instanceof CardReaderBlockEntity be)) return;
        PressureDoorBlockEntity d = be.bind(sl, managed);
        if (by instanceof Player p) p.displayClientMessage(d == null
                ? Component.literal("Aucune porte à moins de 2 blocs : lecteur sans effet.").withStyle(ChatFormatting.GOLD)
                : Component.literal("Lecteur lié à la porte " + d.doorId() + (managed ? " (reste gérée par l'administration)." : " : la porte n'est plus commandable à distance.")).withStyle(ChatFormatting.AQUA), true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(state.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof CardReaderBlockEntity be) be.unbind(sl);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof CardHolderItem) {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof CardReaderBlockEntity be) {
                PressureDoorBlockEntity d = be.door(sl);
                if (d == null) { sp.displayClientMessage(Component.literal("Lecteur lié à aucune porte.").withStyle(ChatFormatting.GOLD), true); return ItemInteractionResult.CONSUME; }
                boolean ok = false;
                for (String id : CardHolderItem.ids(stack)) if (d.cardOk(id)) { ok = true; break; }
                d.useByReader(sp, true, ok);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(stack.getItem() instanceof AccessCardItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof CardReaderBlockEntity be) {
            PressureDoorBlockEntity d = be.door(sl);
            if (d == null) { sp.displayClientMessage(Component.literal("Lecteur lié à aucune porte.").withStyle(ChatFormatting.GOLD), true); return ItemInteractionResult.CONSUME; }
            d.useByReader(sp, true, d.cardOk(AccessCardItem.id(stack, sp.getRandom())));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof CardReaderBlockEntity be) {
            PressureDoorBlockEntity d = be.door(sl);
            if (d == null) { sp.displayClientMessage(Component.literal("Lecteur lié à aucune porte.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
            // Sans carte : un lecteur administré accepte la puce autorisée par la console ; un lecteur délié, jamais.
            d.useByReader(sp, false, managed && fr.wecraft.rebirth.door.Doors.canOpen(sp, d.doorId()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
