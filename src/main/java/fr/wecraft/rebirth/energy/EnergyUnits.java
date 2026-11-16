package fr.wecraft.rebirth.energy;

import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;

/** Conversion d'affichage FE → unités SI (J, W). Le stockage interne reste en FE. */
public final class EnergyUnits {
    private static final String[] PREFIX = {"", "k", "M", "G", "T"};

    public static double joules(long fe) {
        return fe * RebirthConfig.JOULES_PER_FE.get();
    }

    /** FE/tick → watts (20 ticks par seconde). */
    public static double watts(double fePerTick) {
        return fePerTick * 20.0 * RebirthConfig.JOULES_PER_FE.get();
    }

    /** Ex : 80 FE/t → "4.00 kW". */
    public static String formatPower(double fePerTick) {
        return si(watts(fePerTick), "W");
    }

    /** Ex : 20000 FE → "50.0 kJ". */
    public static String formatEnergy(long fe) {
        return si(joules(fe), "J");
    }

    public static String si(double value, String unit) {
        int i = 0;
        double v = value;
        while (Math.abs(v) >= 1000 && i < PREFIX.length - 1) {
            v /= 1000;
            i++;
        }
        String fmt = Math.abs(v) >= 100 ? "%.0f %s%s" : Math.abs(v) >= 10 ? "%.1f %s%s" : "%.2f %s%s";
        return String.format(Locale.ROOT, fmt, v, PREFIX[i], unit);
    }

    private EnergyUnits() {}
}
