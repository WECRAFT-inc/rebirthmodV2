package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.space.ClientHyperspace;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Point d'entrée client uniquement (jamais chargé sur serveur dédié). */
@Mod(value = RebirthMod.MODID, dist = Dist.CLIENT)
public class RebirthClient {

    /** Touche du manuel de bord (wiki) : ouvre la page du bloc visé. J par défaut. */
    public static final net.minecraft.client.KeyMapping MANUAL_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.manual", org.lwjgl.glfw.GLFW.GLFW_KEY_J, "key.categories.rebirth");

    /** Menu de bord (puce, présentations, aide) : N. Menu admin : F9. Accepter une présentation : Y. */
    public static final net.minecraft.client.KeyMapping MENU_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.menu", org.lwjgl.glfw.GLFW.GLFW_KEY_N, "key.categories.rebirth");
    public static final net.minecraft.client.KeyMapping ADMIN_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.admin", org.lwjgl.glfw.GLFW.GLFW_KEY_F9, "key.categories.rebirth");
    public static final net.minecraft.client.KeyMapping ACCEPT_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.accept", org.lwjgl.glfw.GLFW.GLFW_KEY_Y, "key.categories.rebirth");

    /** Gestes : saluer (G), garde-à-vous (H), marche au pas (U). */
    public static final net.minecraft.client.KeyMapping SALUTE_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.salute", org.lwjgl.glfw.GLFW.GLFW_KEY_G, "key.categories.rebirth");
    public static final net.minecraft.client.KeyMapping ATTENTION_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.attention", org.lwjgl.glfw.GLFW.GLFW_KEY_H, "key.categories.rebirth");
    public static final net.minecraft.client.KeyMapping MARCH_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.march", org.lwjgl.glfw.GLFW.GLFW_KEY_U, "key.categories.rebirth");

    /** Ordinateur de bord : ouvrir ou couper sa diffusion (I). Sans effet pour les autres. */
    public static final net.minecraft.client.KeyMapping CAST_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.ai_cast", org.lwjgl.glfw.GLFW.GLFW_KEY_I, "key.categories.rebirth");

