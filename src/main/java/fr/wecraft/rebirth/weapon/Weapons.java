package fr.wecraft.rebirth.weapon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModDataComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tir, rechargement, effets. Le client demande, le serveur vérifie cadence et munitions. */
public final class Weapons {
    private Weapons() {}

    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE, RebirthMod.id("bullet"));
    private static final Map<UUID, Long> LAST_SHOT = new HashMap<>();

    /* ------------------------------------------------------------ paquets */
    public record Fire() implements CustomPacketPayload {
        public static final Type<Fire> TYPE = new Type<>(RebirthMod.id("gun_fire"));
        public static final StreamCodec<ByteBuf, Fire> CODEC = StreamCodec.unit(new Fire());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Reload(boolean cycle) implements CustomPacketPayload {
        public static final Type<Reload> TYPE = new Type<>(RebirthMod.id("gun_reload"));
        public static final StreamCodec<ByteBuf, Reload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Reload::cycle, Reload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Recul envoyé au tireur. */
    public record Recoil(float pitch, float yaw) implements CustomPacketPayload {
        public static final Type<Recoil> TYPE = new Type<>(RebirthMod.id("gun_recoil"));
        public static final StreamCodec<ByteBuf, Recoil> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Recoil::pitch, ByteBufCodecs.FLOAT, Recoil::yaw, Recoil::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /* ------------------------------------------------------------ tir */
    public static void fire(ServerPlayer p) {
        ItemStack st = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(st.getItem() instanceof GunItem gi) || p.isSpectator() || fr.wecraft.rebirth.restraint.Restraint.restrained(p)) return;
        Guns.Gun g = gi.gun;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Long last = LAST_SHOT.get(p.getUUID());
        if (last != null && now - last < g.interval() - 1) return;
        if (p.getCooldowns().isOnCooldown(gi)) return; // rechargement en cours
        int mag = GunItem.mag(st);
        Guns.Ammo ammo = Guns.ammo(GunItem.loaded(st));
        if (mag <= 0 || ammo == null) {
            LAST_SHOT.put(p.getUUID(), now + 6);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), sound("gun.empty"), SoundSource.PLAYERS, 0.8f, 1f);
            p.displayClientMessage(Component.literal("Chargeur vide — R pour recharger").withStyle(ChatFormatting.RED), true);
            return;
        }
        LAST_SHOT.put(p.getUUID(), now);
        st.set(ModDataComponents.GUN_MAG.get(), mag - 1);
        fr.wecraft.rebirth.monde.Lois.tir(p);

        boolean aiming = p.isShiftKeyDown();
        int pellets = ammo.pellets() > 0 ? ammo.pellets() : g.pellets();
        float per = ammo.pelletDamage() > 0 ? ammo.pelletDamage() : (pellets > 1 ? g.damage() / pellets : g.damage());
        per *= ammo.dmgMul();
        float spread = g.spread() * ammo.spreadMul() * (aiming ? 0.45f : 1f) * (p.isSprinting() ? 1.8f : 1f);
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Map<LivingEntity, Float> hits = new HashMap<>();
        for (int i = 0; i < pellets; i++) {
            Vec3 dir = deviate(look, spread, p.getRandom());
            trace(level, p, eye, dir, g.range(), ammo, per, hits);
        }
        DamageSource src = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BULLET), p, p);
        boolean taser = g.id().equals("taser");
        for (Map.Entry<LivingEntity, Float> e : hits.entrySet()) {
            LivingEntity t = e.getKey();
            t.invulnerableTime = 0;
            t.hurt(src, e.getValue());
            if (taser) {
                // dards : décharge visible le long des fils, puis la cible tombe, paralysée
                Vec3 to = t.getBoundingBox().getCenter(), from = eye.add(look.scale(0.8));
                for (int k = 1; k <= 12; k++) {
                    Vec3 q = from.add(to.subtract(from).scale(k / 12.0));
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0.0);
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 14, 0.25, 0.4, 0.25, 0.2);
                int ticks = fr.wecraft.rebirth.RebirthConfig.TASER_STUN_SECONDS.get() * 20;
                if (t instanceof ServerPlayer tp) fr.wecraft.rebirth.restraint.Restraint.stun(tp, ticks);
                else {
                    t.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
                    t.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, ticks, 4, false, false));
                }
            }
        }
        // bouche du canon : éclair et fumée, son
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 muzzle = eye.add(look.scale(1.1)).add(right.scale(0.28)).add(0, -0.22, 0);
        Vec3 m2 = muzzle.add(look.scale(0.08));
        boolean energy = g.sound().equals("blaster");
        if (energy) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, m2.x, m2.y, m2.z, 6, 0.03, 0.03, 0.03, 0.05);
            level.sendParticles(ParticleTypes.GLOW, m2.x, m2.y, m2.z, 2, 0.02, 0.02, 0.02, 0.0);
        } else {
        level.sendParticles(fr.wecraft.rebirth.registry.ModParticles.MUZZLE_FLASH.get(), m2.x, m2.y, m2.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, g.sound().equals("shotgun") || g.sound().equals("sniper") ? 6 : 3, 0.03, 0.03, 0.03, 0.012);
        level.sendParticles(ParticleTypes.SMALL_FLAME, m2.x, m2.y, m2.z, 1, 0.01, 0.01, 0.01, 0.002);
        // douille éjectée à droite (le fusil à pompe et le fusil de précision éjectent au réarmement)
        Vec3 port = eye.add(look.scale(0.55)).add(right.scale(0.3)).add(0, -0.2, 0);
        Vec3 ej = right.scale(0.18).add(0, 0.16, 0).add(look.scale(-0.04));
        level.sendParticles(fr.wecraft.rebirth.registry.ModParticles.SHELL_CASING.get(), port.x, port.y, port.z, 0, ej.x, ej.y, ej.z, 1.0);
        }
        float pitch = 0.94f + p.getRandom().nextFloat() * 0.12f;
        level.playSound(null, p.getX(), p.getY(), p.getZ(), sound("gun." + g.sound()), SoundSource.PLAYERS, g.sound().equals("sniper") ? 4f : 3f, pitch);
        if (g.sound().equals("shotgun") || g.sound().equals("sniper"))
            level.playSound(null, p.getX(), p.getY(), p.getZ(), sound("gun.bolt"), SoundSource.PLAYERS, 0.7f, g.sound().equals("sniper") ? 0.9f : 1.1f);
        // Au-delà de 48 blocs : écho lointain, assourdi
        net.minecraft.sounds.SoundEvent farS = sound("gun." + g.sound() + ".far");
        if (farS != null) for (ServerPlayer o : level.players()) {
            double d2 = o.distanceToSqr(p);
            if (o == p || d2 < 48 * 48 || d2 > 256 * 256) continue;
            o.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(farS), SoundSource.PLAYERS,
                    p.getX(), p.getY(), p.getZ(), 6f, pitch, p.getRandom().nextLong()));
        }
        float kick = g.recoil() * (aiming ? 0.7f : 1f);
        PacketDistributor.sendToPlayer(p, new Recoil(kick, (p.getRandom().nextFloat() - 0.5f) * kick * 0.5f));
        p.displayClientMessage(Component.literal((mag - 1) + " / " + g.mag() + " · " + ammo.label()).withStyle(mag - 1 <= g.mag() / 5 ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
    }

    private static Vec3 deviate(Vec3 look, float deg, net.minecraft.util.RandomSource r) {
        if (deg <= 0) return look;
        double rad = Math.toRadians(deg);
        return look.add(r.nextGaussian() * rad * 0.5, r.nextGaussian() * rad * 0.5, r.nextGaussian() * rad * 0.5).normalize();
    }

    private static void trace(ServerLevel level, ServerPlayer p, Vec3 from, Vec3 dir, double range, Guns.Ammo ammo, float dmg, Map<LivingEntity, Float> hits) {
        Vec3 to = from.add(dir.scale(range));
        int pierced = 0;
        for (int step = 0; step < 3; step++) {
            BlockHitResult bh = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = bh.getType() == HitResult.Type.MISS ? to : bh.getLocation();
            final Vec3 start = from;
            EntityHitResult eh = ProjectileUtil.getEntityHitResult(level, p, start, end, new AABB(start, end).inflate(1.0),
                    e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator() && e != p, 0.0f);
            tracer(level, start, eh != null ? eh.getLocation() : end);
            if (eh != null && eh.getEntity() instanceof LivingEntity t) {
                hits.merge(t, dmg, Float::sum);
                Vec3 h = eh.getLocation();
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, h.x, h.y, h.z, 2, 0.1, 0.1, 0.1, 0.1);
                if (ammo.pierce() && pierced++ == 0) { from = h.add(dir.scale(0.6)); dmg *= 0.6f; continue; }
                return;
            }
            if (bh.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = bh.getBlockPos();
                BlockState bs = level.getBlockState(pos);
                Vec3 h = bh.getLocation();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bs), h.x, h.y, h.z, 6, 0.05, 0.05, 0.05, 0.15);
                level.sendParticles(ParticleTypes.SMOKE, h.x, h.y, h.z, 2, 0.02, 0.02, 0.02, 0.01);
                if (bs.getSoundType(level, pos, p) == net.minecraft.world.level.block.SoundType.METAL || bs.getSoundType(level, pos, p) == net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, h.x, h.y, h.z, 4, 0.02, 0.02, 0.02, 0.25);
                level.playSound(null, h.x, h.y, h.z, bs.getSoundType(level, pos, p).getHitSound(), SoundSource.BLOCKS, 0.7f, 1.4f);
                fr.wecraft.rebirth.fire.Incendies.balle(level, pos, pos.relative(bh.getDirection()), p);
                boolean glass = bs.is(Tags.Blocks.GLASS_BLOCKS) || bs.is(Tags.Blocks.GLASS_PANES);
                if (glass && !fr.wecraft.rebirth.zone.Protected.at(level, pos) && !ammo.frangible() && RebirthConfig.BULLETS_BREAK_GLASS.get()) {
                    level.destroyBlock(pos, false, p);
                    if (ammo.pierce()) { from = h.add(dir.scale(0.3)); continue; }
                }
            }
            return;
        }
    }

    private static void tracer(ServerLevel level, Vec3 a, Vec3 b) {
        double d = a.distanceTo(b);
        for (double k = 1.6; k < Math.min(d, 70); k += 1.2) {
            Vec3 q = a.add(b.subtract(a).scale(k / d));
            level.sendParticles(fr.wecraft.rebirth.registry.ModParticles.TRACER.get(), q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    /* ------------------------------------------------------------ rechargement */
    public static void reload(ServerPlayer p, boolean cycle) {
        ItemStack st = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(st.getItem() instanceof GunItem gi)) return;
        Guns.Gun g = gi.gun;
        if (p.getCooldowns().isOnCooldown(gi)) return;
        List<Guns.Ammo> kinds = Guns.ammoFor(g.caliber());
        String cur = GunItem.loaded(st);
        int mag = GunItem.mag(st);
        String want = cur;
        if (cycle || cur.isEmpty() || count(p, cur) == 0 && mag == 0) {
            int start = Math.max(0, indexOf(kinds, cur));
            want = "";
            for (int k = cycle ? 1 : 0; k <= kinds.size(); k++) {
                Guns.Ammo a = kinds.get((start + k) % kinds.size());
                if (count(p, a.id()) > 0 && (!cycle || !a.id().equals(cur))) { want = a.id(); break; }
            }
            if (want.isEmpty()) { p.displayClientMessage(Component.literal(cycle ? "Pas d'autre munition " + Guns.caliberLabel(g.caliber()) + " sur vous." : "Aucune munition " + Guns.caliberLabel(g.caliber()) + " sur vous.").withStyle(ChatFormatting.RED), true); return; }
        }
        if (!want.equals(cur) && mag > 0) { give(p, cur, mag); mag = 0; }
        int need = g.mag() - mag;
        if (need <= 0) { p.displayClientMessage(Component.literal("Chargeur plein.").withStyle(ChatFormatting.GRAY), true); return; }
        int got = take(p, want, need);
        if (got <= 0) { p.displayClientMessage(Component.literal("Aucune munition " + Guns.caliberLabel(g.caliber()) + " sur vous.").withStyle(ChatFormatting.RED), true); return; }
        st.set(ModDataComponents.GUN_AMMO.get(), want);
        st.set(ModDataComponents.GUN_MAG.get(), mag + got);
        p.getCooldowns().addCooldown(gi, g.reload());
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), sound("gun.reload"), SoundSource.PLAYERS, 0.9f, g.reload() > 55 ? 0.85f : 1.05f);
        Guns.Ammo a = Guns.ammo(want);
        p.displayClientMessage(Component.literal("Rechargé : " + (mag + got) + " / " + g.mag() + (a != null ? " · " + a.label() : "")).withStyle(ChatFormatting.AQUA), true);
    }

    private static int indexOf(List<Guns.Ammo> l, String id) { for (int i = 0; i < l.size(); i++) if (l.get(i).id().equals(id)) return i; return -1; }

    private static int count(ServerPlayer p, String id) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof AmmoItem a && a.ammo.id().equals(id)) n += s.getCount();
        return n;
    }

    private static int take(ServerPlayer p, String id, int n) {
        int got = 0;
        for (ItemStack s : p.getInventory().items) {
            if (got >= n) break;
            if (s.getItem() instanceof AmmoItem a && a.ammo.id().equals(id)) { int k = Math.min(n - got, s.getCount()); s.shrink(k); got += k; }
        }
        return got;
    }

    private static void give(ServerPlayer p, String id, int n) {
        var it = WeaponItems.AMMO.get(id);
        if (it == null || n <= 0) return;
        ItemStack s = new ItemStack(it.get(), n);
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    static SoundEvent sound(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(RebirthMod.id(name));
    }

    public static void forget(UUID id) { LAST_SHOT.remove(id); }
}
