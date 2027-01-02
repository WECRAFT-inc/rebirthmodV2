package fr.wecraft.rebirth.monde;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModEntities;
import fr.wecraft.rebirth.suit.Suit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Une forme de vie d'un monde. Un seul type d'entité pour toutes les espèces : la fiche (data/rebirth/mondes.json) donne la
 * taille, l'allure et la conduite ; le corps vient d'un maillage du kit (giant/bete_&lt;id&gt;.rbm), animé au rendu.
 */
public class Bete extends PathfinderMob {
    private static final EntityDataAccessor<String> ESPECE = SynchedEntityData.defineId(Bete.class, EntityDataSerializers.STRING);
    /** 0 tranquille, 1 inquiète, 2 en chasse, 3 couchée. */
    private static final EntityDataAccessor<Integer> HUMEUR = SynchedEntityData.defineId(Bete.class, EntityDataSerializers.INT);
    static final Map<UUID, Long> ALARMES = new HashMap<>();
    private Mondes.Espece espece;
    private int etat, repos = 40, colere, frappe, vie = -1, assaut, attente = 60;
    /** Petit apprivoisé : son maître, et le numéro de leur pacte (un rappel au sifflet périme l'ancien corps). */
    @Nullable private UUID maitre; private int pacte;
    @Nullable private Vec3 but;
    @Nullable private UUID cible;
    /** Allure lissée et phase des membres, côté client. */
    public float allure, allureO, phase, phaseO, battement, battementO;

