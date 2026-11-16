package fr.wecraft.rebirth.blockentity;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.block.GasTankBlock;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cuve de gaz sous pression. Raccordable aux tuyaux sur ses six faces ; sa vanne (accroupi + clic droit) l'isole
 * du réseau. Vanne ouverte sur un réseau relié à une bouche extérieure ou un dépressuriseur : la cuve se vide dans l'espace.
 */
public class GasTankBlockEntity extends BlockEntity implements GasNode {
    private final Holders.Buffer buffer;

    public GasTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GAS_TANK.get(), pos, state);
        this.buffer = new Holders.Buffer(RebirthConfig.TANK_VOLUME_M3.get(), this::setChanged);
    }

    public Holders.Buffer buffer() {
        return buffer;
    }

    public GasMix gas() {
        return buffer.gas();
    }

    public boolean open() {
        BlockState s = getBlockState();
        return !s.hasProperty(GasTankBlock.OPEN) || s.getValue(GasTankBlock.OPEN);
    }

    @Override
    public boolean connectsGas(Direction side) {
        return true;
    }

    @Nullable
    @Override
    public GasHolder gasHolder(Direction side) {
        return open() ? buffer : null;
    }

    public void appendInfo(List<Component> lines) {
        lines.add(Component.translatable(open() ? "info.rebirth.tank.valve_open" : "info.rebirth.tank.valve_closed")
                .withStyle(open() ? ChatFormatting.GREEN : ChatFormatting.RED));
        lines.add(Component.translatable("info.rebirth.tank.gas",
                String.format(Locale.ROOT, "%.1f", buffer.pressureKPa()), String.format(Locale.ROOT, "%.1f", buffer.volume()),
                String.format(Locale.ROOT, "%.1f", gas().total())));
        lines.add(Component.literal(GasPipeBlock.composition(gas())).withStyle(ChatFormatting.DARK_AQUA));
        lines.add(Component.translatable("info.rebirth.tank.hint"));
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("gas", gas().save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        gas().clear();
        gas().addAll(GasMix.load(tag.getCompound("gas")));
    }
}
