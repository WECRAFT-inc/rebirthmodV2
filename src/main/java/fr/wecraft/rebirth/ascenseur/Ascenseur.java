package fr.wecraft.rebirth.ascenseur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gravitycore.mixin.FlottementAccessor;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModEntities;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cabine d'ascenseur : un plancher solide de trois blocs qui va d'une borne de palier à l'autre. Sa hauteur est une fonction de l'heure,
 * la même des deux côtés : rien à envoyer pendant le trajet, et ceux qui sont dedans montent avec elle sans à-coup, libres de marcher.
 */
public class Ascenseur extends Entity {
    private static final EntityDataAccessor<Float> DE = SynchedEntityData.defineId(Ascenseur.class, EntityDataSerializers.FLOAT), VERS = SynchedEntityData.defineId(Ascenseur.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DEPART = SynchedEntityData.defineId(Ascenseur.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DUREE = SynchedEntityData.defineId(Ascenseur.class, EntityDataSerializers.INT);
    public static final float COTE = 2.9f, SOL = 0.26f; public static final double PORTEE = 4.2;
    /** Hauteur gagnée à ce tick, pour porter les passagers. */
    public double pas; private int attente;
    private final List<Double> file = new ArrayList<>();

    public Ascenseur(EntityType<?> t, Level l) { super(t, l); noPhysics = true; setNoGravity(true); }
    public static Ascenseur poser(ServerLevel l, Vec3 p, float yaw) { Ascenseur a = new Ascenseur(ModEntities.ASCENSEUR.get(), l); a.setPos(p); a.setYRot(yaw); a.entityData.set(DE, (float) p.y); a.entityData.set(VERS, (float) p.y); l.addFreshEntity(a); return a; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(DE, 0f); b.define(VERS, 0f); b.define(DEPART, 0L); b.define(DUREE, 0); }
    public boolean roule() { return entityData.get(DUREE) > 0 && level().getGameTime() < entityData.get(DEPART) + entityData.get(DUREE); }
    public float vers() { return entityData.get(VERS); }
    private double hauteur(long t) {
        int d = entityData.get(DUREE); if (d <= 0) return entityData.get(VERS); double k = Mth.clamp((t - entityData.get(DEPART)) / (double) d, 0, 1), a = Math.min(0.5, 24.0 / d), v = 1 / (1 - a);   // départ et arrivée doux, vitesse constante entre les deux
        double f = k < a ? v * k * k / (2 * a) : k > 1 - a ? 1 - v * (1 - k) * (1 - k) / (2 * a) : v * (k - a / 2); return entityData.get(DE) + (entityData.get(VERS) - entityData.get(DE)) * f;
    }

    @Override
    public void tick() {
        xo = xOld = getX(); yo = yOld = getY(); zo = zOld = getZ(); yRotO = getYRot();
        double y = hauteur(level().getGameTime()), dy = y - getY(); pas = Math.abs(dy) > 3 ? 0 : dy; if (dy != 0) setPos(getX(), y, getZ());
        if (level() instanceof ServerLevel l) serveur(l);
        for (Entity e : dedans()) if (!(e instanceof Player)) porter(e);
        else if (e instanceof ServerPlayer p) { ((FlottementAccessor) p.connection).rebirth$vol(0); p.resetFallDistance(); }
    }
    /** Ce qui se tient dans la cabine, du plancher au toit. */
    public List<Entity> dedans() { AABB b = getBoundingBox(); return level().getEntities(this, new AABB(b.minX, b.minY - Math.max(0, pas) - 0.1, b.minZ, b.maxX, b.minY + 2.7, b.maxZ), e -> !(e instanceof Ascenseur) && !e.isPassenger() && !e.isSpectator() && e.getBoundingBox().getCenter().x > b.minX && e.getBoundingBox().getCenter().x < b.maxX && e.getBoundingBox().getCenter().z > b.minZ && e.getBoundingBox().getCenter().z < b.maxZ); }
    /** Repose ce passager sur le plancher s'il y était, ou s'il s'y enfonce. */
    public void porter(Entity e) {
        double top = getY() + SOL, d = e.getY() - top; if (pas == 0 && d >= 0 || d > Math.max(0, -pas) + 0.02 && !(e.getDeltaMovement().y <= 0 && d < Math.max(0, -pas) + 0.12)) return;
        if (e.getDeltaMovement().y > 0.1) return; e.setPos(e.getX(), top, e.getZ()); e.setOnGround(true); e.resetFallDistance(); Vec3 v = e.getDeltaMovement(); if (v.y < 0) e.setDeltaMovement(v.x, 0, v.z);
    }

    private void serveur(ServerLevel l) {
        long t = l.getGameTime(); int d = entityData.get(DUREE);
        if (d > 0) {
            if (t % 12 == 0) l.playSound(null, getX(), getY() + 1, getZ(), SoundEvents.MINECART_INSIDE_UNDERWATER, SoundSource.BLOCKS, 0.16f, 1.5f);
            if (t < entityData.get(DEPART) + d) return;
            entityData.set(DUREE, 0); entityData.set(DE, entityData.get(VERS)); attente = 50; l.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 1.4f); BorneBlock.prevenir(l, this, true); return;
        }
        if (attente > 0) { attente--; return; }
        if (!file.isEmpty()) { double y = file.remove(0); if (Math.abs(y - getY()) > 0.05) partir(l, y, null); }
    }

    /** Un palier : hauteur de son sol, nom, borne. */
    public record Palier(double y, String nom, BlockPos borne) {}
    /** Paliers desservis : les bornes à portée de la gaine, du bas vers le haut ; deux bornes au même sol n'en font qu'un. */
    public List<Palier> paliers() {
        List<Palier> r = new ArrayList<>();
        for (BorneBlockEntity b : BorneBlockEntity.chargees(level())) { BlockPos p = b.getBlockPos(); if (Math.abs(p.getX() + .5 - getX()) > PORTEE || Math.abs(p.getZ() + .5 - getZ()) > PORTEE) continue; double y = b.sol(); if (r.stream().noneMatch(q -> Math.abs(q.y - y) < 0.6)) r.add(new Palier(y, b.nom(), p)); }
        r.sort(Comparator.comparingDouble(Palier::y)); return r;
    }
    public static String nom(List<Palier> l, int i) { String n = l.get(i).nom; return n.isEmpty() ? i == 0 ? "Niveau bas" : "Niveau " + i : n; }

    /** Demande un palier ; occupée, la cabine le garde pour la suite. */
    public void demander(ServerLevel l, double y, @Nullable ServerPlayer qui) {
        if (Math.abs(y - entityData.get(VERS)) < 0.05) { if (!roule()) BorneBlock.prevenir(l, this, true); return; }
        if (roule() || attente > 0 && qui != null && !dedans().contains(qui)) { if (file.stream().noneMatch(q -> Math.abs(q - y) < 0.05)) file.add(y); dire(qui, "Cabine en route, elle viendra ensuite.", ChatFormatting.AQUA); return; }
        attente = 0; partir(l, y, qui);
    }
    private void partir(ServerLevel l, double y, @Nullable ServerPlayer qui) {
        List<Palier> ps = paliers(); BlockPos b = ps.isEmpty() ? blockPosition() : ps.get(0).borne; if (!PowerGrid.get(l.getServer()).powered(l, b)) { dire(qui, "Pas de courant : l'ascenseur reste où il est.", ChatFormatting.RED); return; }
        BlockPos gene = obstacle(l, Math.min(y, getY()), Math.max(y, getY())); if (gene != null) { dire(qui, "La gaine est bouchée en " + gene.toShortString() + ".", ChatFormatting.RED); return; }
        BorneBlock.prevenir(l, this, false); double dist = Math.abs(y - getY());
        entityData.set(DE, (float) getY()); entityData.set(VERS, (float) y); entityData.set(DEPART, l.getGameTime()); entityData.set(DUREE, (int) Math.max(16, 24 + dist / 0.32)); l.playSound(null, getX(), getY() + 1, getZ(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 1.3f);
    }
    /** Premier bloc solide sur le passage de la cabine, du plancher au toit. */
    @Nullable private BlockPos obstacle(ServerLevel l, double y0, double y1) {
        AABB v = new AABB(getX() - 1.4, y0 + 0.3, getZ() - 1.4, getX() + 1.4, y1 + 2.95, getZ() + 1.4);
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(v.minX), Mth.floor(v.minY), Mth.floor(v.minZ), Mth.floor(v.maxX - 1e-3), Mth.floor(v.maxY - 1e-3), Mth.floor(v.maxZ - 1e-3))) { BlockState s = l.getBlockState(p); if (s.isAir()) continue; for (AABB b : s.getCollisionShape(l, p).toAabbs()) if (b.move(p).intersects(v)) return p.immutable(); }
        return null;
    }
    private static void dire(@Nullable ServerPlayer p, String s, ChatFormatting c) { if (p != null) p.displayClientMessage(Component.literal(s).withStyle(c), true); }

