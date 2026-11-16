package fr.wecraft.rebirth.gravity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import fr.wecraft.rebirth.gravitycore.EntityTags;
import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Gravité du vaisseau pour tout ce qui n'est pas un joueur : créatures (PNJ, animaux, monstres) par l'attribut vanilla
 * de gravité, et autres entités (bateaux, wagonnets, objets au sol, projectiles…) par l'intensité de Gravity Changer,
 * synchronisée aux clients. Mise à jour toutes les demi-secondes.
 */
public final class EntityGravity {
    private EntityGravity() {}

    private static final java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, Set<UUID>> TOUCHED = new java.util.HashMap<>();

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 10 != 0) return;
        Set<UUID> was = TOUCHED.computeIfAbsent(level.dimension(), k -> new HashSet<>());
        Set<UUID> now = new HashSet<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Player || e.isSpectator() || e.isPassenger() && e.getVehicle() instanceof Player) continue;
            Vec3 g = GravityField.vectorAt(level, e);
            if (e instanceof LivingEntity l) {
                if (l.isNoGravity()) continue;
                if (g != null) { GravityField.applyAttributes(l, g); now.add(e.getUUID()); }
                else if (was.contains(e.getUUID())) GravityField.clear(l);
            } else {
                if (!EntityTags.canChangeGravity(e)) continue;
                double f = g == null ? 1.0 : g.length();
                if (g != null) now.add(e.getUUID());
                else if (!was.contains(e.getUUID())) continue;
                if (Math.abs(GravityChangerAPI.getBaseGravityStrength(e) - f) > 0.01) GravityChangerAPI.setBaseGravityStrength(e, f);
            }
        }
        was.clear();
        was.addAll(now);
    }
}
