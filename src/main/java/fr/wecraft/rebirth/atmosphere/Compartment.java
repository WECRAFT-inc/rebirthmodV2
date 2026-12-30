package fr.wecraft.rebirth.atmosphere;

import java.util.UUID;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import net.minecraft.nbt.CompoundTag;

/**
 * Un volume d'air fermé du vaisseau, ancré par une ou plusieurs bouches de ventilation.
 * Les positions ne sont pas sauvegardées (recalculées au chargement par un scan) ; le gaz, lui, l'est.
 */
public class Compartment {
    /** Surface des trous vers l'extérieur (m², transitoire). */
    public transient int holeArea = 1;
    /** Avarie d'anneau : facteur de gravité temporaire (jusqu'à l'heure de jeu indiquée). */
    public transient double gravityFactor = 1;
    public transient long gravityFactorUntil;
    /** Avarie de gravité (déréglée ou coupée) : valeur imposée sans transition, NaN sinon. */
    public transient double gravityOverride = Double.NaN;
    public transient long gravitySpikeUntil;
    public enum Status { UNSCANNED, SEALED, BREACHED }

    public final UUID id;
    /** Cellules d'air (BlockPos.asLong) composant le compartiment. */
    final LongSet positions = new LongOpenHashSet();
    /** Bouches de ventilation (BlockPos.asLong) rattachées. */
    final LongSet vents = new LongOpenHashSet();

    Status status = Status.UNSCANNED;
    /** Volume connu (m³), conservé quand les positions ne sont pas encore scannées. */
    int knownVolume = 0;
    /** Vrai tant que le compartiment n'a jamais été rempli d'une atmosphère initiale. */
    boolean fresh = true;

    /** Mélange gazeux de la pièce (mol). */
    final GasMix gas = new GasMix();

    // Gravité
    double gravity = Double.NaN;
    long lastGravityPulse = Long.MIN_VALUE / 2;
    /** Consigne maximale reçue des générateurs pendant la seconde en cours (NaN = aucune). */
    double setpointAccum = Double.NaN;
    /** Consigne appliquée (g) quand un générateur est actif. */
    double activeSetpoint = 1.0;

    /** Température (°C) et chaleur reçue pendant la seconde en cours (J). */
    double temperature = 20.0;
    double heatJ = 0;
    /** Consigne de climatisation (°C), venue du Meridian (NaN = défaut). */
    double setpoint = Double.NaN;

    public double temperature() { return temperature; }

    boolean dirty = true;
    long lastScan = Long.MIN_VALUE / 2;

    Compartment(UUID id) {
        this.id = id;
    }

    public Status status() { return status; }
    /** Pièce qui n'a encore jamais eu d'air. */
    public boolean neuve() { return fresh; }
    public LongSet positions() { return positions; }
    /** Cellules d'air (BlockPos.asLong), en lecture seule. Utilisé par Meridian pour dessiner le plan. */
    public it.unimi.dsi.fastutil.longs.LongSet cells() { return it.unimi.dsi.fastutil.longs.LongSets.unmodifiable(positions); }
    public int volume() { return positions.isEmpty() ? knownVolume : positions.size(); }
    public int ventCount() { return vents.size(); }
    public it.unimi.dsi.fastutil.longs.LongSet vents() { return vents; }

    public GasMix gas() { return gas; }
    public double o2Moles() { return gas.get(Substance.O2); }
    public double n2Moles() { return gas.get(Substance.N2); }
    public double co2Moles() { return gas.get(Substance.CO2); }

    public double o2KPa() { return gas.kPa(Substance.O2, volume()); }
    public double n2KPa() { return gas.kPa(Substance.N2, volume()); }
    public double co2KPa() { return gas.kPa(Substance.CO2, volume()); }
    public double kPa(Substance s) { return gas.kPa(s, volume()); }
    public double pressureKPa() { return gas.pressureKPa(volume()); }
    public double gravity() { return Double.isNaN(gravity) ? 1.0 : gravity; }

    public boolean isGravityGeneratorActive(long gameTime) {
        return gameTime - lastGravityPulse < 40;
    }

    // --- Modifications de gaz (bornées à 0) ---
    public void addO2(double mol) { gas.add(Substance.O2, mol); }
    public void addN2(double mol) { gas.add(Substance.N2, mol); }
    public void addCo2(double mol) { gas.add(Substance.CO2, mol); }

    public void setPartialPressures(double o2kPa, double n2kPa, double co2kPa) {
        int v = volume();
        gas.clear();
        gas.set(Substance.O2, Gas.moles(o2kPa, v));
        gas.set(Substance.N2, Gas.moles(n2kPa, v));
        gas.set(Substance.CO2, Gas.moles(co2kPa, v));
        fresh = false;
    }

    /** Un générateur alimenté signale sa consigne ; si plusieurs, la plus forte l'emporte. */
    public void pulseGravityGenerator(long gameTime, double setpoint) {
        lastGravityPulse = gameTime;
        setpointAccum = Double.isNaN(setpointAccum) ? setpoint : Math.max(setpointAccum, setpoint);
    }

    public double activeSetpoint() { return activeSetpoint; }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putLongArray("vents", vents.toLongArray());
        tag.putString("status", status.name());
        tag.putInt("volume", volume());
        tag.putBoolean("fresh", fresh);
        tag.put("gas", gas.save());
        if (!Double.isNaN(gravity)) tag.putDouble("gravity", gravity);
        tag.putDouble("setpoint", activeSetpoint);
        tag.putDouble("temp", temperature);
        return tag;
    }

    static Compartment load(CompoundTag tag) {
        Compartment c = new Compartment(tag.getUUID("id"));
        for (long v : tag.getLongArray("vents")) c.vents.add(v);
        try {
            c.status = Status.valueOf(tag.getString("status"));
        } catch (IllegalArgumentException e) {
            c.status = Status.UNSCANNED;
        }
        c.knownVolume = tag.getInt("volume");
        c.fresh = tag.getBoolean("fresh");
        if (tag.contains("gas")) {
            c.gas.addAll(GasMix.load(tag.getCompound("gas")));
        } else { // anciennes sauvegardes
            c.gas.set(Substance.O2, tag.getDouble("o2"));
            c.gas.set(Substance.N2, tag.getDouble("n2"));
            c.gas.set(Substance.CO2, tag.getDouble("co2"));
        }
        if (tag.contains("gravity")) c.gravity = tag.getDouble("gravity");
        if (tag.contains("setpoint")) c.activeSetpoint = tag.getDouble("setpoint");
        if (tag.contains("temp")) c.temperature = tag.getDouble("temp");
        c.dirty = true;
        return c;
    }
}
