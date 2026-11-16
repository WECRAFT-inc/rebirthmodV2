package fr.wecraft.rebirth.chem;

import java.util.Arrays;

import fr.wecraft.rebirth.atmosphere.Gas;
import net.minecraft.nbt.CompoundTag;

/** Mélange gazeux : quantité de chaque espèce, en moles. Les quantités ne sont jamais négatives. */
public final class GasMix {
    private final double[] moles = new double[Substance.COUNT];

    public double get(Substance s) {
        return moles[s.ordinal()];
    }

    public void set(Substance s, double mol) {
        moles[s.ordinal()] = Math.max(0, mol);
    }

    public void add(Substance s, double mol) {
        set(s, get(s) + mol);
    }

    /** Retire au plus {@code mol} de l'espèce ; renvoie la quantité réellement retirée. */
    public double take(Substance s, double mol) {
        double t = Math.min(get(s), Math.max(0, mol));
        moles[s.ordinal()] -= t;
        return t;
    }

    public double total() {
        double t = 0;
        for (double m : moles) t += m;
        return t;
    }

    public boolean isEmpty() {
        return total() < 1e-12;
    }

    public double fraction(Substance s) {
        double t = total();
        return t <= 0 ? 0 : get(s) / t;
    }

    /** Pression partielle (kPa) dans un volume (m³). */
    public double kPa(Substance s, double volume) {
        return Gas.kPa(get(s), volume);
    }

    public double pressureKPa(double volume) {
        return Gas.kPa(total(), volume);
    }

    public void addAll(GasMix other) {
        for (int i = 0; i < moles.length; i++) moles[i] += other.moles[i];
    }

    /** Retire une fraction (0..1) de chaque espèce et la renvoie (conservation exacte). */
    public GasMix takeFraction(double f) {
        GasMix out = new GasMix();
        f = Math.max(0, Math.min(1, f));
        for (int i = 0; i < moles.length; i++) {
            double t = moles[i] * f;
            moles[i] -= t;
            out.moles[i] = t;
        }
        return out;
    }

    /** Retire {@code mol} moles au total, en gardant la composition. */
    public GasMix takeMoles(double mol) {
        double t = total();
        return t <= 0 ? new GasMix() : takeFraction(mol / t);
    }

    public GasMix copy() {
        GasMix c = new GasMix();
        System.arraycopy(moles, 0, c.moles, 0, moles.length);
        return c;
    }

    public void clear() {
        Arrays.fill(moles, 0);
    }

    public void scale(double f) {
        for (int i = 0; i < moles.length; i++) moles[i] *= Math.max(0, f);
    }

    /** Air standard (101,3 kPa) pour un volume donné. */
    public static GasMix standardAir(double volume) {
        GasMix m = new GasMix();
        m.set(Substance.O2, Gas.moles(Gas.STD_O2_KPA, volume));
        m.set(Substance.N2, Gas.moles(Gas.STD_N2_KPA, volume));
        m.set(Substance.CO2, Gas.moles(Gas.STD_CO2_KPA, volume));
        return m;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        for (Substance s : Substance.VALUES) if (get(s) > 0) t.putDouble(s.id(), get(s));
        return t;
    }

    public static GasMix load(CompoundTag t) {
        GasMix m = new GasMix();
        for (Substance s : Substance.VALUES) m.set(s, t.getDouble(s.id()));
        return m;
    }
}
