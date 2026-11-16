package fr.wecraft.rebirth.network;

import javax.annotation.Nullable;

/** Dernières conditions reçues du serveur (lues par le HUD côté client). */
public final class ClientEnvironment {
    @Nullable
    private static volatile EnvironmentPayload last;
    private static volatile long receivedAt;

    static void update(EnvironmentPayload payload) {
        last = payload;
        receivedAt = System.currentTimeMillis();
    }

    /** @return les dernières données si elles ont moins de 3 s, sinon null. */
    @Nullable
    public static EnvironmentPayload current() {
        EnvironmentPayload p = last;
        if (p == null || System.currentTimeMillis() - receivedAt > 3000) return null;
        return p;
    }

    private ClientEnvironment() {}
}
