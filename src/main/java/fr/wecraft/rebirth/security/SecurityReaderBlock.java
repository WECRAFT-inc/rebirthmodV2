package fr.wecraft.rebirth.security;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lecteur de porte électronique, posé au mur à moins de 2 blocs d'une porte (il s'y lie, comme les lecteurs de carte) :
 * pavé à code, lecteur biométrique (reconnaît la personne, sans objet) ou lecteur polyvalent (carte, code, empreinte
 * au choix, ensemble ou séparément). Clic : s'identifier. Accroupi (propriétaire ou admin) : réglages.
 */
public class SecurityReaderBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = DirectionalBlock.FACING;

    public enum Kind {
        KEYPAD(SecurityLock.CODE, "Pavé à code"), BIOMETRIC(SecurityLock.BIO, "Lecteur biométrique"),
        MULTI(SecurityLock.CARD | SecurityLock.CODE | SecurityLock.BIO, "Lecteur polyvalent");
        public final int defaultModes; public final String label;
        Kind(int m, String l) { defaultModes = m; label = l; }
    }

    public final Kind kind;

    public SecurityReaderBlock(Properties p, Kind kind) {
        super(p);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new SecurityReaderBlock(p, kind)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getClickedFace()); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SecurityReaderBlockEntity(pos, state); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        float d = kind == Kind.KEYPAD ? 2.5f : 5f;
        return switch (s.getValue(FACING)) {
            case NORTH -> Block.box(4, 2, 16 - d, 12, 14, 16);
            case SOUTH -> Block.box(4, 2, 0, 12, 14, d);
            case WEST -> Block.box(16 - d, 2, 4, 16, 14, 12);
            case EAST -> Block.box(0, 2, 4, d, 14, 12);
            case UP -> Block.box(4, 0, 2, 12, d, 14);
            case DOWN -> Block.box(4, 16 - d, 2, 12, 16, 14);
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (!(level instanceof ServerLevel sl) || !(level.getBlockEntity(pos) instanceof SecurityReaderBlockEntity be)) return;
        if (by instanceof ServerPlayer sp) be.lock().claim(sp);
        var d = be.bind(sl);
        if (by instanceof Player p) p.displayClientMessage(d == null
                ? Component.literal("Aucune porte à moins de 2 blocs : " + kind.label.toLowerCase() + " sans effet.").withStyle(ChatFormatting.GOLD)
                : Component.literal(kind.label + " lié à la porte " + d.doorId() + (be.reprise ? " : réglages précédents repris." : ".") + " Accroupi + clic : réglages.").withStyle(ChatFormatting.AQUA), true);
        be.changed();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(state.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof SecurityReaderBlockEntity be) be.unbind(sl);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SecurityReaderBlockEntity be) {
            if (be.kind() == Kind.KEYPAD && SecurityService.pressKey(sp, be, pos, hit.getLocation(), state.getValue(FACING))) return InteractionResult.CONSUME;
            SecurityService.use(sp, be, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                                 net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // Les cartes (et porte-cartes) passent par le même contrôle : elles comptent comme « carte présentée ».
        if (stack.getItem() instanceof fr.wecraft.rebirth.door.reader.AccessCardItem || stack.getItem() instanceof fr.wecraft.rebirth.door.reader.CardHolderItem) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SecurityReaderBlockEntity be) SecurityService.use(sp, be, pos);
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Seuls le propriétaire et les admins le démontent (sinon : piratage ou thermite). */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof Lockable l) {
            SecurityLock k = l.lock();
            boolean allowed = k.burnt || k.owner == null || k.owner.equals(player.getUUID()) || player.isCreative() || player.hasPermissions(2);
            if (!allowed) return 0f;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }
}
