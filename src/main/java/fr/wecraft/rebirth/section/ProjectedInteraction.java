package fr.wecraft.rebirth.section;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * Interactions d'un joueur du vaisseau avec les blocs projetés d'une section : on les exécute sur le vrai bloc,
 * dans la dimension de stockage, en présentant au jeu un joueur « à l'endroit » (regard et gravité ramenés dans le
 * repère local) pour que la pose et l'orientation des blocs soient correctes, y compris pour les blocs moddés.
 */
public final class ProjectedInteraction {

    private record Mining(BlockPos storagePos, long startTick) {}

    private static final Map<UUID, Mining> MINING = new HashMap<>();

    @Nullable
    public static Section sectionAt(ServerLevel world, BlockPos worldPos) {
        if (world.dimension() == SectionManager.STORAGE) return null;
        return SectionCollisions.sectionAt(world, worldPos);
    }

    public static BlockHitResult toLocal(Section s, BlockHitResult hit) {
        return new BlockHitResult(s.worldToStorage(hit.getLocation()), s.transform.toLocal(hit.getDirection()),
                s.worldToStorage(hit.getBlockPos()), hit.isInside());
    }

    /**
     * Exécute une action avec le joueur présenté dans le repère local de la section :
     * orientation du regard convertie, gravité considérée « vers le bas ».
     */
    public static <T> T asLocal(ServerPlayer player, Section s, Supplier<T> action) {
        Vec3 local = s.transform.toLocal(player.getViewVector(1.0F)).normalize();
        float yaw = (float) (Mth.atan2(-local.x, local.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (Math.asin(Mth.clamp(-local.y, -1.0, 1.0)) * Mth.RAD_TO_DEG);
        float yRot = player.getYRot(), xRot = player.getXRot(), yRotO = player.yRotO, xRotO = player.xRotO, head = player.yHeadRot;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.yHeadRot = yaw;
        try {
            return GravityChangerAPI.getGravityComponent(player).withTemporaryDirection(Direction.DOWN, action);
        } finally {
            player.setYRot(yRot);
            player.setXRot(xRot);
            player.yRotO = yRotO;
            player.xRotO = xRotO;
            player.yHeadRot = head;
        }
    }

    /** Clic droit sur un bloc projeté (ouvrir, utiliser, poser un bloc contre lui...). */
    public static InteractionResult useItemOn(ServerPlayer player, Section s, ItemStack stack, InteractionHand hand, BlockHitResult worldHit) {
        ServerLevel storage = SectionManager.storageLevel(player.server);
        if (storage == null) return InteractionResult.FAIL;
        BlockHitResult local = toLocal(s, worldHit);
        // Le code vanilla construit son contexte de pose avec player.level() : on rattache donc temporairement
        // le joueur au niveau de stockage, sinon la pose viserait le vaisseau aux coordonnées du stockage.
        ServerLevel original = player.serverLevel();
        player.setServerLevel(storage);
        try {
            return asLocal(player, s, () -> player.gameMode.useItemOn(player, storage, stack, hand, local));
        } finally {
            player.setServerLevel(original);
        }
    }

    /** Casse d'un bloc projeté (créatif : immédiat ; survie : durée contrôlée). */
    public static void handleBreakAction(ServerPlayer player, Section s, BlockPos worldPos, ServerboundPlayerActionPacket.Action action) {
        ServerLevel storage = SectionManager.storageLevel(player.server);
        if (storage == null) return;
        BlockPos sp = s.worldToStorage(worldPos);
        BlockState state = storage.getBlockState(sp);
        long now = player.serverLevel().getGameTime();
        switch (action) {
            case START_DESTROY_BLOCK -> {
                if (state.isAir()) return;
                if (player.isCreative() || state.getDestroyProgress(player, storage, sp) >= 1.0F) {
                    destroy(player, storage, sp);
                    MINING.remove(player.getUUID());
                } else {
                    MINING.put(player.getUUID(), new Mining(sp, now));
                }
            }
            case STOP_DESTROY_BLOCK -> {
                Mining m = MINING.remove(player.getUUID());
                if (m == null || !m.storagePos().equals(sp) || state.isAir()) return;
                float progress = state.getDestroyProgress(player, storage, sp) * (now - m.startTick() + 1);
                if (progress >= 0.7F) destroy(player, storage, sp);
            }
            case ABORT_DESTROY_BLOCK -> MINING.remove(player.getUUID());
            default -> {}
        }
    }

    /** Équivalent de ServerPlayerGameMode#destroyBlock, appliqué au niveau de stockage. */
    private static void destroy(ServerPlayer player, ServerLevel storage, BlockPos sp) {
        BlockState state = storage.getBlockState(sp);
        if (state.isAir()) return;
        Block block = state.getBlock();
        if (block instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) return;
        if (player.blockActionRestricted(storage, sp, player.gameMode.getGameModeForPlayer())) return;
        if (CommonHooks.fireBlockBreak(storage, player.gameMode.getGameModeForPlayer(), player, sp, state).isCanceled()) return;

        BlockEntity be = storage.getBlockEntity(sp);
        BlockState newState = block.playerWillDestroy(storage, sp, state, player);
        if (player.isCreative()) {
            if (state.onDestroyedByPlayer(storage, sp, player, false, storage.getFluidState(sp))) block.destroy(storage, sp, newState);
            return;
        }
        ItemStack tool = player.getMainHandItem();
        ItemStack toolCopy = tool.copy();
        boolean canHarvest = newState.canHarvestBlock(storage, sp, player);
        tool.mineBlock(storage, newState, sp, player);
        boolean removed = state.onDestroyedByPlayer(storage, sp, player, canHarvest, storage.getFluidState(sp));
        if (removed) block.destroy(storage, sp, newState);
        if (removed && canHarvest) block.playerDestroy(storage, player, sp, newState, be, toolCopy);
    }

    private ProjectedInteraction() {}
}
