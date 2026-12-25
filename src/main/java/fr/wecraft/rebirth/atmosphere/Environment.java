package fr.wecraft.rebirth.atmosphere;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Conditions ambiantes en un point : à l'intérieur d'un compartiment, dans le vide spatial, ou à l'air libre normal.
 *
 * @param managed vrai si Rebirth gère cet endroit (compartiment ou dimension spatiale) ; sinon aucun effet.
 */
public record Environment(boolean managed, @Nullable Compartment compartment,
                          double o2KPa, double n2KPa, double co2KPa, double gravity) {

    public double pressureKPa() {
        return o2KPa + n2KPa + co2KPa;
    }

    public static Environment at(ServerLevel level, BlockPos pos) {
        Compartment c = CompartmentManager.get(level).at(pos);
        if (c != null) {
            // n2KPa porte ici tous les gaz autres que O₂ et CO₂ (N₂, H₂, CH₄...), pour une pression totale exacte
            return new Environment(true, c, c.o2KPa(), Math.max(0, c.pressureKPa() - c.o2KPa() - c.co2KPa()), c.co2KPa(), c.gravity());
        }
        fr.wecraft.rebirth.nav.NavCatalog.Env planet = fr.wecraft.rebirth.nav.PlanetEnv.of(level);
        if (planet != null) {
            double o2 = fr.wecraft.rebirth.nav.PlanetEnv.kPa(planet, fr.wecraft.rebirth.chem.Substance.O2);
            double co2 = fr.wecraft.rebirth.nav.PlanetEnv.kPa(planet, fr.wecraft.rebirth.chem.Substance.CO2);
            double other = Math.max(0, fr.wecraft.rebirth.nav.PlanetEnv.pressureKPa(planet) - o2 - co2);
            if (fr.wecraft.rebirth.monde.Colonie.dans(level, pos)) return new Environment(true, null, Gas.STD_O2_KPA, Gas.STD_N2_KPA, Gas.STD_CO2_KPA, planet.g);
            double bulle = fr.wecraft.rebirth.monde.LoisNeuves.air(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (bulle >= 0) return new Environment(true, null, Gas.STD_O2_KPA * (0.3 + 0.7 * bulle), Gas.STD_N2_KPA, Gas.STD_CO2_KPA + 5 * (1 - bulle), planet.g);
            return new Environment(true, null, o2, other, co2, planet.g);
        }
        if (CompartmentManager.isVacuumDimension(level)) {
            return new Environment(true, null, 0, 0, 0, CompartmentManager.defaultGravity(level));
        }
        return new Environment(false, null, Gas.STD_O2_KPA, Gas.STD_N2_KPA, Gas.STD_CO2_KPA, 1.0);
    }
}
