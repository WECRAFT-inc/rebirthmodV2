package fr.wecraft.rebirth.client;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.section.ClientSections;
import fr.wecraft.rebirth.section.Section;
import fr.wecraft.rebirth.section.SectionBlockGetter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Côté client : visée, et casse progressive des blocs projetés des sections. */
public final class ClientProjection {
    @Nullable
    private static BlockPos destroying;
    private static Direction destroyFace = Direction.UP;
    private static float progress;
    private static int soundCooldown;

    @Nullable
    public static ClientSections.Entry entryAt(BlockPos worldPos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return null;
        for (ClientSections.Entry e : ClientSections.inDimension(level.dimension())) {
            if (e.section.containsWorld(worldPos)) return e;
        }
        return null;
    }

    public static boolean isProjected(BlockPos worldPos) {
        ClientSections.Entry e = entryAt(worldPos);
        return e != null && !e.stateAtStorage(e.section.worldToStorage(worldPos)).isAir();
    }

    public static BlockState projectedState(BlockPos worldPos) {
        ClientSections.Entry e = entryAt(worldPos);
        if (e == null) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        return e.stateAtStorage(e.section.worldToStorage(worldPos));
    }

    // ------------------------------------------------------------------ Visée

    public static void pick(Minecraft mc, float partialTick) {
        Entity camera = mc.getCameraEntity();
        if (camera == null || mc.level == null || mc.player == null) return;
        var entries = ClientSections.inDimension(mc.level.dimension());
        if (entries.isEmpty()) return;
        double reach = mc.player.blockInteractionRange();
        Vec3 eye = camera.getEyePosition(partialTick);
        Vec3 end = eye.add(camera.getViewVector(partialTick).scale(reach));
        HitResult current = mc.hitResult;
        double best = current == null || current.getType() == HitResult.Type.MISS ? reach * reach
                : current.getLocation().distanceToSqr(eye);
        BlockHitResult found = null;
        for (ClientSections.Entry e : entries) {
            Section s = e.section;
            if (!s.worldBox().inflate(reach).contains(eye)) continue;
            Vec3 lf = s.worldToStorage(eye), lt = s.worldToStorage(end);
            BlockHitResult local = new SectionBlockGetter(e).clip(new ClipContext(lf, lt, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, camera));
            if (local.getType() != HitResult.Type.BLOCK || !s.containsStorage(local.getBlockPos())) continue;
            Vec3 loc = s.storageToWorld(local.getLocation());
            double d = loc.distanceToSqr(eye);
            if (d < best) {
                best = d;
                found = new BlockHitResult(loc, s.transform.toWorld(local.getDirection()), s.storageToWorld(local.getBlockPos()), local.isInside());
            }
        }
        if (found != null) {
            mc.hitResult = found;
            mc.crosshairPickEntity = null;
        }
    }

    // ------------------------------------------------------------------ Casse

    public static boolean startDestroy(BlockPos pos, Direction face) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return false;
        send(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, face);
        if (mc.player.isCreative()) {
            destroying = null;
            return true;
        }
        destroying = pos.immutable();
        destroyFace = face;
        progress = 0;
        return true;
    }

    public static boolean continueDestroy(BlockPos pos, Direction face) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;
        if (mc.player.isCreative()) {
            return startDestroy(pos, face);
        }
        if (destroying == null || !destroying.equals(pos)) return startDestroy(pos, face);
        ClientSections.Entry e = entryAt(pos);
        if (e == null) return false;
        BlockPos sp = e.section.worldToStorage(pos);
        BlockState state = e.stateAtStorage(sp);
        if (state.isAir()) {
            destroying = null;
            return false;
        }
        progress += state.getDestroyProgress(mc.player, new SectionBlockGetter(e), sp);
        if (soundCooldown-- <= 0) {
            soundCooldown = 4;
            var sound = state.getSoundType();
            mc.getSoundManager().play(new net.minecraft.client.resources.sounds.SimpleSoundInstance(sound.getHitSound(),
                    net.minecraft.sounds.SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F,
                    net.minecraft.util.RandomSource.create(), pos));
        }
        mc.level.destroyBlockProgress(mc.player.getId(), pos, Math.min(9, (int) (progress * 10.0F) - 1));
        if (progress >= 1.0F) {
            send(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, face);
            mc.level.destroyBlockProgress(mc.player.getId(), pos, -1);
            destroying = null;
            progress = 0;
        }
        return true;
    }

    public static void abortDestroy() {
        Minecraft mc = Minecraft.getInstance();
        if (destroying != null && mc.player != null && mc.level != null) {
            send(ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, destroying, destroyFace);
            mc.level.destroyBlockProgress(mc.player.getId(), destroying, -1);
        }
        destroying = null;
        progress = 0;
    }

    private static void send(ServerboundPlayerActionPacket.Action action, BlockPos pos, Direction face) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getConnection() == null) return;
        // Pas de prédiction côté client pour les blocs projetés : séquence 0 (le serveur se contente d'acquitter).
        mc.getConnection().send(new ServerboundPlayerActionPacket(action, pos, face, 0));
    }

    private ClientProjection() {}
}
