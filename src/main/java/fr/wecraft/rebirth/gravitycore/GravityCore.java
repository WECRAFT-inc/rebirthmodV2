package fr.wecraft.rebirth.gravitycore;

import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Branchement NeoForge du moteur de gravité orientée.
 *
 * Moteur dérivé de « Gravity Changer » (Gaider10, Fusion Flux, qouteall, CyborgCabbage, NightEpiphany),
 * licence MIT — voir LICENSE-GravityChanger.txt.
 */
public class GravityCore {

    /** Tick du composant (client et serveur), équivalent du composant « ticking » de Cardinal Components. */
    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (GravityChangerAPI.canChangeGravity(entity)) {
            GravityChangerAPI.getGravityComponent(entity).tick();
        }
    }

    /** Un joueur commence à voir une entité : on lui envoie l'état de sa gravité. */
    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GravitySync.syncTo(player, event.getTarget());
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) GravitySync.syncTo(player, player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) GravitySync.syncTo(player, player);
    }

    @SubscribeEvent
    public void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) GravitySync.syncTo(player, player);
    }
}
