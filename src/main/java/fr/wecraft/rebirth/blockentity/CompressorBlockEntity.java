package fr.wecraft.rebirth.blockentity;

import java.util.List;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Compresseur : aspire n'importe quel gaz par l'arrière et le refoule par le dessus jusqu'à la pression maximale
 * (20 MPa par défaut), typiquement vers une cuve. Énergie = travail de compression isotherme n·R·T·ln(p₂/p₁).
 */
public class CompressorBlockEntity extends GasMachineBlockEntity {
    private final Port input = addPort("gas_in", Side.BACK, true);
    private final Port output = addPort("gas_out", Side.TOP, false);

    public CompressorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPRESSOR.get(), pos, state, 100_000, 10_000);
        output.maxKPa = RebirthConfig.COMPRESSOR_MAX_KPA.get();
    }

    @Override
    protected boolean tickServer(ServerLevel level) {
        if (output.full()) return false;
        double mol = Math.min(RebirthConfig.COMPRESSOR_MOL_PER_SECOND.get() / 20.0, input.gas().total());
        if (mol <= 1e-9) return false;
        if (!useEnergy(compressionFe(mol, input.kPa(), output.kPa()))) return false;
        GasMix moved = input.gas().takeMoles(mol);
        output.gas().addAll(moved);
        setChanged();
        return true;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        lines.add(Component.translatable("info.rebirth.compressor.hint"));
    }
}
