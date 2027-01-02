package fr.wecraft.rebirth.network;

import fr.wecraft.rebirth.gravitycore.GravitySync;
import fr.wecraft.rebirth.section.ClientSections;
import fr.wecraft.rebirth.space.ClientHyperspace;
import fr.wecraft.rebirth.space.HyperspacePayload;
import fr.wecraft.rebirth.section.SectionPayloads;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class RebirthNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        // Canal de mise à jour : facultatif et stable, pour qu'un client d'une autre version puisse toujours se connecter et se mettre à jour.
        PayloadRegistrar upd = event.registrar("update1").optional();
        upd.playToClient(fr.wecraft.rebirth.update.UpdatePayloads.Offer.TYPE, fr.wecraft.rebirth.update.UpdatePayloads.Offer.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.updOffer(p)));
        upd.playToClient(fr.wecraft.rebirth.update.UpdatePayloads.Chunk.TYPE, fr.wecraft.rebirth.update.UpdatePayloads.Chunk.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.updChunk(p)));
        upd.playToServer(fr.wecraft.rebirth.update.UpdatePayloads.Request.TYPE, fr.wecraft.rebirth.update.UpdatePayloads.Request.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.update.ModUpdater.handleRequest(sp, p); }));
        PayloadRegistrar registrar = event.registrar("1").optional();
        registerUpdate(registrar);
        // Le gestionnaire ne touche qu'à une classe de données commune : sûr sur serveur dédié.
        registrar.playToServer(fr.wecraft.rebirth.drone.DronePilots.Input.TYPE, fr.wecraft.rebirth.drone.DronePilots.Input.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.drone.DronePilots.input(sp, p); }));
        registrar.playToClient(fr.wecraft.rebirth.ascenseur.AscenseurPayloads.Etages.TYPE, fr.wecraft.rebirth.ascenseur.AscenseurPayloads.Etages.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.ascenseur.AscenseurScreen.ouvrir(p)));
        registrar.playToServer(fr.wecraft.rebirth.ascenseur.AscenseurPayloads.Choix.TYPE, fr.wecraft.rebirth.ascenseur.AscenseurPayloads.Choix.CODEC, (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer s) fr.wecraft.rebirth.ascenseur.AscenseurPayloads.choisir(s, p); }));
        registrar.playToClient(fr.wecraft.rebirth.monde.MondePayloads.Jauge.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Jauge.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.monde.MondeClient.onJauge(p)));
        registrar.playToClient(fr.wecraft.rebirth.monde.MondePayloads.Arrivee.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Arrivee.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.monde.MondeClient.onArrivee(p)));
        registrar.playToClient(fr.wecraft.rebirth.monde.MondePayloads.Signal.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Signal.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.monde.MondeClient.onSignal(p)));
        registrar.playToClient(fr.wecraft.rebirth.monde.MondePayloads.Epaule.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Epaule.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.monde.EpauleLayer.recevoir(p)));
        registrar.playToClient(fr.wecraft.rebirth.monde.MondePayloads.Analyses.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Analyses.CODEC, (p, c) -> c.enqueueWork(() -> { fr.wecraft.rebirth.client.monde.MondeClient.ANALYSES.clear(); for (String q : p.l().split(",")) if (!q.isEmpty()) fr.wecraft.rebirth.client.monde.MondeClient.ANALYSES.add(q); }));
        registrar.playToClient(fr.wecraft.rebirth.monde.MondePayloads.Menagerie.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Menagerie.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.monde.Compagnie.recevoir(p.f())));
        registrar.playToServer(fr.wecraft.rebirth.monde.MondePayloads.Compagnie.TYPE, fr.wecraft.rebirth.monde.MondePayloads.Compagnie.CODEC, (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.monde.Compagnon.agir(sp, p); }));
        registrar.playToClient(fr.wecraft.rebirth.zone.Protected.Sync.TYPE, fr.wecraft.rebirth.zone.Protected.Sync.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.zone.Protected.client = p.zones()));
        registrar.playToServer(fr.wecraft.rebirth.zone.BaguetteItem.Geste.TYPE, fr.wecraft.rebirth.zone.BaguetteItem.Geste.CODEC, (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.zone.BaguetteItem.geste(sp, p); }));
        registrar.playToClient(fr.wecraft.rebirth.salle.Montage.TYPE, fr.wecraft.rebirth.salle.Montage.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.client.salle.ClientMontage.recevoir(p)));
        registrar.playToClient(fr.wecraft.rebirth.zone.Protected.Placed.TYPE, fr.wecraft.rebirth.zone.Protected.Placed.CODEC, (p, c) -> c.enqueueWork(() -> fr.wecraft.rebirth.zone.Protected.onPlaced(p)));
        registrar.playToClient(fr.wecraft.rebirth.drone.DronePilots.View.TYPE, fr.wecraft.rebirth.drone.DronePilots.View.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.droneView(p)));
        registrar.playToClient(fr.wecraft.rebirth.chip.ChipPayloads.Sync.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.Sync.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipSync(p)));
        registrar.playToClient(fr.wecraft.rebirth.chip.ChipPayloads.Model.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.Model.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipModel(p)));
        registrar.playToClient(fr.wecraft.rebirth.chip.ChipPayloads.Path.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.Path.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipPath(p)));
        registrar.playToClient(fr.wecraft.rebirth.chip.ChipPayloads.App.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.App.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipApp(p)));
        registrar.playToClient(fr.wecraft.rebirth.chip.ChipPayloads.Photo.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.Photo.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipPhoto(p)));
        registrar.playToServer(fr.wecraft.rebirth.chip.ChipPayloads.PhotoUp.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.PhotoUp.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.chip.ChipApps.onPhoto(sp, p); }));
        registrar.playToServer(fr.wecraft.rebirth.chip.ChipPayloads.Action.TYPE, fr.wecraft.rebirth.chip.ChipPayloads.Action.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.chip.ChipService.onAction(sp, p.json()); }));
        registrar.playToClient(fr.wecraft.rebirth.restraint.RestraintPayloads.State.TYPE, fr.wecraft.rebirth.restraint.RestraintPayloads.State.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.restraint(p)));
        registrar.playToServer(fr.wecraft.rebirth.restraint.RestraintPayloads.UseKey.TYPE, fr.wecraft.rebirth.restraint.RestraintPayloads.UseKey.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.restraint.Restraint.useKey(sp); }));
        registrar.playToClient(EnvironmentPayload.TYPE, EnvironmentPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientEnvironment.update(payload)));
        registrar.playToClient(GravityZonesPayload.TYPE, GravityZonesPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientGravityZones.update(payload)));
        registrar.playToClient(GravitySync.Payload.TYPE, GravitySync.Payload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> GravitySync.handle(payload, ctx)));
        registrar.playToClient(fr.wecraft.rebirth.nav.ShipPosePayload.TYPE, fr.wecraft.rebirth.nav.ShipPosePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.shipPose(payload)));
        registrar.playToServer(fr.wecraft.rebirth.suit.SuitPayloads.Lamp.TYPE, fr.wecraft.rebirth.suit.SuitPayloads.Lamp.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.suit.Suit.toggleLamp(sp); }));
        registrar.playToServer(fr.wecraft.rebirth.suit.SuitPayloads.Thrust.TYPE, fr.wecraft.rebirth.suit.SuitPayloads.Thrust.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.suit.Jetpack.thrust(sp, payload.dir()); }));
        registrar.playToClient(fr.wecraft.rebirth.suit.SuitPayloads.State.TYPE, fr.wecraft.rebirth.suit.SuitPayloads.State.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.suitState(payload)));
        registrar.playToServer(fr.wecraft.rebirth.airlock.AirlockKitPayload.TYPE, fr.wecraft.rebirth.airlock.AirlockKitPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.airlock.AirlockKitPayload.handle(payload, ctx.player())));
        registrar.playToClient(fr.wecraft.rebirth.nav.EntryPayload.TYPE, fr.wecraft.rebirth.nav.EntryPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.client.EntryCinematic.start(payload)));
        registrar.playToClient(fr.wecraft.rebirth.identity.Corpulence.Payload.TYPE, fr.wecraft.rebirth.identity.Corpulence.Payload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { fr.wecraft.rebirth.identity.Corpulence.CLIENT.clear(); fr.wecraft.rebirth.identity.Corpulence.CLIENT.putAll(payload.builds()); }));
        registrar.playToClient(fr.wecraft.rebirth.security.SecurityPayloads.Open.TYPE, fr.wecraft.rebirth.security.SecurityPayloads.Open.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.securityOpen(payload)));
        registrar.playToServer(fr.wecraft.rebirth.security.SecurityPayloads.Action.TYPE, fr.wecraft.rebirth.security.SecurityPayloads.Action.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.security.SecurityService.handle(payload, ctx.player())));
        registrar.playToClient(fr.wecraft.rebirth.shield.ShieldPayload.TYPE, fr.wecraft.rebirth.shield.ShieldPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.client.ShieldRenderer.update(payload)));
        registrar.playToClient(fr.wecraft.rebirth.nav.NavClock.Payload.TYPE, fr.wecraft.rebirth.nav.NavClock.Payload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.nav.NavClock.set(payload.factor(), payload.anchorTick(), payload.anchorTime())));
        registrar.playToServer(fr.wecraft.rebirth.bridge.BridgePayload.TYPE, fr.wecraft.rebirth.bridge.BridgePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.bridge.Bridge.handle(payload, ctx.player())));
        registrar.playToClient(fr.wecraft.rebirth.bridge.BridgePayload.State.TYPE, fr.wecraft.rebirth.bridge.BridgePayload.State.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.client.ClientBridge.update(payload)));
        registrar.playToServer(fr.wecraft.rebirth.nav.HelmPayload.TYPE, fr.wecraft.rebirth.nav.HelmPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.nav.HelmBlock.handle(payload, ctx.player())));
        registrar.playToClient(HyperspacePayload.TYPE, HyperspacePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHyperspace.update(payload)));
        registrar.playToClient(SectionPayloads.Definitions.TYPE, SectionPayloads.Definitions.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientSections.define(payload.sections())));
        registrar.playToClient(SectionPayloads.Snapshot.TYPE, SectionPayloads.Snapshot.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientSections.applySnapshot(payload.sectionId(), payload.states())));
        registrar.playToClient(SectionPayloads.Delta.TYPE, SectionPayloads.Delta.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientSections.applyDelta(payload.sectionId(), payload.indices(), payload.states())));
        registrar.playToClient(fr.wecraft.rebirth.nav.PlanetsPayload.TYPE, fr.wecraft.rebirth.nav.PlanetsPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.nav.ClientPlanets.update(payload)));
        registrar.playToClient(fr.wecraft.rebirth.safeline.SafelinePayload.TYPE, fr.wecraft.rebirth.safeline.SafelinePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> fr.wecraft.rebirth.safeline.ClientSafelines.update(payload)));
        registrar.playToClient(fr.wecraft.rebirth.screen.ScreenPayloads.DisplayUrl.TYPE, fr.wecraft.rebirth.screen.ScreenPayloads.DisplayUrl.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.displayUrl(payload)));
        registrar.playToClient(fr.wecraft.rebirth.screen.ScreenPayloads.OpenComputer.TYPE, fr.wecraft.rebirth.screen.ScreenPayloads.OpenComputer.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.openComputer(payload)));
        registrar.playToClient(fr.wecraft.rebirth.identity.IdPayloads.Names.TYPE, fr.wecraft.rebirth.identity.IdPayloads.Names.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.names(payload)));
        registrar.playToClient(fr.wecraft.rebirth.identity.IdPayloads.Panel.TYPE, fr.wecraft.rebirth.identity.IdPayloads.Panel.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.panel(payload)));
        registrar.playToClient(fr.wecraft.rebirth.pa.PaAudio.Data.TYPE, fr.wecraft.rebirth.pa.PaAudio.Data.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.voiceData(payload)));
        registrar.playToClient(fr.wecraft.rebirth.pa.PaAudio.Play.TYPE, fr.wecraft.rebirth.pa.PaAudio.Play.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.voicePlay(payload)));
        registrar.playToClient(fr.wecraft.rebirth.identity.Uniforms.Sync.TYPE, fr.wecraft.rebirth.identity.Uniforms.Sync.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.uniforms(payload)));
        registrar.playToClient(fr.wecraft.rebirth.camera.CameraHack.Cams.TYPE, fr.wecraft.rebirth.camera.CameraHack.Cams.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipCams(p)));
        registrar.playToClient(fr.wecraft.rebirth.camera.CameraHack.Frame.TYPE, fr.wecraft.rebirth.camera.CameraHack.Frame.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.chipCamFrame(p)));
        registrar.playToClient(fr.wecraft.rebirth.camera.CamTextures.Need.TYPE, fr.wecraft.rebirth.camera.CamTextures.Need.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.camTexNeed(p)));
        registrar.playToServer(fr.wecraft.rebirth.camera.CamTextures.Data.TYPE, fr.wecraft.rebirth.camera.CamTextures.Data.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.camera.CamTextures.receive(sp, p); }));
        registrar.playToServer(fr.wecraft.rebirth.camera.CameraHack.Watch.TYPE, fr.wecraft.rebirth.camera.CameraHack.Watch.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.camera.CameraHack.watch(sp, p.id()); }));
        registrar.playToClient(fr.wecraft.rebirth.damage.Scorch.Sync.TYPE, fr.wecraft.rebirth.damage.Scorch.Sync.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.scorch(payload)));
        registrar.playToClient(fr.wecraft.rebirth.health.Health.Sync.TYPE, fr.wecraft.rebirth.health.Health.Sync.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.body(payload)));
        registrar.playToServer(fr.wecraft.rebirth.health.Health.Treat.TYPE, fr.wecraft.rebirth.health.Health.Treat.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.health.Health.handleTreat(sp, payload); }));
        registrar.playToServer(fr.wecraft.rebirth.health.Health.Examine.TYPE, fr.wecraft.rebirth.health.Health.Examine.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.health.Health.handleExamine(sp, payload); }));
        registrar.playToClient(fr.wecraft.rebirth.damage.DamagePayloads.Panels.TYPE, fr.wecraft.rebirth.damage.DamagePayloads.Panels.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.damagePanels(payload)));
        registrar.playToServer(fr.wecraft.rebirth.nav.PlanetSheets.Ask.TYPE, fr.wecraft.rebirth.nav.PlanetSheets.Ask.CODEC, (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.nav.PlanetSheets.open(sp, p.focus()); }));
        registrar.playToClient(fr.wecraft.rebirth.nav.PlanetSheets.Open.TYPE, fr.wecraft.rebirth.nav.PlanetSheets.Open.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.planetSheets(p)));
        registrar.playToClient(fr.wecraft.rebirth.identity.ShipAi.Cast.TYPE, fr.wecraft.rebirth.identity.ShipAi.Cast.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.aiCast(p)));
        registrar.playToClient(fr.wecraft.rebirth.identity.ShipAi.Move.TYPE, fr.wecraft.rebirth.identity.ShipAi.Move.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.aiMove(p)));
        registrar.playToClient(fr.wecraft.rebirth.identity.ShipAi.Look.TYPE, fr.wecraft.rebirth.identity.ShipAi.Look.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.aiLook(p)));
        registrar.playToClient(fr.wecraft.rebirth.identity.Emotes.Sync.TYPE, fr.wecraft.rebirth.identity.Emotes.Sync.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.emote(payload)));
        registrar.playToServer(fr.wecraft.rebirth.weapon.Weapons.Fire.TYPE, fr.wecraft.rebirth.weapon.Weapons.Fire.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.weapon.Weapons.fire(sp); }));
        registrar.playToServer(fr.wecraft.rebirth.weapon.Weapons.Reload.TYPE, fr.wecraft.rebirth.weapon.Weapons.Reload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.weapon.Weapons.reload(sp, payload.cycle()); }));
        registrar.playToClient(fr.wecraft.rebirth.weapon.Weapons.Recoil.TYPE, fr.wecraft.rebirth.weapon.Weapons.Recoil.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.recoil(payload)));
        registrar.playToServer(fr.wecraft.rebirth.identity.UnitPatchItem.Edit.TYPE, fr.wecraft.rebirth.identity.UnitPatchItem.Edit.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.identity.UnitPatchItem.Edit.handle(sp, payload);
                }));
        registrar.playToServer(fr.wecraft.rebirth.identity.IdPayloads.Action.TYPE, fr.wecraft.rebirth.identity.IdPayloads.Action.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.identity.Identity.onAction(sp, payload.json());
                }));
        registrar.playToServer(fr.wecraft.rebirth.screen.ScreenPayloads.SetMode.TYPE, fr.wecraft.rebirth.screen.ScreenPayloads.SetMode.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp)
                        fr.wecraft.rebirth.screen.Screens.setMode(sp, payload.pos(), payload.mode(), payload.page(), payload.text());
                }));
        registrar.playToServer(fr.wecraft.rebirth.screen.ScreenPayloads.RequestComputer.TYPE, fr.wecraft.rebirth.screen.ScreenPayloads.RequestComputer.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.screen.ComputerService.open(sp, payload.pos());
                }));
    }

    /** Paquets de la grosse mise à jour (énergie, écrans). */
    static void registerUpdate(PayloadRegistrar r) {
        r.playToClient(fr.wecraft.rebirth.screen.ScreenPayloads.OpenRelay.TYPE, fr.wecraft.rebirth.screen.ScreenPayloads.OpenRelay.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.relay(p)));
        r.playToServer(fr.wecraft.rebirth.screen.ScreenPayloads.SetRelay.TYPE, fr.wecraft.rebirth.screen.ScreenPayloads.SetRelay.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.screen.ScreenPayloads.handleSetRelay(sp, p); }));
        r.playToClient(fr.wecraft.rebirth.power.PowerPayloads.PanelInfo.TYPE, fr.wecraft.rebirth.power.PowerPayloads.PanelInfo.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.powerPanel(p)));
        r.playToClient(fr.wecraft.rebirth.power.PowerPayloads.Appliance.TYPE, fr.wecraft.rebirth.power.PowerPayloads.Appliance.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.appliance(p)));
        r.playToClient(fr.wecraft.rebirth.power.PowerPayloads.Links.TYPE, fr.wecraft.rebirth.power.PowerPayloads.Links.CODEC, (p, c) -> c.enqueueWork(() -> ClientHooks.links(p)));
        r.playToServer(fr.wecraft.rebirth.power.PowerPayloads.Toggle.TYPE, fr.wecraft.rebirth.power.PowerPayloads.Toggle.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.power.Appliances.toggle(sp, p.pos()); }));
        r.playToServer(fr.wecraft.rebirth.power.PowerPayloads.PanelAction.TYPE, fr.wecraft.rebirth.power.PowerPayloads.PanelAction.CODEC,
                (p, c) -> c.enqueueWork(() -> { if (c.player() instanceof net.minecraft.server.level.ServerPlayer sp) fr.wecraft.rebirth.power.PowerPayloads.handleAction(sp, p); }));
    }

    /** Appels vers le client, isolés pour ne jamais charger de classe client sur un serveur dédié. */
    private static final class ClientHooks {
        static void restraint(fr.wecraft.rebirth.restraint.RestraintPayloads.State p) { fr.wecraft.rebirth.client.ClientRestraint.update(p); }
        static void securityOpen(fr.wecraft.rebirth.security.SecurityPayloads.Open p) { fr.wecraft.rebirth.client.security.ClientSecurity.open(p); }
        static void suitState(fr.wecraft.rebirth.suit.SuitPayloads.State p) { fr.wecraft.rebirth.client.ClientSuit.state(p); }
        static void shipPose(fr.wecraft.rebirth.nav.ShipPosePayload p) { fr.wecraft.rebirth.client.ClientShipPose.update(p); }
        static void droneView(fr.wecraft.rebirth.drone.DronePilots.View p) { fr.wecraft.rebirth.client.drone.DroneView.on(p.entity()); }
        static void chipSync(fr.wecraft.rebirth.chip.ChipPayloads.Sync p) { fr.wecraft.rebirth.client.chip.ClientChip.onSync(p.json()); }
        static void chipModel(fr.wecraft.rebirth.chip.ChipPayloads.Model p) { fr.wecraft.rebirth.client.chip.ClientChip.onModel(p.json()); }
        static void chipPath(fr.wecraft.rebirth.chip.ChipPayloads.Path p) { fr.wecraft.rebirth.client.chip.ClientChip.onPath(p); }
        static void chipApp(fr.wecraft.rebirth.chip.ChipPayloads.App p) { fr.wecraft.rebirth.client.chip.ClientChip.onApp(p.app(), p.json()); }
        static void chipPhoto(fr.wecraft.rebirth.chip.ChipPayloads.Photo p) { fr.wecraft.rebirth.client.chip.ChipPhotos.onRemote(p.id(), p.jpeg()); }
        static void updOffer(fr.wecraft.rebirth.update.UpdatePayloads.Offer p) { fr.wecraft.rebirth.client.update.ClientUpdater.onOffer(p); }
        static void updChunk(fr.wecraft.rebirth.update.UpdatePayloads.Chunk p) { fr.wecraft.rebirth.client.update.ClientUpdater.onChunk(p); }
        static void relay(fr.wecraft.rebirth.screen.ScreenPayloads.OpenRelay p) { net.minecraft.client.Minecraft.getInstance().setScreen(new fr.wecraft.rebirth.client.identity.RelayScreen(p)); }
        static void powerPanel(fr.wecraft.rebirth.power.PowerPayloads.PanelInfo p) { fr.wecraft.rebirth.client.ClientPower.panel(p); }
        static void appliance(fr.wecraft.rebirth.power.PowerPayloads.Appliance p) { fr.wecraft.rebirth.client.ClientPower.appliance(p); }
        static void links(fr.wecraft.rebirth.power.PowerPayloads.Links p) { fr.wecraft.rebirth.client.ClientPower.links(p); }
        static void displayUrl(fr.wecraft.rebirth.screen.ScreenPayloads.DisplayUrl p) {
            fr.wecraft.rebirth.client.screen.ClientScreens.onDisplayUrl(p);
        }

        static void openComputer(fr.wecraft.rebirth.screen.ScreenPayloads.OpenComputer p) {
            fr.wecraft.rebirth.client.screen.ClientScreens.onOpenComputer(p);
        }

        static void names(fr.wecraft.rebirth.identity.IdPayloads.Names p) {
            fr.wecraft.rebirth.client.identity.ClientIdentity.onNames(p.json());
        }

        static void voiceData(fr.wecraft.rebirth.pa.PaAudio.Data p) {
            fr.wecraft.rebirth.client.pa.ClientVoice.onData(p);
        }

        static void voicePlay(fr.wecraft.rebirth.pa.PaAudio.Play p) {
            fr.wecraft.rebirth.client.pa.ClientVoice.onPlay(p);
        }

        static void recoil(fr.wecraft.rebirth.weapon.Weapons.Recoil r) {
            fr.wecraft.rebirth.client.weapon.ClientGuns.recoil(r);
        }

        static void uniforms(fr.wecraft.rebirth.identity.Uniforms.Sync p) {
            fr.wecraft.rebirth.client.uniform.ClientUniforms.onSync(p);
        }

        static void chipCams(fr.wecraft.rebirth.camera.CameraHack.Cams p) { fr.wecraft.rebirth.client.chip.ChipCams.onList(p.json()); }
        static void camTexNeed(fr.wecraft.rebirth.camera.CamTextures.Need p) { fr.wecraft.rebirth.client.camera.CamTexClient.onNeed(p); }
        static void chipCamFrame(fr.wecraft.rebirth.camera.CameraHack.Frame p) { fr.wecraft.rebirth.client.chip.ChipCams.onFrame(p.id(), p.w(), p.h(), p.px()); }

        static void scorch(fr.wecraft.rebirth.damage.Scorch.Sync p) {
            fr.wecraft.rebirth.client.damage.ClientScorch.onSync(p.pos(), p.lvl());
        }

        static void body(fr.wecraft.rebirth.health.Health.Sync p) { fr.wecraft.rebirth.client.health.ClientHealth.update(p.entity(), p.json()); }

        static void damagePanels(fr.wecraft.rebirth.damage.DamagePayloads.Panels p) {
            fr.wecraft.rebirth.client.damage.ClientPanels.onSync(p.json());
        }

        static void planetSheets(fr.wecraft.rebirth.nav.PlanetSheets.Open p) { fr.wecraft.rebirth.client.PlanetScreen.open(p); }
        static void aiCast(fr.wecraft.rebirth.identity.ShipAi.Cast p) { fr.wecraft.rebirth.client.uniform.AiCast.on(p); }
        static void aiMove(fr.wecraft.rebirth.identity.ShipAi.Move p) { fr.wecraft.rebirth.client.uniform.AiCast.on(p); }
        static void aiLook(fr.wecraft.rebirth.identity.ShipAi.Look p) { fr.wecraft.rebirth.client.uniform.AiCast.on(p); }

        static void emote(fr.wecraft.rebirth.identity.Emotes.Sync p) {
            fr.wecraft.rebirth.client.emote.ClientEmotes.onSync(p);
        }

        static void panel(fr.wecraft.rebirth.identity.IdPayloads.Panel p) {
            fr.wecraft.rebirth.client.identity.ClientIdentity.onPanel(p.kind(), p.json());
        }
    }

    private RebirthNetwork() {}
}
