package fr.wecraft.rebirth.window;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Case d'une fenêtre étanche (comme une porte, en plusieurs cases, dessinée par sa case de référence) : vitre teintée
 * transparente, cadre et croisillons selon le style, rideau de lamelles intégré qui se ferme ou se lève (clic droit,
 * redstone, interrupteur relié à la trousse).
 */
public class WindowBlock extends BaseEntityBlock {
    public static final MapCodec<WindowBlock> CODEC = simpleCodec(WindowBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    private static final VoxelShape X = Block.box(6, 0, 0, 10, 16, 16), Y = Block.box(0, 6, 0, 16, 10, 16), Z = Block.box(0, 0, 6, 16, 16, 10);

    public WindowBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(AXIS)) { case X -> X; case Y -> Y; default -> Z; };
    }

    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WindowBlockEntity(pos, state); }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.WINDOW.get(), WindowBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof WindowBlockEntity be && be.controller() != null) be.controller().toggle();
        return InteractionResult.CONSUME;
    }

    /** Colorant : teinte la vitre ; seau d'eau : la rend claire. */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                                  net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        boolean dye = stack.getItem() instanceof net.minecraft.world.item.DyeItem, water = stack.is(net.minecraft.world.item.Items.WATER_BUCKET);
        if (!dye && !water) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return net.minecraft.world.ItemInteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof WindowBlockEntity be && be.controller() != null) {
            var c = be.controller();
            if (dye) {
                int rgb = ((net.minecraft.world.item.DyeItem) stack.getItem()).getDyeColor().getTextureDiffuseColor() & 0xFFFFFF;
                if (c.tint() == rgb) return net.minecraft.world.ItemInteractionResult.CONSUME;
                c.setTint(rgb);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.DYE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
            } else {
                c.setTint(-1);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.4f);
            }
        }
        return net.minecraft.world.ItemInteractionResult.CONSUME;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof WindowBlockEntity be && be.controller() != null)
            be.controller().redstone(level.hasNeighborSignal(pos));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(state.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof WindowBlockEntity be) {
            WindowBlockEntity c = be.controller();
            if (c != null && !c.destroying) c.destroy(pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
