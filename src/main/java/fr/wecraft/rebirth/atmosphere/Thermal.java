package fr.wecraft.rebirth.atmosphere;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Température des pièces. Chaque seconde : chaleur reçue (machines, personnes, feux, climatisation) moins les
 * pertes à travers la coque vers l'extérieur (vide spatial ≈ −100 °C, planète : sa température). Quand une porte
 * s'ouvre, les pièces fusionnent et la température se mélange au prorata des volumes ; une brèche la fait plonger.
 *
 * Capacité thermique : 1,5 kJ/K par m³ (air et mobilier) — une pièce de 500 m³ prend ~4 °C par minute avec 50 kW.
 */
public final class Thermal {
    private Thermal() {}
    public static final double J_PER_K_PER_M3 = 1500, HULL_W_PER_K_PER_M2 = 0.12;
    private static Map<String, Double> setpoints = new HashMap<>();

    /** Consignes par pièce (identifiant Meridian), poussées par le site. */
    public static void configure(Map<String, Double> sp) { setpoints = sp; }

    public static double capacity(Compartment c) { return Math.max(1, c.volume()) * J_PER_K_PER_M3; }

    public static double setpoint(Compartment c) {
        if (!Double.isNaN(c.setpoint)) return c.setpoint;
        return 21.0;
    }

    public static void applySetpoints(ServerLevel level) {
        for (Compartment c : CompartmentManager.get(level).all()) {
            Double v = setpoints.get(fr.wecraft.rebirth.meridian.ShipSnapshot.roomId(level, c));
            c.setpoint = v == null ? Double.NaN : v;
        }
    }

    public static void addJoules(Compartment c, double j) { c.heatJ += j; }

    public static void addJoules(ServerLevel level, BlockPos pos, double j) {
        CompartmentManager cm = CompartmentManager.get(level);
        Compartment c = cm.at(pos);
        if (c == null) c = cm.adjacentTo(pos);
        if (c == null) for (int dy = 1; dy <= 3 && c == null; dy++) c = cm.at(pos.above(dy));
        if (c != null) c.heatJ += j;
    }

    public static double outside(ServerLevel level) {
        if (CompartmentManager.isVacuumDimension(level)) return -100.0;
        return 15.0;
    }

    static void step(ServerLevel level, Compartment c, double dt) {
        double C = capacity(c), out = outside(level);
        if (c.status == Compartment.Status.BREACHED) {
            double k = 1.0 - Math.pow(0.5, dt / 30.0);
            c.temperature += (out - c.temperature) * k;
        } else {
            double surface = 6 * Math.pow(Math.max(1, c.volume()), 2.0 / 3.0);
            double loss = surface * HULL_W_PER_K_PER_M2 * (c.temperature - out) * dt;
            c.temperature += (c.heatJ - loss) / C;
        }
        c.temperature = Math.max(-150, Math.min(400, c.temperature));
        c.heatJ = 0;
    }
}
