package fr.wecraft.rebirth.deco;

import java.util.List;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Appareil de laboratoire : du décor. Un clic allume ou éteint ses voyants et ses pièces mobiles, il ne fait rien d'autre. */
public class AppareilLabo extends HorizontalDirectionalBlock implements fr.wecraft.rebirth.block.VivantBlockEntity.Porteur {
    public enum Kind {
        MICROSCOPE(Block.box(3, 0, 3, 13, 14, 13)), ANALYZER(Block.box(1, 0, 2, 15, 12, 14)), SYNTHESIZER(Block.box(0, 0, 0, 16, 16, 16)), INCUBATOR(Block.box(1, 0, 1, 15, 15, 15)), BENCH(Block.box(0, 0, 1, 16, 15, 15));
        final VoxelShape shape;
        Kind(VoxelShape s) { shape = s; }
    }
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public final Kind kind;

    public AppareilLabo(Properties p, Kind kind) { super(p); this.kind = kind; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false)); }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return MapCodec.unit(this); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return kind.shape; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        boolean on = !s.getValue(LIT); l.setBlock(p, s.setValue(LIT, on), Block.UPDATE_ALL);
        l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3f, on ? 1.5f : 1.2f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack st, Item.TooltipContext ctx, List<Component> l, TooltipFlag f) { l.add(Component.literal("Décor. Clic : allumer ou éteindre.").withStyle(ChatFormatting.GRAY)); }
}
