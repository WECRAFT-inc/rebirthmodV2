package fr.wecraft.rebirth.pa;

import java.util.Locale;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Haut-parleur (SPK-XXXX) ou micro (MIC-XXXX), identifié pour le Meridian. */
public class PaDeviceBlockEntity extends BlockEntity {
    private String id = "";

    public PaDeviceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PA_DEVICE.get(), pos, state);
    }

    public boolean isSpeaker() {
        return getBlockState().getBlock() instanceof PaDeviceBlock b && b.isSpeaker();
    }

    public String id() {
        return id;
    }

    public void ensureId(Level level) {
        if (id.isEmpty()) {
            id = String.format(Locale.ROOT, isSpeaker() ? "SPK-%04X" : "MIC-%04X", level.random.nextInt(0x10000));
            setChanged();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PaDeviceBlockEntity be) {
        if (level.getGameTime() % 100 != (pos.asLong() & 63)) return;
        be.ensureId(level);
        PublicAddress.report(level, be);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("paId", id);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        id = tag.getString("paId");
    }
}
