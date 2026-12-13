package fr.wecraft.rebirth.bridge;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Support du rendu de la projection (aucune donnée : tout vient du client). */
public class HoloTableBlockEntity extends BlockEntity {
    public HoloTableBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.HOLO_TABLE.get(), pos, state); }

    public AABB renderBox() { return new AABB(worldPosition).inflate(2, 3, 2); }
}
