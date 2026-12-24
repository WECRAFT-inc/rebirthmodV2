package fr.wecraft.rebirth.safeline;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.SafelineAnchorBlock;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Câbles SAFELINE : une entité attachée à une poignée ne peut pas s'en éloigner de plus de la longueur du câble,
 * même aspirée par une décompression. Le câble des joueurs est conservé à la déconnexion et après redémarrage.
 */
public final class Safeline {
    public record Tether(ResourceKey<Level> dimension, BlockPos anchor) {}

    private static final Map<UUID, Tether> TETHERS = new HashMap<>();
    private static final String TAG = "rebirth_safeline";

    @Nullable
    public static Tether get(Entity e) {
        return TETHERS.get(e.getUUID());
    }

    public static boolean isTethered(Entity e) {
        Tether t = TETHERS.get(e.getUUID());
        return t != null && t.dimension() == e.level().dimension();
    }

    /** Point d'accroche du câble sur la poignée (monde). */
    public static Vec3 anchorPoint(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        Direction f = s.hasProperty(SafelineAnchorBlock.FACING) ? s.getValue(SafelineAnchorBlock.FACING) : Direction.UP;
        return Vec3.atCenterOf(pos).subtract(f.getStepX() * 0.3, f.getStepY() * 0.3, f.getStepZ() * 0.3);
    }

    public static void attach(Entity e, BlockPos anchor) {
        TETHERS.put(e.getUUID(), new Tether(e.level().dimension(), anchor.immutable()));
        if (e instanceof ServerPlayer p) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", e.level().dimension().location().toString());
            t.put("pos", NbtUtils.writeBlockPos(anchor));
            persisted(p).put(TAG, t);
        }
        sync(e, true, anchor);
    }

    /** Personnes accrochées à cette poignée. */
    public static java.util.List<Entity> on(ServerLevel level, BlockPos anchor) {
        java.util.List<Entity> l = new java.util.ArrayList<>();
        for (Map.Entry<UUID, Tether> t : TETHERS.entrySet()) if (t.getValue().anchor().equals(anchor) && t.getValue().dimension() == level.dimension()) {
            Entity e = level.getEntity(t.getKey());
            if (e != null) l.add(e);
        }
        return l;
    }

    /** Détache ; rend le câble au joueur (ou le lâche au sol) si {@code giveBack}. */
    public static void detach(Entity e, boolean giveBack) {
        Tether t = TETHERS.remove(e.getUUID());
        if (e instanceof ServerPlayer p) persisted(p).remove(TAG);
        if (t == null) return;
        sync(e, false, t.anchor());
        if (giveBack) {
            ItemStack cable = new ItemStack(ModItems.SAFELINE.get());
            if (!(e instanceof ServerPlayer p) || !p.getInventory().add(cable)) {
                e.level().addFreshEntity(new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(), cable));
            }
        }
    }

    private static CompoundTag persisted(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains("PlayerPersisted")) root.put("PlayerPersisted", new CompoundTag());
        return root.getCompound("PlayerPersisted");
    }

    private static void sync(Entity e, boolean attached, BlockPos anchor) {
        if (e.level() instanceof ServerLevel server) {
            PacketDistributor.sendToPlayersInDimension(server, new SafelinePayload(e.getId(), attached, anchor));
        }
    }

    /** Connexion / changement de dimension : restaure le câble du joueur et envoie ceux de la dimension. */
    public static void onJoin(ServerPlayer p) {
        CompoundTag t = persisted(p).getCompound(TAG);
        if (!t.isEmpty()) {
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim")));
            BlockPos pos = NbtUtils.readBlockPos(t, "pos").orElse(null);
            if (pos != null && dim == p.level().dimension()) attach(p, pos);
            else detach(p, true);
        }
        ServerLevel level = p.serverLevel();
        for (Map.Entry<UUID, Tether> en : TETHERS.entrySet()) {
            if (en.getValue().dimension() != level.dimension()) continue;
            Entity other = level.getEntity(en.getKey());
            if (other != null) PacketDistributor.sendToPlayer(p, new SafelinePayload(other.getId(), true, en.getValue().anchor()));
        }
    }

    public static void onLeave(ServerPlayer p) {
        TETHERS.remove(p.getUUID());
    }

    public static void clearAll() {
        TETHERS.clear();
    }

    /** Chaque tick de dimension : poignée disparue → câble rendu ; câble tendu → l'entité est retenue. */
    public static void tickLevel(ServerLevel level) {
        Iterator<Map.Entry<UUID, Tether>> it = TETHERS.entrySet().iterator();
        java.util.List<Entity> lost = new java.util.ArrayList<>();
        while (it.hasNext()) {
            Map.Entry<UUID, Tether> en = it.next();
            if (en.getValue().dimension() != level.dimension()) continue;
            Entity e = level.getEntity(en.getKey());
            if (e == null) continue;
            if (!e.isAlive() || !level.getBlockState(en.getValue().anchor()).is(ModBlocks.SAFELINE_ANCHOR.get())) {
                lost.add(e);
                continue;
            }
            constrain(e);
        }
        for (Entity e : lost) detach(e, true);
    }

    /** Empêche l'entité de s'éloigner de la poignée au-delà de la longueur du câble. */
    public static void constrain(Entity e) {
        Tether t = TETHERS.get(e.getUUID());
        if (t == null || t.dimension() != e.level().dimension()) return;
        double length = RebirthConfig.SAFELINE_LENGTH.get();
        Vec3 anchor = anchorPoint(e.level(), t.anchor());
        Vec3 center = e.getBoundingBox().getCenter();
        Vec3 off = center.subtract(anchor);
        double dist = off.length();
        if (dist <= length) return;
        Vec3 n = off.scale(1.0 / dist);
        // Joueurs : le client applique lui-même le câble (pas d'à-coups) ; le serveur ne corrige qu'un vrai écart.
        if (e instanceof ServerPlayer && dist <= length + 1.5) { e.fallDistance = 0; return; }
        if (dist > length + 3.0) {
            // Trop loin (téléportation, latence) : on ramène l'entité au bout du câble
            Vec3 target = anchor.add(n.scale(length)).subtract(center.subtract(e.position()));
            if (e instanceof ServerPlayer p) p.connection.teleport(target.x, target.y, target.z, p.getYRot(), p.getXRot());
            else e.teleportTo(target.x, target.y, target.z);
            e.setDeltaMovement(Vec3.ZERO);
        } else {
            Vec3 v = e.getDeltaMovement();
            double outward = v.dot(n);
            if (outward > 0) v = v.subtract(n.scale(outward));
            v = v.subtract(n.scale((dist - length) * 0.4));
            e.setDeltaMovement(v);
        }
        e.hurtMarked = true;
        e.fallDistance = 0;
    }

    /** Côté client, pour le joueur local : même contrainte, appliquée à la vitesse prédite (aucune correction réseau). */
    public static void constrainLocal(Entity e, BlockPos anchorPos) {
        double length = RebirthConfig.SAFELINE_LENGTH.get();
        Vec3 anchor = anchorPoint(e.level(), anchorPos);
        Vec3 off = e.getBoundingBox().getCenter().subtract(anchor);
        double dist = off.length();
        if (dist <= length || dist > length + 6) return;
        Vec3 n = off.scale(1.0 / dist);
        Vec3 v = e.getDeltaMovement();
        double outward = v.dot(n);
        if (outward > 0) v = v.subtract(n.scale(outward));
        e.setDeltaMovement(v.subtract(n.scale((dist - length) * 0.3)));
        e.fallDistance = 0;
    }

    private Safeline() {}
}
