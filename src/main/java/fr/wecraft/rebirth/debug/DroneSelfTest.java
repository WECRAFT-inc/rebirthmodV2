package fr.wecraft.rebirth.debug;

import java.util.List;

import fr.wecraft.rebirth.chip.ChipGps;
import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.drone.DroneEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Livraison par drone dans un couloir coudé : porte publique ouverte puis refermée, porte verrouillée traversée, retour au départ. */
final class DroneSelfTest {
    private DroneSelfTest() {}

    static String run(ServerLevel l) {
        BlockPos o = new BlockPos(2300, 120, 2000);
        var wall = Blocks.IRON_BLOCK.defaultBlockState();
        for (int x = -2; x <= 22; x++) for (int z = -2; z <= 12; z++) for (int y = -1; y <= 4; y++) l.setBlock(o.offset(x, y, z), wall, 2);
        for (int x = 0; x <= 20; x++) for (int z = 0; z < 3; z++) for (int y = 0; y < 3; y++) l.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        for (int z = 3; z <= 10; z++) for (int x = 18; x <= 20; x++) for (int y = 0; y < 3; y++) l.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        PressureDoorBlockEntity free = Doors.placeForTest(l, o.offset(6, 0, 0), 3, 3, Direction.EAST, Direction.SOUTH, Direction.UP);
        PressureDoorBlockEntity shut = Doors.placeForTest(l, o.offset(13, 0, 0), 3, 3, Direction.EAST, Direction.SOUTH, Direction.UP);
        shut.setLocked(true);
        BlockPos from = o.offset(1, 0, 1), to = o.offset(19, 0, 9);
        List<BlockPos> path = ChipGps.fly(l, from, to);
        if (path.size() < 20) return "trajet introuvable (" + path.size() + ")";
        List<Vec3> way = DroneEntity.above(path);
        boolean[] done = {false};
        DroneEntity d = DroneEntity.courier(l, way, new ItemStack(Items.BREAD), false, null, () -> done[0] = true);
        boolean opened = false, forced = false;
        int t = 0;
        for (; t < 1200 && !d.isRemoved(); t++) {
            d.tickCount++;
            d.tick();
            for (PressureDoorBlockEntity p : new PressureDoorBlockEntity[]{free, shut}) PressureDoorBlockEntity.serverTick(l, p.getBlockPos(), l.getBlockState(p.getBlockPos()), p);
            opened |= free.isOpen(); forced |= shut.isOpen();
            BlockPos b = BlockPos.containing(d.position());
            var st = l.getBlockState(b);
            if (st.is(Blocks.IRON_BLOCK)) return "le drone traverse un mur en " + b.subtract(o).toShortString();
        }
        String err = !d.isRemoved() ? "jamais rentré, à " + d.position().subtract(Vec3.atLowerCornerOf(o)) : !done[0] ? "colis non remis" : !opened ? "porte publique restée fermée" : forced ? "porte verrouillée ouverte"
                : free.isOpen() ? "porte publique laissée ouverte" : d.position().distanceTo(way.get(0)) > 0.5 ? "pas rentré au départ" : null;
        for (int x = -2; x <= 22; x++) for (int z = -2; z <= 12; z++) for (int y = -1; y <= 4; y++) l.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        return err;
    }
}
