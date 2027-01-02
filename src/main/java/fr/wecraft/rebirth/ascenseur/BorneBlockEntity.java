package fr.wecraft.rebirth.ascenseur;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BorneBlockEntity extends BlockEntity implements PowerNode {
    private static final Set<BorneBlockEntity> TOUTES = Collections.newSetFromMap(new WeakHashMap<>());
    private String nom = "";
    public BorneBlockEntity(BlockPos p, BlockState s) { super(ModBlockEntities.BORNE_PALIER.get(), p, s); }
    static List<BorneBlockEntity> chargees(Level l) { synchronized (TOUTES) { return TOUTES.stream().filter(b -> b.level == l && !b.isRemoved()).toList(); } }
    String nom() { return nom; }
    void nommer(String n) { nom = n.length() > 32 ? n.substring(0, 32) : n; setChanged(); }
    /** Le sol du palier : le premier appui sous la borne, du côté où l'on se tient. */
    double sol() {
        BlockPos d = worldPosition.relative(getBlockState().getValue(BorneBlock.FACING)); if (level == null) return worldPosition.getY() - 1;
        for (int k = 0; k < 4; k++) { BlockPos q = d.below(k); var v = level.getBlockState(q).getCollisionShape(level, q); if (!v.isEmpty()) return q.getY() + v.max(net.minecraft.core.Direction.Axis.Y) - Ascenseur.SOL; }
        return worldPosition.getY() - 1 - Ascenseur.SOL;
    }
    @Override public void onLoad() { super.onLoad(); synchronized (TOUTES) { TOUTES.add(this); } }
    @Override public void setRemoved() { super.setRemoved(); synchronized (TOUTES) { TOUTES.remove(this); } }
    @Override public double powerDemand() { return 40; }
    @Override public String powerLabel() { return "Ascenseur"; }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (!nom.isEmpty()) t.putString("nom", nom); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); nom = t.getString("nom"); }
}
