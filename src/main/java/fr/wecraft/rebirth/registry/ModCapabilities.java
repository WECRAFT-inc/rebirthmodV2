package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.blockentity.GasMachineBlockEntity;
import fr.wecraft.rebirth.item.CryoBottleItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Expose l'énergie (FE), les fluides et les objets via les capabilities NeoForge standard.
 * C'est ce qui permet à n'importe quel câble/tuyau (Create, Mekanism, Thermal, IE...) de s'y brancher.
 */
public final class ModCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        machine(event, ModBlockEntities.DIRECTIONAL_PIPE.get());
        machine(event, ModBlockEntities.COMPRESSOR.get());
        machine(event, ModBlockEntities.CONDENSER.get());
        machine(event, ModBlockEntities.BOTTLER.get());
        machine(event, ModBlockEntities.ERGOL_CATALYST.get());
        machine(event, ModBlockEntities.LIFEPACK_COMPRESSOR.get());
        machine(event, ModBlockEntities.CENTRIFUGE.get());

        // FE externe : passe désormais par un convertisseur FE relié à un panneau (réseau du vaisseau).
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.FE_CONVERTER.get(), (be, side) -> be.energy(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.PIQUET.get(), (be, side) -> be.energie(side));
        fr.wecraft.rebirth.giant.GiantCapabilities.register(event);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CRYO_TANK.get(), (be, side) -> be.tank());
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> CryoBottleItem.handler(stack), ModItems.CRYO_BOTTLE.get());
    }

    private static <T extends GasMachineBlockEntity> void machine(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> be.fluidHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.itemHandler(side));
    }

    private ModCapabilities() {}
}
