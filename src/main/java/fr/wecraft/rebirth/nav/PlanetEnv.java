package fr.wecraft.rebirth.nav;

import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Gas;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import net.minecraft.server.level.ServerLevel;

/**
 * Environnement extérieur des dimensions planétaires : gravité, atmosphère (pressions partielles), température.
 * Lu dans le catalogue de navigation (champ « env » de la planète qui mène à cette dimension).
 */
public final class PlanetEnv {
    /** Atmosphère de la dimension Rethium quand le catalogue n'en donne pas. */
    private static final NavCatalog.Env RETHIUM = new NavCatalog.Env();
    /** Planète sans fiche ni Rethium : air ténu et irrespirable. */
    public static final NavCatalog.Env BARREN = new NavCatalog.Env();

    static {
        RETHIUM.g = 1.0;
        RETHIUM.t = 18;
        RETHIUM.atm.put("N2", 60.0);
        RETHIUM.atm.put("O2", 8.0);
        RETHIUM.atm.put("CO2", 25.0);
        BARREN.g = 0.8;
        BARREN.t = -40;
        BARREN.atm.put("CO2", 1.0);
    }

    @Nullable
    public static NavCatalog.Env of(ServerLevel level) {
        String dim = level.dimension().location().toString();
        if (!dim.startsWith("rebirth:")) return null;
        NavCatalog cat = Navigation.catalogOrNull();
        NavCatalog.Planet p = cat == null ? null : cat.planetForDimension(dim);
        if (p != null) return of(p);
        return NavCatalog.RETHIUM_DIMENSION.equals(dim) ? RETHIUM : null;
    }

    /** Conditions au sol d'une planète du catalogue. */
    public static NavCatalog.Env of(NavCatalog.Planet p) { return p.env != null ? p.env : p.rethium ? RETHIUM : BARREN; }

    public static boolean isPlanet(ServerLevel level) {
        return of(level) != null;
    }

    /** Gaz contenus dans {@code volume} m³ d'atmosphère extérieure. */
    public static GasMix gas(NavCatalog.Env env, double volume) {
        GasMix m = new GasMix();
        for (Map.Entry<String, Double> e : env.atm.entrySet()) {
            Substance s = Substance.byId(e.getKey().toLowerCase(Locale.ROOT));
            if (s != null && e.getValue() != null) m.add(s, Gas.moles(e.getValue(), volume));
        }
        return m;
    }

    public static double pressureKPa(NavCatalog.Env env) {
        double p = 0;
        for (Double v : env.atm.values()) if (v != null) p += v;
        return p;
    }

    public static double kPa(NavCatalog.Env env, Substance s) {
        Double v = env.atm.get(s.name());
        if (v == null) v = env.atm.get(s.id());
        return v == null ? 0 : v;
    }

    private PlanetEnv() {}
}
