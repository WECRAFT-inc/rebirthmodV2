package fr.wecraft.rebirth.giant;

import java.util.function.BiFunction;
import java.util.function.Supplier;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Cœur d'une machine géante : on pose ce seul bloc, la machine occupe toute son emprise. */
public class GiantCoreBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public final GiantSpec spec;
    private final Supplier<BlockEntityType<? extends GiantCoreBlockEntity>> type;
    private final BiFunction<BlockPos, BlockState, ? extends GiantCoreBlockEntity> factory;

    public GiantCoreBlock(Properties p, GiantSpec spec, Supplier<BlockEntityType<? extends GiantCoreBlockEntity>> type,
                          BiFunction<BlockPos, BlockState, ? extends GiantCoreBlockEntity> factory) {
        super(p);
        this.spec = spec; this.type = type; this.factory = factory;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return MapCodec.unit(this); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return factory.apply(pos, state); }

    /** Monde ← repère de la machine : lx vers la droite (vue de face), ly vers le haut, lz vers l'avant (négatif = derrière). */
    public static BlockPos local(BlockPos core, Direction facing, int lx, int ly, int lz) {
        Direction right = facing.getCounterClockWise();
        return core.relative(right, lx).above(ly).relative(facing, lz);
    }

    /** Volume solide d'une case de la machine : un cube, sauf pour ce qui est mince. */
    public net.minecraft.world.phys.shapes.VoxelShape forme(BlockState s, int lx, int ly, int lz) { return net.minecraft.world.phys.shapes.Shapes.block(); }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return forme(s, 0, 0, 0); }
    @Override protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }

    /** Pose la machine entière, sans joueur (salles préfabriquées). */
    public void poser(Level level, BlockPos pos, Direction f) {
        level.setBlock(pos, defaultBlockState().setValue(FACING, f), 3);
        setPlacedBy(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection().getOpposite();
        BlockPos core = ctx.getClickedPos();
        Level level = ctx.getLevel();
        for (int x = spec.minX(); x <= spec.maxX(); x++)
            for (int y = 0; y < spec.h(); y++)
                for (int z = 0; z < spec.d(); z++) {
                    BlockPos p = local(core, f, x, y, -z);
                    if (p.equals(core)) continue;
                    if (!level.getBlockState(p).canBeReplaced(ctx) || level.isOutsideBuildHeight(p)) {
                        if (ctx.getPlayer() != null && !level.isClientSide)
                            ctx.getPlayer().displayClientMessage(Component.literal("Pas assez de place : il faut " + spec.w() + " × " + spec.h() + " × " + spec.d()
                                    + " blocs libres (largeur × hauteur × profondeur, derrière le bloc visé).").withStyle(ChatFormatting.RED), true);
                        return null;
                    }
                }
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        if (placer instanceof net.minecraft.server.level.ServerPlayer sp && level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.nav.DistressBeacon b) b.owner(fr.wecraft.rebirth.identity.Identity.shipName(sp));
        Direction f = state.getValue(FACING);
        BlockState part = fr.wecraft.rebirth.registry.ModBlocks.GIANT_PART.get().defaultBlockState();
        for (int x = spec.minX(); x <= spec.maxX(); x++)
            for (int y = 0; y < spec.h(); y++)
                for (int z = 0; z < spec.d(); z++) {
                    BlockPos p = local(pos, f, x, y, -z);
                    if (p.equals(pos)) continue;
                    level.setBlock(p, part, 3);
                    if (level.getBlockEntity(p) instanceof GiantPartBlockEntity pb) pb.bind(pos, x, y, -z);
                }
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!n.is(this) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof GiantCoreBlockEntity be) be.removed();
            Direction f = s.getValue(FACING);
            for (int x = spec.minX(); x <= spec.maxX(); x++)
                for (int y = 0; y < spec.h(); y++)
                    for (int z = 0; z < spec.d(); z++) {
                        BlockPos p = local(pos, f, x, y, -z);
                        if (!p.equals(pos) && level.getBlockState(p).getBlock() instanceof GiantPartBlock) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
        }
        super.onRemove(s, level, pos, n, moving);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof GiantCoreBlockEntity be) return be.use(player);
        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> t) {
        return t == type.get() ? (lv, p, st, be) -> ((GiantCoreBlockEntity) be).tick() : null;
    }
}
