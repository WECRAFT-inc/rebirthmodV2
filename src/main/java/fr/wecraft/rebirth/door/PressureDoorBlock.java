package fr.wecraft.rebirth.door;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Case d'une porte pressurisée. Fermée : panneau de 4 px au milieu du bloc, étanche dans l'axe de la porte.
 * Ouverte : on passe et l'air aussi. Le dessin (cadre, panneaux coulissants) est fait par la case de référence.
 */
public class PressureDoorBlock extends BaseEntityBlock {
    public static final MapCodec<PressureDoorBlock> CODEC = simpleCodec(PressureDoorBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Axe perpendiculaire au plan de la porte. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    private static final VoxelShape X = Block.box(6, 0, 0, 10, 16, 16), Y = Block.box(0, 6, 0, 16, 10, 16), Z = Block.box(0, 0, 6, 16, 16, 10);

    public PressureDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(AXIS, Direction.Axis.Z));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, AXIS);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    private static VoxelShape panel(BlockState s) {
        return switch (s.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            default -> Z;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return panel(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(OPEN) ? Shapes.empty() : panel(state);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PressureDoorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.PRESSURE_DOOR.get(), level.isClientSide ? PressureDoorBlockEntity::clientTick : PressureDoorBlockEntity::serverTick);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // plaque de porte en main : c'est l'objet qui agit, la porte ne s'ouvre pas
        if (stack.getItem() instanceof fr.wecraft.rebirth.sign.DoorPlateItem) return net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof PressureDoorBlockEntity be && player instanceof ServerPlayer sp) {
            PressureDoorBlockEntity c = be.controller();
            if (c != null) c.useBy(sp);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PressureDoorBlockEntity be) {
            PressureDoorBlockEntity c = be.controller();
            if (c != null) c.redstoneChanged();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(state.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof PressureDoorBlockEntity be) {
            // Une case cassée : toute la porte tombe (un seul objet rendu).
            PressureDoorBlockEntity c = be.controller();
            if (c != null && !c.destroying) c.destroy(pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
