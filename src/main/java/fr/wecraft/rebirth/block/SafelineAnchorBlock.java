package fr.wecraft.rebirth.block;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.safeline.Safeline;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Poignée SAFELINE : se fixe sur n'importe quelle face. Clic droit avec un câble SAFELINE : s'y attacher ;
 * clic droit (n'importe quelle main) quand on y est attaché : se détacher et récupérer le câble.
 */
public class SafelineAnchorBlock extends DirectionalBlock {
    public static final MapCodec<SafelineAnchorBlock> CODEC = simpleCodec(SafelineAnchorBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.UP, Block.box(4, 0, 4, 12, 4, 12));
        SHAPES.put(Direction.DOWN, Block.box(4, 12, 4, 12, 16, 12));
        SHAPES.put(Direction.NORTH, Block.box(4, 4, 12, 12, 12, 16));
        SHAPES.put(Direction.SOUTH, Block.box(4, 4, 0, 12, 12, 4));
        SHAPES.put(Direction.WEST, Block.box(12, 4, 4, 16, 12, 12));
        SHAPES.put(Direction.EAST, Block.box(0, 4, 4, 4, 12, 12));
    }

    public SafelineAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.SAFELINE.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (player instanceof ServerPlayer sp) {
            Safeline.Tether t = Safeline.get(sp);
            if (t != null && t.anchor().equals(pos)) {
                // Même poignée, câble en main : on se décroche (le câble revient dans l'inventaire)
                Safeline.detach(sp, !sp.getAbilities().instabuild);
                level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0f, 1.2f);
                sp.displayClientMessage(Component.translatable("info.rebirth.safeline.detached"), true);
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (t != null) {
                // Déjà attaché ailleurs : on change de poignée sans consommer de câble
                Safeline.detach(sp, false);
            } else if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
            Safeline.attach(sp, pos);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0f, 1.2f);
            sp.displayClientMessage(Component.translatable("info.rebirth.safeline.attached"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            Safeline.Tether t = Safeline.get(sp);
            if (t != null && t.anchor().equals(pos)) {
                Safeline.detach(sp, !sp.getAbilities().instabuild);
                level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0f, 1.2f);
                sp.displayClientMessage(Component.translatable("info.rebirth.safeline.detached"), true);
            } else if (!Safeline.on(sp.serverLevel(), pos).isEmpty()) {
                // Câble de quelqu'un d'autre : accroupi, on le décroche de la poignée (il garde son câble, mais part à la dérive)
                var other = Safeline.on(sp.serverLevel(), pos).get(0);
                if (!sp.isShiftKeyDown()) { sp.displayClientMessage(Component.literal("Quelqu'un est accroché ici. Accroupi + clic droit : décrocher son câble."), true); return InteractionResult.CONSUME; }
                Safeline.detach(other, !(other instanceof ServerPlayer o && o.getAbilities().instabuild));
                level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0f, 0.9f);
                sp.displayClientMessage(Component.literal("Câble décroché de la poignée."), true);
                if (other instanceof ServerPlayer o) o.displayClientMessage(Component.literal("Votre SAFELINE vient d'être décrochée de sa poignée !").withStyle(net.minecraft.ChatFormatting.RED), true);
            } else {
                sp.displayClientMessage(Component.translatable("info.rebirth.safeline.hint"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
