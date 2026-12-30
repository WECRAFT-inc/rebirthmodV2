package fr.wecraft.rebirth.local;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.screen.ScreenPayloads;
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
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Poste de travail d'un métier : ouvre la console Meridian directement sur les pages de ce métier
 * (terminal « WS-métier »). Consomme de l'électricité : à brancher sur le panneau de la pièce.
 */
public class WorkstationBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Trois formes : bureau avec écran, console debout, terminal mural. */
    public enum Style { DESK, CONSOLE, WALL }
    private static final VoxelShape DESK = Block.box(0, 0, 0, 16, 16, 16), CONSOLE = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape[] WALL = { Block.box(1, 2, 0, 15, 15, 6), Block.box(10, 2, 1, 16, 15, 15), Block.box(1, 2, 10, 15, 15, 16), Block.box(0, 2, 1, 6, 15, 15) };
    public final String job;
    public final Style style;

    public WorkstationBlock(Properties p, String job) { this(p, job, Style.DESK); }
    public WorkstationBlock(Properties p, String job, Style style) { super(p); this.job = job; this.style = style; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

    /** Sur une planète, la console s'ouvre sur la base. */
    public static String base(ServerPlayer p) { var m = fr.wecraft.rebirth.monde.Mondes.de(p.serverLevel()); return m != null && fr.wecraft.rebirth.nav.Navigation.colonies().containsKey(m.id) ? "&base=" + m.id : ""; }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return MapCodec.unit(this); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (style == Style.WALL && ctx.getClickedFace().getAxis().isHorizontal()) return defaultBlockState().setValue(FACING, ctx.getClickedFace());
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (style) { case CONSOLE -> CONSOLE; case WALL -> WALL[s.getValue(FACING).get2DDataValue()]; default -> DESK; };
    }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WorkstationBlockEntity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        PowerGrid g = PowerGrid.get(sp.server);
        if (g.linkOf(level, pos) == null && !sp.isCreative()) {
            sp.displayClientMessage(Component.literal("Poste non branché : reliez-le au panneau électrique de la pièce avec la trousse à outils.").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (!g.powered(level, pos) && !sp.isCreative()) {
            sp.displayClientMessage(Component.literal("Poste hors tension.").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (fr.wecraft.rebirth.atlas.Atlas.down() && !fr.wecraft.rebirth.identity.ShipAi.is(sp) && !sp.hasPermissions(2)) {
            sp.displayClientMessage(Component.literal("[MERIDIAN] Ordinateur de bord éteint : redémarrage en cours.").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        if (link == null || !link.online()) {
            sp.displayClientMessage(Component.literal("[MERIDIAN] Ordinateur de bord hors ligne.").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        java.util.UUID who = fr.wecraft.rebirth.identity.Identity.shipIdentity(sp);
        if (who == null && !sp.hasPermissions(2)) {
            sp.sendSystemMessage(Component.literal("[MERIDIAN] Aucune puce valide sur vous : accès refusé.").withStyle(ChatFormatting.RED));
            return InteractionResult.CONSUME;
        }
        String term = "WS-" + job + "-" + Integer.toHexString(pos.hashCode() & 0xFFFF).toUpperCase();
        link.requestConsoleUrl(who != null ? who : sp.getUUID(), who != null ? fr.wecraft.rebirth.identity.Identity.shipName(sp) : MeridianService.displayName(sp), term, false)
            .whenComplete((url, err) -> sp.server.execute(() -> PacketDistributor.sendToPlayer(sp,
                new ScreenPayloads.OpenComputer(pos, err == null ? url + "&ws=" + job + base(sp) : "", "default", "overview", "", 0, 0))));
        return InteractionResult.CONSUME;
    }
}
