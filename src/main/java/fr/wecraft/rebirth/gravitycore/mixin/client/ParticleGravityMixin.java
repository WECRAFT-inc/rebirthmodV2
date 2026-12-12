package fr.wecraft.rebirth.gravitycore.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.network.ClientGravityZones;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;

/**
 * Zones de gravité : les particules tombent vers le sol de la zone, avec son intensité. On annule d'avance la chute
 * vanilla (vers le bas) appliquée plus loin dans tick(), puis on ajoute la chute dans la direction de la zone.
 */
@Mixin(Particle.class)
public abstract class ParticleGravityMixin {
    @Shadow protected double x;
    @Shadow protected double y;
    @Shadow protected double z;
    @Shadow protected double xd;
    @Shadow protected double yd;
    @Shadow protected double zd;
    @Shadow protected float gravity;
    @Shadow protected ClientLevel level;

    @Inject(method = "tick", at = @At("HEAD"))
    private void rebirth$zoneGravity(CallbackInfo ci) {
        if (gravity == 0 || level == null) return;
        GravityZone zone = ClientGravityZones.zoneAt(level.dimension().location(), new Vec3(x, y, z));
        if (zone == null) return;
        double a = 0.04 * gravity;
        Vec3 g = zone.vector();
        xd += g.x * a;
        yd += a + g.y * a;
        zd += g.z * a;
    }
}
