package fr.wecraft.rebirth.gravitycore.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import fr.wecraft.rebirth.gravitycore.GravityComponent;
import fr.wecraft.rebirth.gravitycore.GravityHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Remplace Cardinal Components (Fabric) : chaque entité porte son {@link GravityComponent},
 * créé à la demande.
 */
@Mixin(Entity.class)
public abstract class EntityGravityHolderMixin implements GravityHolder {
    @Shadow
    private Level level;

    // Pas d'initialiseur : il serait exécuté après le début du constructeur et effacerait un composant créé tôt.
    @Unique
    private GravityComponent rebirth$gravity;

    @Override
    public GravityComponent rebirth$getGravityComponent() {
        GravityComponent c = rebirth$gravity;
        if (c == null) {
            c = new GravityComponent((Entity) (Object) this);
            rebirth$gravity = c;
        }
        return c;
    }

    @Override
    @Nullable
    public GravityComponent rebirth$getGravityComponentOrNull() {
        if (rebirth$gravity == null && level == null) return null;
        return rebirth$getGravityComponent();
    }
}
