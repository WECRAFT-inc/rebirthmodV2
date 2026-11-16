package fr.wecraft.rebirth.power;

/**
 * Appareil branché au réseau du vaisseau. Chaque tick, il annonce sa demande (W) et, s'il produit, son offre ;
 * le réseau lui répond par la part réellement fournie au dernier calcul (0..1).
 */
public interface PowerNode {
    /** Demande actuelle (W). */
    default double powerDemand() { return 0; }
    /** Appareil vital : alimenté en priorité, même en secours (survie, gravité, ordinateur de bord). */
    default boolean vitalPower() { return false; }
    /** Production disponible (W) : générateurs. */
    default double powerOffer() { return 0; }
    /** Ordre d'appel des générateurs : 0 = production principale, 1 = secours (piles à combustible)… */
    default int powerPriority() { return 0; }
    /** Batterie : capacité de décharge (W) et de charge (W) ; énergie stockée (J) et capacité (J). */
    default double batteryDischarge() { return 0; }
    default double batteryCharge() { return 0; }
    /** Résultat du calcul : part de la demande fournie, puissance tirée de la production, puissance de charge (+) ou décharge (-). */
    default void powerResult(double servedFraction, double producedW, double batteryW) {}
    /** Libellé court pour les écrans et le site. */
    default String powerLabel() { return "Appareil"; }
}