    public RebirthClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, RebirthClientConfig.SPEC);
        ShaderPackInstaller.install();
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        // Raccourci vers les volumes du mod depuis Options > Musique et sons
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) -> {
            if (e.getScreen() instanceof net.minecraft.client.gui.screens.options.SoundOptionsScreen sos)
                e.addListener(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.translatable("rebirth.configuration.soundsButton"),
                        b -> net.minecraft.client.Minecraft.getInstance().setScreen(new fr.wecraft.rebirth.client.sound.AlarmVolumeScreen(sos)))
                        .bounds(sos.width - 128, 6, 122, 20).build());
        });
        modBus.addListener(RebirthClient::registerLayers);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) ->
                e.register(fr.wecraft.rebirth.door.reader.CardHolderMenu.TYPE.get(), fr.wecraft.rebirth.client.inventory.CardHolderScreen::new));
        // Zones de gravité : modèles de blocs tournés vers le nouveau sol (compatible Sodium / Embeddium).
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult e) ->
                e.getModels().replaceAll((k, m) -> "inventory".equals(k.variant()) || "standalone".equals(k.variant())
                        || m instanceof fr.wecraft.rebirth.client.gravity.GravityRotatedModel ? m : new fr.wecraft.rebirth.client.gravity.GravityRotatedModel(m)));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> fr.wecraft.rebirth.client.uniform.ClientUniforms.reload()));
        // Uniformes : calque ajouté aux deux silhouettes de joueur
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers e) -> {
            for (net.minecraft.client.resources.PlayerSkin.Model skin : e.getSkins()) {
                if (e.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r) {
                    r.addLayer(new fr.wecraft.rebirth.client.uniform.UniformLayer(r, e.getEntityModels()));
                    r.addLayer(new fr.wecraft.rebirth.client.monde.EpauleLayer(r));
                }
            }
        });
        modBus.addListener(RebirthClient::registerSkies);
        modBus.addListener(HyperspacePortal::registerShaders);
        // portes : icône = modèle 3D de la porte
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
            var ext = new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() { return DoorItemRenderer.get(); }
            };
            fr.wecraft.rebirth.door.DoorSizes.ITEMS.values().forEach(d -> e.registerItem(ext, d.get()));
            var signs = new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() { return fr.wecraft.rebirth.client.sign.SignItemRenderer.get(); }
            };
            e.registerItem(signs, fr.wecraft.rebirth.registry.ModItems.SHIP_SIGN.get(), fr.wecraft.rebirth.registry.ModItems.MEMORIAL_PLAQUE.get(), fr.wecraft.rebirth.registry.ModItems.DOOR_PLATE.get());
        });
        modBus.addListener(RebirthClient::registerFluidRendering);
        fr.wecraft.rebirth.client.weapon.ClientGuns.init(modBus);
        UpdateClient.init(modBus);
        fr.wecraft.rebirth.client.chip.ClientChip.init(modBus);
        fr.wecraft.rebirth.client.GearSlotFrames.init();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.sound.AlarmVolume::onPlaySound);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.sound.AlarmVolume::onClientCommands);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.emote.ClientEmotes::onRenderHand);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent e) -> {
            e.register(ClientSuit.LAMP_KEY);
            e.register(fr.wecraft.rebirth.client.health.ClientHealth.BODY_KEY); e.register(MANUAL_KEY); e.register(MENU_KEY); e.register(ADMIN_KEY); e.register(ACCEPT_KEY);
            e.register(SALUTE_KEY); e.register(ATTENTION_KEY); e.register(MARCH_KEY); e.register(CAST_KEY);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderNameTagEvent e) -> fr.wecraft.rebirth.client.identity.ClientIdentity.onNameTag(e));
        // Accroupi + clic droit main vide sur quelqu'un : menu d'identité (se présenter, demander, fouiller…)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract e) -> {
            if (!e.getLevel().isClientSide() || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
            if (!(e.getTarget() instanceof net.minecraft.world.entity.player.Player t) || !e.getEntity().isShiftKeyDown() || !e.getEntity().getMainHandItem().isEmpty()) return;
            fr.wecraft.rebirth.client.identity.FaceScreen.request(t.getUUID());
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            e.setCanceled(true);
        });
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.SCREEN.get(), fr.wecraft.rebirth.client.screen.ScreenRenderer::new));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(fr.wecraft.rebirth.registry.ModEntities.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.HOLO_TABLE.get(), HoloTableRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.SECURITY_READER.get(), fr.wecraft.rebirth.client.security.SecurityReaderRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.SHIP_SIGN.get(), fr.wecraft.rebirth.client.sign.ShipSignRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.WINDOW.get(), WindowRenderer::new);
        });
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(fr.wecraft.rebirth.registry.ModEntities.CORPSE.get(), fr.wecraft.rebirth.client.coroner.CorpseRenderer::new));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(fr.wecraft.rebirth.registry.ModEntities.GLOWSTICK.get(), ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 0.75f, true)));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.HANGING_DISPLAY.get(), fr.wecraft.rebirth.client.display.HangingDisplayRenderer::new));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.PRESSURE_DOOR.get(), fr.wecraft.rebirth.client.PressureDoorRenderer::new));
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.AIRLOCK_CORE.get(), AirlockCoreRenderer::new));
        modBus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> fr.wecraft.rebirth.client.giant.AnimatedBlocks.register(e));      // avant les rendus propres à un bloc, qui gardent la main
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load e) -> fr.wecraft.rebirth.client.giant.AnimatedBlocks.onChunk(e));
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(DisplayIcons::register));
        if (fr.wecraft.rebirth.compat.RfCompat.loaded())
            modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(RfClientHook::bind));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance();
            fr.wecraft.rebirth.client.screen.ClientScreens.tick();
            ClientAirlock.tick(); fr.wecraft.rebirth.client.salle.ClientSalle.tick();
            MouseGuard.tick(mc);
            if (mc.player != null && !mc.isPaused()) {
                net.minecraft.core.BlockPos tether = fr.wecraft.rebirth.safeline.ClientSafelines.TETHERS.get(mc.player.getId());
                if (tether != null) fr.wecraft.rebirth.safeline.Safeline.constrainLocal(mc.player, tether);
            }
            ClientSuit.tick();
            RebirthHud.tick();
            HyperspaceSounds.tick();
            fr.wecraft.rebirth.client.emote.ClientEmotes.tick();
            fr.wecraft.rebirth.client.uniform.AiCast.tick();
            while (CAST_KEY.consumeClick()) if (mc.screen == null && mc.player != null && fr.wecraft.rebirth.client.uniform.ClientUniforms.canCast(mc)) mc.player.connection.sendCommand("ia diffuser");
            while (SALUTE_KEY.consumeClick()) if (mc.screen == null && mc.player != null) mc.player.connection.sendCommand("geste salut");
            while (ATTENTION_KEY.consumeClick()) if (mc.screen == null && mc.player != null) mc.player.connection.sendCommand("geste gardeavous");
            while (MARCH_KEY.consumeClick()) if (mc.screen == null && mc.player != null) mc.player.connection.sendCommand("geste marche");
            fr.wecraft.rebirth.client.health.ClientHealth.tick();
            while (MANUAL_KEY.consumeClick()) {
                if (mc.screen == null && mc.player != null) fr.wecraft.rebirth.client.wiki.WikiScreen.openContextual();
            }
            while (MENU_KEY.consumeClick())
                if (mc.screen == null && mc.player != null) fr.wecraft.rebirth.client.identity.ClientIdentity.send(fr.wecraft.rebirth.client.identity.ClientIdentity.act("menu"));
            while (ADMIN_KEY.consumeClick())
                if (mc.screen == null && mc.player != null) fr.wecraft.rebirth.client.identity.ClientIdentity.send(fr.wecraft.rebirth.client.identity.ClientIdentity.act("admin"));
            while (ACCEPT_KEY.consumeClick())
                if (mc.screen == null && mc.player != null) fr.wecraft.rebirth.client.identity.ClientIdentity.send(fr.wecraft.rebirth.client.identity.ClientIdentity.act("accept"));
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RecipesUpdatedEvent e) -> fr.wecraft.rebirth.client.wiki.WikiData.invalidate());
        NeoForge.EVENT_BUS.addListener(RebirthClient::spaceFog);
        fr.wecraft.rebirth.client.drone.DroneView.init(modBus);
        StarWatch.init();
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, ShieldRenderer::onRender);   // après la lentille du trou de ver, qui ne doit pas le courber
        NeoForge.EVENT_BUS.addListener(ZoneView::onRender);
        NeoForge.EVENT_BUS.addListener(ZoneView::onInput);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.salle.ClientMontage::rendre);
        NeoForge.EVENT_BUS.addListener(EntryCinematic::onCamera);
        NeoForge.EVENT_BUS.addListener(RebirthClient::planetFog);
        NeoForge.EVENT_BUS.addListener(ClientAirlock::preview);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.salle.ClientSalle::apercu);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> fr.wecraft.rebirth.client.salle.ClientSalle.quitter());
        NeoForge.EVENT_BUS.addListener(RebirthVisuals::onRender);
        NeoForge.EVENT_BUS.addListener(RebirthHud::onLayerPre);
        NeoForge.EVENT_BUS.addListener(ContainerStyle::onBackground);
        NeoForge.EVENT_BUS.addListener(ContainerStyle::onInit);
        NeoForge.EVENT_BUS.addListener(ContainerStyle::onForeground);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ui.InventoryLayout::onInitPre);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ui.ContainerLayout::onInitPre);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ui.ChatPanel::onOpen);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ui.InventoryLayout::onInitPost);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ui.InventoryLayout::onRenderPre);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.monde.Compagnie::onOuvrir);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.monde.Compagnie::onClic);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.monde.Compagnie::onMolette);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.monde.Compagnie::onRendu);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ui.BaliseScreen::onOpen);
        NeoForge.EVENT_BUS.addListener(ContainerStyle::onTooltip);
        NeoForge.EVENT_BUS.addListener(RebirthHud::onLayerPost);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent e) -> RebirthHud.wake());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ClientSuit.clear();
            ClientHyperspace.clear();
            fr.wecraft.rebirth.safeline.ClientSafelines.clear();
            fr.wecraft.rebirth.client.screen.ClientScreens.clear();
            fr.wecraft.rebirth.client.emote.ClientEmotes.clear();
            fr.wecraft.rebirth.client.pa.ClientVoice.clear();
            fr.wecraft.rebirth.client.uniform.ClientUniforms.clear();
            fr.wecraft.rebirth.client.uniform.AiCast.clear();
        });
        SafelineRenderer.init();
        ClientRestraint.init();
        fr.wecraft.rebirth.client.damage.ClientPanels.init();
        fr.wecraft.rebirth.client.damage.ClientScorch.init();
        PlanetRenderer.init();
        HyperspacePortal.init();
        ClientShipPose.init();
        PlanetSkyRenderer.init();
        fr.wecraft.rebirth.client.monde.MondeClient.init(modBus);
        CorpulenceRender.init();
        ClientSelfTest.init();
        SectionRenderer.init();
    }

    /** Liaison du programme Meridian au bureau Refurbished Furniture (classe chargée seulement si le mod est là). */
    private static final class RfClientHook {
        static void bind() {
            fr.wecraft.rebirth.compat.rf.MeridianProgramGraphics.bind();
        }
    }

    private static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(RebirthMod.id("environment_hud"), new EnvironmentHud());
        event.registerAboveAll(RebirthMod.id("hotbar"), new fr.wecraft.rebirth.client.hud.HotbarHud());
        event.registerAboveAll(RebirthMod.id("vitals"), new fr.wecraft.rebirth.client.hud.VitalsHud());
        event.registerAboveAll(RebirthMod.id("gauges"), new RebirthHud());
        event.registerAboveAll(RebirthMod.id("body"), new fr.wecraft.rebirth.client.health.BodyHud());
        event.registerAboveAll(RebirthMod.id("ai_cast"), fr.wecraft.rebirth.client.uniform.AiCast::hud);
        event.registerAboveAll(RebirthMod.id("atmo_entry"), new EntryCinematic());
        event.registerAboveAll(RebirthMod.id("hyperspace_timer"), new HyperspaceHud());
        event.registerAboveAll(RebirthMod.id("star_hazard"), new StarHud());
    }

    /** Liquides du mod : texture de l'eau teintée (affichage dans les interfaces d'autres mods). */
    private static void registerFluidRendering(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        for (fr.wecraft.rebirth.registry.ModFluids.Entry e : fr.wecraft.rebirth.registry.ModFluids.ALL) {
            final int color = e.color;
            event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                @Override
                public net.minecraft.resources.ResourceLocation getStillTexture() {
                    return net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/water_still");
                }

                @Override
                public net.minecraft.resources.ResourceLocation getFlowingTexture() {
                    return net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/water_flow");
                }

                @Override
                public int getTintColor() {
                    return color;
                }
            }, e.type.get());
        }
    }

    private static void registerSkies(RegisterDimensionSpecialEffectsEvent event) {
        event.register(SpaceSkyEffects.ID, new SpaceSkyEffects());
    }

    /** Pas de brouillard coloré dans l'espace : l'horizon reste noir. */
    private static void spaceFog(ViewportEvent.ComputeFogColor event) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.effects() instanceof SpaceSkyEffects) {
            event.setRed(0);
            event.setGreen(0);
            event.setBlue(0);
            return;
        }
        // Sur une planète : l'horizon prend la couleur de son atmosphère
        var home = PlanetSkyRenderer.home();
        if (home == null || level == null) return;
        int c = home.atmosphere();
        float day = 1f - level.getStarBrightness((float) event.getPartialTick()) * 2f;
        float k = home.rethium() ? 0.92f : 0.55f, lum = 0.25f + 0.75f * Math.max(0, Math.min(1, day));
        event.setRed(event.getRed() * (1 - k) + ((c >> 16) & 255) / 255f * k * lum);
        event.setGreen(event.getGreen() * (1 - k) + ((c >> 8) & 255) / 255f * k * lum);
        event.setBlue(event.getBlue() * (1 - k) + (c & 255) / 255f * k * lum);
    }

    /** Brume de planète : légère partout, épaisse sur les mondes envahis de Rethium. */
    private static void planetFog(ViewportEvent.RenderFog event) {
        // Dans le vide, rien n'estompe rien : sans cela, la coque et les reliefs lointains devenaient des taches noires sur le ciel
        var monde = Minecraft.getInstance().level;
        if (monde != null && monde.effects() instanceof SpaceSkyEffects && event.getType() == net.minecraft.world.level.material.FogType.NONE) {
            event.setNearPlaneDistance(1.0e6f); event.setFarPlaneDistance(2.0e6f); event.setCanceled(true); return;
        }
        var home = PlanetSkyRenderer.home();
        if (home == null) return;
        boolean sky = event.getMode() == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_SKY;
        if (sky && !home.rethium()) return;
        float far = event.getFarPlaneDistance();
        // Rethium : une purée violette où l'on ne voit qu'à quelques dizaines de blocs (le ciel s'y noie aussi)
        float end = home.rethium() ? Math.min(far * 0.45f, sky ? 40f : 64f) : far * 0.9f;
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), home.rethium() ? 2f : end * 0.5f));
        event.setFarPlaneDistance(Math.min(far, end));
        event.setCanceled(true);
    }
}
