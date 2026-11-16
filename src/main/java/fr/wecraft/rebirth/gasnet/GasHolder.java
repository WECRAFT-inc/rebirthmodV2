package fr.wecraft.rebirth.gasnet;

import fr.wecraft.rebirth.atmosphere.Gas;
import fr.wecraft.rebirth.chem.GasMix;

/**
 * Un volume de gaz qui participe à un réseau de tuyaux : pièce, cuve, tampon d'une machine,
 * ou réservoir infini (vide spatial, air extérieur).
 */
public interface GasHolder {
    GasMix gas();

    /** Volume (m³). Ignoré pour un réservoir infini. */
    double volume();

    /** Identité du volume (une même pièce vue par deux bouches = un seul volume). */
    Object key();

    default boolean infinite() {
        return false;
    }

    /** Pour un réservoir infini : composition de 1 m³ (vide = mélange vide). */
    default GasMix ambientPerM3() {
        return new GasMix();
    }

    default void changed() {}

    default double density() {
        return infinite() ? ambientPerM3().total() : gas().total() / Math.max(1e-9, volume());
    }

    default double pressureKPa() {
        return Gas.kPa(density(), 1.0);
    }
}
