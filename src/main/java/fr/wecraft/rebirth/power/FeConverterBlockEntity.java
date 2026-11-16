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

/**
 * Convertisseur FE : passerelle avec les autres mods. Les générateurs FE voisins y versent leur énergie (elle part
 * dans le réseau du vaisseau) ; les machines FE voisines y puisent (il se comporte alors comme un appareil branché
 * à son panneau, avec plombs et coupures).
 */
public class FeConverterBlockEntity extends BlockEntity implements PowerNode {
    public static final int CAP = 400_000, RATE = 20_000;
    public static final double W_PER_FE_TICK = 50.0; // 1 FE/t = 20 × 2,5 J/s
    private int in, out, wantFe;
    /** FE/t réellement poussés vers les machines voisines (lissé) : seule cette sortie compte pour le plomb. */
    private double pushedEma;

    private final IEnergyStorage storage = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean sim) { int r = Math.min(max, Math.min(RATE, CAP - in)); if (!sim) { in += r; setChanged(); } return r; }
        @Override public int extractEnergy(int max, boolean sim) { int r = Math.min(max, Math.min(RATE, out)); if (!sim) { out -= r; setChanged(); } return r; }
        @Override public int getEnergyStored() { return in + out; }
        @Override public int getMaxEnergyStored() { return CAP * 2; }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return true; }
    };

    public FeConverterBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.FE_CONVERTER.get(), pos, state); }

    public IEnergyStorage energy(Direction side) { return storage; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FeConverterBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        PowerGrid g = PowerGrid.get(sl.getServer());
        // Recharge depuis le réseau selon la part accordée
        be.out = Math.min(CAP, be.out + (int) Math.floor(be.wantFe * g.fraction(sl, pos)));
        // Pousse vers les machines FE voisines
        int pushed = 0;
        for (Direction d : Direction.values()) {
            if (be.out <= 0) break;
            IEnergyStorage t = sl.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(d), d.getOpposite());
            if (t == null || t == be.storage || !t.canReceive()) continue;
            if (sl.getBlockEntity(pos.relative(d)) instanceof FeConverterBlockEntity) continue;
            int r = t.receiveEnergy(Math.min(be.out, RATE), false);
            be.out -= r; pushed += r;
        }
        be.pushedEma += (pushed - be.pushedEma) * 0.05;
        // Demande au réseau = ce qui sort réellement vers les machines, plus une petite réserve (16 000 FE).
        // L'énergie qui ENTRE (générateurs FE branchés sur le convertisseur) est une production : elle ne charge jamais le plomb.
        int reserve = Math.max(0, 16_000 - be.out);
        be.wantFe = Math.min(Math.min(RATE, CAP - be.out), (int) Math.ceil(be.pushedEma * 1.1) + Math.min(reserve, 40));
    }

    @Override public double powerDemand() { return wantFe * W_PER_FE_TICK; }
    @Override public double powerOffer() { return Math.min(in, RATE) * W_PER_FE_TICK; }
    @Override public void powerResult(double f, double producedW, double batteryW) {
        // appelé tous les 10 ticks : la production couvre 10 ticks
        in = Math.max(0, in - (int) Math.round(producedW / W_PER_FE_TICK * 10));
        setChanged();
    }
    @Override public String powerLabel() { return "Convertisseur FE"; }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).addSource(sl, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("in", in); t.putInt("out", out); }
    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); in = t.getInt("in"); out = t.getInt("out"); }
}
