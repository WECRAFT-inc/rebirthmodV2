package fr.wecraft.rebirth;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.wecraft.rebirth.debug.SelfTest;
import fr.wecraft.rebirth.event.ServerEvents;
import fr.wecraft.rebirth.gravity.ZoneGravityLink;
import fr.wecraft.rebirth.gravitycore.GravityCore;
import fr.wecraft.rebirth.section.SectionEvents;
import fr.wecraft.rebirth.space.SpaceEvents;
import fr.wecraft.rebirth.network.RebirthNetwork;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModCapabilities;
import fr.wecraft.rebirth.registry.ModCreativeTabs;
import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModFluids;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(RebirthMod.MODID)
public class RebirthMod {
    public static final String MODID = "rebirth";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RebirthMod(IEventBus modBus, ModContainer container) {
        fr.wecraft.rebirth.monde.Mondes.register();
        fr.wecraft.rebirth.deco.Deco.register();
        fr.wecraft.rebirth.deco.Grands.register();
        fr.wecraft.rebirth.cameleon.Cameleon.register();
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.cameleon.Cameleon.Gestes.class);
        ModBlocks.BLOCKS.register(modBus);
        fr.wecraft.rebirth.registry.ModArmorMaterials.MATERIALS.register(modBus);
        ModItems.ITEMS.register(modBus);
        fr.wecraft.rebirth.door.reader.CardHolderMenu.MENUS.register(modBus);
        fr.wecraft.rebirth.door.reader.CardCopyRecipe.SERIALIZERS.register(modBus);
        fr.wecraft.rebirth.weapon.WeaponItems.ITEMS.register(modBus);
        // Pack de ressources intégré : uniformes à la résolution d'un skin (Options > Packs de ressources)
        modBus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent e) -> e.addPackFinders(id("resourcepacks/uniformes_basiques"),
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES, net.minecraft.network.chat.Component.literal("Rebirth · uniformes basiques"),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN, false, net.minecraft.server.packs.repository.Pack.Position.TOP));
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        fr.wecraft.rebirth.registry.ModEntities.ENTITIES.register(modBus);
        fr.wecraft.rebirth.registry.ModSounds.SOUNDS.register(modBus);
        fr.wecraft.rebirth.registry.ModParticles.PARTICLES.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        fr.wecraft.rebirth.registry.ModFeatures.register(modBus);
        modBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(fr.wecraft.rebirth.registry.ModEntities.BETE.get(), fr.wecraft.rebirth.monde.Bete.attributs().build()));
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.monde.Lois.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.monde.Compagnon.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.monde.Colonie.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.perimetre.Perimetres.class);
        ModFluids.TYPES.register(modBus);
        ModFluids.FLUIDS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);

        modBus.addListener(ModCapabilities::register);
        modBus.addListener(RebirthNetwork::register);
        modBus.addListener(fr.wecraft.rebirth.food.Rations::onComponents);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.food.Rations::onEaten);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.food.Rations::onTooltip);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.stock.ShipInventory::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.shield.ShipEnvelope::onChunk);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.stock.ShipInventory::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.stock.ShipInventory::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.chip.ChipService::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.camera.Cameras::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.camera.CameraHack::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.giant.GravityCore::onCommands);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.camera.CameraHack::onLogin);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.camera.CameraHack::onLogout);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.damage.Damage::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.damage.Scorch::onTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent ev) -> {
            if (ev.getLevel() instanceof net.minecraft.server.level.ServerLevel sl) fr.wecraft.rebirth.damage.Scorch.get(sl.getServer()).forget(sl, ev.getPos());
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, fr.wecraft.rebirth.backup.SaveTransfer::onAboutToStart);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.backup.SaveTransfer::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.backup.SaveTransfer::onStopping);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.damage.Damage::onExplosion);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, fr.wecraft.rebirth.coroner.Coroner::onDrops);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.chip.ShipLights::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.chip.ShipLights::onChunk);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.chip.ShipLights::onLogin);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.chip.ShipLights::onStop);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.salle.Chantiers::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.salle.SalleCommandes::enregistrer);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.eject.Ejection::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.nav.Navettes::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.local.ExteriorShutterBlock::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.camera.CamTextures::onTick);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.camera.CamTextures::onStop);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.eject.Ejection::onCommands);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.chip.ChipService.onLogout(sp);
        });

        NeoForge.EVENT_BUS.register(new ServerEvents());
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.restraint.Restraint.INSTANCE);
        NeoForge.EVENT_BUS.register(new GravityCore());
        NeoForge.EVENT_BUS.register(new SectionEvents());
        NeoForge.EVENT_BUS.register(new SpaceEvents());
        NeoForge.EVENT_BUS.register(new fr.wecraft.rebirth.meridian.MeridianService());
        NeoForge.EVENT_BUS.register(new fr.wecraft.rebirth.nav.Navigation());
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.screen.Screens.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.meridian.HullScanner.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.build.BuildSmoother.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.build.ClTools.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.meridian.DeckCommands.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.screen.BlocHubCommands.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.Identity.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.work.Work.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.eco.Eco.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.Emotes.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.ShipAi.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.Intrusion.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.security.LockHack.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.IdentitySheet.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.Corpulence.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.identity.Uniforms.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.pa.PublicAddress.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.atmosphere.WorldFlags.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.nav.StarHazard.class);
        // Grosse mise à jour : réseau électrique, eau, appareils branchés, équipement porté
        fr.wecraft.rebirth.health.Health.init();
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.health.Health.class);
        fr.wecraft.rebirth.suit.Gear.ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.power.PowerGrid.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.atmosphere.ShipStores.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.power.Appliances.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.fire.Incendies.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.comms.Comms.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.water.WaterNetworks.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.suit.Gear.class);
        NeoForge.EVENT_BUS.register(fr.wecraft.rebirth.update.ModUpdater.class);
        fr.wecraft.rebirth.compat.RfCompat.init(modBus);
        ZoneGravityLink.init();
        fr.wecraft.rebirth.staff.Moderation.init();
        fr.wecraft.rebirth.parcel.Parcels.init();
        fr.wecraft.rebirth.zone.Protected.init();
        fr.wecraft.rebirth.atlas.Atlas.init();
        SelfTest.init();

        container.registerConfig(ModConfig.Type.COMMON, RebirthConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, fr.wecraft.rebirth.meridian.MeridianConfig.SPEC, "rebirth-server.toml");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
