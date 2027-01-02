package fr.wecraft.rebirth.perimetre;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.Machines;
import fr.wecraft.rebirth.monde.Colonie;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

public class PiquetBlockEntity extends BlockEntity {
    /** Auto-test : tous les piquets ont du courant. */
    public static boolean essai;
    private final EnergyStorage fe = new EnergyStorage(40000, 2000, 2000);
    @Nullable private BlockPos suivant; private boolean actif;
    public PiquetBlockEntity(BlockPos p, BlockState s) { super(ModBlockEntities.PIQUET.get(), p, s); }
    public IEnergyStorage energie(@Nullable Direction d) { return fe; }
    @Nullable public BlockPos suivant() { return suivant; }
    public boolean actif() { return actif; }

    /** Du courant à cet endroit : à bord, celui du vaisseau ; au sol, celui d'une base proche ; sinon la réserve FE du piquet (20 FE par demi-seconde). */
    boolean alimente(ServerLevel l) {
        if (essai) return true;
        if (!Perimetres.planete(l)) { if (PowerGrid.get(l.getServer()).mode().equals("normal") && fr.wecraft.rebirth.nav.ShipMotion.aboard(l.getServer(), l, worldPosition.getCenter())) return true; }
        else if (Colonie.dans(l, worldPosition) || Colonie.proche(l, worldPosition, 24)) return true;
        for (GiantCoreBlockEntity m : GiantCoreBlockEntity.CHARGEES) if ((m instanceof Machines.Secours || m instanceof Machines.Fusion f && f.running()) && !m.isRemoved() && m.getLevel() == l && m.getBlockPos().distSqr(worldPosition) < 64 * 64) return true;
        if (fe.getEnergyStored() < 20) return false; fe.extractEnergy(20, false); setChanged(); return true;
    }
    void montrer(@Nullable BlockPos n, boolean a) {
        if (java.util.Objects.equals(n, suivant) && a == actif) return; suivant = n; actif = a; setChanged(); if (level == null) return;
        BlockState s = getBlockState(); if (s.getValue(PiquetBlock.ACTIF) != a) { level.setBlock(worldPosition, s.setValue(PiquetBlock.ACTIF, a), 2 | 16); BlockState h = level.getBlockState(worldPosition.above()); if (h.is(s.getBlock())) level.setBlock(worldPosition.above(), h.setValue(PiquetBlock.ACTIF, a), 2 | 16); }
        level.sendBlockUpdated(worldPosition, s, getBlockState(), 2);
    }
    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel l) l.getServer().execute(() -> { if (!isRemoved()) Perimetres.get(l).ajouter(worldPosition); }); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("fe", fe.getEnergyStored()); if (suivant != null) t.putLong("suivant", suivant.asLong()); t.putBoolean("actif", actif); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); fe.receiveEnergy(0, true); if (t.contains("fe")) fe.deserializeNBT(r, net.minecraft.nbt.IntTag.valueOf(t.getInt("fe"))); suivant = t.contains("suivant") ? BlockPos.of(t.getLong("suivant")) : null; actif = t.getBoolean("actif"); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
