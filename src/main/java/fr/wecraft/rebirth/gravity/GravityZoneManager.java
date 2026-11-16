package fr.wecraft.rebirth.gravity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import fr.wecraft.rebirth.network.GravityZonesPayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Zones de gravité orientée d'une dimension (sauvegardées avec le monde, synchronisées aux clients). */
public class GravityZoneManager extends SavedData {
    private static final String DATA_NAME = "rebirth_gravity_zones";

    /** Ordre d'insertion conservé : en cas de chevauchement, la zone la plus récente l'emporte. */
    private final Map<String, GravityZone> zones = new LinkedHashMap<>();
    /** Mobs actuellement sous l'effet d'une zone (pour leur rendre leur gravité en sortie). */
    private final Set<UUID> affectedMobs = new HashSet<>();
    /** Zones chargées pas encore publiées pour la rotation des formes de blocs. */
    private boolean shapesPublished;

    public static GravityZoneManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(GravityZoneManager::new, GravityZoneManager::load, null), DATA_NAME);
    }

    public List<GravityZone> zones() {
        return List.copyOf(zones.values());
    }

    @Nullable
    public GravityZone get(String name) {
        return zones.get(name);
    }

    @Nullable
    public GravityZone zoneAt(Vec3 pos) {
        return findZone(zones.values(), pos);
    }

    /** Dernière zone (la plus récente) contenant la position. */
    @Nullable
    public static GravityZone findZone(Iterable<GravityZone> zones, Vec3 pos) {
        GravityZone found = null;
        for (GravityZone z : zones) if (z.contains(pos)) found = z;
        return found;
    }

    public void put(ServerLevel level, GravityZone zone) {
        zones.remove(zone.name());
        zones.put(zone.name(), zone);
        setDirty();
        broadcast(level);
    }

    public boolean remove(ServerLevel level, String name) {
        boolean removed = zones.remove(name) != null;
        if (removed) {
            setDirty();
            broadcast(level);
        }
        return removed;
    }

    public int clear(ServerLevel level) {
        int n = zones.size();
        zones.clear();
        setDirty();
        broadcast(level);
        return n;
    }

    // --- Synchronisation ---

    public void broadcast(ServerLevel level) {
        GravityShapes.setServerZones(level.dimension(), zones());
        PacketDistributor.sendToPlayersInDimension(level, payload(level));
    }

    public void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, payload(player.serverLevel()));
    }

    private GravityZonesPayload payload(ServerLevel level) {
        return new GravityZonesPayload(level.dimension().location(), zones());
    }

    // --- Mobs ---

    /** Applique les zones aux créatures (les joueurs sont gérés par {@link GravityField#updatePlayer}). */
    public void tickMobs(ServerLevel level) {
        if (!shapesPublished) {
            shapesPublished = true;
            GravityShapes.setServerZones(level.dimension(), zones());
        }
        Set<UUID> now = new HashSet<>();
        if (!zones.isEmpty()) {
            List<GravityZone> list = new ArrayList<>(zones.values());
            for (GravityZone z : list) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, z.box(), e -> !(e instanceof Player) && !e.isNoGravity())) {
                    if (now.contains(e.getUUID())) continue;
                    GravityZone effective = ZoneGravityLink.zoneFor(e, GravityChangerAPI.getGravityDirection(e));
                    if (effective == null) continue;
                    now.add(e.getUUID());
                    Vec3 g = effective.vector();
                    GravityField.applyAttributes(e, g);
                }
            }
        }
        for (UUID id : affectedMobs) {
            if (now.contains(id)) continue;
            Entity e = level.getEntity(id);
            if (e instanceof LivingEntity living) GravityField.clear(living);
        }
        affectedMobs.clear();
        affectedMobs.addAll(now);
    }

    // --- Persistance ---

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (GravityZone z : zones.values()) list.add(z.save());
        tag.put("zones", list);
        return tag;
    }

    private static GravityZoneManager load(CompoundTag tag, HolderLookup.Provider registries) {
        GravityZoneManager m = new GravityZoneManager();
        ListTag list = tag.getList("zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            GravityZone z = GravityZone.load(list.getCompound(i));
            m.zones.put(z.name(), z);
        }
        return m;
    }
}
