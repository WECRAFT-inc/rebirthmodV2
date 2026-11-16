package fr.wecraft.rebirth.gravitycore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.inventory.Slot;

@Mixin(Slot.class)
public interface SlotPosAccessor {
    @Mutable @Accessor("x") void rebirth$setX(int x);
    @Mutable @Accessor("y") void rebirth$setY(int y);
}
