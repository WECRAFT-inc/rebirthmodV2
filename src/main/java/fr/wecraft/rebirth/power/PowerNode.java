package fr.wecraft.rebirth.power;

/** Appareil branché au réseau du vaisseau : il a du courant, ou il n'en a pas (voir {@link PowerGrid}). */
public interface PowerNode {
    /** Puissance de l'appareil (W) : ne sert qu'à la chaleur qu'il rend à sa pièce. */
    default double powerDemand() { return 0; }
    /** Survie : reste alimenté sur le courant de secours (portes, postes, ordinateur de bord). */
    default boolean vitalPower() { return false; }
    /** Libellé court pour les écrans et le site. */
    default String powerLabel() { return "Appareil"; }
}
