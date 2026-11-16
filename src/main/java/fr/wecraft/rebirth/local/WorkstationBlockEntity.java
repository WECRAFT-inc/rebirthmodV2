package fr.wecraft.rebirth.local;

import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class WorkstationBlockEntity extends BlockEntity implements PowerNode {
    public WorkstationBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.WORKSTATION.get(), pos, state); }
    @Override public double powerDemand() { return 350; }
    @Override public String powerLabel() { return "Poste de travail (" + (getBlockState().getBlock() instanceof WorkstationBlock w ? w.job : "?") + ")"; }
}
