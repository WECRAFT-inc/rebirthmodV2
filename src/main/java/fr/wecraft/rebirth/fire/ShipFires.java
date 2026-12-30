package fr.wecraft.rebirth.fire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Incendies à bord. Un foyer brûle l'O₂ de sa pièce et rejette autant de CO₂ ; il s'éteint quand l'oxygène manque
 * (moins de 10 kPa d'O₂ ou moins de 15 % d'O₂ dans l'air : pièce vidée, noyée à l'azote) ou sous l'extincteur.
 * Tant qu'il a de l'air, il s'étend lentement dans la pièce.
 */
public final class ShipFires {
    private ShipFires() {}

    /** O₂ brûlé par foyer et par seconde (mol). */
    public static final double BURN_MOL_PER_SECOND = 0.45;
    public static final double MIN_O2_KPA = 10, MIN_O2_FRACTION = 0.15;
    public static final int MAX_PER_ROOM = 64;
    /** Chance par seconde qu'un foyer en allume un autre à côté. */
    public static final float SPREAD_CHANCE = 0.22f;
    /** Secondes de feu au contact pour qu'un bloc de coque cède (s'il est sous pression). */
    public static final int HULL_FAIL_SECONDS = 150;
    /** Chaleur accumulée par bloc de coque (secondes de feu au contact). */
    private static final Map<ResourceKey<Level>, Map<Long, Integer>> HEAT = new HashMap<>();

    /** Foyers connus, par dimension (positions empaquetées). */
    private static final Map<ResourceKey<Level>, Set<Long>> ACTIVE = new HashMap<>();
    /** Dernière détection d'un incendie par pièce (temps de jeu). */
    private static final Map<Compartment, Long> DETECTED = new WeakHashMap<>();
    /** Extinction automatique demandée (Meridian) jusqu'à ce temps de jeu. */
    private static final Map<Compartment, Long> SUPPRESS = new WeakHashMap<>();
    /** Pièces équipées d'un diffuseur anti-incendie (dernier signe de vie). */
    private static final Map<Compartment, Long> SUPPRESSORS = new WeakHashMap<>();

