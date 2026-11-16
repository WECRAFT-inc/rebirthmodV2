package fr.wecraft.rebirth.screen;

import java.util.Locale;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Ordinateur de bord (version sans Refurbished Furniture) : point d'ancrage des relais, avec sa clé de recopie. */
public class MeridianComputerBlockEntity extends BlockEntity {
    private String key = "";

    public MeridianComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MERIDIAN_COMPUTER.get(), pos, state);
    }

    /** Clé secrète de recopie (les écrans en recopie suivent la console ouverte avec cette clé). */
    public String key() {
        if (key.isEmpty() && level != null) {
            key = String.format(Locale.ROOT, "C%08x%04x", level.random.nextInt(), level.random.nextInt(0x10000));
            setChanged();
        }
        return key;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("mirrorKey", key);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        key = tag.getString("mirrorKey");
    }
}
