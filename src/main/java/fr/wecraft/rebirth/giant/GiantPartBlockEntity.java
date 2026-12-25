package fr.wecraft.rebirth.giant;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Partie d'une machine géante : connaît son cœur et sa place dans la machine ; relaie gaz, fluides et objets. */
public class GiantPartBlockEntity extends BlockEntity implements GasNode {
    private BlockPos core;
    private int lx, ly, lz;

    public GiantPartBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.GIANT_PART.get(), pos, state); }

    void bind(BlockPos core, int x, int y, int z) {
        this.core = core; lx = x; ly = y; lz = z;
        setChanged();
        if (level instanceof ServerLevel sl && coreBe() != null && coreBe().hasGasPort(lx, ly, lz)) GasNetworks.get(sl).register(worldPosition);
    }

    @Nullable public BlockPos core() { return core; }
    public int lx() { return lx; } public int ly() { return ly; } public int lz() { return lz; }

    @Nullable public GiantCoreBlockEntity coreBe() {
        return core != null && level != null && level.getBlockEntity(core) instanceof GiantCoreBlockEntity c ? c : null;
    }

    /** Côté monde → côté dans le repère de la machine. */
    Direction localSide(Direction side) {
        GiantCoreBlockEntity c = coreBe();
        return c == null ? side : c.toLocal(side);
    }

    @Override public boolean connectsGas(Direction side) { GiantCoreBlockEntity c = coreBe(); return c != null && c.gasPort(lx, ly, lz, c.toLocal(side)) != null; }
    @Nullable @Override public GasHolder gasHolder(Direction side) { GiantCoreBlockEntity c = coreBe(); return c == null ? null : c.gasPort(lx, ly, lz, c.toLocal(side)); }

    public net.neoforged.neoforge.fluids.capability.IFluidHandler fluid(Direction side) {
        GiantCoreBlockEntity c = coreBe(); return c == null || side == null ? null : c.fluidPort(lx, ly, lz, c.toLocal(side));
    }
    public net.neoforged.neoforge.items.IItemHandler items(Direction side) {
        GiantCoreBlockEntity c = coreBe(); return c == null || side == null ? null : c.itemPort(lx, ly, lz, c.toLocal(side));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl && core != null) GasNetworks.get(sl).register(worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl) GasNetworks.get(sl).unregister(worldPosition);
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (core != null) { t.putLong("core", core.asLong()); t.putIntArray("l", new int[] {lx, ly, lz}); }
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        if (t.contains("core")) { core = BlockPos.of(t.getLong("core")); int[] l = t.getIntArray("l"); if (l.length == 3) { lx = l[0]; ly = l[1]; lz = l[2]; } }
    }
}
