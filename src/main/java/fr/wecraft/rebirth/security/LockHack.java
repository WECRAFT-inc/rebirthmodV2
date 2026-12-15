package fr.wecraft.rebirth.security;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Piratage d'un lecteur ou d'un coffre au boîtier d'intrusion : un mini-jeu en trois épreuves côté client, et un temps
 * minimal passé à moins de 3 blocs (le boîtier « travaille »). S'éloigner, c'est tout perdre ; réussir ouvre
 * l'accès une minute. Le propriétaire est prévenu des échecs.
 */
public final class LockHack {
    private LockHack() {}

    private static final double RANGE = 3.5;
    private record Session(BlockPos pos, long start, int seconds, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim) {}
    private static final Map<UUID, Session> ACTIVE = new HashMap<>();

    public static boolean hackable(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Lockable || level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.door.reader.CardReaderBlockEntity;
    }

    public static void start(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        int seconds, lvl;
        String label;
        if (level.getBlockEntity(pos) instanceof Lockable l) { seconds = l.hackSeconds(); lvl = l.hackLevel(); label = l.label(); }
        else if (level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.door.reader.CardReaderBlockEntity) { seconds = 30; lvl = 1; label = "Lecteur de carte"; }
        else return;
        ACTIVE.put(p.getUUID(), new Session(pos.immutable(), level.getGameTime(), seconds, level.dimension()));
        JsonObject o = new JsonObject();
        o.addProperty("title", label);
        o.addProperty("seconds", seconds);
        o.addProperty("level", lvl);
        o.addProperty("seed", p.getRandom().nextInt(1 << 30));
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("hack", pos, o.toString()));
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 1.6f);
    }

    /** Le client a fini le mini-jeu (réussi ou raté). */
    public static void finish(ServerPlayer p, BlockPos pos, boolean ok) {
        Session s = ACTIVE.remove(p.getUUID());
        if (s == null || !s.pos.equals(pos)) return;
        ServerLevel level = p.serverLevel();
        long elapsed = (level.getGameTime() - s.start) / 20;
        if (!ok) { fail(p, level, pos, "Piratage raté : le dispositif a rejeté le boîtier."); return; }
        if (elapsed + 1 < s.seconds) { fail(p, level, pos, "Trop rapide : le boîtier n'a pas fini de travailler."); return; }
        level.playSound(null, pos, SoundEvents.ENDER_EYE_DEATH, SoundSource.BLOCKS, 0.7f, 1.6f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 25, 0.3, 0.3, 0.3, 0.1);
        if (level.getBlockEntity(pos) instanceof Lockable l) {
            l.lock().bypassUntil = level.getGameTime() + 20 * 60;
            l.changed();
            l.grant(p);
        } else if (level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.door.reader.CardReaderBlockEntity r) {
            var d = r.door(level);
            if (d != null) d.useByReader(p, true, true);
        }
        p.displayClientMessage(Component.literal("Accès forcé : ouvert pendant une minute.").withStyle(ChatFormatting.GREEN), true);
    }

    private static void fail(ServerPlayer p, ServerLevel level, BlockPos pos, String msg) {
        p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.RED), true);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1f, 0.5f);
        if (level.getBlockEntity(pos) instanceof Lockable l) {
            l.lock().lockedUntil = level.getGameTime() + 20 * 20;
            l.changed();
            if (l.lock().owner != null) {
                ServerPlayer owner = p.server.getPlayerList().getPlayer(l.lock().owner);
                if (owner != null && owner != p) owner.sendSystemMessage(Component.literal("[SÉCURITÉ] Tentative d'effraction sur « " + l.label() + " ».").withStyle(ChatFormatting.RED));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (ACTIVE.isEmpty() || e.getServer().getTickCount() % 10 != 0) return;
        ACTIVE.entrySet().removeIf(en -> {
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
            Session s = en.getValue();
            boolean lost = p == null || p.level().dimension() != s.dim || p.distanceToSqr(s.pos.getCenter()) > RANGE * RANGE || p.isDeadOrDying();
            if (lost && p != null) {
                p.displayClientMessage(Component.literal("Piratage interrompu : vous vous êtes éloigné.").withStyle(ChatFormatting.RED), true);
                PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("hack_abort", s.pos, "{}"));
            } else if (p != null && e.getServer().getTickCount() % 40 == 0) {
                p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, s.pos.getX() + 0.5, s.pos.getY() + 0.5, s.pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.05);
            }
            return lost;
        });
    }
}
