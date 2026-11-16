package fr.wecraft.rebirth.chem;

import fr.wecraft.rebirth.RebirthConfig;

/**
 * Bilans énergétiques réels (enthalpies de réaction, kJ par mole de la réaction telle qu'écrite).
 * L'énergie est convertie en FE via joulesPerFE et multipliée par chemistryEnergyScale (1 = réaliste).
 */
public final class Chemistry {
    /** H₂O → H₂ + ½ O₂ (par mole d'eau). */
    public static final double ELECTROLYSIS_KJ = 285.8;
    /** CO₂ → C + O₂ (par mole de CO₂ convertie). */
    public static final double CO2_SPLIT_KJ = 393.5;
    /** C + 2 H₂ → CH₄ (dégage de la chaleur). */
    public static final double METHANATION_KJ = -74.8;
    /** Adsorption/désorption du CO₂ dans le filtreur (par mole captée). */
    public static final double CO2_CAPTURE_KJ = 40.0;
    /** Liquéfaction (compression + refroidissement), ordre de grandeur réel. */
    public static final double LIQUEFACTION_KJ = 35.0;
    /** Compression vers une cuve haute pression (≈ 20 MPa, isotherme). */
    public static final double COMPRESSION_KJ = 13.0;
    /** 2 NH₃ → N₂ + 3 H₂ (par mole de N₂ produite). */
    public static final double AMMONIA_CRACK_KJ = 92.0;

    /** FE nécessaires pour {@code mol} moles d'une réaction de {@code kJPerMol} kJ/mol (>= 0). */
    public static double fe(double kJPerMol, double mol) {
        double j = Math.max(0, kJPerMol) * 1000.0 * mol;
        return j / RebirthConfig.JOULES_PER_FE.get() * RebirthConfig.CHEMISTRY_ENERGY_SCALE.get();
    }

    /** Fraction du CO₂ traité réellement convertie par le séparateur (le reste disparaît). */
    public static final double SEPARATOR_YIELD = 0.8;

    private Chemistry() {}
}
