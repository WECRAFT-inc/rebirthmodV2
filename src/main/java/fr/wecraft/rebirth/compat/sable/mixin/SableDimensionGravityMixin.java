package fr.wecraft.rebirth.compat.sable.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.wecraft.rebirth.compat.sable.SableGravity;
import net.minecraft.world.level.Level;

/** Gravité de base des navettes (Create Aeronautics / Sable) : celle de la planète, zéro dans l'espace. */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData", remap = false)
public abstract class SableDimensionGravityMixin {
    @Inject(method = "getGravity(Lnet/minecraft/world/level/Level;Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void rebirth$gravity(Level level, Vector3dc pos, Vector3d dest, CallbackInfoReturnable<Vector3d> cir) {
        double g = SableGravity.baseGravity(level);
        if (!Double.isNaN(g)) cir.setReturnValue(dest.set(0, -g, 0));
    }
}
