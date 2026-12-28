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
        Direction f = state.getValue(ThermiteChargeBlock.FACING);
        double x = pos.getX() + 0.5 + f.getStepX() * 0.15, y = pos.getY() + 0.5 + f.getStepY() * 0.15, z = pos.getZ() + 0.5 + f.getStepZ() * 0.15;
        float heat = Math.min(1f, be.t / 60f);
        // cœur blanc aveuglant, gerbes d'étincelles, coulures de métal fondu, fumée épaisse qui monte
        sl.sendParticles(ParticleTypes.END_ROD, x, y, z, 1 + (int) (heat * 2), 0.06, 0.06, 0.06, 0.01);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 3 + (int) (heat * 6), 0.08, 0.08, 0.08, 0.35 + heat * 0.3);
        if (be.t % 2 == 0) sl.sendParticles(ParticleTypes.FLAME, x, y, z, 2, 0.1, 0.1, 0.1, 0.02);
        if (be.t % 3 == 0) sl.sendParticles(ParticleTypes.FALLING_LAVA, x, y - 0.1, z, 1, 0.12, 0.05, 0.12, 0);
        if (be.t % 4 == 0) sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.2, z, 1, 0.05, 0.05, 0.05, 0.01);
        if (be.t % 7 == 0) sl.sendParticles(ParticleTypes.LAVA, x, y, z, 1, 0.05, 0.05, 0.05, 0);
        if (be.t % 12 == 0) sl.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.6f, 0.7f + sl.random.nextFloat() * 0.3f);
        if (be.t % 20 == 5) sl.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.5f, 0.6f);
        if (be.t % 9 == 0) sl.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.9f, 1.2f);
        if (be.t == 1) {
            sl.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.4f, 0.6f);
            sl.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1f, 0.8f);
        }
        if (be.t < BURN) { be.setChanged(); return; }
        BlockPos target = pos.relative(f.getOpposite());
        sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        // percée : éclair, souffle, pluie d'étincelles et de métal, nuage de fumée
        sl.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
        sl.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 3, 0.3, 0.3, 0.3, 0);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 80, 0.3, 0.3, 0.3, 0.9);
        sl.sendParticles(ParticleTypes.LAVA, x, y, z, 25, 0.3, 0.3, 0.3, 0.2);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 40, 0.6, 0.6, 0.6, 0.04);
        sl.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y, z, 6, 0.3, 0.3, 0.3, 0.02);
        sl.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, 1.3f);
        sl.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0f, 0.6f);
        sl.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.2f, 0.5f);
        burn(sl, target);
        fr.wecraft.rebirth.fire.Incendies.thermite(sl, pos);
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
