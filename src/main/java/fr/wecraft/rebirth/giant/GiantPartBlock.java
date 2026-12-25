package fr.wecraft.rebirth.giant;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Bloc fantôme occupant l'emprise d'une machine géante : invisible, solide, renvoie tout au cœur. */
public class GiantPartBlock extends BaseEntityBlock {
    public static final MapCodec<GiantPartBlock> CODEC = simpleCodec(GiantPartBlock::new);
    public GiantPartBlock(Properties p) { super(p); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GiantPartBlockEntity(pos, state); }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1.0f; }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }

    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
        if (l.getBlockEntity(p) instanceof GiantPartBlockEntity b && b.core() != null) { BlockState cs = l.getBlockState(b.core()); if (cs.getBlock() instanceof GiantCoreBlock g) return g.forme(cs, b.lx(), b.ly(), b.lz()); }
        return net.minecraft.world.phys.shapes.Shapes.block();
    }

    private static BlockPos core(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GiantPartBlockEntity pb ? pb.core() : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos c = core(level, pos);
        return c != null && level.getBlockEntity(c) instanceof GiantCoreBlockEntity be ? be.use(player) : InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState s, Player player) {
        BlockPos c = core(level, pos);
        if (c != null && !level.isClientSide) {
            BlockState cs = level.getBlockState(c);
            if (cs.getBlock() instanceof GiantCoreBlock) {
                if (!player.isCreative()) net.minecraft.world.level.block.Block.dropResources(cs, level, c, level.getBlockEntity(c), player, player.getMainHandItem());
                level.destroyBlock(c, false);
            }
        }
        return super.playerWillDestroy(level, pos, s, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState s, HitResult t, LevelReader level, BlockPos pos, Player p) {
        if (level instanceof Level lv) { BlockPos c = core(lv, pos); if (c != null) return new ItemStack(lv.getBlockState(c).getBlock()); }
        return ItemStack.EMPTY;
    }
}
