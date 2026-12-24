package fr.wecraft.rebirth.nav;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Poste de pilotage du Meridian : ouvre la commande de vol (poussée, virage, arrêt). Le vaisseau ne bouge pas dans
 * le monde ; c'est l'univers qui défile (planètes, étoiles, navettes à l'extérieur). Voir {@link ShipMotion}.
 */
public class HelmBlock extends HorizontalDirectionalBlock implements fr.wecraft.rebirth.block.VivantBlockEntity.Porteur {
    public static final MapCodec<HelmBlock> CODEC = simpleCodec(HelmBlock::new);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public HelmBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) Client.open(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Consigne reçue d'un joueur : il doit se trouver près d'un poste de pilotage. */
    public static void handle(HelmPayload p, Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        if (!(sp.level().getBlockState(p.pos()).getBlock() instanceof HelmBlock) || sp.distanceToSqr(p.pos().getCenter()) > 64) return;
        if (Navigation.jumping()) {
            sp.displayClientMessage(Component.literal("Saut en cours : commandes de vol verrouillées.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        double before = ShipMotion.throttle();
        ShipMotion.command(p.throttle(), p.turn());
        if ((before == 0) != (ShipMotion.throttle() == 0))
            MeridianNav.event("NAVIGATION", ShipMotion.throttle() == 0 ? "Arrêt des moteurs ordonné par " + sp.getName().getString() + "."
                    : "Moteurs engagés par " + sp.getName().getString() + " (" + Math.round(ShipMotion.throttle() * 100) + " %).");
    }

    /** Isolé : jamais chargé sur un serveur dédié. */
    private static final class Client {
        static void open(BlockPos pos) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new fr.wecraft.rebirth.client.HelmScreen(pos));
        }
    }
}
