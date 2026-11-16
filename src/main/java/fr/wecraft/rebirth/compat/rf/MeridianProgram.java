package fr.wecraft.rebirth.compat.rf;

import com.mrcrayfish.furniture.refurbished.blockentity.IComputer;
import com.mrcrayfish.furniture.refurbished.computer.Program;

import net.minecraft.resources.ResourceLocation;

/** Programme « Meridian » installé dans tous les ordinateurs Refurbished Furniture. */
public class MeridianProgram extends Program {
    public MeridianProgram(ResourceLocation id, IComputer computer) {
        super(id, computer);
    }
}
