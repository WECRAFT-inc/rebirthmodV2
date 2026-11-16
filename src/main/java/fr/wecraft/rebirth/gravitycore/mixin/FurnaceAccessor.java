package fr.wecraft.rebirth.gravitycore.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceAccessor {
    @Accessor("litTime") int rebirth$litTime();
    @Accessor("litTime") void rebirth$setLitTime(int v);
    @Accessor("litDuration") void rebirth$setLitDuration(int v);
}
