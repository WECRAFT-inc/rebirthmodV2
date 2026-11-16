package fr.wecraft.rebirth.water;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sert seulement à retrouver les conduites au chargement du monde. */
public class WaterPipeBlockEntity extends BlockEntity {
    public WaterPipeBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.WATER_PIPE.get(), pos, state); }
    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) { WaterNetworks.get(sl).seed(worldPosition); WaterNetworks.get(sl).markDirty(); } }
}
