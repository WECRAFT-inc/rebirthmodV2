package fr.wecraft.rebirth.power;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Convertisseur FE : passerelle avec les autres mods. Tant que le vaisseau a du courant, il alimente les machines FE posées contre lui. */
public class FeConverterBlockEntity extends BlockEntity implements PowerNode {
    public static final int CAP = 400_000, RATE = 20_000;
    public static final double W_PER_FE_TICK = 50.0; // 1 FE/t = 20 × 2,5 J/s
    private int out;

    private final IEnergyStorage storage = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean sim) { int r = Math.min(max, Math.min(RATE, CAP - out)); if (!sim) { out += r; setChanged(); } return r; }
        @Override public int extractEnergy(int max, boolean sim) { int r = Math.min(max, Math.min(RATE, out)); if (!sim) { out -= r; setChanged(); } return r; }
        @Override public int getEnergyStored() { return out; }
        @Override public int getMaxEnergyStored() { return CAP; }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return true; }
    };

    public FeConverterBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.FE_CONVERTER.get(), pos, state); }

    public IEnergyStorage energy(Direction side) { return storage; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FeConverterBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (PowerGrid.get(sl.getServer()).powered(sl, pos)) be.out = CAP;   // tant qu'il a du courant, il en donne
        for (Direction d : Direction.values()) {
            if (be.out <= 0) break;
            IEnergyStorage t = sl.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(d), d.getOpposite());
            if (t == null || t == be.storage || !t.canReceive()) continue;
            if (sl.getBlockEntity(pos.relative(d)) instanceof FeConverterBlockEntity) continue;
            be.out -= t.receiveEnergy(Math.min(be.out, RATE), false);
        }
    }

    @Override public double powerDemand() { return 500; }
    @Override public String powerLabel() { return "Convertisseur FE"; }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("out", out); }
    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); out = t.getInt("out"); }
}
