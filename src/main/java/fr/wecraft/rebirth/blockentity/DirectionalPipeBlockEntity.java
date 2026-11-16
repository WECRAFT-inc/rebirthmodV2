package fr.wecraft.rebirth.blockentity;

import java.util.List;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.DirectionalPipeBlock;
import fr.wecraft.rebirth.block.DirectionalPipeBlock.Mode;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tuyau directionnel : relie le réseau A (arrière) au réseau B (avant) dans un seul sens.
 * Sans énergie c'est un clapet anti-retour (le gaz ne passe que s'il va naturellement dans le bon sens) ;
 * alimenté en FE, il pompe contre la pression (travail de compression isotherme). Fermé : aucun passage.
 */
public class DirectionalPipeBlockEntity extends GasMachineBlockEntity {
    private final Port a = addPort("a", Side.BACK, false);
    private final Port b = addPort("b", Side.FRONT, false);

    public DirectionalPipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DIRECTIONAL_PIPE.get(), pos, state, 20_000, 4_000);
    }

    @Override
    public Direction facing() {
        BlockState s = getBlockState();
        return s.hasProperty(DirectionalPipeBlock.FACING) ? s.getValue(DirectionalPipeBlock.FACING) : Direction.NORTH;
    }

    public Mode mode() {
        BlockState s = getBlockState();
        return s.hasProperty(DirectionalPipeBlock.MODE) ? s.getValue(DirectionalPipeBlock.MODE) : Mode.FORWARD;
    }

    @Override
    protected boolean portEnabled(Port p) {
        return mode() != Mode.CLOSED;
    }

    @Override
    protected boolean tickServer(ServerLevel level) {
        Mode mode = mode();
        if (mode == Mode.CLOSED) return false;
        Port in = mode == Mode.FORWARD ? a : b;
        Port out = mode == Mode.FORWARD ? b : a;
        double vIn = in.buffer.volume(), vOut = out.buffer.volume();
        double nIn = in.gas().total(), nOut = out.gas().total();
        double rate = RebirthConfig.DIRECTIONAL_PIPE_MOL_PER_SECOND.get() / 20.0;
        // Passage libre tant que la pression d'entrée est supérieure
        double free = Math.max(0, (nIn * vOut - nOut * vIn) / (vIn + vOut));
        double moved = 0;
        double n = Math.min(rate, free);
        if (n > 1e-9) {
            out.gas().addAll(in.gas().takeMoles(n));
            moved += n;
        }
        // Pompage contre la pression, si alimenté
        double pump = Math.min(rate - moved, in.gas().total());
        if (pump > 1e-9 && !out.full()) {
            double fe = compressionFe(pump, in.kPa(), out.kPa());
            if (hasEnergy(fe) && useEnergy(fe)) {
                GasMix g = in.gas().takeMoles(pump);
                out.gas().addAll(g);
                moved += pump;
            }
        }
        if (moved > 0) setChanged();
        return moved > 1e-9;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        lines.add(Component.translatable("info.rebirth.dirpipe.mode", Component.translatable("mode.rebirth." + mode().getSerializedName())));
        super.appendInfo(lines);
        lines.add(Component.translatable("info.rebirth.dirpipe.hint"));
    }
}
