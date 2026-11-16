package fr.wecraft.rebirth.coroner;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Table d'autopsie : on y pose une housse mortuaire pleine (clic droit avec la housse). Main vide : lancer l'autopsie
 * (rester à côté) ; accroupi main vide : reprendre la housse. Deux blocs de long, comme un lit : la tête porte la
 * logique, le pied renvoie les clics vers elle.
 */
public class AutopsyTableBlock extends BaseEntityBlock {
    public static final MapCodec<AutopsyTableBlock> CODEC = simpleCodec(AutopsyTableBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.BedPart> PART = net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 15, 16);

    public AutopsyTableBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(OCCUPIED, false).setValue(PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD)); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, OCCUPIED, PART); }
    /** Le pied se pose sur la case visée, la tête devant, dans le sens du regard. */
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        net.minecraft.core.Direction f = ctx.getHorizontalDirection();
        BlockPos head = ctx.getClickedPos().relative(f);
        if (!ctx.getLevel().getBlockState(head).canBeReplaced(ctx) || !ctx.getLevel().getWorldBorder().isWithinBounds(head)) return null;
        return defaultBlockState().setValue(FACING, f).setValue(PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @javax.annotation.Nullable net.minecraft.world.entity.LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (!level.isClientSide) {
            level.setBlock(pos.relative(state.getValue(FACING)), state.setValue(PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), Block.UPDATE_ALL);
            level.blockUpdated(pos, net.minecraft.world.level.block.Blocks.AIR);
        }
    }

    static boolean head(BlockState s) { return s.getValue(PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD; }
    /** Case de la tête (logique, housse), depuis n'importe quelle moitié. */
    public static BlockPos headPos(BlockState s, BlockPos p) { return head(s) ? p : p.relative(s.getValue(FACING)); }
    static BlockPos otherPos(BlockState s, BlockPos p) { return head(s) ? p.relative(s.getValue(FACING).getOpposite()) : p.relative(s.getValue(FACING)); }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos o = otherPos(state, pos);
            BlockState os = level.getBlockState(o);
            if (os.is(this) && os.getValue(PART) != state.getValue(PART)) {
                // On casse la tête en dernier : elle rend la housse et l'objet (le pied ne lâche rien)
                level.setBlock(o, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, o, Block.getId(os));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return head(state) ? new AutopsyTableBlockEntity(pos, state) : null; }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, fr.wecraft.rebirth.registry.ModBlockEntities.AUTOPSY_TABLE.get(), (l, p, s, be) -> be.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !BodyBagItem.full(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(headPos(state, pos)) instanceof AutopsyTableBlockEntity be) be.place(player, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(headPos(state, pos)) instanceof AutopsyTableBlockEntity be) be.use(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!s.is(n.getBlock()) && level.getBlockEntity(pos) instanceof AutopsyTableBlockEntity be && !be.bag().isEmpty())
            Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, be.bag());
        super.onRemove(s, level, pos, n, moving);
        // Moitié retirée autrement (explosion, commande) : l'autre suit
        if (!s.is(n.getBlock()) && !level.isClientSide) {
            BlockPos o = otherPos(s, pos);
            BlockState os = level.getBlockState(o);
            if (os.is(this) && os.getValue(PART) != s.getValue(PART)) level.setBlock(o, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
