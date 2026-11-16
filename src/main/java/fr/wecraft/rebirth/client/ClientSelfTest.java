package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.debug.SelfTest;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Auto-test client pour la CI : une fois le jeu chargé, force les mixins client puis quitte. */
public final class ClientSelfTest {
    private static boolean done;

    public static void init() {
        if (SelfTest.enabled()) NeoForge.EVENT_BUS.addListener(ClientSelfTest::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientWorldTest.isRunning()) {
            ClientWorldTest.tick(mc);
            return;
        }
        if (done || mc.getOverlay() != null || mc.screen == null) return;
        done = true;
        if (SelfTest.auditMixins(true)) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK client");
        // Vidéo du saut : décodage JPEG + envoi à la carte graphique, pour chaque phase
        fr.wecraft.rebirth.space.ClientHyperspace.update(
                new fr.wecraft.rebirth.space.HyperspacePayload(true, 10, 0, net.minecraft.core.Direction.NORTH));
        boolean intro = HyperspaceVideo.update(1000), loop = HyperspaceVideo.update(9000), arrival = HyperspaceVideo.update(14000);
        fr.wecraft.rebirth.space.ClientHyperspace.clear();
        if (intro && loop && arrival) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK video");
        else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL video intro={} loop={} arrival={}", intro, loop, arrival);
        // Test visuel en monde (captures d'écran dans le journal)
        ClientWorldTest.start(mc);
    }

    private ClientSelfTest() {}
}
