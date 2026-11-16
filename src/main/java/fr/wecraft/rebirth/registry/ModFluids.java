package fr.wecraft.rebirth.registry;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chem.Substance;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Liquides cryogéniques et carburant. 1 mB = 1 mL ; la quantité de matière suit la densité réelle du liquide. */
public final class ModFluids {
    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, RebirthMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, RebirthMod.MODID);
    public static final List<Entry> ALL = new ArrayList<>();

    public static final class Entry {
        public final String name;
        public final int color;
        @Nullable
        public final Substance substance;
        public final DeferredHolder<FluidType, FluidType> type;
        public final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
        public final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
        private BaseFlowingFluid.Properties properties;

        Entry(String name, int color, int temperatureK, int density, @Nullable Substance substance) {
            this.name = name;
            this.color = color;
            this.substance = substance;
            this.type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid.rebirth." + name).temperature(temperatureK).density(density).viscosity(300)
                    .canDrown(true).canSwim(false).canExtinguish(true)));
            this.source = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(properties));
            this.flowing = FLUIDS.register(name + "_flowing", () -> new BaseFlowingFluid.Flowing(properties));
            this.properties = new BaseFlowingFluid.Properties(type, source, flowing);
            ALL.add(this);
        }

        public FluidStack stack(int mb) {
            return new FluidStack(source.get(), mb);
        }

        public boolean is(FluidStack stack) {
            return !stack.isEmpty() && (stack.getFluid() == source.get() || stack.getFluid() == flowing.get());
        }
    }

    public static final Entry LIQUID_OXYGEN = new Entry("liquid_oxygen", 0xFF8FC8FF, 90, 1141, Substance.O2);
    public static final Entry LIQUID_NITROGEN = new Entry("liquid_nitrogen", 0xFFDDE6F0, 77, 807, Substance.N2);
    public static final Entry LIQUID_HYDROGEN = new Entry("liquid_hydrogen", 0xFFE8F4FF, 20, 71, Substance.H2);
    public static final Entry LIQUID_METHANE = new Entry("liquid_methane", 0xFFB8F0C0, 112, 422, Substance.CH4);
    /** Ergol : méthane liquide + oxygène liquide (rapport stœchiométrique 1:2 en moles). */
    public static final Entry ERGOL = new Entry("ergol", 0xFFFFB347, 100, 850, null);

    /** Liquide correspondant à une espèce condensable, ou null. */
    @Nullable
    public static Entry liquidOf(Substance s) {
        for (Entry e : ALL) if (e.substance == s) return e;
        return null;
    }

    @Nullable
    public static Entry of(FluidStack stack) {
        for (Entry e : ALL) if (e.is(stack)) return e;
        return null;
    }

    private ModFluids() {}
}
