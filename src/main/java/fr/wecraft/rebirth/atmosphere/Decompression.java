package fr.wecraft.rebirth.atmosphere;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.safeline.Safeline;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Décompression explosive : quand une pièce pressurisée s'ouvre brutalement sur le vide, l'air s'échappe en
 * quelques secondes par les trous, en emportant tout ce qui n'est pas attaché (câble SAFELINE, laisse).
 * Visible (jets de vapeur vers les trous, panache dehors) et audible.
 */
public final class Decompression {
    private static final Map<ResourceKey<Level>, List<Event>> EVENTS = new HashMap<>();
    /** Nombre de décompressions déclenchées depuis le démarrage (tests). */
    public static int started;

    private static final class Event {
        final Compartment compartment;
        final LongSet cells;
        final LongArrayList cellList;
        final List<BlockPos> holes;
        final List<Vec3> outward;
        final AABB bounds;
        final double outsideKPa;
        final Set<UUID> caught = new HashSet<>();
        int age;

        Event(Compartment c, List<BlockPos> holes, List<Vec3> outward, double outsideKPa) {
            this.compartment = c;
            this.cells = new LongOpenHashSet(c.positions);
            this.cellList = new LongArrayList(c.positions);
            this.holes = holes;
            this.outward = outward;
            this.outsideKPa = outsideKPa;
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
            int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (long l : cellList) {
                int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
                x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z);
                x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z);
            }
            this.bounds = new AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1).inflate(2.0);
        }
    }

    /** Appelé quand une pièce étanche vient de s'ouvrir sur l'extérieur. */
    public static void start(ServerLevel level, Compartment c, List<BlockPos> holes, List<Vec3> outward) {
        if (holes.isEmpty()) return;
        double outside = CompartmentManager.ambientGas(level, 1.0).pressureKPa(1.0);
        double p = c.pressureKPa();
        if (p - outside < RebirthConfig.DECOMPRESSION_MIN_DELTA_KPA.get()) return;
        if (!WorldFlags.get(level.getServer()).decompression()) return; // désactivée par /rebirth decompression off
        Event e = new Event(c, holes, outward, outside);
        EVENTS.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(e);
        started++;
        RebirthMod.LOGGER.info("Décompression explosive : {} kPa, {} trou(s), {} m³", String.format(java.util.Locale.ROOT, "%.1f", p),
                holes.size(), c.volume());

        for (int i = 0; i < Math.min(4, holes.size()); i++) {
            Vec3 h = Vec3.atCenterOf(holes.get(i));
            level.playSound(null, h.x, h.y, h.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2.0f, 0.5f);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 3.0f, 0.5f);
            level.sendParticles(ParticleTypes.EXPLOSION, h.x, h.y, h.z, 2, 0.3, 0.3, 0.3, 0.0);
        }
        for (Player pl : level.getEntitiesOfClass(Player.class, e.bounds)) {
            pl.displayClientMessage(Component.translatable("info.rebirth.decompression.alarm").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        }
    }

    public static boolean active(ServerLevel level) {
        List<Event> list = EVENTS.get(level.dimension());
        return list != null && !list.isEmpty();
    }

    public static void clearAll() {
        EVENTS.clear();
    }

    public static void tick(ServerLevel level) {
        List<Event> list = EVENTS.get(level.dimension());
        if (list == null || list.isEmpty()) return;
        CompartmentManager manager = CompartmentManager.get(level);
        Iterator<Event> it = list.iterator();
        while (it.hasNext()) {
            Event e = it.next();
            if (!tickEvent(level, manager, e)) it.remove();
        }
    }

    /** @return faux quand l'événement est terminé. */
    private static boolean tickEvent(ServerLevel level, CompartmentManager manager, Event e) {
        e.age++;
        Compartment c = e.compartment;
        boolean open = c.status == Compartment.Status.BREACHED && manager.all().contains(c);

        // 1. L'air s'échappe très vite (demi-vie configurable, ~0,6 s)
        if (open) {
            double k = 1.0 - Math.exp(-1.0 / (20.0 * CompartmentManager.leakTau(c)));
            GasMix ambient = CompartmentManager.ambientGas(level, c.volume());
            for (Substance s : Substance.VALUES) c.gas.set(s, c.gas.get(s) + (ambient.get(s) - c.gas.get(s)) * k);
            manager.setDirty();
        }
        double frac = open ? Mth.clamp((c.pressureKPa() - e.outsideKPa) / Gas.STD_TOTAL_KPA, 0, 1) : 0;
        double speed = RebirthConfig.DECOMPRESSION_MAX_SPEED.get() * Math.max(frac, 0.25);

        // 2. Particules : l'air de la pièce file vers les trous, panache à l'extérieur
        if (frac > 0.01) {
            int n = (int) Math.min(90, 12 + e.cellList.size() / 8.0);
            n = Math.max(2, (int) (n * Math.sqrt(frac)));
            for (int i = 0; i < n; i++) {
                long cell = e.cellList.getLong(level.random.nextInt(e.cellList.size()));
                Vec3 p = new Vec3(BlockPos.getX(cell) + level.random.nextDouble(), BlockPos.getY(cell) + level.random.nextDouble(),
                        BlockPos.getZ(cell) + level.random.nextDouble());
                int h = nearestHole(e, p);
                Vec3 d = Vec3.atCenterOf(e.holes.get(h)).subtract(p).normalize().scale(0.4 + 0.8 * frac);
                level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, d.x, d.y, d.z, 1.0);
            }
            for (int i = 0; i < Math.min(8, e.holes.size()); i++) {
                Vec3 h = Vec3.atCenterOf(e.holes.get(i));
                Vec3 o = e.outward.get(i).scale(0.6 + 1.4 * frac);
                for (int j = 0; j < 7; j++) {
                    level.sendParticles(ParticleTypes.CLOUD, h.x + (level.random.nextDouble() - 0.5) * 0.6, h.y + (level.random.nextDouble() - 0.5) * 0.6,
                            h.z + (level.random.nextDouble() - 0.5) * 0.6, 0, o.x, o.y, o.z, 1.0);
                }
                if (e.age % 2 == 0) level.sendParticles(ParticleTypes.POOF, h.x, h.y, h.z, 0, o.x, o.y, o.z, 1.0);
                // Jet de gaz qui gèle en sortant (vapeur blanche longue)
                Vec3 jet = e.outward.get(i).scale(1.6 + 2.4 * frac);
                level.sendParticles(ParticleTypes.WHITE_SMOKE, h.x, h.y, h.z, 0, jet.x, jet.y, jet.z, 1.0);
                if (frac > 0.3) level.sendParticles(ParticleTypes.SNOWFLAKE, h.x, h.y, h.z, 0, jet.x * 0.7, jet.y * 0.7, jet.z * 0.7, 1.0);
            }
            if (e.age % 10 == 1) {
                Vec3 h = Vec3.atCenterOf(e.holes.get(0));
                level.playSound(null, h.x, h.y, h.z, SoundEvents.ELYTRA_FLYING, SoundSource.BLOCKS, (float) (0.5 + 2.5 * frac), 1.3f);
            }
        }

        // 3. Aspiration des entités
        if (frac > 0.02 || !e.caught.isEmpty()) {
            Set<Entity> targets = new HashSet<>(level.getEntities((Entity) null, e.bounds, ent -> affected(ent)));
            for (UUID id : e.caught) {
                Entity ent = level.getEntity(id);
                if (ent != null && affected(ent)) targets.add(ent);
            }
            for (Entity ent : targets) pull(e, ent, frac, speed);
        }
        return e.age < 20 * 20 && (frac > 0.005 || !e.caught.isEmpty()) && (open || e.age < 2);
    }

    private static boolean affected(Entity e) {
        if (!e.isAlive() || e.isSpectator() || e.isPassenger()) return false;
        if (e instanceof Player p && p.isCreative() && !RebirthConfig.DECOMPRESSION_AFFECTS_CREATIVE.get()) return false;
        if (e instanceof Mob m && m.isLeashed()) return false; // tenu en laisse : il résiste
        return true;
    }

    private static int nearestHole(Event e, Vec3 p) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < e.holes.size(); i++) {
            double d = Vec3.atCenterOf(e.holes.get(i)).distanceToSqr(p);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    private static void pull(Event e, Entity ent, double frac, double speed) {
        Vec3 center = ent.getBoundingBox().getCenter();
        int i = nearestHole(e, center);
        Vec3 hc = Vec3.atCenterOf(e.holes.get(i));
        Vec3 o = e.outward.get(i);
        double along = center.subtract(hc).dot(o);
        boolean inside = e.cells.contains(BlockPos.containing(center).asLong());
        boolean caught = e.caught.contains(ent.getUUID());
        if (!caught && !inside && center.distanceTo(hc) > 1.5) return;
        if (along > 6.0) {
            // Expulsé : il continue sur sa lancée (apesanteur), on le relâche
            e.caught.remove(ent.getUUID());
            return;
        }
        if (frac <= 0.02 && (!caught || Safeline.isTethered(ent))) {
            e.caught.remove(ent.getUUID());
            return;
        }

        Vec3 toHole = hc.subtract(center);
        double dist = toHole.length();
        // Écart latéral par rapport à l'axe du trou : on recentre pour que l'entité passe dans l'ouverture
        Vec3 lateral = toHole.subtract(o.scale(toHole.dot(o)));
        Vec3 dir;
        if (along > -0.6 || dist < 1.0) {
            dir = o.add(lateral.scale(2.5)).normalize();
        } else {
            // On vise le trou ; en s'en approchant, on s'aligne sur l'axe de sortie
            double w = Mth.clamp(1.0 - dist / 3.0, 0, 1);
            dir = toHole.normalize().scale(1 - w).add(o.add(lateral.scale(2.5)).normalize().scale(w)).normalize();
        }
        Vec3 v = ent.getDeltaMovement();
        Vec3 target = dir.scale(speed);
        ent.setDeltaMovement(v.add(target.subtract(v).scale(0.6)));
        ent.hurtMarked = true;
        ent.fallDistance = 0;
        if (ent instanceof ServerPlayer p && p.getAbilities().flying) {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
        e.caught.add(ent.getUUID());
        // Câble SAFELINE : retenu au bout du câble
        if (Safeline.isTethered(ent)) Safeline.constrain(ent);
    }

    private Decompression() {}
}
