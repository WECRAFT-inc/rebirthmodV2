package fr.wecraft.rebirth.security;

import net.minecraft.server.level.ServerPlayer;

/** Dispositif protégé par une serrure électronique (lecteur de porte, coffre). */
public interface Lockable {
    SecurityLock lock();

    /** Libellé affiché (« Pavé à code — porte P-12 », « Coffre »). */
    String label();

    /** Une carte acceptée est-elle présentée par ce joueur ? */
    boolean cardPresented(ServerPlayer p);

    /** Passage autorisé : ouvre la porte ou le coffre. */
    void grant(ServerPlayer p);

    /** Passage refusé. */
    void deny(ServerPlayer p, String why);

    /** Durée minimale du piratage (s) et difficulté du mini-jeu (1..3). */
    int hackSeconds();
    int hackLevel();

    void changed();
}
