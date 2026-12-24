package fr.wecraft.rebirth.gravity;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Champ de gravité en un point, exprimé en g (vecteur : bas normal = (0, -1, 0)).
 *
 * Application :
 *  - direction → moteur de gravité orientée ({@link ZoneGravityLink}) : l'entité pivote et marche sur la paroi.
 *  - intensité des créatures → attribut vanilla {@code gravity}, qui agit selon le « bas » local de l'entité.
 *    Il est synchronisé au client, donc la prédiction de mouvement du joueur reste exacte.
 */
public final class GravityField {
    /** Accélération vanilla d'une entité vivante à 1 g (blocs/tick²). */
    public static final double VANILLA_GRAVITY = 0.08;
    /** L'attribut vanilla est borné à 1.0 → 12.5 g. */
    private static final double MAX_G = 1.0 / VANILLA_GRAVITY;

    private static final ResourceLocation GRAVITY_MODIFIER = RebirthMod.id("ship_gravity");
    private static final ResourceLocation FALL_MODIFIER = RebirthMod.id("ship_gravity_fall");

    /**
     * Vecteur gravité (en g) à la position d'une entité, ou null si Rebirth ne gère pas cet endroit
     * (hors compartiment, hors zone, dimension normale).
     */
    @Nullable
    public static Vec3 vectorAt(ServerLevel level, Entity entity) {
        Vec3 pos = entity.position();
        GravityZone zone = ZoneGravityLink.zoneFor(entity, GravityChangerAPI.getGravityDirection(entity));
        if (zone != null) return zone.vector();

        CompartmentManager m = CompartmentManager.get(level);
        Compartment c = m.at(BlockPos.containing(pos.x, pos.y + 0.1, pos.z));
        if (c == null) c = m.at(BlockPos.containing(entity.getEyePosition()));
        if (c != null) return new Vec3(0, -c.gravity(), 0);

        if (fr.wecraft.rebirth.nav.PlanetEnv.isPlanet(level) || CompartmentManager.isVacuumDimension(level)
                || CompartmentManager.isZeroGravityDimension(level)) {
            return new Vec3(0, -fr.wecraft.rebirth.monde.Lois.pesanteur(level, entity, CompartmentManager.defaultGravity(level)), 0);
        }
        return null;
    }

    /** Appelé chaque tick serveur pour chaque joueur. */
    public static void updatePlayer(ServerPlayer player) {
        if (player.isSpectator()) {
            clear(player);
            return;
        }
        Vec3 g = vectorAt(player.serverLevel(), player);
        if (g == null) clear(player);
        else applyAttributes(player, g);
    }

    public static void applyAttributes(LivingEntity e, Vec3 g) {
        double factor = Math.min(MAX_G, g.length());
        // ADD_MULTIPLIED_TOTAL : valeur = base × (1 + amount) → amount = facteur − 1
        set(e.getAttribute(Attributes.GRAVITY), GRAVITY_MODIFIER, factor - 1.0);
        set(e.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), FALL_MODIFIER, g.length() - 1.0);
    }

    public static void clear(LivingEntity e) {
        remove(e.getAttribute(Attributes.GRAVITY), GRAVITY_MODIFIER);
        remove(e.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), FALL_MODIFIER);
    }

    private static void set(@Nullable AttributeInstance inst, ResourceLocation id, double amount) {
        if (inst == null) return;
        AttributeModifier current = inst.getModifier(id);
        if (current != null && Math.abs(current.amount() - amount) < 1e-4) return;
        inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void remove(@Nullable AttributeInstance inst, ResourceLocation id) {
        if (inst != null && inst.getModifier(id) != null) inst.removeModifier(id);
    }

    private GravityField() {}
}
