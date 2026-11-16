package fr.wecraft.rebirth.section;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Événements serveur des sections pivotées. */
public class SectionEvents {

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        SectionManager.get(event.getServer()).forceLoadAll(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        SectionManager.reset();
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        SectionManager.get(event.getServer()).flush(event.getServer());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) SectionManager.get(p.server).syncPlayer(p);
    }

    @SubscribeEvent
    public void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) SectionManager.get(p.server).syncPlayer(p);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) SectionManager.get(p.server).syncPlayer(p);
    }

    /** Le volume d'une section dans le vaisseau est réservé à la projection : on n'y pose pas de vrais blocs. */
    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() != SectionManager.STORAGE
                && SectionCollisions.sectionAt(level, event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != SectionManager.STORAGE) return;
        if (event.loadedFromDisk()) return;
        Entity entity = event.getEntity();
        // Pas de créatures dans le stockage
        if (entity instanceof Mob) {
            event.setCanceled(true);
            return;
        }
        // Objets et expérience produits dans une section (bloc cassé, machine...) → réapparaissent dans le vaisseau,
        // sauf si un constructeur travaille sur place dans le stockage.
        if (!(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb)) return;
        if (level.getNearestPlayer(entity, 24) != null) return;
        MinecraftServer server = level.getServer();
        SectionManager m = SectionManager.get(server);
        Section s = m.atStorage(BlockPos.containing(entity.position()));
        if (s == null) return;
        ServerLevel world = server.getLevel(s.dimension);
        if (world == null) return;
        Vec3 pos = s.storageToWorld(entity.position());
        Vec3 vel = s.transform.toWorld(entity.getDeltaMovement());
        Entity copy;
        if (entity instanceof ItemEntity item) {
            ItemEntity ie = new ItemEntity(world, pos.x, pos.y, pos.z, item.getItem().copy());
            ie.setDefaultPickUpDelay();
            copy = ie;
        } else {
            copy = new ExperienceOrb(world, pos.x, pos.y, pos.z, ((ExperienceOrb) entity).getValue());
        }
        copy.setDeltaMovement(vel);
        world.addFreshEntity(copy);
        event.setCanceled(true);
    }
}
