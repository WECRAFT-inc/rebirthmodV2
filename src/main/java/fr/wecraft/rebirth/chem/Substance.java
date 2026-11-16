package fr.wecraft.rebirth.chem;

import java.util.Locale;

import javax.annotation.Nullable;

/**
 * Espèces chimiques suivies par le mod. Toutes les quantités sont en moles (mol).
 *
 * @param molarMass     masse molaire, g/mol
 * @param liquidDensity densité du liquide (g/mL), 0 si non condensable dans le mod
 */
public enum Substance {
    O2("O₂", 31.998, 1.141),
    N2("N₂", 28.014, 0.807),
    CO2("CO₂", 44.009, 0.0),
    H2("H₂", 2.016, 0.0708),
    CH4("CH₄", 16.043, 0.422),
    NH3("NH₃", 17.031, 0.0);

    public static final Substance[] VALUES = values();
    public static final int COUNT = VALUES.length;

    public final String formula;
    public final double molarMass;
    public final double liquidDensity;

    Substance(String formula, double molarMass, double liquidDensity) {
        this.formula = formula;
        this.molarMass = molarMass;
        this.liquidDensity = liquidDensity;
    }

    public boolean condensable() {
        return liquidDensity > 0;
    }

    /** Moles contenues dans 1 mB (1 mL) de liquide. */
    public double molesPerMb() {
        return liquidDensity / molarMass;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Substance byId(String id) {
        for (Substance s : VALUES) if (s.id().equals(id)) return s;
        return null;
    }
}
