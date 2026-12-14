package fr.wecraft.rebirth.shield;

import com.mojang.serialization.MapCodec;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Générateur de champ de force : clic = marche/arrêt, accroupi + clic = état du bouclier. */
public class ForceFieldGeneratorBlock extends BaseEntityBlock {
    public static final MapCodec<ForceFieldGeneratorBlock> CODEC = simpleCodec(ForceFieldGeneratorBlock::new);
    public static final BooleanProperty ON = BlockStateProperties.ENABLED, ACTIVE = BlockStateProperties.POWERED;

    public ForceFieldGeneratorBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(ON, false).setValue(ACTIVE, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ON, ACTIVE); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Block.box(0, 0, 0, 16, 16, 16); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ForceFieldGeneratorBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.FORCE_FIELD_GENERATOR.get(), ForceFieldGeneratorBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            var srv = level.getServer();
            String st = ForceField.overloaded(srv) ? "effondré (surcharge)" : ForceField.up() ? "levé" : "baissé";
            player.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT, "Bouclier %s · charge %d %% · solidité %d %% · %d générateur(s) actif(s)",
                    st, Math.round(ForceField.charge() * 100), Math.round(ForceField.strength() * 100), ForceField.generators(srv))).withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }
        boolean on = !state.getValue(ON);
        if (on && level instanceof net.minecraft.server.level.ServerLevel sl && sl == fr.wecraft.rebirth.nav.Navigation.spaceLevel(sl.getServer()))
            ShipEnvelope.scanLoaded(sl);
        level.setBlock(pos, state.setValue(ON, on), 3);
        boolean fed = PowerGrid.get(level.getServer()).fraction(level, pos) > 0.9;
        player.displayClientMessage(Component.literal(on ? (fed ? "Générateur en marche : le bouclier monte en charge." : "Générateur en marche, mais pas assez de courant (220 kW).") : "Générateur arrêté.")
                .withStyle(on ? (fed ? ChatFormatting.AQUA : ChatFormatting.GOLD) : ChatFormatting.GRAY), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!level.isClientSide && !n.is(this)) PowerGrid.get(level.getServer()).forget(level, pos);
        super.onRemove(s, level, pos, n, moving);
    }
}
