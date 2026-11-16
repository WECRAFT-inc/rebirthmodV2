package fr.wecraft.rebirth.blockentity;

import java.util.Locale;

import fr.wecraft.rebirth.nav.MeridianNav;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.SableCompat;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Liaison com : balise sans alimentation. Posée sur une navette, elle permet de suivre sa position sur la
 * carte stellaire du Meridian (y compris dans une dimension planétaire).
 */
public class ComLinkBlockEntity extends BlockEntity {
    private String id = "";
    private String name = "";

    public ComLinkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMLINK.get(), pos, state);
    }

    public String id() {
        return id;
    }

    public String name() {
        return name.isEmpty() ? id : name;
    }

    public void setName(String n) {
        name = n;
        setChanged();
    }

    public void ensureId(Level level) {
        if (id.isEmpty()) {
            id = String.format(Locale.ROOT, "COM-%04X", level.random.nextInt(0x10000));
            setChanged();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ComLinkBlockEntity be) {
        if (!(level instanceof ServerLevel) || level.getGameTime() % 20 != (pos.asLong() & 15)) return;
        be.ensureId(level);
        Vec3 local = Vec3.atCenterOf(pos);
        Vec3 world = SableCompat.projectOut(level, local);
        String renamed = Navigation.takeRename(be.id);
        if (renamed != null) { be.name = renamed; be.setChanged(); }
        Navigation.updateComLink(be.id, be.name(), level, world, SableCompat.onSubLevel(level, local));
        MeridianNav.markDirty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("comId", id);
        tag.putString("comName", name);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        id = tag.getString("comId");
        name = tag.getString("comName");
    }
}
