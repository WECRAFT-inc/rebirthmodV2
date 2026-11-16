package fr.wecraft.rebirth.gravity;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gravitycore.GravityComponent;
import fr.wecraft.rebirth.network.ClientGravityZones;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Relie les zones de gravité Rebirth au moteur de gravité orientée.
 *
 * Le moteur recalcule la gravité de chaque entité à chaque tick, côté serveur ET côté client
 * (le joueur local calcule la sienne lui-même, d'où la copie des zones sur le client).
 * Une zone impose alors sa direction : l'entité pivote (caméra, hitbox, mouvement) et marche sur la paroi.
 */
public final class ZoneGravityLink {
    /** Priorité de l'effet des zones (au-dessus de toute autre source). */
    public static final double PRIORITY = 1000.0;

    public static void init() {
        GravityComponent.registerUpdateListener(ZoneGravityLink::update);
    }

    private static void update(Entity entity, GravityComponent component) {
        GravityZone zone = zoneFor(entity, component.getCurrGravityDirection());
        if (zone == null) return;
        component.applyGravityDirectionEffect(zone.axisDirection(), null, PRIORITY);
        // L'intensité des créatures passe par l'attribut vanilla (voir GravityField) ;
        // pour les autres entités (objets, projectiles...) on utilise le multiplicateur du moteur.
        if (!(entity instanceof LivingEntity)) {
            component.applyGravityStrengthEffect(zone.strength());
        }
    }

    /**
     * Zone contenant l'entité. On teste les pieds légèrement décalés vers le « haut » courant :
     * ce point ne bouge pas quand l'entité pivote, ce qui évite les bascules en boucle en bord de zone.
     */
    @Nullable
    public static GravityZone zoneFor(Entity entity, Direction currentGravity) {
        Vec3 probe = entity.position().subtract(Vec3.atLowerCornerOf(currentGravity.getNormal()).scale(0.05));
        if (entity.level() instanceof ServerLevel server) {
            return GravityZoneManager.get(server).zoneAt(probe);
        }
        if (entity.level().isClientSide()) {
            return ClientGravityZones.zoneAt(entity.level().dimension().location(), probe);
        }
        return null;
    }

    private ZoneGravityLink() {}
}
