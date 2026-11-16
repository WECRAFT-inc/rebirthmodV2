package fr.wecraft.rebirth.blockentity;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Cuve cryogénique : stocke un liquide du mod (O₂, N₂, H₂, CH₄ liquides, ergol). */
public class CryoTankBlockEntity extends BlockEntity {
    private final FluidTank tank;

    public CryoTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRYO_TANK.get(), pos, state);
        this.tank = new FluidTank(RebirthConfig.CRYO_TANK_CAPACITY_MB.get(), s -> ModFluids.of(s) != null) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    public FluidTank tank() {
        return tank;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
    }
}
