package fr.wecraft.rebirth.nav;

import java.util.List;

/** Planètes connues du client (données communes, aucun code client). */
public final class ClientPlanets {
    public static volatile PlanetsPayload current = new PlanetsPayload("minecraft:overworld", "", List.of(), false, "");

    public static void update(PlanetsPayload p) {
        current = p;
    }

    public static void clear() {
        current = new PlanetsPayload("minecraft:overworld", "", List.of(), false, "");
    }

    private ClientPlanets() {}
}
