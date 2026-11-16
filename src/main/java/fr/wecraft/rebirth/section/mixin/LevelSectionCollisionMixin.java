package fr.wecraft.rebirth.section.mixin;

import java.util.List;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;

import com.google.common.collect.Iterables;

import fr.wecraft.rebirth.section.SectionCollisions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ajoute les blocs projetés des sections aux collisions de blocs du monde (entités, joueurs, contrôles serveur).
 * Surcharge la méthode par défaut de {@link CollisionGetter} dans {@link Level} (même implémentation vanilla + ajout).
 */
@Mixin(Level.class)
public abstract class LevelSectionCollisionMixin implements CollisionGetter {

    @Override
    public Iterable<VoxelShape> getBlockCollisions(@Nullable Entity entity, AABB box) {
        Iterable<VoxelShape> vanilla = () -> new BlockCollisions<>(this, entity, box, false, (pos, shape) -> shape);
        List<VoxelShape> projected = SectionCollisions.shapes((Level) (Object) this, entity, box);
        return projected.isEmpty() ? vanilla : Iterables.concat(vanilla, projected);
    }
}
