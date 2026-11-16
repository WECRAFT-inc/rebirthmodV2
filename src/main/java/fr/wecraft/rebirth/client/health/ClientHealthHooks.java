package fr.wecraft.rebirth.client.health;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/** Appelé depuis le code commun (objets médicaux) côté client uniquement. */
public final class ClientHealthHooks {
    private ClientHealthHooks() {}

    public static void openBody(int entity, boolean offhand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (entity != mc.player.getId()) PacketDistributor.sendToServer(new fr.wecraft.rebirth.health.Health.Examine(entity));
        mc.setScreen(new fr.wecraft.rebirth.client.identity.BodyScreen(entity, offhand, true));
    }
}
