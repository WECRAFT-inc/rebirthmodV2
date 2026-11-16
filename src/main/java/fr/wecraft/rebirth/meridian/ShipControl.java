package fr.wecraft.rebirth.meridian;

import com.google.gson.JsonObject;

/**
 * Ce que l'ordinateur de bord peut demander au vaisseau.
 * À implémenter avec tes systèmes existants (portes pressurisées, tuyaux, alarmes, sections).
 * Chaque méthode est appelée sur le thread serveur ; renvoie un message d'erreur ou null si tout va bien.
 */
public interface ShipControl {
    String setDoor(String doorId, Boolean open, Boolean locked, Boolean lockdown);
    String setValve(String valveId, boolean open);
    /** @param force poste admin : remplit la pièce d'un coup ; sinon les électrolyseurs passent en débit accru. */
    String pressurize(String roomId, boolean force);
    String vent(String roomId);
    /** Déclenche les diffuseurs anti-incendie de la pièce pendant 60 s. */
    String suppressFire(String roomId);
    String stopCycle(String roomId);
    String setAlarm(String roomIdOrNull, boolean on, String level);
    String announce(String text, String from);
    String countdown(String sectionId, long ms, boolean cancel);
    String ejectSection(String sectionId);
    /** key : voir FAULTS dans shared/core.js (fire, hull.breach, power.surge, gravity.fault…). */
    String fault(String faultId, String key, JsonObject target, boolean on, boolean silent);
    String forceEnv(String roomId, JsonObject env);
    String setStocks(JsonObject stocks);
}
