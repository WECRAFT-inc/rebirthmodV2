package fr.wecraft.rebirth.health;

import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Santé localisée : les dégâts touchent une partie du corps (chute → jambes, tir → selon la hauteur, explosion → partout),
 * provoquent saignements et fractures, et chaque blessure a ses effets (boiter, lâcher prise, vertiges…). La vie
 * Minecraft n'est plus qu'un reflet de la somme des parties ; la mort vient de la tête, du torse ou du sang perdu.
 */
public final class Health {
    private Health() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RebirthMod.MODID);
    public static final Supplier<AttachmentType<BodyState>> BODY = ATTACHMENTS.register("body", () -> AttachmentType.serializable(BodyState::new).build());

    /** Emplacements « puce » et « LIFEPACK » (voir {@link Gear}). Déclaré ici pour être enregistré à temps. */
    public static final Supplier<AttachmentType<Gear.Store>> GEAR = ATTACHMENTS.register("gear", () -> AttachmentType.serializable(Gear.Store::new).copyOnDeath().build());

    public static BodyState body(Player p) { return p.getData(BODY); }

    /* ------------------------------------------------------------ dégâts */

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isCreative() || p.isSpectator()) return;
        float dmg = e.getNewDamage();
        if (dmg <= 0) return;
        BodyState b = body(p);
        float units = dmg * BodyPart.TOTAL / Math.max(1, p.getMaxHealth());
        distribute(p, b, e.getSource(), units);
        b.dirty = true;
        float target = b.dead() ? 0 : Math.max(0.5f, p.getMaxHealth() * b.total() / BodyPart.TOTAL);
        e.setNewDamage(b.dead() ? p.getHealth() + 1000 : Math.max(0, p.getHealth() - target));
        Diseases.onHurt(p, e.getSource());
        sync(p);
    }

    static void distribute(ServerPlayer p, BodyState b, DamageSource s, float units) {
        RandomSource r = p.getRandom();
        if (s.is(DamageTypeTags.IS_FALL)) {
            hit(b, BodyPart.LEFT_LEG, units / 2); hit(b, BodyPart.RIGHT_LEG, units / 2);
            if (units > 6) for (BodyPart leg : new BodyPart[] {BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG})
                if (r.nextFloat() < (units - 6) * 0.08f) fracture(p, b, leg);
            return;
        }
        if (s.is(DamageTypes.DROWN) || s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.STARVE) || s.is(DamageTypes.FREEZE) || s.getMsgId().contains("vacuum") || s.getMsgId().contains("suffoc")) {
            hit(b, BodyPart.TORSO, units); return;
        }
        if (s.is(DamageTypeTags.IS_EXPLOSION) || s.is(DamageTypeTags.IS_FIRE) || s.is(DamageTypes.LIGHTNING_BOLT) || s.getEntity() == null && s.getDirectEntity() == null && s.getSourcePosition() == null) {
            for (BodyPart bp : BodyPart.VALUES) hit(b, bp, units * bp.max / BodyPart.TOTAL);
            if (s.is(DamageTypeTags.IS_EXPLOSION) && units > 8) { bleedMore(b, BodyPart.VALUES[r.nextInt(6)]); if (r.nextFloat() < 0.3f) fracture(p, b, BodyPart.VALUES[2 + r.nextInt(4)]); }
            return;
        }
        // Coup ou projectile : hauteur de l'impact
        BodyPart part;
        Entity src = s.getDirectEntity() != null ? s.getDirectEntity() : s.getEntity();
        if (src != null) {
            double rel = (src.getY() + (src == s.getEntity() ? src.getBbHeight() * 0.7 : src.getBbHeight() / 2) - p.getY()) / Math.max(0.5, p.getBbHeight());
            rel += (r.nextDouble() - 0.5) * 0.35;
            if (rel > 0.80) part = BodyPart.HEAD;
            else if (rel > 0.42) part = r.nextFloat() < 0.6f ? BodyPart.TORSO : (r.nextBoolean() ? BodyPart.LEFT_ARM : BodyPart.RIGHT_ARM);
            else part = r.nextBoolean() ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
        } else part = BodyPart.TORSO;
        hit(b, part, units);
        boolean sharp = s.is(DamageTypeTags.IS_PROJECTILE) || s.getEntity() != null;
        if (sharp && units >= 3 && r.nextFloat() < Math.min(0.75f, units * 0.09f)) bleedMore(b, part);
        if (units >= 7 && !part.vital && r.nextFloat() < units * 0.03f) fracture(p, b, part);
    }

    /** Dégâts sur une partie ; un membre à zéro reporte la moitié du surplus sur le torse. */
    static void hit(BodyState b, BodyPart p, float units) {
        int i = p.ordinal();
        float left = b.hp[i] - units;
        b.hp[i] = Math.max(0, left);
        if (left < 0 && !p.vital) b.hp[BodyPart.TORSO.ordinal()] = Math.max(0, b.hp[BodyPart.TORSO.ordinal()] + left * 0.5f);
    }

    static void bleedMore(BodyState b, BodyPart p) { b.bleed[p.ordinal()] = Math.min(3, b.bleed[p.ordinal()] + 1); }

    static void fracture(ServerPlayer pl, BodyState b, BodyPart p) {
        if (p.vital || b.fracture[p.ordinal()]) return;
        b.fracture[p.ordinal()] = true; b.splint[p.ordinal()] = false;
        pl.level().playSound(null, pl.blockPosition(), net.minecraft.sounds.SoundEvents.SKELETON_HURT, net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 0.6f);
        pl.displayClientMessage(Component.literal("Fracture : " + p.label.toLowerCase() + " !").withStyle(ChatFormatting.RED), true);
    }

    /** Les soins ordinaires (repos, nourriture, potions) remontent la partie la plus abîmée. */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        BodyState b = body(p);
        float units = e.getAmount() * BodyPart.TOTAL / Math.max(1, p.getMaxHealth());
        healUnits(b, units);
        float target = p.getMaxHealth() * b.total() / BodyPart.TOTAL;
        e.setAmount(Math.max(0, target - p.getHealth()));
        b.dirty = true;
    }

    static void healUnits(BodyState b, float units) {
        for (int guard = 0; guard < 12 && units > 1e-4; guard++) {
            BodyPart worst = null; float wf = 2;
            for (BodyPart bp : BodyPart.VALUES) {
                float cap = cap(b, bp);
                if (b.hp(bp) < cap - 1e-4 && b.frac(bp) < wf) { wf = b.frac(bp); worst = bp; }
            }
            if (worst == null) break;
            float add = Math.min(units, cap(b, worst) - b.hp(worst));
            b.hp[worst.ordinal()] += add; units -= add;
        }
    }

    /** Une fracture non consolidée bloque la guérison à la moitié de la partie. */
    static float cap(BodyState b, BodyPart p) { return b.fracture[p.ordinal()] ? p.max * 0.5f : p.max; }

    /** Soin direct d'une partie (trousse) ; met à jour la vie Minecraft. */
    public static void healPart(ServerPlayer p, BodyPart part, float units) {
        BodyState b = body(p);
        int i = part.ordinal();
        b.hp[i] = Math.min(cap(b, part), b.hp[i] + units);
        applyVanilla(p, b);
    }

    static void applyVanilla(ServerPlayer p, BodyState b) {
        float target = p.getMaxHealth() * b.total() / BodyPart.TOTAL;
        if (Math.abs(target - p.getHealth()) > 0.01f) p.setHealth(Math.max(0.5f, target));
        b.dirty = true;
    }

    /* ------------------------------------------------------------ effets, chaque seconde */

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.tickCount % 20 != 0) return;
        fr.wecraft.rebirth.identity.Identity.keepChipSlotted(p);
        BodyState b = body(p);
        if (p.isCreative() || p.isSpectator()) { if (p.tickCount % 100 == 0) sync(p); return; }
        RandomSource r = p.getRandom();
        // Saignements
        int bl = b.bleeding();
        if (bl > 0) {
            b.blood = Math.max(0, b.blood - 22f * bl);
            for (BodyPart bp : BodyPart.VALUES) if (b.bleed[bp.ordinal()] > 0) {
                hit(b, bp, 0.04f * b.bleed[bp.ordinal()]);
                if (r.nextFloat() < 0.012f) b.bleed[bp.ordinal()]--;   // un petit saignement finit par s'arrêter
            }
            if (p.tickCount % 60 == 0) ((ServerLevel) p.level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()), p.getX(), p.getY() + 0.6, p.getZ(), 4 * bl, 0.2, 0.3, 0.2, 0.05);
            b.dirty = true;
        } else if (b.blood < BodyState.BLOOD_MAX && p.getFoodData().getFoodLevel() > 6) { b.blood = Math.min(BodyState.BLOOD_MAX, b.blood + 1.5f); if (p.tickCount % 200 == 0) b.dirty = true; }
        // Fractures attelées
        for (BodyPart bp : BodyPart.VALUES) {
            int i = bp.ordinal();
            if (b.fracture[i] && b.splint[i] && --b.heal[i] <= 0) {
                b.fracture[i] = false; b.splint[i] = false; b.dirty = true;
                p.displayClientMessage(Component.literal(bp.label + " : fracture consolidée.").withStyle(ChatFormatting.GREEN), true);
            }
        }
        if (b.morphine > 0) b.morphine--;
        boolean numb = b.morphine > 0;
        // Jambes
        int legs = 0;
        for (BodyPart leg : new BodyPart[] {BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG}) {
            int i = leg.ordinal();
            if (b.fracture[i]) legs += b.splint[i] ? 1 : 2;
            else if (b.frac(leg) < 0.4f && !numb) legs += 1;
        }
        if (legs > 0) effect(p, MobEffects.MOVEMENT_SLOWDOWN, Math.min(3, legs - (numb ? 1 : 0)));
        if (legs >= 3) { p.setSprinting(false); effect(p, MobEffects.JUMP, 250 - 256); }
        // Bras
        int arms = 0;
        for (BodyPart arm : new BodyPart[] {BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM}) {
            int i = arm.ordinal();
            if (b.fracture[i]) arms += b.splint[i] ? 1 : 2;
            else if (b.frac(arm) < 0.4f && !numb) arms += 1;
        }
        if (arms > 0) effect(p, MobEffects.DIG_SLOWDOWN, Math.min(2, arms - 1));
        if (arms >= 2) effect(p, MobEffects.WEAKNESS, arms >= 3 ? 1 : 0);
        // Tête et torse
        if (b.frac(BodyPart.HEAD) < 0.4f && !numb && r.nextFloat() < 0.15f) effect(p, MobEffects.CONFUSION, 0, 140);
        if (b.frac(BodyPart.HEAD) < 0.2f && r.nextFloat() < 0.08f) effect(p, MobEffects.BLINDNESS, 0, 50);
        if (b.frac(BodyPart.TORSO) < 0.35f) { p.setSprinting(false); if (!numb) effect(p, MobEffects.HUNGER, 0); }
        // Sang
        if (b.blood < 3600) effect(p, MobEffects.WEAKNESS, 0);
        if (b.blood < 2900) { effect(p, MobEffects.MOVEMENT_SLOWDOWN, 0); if (r.nextFloat() < 0.1f) effect(p, MobEffects.CONFUSION, 0, 120); }
        if (b.blood < 2100) effect(p, MobEffects.BLINDNESS, 0, 50);
        Diseases.tick(p, b);
        if (b.dead()) {
            p.hurt(p.damageSources().source(DamageTypes.GENERIC_KILL), Float.MAX_VALUE);
            return;
        }
        applyVanilla(p, b);
        if (b.dirty || p.tickCount % 200 == 0) sync(p);
    }

    static void effect(ServerPlayer p, Holder<MobEffect> eff, int amp) { effect(p, eff, amp, 30); }
    static void effect(ServerPlayer p, Holder<MobEffect> eff, int amp, int dur) {
        if (amp < -255) return;
        MobEffectInstance cur = p.getEffect(eff);
        if (cur != null && cur.getAmplifier() > amp && cur.getDuration() > 20) return;
        p.addEffect(new MobEffectInstance(eff, dur, amp, true, false, true));
    }

    /** À la mort, on repart d'un corps neuf, mais l'immunité acquise reste. Retour de l'End : tout est conservé. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        BodyState old = body(e.getOriginal());
        if (e.isWasDeath()) { BodyState fresh = new BodyState(); fresh.immune.addAll(old.immune); fresh.immuneVar.putAll(old.immuneVar); e.getEntity().setData(BODY, fresh); }
        else e.getEntity().setData(BODY, old);
    }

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

    /** Client → serveur : soin d'une partie avec l'objet tenu (sur soi ou sur un autre joueur). */
    public record Treat(int target, int part, boolean offhand) implements CustomPacketPayload {
        public static final Type<Treat> TYPE = new Type<>(RebirthMod.id("body_treat"));
        public static final StreamCodec<ByteBuf, Treat> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Treat::target, ByteBufCodecs.VAR_INT, Treat::part, ByteBufCodecs.BOOL, Treat::offhand, Treat::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client → serveur : examiner un autre joueur (fiche médicale). */
    public record Examine(int target) implements CustomPacketPayload {
        public static final Type<Examine> TYPE = new Type<>(RebirthMod.id("body_examine"));
        public static final StreamCodec<ByteBuf, Examine> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Examine::target, Examine::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void sync(ServerPlayer p) {
        BodyState b = body(p);
        b.dirty = false;
        PacketDistributor.sendToPlayer(p, new Sync(p.getId(), json(p, b, true).toString()));
    }

    public static void handleExamine(ServerPlayer doc, Examine m) {
        if (!(doc.level().getEntity(m.target()) instanceof ServerPlayer t) || t.distanceToSqr(doc) > 36) return;
        PacketDistributor.sendToPlayer(doc, new Sync(t.getId(), json(t, body(t), false).toString()));
    }

    public static void handleTreat(ServerPlayer doc, Treat m) {
        if (m.part() < 0 || m.part() >= BodyPart.VALUES.length) return;
        ServerPlayer t = doc.getId() == m.target() ? doc : doc.level().getEntity(m.target()) instanceof ServerPlayer o && o.distanceToSqr(doc) <= 25 ? o : null;
        if (t == null) return;
        var hand = m.offhand() ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND;
        var stack = doc.getItemInHand(hand);
        if (!(stack.getItem() instanceof MedicalItem mi)) return;
        String msg = mi.treat(doc, t, BodyPart.VALUES[m.part()], stack);
        if (msg != null) doc.displayClientMessage(Component.literal(msg), true);
        sync(t);
        if (t != doc) PacketDistributor.sendToPlayer(doc, new Sync(t.getId(), json(t, body(t), false).toString()));
    }

    /** Fiche transmise au client et au site. `self` : le patient voit ses symptômes ; le médecin seulement ce qui se voit. */
    static JsonObject json(ServerPlayer p, BodyState b, boolean self) {
        JsonObject o = new JsonObject();
        o.addProperty("name", fr.wecraft.rebirth.identity.Identity.shipName(p));
        JsonArray parts = new JsonArray();
        for (BodyPart bp : BodyPart.VALUES) {
            int i = bp.ordinal();
            JsonObject j = new JsonObject();
            j.addProperty("hp", Math.round(b.hp[i] * 10) / 10.0); j.addProperty("max", bp.max);
            j.addProperty("bleed", b.bleed[i]); j.addProperty("fracture", b.fracture[i]); j.addProperty("splint", b.splint[i]);
            parts.add(j);
        }
        o.add("parts", parts);
        o.addProperty("blood", Math.round(b.blood));
        o.addProperty("morphine", b.morphine);
        o.addProperty("temp", Diseases.bodyTemp(b));
        JsonArray sym = new JsonArray();
        for (String s : Diseases.symptoms(b)) sym.add(s);
        o.add("symptoms", sym);
        JsonArray dis = new JsonArray();
        for (var e : b.infections.entrySet()) {
            if (!e.getValue().diagnosed) continue;
            Diseases.Def d = Diseases.def(e.getKey());
            JsonObject j = new JsonObject();
            j.addProperty("id", e.getKey()); j.addProperty("name", d == null ? e.getKey() : d.name);
            j.addProperty("stage", e.getValue().stage + 1); j.addProperty("stages", d == null ? 0 : d.stages.size());
            j.addProperty("treated", e.getValue().treated > 0);
            dis.add(j);
        }
        o.add("diseases", dis);
        return o;
    }

    /** Constantes pour la télémétrie du site (fiche médicale). */
    public static void vitals(ServerPlayer p, JsonObject v) {
        BodyState b = body(p);
        JsonObject j = json(p, b, false);
        v.add("body", j.get("parts")); v.addProperty("blood", j.get("blood").getAsInt()); v.addProperty("temp", j.get("temp").getAsDouble());
        v.add("symptoms", j.get("symptoms")); v.add("diseases", j.get("diseases"));
        JsonArray all = new JsonArray();
        for (var e : b.infections.entrySet()) { JsonObject x = new JsonObject(); x.addProperty("id", e.getKey()); x.addProperty("stage", e.getValue().stage + 1); x.addProperty("diagnosed", e.getValue().diagnosed); all.add(x); }
        v.add("infections", all);   // vue admin (le site masque ce qui n'est pas diagnostiqué aux joueurs)
    }

    static float clamp(float v) { return Mth.clamp(v, 0, 1); }
}
