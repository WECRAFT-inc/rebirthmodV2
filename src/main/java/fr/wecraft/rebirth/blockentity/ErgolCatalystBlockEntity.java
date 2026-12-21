package fr.wecraft.rebirth.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.chem.Substance;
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
 * Catalyseur à ergol : mélange méthane liquide et oxygène liquide dans le rapport stœchiométrique
 * CH₄ + 2 O₂ (1 mol pour 2) pour produire le carburant « Ergol ». Volume conservé (1 mB de chaque liquide → 1 mB d'ergol).
 * Les liquides entrent par n'importe quelle face ; l'ergol se soutire par n'importe quelle face.
 */
public class ErgolCatalystBlockEntity extends GasMachineBlockEntity {
    public static final int TANK_CAPACITY = 16_000;
    private static final double COOLING_FE_PER_TICK = 20;

    private final FluidTank lox = tank(ModFluids.LIQUID_OXYGEN);
    private final FluidTank lch4 = tank(ModFluids.LIQUID_METHANE);
    private final FluidTank ergol = tank(ModFluids.ERGOL);
    private double loxDebt, ch4Debt, ergolDebt;

    private final IFluidHandler handler = new IFluidHandler() {
        private FluidTank[] tanks() {
            return new FluidTank[] {lox, lch4, ergol};
        }

        @Override
        public int getTanks() {
            return 3;
        }

        @Override
        public FluidStack getFluidInTank(int t) {
            return tanks()[t].getFluid();
        }

        @Override
        public int getTankCapacity(int t) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int t, FluidStack stack) {
            return t < 2 && tanks()[t].isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (ModFluids.LIQUID_OXYGEN.is(resource)) return lox.fill(resource, action);
            if (ModFluids.LIQUID_METHANE.is(resource)) return lch4.fill(resource, action);
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return ergol.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return ergol.drain(maxDrain, action);
        }
    };

    public ErgolCatalystBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ERGOL_CATALYST.get(), pos, state, 20_000, 1_000);
    }

    private FluidTank tank(ModFluids.Entry e) {
        return new FluidTank(TANK_CAPACITY, e::is) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    @Nullable
    @Override
    public IFluidHandler fluidHandler(@Nullable Direction side) {
        return handler;
    }

    @Override
    protected boolean tickServer(ServerLevel level) {
        // méthane et oxygène liquéfiés à partir des réserves centrales (plus de condenseur ni de tuyaux)
        if (level.getGameTime() % 20 == 0) {
            var st = fr.wecraft.rebirth.atmosphere.ShipStores.get(level.getServer());
            int mb = Math.min(lch4.getSpace(), 200);
            if (mb > 0) { double mol = st.take(Substance.CH4, mb * Substance.CH4.molesPerMb()); lch4.fill(ModFluids.LIQUID_METHANE.stack((int) Math.floor(mol / Substance.CH4.molesPerMb())), IFluidHandler.FluidAction.EXECUTE); }
            mb = Math.min(lox.getSpace(), 400);
            if (mb > 0 && st.o2 > 2000) { double mol = st.take(Substance.O2, mb * Substance.O2.molesPerMb()); lox.fill(ModFluids.LIQUID_OXYGEN.stack((int) Math.floor(mol / Substance.O2.molesPerMb())), IFluidHandler.FluidAction.EXECUTE); }
        }
        double ch4Mol = RebirthConfig.ERGOL_CH4_MOL_PER_SECOND.get() / 20.0;
        double ch4Mb = ch4Mol / Substance.CH4.molesPerMb();
        double o2Mb = 2 * ch4Mol / Substance.O2.molesPerMb();
        if (lch4.getFluidAmount() < Math.ceil(ch4Debt + ch4Mb) || lox.getFluidAmount() < Math.ceil(loxDebt + o2Mb)) return false;
        if (ergol.getSpace() < Math.ceil(ergolDebt + ch4Mb + o2Mb)) return false;
        if (!useEnergy(COOLING_FE_PER_TICK)) return false;
        ch4Debt += ch4Mb;
        loxDebt += o2Mb;
        ergolDebt += ch4Mb + o2Mb;
        int c = (int) Math.floor(ch4Debt), o = (int) Math.floor(loxDebt), e = (int) Math.floor(ergolDebt);
        if (c > 0) lch4.drain(c, IFluidHandler.FluidAction.EXECUTE);
        if (o > 0) lox.drain(o, IFluidHandler.FluidAction.EXECUTE);
        if (e > 0) ergol.fill(ModFluids.ERGOL.stack(e), IFluidHandler.FluidAction.EXECUTE);
        ch4Debt -= c;
        loxDebt -= o;
        ergolDebt -= e;
        setChanged();
        return true;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        lines.add(Component.translatable("info.rebirth.ergol.tanks", lox.getFluidAmount(), lch4.getFluidAmount(),
                ergol.getFluidAmount(), TANK_CAPACITY));
        lines.add(Component.translatable("info.rebirth.ergol.hint"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("lox", lox.writeToNBT(registries, new CompoundTag()));
        tag.put("lch4", lch4.writeToNBT(registries, new CompoundTag()));
        tag.put("ergol", ergol.writeToNBT(registries, new CompoundTag()));
        tag.putDouble("loxDebt", loxDebt);
        tag.putDouble("ch4Debt", ch4Debt);
        tag.putDouble("ergolDebt", ergolDebt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lox.readFromNBT(registries, tag.getCompound("lox"));
        lch4.readFromNBT(registries, tag.getCompound("lch4"));
        ergol.readFromNBT(registries, tag.getCompound("ergol"));
        loxDebt = tag.getDouble("loxDebt");
        ch4Debt = tag.getDouble("ch4Debt");
        ergolDebt = tag.getDouble("ergolDebt");
    }
}
