package fr.wecraft.rebirth.water;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Conduite d'eau : relie citernes, électrolyseurs, recycleurs… L'eau va des réservoirs les plus pleins vers les plus vides. */
public class WaterPipeBlock extends PipeBlock implements net.minecraft.world.level.block.EntityBlock {
    public static final MapCodec<WaterPipeBlock> CODEC = simpleCodec(WaterPipeBlock::new);

    public WaterPipeBlock(Properties p) {
        super(0.1875F, p);
        BlockState s = stateDefinition.any();
        for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        registerDefaultState(s);
    }

    @Override protected MapCodec<? extends PipeBlock> codec() { return CODEC; }
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WaterPipeBlockEntity(pos, state); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(NORTH, EAST, SOUTH, WEST, UP, DOWN); }

    public static boolean connects(BlockGetter level, BlockPos pos, Direction d) {
        BlockPos n = pos.relative(d);
        if (level.getBlockState(n).getBlock() instanceof WaterPipeBlock) return true;
        return level instanceof Level lv && lv.getCapability(Capabilities.FluidHandler.BLOCK, n, d.getOpposite()) != null;
    }

    private BlockState with(BlockGetter level, BlockPos pos) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), connects(level, pos, d));
        return s;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return with(c.getLevel(), c.getClickedPos()); }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor level, BlockPos pos, BlockPos np) {
        return s.setValue(PROPERTY_BY_DIRECTION.get(d), connects(level, pos, d));
    }

    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean m) {
        super.onPlace(s, level, pos, old, m);
        if (level instanceof ServerLevel sl && !old.is(this)) { WaterNetworks.get(sl).seed(pos); WaterNetworks.get(sl).markDirty(); }
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean m) {
        if (level instanceof ServerLevel sl && !n.is(this)) WaterNetworks.get(sl).markDirty();
        super.onRemove(s, level, pos, n, m);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) {
            WaterNetworks.Net net = WaterNetworks.get(sl).netOf(sl, pos);
            player.sendSystemMessage(net == null ? Component.literal("Conduite isolée.").withStyle(ChatFormatting.GRAY)
                    : Component.literal(String.format(java.util.Locale.ROOT, "Conduite d'eau : %d tronçons, %d réservoir(s) raccordé(s), %d mB/s en mouvement.",
                    net.pipes.size(), net.ends.size(), Math.round(net.flow * 2))).withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