    /** Cabine la plus proche de cette borne. */
    @Nullable public static Ascenseur pres(Level l, BlockPos p) { List<Ascenseur> q = l.getEntitiesOfClass(Ascenseur.class, new AABB(p).inflate(PORTEE - 0.5, 400, PORTEE - 0.5)); return q.stream().min(Comparator.comparingDouble(a -> Math.abs(a.getY() - p.getY()))).orElse(null); }

    @Override public InteractionResult interact(Player p, InteractionHand h) {
        if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (p instanceof ServerPlayer s) ouvrir(s); return InteractionResult.sidedSuccess(level().isClientSide);
    }
    public void ouvrir(ServerPlayer s) {
        List<Palier> l = paliers(); if (l.size() < 2) { dire(s, "Posez une borne de palier à chaque étage, à " + (int) PORTEE + " blocs au plus de la cabine.", ChatFormatting.GOLD); return; }
        StringBuilder b = new StringBuilder(); for (int i = 0; i < l.size(); i++) b.append(i > 0 ? "\n" : "").append(l.get(i).y).append('\t').append(nom(l, i)); PacketDistributor.sendToPlayer(s, new AscenseurPayloads.Etages(getId(), (float) getY(), b.toString()));
    }
    @Override public boolean hurt(DamageSource d, float n) {
        if (level().isClientSide || isRemoved() || !(d.getEntity() instanceof Player p)) return false;
        if (!p.isShiftKeyDown()) { if (p instanceof ServerPlayer s) dire(s, "Accroupi + coup : démonter la cabine.", ChatFormatting.GRAY); return false; }
        if (roule()) return false; if (!p.isCreative()) spawnAtLocation(new ItemStack(ModItems.CABINE_ASCENSEUR.get())); playSound(SoundEvents.NETHERITE_BLOCK_BREAK, 1, 1); BorneBlock.prevenir((ServerLevel) level(), this, false); discard(); return true;
    }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) {}
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().expandTowards(0, 3.2, 0).inflate(0.3); }
    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int n) { setPos(x, getY(), z); setYRot(yr); }
    @Override public ItemStack getPickResult() { return new ItemStack(ModItems.CABINE_ASCENSEUR.get()); }
    @Override protected void readAdditionalSaveData(CompoundTag t) { float y = t.contains("vers") ? t.getFloat("vers") : (float) getY(); entityData.set(DE, y); entityData.set(VERS, y); entityData.set(DUREE, 0); }
    @Override protected void addAdditionalSaveData(CompoundTag t) { t.putFloat("vers", entityData.get(VERS)); }
}
