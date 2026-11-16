package fr.wecraft.rebirth.door.reader;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lien d'un lecteur de carte vers le contrôleur de sa porte. */
public class CardReaderBlockEntity extends BlockEntity {
    @Nullable private BlockPos door;

    public CardReaderBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.CARD_READER.get(), pos, state); }

    /** Distance (en blocs) entre le lecteur et la boîte de la porte. */
    private static double dist(BlockPos p, AABB b) {
        Vec3 c = Vec3.atCenterOf(p);
        double dx = Math.max(0, Math.max(b.minX - c.x, c.x - b.maxX)), dy = Math.max(0, Math.max(b.minY - c.y, c.y - b.maxY)), dz = Math.max(0, Math.max(b.minZ - c.z, c.z - b.maxZ));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Se lie à la porte la plus proche (moins de 2 blocs), ou à rien. */
    @Nullable
    public PressureDoorBlockEntity bind(ServerLevel level, boolean managed) {
        PressureDoorBlockEntity best = null;
        double bd = 2.5;   // centre du lecteur → bord de la porte : « moins de 2 blocs » entre blocs
        for (PressureDoorBlockEntity d : Doors.controllersIn(level, new AABB(worldPosition).inflate(16))) {
            double k = dist(worldPosition, d.box());
            if (k < bd) { bd = k; best = d; }
        }
        if (best != null) {
            door = best.getBlockPos();
            best.addReader(worldPosition, managed);
            setChanged();
        }
        return best;
    }

    public void unbind(ServerLevel level) {
        PressureDoorBlockEntity d = door(level);
        if (d != null) d.removeReader(worldPosition);
    }

    @Nullable
    public PressureDoorBlockEntity door(ServerLevel level) {
        if (door == null || !level.isLoaded(door)) return null;
        return level.getBlockEntity(door) instanceof PressureDoorBlockEntity d && d.isController() ? d : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.saveAdditional(tag, r);
        if (door != null) tag.put("door", NbtUtils.writeBlockPos(door));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.loadAdditional(tag, r);
        door = NbtUtils.readBlockPos(tag, "door").orElse(null);
    }
}
