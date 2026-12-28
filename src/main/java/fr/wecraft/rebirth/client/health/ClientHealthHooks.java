package fr.wecraft.rebirth.client.health;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/** Appelé depuis le code commun (matériel de soin) côté client uniquement. */
public final class ClientHealthHooks {
    private ClientHealthHooks() {}

    /** Ouvre la fiche de ce joueur, ce soin déjà choisi (−1 : aucun). */
    public static void openBody(int entity, int kind) {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return;
        if (entity != mc.player.getId()) PacketDistributor.sendToServer(new fr.wecraft.rebirth.health.Health.Examine(entity));
        mc.setScreen(new fr.wecraft.rebirth.client.identity.BodyScreen(entity, kind));
    }
}
