package fr.wecraft.rebirth.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Côté client de la grosse mise à jour : machines géantes, réseau électrique. */
public final class UpdateClient {
    private UpdateClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            for (var t : fr.wecraft.rebirth.registry.ModBlockEntities.giants()) register(e, t.get());
            for (var t : fr.wecraft.rebirth.registry.ModBlockEntities.cadrans()) cadran(e, t.get());
            e.registerEntityRenderer(fr.wecraft.rebirth.registry.ModEntities.ASCENSEUR.get(), fr.wecraft.rebirth.client.ascenseur.AscenseurRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.PIQUET.get(), fr.wecraft.rebirth.client.perimetre.PiquetRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.COEUR_COLONIE.get(), fr.wecraft.rebirth.client.monde.ColonieRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.ANALYSEUR_TERRAIN.get(), fr.wecraft.rebirth.client.monde.AnalyseurRenderer::new);
            e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.BOBINE_TESLA.get(), fr.wecraft.rebirth.client.salle.ArcRenderer::new);
        });
        fr.wecraft.rebirth.perimetre.Perimetres.puce = p -> p != net.minecraft.client.Minecraft.getInstance().player || fr.wecraft.rebirth.client.chip.ClientChip.puce();
        fr.wecraft.rebirth.client.atlas.ClientAtlas.init(modBus);
        fr.wecraft.rebirth.client.atlas.ReactorHud.init(modBus);
        modBus.addListener((RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> { fr.wecraft.rebirth.client.giant.BoxModel.clear(); fr.wecraft.rebirth.client.giant.GiantMesh.clear(); }));
        fr.wecraft.rebirth.client.cameleon.CameleonModel.init(modBus);
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.ascenseur.AscenseurRenderer::apresTick);
        NeoForge.EVENT_BUS.addListener(ClientPower::onScreen);
        NeoForge.EVENT_BUS.addListener(ClientPower::onClick);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing e) -> ClientPower.onScreenClose());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> ClientPower.onRender(e));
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
