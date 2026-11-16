package fr.wecraft.rebirth.giant;

/** Pont vers le client (sons en boucle) ; chargé seulement côté client. */
final class GiantClientHooks {
    private GiantClientHooks() {}
    static void tick(GiantCoreBlockEntity be) { fr.wecraft.rebirth.client.giant.GiantSounds.tick(be); }
}
