package fr.wecraft.rebirth.event;

import fr.wecraft.rebirth.atmosphere.Airtightness;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.LifeSupport;
import fr.wecraft.rebirth.command.RebirthCommand;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gravity.GravityField;
import fr.wecraft.rebirth.gravity.GravityZoneManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Événements de jeu côté serveur (bus NeoForge). */
public class ServerEvents {

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            CompartmentManager.get(level).tick(level);
            GasNetworks.get(level).tick(level);
            fr.wecraft.rebirth.atmosphere.Decompression.tick(level);
            fr.wecraft.rebirth.safeline.Safeline.tickLevel(level);
            GravityZoneManager.get(level).tickMobs(level);
            fr.wecraft.rebirth.gravity.EntityGravity.tick(level);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GravityField.updatePlayer(player);
            if (player.tickCount % 20 == 0) LifeSupport.tickPlayer(player);
            fr.wecraft.rebirth.suit.Suit.tickLamp(player);
        }
    }

    /** Tout changement de bloc (pose, casse, porte, piston, explosion...) peut ouvrir ou fermer une pièce. */
    @SubscribeEvent
    public void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            CompartmentManager.get(level).onBlockChanged(event.getPos());
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        GasNetworks.clearAll();
        fr.wecraft.rebirth.atmosphere.Decompression.clearAll();
        fr.wecraft.rebirth.safeline.Safeline.clearAll();
        fr.wecraft.rebirth.gravity.GravityShapes.clearServer();
    }

    @SubscribeEvent
    public void onTagsUpdated(TagsUpdatedEvent event) {
        Airtightness.clearCache();
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GravityZoneManager.get(player.serverLevel()).sync(player);
            fr.wecraft.rebirth.safeline.Safeline.onJoin(player);
            // Premier passage à bord : on remet le manuel (wiki) au joueur
            // (sous-tag « PlayerPersisted » : conservé après la mort)
            net.minecraft.nbt.CompoundTag root = player.getPersistentData();
            net.minecraft.nbt.CompoundTag data = root.getCompound("PlayerPersisted");
            if (!data.getBoolean("rebirth_manual_given")) {
                data.putBoolean("rebirth_manual_given", true);
                root.put("PlayerPersisted", data);
                player.getInventory().add(new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.MANUAL.get()));
            }
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer other && event.getEntity() instanceof ServerPlayer me)
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(me, new fr.wecraft.rebirth.suit.SuitPayloads.State(other.getId(),
                    fr.wecraft.rebirth.suit.Suit.lampOn(other), fr.wecraft.rebirth.suit.Jetpack.worn(other), fr.wecraft.rebirth.suit.Suit.thrusting(other)));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) fr.wecraft.rebirth.suit.Suit.logout(sp);
        if (event.getEntity() instanceof ServerPlayer player) {
            LifeSupport.clear(player);
            fr.wecraft.rebirth.drone.DronePilots.forget(player);
            fr.wecraft.rebirth.safeline.Safeline.onLeave(player);
        }
    }

    /** Clic gauche sur une structure protégée : on dit pourquoi elle ne s'entame pas. */
    @SubscribeEvent
    public void onLeftClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getAction() == net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START && !p.isCreative()
                && !p.getMainHandItem().is(fr.wecraft.rebirth.registry.ModItems.HULL_CUTTER.get()) && fr.wecraft.rebirth.zone.Protected.at(p.level(), e.getPos()))
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Structure du vaisseau : incassable sans découpeur d'ingénieur.").withStyle(net.minecraft.ChatFormatting.GOLD), true);
    }

    /** Accroupi, main vide, clic droit sur n'importe quel bloc : on se décroche de la SAFELINE. */
    @SubscribeEvent
    public void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer sp && sp.isShiftKeyDown() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && sp.getMainHandItem().isEmpty() && fr.wecraft.rebirth.safeline.Safeline.get(sp) != null) {
            fr.wecraft.rebirth.item.SafelineItem.unclip(sp);
            event.setCanceled(true);
        }
    }

    /** Mort : le câble SAFELINE tombe au sol. */
    @SubscribeEvent
    public void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide && fr.wecraft.rebirth.safeline.Safeline.get(event.getEntity()) != null) {
            fr.wecraft.rebirth.safeline.Safeline.detach(event.getEntity(), true);
        }
    }

    @SubscribeEvent
    public void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LifeSupport.clear(player);
            fr.wecraft.rebirth.safeline.Safeline.detach(player, true);
            GravityZoneManager.get(player.serverLevel()).sync(player);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) GravityZoneManager.get(player.serverLevel()).sync(player);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        RebirthCommand.register(event.getDispatcher(), event.getBuildContext());
        fr.wecraft.rebirth.nav.NavCommands.register(event.getDispatcher());
        fr.wecraft.rebirth.ship.ShipCommands.register(event.getDispatcher());
        fr.wecraft.rebirth.power.SystemsCommands.register(event.getDispatcher());
        fr.wecraft.rebirth.damage.Declencher.register(event.getDispatcher());
        fr.wecraft.rebirth.backup.SaveTransfer.register(event.getDispatcher());
    }
}