    static void track(Level level, BlockPos pos) { ACTIVE.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.asLong()); }

    static void untrack(Level level, BlockPos pos) {
        Set<Long> s = ACTIVE.get(level.dimension());
        if (s != null) s.remove(pos.asLong());
    }

    public static boolean isFire(BlockState s) {
        return s.is(ModBlocks.SHIP_FIRE.get()) || s.getBlock() instanceof BaseFireBlock;
    }

    /** L'air de cette pièce entretient-il une flamme ? */
    public static boolean canBurn(ServerLevel level, @Nullable Compartment c) {
        if (c == null) return !CompartmentManager.isVacuumDimension(level);
        if (c.status() == Compartment.Status.BREACHED) return false;
        return c.o2KPa() >= MIN_O2_KPA && c.gas().fraction(Substance.O2) >= MIN_O2_FRACTION;
    }

    /** Une seconde de combustion d'un foyer. Renvoie faux s'il s'est éteint. */
    static boolean burn(ServerLevel level, BlockPos pos, RandomSource rnd) {
        track(level, pos);
        CompartmentManager cm = CompartmentManager.get(level);
        Compartment c = cm.at(pos);
        if (!canBurn(level, c)) {
            extinguish(level, pos, false);
            return false;
        }
        if (c != null) {
            GasHolder h = Holders.compartment(c, cm);
            double took = h.gas().take(Substance.O2, BURN_MOL_PER_SECOND);
            h.gas().add(Substance.CO2, took);
            h.changed();
            fr.wecraft.rebirth.atmosphere.Thermal.addJoules(c, 45_000); // un foyer ≈ 45 kW
        } else if (rnd.nextFloat() < 0.04) {
            // En plein air (planète), sans pièce : le foyer finit par s'éteindre de lui-même.
            extinguish(level, pos, false);
            return false;
        }
        // Propagation dans la même pièce, sur n'importe quel sol (câbles, isolants, mobilier : un vaisseau brûle aussi sans bois)
        if (rnd.nextFloat() < SPREAD_CHANCE && (c == null || count(level, c) < MAX_PER_ROOM)) {
            for (int k = 0; k < 3; k++) {
                BlockPos n = pos.offset(rnd.nextInt(5) - 2, rnd.nextInt(3) - 1, rnd.nextInt(5) - 2);
                if (cm.at(n) == c && tryIgnite(level, n)) break;
            }
        }
        // La suie noircit le sol sous le foyer et les parois voisines (visible jusqu'à réparation)
        {
            var sc = fr.wecraft.rebirth.damage.Scorch.get(level.getServer());
            if (rnd.nextFloat() < 0.35f) sc.scorch(level, pos.below(), 1);
            if (rnd.nextFloat() < 0.30f) sc.scorch(level, pos.offset(rnd.nextInt(3) - 1, rnd.nextInt(3) - 1, rnd.nextInt(3) - 1), 1);
            if (rnd.nextFloat() < 0.15f) sc.scorch(level, pos.offset(rnd.nextInt(5) - 2, rnd.nextInt(4), rnd.nextInt(5) - 2), 1);
        }
        // La chaleur fragilise la coque autour du foyer
        if (c != null) heatHull(level, cm, c, pos, rnd);
        // …et grille les machines collées au foyer
        if (rnd.nextFloat() < 0.02) {
            BlockPos n = pos.relative(Direction.getRandom(rnd));
            if (level.getBlockEntity(n) instanceof fr.wecraft.rebirth.power.PowerNode)
                fr.wecraft.rebirth.damage.Damage.get(level.getServer()).panne(level, level.getBlockEntity(n) instanceof fr.wecraft.rebirth.giant.GiantPartBlockEntity gp && gp.core() != null ? gp.core() : n, "incendie");
        }
        // Les blocs inflammables voisins prennent feu (feu classique)
        if (rnd.nextFloat() < 0.06) for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            BlockState ns = level.getBlockState(n);
            if (ns.isFlammable(level, n, d.getOpposite())) {
                BlockPos air = n.above();
                if (level.isEmptyBlock(air)) level.setBlockAndUpdate(air, BaseFireBlock.getState(level, air));
                break;
            }
        }
        return true;
    }

    /** Allume un foyer à cette position si c'est possible (air, sol solide). */
    public static boolean tryIgnite(ServerLevel level, BlockPos pos) {
        if (!level.isEmptyBlock(pos)) return false;
        BlockState fire = ModBlocks.SHIP_FIRE.get().defaultBlockState();
        if (!fire.canSurvive(level, pos)) return false;
        level.setBlockAndUpdate(pos, fire);
        return true;
    }

    public static void extinguish(ServerLevel level, BlockPos pos, boolean hiss) {
        BlockState s = level.getBlockState(pos);
        if (!isFire(s)) return;
        level.removeBlock(pos, false);
        untrack(level, pos);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.01);
        if (hiss) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.4f);
    }

    /** Foyers de cette pièce. */
    public static List<BlockPos> fires(ServerLevel level, Compartment c) {
        List<BlockPos> out = new ArrayList<>();
        Set<Long> s = ACTIVE.get(level.dimension());
        if (s == null) return out;
        CompartmentManager cm = CompartmentManager.get(level);
        for (long l : new ArrayList<>(s)) {
            BlockPos p = BlockPos.of(l);
            if (!level.isLoaded(p)) continue;
            if (!isFire(level.getBlockState(p))) { s.remove(l); continue; }
            if (cm.at(p) == c) out.add(p);
        }
        return out;
    }

    static int count(ServerLevel level, Compartment c) { return fires(level, c).size(); }

    /** Pièces où brûle au moins un foyer, et combien. */
    static Map<Compartment, Integer> pieces(ServerLevel level) {
        Set<Long> s = ACTIVE.get(level.dimension());
        if (s == null || s.isEmpty()) return Map.of();
        Map<Compartment, Integer> out = new HashMap<>();
        CompartmentManager cm = CompartmentManager.get(level);
        for (long l : new ArrayList<>(s)) {
            BlockPos p = BlockPos.of(l);
            if (!level.isLoaded(p)) continue;
            if (!isFire(level.getBlockState(p))) { s.remove(l); continue; }
            Compartment c = cm.at(p);
            if (c != null) out.merge(c, 1, Integer::sum);
        }
        return out;
    }

    /** Foyers proches (rayon r), dans la pièce donnée si elle n'est pas nulle. */
    public static List<BlockPos> near(ServerLevel level, BlockPos at, int r, @Nullable Compartment c) {
        List<BlockPos> out = new ArrayList<>();
        Set<Long> s = ACTIVE.get(level.dimension());
        if (s == null) return out;
        CompartmentManager cm = CompartmentManager.get(level);
        for (long l : new ArrayList<>(s)) {
            BlockPos p = BlockPos.of(l);
            if (Math.abs(p.getX() - at.getX()) > r || Math.abs(p.getY() - at.getY()) > r || Math.abs(p.getZ() - at.getZ()) > r) continue;
            if (!level.isLoaded(p) || !isFire(level.getBlockState(p))) { s.remove(l); continue; }
            if (c == null || cm.at(p) == c) out.add(p);
        }
        return out;
    }

    /** Feu classique (bois, laine…) dans un cube de rayon r. */
    static boolean vanillaFireNear(ServerLevel level, BlockPos at, int r) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r)))
            if (level.getBlockState(p).getBlock() instanceof BaseFireBlock) return true;
        return false;
    }

    /** Déclenche un incendie dans une pièce (avarie du Meridian) : n foyers posés au sol, au hasard. */
    public static int ignite(ServerLevel level, Compartment c, int n) {
        LongArrayList cells = new LongArrayList(c.cells());
        if (cells.isEmpty()) return 0;
        RandomSource rnd = level.getRandom();
        int lit = 0;
        for (int tries = 0; tries < 400 && lit < n; tries++) {
            BlockPos p = BlockPos.of(cells.getLong(rnd.nextInt(cells.size())));
            // descendre jusqu'au sol de la pièce
            for (int k = 0; k < 8 && level.isEmptyBlock(p.below()) && c.cells().contains(p.below().asLong()); k++) p = p.below();
            if (tryIgnite(level, p)) lit++;
        }
        return lit;
    }

    /** Éteint tout le feu d'une pièce (fin d'avarie, commande admin). */
    public static int extinguishRoom(ServerLevel level, Compartment c) {
        int n = 0;
        for (BlockPos p : fires(level, c)) { extinguish(level, p, true); n++; }
        for (long l : c.cells()) {
            BlockPos p = BlockPos.of(l);
            if (level.getBlockState(p).getBlock() instanceof BaseFireBlock) { level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()); n++; }
        }
        return n;
    }

    /* --------------------------------------------------------- détection / extinction */

    static void detected(Compartment c, long now) { DETECTED.put(c, now); }

    /** Un détecteur de cette pièce voit-il un feu (dans les 3 dernières secondes) ? */
    public static boolean burning(Compartment c, long now) {
        Long t = DETECTED.get(c);
        return t != null && now - t < 60;
    }

    public static void suppress(Compartment c, long until) { SUPPRESS.put(c, until); }
    static void stopSuppress(Compartment c) { SUPPRESS.remove(c); }
    static boolean seen(Compartment c, long now) { return burning(c, now); }

    public static boolean suppressing(Compartment c, long now) {
        Long t = SUPPRESS.get(c);
        return t != null && now < t;
    }

    static void suppressorAlive(Compartment c, long now) { SUPPRESSORS.put(c, now); }

    public static boolean hasSuppressor(Compartment c, long now) {
        Long t = SUPPRESSORS.get(c);
        return t != null && now - t < 100;
    }

    /** La pièce touchée par un appareil fixé sur une paroi (face avant tournée vers elle). */
    @Nullable
    static Compartment roomOf(ServerLevel level, BlockPos pos, Direction facing) {
        CompartmentManager cm = CompartmentManager.get(level);
        Compartment c = cm.at(pos.relative(facing));
        if (c == null) c = cm.at(pos);
        if (c == null) c = cm.adjacentTo(pos);
        return c;
    }

    /* --------------------------------------------------------- coque fragilisée */

    /**
     * Un bloc est « de coque » s'il touche à la fois la pièce et l'extérieur (vide spatial) : un vide hors de toute pièce.
     * Le feu qui dure contre ce bloc l'échauffe ; au bout de HULL_FAIL_SECONDS il se fissure (fumée, craquements),
     * puis cède sous la différence de pression : la pièce est percée.
     */
    private static void heatHull(ServerLevel level, CompartmentManager cm, Compartment c, BlockPos fire, RandomSource rnd) {
        if (!CompartmentManager.isVacuumDimension(level)) return;
        Map<Long, Integer> heat = HEAT.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        for (BlockPos b : BlockPos.betweenClosed(fire.offset(-1, -1, -1), fire.offset(1, 1, 1))) {
            BlockState bs = level.getBlockState(b);
            if (bs.isAir() || isFire(bs) || bs.getDestroySpeed(level, b) < 0) continue;
            if (!touchesSpace(level, cm, b)) continue;
            long key = b.asLong();
            int h = heat.merge(key, 1, Integer::sum);
            if (h > HULL_FAIL_SECONDS * 0.6 && rnd.nextFloat() < 0.15) {
                level.sendParticles(ParticleTypes.SMOKE, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0.01);
                level.playSound(null, b, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.15f, 0.5f + rnd.nextFloat() * 0.2f);
            }
            if (h >= HULL_FAIL_SECONDS && c.pressureKPa() > 20) {
                heat.remove(key);
                if (fr.wecraft.rebirth.zone.Protected.at(level, b)) return;
                level.destroyBlock(b.immutable(), false);
                level.playSound(null, b, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, 1.4f);
                level.sendParticles(ParticleTypes.EXPLOSION, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 1, 0, 0, 0, 0);
                return;
            }
        }
    }

    private static boolean touchesSpace(ServerLevel level, CompartmentManager cm, BlockPos b) {
        for (Direction d : Direction.values()) {
            BlockPos n = b.relative(d);
            if (level.isEmptyBlock(n) && cm.at(n) == null) return true;
        }
        return false;
    }

    /** Un bloc remplacé (réparation) repart à froid. */
    public static void cool(Level level, BlockPos pos) {
        Map<Long, Integer> heat = HEAT.get(level.dimension());
        if (heat != null) heat.remove(pos.asLong());
    }
}
