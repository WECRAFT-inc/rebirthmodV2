package fr.wecraft.rebirth.bridge;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/** Table holographique : projette le système en cours (étoile, orbites, planètes, vaisseau). Clic : niveau de zoom. */
public class HoloTableBlock extends BridgeStationBlock implements EntityBlock {
    public static final IntegerProperty ZOOM = IntegerProperty.create("zoom", 0, 2);
    static final String[] ZOOMS = {"système entier", "planètes intérieures", "abords du vaisseau"};

    public HoloTableBlock(Properties p) {
        super(BridgeStation.HOLOTABLE, p);
        registerDefaultState(defaultBlockState().setValue(ZOOM, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(ZOOM);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player.isShiftKeyDown() && player instanceof net.minecraft.server.level.ServerPlayer sp) { fr.wecraft.rebirth.nav.PlanetSheets.open(sp, ""); return InteractionResult.CONSUME; }
        if (!level.isClientSide) {
            int z = (state.getValue(ZOOM) + 1) % 3;
            level.setBlock(pos, state.setValue(ZOOM, z), 3);
            player.displayClientMessage(Component.literal("Projection : " + ZOOMS[z]).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new HoloTableBlockEntity(pos, state); }
}
