package fr.wecraft.rebirth.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.energy.EnergyUnits;
import fr.wecraft.rebirth.energy.MachineEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Base des machines alimentées en FE.
 * Chaque tick serveur : {@link #tickServer} (par défaut : agit sur le compartiment voisin via {@link #work}).
 */
public abstract class PoweredMachineBlockEntity extends BlockEntity implements fr.wecraft.rebirth.power.PowerNode {
    protected final MachineEnergyStorage energy;
    /** Consommation du dernier tick (FE/t), pour l'affichage. */
    protected double lastUsage;
    protected boolean active;
    /** Fraction de FE due (les réactions consomment des quantités non entières). */
    private double energyDebt;

    private final int maxReceive;

    protected int maxIntake() { return maxReceive; }

    protected PoweredMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int maxReceive) {
        super(type, pos, state);
        this.maxReceive = maxReceive;
        this.energy = new MachineEnergyStorage(capacity, maxReceive, this::setChanged);
    }

    public IEnergyStorage getEnergyCapability(@Nullable Direction side) {
        return energy;
    }

    /** FE/t demandés au réseau au tick précédent. */
    int wantFe;
    /** Consommation réelle lissée (FE/t) : c'est elle que voit le plomb, pas le remplissage de la réserve. */
    double usedEma;
    /** Recharge lente de la réserve interne (FE/t), en plus de la consommation : 40 FE/t = 2 kW. */
    static final int TRICKLE = 40;

    @Override public double powerDemand() { return wantFe * fr.wecraft.rebirth.power.FeConverterBlockEntity.W_PER_FE_TICK; }
    @Override public String powerLabel() { return getBlockState().getBlock().getName().getString(); }

    public static <T extends PoweredMachineBlockEntity> void serverTick(Level level, BlockPos pos, BlockState state, T be) {
        if (!(level instanceof ServerLevel server)) return;
        // Le réseau du vaisseau remplit la réserve interne selon la part accordée au dernier calcul
        double f = fr.wecraft.rebirth.power.PowerGrid.get(server.getServer()).fraction(server, pos);
        int add = (int) Math.floor(be.wantFe * f);
        if (add > 0) be.energy.setEnergy(be.energy.getEnergyStored() + add);
        boolean wasActive = be.active;
        be.lastUsage = 0;
        int before = be.energy.getEnergyStored();
        be.active = be.tickServer(server);
        int used = Math.max(0, before - be.energy.getEnergyStored());
        be.usedEma += (used - be.usedEma) * 0.05;
        // Le réseau ne fournit que ce que la machine consomme réellement, plus une recharge lente de la réserve :
        // remplir d'un coup la réserve (des centaines de kW) faisait sauter les plombs à la mise sous tension.
        int space = be.energy.getMaxEnergyStored() - be.energy.getEnergyStored();
        be.wantFe = Math.max(0, Math.min(Math.min(space, be.maxIntake()), (int) Math.ceil(be.usedEma * 1.1) + Math.min(space, TRICKLE)));
        if (wasActive != be.active) be.setChanged();
        // Les joueurs voient les rotors tourner : on ne prévient qu'aux vrais changements, pas à chaque hoquet d'un cycle.
        if (be.active) be.repos = 0; else if (be.repos < 30) be.repos++;
        boolean m = be.active || be.repos < 30 && be.marche;
        if (m != be.marche) { be.marche = m; level.sendBlockUpdated(pos, state, state, 2); }
    }

    private int repos = 30;
    private boolean marche;
    /** Vu des joueurs : la machine tourne (sert aux animations). */
    public boolean marche() { return marche; }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); t.putBoolean("marche", marche); return t; }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() { return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this); }
    @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider r) { marche = t.getBoolean("marche"); }
    @Override public void onDataPacket(net.minecraft.network.Connection c, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket p, HolderLookup.Provider r) { if (p.getTag() != null) marche = p.getTag().getBoolean("marche"); }

    /** Travail d'un tick ; renvoie vrai si la machine a fonctionné. */
    protected boolean tickServer(ServerLevel level) {
        Compartment c = CompartmentManager.get(level).adjacentTo(worldPosition);
        return c != null && work(level, c);
    }

    /** Travail sur le compartiment voisin (machines simples). */
    protected boolean work(ServerLevel level, Compartment compartment) {
        return false;
    }

    /** Tente de consommer l'énergie d'un tick ; met à jour la consommation affichée. */
    protected boolean usePower(int fe) {
        if (!energy.consume(fe)) return false;
        lastUsage += fe;
        return true;
    }

    /** Consomme une quantité fractionnaire de FE (reste reporté au tick suivant). */
    protected boolean useEnergy(double fe) {
        if (fe <= 0) return true;
        double need = energyDebt + fe;
        int whole = (int) Math.floor(need);
        if (energy.getEnergyStored() < whole) return false;
        energy.consume(whole);
        energyDebt = need - whole;
        lastUsage += fe;
        return true;
    }

    /** Vrai si au moins {@code fe} FE sont disponibles. */
    protected boolean hasEnergy(double fe) {
        return energy.getEnergyStored() >= Math.ceil(energyDebt + fe);
    }

    /** Lignes d'information affichées au clic droit. */
    public void appendInfo(List<Component> lines) {
        lines.add(Component.translatable(active ? "info.rebirth.state.active" : "info.rebirth.state.idle"));
        lines.add(Component.translatable("info.rebirth.energy",
                EnergyUnits.formatEnergy(energy.getEnergyStored()), EnergyUnits.formatEnergy(energy.getMaxEnergyStored()),
                energy.getEnergyStored(), energy.getMaxEnergyStored()));
        lines.add(Component.translatable("info.rebirth.power", EnergyUnits.formatPower(lastUsage),
                String.format(java.util.Locale.ROOT, "%.1f", lastUsage)));
        if (level instanceof net.minecraft.server.level.ServerLevel sl)
            lines.add(Component.literal("Alimentée par le " + fr.wecraft.rebirth.power.PowerGrid.get(sl.getServer()).meterText(sl, worldPosition)).withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energy.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setEnergy(tag.getInt("energy"));
    }
}
