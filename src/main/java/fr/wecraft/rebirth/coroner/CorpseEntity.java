package fr.wecraft.rebirth.coroner;

import java.util.Optional;
import java.util.UUID;

import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Corps d'un membre décédé : il reste allongé là où la personne est morte, avec ses affaires. Clic droit : fouiller ;
 * avec une housse mortuaire : mettre le corps en housse. Non pris en charge, il se décompose (odeur, nausées).
 */
public class CorpseEntity extends Entity {
    static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);
    static final EntityDataAccessor<Optional<UUID>> SKIN = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    static final EntityDataAccessor<Boolean> HEADLESS = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Integer> DECAY = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.INT);

    final SimpleContainer items = new SimpleContainer(54);
    String cause = "", diseases = "";
    /** Constats relevés à la mort, révélés par l'autopsie (lésions, sang, toxicologie, identité réelle…). */
    CompoundTag autopsy = new CompoundTag();
    long diedAt;
    /** Minutes de jeu avant décomposition visible. */
    static final int DECAY_TICKS = 20 * 60 * 30;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(NAME, "Inconnu");
        b.define(SKIN, Optional.empty());
        b.define(DECAY, 0);
        b.define(HEADLESS, false);
    }

    public String name() { return entityData.get(NAME); }
    void setIdentity(String name, UUID skin) { entityData.set(NAME, name); if (skin != null) entityData.set(SKIN, Optional.of(skin)); }
    public Optional<UUID> skin() { return entityData.get(SKIN); }
    public boolean headless() { return entityData.get(HEADLESS); }
    void autopsy(CompoundTag t) { autopsy = t; entityData.set(HEADLESS, t.getBoolean("headless")); }
    public int decay() { return entityData.get(DECAY); }

    public static CorpseEntity of(ServerPlayer p, DamageSource src) {
        CorpseEntity c = new CorpseEntity(fr.wecraft.rebirth.registry.ModEntities.CORPSE.get(), p.level());
        c.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        c.entityData.set(NAME, fr.wecraft.rebirth.identity.Identity.shipName(p));
        c.entityData.set(SKIN, Optional.of(p.getUUID()));
        c.cause = src.getLocalizedDeathMessage(p).getString();
        c.diedAt = System.currentTimeMillis();
        c.diseases = Coroner.diseasesOf(p);
        c.autopsy = Autopsy.capture(p, src);
        return c;
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!isNoGravity()) {
            setDeltaMovement(getDeltaMovement().add(0, -0.04, 0).scale(0.9));
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0, 0.5));
        }
        if (level() instanceof ServerLevel sl) {
            if (tickCount % 20 == 0) {
                int d = Math.min(3, tickCount / DECAY_TICKS);
                if (d != decay()) entityData.set(DECAY, d);
                if (d >= 1 && tickCount % 100 == 0) {
                    sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.3, getZ(), 3, 0.5, 0.2, 0.5, 0);
                    for (Player pl : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(4)))
                        if (sl.random.nextFloat() < 0.15f * d) pl.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, false));
                }
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        ServerPlayer sp = (ServerPlayer) player;
        ItemStack st = player.getItemInHand(hand);
        if (st.is(ModItems.BODY_BAG.get()) && !BodyBagItem.full(st)) {
            ItemStack bag = BodyBagItem.pack(this);
            st.shrink(1);
            if (!player.getInventory().add(bag)) player.drop(bag, false);
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.7f);
            sp.displayClientMessage(Component.literal("Corps de " + name() + " placé en housse mortuaire.").withStyle(ChatFormatting.GRAY), true);
            Coroner.log("Corps de " + name() + " mis en housse par " + fr.wecraft.rebirth.identity.Identity.shipName(sp) + ".");
            discard();
            return InteractionResult.CONSUME;
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        // accroupi avec une lame : récupérer la tête (elle ouvre les serrures à empreinte du défunt)
        if (player.isShiftKeyDown() && (st.is(net.minecraft.tags.ItemTags.SWORDS) || st.is(net.minecraft.tags.ItemTags.AXES) || st.is(net.minecraft.world.item.Items.SHEARS))) {
            if (headless() || skin().isEmpty()) { sp.displayClientMessage(Component.literal("Il n'y a plus rien à récupérer.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.CONSUME; }
            ItemStack head = new ItemStack(net.minecraft.world.item.Items.PLAYER_HEAD);
            var known = sp.server.getProfileCache() == null ? Optional.<com.mojang.authlib.GameProfile>empty() : sp.server.getProfileCache().get(skin().get());
            var online = sp.server.getPlayerList().getPlayer(skin().get());
            com.mojang.authlib.GameProfile gp = online != null ? online.getGameProfile() : known.orElse(new com.mojang.authlib.GameProfile(skin().get(), "inconnu"));
            head.set(net.minecraft.core.component.DataComponents.PROFILE, new net.minecraft.world.item.component.ResolvableProfile(gp));
            head.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Tête de " + name()).withStyle(s -> s.withItalic(false)));
            CompoundTag a = autopsy.copy(); a.putBoolean("headless", true); autopsy(a);
            if (!player.getInventory().add(head)) player.drop(head, false);
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.SHEEP_SHEAR, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.7f);
            Coroner.log("Le corps de " + name() + " a été mutilé.");
            return InteractionResult.CONSUME;
        }
        sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.sixRows(id, inv, items), Component.literal("Affaires de " + name())));
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) { return false; }

    /* ------------------------------------------------------------ sauvegarde */
    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        entityData.set(NAME, t.getString("name"));
        if (t.hasUUID("skin")) entityData.set(SKIN, Optional.of(t.getUUID("skin")));
        cause = t.getString("cause"); diseases = t.getString("diseases"); diedAt = t.getLong("t");
        autopsy(t.getCompound("autopsy"));
        NonNullList<ItemStack> l = NonNullList.withSize(items.getContainerSize(), ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(t, l, registryAccess());
        for (int i = 0; i < l.size(); i++) items.setItem(i, l.get(i));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putString("name", name());
        skin().ifPresent(u -> t.putUUID("skin", u));
        t.putString("cause", cause); t.putString("diseases", diseases); t.putLong("t", diedAt);
        t.put("autopsy", autopsy);
        NonNullList<ItemStack> l = NonNullList.withSize(items.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < l.size(); i++) l.set(i, items.getItem(i));
        net.minecraft.world.ContainerHelper.saveAllItems(t, l, registryAccess());
    }
}
