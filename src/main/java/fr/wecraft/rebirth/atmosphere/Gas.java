package fr.wecraft.rebirth.atmosphere;

/**
 * Constantes et conversions physiques (gaz parfait). 1 bloc = 1 m³.
 */
public final class Gas {
    /** Constante des gaz parfaits, J/(mol·K). */
    public static final double R = 8.314462618;
    /** Température de cabine supposée constante, K (20 °C). */
    public static final double CABIN_TEMPERATURE = 293.15;

    /** Composition de l'air standard au niveau de la mer, en kPa. */
    public static final double STD_O2_KPA = 21.2;
    public static final double STD_N2_KPA = 80.06;
    public static final double STD_CO2_KPA = 0.04;
    public static final double STD_TOTAL_KPA = STD_O2_KPA + STD_N2_KPA + STD_CO2_KPA;

    /** mol d'O2 produites par mB d'eau électrolysée (1 mB = 1 g d'eau ; 2H2O → 2H2 + O2). */
    public static final double O2_MOL_PER_MB_WATER = 1.0 / 18.015 / 2.0;

    /** Pression partielle (kPa) d'un gaz de n moles dans un volume (m³). */
    public static double kPa(double moles, double volumeM3) {
        if (volumeM3 <= 0) return 0;
        return moles * R * CABIN_TEMPERATURE / volumeM3 / 1000.0;
    }

    /** Moles nécessaires pour une pression partielle (kPa) dans un volume (m³). */
    public static double moles(double kPa, double volumeM3) {
        return kPa * 1000.0 * volumeM3 / (R * CABIN_TEMPERATURE);
    }

    private Gas() {}
}
