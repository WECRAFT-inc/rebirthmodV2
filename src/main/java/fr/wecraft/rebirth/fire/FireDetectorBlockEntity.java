package fr.wecraft.rebirth.fire;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Détecteur incendie : voit les foyers de sa pièce dans un rayon de 10 blocs, sonne, donne un signal redstone, prévient le Meridian
 * (qui déclenche l'alarme de la section et l'alerte de la passerelle). */
public class FireDetectorBlockEntity extends BlockEntity {
    public static final int RANGE = 10;
    private int t;

    public FireDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FIRE_DETECTOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FireDetectorBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || ++be.t % 20 != 0) return;
        Compartment room = ShipFires.roomOf(sl, pos, state.getValue(FireDeviceBlock.FACING));
        boolean fire = !ShipFires.near(sl, pos, RANGE, room).isEmpty() || (be.t % 60 == 0 ? ShipFires.vanillaFireNear(sl, pos, 6) : state.getValue(FireDeviceBlock.ACTIVE) && ShipFires.vanillaFireNear(sl, pos, 6));
        long now = sl.getGameTime();
        if (fire && room != null) ShipFires.detected(room, now);
        if (fire != state.getValue(FireDeviceBlock.ACTIVE)) {
            sl.setBlock(pos, state.setValue(FireDeviceBlock.ACTIVE, fire), Block.UPDATE_ALL);
            sl.updateNeighborsAt(pos, state.getBlock());
        }
        if (fire && be.t % 40 == 0) sl.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.6f, 1.9f);
    }
}
