package fr.wecraft.rebirth.compat.sable.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.compat.sable.SableGravity;

/** À chaque pas de physique : une navette dans une zone de gravité du vaisseau (ou un compartiment) subit cette gravité-là. */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.ServerSubLevel", remap = false)
public abstract class SableSubLevelGravityMixin {
    @Inject(method = "prePhysicsTick", at = @At("HEAD"), remap = false, require = 0)
    private void rebirth$shipGravity(@Coerce Object system, @Coerce Object handle, double timeStep, CallbackInfo ci) {
        SableGravity.physicsTick(this, handle, timeStep);
    }
}
