package fr.wecraft.rebirth.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.chem.Chemistry;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Condenseur : liquéfie une espèce choisie (O₂, N₂, H₂ ou CH₄) prélevée dans le gaz reçu à l'arrière.
 * Le liquide est poussé vers les blocs à fluides voisins (cuve cryogénique, embouteilleur, catalyseur à ergol,
 * tuyaux d'autres mods). Accroupi + clic droit (réservoir vide) : changer d'espèce.
 */
public class CondenserBlockEntity extends GasMachineBlockEntity {
    public static final int TANK_CAPACITY = 16_000;
    private static final Substance[] TARGETS = {Substance.O2, Substance.N2, Substance.CH4, Substance.H2};

    private final Port input = addPort("gas_in", Side.BACK, true);
    private Substance target = Substance.O2;
    /** Liquide produit mais pas encore un mB entier. */
    private double liquidDebt;

    private final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    /** Vue extérieure : on peut seulement vider le réservoir. */
    private final IFluidHandler drainOnly = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int t) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int t) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int t, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    };

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONDENSER.get(), pos, state, 60_000, 6_000);
    }

    @Nullable
    @Override
    public IFluidHandler fluidHandler(@Nullable Direction side) {
        return drainOnly;
    }

    @Override
    protected boolean tickServer(ServerLevel level) {
        pushLiquid(level);
        ModFluids.Entry liquid = ModFluids.liquidOf(target);
        if (liquid == null) return false;
        if (!tank.isEmpty() && !liquid.is(tank.getFluid())) return false;
        if (tank.getSpace() < 1) return false;
        double mol = Math.min(RebirthConfig.CONDENSER_MOL_PER_SECOND.get() / 20.0, input.gas().get(target));
        mol = Math.min(mol, (tank.getSpace() - liquidDebt) * target.molesPerMb());
        if (mol <= 1e-9) return false;
        if (!useEnergy(Chemistry.fe(Chemistry.LIQUEFACTION_KJ, mol))) return false;
        input.gas().take(target, mol);
        liquidDebt += mol / target.molesPerMb();
        int whole = (int) Math.floor(liquidDebt);
        if (whole > 0) {
            tank.fill(liquid.stack(whole), IFluidHandler.FluidAction.EXECUTE);
            liquidDebt -= whole;
        }
        setChanged();
        return true;
    }

    /** Pousse le liquide vers les réservoirs voisins (sauf l'arrière, réservé au gaz). */
    private void pushLiquid(ServerLevel level) {
        if (tank.isEmpty()) return;
        for (Direction d : Direction.values()) {
            if (d == direction(Side.BACK)) continue;
            IFluidHandler h = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(d), d.getOpposite());
            if (h == null) continue;
            int filled = h.fill(tank.getFluid().copyWithAmount(Math.min(1000, tank.getFluidAmount())), IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
            if (tank.isEmpty()) return;
        }
    }

    @Override
    public boolean sneakUse(Player player) {
        if (!tank.isEmpty()) {
            player.sendSystemMessage(Component.translatable("info.rebirth.condenser.not_empty"));
            return true;
        }
        int i = 0;
        while (TARGETS[i] != target) i++;
        target = TARGETS[(i + 1) % TARGETS.length];
        liquidDebt = 0;
        setChanged();
        player.sendSystemMessage(Component.translatable("info.rebirth.condenser.target", target.formula));
        return true;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        lines.add(Component.translatable("info.rebirth.condenser.status", target.formula,
                tank.isEmpty() ? Component.translatable("tooltip.rebirth.empty") : tank.getFluid().getHoverName(),
                tank.getFluidAmount(), TANK_CAPACITY));
        lines.add(Component.translatable("info.rebirth.condenser.hint"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putString("target", target.id());
        tag.putDouble("liquidDebt", liquidDebt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
        Substance s = Substance.byId(tag.getString("target"));
        if (s != null && s.condensable()) target = s;
        liquidDebt = tag.getDouble("liquidDebt");
    }
}
