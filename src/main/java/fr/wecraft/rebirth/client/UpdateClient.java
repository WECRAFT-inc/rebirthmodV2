package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Côté client de la grosse mise à jour : machines géantes, réseau électrique, santé. */
public final class UpdateClient {
    private UpdateClient() {}

    /** Fiche médicale : K. */
    public static final net.minecraft.client.KeyMapping BODY_KEY = new net.minecraft.client.KeyMapping("key.rebirth.body", org.lwjgl.glfw.GLFW.GLFW_KEY_K, "key.categories.rebirth");

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            for (var t : fr.wecraft.rebirth.registry.ModBlockEntities.giants()) register(e, t.get());
            for (var t : fr.wecraft.rebirth.registry.ModBlockEntities.cadrans()) cadran(e, t.get());
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.ANALYSEUR_TERRAIN.get(), fr.wecraft.rebirth.client.monde.AnalyseurRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.BOBINE_TESLA.get(), fr.wecraft.rebirth.client.salle.ArcRenderer::new);
        });
        fr.wecraft.rebirth.client.atlas.ClientAtlas.init(modBus);
        fr.wecraft.rebirth.client.atlas.ReactorHud.init(modBus);
        modBus.addListener((RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> { fr.wecraft.rebirth.client.giant.BoxModel.clear(); fr.wecraft.rebirth.client.giant.GiantMesh.clear(); }));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAbove(VanillaGuiLayers.PLAYER_HEALTH, RebirthMod.id("body"), new fr.wecraft.rebirth.client.health.BodyHud()));
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(BODY_KEY));
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            if (e.getName().equals(VanillaGuiLayers.PLAYER_HEALTH)) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(ClientPower::onScreen);
        NeoForge.EVENT_BUS.addListener(ClientPower::onClick);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing e) -> ClientPower.onScreenClose());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> ClientPower.onRender(e));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance();
            while (BODY_KEY.consumeClick()) if (mc.screen == null && mc.player != null)
                mc.setScreen(new fr.wecraft.rebirth.client.identity.BodyScreen(mc.player.getId(), false, false));
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> fr.wecraft.rebirth.client.health.ClientHealth.clear());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(EntityRenderersEvent.RegisterRenderers e, net.minecraft.world.level.block.entity.BlockEntityType t) {
        e.registerBlockEntityRenderer(t, ctx -> new fr.wecraft.rebirth.client.giant.GiantRenderer(ctx));
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void cadran(EntityRenderersEvent.RegisterRenderers e, net.minecraft.world.level.block.entity.BlockEntityType t) {
        e.registerBlockEntityRenderer(t, ctx -> new fr.wecraft.rebirth.client.giant.CadranRenderer(ctx));
    }
}