    public Bete(EntityType<? extends Bete> t, Level l) { super(t, l); xpReward = 2; setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 4f); }

    public static AttributeSupplier.Builder attributs() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ATTACK_DAMAGE, 4); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ESPECE, "marcheur_sourd"); b.define(HUMEUR, 0); }
    public Mondes.Espece espece() { if (espece == null) espece = Mondes.ESPECES.getOrDefault(entityData.get(ESPECE), Mondes.ESPECES.values().iterator().next()); return espece; }
    public int humeur() { return entityData.get(HUMEUR); }
    private void humeur(int h) { if (entityData.get(HUMEUR) != h) entityData.set(HUMEUR, h); }

    public void espece(String id) {
        if (!Mondes.ESPECES.containsKey(id)) return;
        entityData.set(ESPECE, id); espece = null; appliquer(); setHealth(getMaxHealth());
    }
    private void appliquer() {
        Mondes.Espece e = espece();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(e.vie);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Math.min(0.42, e.vitesse));
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(e.taille > 1.4 ? 0.9 : 0);
        setNoGravity(e.vole() || e.conduite.equals("sable"));
        refreshDimensions();
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> k) { super.onSyncedDataUpdated(k); if (ESPECE.equals(k)) { espece = null; if (level().isClientSide) refreshDimensions(); } }

    @Override
    public EntityDimensions getDefaultDimensions(Pose p) {
        Mondes.Espece e = espece(); float w, h;
        switch (e.corps) {
            case "cloporte" -> { w = 0.95f; h = 0.55f; } case "raie" -> { w = 1.3f; h = 0.4f; } case "tortue" -> { w = 1.25f; h = 1.25f; } case "coureur" -> { w = 0.7f; h = 1.45f; } case "meduse" -> { w = 0.95f; h = 1.4f; }
            case "echassier" -> { w = 0.75f; h = 2.4f; } case "poisson" -> { w = 0.8f; h = 0.6f; } case "traqueur" -> { w = 0.95f; h = 1.3f; } case "brouteur" -> { w = 1.4f; h = 1.5f; } case "globule" -> { w = 0.9f; h = 0.95f; } case "petit" -> { w = 0.85f; h = 0.9f; } default -> { w = 0.8f; h = 0.6f; }
        }
        return EntityDimensions.scalable(w * e.taille, h * e.taille).withEyeHeight(h * e.taille * 0.8f);
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putString("espece", entityData.get(ESPECE)); t.putInt("vie", vie); if (maitre != null) { t.putUUID("maitre", maitre); t.putInt("pacte", pacte); } }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); if (Mondes.ESPECES.containsKey(t.getString("espece"))) { entityData.set(ESPECE, t.getString("espece")); espece = null; } vie = t.contains("vie") ? t.getInt("vie") : -1; if (t.hasUUID("maitre")) { maitre = t.getUUID("maitre"); pacte = t.getInt("pacte"); } float h = getHealth(); appliquer(); setHealth(Math.min(h, getMaxHealth())); }
    @Override public net.minecraft.network.chat.Component getName() { return hasCustomName() ? getCustomName() : net.minecraft.network.chat.Component.translatable("espece.rebirth." + espece().id); }
    @Override public boolean removeWhenFarAway(double d) { return !hasCustomName() && maitre == null; }
    @Nullable public UUID maitre() { return maitre; }
    public int pacte() { return pacte; }
    void lier(UUID m, int n) { maitre = m; pacte = n; setPersistenceRequired(); }
    @Override public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType t) { return !espece().nage() && !espece().corps.equals("raie") && !espece().id.equals("crabe_diamant") && !espece().id.equals("poulpe_de_poche") && super.canDrownInFluidType(t); }
    @Override protected boolean isAffectedByFluids() { return !espece().nage() && !espece().vole(); }
    @Override public boolean isPushable() { return espece().taille < 1.6f; }
    @Override public boolean isInvulnerableTo(DamageSource s) { return super.isInvulnerableTo(s) || s.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || s.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING) || s.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) && (espece().id.equals("salamandre_de_croute") || espece().id.equals("tortue_de_scorie") || espece().id.equals("heliote")) || maitre != null && !(s.getEntity() instanceof Player) && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY); }

    /* ==================================================== cerveau */

    @Nullable private LivingEntity proie() { if (cible == null || !(level() instanceof ServerLevel l)) return null; return l.getEntity(cible) instanceof LivingEntity e && e.isAlive() && e.distanceToSqr(this) < 2500 && !(e instanceof Player p && (p.isCreative() || p.isSpectator())) ? e : null; }
    private void chasser(@Nullable LivingEntity e, int temps) { if (e == null) return; cible = e.getUUID(); colere = temps; etat = 2; }
    private void oublier() { cible = null; colere = 0; etat = 0; but = null; repos = 40; humeur(0); }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel l = (ServerLevel) level(); Mondes.Espece e = espece(); String c = e.conduite; long t = l.getGameTime();
        if (vie > 0 && --vie == 0) { l.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 12, 0.3, 0.3, 0.3, 0.02); discard(); return; }
        if (frappe > 0) frappe--;
        if (colere > 0 && --colere == 0) oublier();
        if (maitre != null) { suivre(l, e); return; }
        if (c.equals("meute")) { meute(l, e); return; }
        if (e.id.equals("sauteur_de_maree") && t % 120 == 0 && onGround()) jumpFromGround();   // ils sautent tous au même moment
        if (tickCount % 10 == 0) regarder(l, e, c);
        LivingEntity proie = proie();
        if (cible != null && proie == null) oublier();
        if (proie != null) {
            humeur(2);
            aller(proie.position().add(0, e.vole() ? proie.getBbHeight() * 0.6 : 0, 0), e.vitesse * (c.equals("troupeau") ? 2.6f : 1.35f));
            getLookControl().setLookAt(proie, 30, 30);
            double r = getBbWidth() * 0.5 + 1.1;
            if (frappe == 0 && distanceToSqr(proie) < (r + proie.getBbWidth()) * (r + proie.getBbWidth()) && Math.abs(getY() - proie.getY()) < 2 + getBbHeight()) frapper(proie, c);
            return;
        }
        if (etat == 1) { if (but == null || --repos <= 0 || position().distanceToSqr(but) < 4) { etat = 0; but = null; repos = 60; humeur(0); } else aller(but, e.vitesse * 1.5f); return; }
        // allées et venues
        if (but == null) {
            if (!e.vole() && !e.nage()) getNavigation().stop();
            if (--repos > 0) { if (e.vole()) setDeltaMovement(getDeltaMovement().scale(0.94).add(0, Math.sin((tickCount + getId() * 7) * 0.06) * 0.0016, 0)); return; }
            but = promenade(l, e, c); repos = c.equals("volant") || c.equals("nageur") ? 1 : 80 + random.nextInt(160);
            if (but != null) etatTemps = 260;
        } else { if (position().distanceToSqr(but) < 2.5 + getBbWidth() || --etatTemps <= 0) but = null; else aller(but, e.vitesse * (e.vole() ? 1 : 0.8f)); }
    }
    private int etatTemps, salue;

    /** La meute : elle tourne, elle attend qu'on lui tourne le dos, elle frappe et se retire. Le jour, la hauteur et la fleur de guet la tiennent. */
    private void meute(ServerLevel l, Mondes.Espece e) {
        LivingEntity v = proie();
        if (v == null && tickCount % 20 == 0) { Player p = l.getNearestPlayer(getX(), getY(), getZ(), 48, q -> !(q instanceof Player x && LoisNeuves.proieInterdite(x))); if (p != null) { chasser(p, 2400); v = p; } }
        if (!Mondes.nuit(l) || v == null) {   // le jour la dissout
            humeur(0); if (but == null || --etatTemps <= 0) { double a = random.nextDouble() * 6.28; int x = Mth.floor(getX() + Math.cos(a) * 24), z = Mth.floor(getZ() + Math.sin(a) * 24); but = new Vec3(x, sol(x, z), z); etatTemps = 100; } aller(but, e.vitesse);
            if (!Mondes.nuit(l) && tickCount % 20 == 0 && (l.getNearestPlayer(this, 20) == null || random.nextInt(12) == 0)) { l.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 24, 0.6, 0.6, 0.6, 0.03); discard(); } return;
        }
        if (tickCount % 10 == 0) tenu = LoisNeuves.gardee(l, v.blockPosition()) || LoisNeuves.perche(v) || Colonie.dans(l, v.blockPosition()) || v instanceof ServerPlayer s && fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).at(s.blockPosition().above()) != null;
        double d = distanceTo(v); getLookControl().setLookAt(v, 40, 40); humeur(2);
        if (assaut > 0 && !tenu) {   // assaut
            assaut--; aller(v.position(), e.vitesse * 1.5f); double r = getBbWidth() * 0.5 + 1.4;
            if (frappe == 0 && d < r + v.getBbWidth() && Math.abs(getY() - v.getY()) < 2.4) { frapper(v, "meute"); assaut = 0; attente = 70 + random.nextInt(70); }
            return;
        }
        if (assaut < 0) { assaut++; Vec3 f = position().subtract(v.position()).multiply(1, 0, 1).normalize().scale(12).add(position()); aller(new Vec3(f.x, sol(Mth.floor(f.x), Mth.floor(f.z)), f.z), e.vitesse * 1.3f); return; }
        double ray = tenu ? 13 : 8.5, a = getId() * 2.4 + tickCount * 0.013 * (getId() % 2 == 0 ? 1 : -1); int x = Mth.floor(v.getX() + Math.cos(a) * ray), z = Mth.floor(v.getZ() + Math.sin(a) * ray); aller(new Vec3(x + 0.5, sol(x, z), z + 0.5), d > 20 ? e.vitesse * 1.4f : e.vitesse * 0.75f);
        if (tenu) { attente = Math.max(attente, 50); return; }
        if (--attente <= 0 && d < 18) {
            boolean dos = v.getLookAngle().dot(position().subtract(v.position()).normalize()) < 0.35, seul = l.getEntitiesOfClass(Player.class, v.getBoundingBox().inflate(8), q -> !LoisNeuves.proieInterdite(q)).size() < 3, libre = l.getEntitiesOfClass(Bete.class, v.getBoundingBox().inflate(20), q -> q != this && q.assaut > 0).isEmpty();
            if (v.isSprinting() || libre && (dos || random.nextInt(4) == 0)) { assaut = 70; playSound(SoundEvents.RAVAGER_ROAR, 1.2f, 1.3f); } attente = seul ? 40 : 110;
        }
    }
    private boolean tenu;

    /** Un petit posé à terre suit son maître, et le rejoint d'un bond s'il s'éloigne. */
    private void suivre(ServerLevel l, Mondes.Espece e) {
        Player m = l.getPlayerByUUID(maitre);
        if (tickCount % 40 == 0) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(maitre); if (p != null && Compagnon.pacte(p) != pacte) { discard(); return; } }
        if (m == null) { getNavigation().stop(); if (e.vole()) setDeltaMovement(getDeltaMovement().scale(0.9)); return; }
        double d = distanceTo(m); getLookControl().setLookAt(m, 20, 20);
        if (d > 26 && m.onGround()) { teleportTo(m.getX() + random.nextGaussian(), m.getY() + (e.vole() ? 1.2 : 0.1), m.getZ() + random.nextGaussian()); return; }
        if (d > 5) aller(m.position().add(0, e.vole() ? 1.4 : 0, 0), e.vitesse * (d > 12 ? 1.8f : 1.1f));
        else if (e.vole()) setDeltaMovement(getDeltaMovement().scale(0.92).add(0, Math.sin(tickCount * 0.1) * 0.003, 0));
        else if (random.nextInt(140) == 0 && onGround()) jumpFromGround();
        humeur(m.isShiftKeyDown() && d < 5 ? 3 : 0);
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player p, net.minecraft.world.InteractionHand h) {
        if (!espece().petit || h != net.minecraft.world.InteractionHand.MAIN_HAND) return super.mobInteract(p, h);
        if (p instanceof ServerPlayer s) Compagnon.toucher(s, this);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Ce que la bête remarque : c'est là que chaque espèce a son caractère. */
    private void regarder(ServerLevel l, Mondes.Espece e, String c) {
        Player p = l.getNearestPlayer(this, 26); boolean vu = p != null && !p.isCreative() && !p.isSpectator(); double d = p == null ? 99 : distanceTo(p);
        switch (c) {
            case "craintif" -> { if (p != null && d < (p.isShiftKeyDown() ? 4.5 : 10) && !p.isSpectator()) fuir(p.position()); }
            case "chasseur_nuit" -> {
                int lum = l.getMaxLocalRawBrightness(blockPosition(), 15);
                Bete dyn = l.getEntitiesOfClass(Bete.class, getBoundingBox().inflate(6), q -> q.espece().id.equals("scarabee_dynamo")).stream().findFirst().orElse(null);
                if (dyn != null) { oublier(); fuir(dyn.position()); }
                else if (lum > 7) { oublier(); BlockPos s = blockPosition(); fuir(p != null ? p.position() : Vec3.atCenterOf(s)); }
                else if (vu && d < 22 && !Suit.lampOn(p) && l.getMaxLocalRawBrightness(p.blockPosition(), 15) < 6) chasser(p, 200);
            }
            case "ecouteur" -> { if (vu && d < 24 && p.isSprinting() && l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(4), q -> q.espece().id.equals("salamandre_de_croute")).isEmpty()) chasser(p, 120); }
            case "petit", "petit_vol" -> {   // curieux : il vient si l'on tend ce qu'il aime, sans gestes brusques
                boolean tend = vu && Compagnon.aime(e, p.getMainHandItem()) || p != null && p.isCreative() && Compagnon.aime(e, p.getMainHandItem());
                if (tend && d < 14 && !p.isSprinting()) { but = p.position().add(0, e.vole() ? 1.1 : 0, 0); etat = 0; etatTemps = 60; getLookControl().setLookAt(p, 30, 30); humeur(d < 4 ? 4 : 0); }
                else { if (humeur() == 4) humeur(0); if (vu && d < (p.isShiftKeyDown() ? 2.5 : 6)) fuir(p.position()); }
            }
            case "hostile", "gardien" -> { if (vu && cible == null) chasser(p, 200); }
            case "ruche" -> { if (vu && Lois.famille(p) && p.getUUID().equals(cible)) oublier(); }
            case "sable" -> { if (vu && d < 20 && Mondes.x(l.getBlockState(p.blockPosition())).equals("fluide")) chasser(p, 60); else if (cible != null) oublier(); }
            case "nageur" -> { if (vu && p.isInWater() && (e.id.equals("lanterne_des_fonds") && d < 5 || e.id.equals("anguille_tcherenkov") && d < 22 && Lois.etat(p).j > 0.25)) chasser(p, 80); }
            case "etincelle" -> { if (vu && d < 2.2 && frappe == 0) frapper(p, c); }
            case "volant" -> { if (e.id.equals("faucheur_de_nuages") && vu && d < 16 && random.nextInt(14) == 0) chasser(p, 70); }
            default -> {}
        }
        if (e.id.equals("bal_masque") && !Mondes.cycle("minuit").actif(l.getGameTime()) && Mondes.loi(l).equals("minuit")) { l.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1, getZ(), 90, 0.4, 0.9, 0.4, 0.02); discard(); return; }   // la cendre retombe
        switch (e.id) {
            case "phasme_geant" -> { for (Bete q : l.getEntitiesOfClass(Bete.class, getBoundingBox().inflate(9), q -> q.espece().conduite.equals("troupeau"))) { q.oublier(); q.fuir(position()); } }
            case "grand_cerf" -> {   // il vient voir les nouveaux, les regarde, puis s'incline
                if (p != null && !p.isSpectator() && d < 24 && salue < 200) { getLookControl().setLookAt(p, 20, 20); if (d > 6) { but = p.position().add(position().subtract(p.position()).normalize().scale(4.5)); etatTemps = 40; } else { but = null; repos = 40; getNavigation().stop(); if (++salue > 6) { humeur(salue < 14 ? 3 : 0); if (salue >= 14) salue = 200; } return; } }
            }
            case "veilleur" -> {   // la nuit, la bande marche avec ceux qui voyagent, sans jamais les gêner
                Player v = l.getNearestPlayer(getX(), getY(), getZ(), 40, q -> !q.isSpectator()); if (v != null && Mondes.nuit(l)) { double a = getId() * 2.4 + tickCount * 0.0012, r = 5.5 + getId() % 3; double q = distanceToSqr(v); if (q > (r + 3) * (r + 3) || q < 9) { but = v.position().add(Math.cos(a) * r, 0, Math.sin(a) * r); etat = 0; etatTemps = 60; repos = 0; } else { but = null; repos = 20; getLookControl().setLookAt(v, 20, 20); } }
            }
            case "porte_jardin" -> {   // les plantes de son dos soignent ceux qui dorment à ses pieds
                for (Player v : l.getEntitiesOfClass(Player.class, getBoundingBox().inflate(6), q -> !q.isSpectator())) { if (!v.hasEffect(MobEffects.REGENERATION)) v.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 90, 0, true, false, true)); l.sendParticles(ParticleTypes.GLOW, v.getX(), v.getY() + 1, v.getZ(), 2, 0.4, 0.6, 0.4, 0); }
            }
            case "crabe_diamant" -> { BlockPos o = Mondes.proche(l, blockPosition(), 9, "oxygene"); if (o != null && distanceToSqr(Vec3.atCenterOf(o)) > 5 && random.nextInt(3) == 0) { but = Vec3.atBottomCenterOf(o.above()); etatTemps = 120; } }
            default -> {}
        }
        if (e.id.equals("danseuse") || e.id.equals("bal_masque")) { var k = Mondes.cycle("minuit"); if (k.actif(l.getGameTime())) { Bete o = l.getEntitiesOfClass(Bete.class, getBoundingBox().inflate(24), q -> q != this && q.espece() == espece()).stream().findFirst().orElse(null); if (o != null) { double a = tickCount * 0.05 + getId(); but = o.position().add(Math.cos(a) * 3, 0, Math.sin(a) * 3); etatTemps = 60; } } }
        if (e.id.equals("lievre_de_sel") && (Mondes.nuit(l) || Mondes.avantNuit(l) < 1200)) { but = null; repos = 20; getNavigation().stop(); humeur(3); }
        else if (e.id.equals("faucheur_de_nuages") && Mondes.loi(l).equals("terminateur") && (Mondes.cycle("terminateur").actif(l.getGameTime()) || Mondes.cycle("terminateur").avant(l.getGameTime()) < 400)) { oublier(); but = new Vec3(getX(), sol(getBlockX(), getBlockZ()) + 0.4, getZ()); etatTemps = 40; humeur(3); }
        else if (humeur() == 3) humeur(0);
    }
    private void fuir(Vec3 de) {
        Vec3 v = position().subtract(de).multiply(1, 0, 1); if (v.lengthSqr() < 1e-4) v = new Vec3(1, 0, 0);
        double a = Math.atan2(v.z, v.x) + (random.nextDouble() - 0.5) * 0.9; int x = Mth.floor(getX() + Math.cos(a) * 15), z = Mth.floor(getZ() + Math.sin(a) * 15);
        but = new Vec3(x + 0.5, espece().vole() ? getY() + 2 : sol(x, z), z + 0.5); etat = 1; repos = 70; humeur(1);
    }
    /** Où poser la patte : le sol de la planète, sous les arbres et non dessus ; pour qui vole, la cime. */
    private int sol(int x, int z) { return espece().vole() && !espece().conduite.equals("flotteur") ? level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) : terre(level(), x, z, getY()); }
    /** Le sol le plus proche de cette hauteur : le terrain, ses îles ou son toit ; ailleurs, la carte des hauteurs. */
    static int terre(Level l, int x, int z, double y) {
        var p = fr.wecraft.rebirth.monde.terrain.Planete.de(l); if (p == null) return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int a = p.sol(x, z, false), b = p.sol(x, z, true); return Math.abs(b - y) < Math.abs(a - y) ? b : a;
    }

    @Nullable
    private Vec3 promenade(ServerLevel l, Mondes.Espece e, String c) {
        double a = random.nextDouble() * Math.PI * 2, r = c.equals("flotteur") ? 4 + random.nextInt(8) : e.vole() || e.nage() ? 10 + random.nextInt(26) : 5 + random.nextInt(12);
        if (c.equals("troupeau")) { Bete chef = l.getEntitiesOfClass(Bete.class, getBoundingBox().inflate(30), q -> q.espece() == e).stream().min(java.util.Comparator.comparingInt(Bete::getId)).orElse(this); if (chef != this && chef.distanceTo(this) > 9) return chef.position().add(random.nextGaussian() * 4, 0, random.nextGaussian() * 4); }
        int x = Mth.floor(getX() + Math.cos(a) * r), z = Mth.floor(getZ() + Math.sin(a) * r);
        if (!l.hasChunk(x >> 4, z >> 4)) return null;
        int y = sol(x, z);
        if (e.id.equals("raie_des_neiges") && Mondes.proche(l, new BlockPos(x, y, z), 4, "poche") != null) return null;
        if (e.id.equals("voilier_d_acide") && random.nextInt(8) > 0) { String s = Mondes.x(l.getBlockState(new BlockPos(x, l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z))); if (s.equals("tapis") || !l.getFluidState(new BlockPos(x, l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z)).isEmpty()) return null; }
        if (e.vole()) { int bas = c.equals("flotteur") || e.corps.equals("guepe") || e.petit ? 2 : 7, haut = c.equals("flotteur") ? 7 : e.corps.equals("guepe") || e.petit ? 5 : 22; boolean dessous = getY() < y - 6; return new Vec3(x, dessous ? getY() + random.nextInt(5) - 2 : y + bas + random.nextInt(haut - bas), z); }
        if (e.nage()) { Mondes.Monde m = Mondes.de(l); int mer = m == null ? l.getSeaLevel() : m.mer, f = l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z); return mer - f < 3 ? null : new Vec3(x, f + 1 + random.nextInt(Math.max(1, mer - f - 2)), z); }
        if (c.equals("sable")) { BlockPos s = new BlockPos(x, l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 2, z); return Mondes.x(l.getBlockState(s)).equals("fluide") ? Vec3.atCenterOf(s) : null; }
        BlockState b = l.getBlockState(new BlockPos(x, y - 1, z));
        return (b.getFluidState().isEmpty() || e.id.equals("crabe_diamant")) && Math.abs(y - getY()) < 9 ? new Vec3(x + 0.5, y, z + 0.5) : null;
    }

    private void aller(Vec3 v, float vitesse) {
        Mondes.Espece e = espece();
        if (e.vole() || e.nage() || e.conduite.equals("sable")) {
            Vec3 d = v.subtract(position()); double n = d.length(); if (n < 0.3) return;
            double k = vitesse * (e.nage() || e.conduite.equals("sable") ? 0.45 : 1);
            Vec3 w = d.scale(Math.min(k, n * 0.2) / n), m = getDeltaMovement();
            Vec3 f = m.add(w.subtract(m).scale(e.conduite.equals("flotteur") ? 0.03 : 0.09));
            if (horizontalCollision && e.vole()) f = f.add(0, 0.05, 0);
            if (e.nage()) { Mondes.Monde q = Mondes.de(level()); if (q != null && getY() > q.mer - 0.8) f = new Vec3(f.x, Math.min(f.y, -0.03), f.z); }
            if (e.conduite.equals("sable") && !Mondes.x(level().getBlockState(BlockPos.containing(position().add(f.scale(6)).add(0, 0.4, 0)))).equals("fluide") && colere == 0) { but = null; f = f.scale(-0.4); }
            setDeltaMovement(f);
            if (f.horizontalDistanceSqr() > 1e-5) { float y = (float) Math.toDegrees(Math.atan2(-f.x, f.z)); setYRot(Mth.approachDegrees(getYRot(), y, 7)); yBodyRot = getYRot(); yHeadRot = getYRot(); setXRot(Mth.approachDegrees(getXRot(), (float) -Math.toDegrees(Math.atan2(f.y, f.horizontalDistance())), 4)); }
        } else if (e.corps.equals("globule")) {   // roule et rebondit
            if (onGround()) { Vec3 d = v.subtract(position()).multiply(1, 0, 1); double n = Math.max(0.1, d.length()); setDeltaMovement(d.x / n * vitesse * 1.1, e.conduite.equals("bondisseur") ? 0.62 : 0.3, d.z / n * vitesse * 1.1); hasImpulse = true; setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); yBodyRot = getYRot(); if (random.nextInt(3) == 0) playSound(SoundEvents.SLIME_JUMP_SMALL, 0.5f, 0.8f); }
        } else if (tickCount % 5 == 0 || getNavigation().isDone()) getNavigation().moveTo(v.x, v.y, v.z, vitesse / Math.max(0.05, getAttributeValue(Attributes.MOVEMENT_SPEED)));
    }

    @Override
    public void travel(Vec3 in) {
        Mondes.Espece e = espece();
        if (!(e.vole() || e.nage() && isInWater() || e.conduite.equals("sable"))) { super.travel(in); return; }
        if (isControlledByLocalInstance()) {
            if (e.conduite.equals("sable")) { noPhysics = true; }
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(e.nage() ? 0.94 : 0.98));
        }
        calculateEntityAnimation(false);
    }

    private void frapper(LivingEntity v, String c) {
        ServerLevel l = (ServerLevel) level(); Mondes.Espece e = espece(); frappe = 24; swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        float f = c.equals("troupeau") || c.equals("meute") ? 7 : e.id.equals("anticorps") ? 3 : e.id.equals("ouvriere") ? 2 : c.equals("etincelle") ? 3 : 4;
        if (v instanceof ServerPlayer p && Lois.exempt(p)) return;
        v.hurt(damageSources().mobAttack(this), f);
        switch (e.id) {
            case "ouvriere" -> v.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
            case "traqueur_d_ombre" -> v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0), this);
            case "scarabee_dynamo" -> { l.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.getX(), v.getY() + 1, v.getZ(), 26, 0.4, 0.7, 0.4, 0.2); l.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.NEUTRAL, 0.5f, 1.9f); frappe = 80; }
            case "nageur_des_dunes" -> { v.setDeltaMovement(v.getDeltaMovement().add(0, -0.35, 0)); v.hurtMarked = true; }
            case "faucheur_de_nuages" -> { oublier(); fuir(v.position()); }
            case "veneur" -> { l.playSound(null, blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 1.4f, 0.5f); v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this); assaut = -50; }
            case "anguille_tcherenkov" -> { l.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.getX(), v.getY() + 0.8, v.getZ(), 20, 0.4, 0.5, 0.4, 0.2); oublier(); fuir(v.position()); }
            default -> {}
        }
        if (c.equals("troupeau")) { Vec3 k = v.position().subtract(position()).normalize(); v.push(k.x * 1.1, 0.55, k.z * 1.1); v.hurtMarked = true; colere = Math.min(colere, 40); }
    }

    @Override
    public boolean hurt(DamageSource s, float a) {
        if (espece().conduite.equals("meute") && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { a *= 0.12f; if (!level().isClientSide && assaut >= 0 && s.getEntity() != null) { assaut = -60; attente = 60 + random.nextInt(60); playSound(SoundEvents.WOLF_GROWL, 1.2f, 0.55f); } }   // les balles la font reculer, elles ne l'arrêtent pas
        boolean r = super.hurt(s, a);
        if (r && !level().isClientSide && isAlive()) {
            Mondes.Espece e = espece(); LivingEntity q = s.getEntity() instanceof LivingEntity x ? x : null;
            switch (e.conduite) {
                case "meute" -> { if (q != null) chasser(q, 2400); }
                case "troupeau", "ruche" -> alarme((ServerLevel) level(), position(), 24, q, 240, e.conduite);
                case "hostile", "gardien", "chasseur_nuit", "ecouteur", "nageur", "sable", "etincelle" -> chasser(q, 200);
                default -> fuir(q != null ? q.position() : position().add(1, 0, 0));
            }
        }
        return r;
    }
    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (level() instanceof ServerLevel l && espece().id.equals("nageuse_de_gaz") && s.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) Lois.embraser(l, blockPosition(), 3f);
        if (level() instanceof ServerLevel l && espece().id.equals("larve_celeste")) Lois.douleur(l, blockPosition(), 0.35);
        if (level() instanceof ServerLevel l && maitre != null) Compagnon.perdu(l, this);
    }

    @Override
    public void tick() {
        super.tick();
        Mondes.Espece e = espece();
        if (e.conduite.equals("sable")) { setAirSupply(getMaxAirSupply()); if (level().isClientSide && getDeltaMovement().horizontalDistanceSqr() + sq(getX() - xo) + sq(getZ() - zo) > 0.002) { BlockState b = Mondes.etat("sable_fluide"); int y = level().getHeight(Heightmap.Types.WORLD_SURFACE, getBlockX(), getBlockZ()); for (int i = 0; i < 3; i++) level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, b), getX() + random.nextGaussian() * 0.5, y + 0.1, getZ() + random.nextGaussian() * 0.5, 0, 0.18, 0); } }
        if (!level().isClientSide) return;
        allureO = allure; phaseO = phase; battementO = battement;
        double v = Math.sqrt(sq(getX() - xo) + sq(getZ() - zo) + (e.vole() ? sq(getY() - yo) : 0));
        allure += ((float) Math.min(1, v / (e.vitesse * 0.8 + 0.02)) - allure) * 0.2f;
        phase += (float) (v * 3.4 / e.taille); battement += e.vole() ? 0.16f + allure * 0.12f : 0.05f + allure * 0.08f;
        if (e.id.equals("meduse_lanterne") || e.id.equals("larve_celeste") || e.id.equals("lanterne_des_fonds")) { if (random.nextInt(16) == 0) level().addParticle(ParticleTypes.GLOW, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.01, 0); }
        if (e.id.equals("scarabee_dynamo") && random.nextInt(12) == 0) level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
        if (e.id.equals("papillon_d_hier") && random.nextInt(3) == 0) level().addParticle(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 0.3, getZ(), 0, 0, 0);
    }
    private static double sq(double a) { return a * a; }

    @Override protected SoundEvent getAmbientSound() { return switch (espece().corps) { case "brouteur" -> SoundEvents.CAMEL_AMBIENT; case "raie" -> espece().taille > 2 ? SoundEvents.ELDER_GUARDIAN_AMBIENT : SoundEvents.PHANTOM_FLAP; case "tortue" -> SoundEvents.ARMADILLO_AMBIENT; case "coureur" -> SoundEvents.FOX_SNIFF; case "traqueur" -> SoundEvents.WARDEN_SNIFF; case "guepe" -> SoundEvents.BEE_LOOP; case "echassier" -> SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM; case "cloporte" -> SoundEvents.SILVERFISH_AMBIENT; default -> null; }; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return switch (espece().corps) { case "brouteur" -> SoundEvents.CAMEL_HURT; case "tortue", "cloporte" -> SoundEvents.ARMADILLO_HURT; case "raie" -> SoundEvents.PHANTOM_HURT; case "meduse", "globule" -> SoundEvents.SLIME_HURT_SMALL; default -> SoundEvents.FOX_HURT; }; }
    @Override protected SoundEvent getDeathSound() { return espece().corps.equals("brouteur") ? SoundEvents.CAMEL_DEATH : SoundEvents.FOX_DEATH; }
    @Override protected float getSoundVolume() { return Math.min(1.6f, 0.4f + espece().taille * 0.4f); }
    @Override public float getVoicePitch() { return (1.5f - Math.min(1.0f, espece().taille * 0.45f)) * (0.92f + random.nextFloat() * 0.16f); }
    @Override public int getAmbientSoundInterval() { return 260; }
    @Override protected void playStepSound(BlockPos p, BlockState s) { if (espece().taille > 1.5f) playSound(SoundEvents.RAVAGER_STEP, 0.6f, 0.7f); else super.playStepSound(p, s); }

    /* ==================================================== population et alarmes */

    @Nullable
    static Bete naitre(ServerLevel l, String id, Vec3 at) {
        Bete b = ModEntities.BETE.get().create(l); if (b == null) return null;
        b.moveTo(at.x, at.y, at.z, l.random.nextFloat() * 360, 0); b.espece(id);
        return l.addFreshEntity(b) ? b : null;
    }

    /** Autour de chaque explorateur, quelques bêtes du lieu, jamais sous son nez. */
    static void peupler(ServerPlayer p, Mondes.Monde m) {
        ServerLevel l = p.serverLevel(); if (p.isSpectator() || !l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        List<Bete> la = l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(72, 90, 72)); if (la.size() >= (m.id.equals("alpha_centauri") ? 18 : 9)) return;
        List<Mondes.Espece> q = new ArrayList<>();
        for (Mondes.Espece e : Mondes.ESPECES.values()) if (e.monde.equals(m.id) && !e.conduite.equals("hostile") && !e.conduite.equals("gardien") && !e.conduite.equals("meute") && !(e.id.equals("bal_masque") && !Mondes.cycle("minuit").actif(l.getGameTime())) && la.stream().filter(b -> b.espece() == e).count() < (e.taille > 2.2 || e.petit || e.id.equals("grand_cerf") ? 1 : e.id.equals("semeuse") ? 7 : 5)) q.add(e);
        if (q.isEmpty()) return;
        Mondes.Espece e = q.get(l.random.nextInt(q.size())); double a = l.random.nextDouble() * Math.PI * 2, r = 26 + l.random.nextInt(24); int x = Mth.floor(p.getX() + Math.cos(a) * r), z = Mth.floor(p.getZ() + Math.sin(a) * r);
        if (!l.hasChunk(x >> 4, z >> 4) || fr.wecraft.rebirth.perimetre.Perimetres.protege(l, x + 0.5, z + 0.5)) return;
        int y = terre(l, x, z, p.getY()); boolean eau = !l.getFluidState(new BlockPos(x, y, z)).isEmpty(); if (eau) y = m.mer + 1; BlockState b = l.getBlockState(new BlockPos(x, y - 1, z));
        if (e.id.equals("crabe_diamant") && eau) y = terre(l, x, z, p.getY());
        if (y < 8 || e.nage() != eau && !e.vole() && !e.id.equals("crabe_diamant")) return;
        if (!e.nage() && !e.vole() && !e.conduite.equals("sable") && !l.getBlockState(new BlockPos(x, y, z)).getCollisionShape(l, new BlockPos(x, y, z)).isEmpty()) return;
        if (e.conduite.equals("sable") && !Mondes.x(b).equals("fluide")) return;
        int n = e.conduite.equals("troupeau") || e.id.equals("veilleur") || e.id.equals("semeuse") ? 3 + l.random.nextInt(2) : e.taille > 1.3 || e.petit ? 1 : 1 + l.random.nextInt(2);
        for (int i = 0; i < n; i++) {
            double dy = e.nage() ? -2 : e.petit ? e.vole() ? 2 : 0.1 : e.conduite.equals("sable") ? -2 : e.vole() ? e.conduite.equals("volant") ? 9 + l.random.nextInt(8) : 3 : 0.1;
            naitre(l, e.id, new Vec3(x + 0.5 + l.random.nextGaussian() * i * 2, y + dy, z + 0.5 + l.random.nextGaussian() * i * 2));
        }
    }

    /** Fait venir n bêtes contre ce joueur ; elles ne vivent que le temps donné. */
    static void appeler(ServerLevel l, String id, ServerPlayer p, int n, int dist, int vie) {
        for (int i = 0; i < n; i++) {
            double a = l.random.nextDouble() * Math.PI * 2; int x = Mth.floor(p.getX() + Math.cos(a) * dist), z = Mth.floor(p.getZ() + Math.sin(a) * dist), y = p.getBlockY();
            if (fr.wecraft.rebirth.perimetre.Perimetres.protege(l, x + 0.5, z + 0.5)) continue; BlockPos q = new BlockPos(x, y, z); for (int k = 0; k < 8 && !l.getBlockState(q).isAir(); k++) q = q.above(); for (int k = 0; k < 8 && l.getBlockState(q.below()).isAir(); k++) q = q.below();
            Bete b = naitre(l, id, Vec3.atBottomCenterOf(q)); if (b == null) continue;
            b.vie = vie; b.chasser(p, vie); l.sendParticles(ParticleTypes.POOF, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 14, 0.4, 0.4, 0.4, 0.03);
        }
    }
    /** Lâche une meute à distance, sur le terrain : elle vient de la nuit. */
    static void lacher(ServerLevel l, String id, ServerPlayer p, int n, int dist) {
        double a0 = l.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) { double a = a0 + i * 0.7; int x = Mth.floor(p.getX() + Math.cos(a) * dist), z = Mth.floor(p.getZ() + Math.sin(a) * dist); if (!l.hasChunk(x >> 4, z >> 4) || fr.wecraft.rebirth.perimetre.Perimetres.protege(l, x + 0.5, z + 0.5)) continue; Bete b = naitre(l, id, new Vec3(x + 0.5, terre(l, x, z, p.getY()) + 0.2, z + 0.5)); if (b != null) b.chasser(p, 2400); }
    }
    /** Toutes les bêtes de cette conduite s'en prennent à ce joueur. */
    static void alarme(ServerLevel l, Vec3 at, double r, @Nullable LivingEntity q, int temps, String conduite) { for (Bete b : l.getEntitiesOfClass(Bete.class, new AABB(at, at).inflate(r))) if (b.espece().conduite.equals(conduite) && !(q instanceof Player p && Lois.famille(p))) b.chasser(q, temps); }
    static void pardon(ServerPlayer p) { for (Bete b : p.serverLevel().getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(48))) if (p.getUUID().equals(b.cible) && b.espece().conduite.equals("ruche")) b.oublier(); }
}
