package fr.wecraft.rebirth.power;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La trousse à outils posée (décor). */
public class ToolkitBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ToolkitBlock> CODEC = simpleCodec(ToolkitBlock::new);
    private static final VoxelShape SHAPE = box(3, 0, 5, 13, 6, 11);
    public ToolkitBlock(Properties p) { super(p); }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    /** Main vide : on reprend la trousse. */
    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!level.isClientSide) {
            level.removeBlock(pos, false);
            net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.TOOLKIT.get());
            if (!player.getInventory().add(st)) player.drop(st, false);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.2f);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
}
