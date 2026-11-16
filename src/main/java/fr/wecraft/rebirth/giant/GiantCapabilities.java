package fr.wecraft.rebirth.giant;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class GiantCapabilities {
    private GiantCapabilities() {}
    public static void register(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.GIANT_PART.get(), (be, side) -> be.fluid(side));
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.GIANT_PART.get(), (be, side) -> be.items(side));
    }
}
