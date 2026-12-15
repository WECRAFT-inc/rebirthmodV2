package fr.wecraft.rebirth.security;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Combustion de la charge : 240 ticks, puis la cible derrière elle perd sa serrure. */
public class ThermiteChargeBlockEntity extends BlockEntity {
    public static final int BURN = 240;
    private int t;

    public ThermiteChargeBlockEntity(BlockPos pos, BlockState state) { super(fr.wecraft.rebirth.registry.ModBlockEntities.THERMITE.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, ThermiteChargeBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.t++;
        if (be.t % 10 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.3);
            sl.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.5f, 0.8f);
        }
        if (be.t == 1) sl.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.2f, 0.6f);
        if (be.t < BURN) { be.setChanged(); return; }
        Direction f = state.getValue(ThermiteChargeBlock.FACING);
        BlockPos target = pos.relative(f.getOpposite());
        sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        sl.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8f, 1.6f);
        sl.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.2);
        burn(sl, target);
    }

    /** Effet sur la cible : serrure détruite. */
    static void burn(ServerLevel sl, BlockPos target) {
        BlockEntity be = sl.getBlockEntity(target);
        if (be instanceof PressureDoorBlockEntity d && d.controller() != null) d.controller().breach();
        else if (be instanceof SafeBlockEntity s) { s.lock().burnt = true; s.changed(); }
        else if (be instanceof SecurityReaderBlockEntity || be instanceof fr.wecraft.rebirth.door.reader.CardReaderBlockEntity) sl.destroyBlock(target, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) { super.saveAdditional(tag, r); tag.putInt("t", t); }
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) { super.loadAdditional(tag, r); t = tag.getInt("t"); }
}
