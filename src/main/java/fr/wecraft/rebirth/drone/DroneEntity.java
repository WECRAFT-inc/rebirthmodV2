package fr.wecraft.rebirth.drone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModEntities;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Drone à quatre rotors. Le même appareil sert aux livraisons du Store (il suit alors un trajet imposé et disparaît une
 * fois sa course finie) et au pilotage par un joueur : batterie, caméra à code, une case d'inventaire.
 */
public class DroneEntity extends Entity {
    /** Autonomie en vol (ticks) et portée de la télécommande (blocs). */
    public static final int FLIGHT = 12 * 60 * 20, RANGE = 96;
    private static final EntityDataAccessor<Float> BATTERY = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> CARGO = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> CODE = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.STRING);

    /** Drones pilotables chargés, par code de caméra. */
    private static final Map<String, DroneEntity> BY_CODE = new ConcurrentHashMap<>();

    @Nullable UUID pilot;
    float fwd, strafe, lift;
    private int health = 3;
    /** Trajet de livraison : points à suivre ; {@code drop} : index où le colis est pris ou laissé. */
    private List<Vec3> route;
    private int leg, drop, wait;
    private boolean taking;
    /** Client : régime et angle des rotors, inclinaison. */
    public float rotor, prevRotor, power, bank, prevBank, nose, prevNose;
    private int lerp; private double lx, ly, lz; private float lyaw, lpitch;

    public DroneEntity(EntityType<? extends DroneEntity> t, Level l) { super(t, l); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(BATTERY, 1f); b.define(CARGO, ItemStack.EMPTY); b.define(FLYING, false); b.define(CODE, ""); }

    public float battery() { return entityData.get(BATTERY); }
    public void battery(float v) { entityData.set(BATTERY, Math.max(0, Math.min(1, v))); }
    public ItemStack cargo() { return entityData.get(CARGO); }
    public void cargo(ItemStack s) { entityData.set(CARGO, s); }
    public boolean flying() { return entityData.get(FLYING); }
    public String code() { return entityData.get(CODE); }
    public void code(String c) { entityData.set(CODE, c); }
    public boolean courier() { return route != null; }

    /** Drone chargé dont la caméra répond à ce code. */
    @Nullable
    public static DroneEntity byCode(String code) {
        DroneEntity d = BY_CODE.get(code);
        return d == null || d.isRemoved() || d.battery() <= 0 ? null : d;
    }

    public static int count() { return BY_CODE.size(); }

    /** Lance un drone de livraison visible sur ce trajet ; {@code taking} : il emporte l'objet au point {@code drop}, sinon il l'y dépose. */
    public static void courier(ServerLevel l, List<Vec3> route, int drop, ItemStack item, boolean taking) {
        if (route.size() < 2) return;
        DroneEntity d = new DroneEntity(ModEntities.DRONE.get(), l);
        d.route = new ArrayList<>(route); d.drop = drop; d.taking = taking; d.noPhysics = true;
        d.setPos(route.get(0));
        if (!taking) d.cargo(item.copy()); else d.pending = item.copy();
        d.entityData.set(FLYING, true);
        Vec3 dir = route.get(1).subtract(route.get(0));
        d.setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        l.addFreshEntity(d);
    }
    private ItemStack pending = ItemStack.EMPTY;

    /* ============================================================ vie */

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) { clientTick(); return; }
        if (route != null) { courierTick(); return; }
        if (!code().isEmpty()) BY_CODE.put(code(), this);
        ServerPlayer p = pilot == null ? null : level().getServer().getPlayerList().getPlayer(pilot);
        if (pilot != null && (p == null || !p.isAlive() || p.level() != level() || battery() <= 0 || p.distanceToSqr(this) > RANGE * RANGE)) {
            DronePilots.stop(p, battery() <= 0 ? "Batterie du drone vide." : "Signal du drone perdu.");
            pilot = null; p = null;
        }
        Vec3 want = Vec3.ZERO;
        if (p != null) {
            double yaw = Math.toRadians(getYRot());
            Vec3 f = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), r = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
            want = f.scale(fwd * 0.42).add(r.scale(strafe * -0.34)).add(0, lift * 0.28, 0);
            entityData.set(FLYING, true);
        } else if (!onGround()) want = new Vec3(0, battery() > 0 ? -0.10 : -0.45, 0);   // sans pilote : il se pose
        else entityData.set(FLYING, false);
        setDeltaMovement(getDeltaMovement().scale(0.84).add(want.scale(0.16)));
        if (getDeltaMovement().lengthSqr() > 1e-6) move(MoverType.SELF, getDeltaMovement());
        if (flying()) battery(battery() - 1f / FLIGHT);
        else if (tickCount % 20 == 0 && battery() < 1 && fr.wecraft.rebirth.parcel.Parcels.nearPoint(level(), position(), 4)) battery(battery() + 1f / 90);   // recharge au point relais : 90 s
        if (flying() && tickCount % 4 == 0) level().playSound(null, getX(), getY(), getZ(), SoundEvents.BEE_LOOP, getSoundSource(), 0.28f, 1.7f + (float) getDeltaMovement().length() * 0.4f);
        if (getY() < level().getMinBuildHeight() - 32) discard();
    }

    private void courierTick() {
        if (leg >= route.size() - 1 || tickCount > 20 * 60) { discard(); return; }
        if (wait > 0) {
            setDeltaMovement(Vec3.ZERO);
            if (--wait == 12) {
                if (taking) cargo(pending); else cargo(ItemStack.EMPTY);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, getSoundSource(), 0.8f, 1.1f);
            }
            if (wait == 0) leg++;
            return;
        }
        Vec3 to = route.get(leg + 1), d = to.subtract(position());
        boolean last = leg + 1 == drop;
        double len = d.length(), v = Math.min(last ? Math.max(0.06, Math.min(0.42, len * 0.12)) : 0.42, len);
        if (len < 0.08) { if (last) { wait = 26; } else leg++; return; }
        Vec3 step = d.scale(v / len);
        setDeltaMovement(step);
        setPos(position().add(step));
        if (d.horizontalDistanceSqr() > 0.05) {
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - getYRot()) * 0.18f);
        }
        if (tickCount % 4 == 0) level().playSound(null, getX(), getY(), getZ(), SoundEvents.BEE_LOOP, getSoundSource(), 0.3f, 1.8f);
    }

    private void clientTick() {
        if (lerp > 0) {
            double k = 1.0 / lerp;
            setPos(getX() + (lx - getX()) * k, getY() + (ly - getY()) * k, getZ() + (lz - getZ()) * k);
            setYRot(getYRot() + (float) (net.minecraft.util.Mth.wrapDegrees(lyaw - getYRot()) * k));
            setXRot(getXRot() + (float) ((lpitch - getXRot()) * k));
            lerp--;
        }
        prevRotor = rotor; prevBank = bank; prevNose = nose;
        power += ((flying() ? 1 : 0) - power) * 0.12f;
        rotor += power * 47;
        double vx = getX() - xo, vz = getZ() - zo, yaw = Math.toRadians(getYRot());
        float f = (float) (-Math.sin(yaw) * vx + Math.cos(yaw) * vz), s = (float) (Math.cos(yaw) * vx + Math.sin(yaw) * vz);
        nose += (Math.max(-22, Math.min(22, f * 55)) - nose) * 0.25f;
        bank += (Math.max(-22, Math.min(22, s * 55)) - bank) * 0.25f;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) { lx = x; ly = y; lz = z; lyaw = yaw; lpitch = pitch; lerp = Math.max(1, Math.min(3, steps)); }
    @Override public double lerpTargetX() { return lerp > 0 ? lx : getX(); }
    @Override public double lerpTargetY() { return lerp > 0 ? ly : getY(); }
    @Override public double lerpTargetZ() { return lerp > 0 ? lz : getZ(); }
    @Override public float lerpTargetXRot() { return lerp > 0 ? lpitch : getXRot(); }
    @Override public float lerpTargetYRot() { return lerp > 0 ? lyaw : getYRot(); }

    /** Vue du pilote, côté client : regard immédiat du joueur plutôt que l'orientation reçue du serveur. */
    public static java.util.function.Function<DroneEntity, float[]> localView = d -> null;
    @Override public float getViewYRot(float pt) { float[] v = localView.apply(this); return v == null ? super.getViewYRot(pt) : v[0]; }
    @Override public float getViewXRot(float pt) { float[] v = localView.apply(this); return v == null ? super.getViewXRot(pt) : v[1]; }

    /* ============================================================ manipulation */

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override protected MovementEmission getMovementEmission() { return MovementEmission.NONE; }
    @Override public boolean isNoGravity() { return true; }

    @Override
    public InteractionResult interact(Player pl, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND || !(pl instanceof ServerPlayer p) || courier()) return InteractionResult.PASS;
        ItemStack h = p.getItemInHand(hand);
        if (h.is(ModItems.DRONE_REMOTE.get())) { DroneRemoteItem.link(h, this); say(p, "Télécommande liée au drone " + code() + "."); return InteractionResult.CONSUME; }
        if (h.isEmpty() && p.isShiftKeyDown()) {   // ramasser l'appareil
            if (!cargo().isEmpty()) spawnAtLocation(cargo());
            p.setItemInHand(hand, DroneItem.of(this));
            leave();
            return InteractionResult.CONSUME;
        }
        if (h.isEmpty()) {
            if (cargo().isEmpty()) { say(p, "Drone " + code() + " · batterie " + Math.round(battery() * 100) + " % · soute vide"); return InteractionResult.CONSUME; }
            p.setItemInHand(hand, cargo());
            cargo(ItemStack.EMPTY);
        } else if (cargo().isEmpty()) {
            cargo(h.copy());
            p.setItemInHand(hand, ItemStack.EMPTY);
            say(p, "Chargé : " + cargo().getCount() + " × " + cargo().getHoverName().getString());
        } else say(p, "Le drone transporte déjà quelque chose.");
        level().playSound(null, blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, getSoundSource(), 0.8f, 1.2f);
        return InteractionResult.CONSUME;
    }

    private static void say(ServerPlayer p, String s) { p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.AQUA), true); }

    /** Pilote : lâcher la charge, ou saisir l'objet posé dessous. */
    void grab() {
        if (!cargo().isEmpty()) { spawnAtLocation(cargo(), 0f); cargo(ItemStack.EMPTY); }
        else {
            ItemEntity best = null;
            for (ItemEntity e : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1.5, 2, 1.5))) if (best == null || e.distanceToSqr(this) < best.distanceToSqr(this)) best = e;
            if (best == null) return;
            cargo(best.getItem().copy());
            best.discard();
        }
        level().playSound(null, blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, getSoundSource(), 0.8f, 0.9f);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isRemoved() || courier() || isInvulnerableTo(src)) return false;
        level().playSound(null, blockPosition(), SoundEvents.METAL_HIT, getSoundSource(), 1f, 1.3f);
        health -= Math.max(1, Math.round(amount / 4));
        if (health > 0) return true;
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 12, 0.2, 0.1, 0.2, 0.02);
        if (!cargo().isEmpty()) spawnAtLocation(cargo());
        spawnAtLocation(DroneItem.of(this));
        leave();
        return true;
    }

    private void leave() {
        if (pilot != null && level().getServer() != null) DronePilots.stop(level().getServer().getPlayerList().getPlayer(pilot), "Drone hors service.");
        cargo(ItemStack.EMPTY);
        discard();
    }

    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel(); if (!level().isClientSide) BY_CODE.remove(code(), this); }

    @Override public boolean shouldBeSaved() { return route == null && super.shouldBeSaved(); }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        battery(t.getFloat("battery")); code(t.getString("code"));
        cargo(t.contains("cargo") ? ItemStack.parseOptional(registryAccess(), t.getCompound("cargo")) : ItemStack.EMPTY);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putFloat("battery", battery()); t.putString("code", code());
        if (!cargo().isEmpty()) t.put("cargo", cargo().save(registryAccess()));
    }

    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
}
