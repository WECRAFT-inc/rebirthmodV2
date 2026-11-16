package fr.wecraft.rebirth.block;

import java.util.List;
import java.util.Locale;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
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

/** Tuyau de gaz passif : relie les bouches, cuves et ports de machines voisins. */
public class GasPipeBlock extends PipeBlock {
    public static final MapCodec<GasPipeBlock> CODEC = simpleCodec(GasPipeBlock::new);

    public GasPipeBlock(Properties properties) {
        this(0.1875F, properties);
    }

    protected GasPipeBlock(float apothem, Properties properties) {
        super(apothem, properties);
        BlockState s = stateDefinition.any();
        for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        registerDefaultState(s);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    public static boolean connects(BlockGetter level, BlockPos pos, Direction dir) {
        BlockPos n = pos.relative(dir);
        if (level.getBlockState(n).getBlock() instanceof GasPipeBlock) return true;
        return level.getBlockEntity(n) instanceof GasNode node && node.connectsGas(dir.getOpposite());
    }

    public BlockState withConnections(BlockGetter level, BlockPos pos) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), connects(level, pos, d));
        return s;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return withConnections(ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(dir), connects(level, pos, dir));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel server && !oldState.is(this)) GasNetworks.get(server).markDirty();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !newState.is(this)) GasNetworks.get(server).markDirty();
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Clic droit : état du réseau (volumes reliés et leurs pressions). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            GasNetworks.Network net = GasNetworks.get(server).networkOfPipe(server, pos);
            if (net == null) {
                player.sendSystemMessage(Component.translatable("info.rebirth.pipe.none"));
            } else {
                List<GasHolder> holders = GasNetworks.holders(server, net);
                player.sendSystemMessage(Component.translatable("info.rebirth.pipe.network", net.pipes.size(), holders.size())
                        .withStyle(ChatFormatting.AQUA));
                for (GasHolder h : holders) player.sendSystemMessage(describe(h));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static Component describe(GasHolder h) {
        if (h.infinite()) {
            return Component.translatable(h.ambientPerM3().isEmpty() ? "info.rebirth.pipe.vacuum" : "info.rebirth.pipe.atmosphere");
        }
        return Component.literal(String.format(Locale.ROOT, " • %.1f m³ — %.1f kPa — ", h.volume(), h.pressureKPa()))
                .append(composition(h.gas()));
    }

    /** Ex : "O₂ 21 %, N₂ 78 %". */
    public static String composition(GasMix gas) {
        if (gas.isEmpty()) return "vide";
        StringBuilder sb = new StringBuilder();
        for (Substance s : Substance.VALUES) {
            double frac = gas.fraction(s);
            if (frac < 0.001) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(s.formula).append(' ').append(String.format(Locale.ROOT, frac >= 0.1 ? "%.0f %%" : "%.1f %%", frac * 100));
        }
        return sb.toString();
    }
}
