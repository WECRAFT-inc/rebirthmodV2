package fr.wecraft.rebirth.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Foyer d'incendie du vaisseau (feu électrique ou chimique) : brûle sur n'importe quel sol, ne s'éteint pas à la main.
 * Il faut l'étouffer (plus d'oxygène), le noyer à l'azote ou utiliser un extincteur.
 */
public class ShipFireBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public ShipFireBlock(Properties p) { super(p); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos npos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel sl) {
            ShipFires.track(sl, pos);
            sl.scheduleTick(pos, this, 20 + sl.getRandom().nextInt(10));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) ShipFires.untrack(level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        if (ShipFires.burn(level, pos, rnd)) level.scheduleTick(pos, this, 20 + rnd.nextInt(10));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        if (!level.isClientSide && !e.fireImmune()) {
            e.igniteForSeconds(5f);
            e.hurt(level.damageSources().inFire(), 1.5f);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.2, z = pos.getZ() + 0.5;
        if (rnd.nextInt(24) == 0)
            level.playLocalSound(x, y, z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1f + rnd.nextFloat(), rnd.nextFloat() * 0.7f + 0.3f, false);
        for (int i = 0; i < 2; i++)
            level.addParticle(ParticleTypes.LARGE_SMOKE, x + (rnd.nextDouble() - 0.5) * 0.8, y + 0.6 + rnd.nextDouble() * 0.5, z + (rnd.nextDouble() - 0.5) * 0.8, 0, 0.03, 0);
        if (rnd.nextInt(3) == 0)
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + (rnd.nextDouble() - 0.5) * 0.6, y + 0.8, z + (rnd.nextDouble() - 0.5) * 0.6, 0, 0.05, 0);
        if (rnd.nextInt(2) == 0)
            level.addParticle(ParticleTypes.FLAME, x + (rnd.nextDouble() - 0.5) * 0.9, y + rnd.nextDouble() * 0.6, z + (rnd.nextDouble() - 0.5) * 0.9, 0, 0.02, 0);
    }
}
