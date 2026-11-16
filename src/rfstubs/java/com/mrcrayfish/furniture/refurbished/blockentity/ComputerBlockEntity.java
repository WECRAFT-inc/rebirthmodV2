package com.mrcrayfish.furniture.refurbished.blockentity;

/** Stub de compilation (API de Refurbished Furniture) : jamais inclus dans le mod. */
public class ComputerBlockEntity extends ElectricityModuleBlockEntity implements IComputer {
    public ComputerBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state) {
        super(type, pos, state);
    }

    public net.minecraft.core.BlockPos getComputerPos() {
        throw new UnsupportedOperationException();
    }

    public boolean isNodePowered() {
        throw new UnsupportedOperationException();
    }

    public net.minecraft.world.MenuProvider createMenuProvider() {
        throw new UnsupportedOperationException();
    }

    public boolean isBeingUsed() {
        throw new UnsupportedOperationException();
    }

    public void syncStateToPlayer(net.minecraft.world.entity.player.Player player) {
        throw new UnsupportedOperationException();
    }
}
