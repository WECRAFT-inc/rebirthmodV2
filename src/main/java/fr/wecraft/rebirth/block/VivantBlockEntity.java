package fr.wecraft.rebirth.block;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Entité sans données : elle ne sert qu'à faire bouger les pièces mobiles d'un bloc (radar, guidon, anneau de confinement). */
public class VivantBlockEntity extends BlockEntity {
    public VivantBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.VIVANT.get(), pos, state); }

    /** Bloc qui porte cette entité. */
    public interface Porteur extends EntityBlock {
        @Override default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return ModBlockEntities.VIVANT.get().isValid(state) ? new VivantBlockEntity(pos, state) : null;
        }
    }
}
