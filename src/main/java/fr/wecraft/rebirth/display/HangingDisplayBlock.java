package fr.wecraft.rebirth.display;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Toile suspendue : une petite attache (au plafond, sous une passerelle, n'importe où) d'où pend une oriflamme,
 * une bannière ou un écusson, dans le vide. La toile ne bloque rien ; seule l'attache est solide.
 * Clic droit : format suivant de la même toile. Accroupi + clic droit : toile suivante.
 */
public class HangingDisplayBlock extends BaseEntityBlock {
    public static final MapCodec<HangingDisplayBlock> CODEC = simpleCodec(HangingDisplayBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Attache : au plafond (pend dessous), au mur (potence), au sol (pied). */
    public enum Mount implements net.minecraft.util.StringRepresentable {
        CEILING, WALL, FLOOR;
        @Override public String getSerializedName() { return name().toLowerCase(); }
    }
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Mount> MOUNT = net.minecraft.world.level.block.state.properties.EnumProperty.create("mount", Mount.class);
    private static final VoxelShape SHAPE = Block.box(5, 13, 5, 11, 16, 11), FLOOR = Block.box(3, 0, 3, 13, 3, 13);
    private static final VoxelShape[] WALL = { Block.box(5, 9, 0, 11, 16, 2), Block.box(14, 9, 5, 16, 16, 11), Block.box(5, 9, 14, 11, 16, 16), Block.box(0, 9, 5, 2, 16, 11) };

    public HangingDisplayBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MOUNT, Mount.CEILING));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, MOUNT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        if (face == Direction.UP) return defaultBlockState().setValue(MOUNT, Mount.FLOOR).setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        if (face == Direction.DOWN) return defaultBlockState().setValue(MOUNT, Mount.CEILING).setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        return defaultBlockState().setValue(MOUNT, Mount.WALL).setValue(FACING, face);
    }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(MOUNT)) {
            case FLOOR -> FLOOR;
            case WALL -> WALL[s.getValue(FACING).get2DDataValue()];   // sud, ouest, nord, est : la plaque est côté mur
            default -> SHAPE;
        };
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new HangingDisplayBlockEntity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HangingDisplayBlockEntity be)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        be.setDesign(player.isShiftKeyDown() ? HangingDesigns.nextFamily(be.design()) : HangingDesigns.nextSize(be.design(), false));
        HangingDesigns.Design d = HangingDesigns.get(be.design());
        if (d != null) player.displayClientMessage(Component.translatable("painting.rebirth." + d.id() + ".title"), true);
        return InteractionResult.CONSUME;
    }
}
