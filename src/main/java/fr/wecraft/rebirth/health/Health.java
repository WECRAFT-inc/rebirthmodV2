package fr.wecraft.rebirth.health;

import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.LifeSupport;
import fr.wecraft.rebirth.suit.Gear;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Soins de base. Les dégâts touchent une partie du corps : chute, les jambes ; coup ou balle, selon la hauteur ; explosion et feu, partout. Une
 * partie abîmée gêne (boiter, frapper moins fort, voir trouble), peut saigner ou se casser, et se soigne une à une. La vie Minecraft
 * n'est plus que le reflet de l'ensemble ; on meurt quand la tête ou le torse tombe à zéro.
 *
 * <p>Deux atteintes sont critiques et ne se bandent pas : l'<b>asphyxie</b> (plus d'air, CO₂, noyade) et la <b>surpression</b> (gravité trop forte).
 * Chacune a sa jauge ; elle monte tant que la cause dure, redescend ensuite, et tue si elle reste pleine.
 */
public final class Health {
    private Health() {}

    public static final Supplier<AttachmentType<BodyState>> BODY = Gear.ATTACHMENTS.register("body", () -> AttachmentType.serializable(BodyState::new).build());
    /** Appelé au chargement du mod : la donnée doit être déclarée avant l'enregistrement. */
    public static void init() {}

    public static BodyState body(Player p) { return p.getData(BODY); }
    private static boolean compte(ServerPlayer p) { return !p.isCreative() && !p.isSpectator(); }
    private static float parVie(Player p) { return BodyPart.TOTAL / Math.max(1, p.getMaxHealth()); }

