package fr.wecraft.rebirth.energy;

import net.neoforged.neoforge.energy.EnergyStorage;

/** Stockage FE d'une machine : accepte l'énergie de l'extérieur, ne la restitue pas. */
public class MachineEnergyStorage extends EnergyStorage {
    private final Runnable onChanged;

    public MachineEnergyStorage(int capacity, int maxReceive, Runnable onChanged) {
        super(capacity, maxReceive, 0);
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int r = super.receiveEnergy(toReceive, simulate);
        if (r > 0 && !simulate) onChanged.run();
        return r;
    }

    /** Consomme exactement {@code amount} FE si disponible. */
    public boolean consume(int amount) {
        if (energy < amount) return false;
        energy -= amount;
        if (amount > 0) onChanged.run();
        return true;
    }

    public void setEnergy(int value) {
        energy = Math.max(0, Math.min(capacity, value));
    }
}
