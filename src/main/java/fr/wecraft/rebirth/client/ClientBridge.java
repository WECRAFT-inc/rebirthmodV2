package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.bridge.BridgePayload;

/** État de la passerelle côté client (alerte, pilote automatique). */
public final class ClientBridge {
    private ClientBridge() {}

    public static String alert = "verte", target = "", status = "";

    public static void update(BridgePayload.State s) {
        alert = s.alert();
        target = s.target();
        status = s.status();
    }

    public static int alertColor() { return couleur(alert); }
    public static int couleur(String alert) {
        return alert.equals("rouge") ? 0xFFFF4A4A : alert.equals("jaune") ? 0xFFFFC24A : 0xFF4AE08A;
    }
}
