package fr.wecraft.rebirth.power;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Compteur de pièce : tous les appareils de la pièce s'y rattachent automatiquement, on peut y couper la pièce.
 * Clic droit : tableau. Accroupi + clic droit : rendre le courant à la pièce ou au pont. Les plombs du vaisseau, eux, se réarment au réacteur.
 */
public class PowerPanelBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<PowerPanelBlock> CODEC = simpleCodec(PowerPanelBlock::new);
    /** 0 : sous tension ; 1 : sauté ; 2 : coupé à la main. */
    public static final IntegerProperty STATE = IntegerProperty.create("state", 0, 2);
    private static final VoxelShape N = box(2, 1, 13, 14, 15, 16), S = box(2, 1, 0, 14, 15, 3), E = box(0, 1, 2, 3, 15, 14), W = box(13, 1, 2, 16, 15, 14);

    public PowerPanelBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STATE, 0)); }

    /** Compteur de pont (sinon compteur de pièce). */
    public boolean isDeckMeter() { return false; }

    protected String breakerId(ServerLevel sl, BlockPos pos) {
        if (!isDeckMeter()) return "room:" + PowerGrid.key(sl, pos);
        var p = PowerGrid.get(sl.getServer()).panel(sl, pos);
        return "deck:" + (p == null ? fr.wecraft.rebirth.power.ShipPlace.of(sl, pos).deck() : p.deck);
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, STATE); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(FACING)) { case SOUTH -> S; case EAST -> E; case WEST -> W; default -> N; };
    }

    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) PowerGrid.get(level.getServer()).addMeter(level, pos, isDeckMeter());
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState n, boolean moving) {
        if (!level.isClientSide && !n.is(this)) PowerGrid.get(level.getServer()).removePanel(level, pos);
        super.onRemove(s, level, pos, n, moving);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        PowerGrid g = PowerGrid.get(sl.getServer());
        if (player.isShiftKeyDown()) {
            String id = breakerId(sl, pos), err = g.reset(sl.getServer(), id, false);
            String ou = g.plombsSautes() ? PowerGrid.auReacteur(sl.getServer()) : null;
            boolean plombs = err == null && ou == null && g.rearmer(sl.getServer(), fr.wecraft.rebirth.identity.Identity.shipName(sp));
            if (err == null) g.setOpen(sl.getServer(), id, false);
            sp.displayClientMessage(Component.literal(err != null ? err : ou != null ? ou : plombs ? "Plombs réarmés." : isDeckMeter() ? "Pont sous tension." : "Pièce sous tension.").withStyle(ou != null ? ChatFormatting.GOLD : err == null ? ChatFormatting.GREEN : ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        PacketDistributor.sendToPlayer(sp, new PowerPayloads.PanelInfo(pos, g.panelInfo(sl.getServer(), sl, pos).toString()));
        return InteractionResult.CONSUME;
    }
}
