package fr.wecraft.rebirth.glow;

import fr.wecraft.rebirth.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Bâton lumineux lancé : il rebondit un peu puis se pose, et éclaire (bloc de lumière invisible qui le suit,
 * immergé s'il est dans l'eau) pendant 5 minutes, avec une lueur colorée.
 */
public class GlowstickEntity extends ThrowableItemProjectile {
    public static final int LIFE = 6000;
    private static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(GlowstickEntity.class, EntityDataSerializers.BOOLEAN);
    private int age;
    private BlockPos lit;
    private int bounces;

    public GlowstickEntity(EntityType<? extends GlowstickEntity> t, Level level) { super(t, level); }

    public GlowstickEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.GLOWSTICK.get(), owner, level);
        setItem(stack);
    }

    @Override protected Item getDefaultItem() { return fr.wecraft.rebirth.registry.ModItems.GLOWSTICKS.get(0).get(); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LANDED, false);
    }

    public boolean landed() { return entityData.get(LANDED); }

    public int color() { return getItem().getItem() instanceof GlowstickItem g ? g.color : 0x7CFF6B; }

    @Override
    public void tick() {
        if (landed()) {
            // posé : il ne bouge plus (mais suit un éventuel effondrement du sol)
            setDeltaMovement(Vec3.ZERO);
            baseTick();
            if (!level().getBlockState(blockPosition().below()).isSolid() && level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition()).isEmpty()) entityData.set(LANDED, false);
        } else super.tick();
        age++;
        if (level() instanceof ServerLevel sl) {
            if (age > LIFE) { unlight(); discard(); return; }
            relight();
            if (age % 10 == 0) {
                int c = color();
                float fadeOut = age > LIFE - 600 ? (LIFE - age) / 600f : 1f;
                sl.sendParticles(new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f), 0.6f * fadeOut + 0.2f),
                        getX(), getY() + 0.1, getZ(), 1, 0.1, 0.05, 0.1, 0);
            }
        }
    }

    /** Lumière qui baisse sur la dernière demi-minute. */
    private int lightLevel() { return age > LIFE - 600 ? Math.max(4, 13 * (LIFE - age) / 600) : 13; }

    private void relight() {
        BlockPos p = blockPosition();
        if (p.equals(lit) && age % 40 != 0) return;
        BlockState here = level().getBlockState(p);
        boolean water = here.getFluidState().is(Fluids.WATER) && here.getFluidState().isSource();
        if (!here.isAir() && !here.is(Blocks.LIGHT) && !(water && here.is(Blocks.WATER))) { unlight(); return; }
        if (!p.equals(lit)) unlight();
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lightLevel()).setValue(BlockStateProperties.WATERLOGGED, water);
        if (!here.equals(light)) level().setBlock(p, light, 3);
        lit = p;
    }

    private void unlight() {
        if (lit == null) return;
        BlockState s = level().getBlockState(lit);
        if (s.is(Blocks.LIGHT)) level().setBlock(lit, s.getValue(BlockStateProperties.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        lit = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) unlight();
        super.remove(reason);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        Vec3 v = getDeltaMovement();
        if (bounces < 2 && v.lengthSqr() > 0.08) {
            bounces++;
            var n = hit.getDirection().getNormal();
            Vec3 nn = new Vec3(n.getX(), n.getY(), n.getZ());
            Vec3 r = v.subtract(nn.scale(2 * v.dot(nn))).scale(0.35);
            setDeltaMovement(r);
            setPos(hit.getLocation().add(nn.scale(0.05)));
            playSound(net.minecraft.sounds.SoundEvents.BAMBOO_HIT, 0.4f, 1.6f);
            return;
        }
        setPos(hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.06)));
        setDeltaMovement(Vec3.ZERO);
        entityData.set(LANDED, true);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        setDeltaMovement(getDeltaMovement().scale(-0.2));
    }

    @Override
    protected double getDefaultGravity() { return isInWater() ? 0.01 : 0.04; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("glowAge", age); t.putBoolean("landed", landed());
        if (lit != null) t.putLong("lit", lit.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        age = t.getInt("glowAge"); entityData.set(LANDED, t.getBoolean("landed"));
        if (t.contains("lit")) lit = BlockPos.of(t.getLong("lit"));
    }
}
