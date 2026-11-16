package fr.wecraft.rebirth.blockentity;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Dépressuriseur : clapet vers l'extérieur. Alimenté en redstone, il ouvre le réseau sur le vide spatial. */
public class DepressurizerBlockEntity extends BlockEntity implements GasNode {

    public DepressurizerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEPRESSURIZER.get(), pos, state);
    }

    @Override
    public boolean connectsGas(Direction side) {
        return true;
    }

    @Nullable
    @Override
    public GasHolder gasHolder(Direction side) {
        if (!(level instanceof ServerLevel server) || !server.hasNeighborSignal(worldPosition)) return null;
        return Holders.outside(server);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) GasNetworks.get(server).register(worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel server) GasNetworks.get(server).unregister(worldPosition);
        super.setRemoved();
    }
}