    /* ------------------------------------------------------------ dégâts */

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !compte(p)) return;
        float dmg = e.getNewDamage(); DamageSource s = e.getSource();
        if (dmg <= 0) return;
        BodyState b = body(p); recaler(p, b);
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { b.dirty = true; return; }   // /kill, vide sous le monde
        float units = dmg * parVie(p);
        boolean air = s.is(LifeSupport.ASPHYXIA) || s.is(DamageTypes.DROWN) || s.is(DamageTypes.IN_WALL), g = s.is(LifeSupport.G_FORCE);
        if (air) { b.asphyxie = Math.min(1, b.asphyxie + dmg * 0.04f); b.tAsphyxie = p.tickCount; }
        else if (g) { b.pression = Math.min(1, b.pression + dmg * 0.04f); b.tPression = p.tickCount; }
        if (air && b.asphyxie < 1 || g && b.pression < 1) { e.setNewDamage(0); b.dirty = true; return; }
        distribute(p, b, s, units, air, g);
        b.dirty = true;
        float reste = p.getMaxHealth() * b.total() / BodyPart.TOTAL;
        e.setNewDamage(b.dead() ? p.getHealth() + p.getAbsorptionAmount() + 1000 : Math.max(0, p.getHealth() - Math.max(0.5f, reste)));
        b.pose = b.dead() ? 0 : Math.max(0.5f, reste);
        sync(p);
    }

    private static void distribute(ServerPlayer p, BodyState b, DamageSource s, float units, boolean air, boolean g) {
        RandomSource r = p.getRandom();
        if (air) { hit(b, BodyPart.TORSO, units); return; }
        if (g) { hit(b, BodyPart.HEAD, units * 0.5f); hit(b, BodyPart.TORSO, units * 0.5f); return; }
        if (s.is(DamageTypeTags.IS_FALL)) {
            hit(b, BodyPart.LEFT_LEG, units / 2); hit(b, BodyPart.RIGHT_LEG, units / 2);
            if (units > 6) for (BodyPart leg : new BodyPart[] {BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG}) if (r.nextFloat() < (units - 6) * 0.08f) fracture(p, b, leg);
            return;
        }
        if (s.is(DamageTypes.STARVE) || s.is(DamageTypes.FREEZE)) { hit(b, BodyPart.TORSO, units); return; }
        if (s.is(DamageTypeTags.IS_EXPLOSION) || s.is(DamageTypeTags.IS_FIRE) || s.is(DamageTypes.LIGHTNING_BOLT) || s.getEntity() == null && s.getDirectEntity() == null && s.getSourcePosition() == null) {
            for (BodyPart bp : BodyPart.VALUES) hit(b, bp, units * bp.max / BodyPart.TOTAL);
            if (s.is(DamageTypeTags.IS_EXPLOSION) && units > 8) { saigner(p, b, BodyPart.VALUES[r.nextInt(6)]); if (r.nextFloat() < 0.3f) fracture(p, b, BodyPart.VALUES[2 + r.nextInt(4)]); }
            return;
        }
        // coup ou projectile : hauteur de l'impact
        BodyPart part = BodyPart.TORSO;
        Entity src = s.getDirectEntity() != null ? s.getDirectEntity() : s.getEntity();
        if (src != null) {
            double rel = (src.getY() + (src == s.getEntity() ? src.getBbHeight() * 0.7 : src.getBbHeight() / 2) - p.getY()) / Math.max(0.5, p.getBbHeight()) + (r.nextDouble() - 0.5) * 0.35;
            part = rel > 0.80 ? BodyPart.HEAD : rel > 0.42 ? r.nextFloat() < 0.6f ? BodyPart.TORSO : r.nextBoolean() ? BodyPart.LEFT_ARM : BodyPart.RIGHT_ARM : r.nextBoolean() ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
        }
        hit(b, part, units);
        if ((s.is(DamageTypeTags.IS_PROJECTILE) || s.getEntity() != null) && units >= 3 && r.nextFloat() < Math.min(0.75f, units * 0.09f)) saigner(p, b, part);
        if (units >= 7 && !part.vital && r.nextFloat() < units * 0.03f) fracture(p, b, part);
    }

    /** Dégâts sur une partie ; un membre à zéro reporte la moitié du surplus sur le torse. */
    static void hit(BodyState b, BodyPart p, float units) {
        int i = p.ordinal(); float left = b.hp[i] - units;
        b.hp[i] = Math.max(0, left); if (left <= 0) b.hs[i] = true;
        if (left < 0 && !p.vital) hit(b, BodyPart.TORSO, -left * 0.5f);
    }
    private static void saigner(ServerPlayer pl, BodyState b, BodyPart p) {
        if (b.bleed[p.ordinal()]) return;
        b.bleed[p.ordinal()] = true; dire(pl, "Saignement : " + p.label.toLowerCase() + ". Un bandage l'arrête.");
    }
    private static void fracture(ServerPlayer pl, BodyState b, BodyPart p) {
        int i = p.ordinal(); if (p.vital || b.fracture[i]) return;
        b.fracture[i] = true; b.splint[i] = false;
        pl.level().playSound(null, pl.blockPosition(), SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 0.9f, 0.6f);
        dire(pl, "Fracture : " + p.label.toLowerCase() + ". Il faut une attelle.");
    }
    private static void dire(ServerPlayer p, String t) { p.displayClientMessage(Component.literal(t).withStyle(ChatFormatting.RED), true); }

    /* ------------------------------------------------------------ guérir */

    /** Repos, nourriture, potions : ils remontent la partie la plus abîmée. */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !compte(p)) return;
        BodyState b = body(p); recaler(p, b);
        soulager(b, e.getAmount() * parVie(p));
        b.pose = p.getMaxHealth() * b.total() / BodyPart.TOTAL;
        e.setAmount(Math.max(0, b.pose - p.getHealth())); b.dirty = true;
    }
    static void soulager(BodyState b, float units) {
        for (int k = 0; k < 12 && units > 1e-4; k++) {
            BodyPart pire = null; float wf = 2;
            for (BodyPart bp : BodyPart.VALUES) if (b.hp(bp) < plafond(b, bp) - 1e-4 && b.frac(bp) < wf) { wf = b.frac(bp); pire = bp; }
            if (pire == null) return;
            float add = Math.min(units, plafond(b, pire) - b.hp(pire)); b.hp[pire.ordinal()] += add; units -= add;
        }
    }
    /** Jusqu'où une partie guérit seule : pas du tout si elle est hors service, à moitié si elle est cassée. */
    static float plafond(BodyState b, BodyPart p) { int i = p.ordinal(); return b.hs[i] ? b.hp[i] : b.fracture[i] ? p.max * 0.5f : p.max; }

    /** Pansement : arrête le saignement, puis rend un peu de vie, petit à petit ou d'un coup. */
    static void panser(ServerPlayer p, BodyPart part, float dUnCoup, float ensuite) {
        BodyState b = body(p); int i = part.ordinal(); float max = b.fracture[i] ? part.max * 0.5f : part.max;
        b.bleed[i] = false; b.hs[i] = false; b.hp[i] = Math.min(Math.max(max, b.hp[i]), b.hp[i] + dUnCoup); b.soin[i] = Math.max(b.soin[i], ensuite); poser(p, b);
    }

    /** Remet le corps à neuf (réanimation, remise à zéro par le staff). */
    public static void neuf(ServerPlayer p) { BodyState b = new BodyState(); p.setData(BODY, b); poser(p, b); sync(p); }

    /** La vie Minecraft suit le corps. */
    private static void poser(ServerPlayer p, BodyState b) {
        float v = Math.max(0.5f, p.getMaxHealth() * b.total() / BodyPart.TOTAL);
        if (Math.abs(v - p.getHealth()) > 0.01f) p.setHealth(v);
        b.pose = v; b.dirty = true;
    }
    /** Vie changée sans passer par des dégâts ou des soins (commande, réanimation) : le corps s'aligne. */
    private static void recaler(ServerPlayer p, BodyState b) {
        if (b.pose < 0) { b.pose = p.getMaxHealth() * b.total() / BodyPart.TOTAL; if (p.getHealth() >= p.getMaxHealth() - 0.01f && b.sain()) return; }
        float d = p.getHealth() - b.pose; if (Math.abs(d) < 0.05f) return;
        if (d > 0) { if (p.getHealth() >= p.getMaxHealth() - 0.01f) { BodyState n = new BodyState(); System.arraycopy(n.hp, 0, b.hp, 0, n.hp.length); java.util.Arrays.fill(b.bleed, false); java.util.Arrays.fill(b.fracture, false); java.util.Arrays.fill(b.hs, false); b.asphyxie = b.pression = 0; } else soulager(b, d * parVie(p)); }
        else for (BodyPart bp : BodyPart.VALUES) b.hp[bp.ordinal()] = Math.max(bp.vital ? 0.5f : 0, b.hp[bp.ordinal()] + d * parVie(p) * bp.max / BodyPart.TOTAL);
        b.pose = p.getHealth(); b.dirty = true;
    }

    /* ------------------------------------------------------------ chaque seconde */

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.tickCount % 20 != 0) return;
        BodyState b = body(p);
        if (!compte(p)) { if (p.tickCount % 100 == 0) sync(p); return; }
        recaler(p, b);
        RandomSource r = p.getRandom(); boolean change = false;
        for (BodyPart bp : BodyPart.VALUES) {
            int i = bp.ordinal();
            if (b.bleed[i]) {
                hit(b, bp, 0.06f); change = true;
                if (r.nextFloat() < 0.008f) b.bleed[i] = false;   // un petit saignement finit par s'arrêter
                if (p.tickCount % 60 == 0) ((ServerLevel) p.level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()), p.getX(), p.getY() + 0.6, p.getZ(), 4, 0.2, 0.3, 0.2, 0.05);
            }
            if (b.soin[i] > 0) { float a = Math.min(0.25f, b.soin[i]), max = b.fracture[i] ? bp.max * 0.5f : bp.max; b.soin[i] -= a; if (b.hp[i] < max) b.hp[i] = Math.min(max, b.hp[i] + a); change = true; }
            if (b.fracture[i] && b.splint[i] && --b.heal[i] <= 0) { b.fracture[i] = false; b.splint[i] = false; change = true; p.displayClientMessage(Component.literal(bp.label + " : fracture consolidée.").withStyle(ChatFormatting.GREEN), true); }
        }
        if (b.asphyxie > 0 && p.tickCount - b.tAsphyxie > 40) { b.asphyxie = Math.max(0, b.asphyxie - 0.03f); change = true; }
        if (b.pression > 0 && p.tickCount - b.tPression > 40) { b.pression = Math.max(0, b.pression - 0.03f); change = true; }
        if (b.morphine > 0 && --b.morphine % 10 == 0) change = true;
        gener(p, b, r);
        if (b.dead()) { p.hurt(p.damageSources().source(DamageTypes.GENERIC_KILL), Float.MAX_VALUE); return; }
        if (change) poser(p, b);
        if (b.dirty || p.tickCount % 200 == 0) sync(p);
    }

    /** Ce que les blessures empêchent de faire. La morphine masque la douleur, pas les fractures. */
    private static void gener(ServerPlayer p, BodyState b, RandomSource r) {
        boolean numb = b.morphine > 0; int legs = 0, arms = 0;
        for (BodyPart bp : BodyPart.VALUES) {
            int i = bp.ordinal(), n = b.fracture[i] ? b.splint[i] ? 1 : 2 : b.frac(bp) < 0.4f && !numb ? 1 : 0;
            if (bp.isLeg()) legs += n; else if (bp.isArm()) arms += n;
        }
        if (legs > 0) effect(p, MobEffects.MOVEMENT_SLOWDOWN, Math.min(3, legs) - 1, 30);
        if (legs >= 3) p.setSprinting(false);
        if (arms > 0) effect(p, MobEffects.DIG_SLOWDOWN, Math.min(2, arms - 1), 30);
        if (arms >= 2) effect(p, MobEffects.WEAKNESS, arms >= 3 ? 1 : 0, 30);
        if (b.frac(BodyPart.HEAD) < 0.4f && !numb && r.nextFloat() < 0.15f) effect(p, MobEffects.CONFUSION, 0, 140);
        if (b.frac(BodyPart.TORSO) < 0.35f && !numb) { p.setSprinting(false); effect(p, MobEffects.WEAKNESS, 0, 30); }
        float c = Math.max(b.asphyxie, b.pression);
        if (c > 0.35f) effect(p, MobEffects.MOVEMENT_SLOWDOWN, c > 0.7f ? 2 : 0, 30);
        if (c > 0.6f) effect(p, MobEffects.DARKNESS, 0, 60);
        if (c > 0.85f) effect(p, MobEffects.BLINDNESS, 0, 40);
    }
    private static void effect(ServerPlayer p, Holder<MobEffect> eff, int amp, int dur) {
        MobEffectInstance cur = p.getEffect(eff);
        if (cur == null || cur.getAmplifier() <= amp || cur.getDuration() <= 20) p.addEffect(new MobEffectInstance(eff, dur, amp, true, false, true));
    }

    /** À la mort, on repart d'un corps neuf ; au retour de l'End, il est conservé. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) { if (!e.isWasDeath()) e.getEntity().setData(BODY, body(e.getOriginal())); }
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }

    /* ------------------------------------------------------------ réseau */

    public record Sync(int entity, String json) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(RebirthMod.id("body_sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sync::entity, ByteBufCodecs.stringUtf8(1 << 14), Sync::json, Sync::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** Client → serveur : soin d'une partie, avec ce matériel pris dans son sac (sur soi ou sur un autre joueur). */
    public record Treat(int target, int part, int kind) implements CustomPacketPayload {
        public static final Type<Treat> TYPE = new Type<>(RebirthMod.id("body_treat"));
        public static final StreamCodec<ByteBuf, Treat> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Treat::target, ByteBufCodecs.VAR_INT, Treat::part, ByteBufCodecs.VAR_INT, Treat::kind, Treat::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** Client → serveur : regarder les blessures d'un autre joueur. */
    public record Examine(int target) implements CustomPacketPayload {
        public static final Type<Examine> TYPE = new Type<>(RebirthMod.id("body_examine"));
        public static final StreamCodec<ByteBuf, Examine> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Examine::target, Examine::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void sync(ServerPlayer p) { BodyState b = body(p); b.dirty = false; PacketDistributor.sendToPlayer(p, new Sync(p.getId(), json(p, b).toString())); }

    public static void handleExamine(ServerPlayer doc, Examine m) {
        if (doc.level().getEntity(m.target()) instanceof ServerPlayer t && t.distanceToSqr(doc) <= 36) PacketDistributor.sendToPlayer(doc, new Sync(t.getId(), json(t, body(t)).toString()));
    }
    public static void handleTreat(ServerPlayer doc, Treat m) {
        if (m.part() < 0 || m.part() >= BodyPart.VALUES.length) return;
        ServerPlayer t = doc.getId() == m.target() ? doc : doc.level().getEntity(m.target()) instanceof ServerPlayer o && o.distanceToSqr(doc) <= 25 ? o : null;
        ItemStack stack = ItemStack.EMPTY;
        for (InteractionHand h : InteractionHand.values()) if (stack.isEmpty() && doc.getItemInHand(h).getItem() instanceof MedicalItem x && x.kind.ordinal() == m.kind()) stack = doc.getItemInHand(h);
        for (int i = 0; i < doc.getInventory().getContainerSize() && stack.isEmpty(); i++) if (doc.getInventory().getItem(i).getItem() instanceof MedicalItem x && x.kind.ordinal() == m.kind()) stack = doc.getInventory().getItem(i);
        if (t == null || !(stack.getItem() instanceof MedicalItem mi) || doc.getCooldowns().isOnCooldown(mi)) return;
        String msg = mi.treat(doc, t, BodyPart.VALUES[m.part()], stack);
        if (msg != null) doc.displayClientMessage(Component.literal(msg), true);
        sync(t);
        if (t != doc) PacketDistributor.sendToPlayer(doc, new Sync(t.getId(), json(t, body(t)).toString()));
    }

    static JsonObject json(ServerPlayer p, BodyState b) {
        JsonObject o = new JsonObject(); JsonArray parts = new JsonArray();
        o.addProperty("name", fr.wecraft.rebirth.identity.Identity.shipName(p));
        for (BodyPart bp : BodyPart.VALUES) {
            int i = bp.ordinal(); JsonObject j = new JsonObject();
            j.addProperty("hp", Math.round(b.hp[i] * 10) / 10.0); j.addProperty("max", bp.max); j.addProperty("bleed", b.bleed[i]); j.addProperty("fracture", b.fracture[i]); j.addProperty("splint", b.splint[i]); j.addProperty("hs", b.hs[i]); j.addProperty("soin", b.soin[i] > 0);
            parts.add(j);
        }
        o.add("parts", parts); o.addProperty("asphyxie", Math.round(b.asphyxie * 100) / 100.0); o.addProperty("pression", Math.round(b.pression * 100) / 100.0); o.addProperty("morphine", b.morphine); o.addProperty("sain", b.sain());
        return o;
    }

    /** Auto-test : répartition, soin, plafonds. Renvoie ce qui cloche, ou null. */
    public static String selfTest() {
        BodyState b = new BodyState(); hit(b, BodyPart.LEFT_ARM, 10);
        if (b.hp(BodyPart.LEFT_ARM) != 0 || Math.abs(b.hp(BodyPart.TORSO) - 12.5f) > 0.01 || !b.hs[2]) return "bras à zéro : torse " + b.hp(BodyPart.TORSO);
        soulager(b, 50); if (b.hp(BodyPart.LEFT_ARM) != 0 || b.hp(BodyPart.TORSO) != 14) return "un bras hors service guérit seul";
        b.hs[2] = false; b.fracture[2] = true; soulager(b, 50); if (Math.abs(b.hp(BodyPart.LEFT_ARM) - 3.5f) > 0.01) return "fracture : " + b.hp(BodyPart.LEFT_ARM);
        hit(b, BodyPart.HEAD, 8); if (!b.dead()) return "tête à zéro, encore en vie";
        BodyState c = new BodyState(); c.deserializeNBT(null, b.serializeNBT(null)); if (Math.abs(c.total() - b.total()) > 0.01 || !c.fracture[2]) return "sauvegarde du corps";
        return null;
    }
}
