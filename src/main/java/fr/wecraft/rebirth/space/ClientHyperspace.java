package fr.wecraft.rebirth.space;

import net.minecraft.core.Direction;

/**
 * Copie côté client de l'état du saut (classe commune, sans code de rendu).
 * Le rendu lit {@link #phase(long)} pour savoir quoi afficher.
 */
public final class ClientHyperspace {
    public enum Phase { NONE, INTRO, LOOP, ARRIVAL }

    private static volatile boolean active;
    private static volatile long startMillis;
    private static volatile long durationMillis;
    private static volatile Direction axis = Direction.NORTH;

    public static void update(HyperspacePayload p) {
        active = p.active();
        durationMillis = p.durationSeconds() * 1000L;
        startMillis = System.currentTimeMillis() - p.elapsedMillis();
        axis = p.axis();
    }

    public static void clear() {
        active = false;
    }

    public static boolean isActive() {
        return active;
    }

    public static Direction axis() {
        return axis;
    }

    /** Temps figé (tests automatiques), -1 sinon. */
    private static long frozen = -1;
    public static void freezeForTest(long t) { frozen = t; }

    /** Temps écoulé depuis le début du saut (ms). */
    public static long elapsed() {
        return frozen >= 0 ? frozen : System.currentTimeMillis() - startMillis;
    }

    public static long durationMillis() {
        return durationMillis;
    }

    public static Phase phase(long t) {
        if (!active || t < 0) return Phase.NONE;
        long arrival = Hyperspace.TIMER_DELAY_MS + durationMillis;
        if (t >= arrival + Hyperspace.ARRIVAL_MS) return Phase.NONE;
        if (t >= arrival) return Phase.ARRIVAL;
        if (t < Hyperspace.INTRO_MS) return Phase.INTRO;
        return Phase.LOOP;
    }

    /** Temps restant affiché par le compte à rebours, ou -1 s'il n'est pas visible. */
    public static long remainingMillis(long t) {
        if (!active || t < Hyperspace.TIMER_DELAY_MS || t >= Hyperspace.TIMER_DELAY_MS + durationMillis) return -1;
        return durationMillis - (t - Hyperspace.TIMER_DELAY_MS);
    }

    private ClientHyperspace() {}
}
