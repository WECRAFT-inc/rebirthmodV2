package fr.wecraft.rebirth.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Ancien petit modèle de l'unité d'ergol cryogénique, gardé pour les mondes où il est posé : quatre fois moins de réserve, même principe que le
 * grand (voir {@link fr.wecraft.rebirth.giant.Cuves.Ergol}). Il tourne tant que l'air du bord est produit, s'arrête plein, et se vide par toutes ses faces.
 */
public class ErgolCatalystBlockEntity extends GasMachineBlockEntity {
    public static final int TANK_CAPACITY = 16_000;
    private static final double COOLING_FE_PER_TICK = 20;

    private final FluidTank ergol = new FluidTank(TANK_CAPACITY, ModFluids.ERGOL::is) { @Override protected void onContentsChanged() { setChanged(); } };
    private double reste;

    private final IFluidHandler handler = new IFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return ergol.getFluid(); }
        @Override public int getTankCapacity(int t) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int t, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return ergol.drain(resource, action); }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return ergol.drain(maxDrain, action); }
    };

    public ErgolCatalystBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.ERGOL_CATALYST.get(), pos, state, 20_000, 1_000); }

    @Nullable
    @Override
    public IFluidHandler fluidHandler(@Nullable Direction side) { return handler; }

    @Override
    protected boolean tickServer(ServerLevel level) {
        if (ergol.getSpace() <= 0 || !ShipStores.get(level.getServer()).air() || !useEnergy(COOLING_FE_PER_TICK)) return false;
        reste += TANK_CAPACITY / (RebirthConfig.METHANE_HEURES.get() * 72_000);
        int n = (int) reste; reste -= n;
        if (n > 0) ergol.fill(ModFluids.ERGOL.stack(n), IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        lines.add(Component.translatable("info.rebirth.ergol.tanks", ergol.getFluidAmount(), TANK_CAPACITY));
        lines.add(Component.translatable("info.rebirth.ergol.hint"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.saveAdditional(tag, registries); tag.put("ergol", ergol.writeToNBT(registries, new CompoundTag())); }
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.loadAdditional(tag, registries); ergol.readFromNBT(registries, tag.getCompound("ergol")); }
}
