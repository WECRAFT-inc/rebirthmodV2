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
    /** Trajet de livraison : points à suivre, client à rejoindre, chemin parcouru (pour le retour), portes ouvertes en passant. */
    private List<Vec3> route;
    private final List<Vec3> trail = new ArrayList<>();
    private int leg, wait, replans, held;
    private boolean taking, back;
    @Nullable private UUID client;
    @Nullable private Runnable done;
    private final Map<net.minecraft.core.BlockPos, Integer> opened = new java.util.HashMap<>();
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

    /**
     * Lance un drone de livraison. Il suit {@code go}, rejoint {@code who} là où il se trouve à ce moment (null : il s'arrête au
     * dernier point), prend ({@code taking}) ou laisse l'objet, puis rentre par le même chemin. {@code done} : à la remise.
     */
    public static DroneEntity courier(ServerLevel l, List<Vec3> go, ItemStack item, boolean taking, @Nullable ServerPlayer who, @Nullable Runnable done) {
        DroneEntity d = new DroneEntity(ModEntities.DRONE.get(), l);
        d.route = new ArrayList<>(go); d.taking = taking; d.noPhysics = true; d.client = who == null ? null : who.getUUID(); d.done = done;
        d.setPos(go.get(0)); d.trail.add(go.get(0));
        if (!taking) d.cargo(item.copy()); else d.pending = item.copy();
        d.entityData.set(FLYING, true);
        Vec3 dir = go.size() > 1 ? go.get(1).subtract(go.get(0)) : new Vec3(0, 0, 1);
        d.setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        l.addFreshEntity(d);
        return d;
    }
    private ItemStack pending = ItemStack.EMPTY;

    /** Vitesse de croisière des livraisons (blocs par tick). */
    public static final double CRUISE = 0.42;

    /** Points de vol au-dessus d'un chemin à pied : à hauteur de tête, lignes droites fusionnées, virages arrondis. */
    public static List<Vec3> above(List<net.minecraft.core.BlockPos> path) {
        List<Vec3> p = new ArrayList<>();
        for (net.minecraft.core.BlockPos b : path) {
            Vec3 v = Vec3.atBottomCenterOf(b).add(0, 1.45, 0);
            p.add(v);
        }
        return smooth(p);
    }

    /** Lignes droites fusionnées, virages arrondis. */
    public static List<Vec3> smooth(List<Vec3> raw) {
        List<Vec3> p = new ArrayList<>(), out = new ArrayList<>();
        for (Vec3 v : raw) {
            int n = p.size();
            if (n > 1 && p.get(n - 1).subtract(p.get(n - 2)).normalize().distanceToSqr(v.subtract(p.get(n - 1)).normalize()) < 1e-4) p.set(n - 1, v); else p.add(v);
        }
        for (int i = 0; i < p.size(); i++) {
            Vec3 c = p.get(i);
            if (i == 0 || i == p.size() - 1) { out.add(c); continue; }
            Vec3 a = p.get(i - 1).subtract(c), b = p.get(i + 1).subtract(c);
            out.add(c.add(a.normalize().scale(Math.min(0.45, a.length() / 2)))); out.add(c.add(b.normalize().scale(Math.min(0.45, b.length() / 2))));
        }
        return out;
    }

    /**
     * Fin d'un trajet, celle que quelqu'un peut voir : au plus {@code max} blocs, et seulement là où le monde vit (ailleurs, un
     * drone resterait figé dans un tronçon endormi).
     */
    public static List<Vec3> seen(ServerLevel l, List<Vec3> way, double max) {
        int i = way.size() - 1; double n = 0;
        while (i > 0 && n < max && l.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(way.get(i - 1)))) { n += way.get(i).distanceTo(way.get(i - 1)); i--; }
        if (i == 0) return way;
        List<Vec3> out = new ArrayList<>(way.subList(i, way.size()));
        if (n > max) {   // le dernier tronçon est coupé à la bonne longueur
            Vec3 a = out.get(0), b = out.get(1), d = b.subtract(a); double k = Math.min(1, (n - max) / Math.max(1e-6, d.length())); out.set(0, a.add(d.scale(k)));
        }
        return out;
    }

    /** Chemin d'approche sans point relais : le bout le plus éloigné de l'air libre autour de {@code to} (26 blocs), et le vol jusqu'à lui. */
    public static List<Vec3> around(ServerLevel l, Vec3 to) {
        net.minecraft.core.BlockPos s = net.minecraft.core.BlockPos.containing(to), best = s;
        Map<net.minecraft.core.BlockPos, net.minecraft.core.BlockPos> from = new java.util.HashMap<>(); Map<net.minecraft.core.BlockPos, Integer> far = new java.util.HashMap<>();
        java.util.ArrayDeque<net.minecraft.core.BlockPos> q = new java.util.ArrayDeque<>(); q.add(s); from.put(s, s); far.put(s, 0);
        while (!q.isEmpty() && from.size() < 9000) {
            net.minecraft.core.BlockPos c = q.poll(); int n = far.get(c);
            if (score(s, c, n) > score(s, best, far.get(best))) best = c;
            if (n >= 26) continue;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                net.minecraft.core.BlockPos b = c.relative(d);
                if (from.containsKey(b) || Math.abs(b.getY() - s.getY()) > 6 || !l.isLoaded(b)) continue;
                var st = l.getBlockState(b);
                if (!st.getCollisionShape(l, b).isEmpty() || !st.getFluidState().isEmpty()) continue;
                from.put(b, c); far.put(b, n + 1); q.add(b);
            }
        }
        List<Vec3> raw = new ArrayList<>();
        for (net.minecraft.core.BlockPos c = best; ; c = from.get(c)) { raw.add(Vec3.atCenterOf(c)); if (c.equals(from.get(c))) break; }
        if (raw.size() < 4) return List.of();
        raw.set(raw.size() - 1, to);
        return smooth(raw);
    }
    private static double score(net.minecraft.core.BlockPos s, net.minecraft.core.BlockPos c, int n) { return n + 0.6 * Math.max(0, c.getY() - s.getY()) + 0.35 * Math.sqrt(s.distSqr(c)); }

    public static double length(List<Vec3> r) { double n = 0; for (int i = 1; i < r.size(); i++) n += r.get(i).distanceTo(r.get(i - 1)); return n; }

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
        if (tickCount > 20 * 60 * 8 || leg < route.size() - 1 && !((ServerLevel) level()).isPositionEntityTicking(net.minecraft.core.BlockPos.containing(route.get(leg + 1)))) { leaveRoute(); return; }
        closeBehind(false);
        if (wait > 0) {
            setDeltaMovement(Vec3.ZERO);
            if (--wait == 12) {
                if (taking) cargo(pending); else cargo(ItemStack.EMPTY);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, getSoundSource(), 0.8f, 1.1f);
                if (done != null) { done.run(); done = null; }
            }
            if (wait == 0) { back = true; java.util.Collections.reverse(trail); route = new ArrayList<>(trail); leg = 0; }
            return;
        }
        if (leg >= route.size() - 1) {
            if (back) { leaveRoute(); return; }
            Vec3 more = meet();
            if (more != null) { route.add(more); return; }
            wait = 26;
            return;
        }
        Vec3 to = route.get(leg + 1), d = to.subtract(position());
        double len = d.length();
        if (len < 0.06) { if (!back) trail.add(to); leg++; return; }
        if (doorAhead(d.normalize())) { setDeltaMovement(Vec3.ZERO); hum(); return; }
        boolean last = leg + 1 == route.size() - 1;
        double v = Math.min(last ? Math.max(0.06, Math.min(CRUISE, len * 0.12)) : CRUISE, len);
        Vec3 step = d.scale(v / len);
        setDeltaMovement(step);
        setPos(position().add(step));
        if (d.horizontalDistanceSqr() > 0.01) {
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - getYRot()) * 0.22f);
        }
        hum();
    }

    private void hum() { if (tickCount % 4 == 0) level().playSound(null, getX(), getY(), getZ(), SoundEvents.BEE_LOOP, getSoundSource(), 0.3f, 1.8f); }

    /** Le client a bougé pendant le vol : on le rejoint, en vue directe ou en reprenant les couloirs. Null : on est devant lui. */
    @Nullable
    private Vec3 meet() {
        ServerPlayer p = client == null || level().getServer() == null ? null : level().getServer().getPlayerList().getPlayer(client);
        if (p == null || p.level() != level() || !p.isAlive() || replans > 10) return null;
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize(), at = p.getEyePosition().add(look.scale(1.4)).add(0, -0.35, 0);
        double d = at.distanceTo(position());
        if (d < 1.1 || p.getEyePosition().distanceTo(position()) < 1.9) return null;
        replans++;
        if (d < 9 && p.hasLineOfSight(this)) return at;
        List<Vec3> r = above(fr.wecraft.rebirth.chip.ChipGps.fly((ServerLevel) level(), net.minecraft.core.BlockPos.containing(getX(), getY() - 1.2, getZ()), p.blockPosition()));
        if (r.size() < 2) return null;
        route.addAll(r.subList(0, r.size() - 1));
        return r.get(r.size() - 1);
    }

    /** Porte fermée devant : publique, on l'ouvre et on attend ; réservée, on passe au travers. Vrai : patienter. */
    private boolean doorAhead(Vec3 dir) {
        for (double k = 0.4; k <= 2.4; k += 0.5) {
            net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(position().add(dir.scale(k)));
            var st = level().getBlockState(b);
            if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock door) {
                if (!st.getValue(net.minecraft.world.level.block.DoorBlock.OPEN) && st.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)) { door.setOpen(this, level(), st, b, true); opened.put(b, tickCount); }
                continue;
            }
            if (!(st.getBlock() instanceof fr.wecraft.rebirth.door.PressureDoorBlock) || !(level().getBlockEntity(b) instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity be)) continue;
            var c = be.controller();
            if (c == null || c.isOpen() && c.progress(1) > 0.55f || !c.isOpen() && !fr.wecraft.rebirth.door.Doors.everyone(c)) continue;
            if (!c.isOpen()) { if (!c.setOpen(true)) continue; opened.put(c.getBlockPos(), tickCount); }
            if (k > 1.5 || ++held > 120) return false;   // encore loin, ou porte trop lente : on continue
            return true;
        }
        held = 0;
        return false;
    }

    /** Referme derrière lui les portes qu'il a ouvertes, sauf si quelqu'un s'y trouve. */
    private void closeBehind(boolean all) {
        if (opened.isEmpty()) return;
        opened.entrySet().removeIf(e -> {
            var st = level().getBlockState(e.getKey());
            if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock door) {
                if (!all && (tickCount - e.getValue() < 20 || Vec3.atCenterOf(e.getKey()).distanceTo(position()) < 2.6)) return false;
                door.setOpen(this, level(), st, e.getKey(), false);
                return true;
            }
            if (!(level().getBlockEntity(e.getKey()) instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity c)) return true;
            var box = c.box();
            if (!all && (tickCount - e.getValue() < 30 || box.inflate(1.6).contains(position()) || !level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box.inflate(1.2)).isEmpty())) return tickCount - e.getValue() > 400;
            if (c.isOpen()) c.setOpen(false);
            return true;
        });
    }

    private void leaveRoute() {
        if (done != null) { done.run(); done = null; }
        closeBehind(true);
        discard();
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

    /** Un drone de livraison ne survit pas à un redémarrage : son colis, lui, est gardé par le Store. */
    @Override public boolean shouldBeSaved() { return route == null && super.shouldBeSaved(); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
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
