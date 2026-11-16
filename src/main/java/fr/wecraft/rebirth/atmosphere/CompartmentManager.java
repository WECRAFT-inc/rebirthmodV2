package fr.wecraft.rebirth.atmosphere;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.VentBlock;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Gère tous les compartiments d'une dimension : détection par flood-fill depuis les bouches de
 * ventilation, fusion/séparation des pièces, brèches, évolution des gaz et de la gravité.
 */
public class CompartmentManager extends SavedData {
    private static final String DATA_NAME = "rebirth_compartments";

    private final Map<UUID, Compartment> compartments = new HashMap<>();
    private final Long2ObjectMap<Compartment> byVent = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectMap<Compartment> byPos = new Long2ObjectOpenHashMap<>();
    private final Set<Compartment> dirtyQueue = new LinkedHashSet<>();

    public static CompartmentManager get(ServerLevel level) {
        CompartmentManager m = level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CompartmentManager::new, CompartmentManager::load, null), DATA_NAME);
        m.level = level;
        return m;
    }

    /** Dimension de ce gestionnaire (pour les navettes Sable). */
    private transient ServerLevel level;
    /** Vrai dès qu'une bouche se trouve sur une navette (Create Aeronautics / Sable). */
    private transient boolean shipVents;

    // ------------------------------------------------------------------ Requêtes

    @Nullable
    public Compartment at(BlockPos pos) {
        Compartment c = byPos.get(pos.asLong());
        if (c != null || !shipVents || level == null) return c;
        // Un joueur à bord d'une navette est dans le monde, les blocs de la navette sont dans sa parcelle : on projette.
        return fr.wecraft.rebirth.nav.SableCompat.inShips(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), p -> byPos.get(p.asLong()));
    }

    /** Compartiment touchant une machine (sur une de ses 6 faces). */
    @Nullable
    public Compartment adjacentTo(BlockPos pos) {
        Compartment c = byPos.get(pos.asLong());
        if (c != null) return c;
        for (Direction d : Direction.values()) {
            c = byPos.get(pos.relative(d).asLong());
            if (c != null) return c;
        }
        return null;
    }

    @Nullable
    public Compartment byVent(BlockPos ventPos) {
        return byVent.get(ventPos.asLong());
    }

    /** Une case d'air qui borde une pièce percée sans en faire partie : un trou dans sa paroi (à colmater). */
    public boolean isBreachHole(BlockPos pos) {
        for (Compartment c : compartments.values()) {
            if (c.status != Compartment.Status.BREACHED || c.positions.isEmpty() || c.positions.contains(pos.asLong())) continue;
            for (Direction d : Direction.values()) if (c.positions.contains(pos.relative(d).asLong())) return true;
        }
        return false;
    }

    public Collection<Compartment> all() {
        return Collections.unmodifiableCollection(compartments.values());
    }

    // ------------------------------------------------------------------ Bouches de ventilation

    public void registerVent(BlockPos pos) {
        long key = pos.asLong();
        Compartment c = byVent.get(key);
        if (c == null) {
            c = new Compartment(UUID.randomUUID());
            c.vents.add(key);
            compartments.put(c.id, c);
            byVent.put(key, c);
            setDirty();
        }
        markDirty(c);
    }

    public void removeVent(BlockPos pos) {
        long key = pos.asLong();
        Compartment c = byVent.remove(key);
        if (c == null) return;
        c.vents.remove(key);
        if (c.vents.isEmpty()) {
            deleteCompartment(c);
        } else {
            markDirty(c);
        }
        setDirty();
    }

    // ------------------------------------------------------------------ Invalidation

    /** Appelé quand un bloc change : re-scanne les compartiments concernés. */
    public void onBlockChanged(BlockPos pos) {
        Compartment c = byPos.get(pos.asLong());
        if (c != null) markDirty(c);
        for (Direction d : Direction.values()) {
            c = byPos.get(pos.relative(d).asLong());
            if (c != null) markDirty(c);
        }
    }

    public void markDirty(Compartment c) {
        c.dirty = true;
        dirtyQueue.add(c);
    }

    public void markAllDirty() {
        for (Compartment c : compartments.values()) markDirty(c);
    }

    // ------------------------------------------------------------------ Tick

    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        int interval = RebirthConfig.RESCAN_INTERVAL_TICKS.get();

        // Re-scan de sécurité périodique
        for (Compartment c : compartments.values()) {
            if (!c.dirty && time - c.lastScan >= interval) markDirty(c);
        }

        int budget = RebirthConfig.MAX_SCANS_PER_TICK.get();
        int guard = 256;
        while (budget > 0 && guard-- > 0 && !dirtyQueue.isEmpty()) {
            // Nouvel itérateur à chaque tour : le scan peut modifier la file
            Compartment c = dirtyQueue.iterator().next();
            dirtyQueue.remove(c);
            if (!compartments.containsKey(c.id)) continue;
            if (scan(level, c)) budget--;
        }

        if (time % 20 == 0) {
            stepPhysics(level, 1.0);
        }
    }

    /** Évolution chaque seconde : brèches et gravité. */
    private void stepPhysics(ServerLevel level, double dt) {
        boolean vacuum = isVacuumDimension(level);
        double defaultG = defaultGravity(level);
        long time = level.getGameTime();

        for (Compartment c : compartments.values()) {
            // Brèche : le gaz s'égalise avec l'extérieur
            if (c.status == Compartment.Status.BREACHED) {
                double k = 1.0 - Math.exp(-dt / leakTau(c));
                int v = c.volume();
                GasMix ambient = ambientGas(level, v);
                for (Substance s : Substance.VALUES) {
                    c.gas.set(s, c.gas.get(s) + (ambient.get(s) - c.gas.get(s)) * k);
                }
                if (vacuum && c.gas.total() < 1e-3) c.gas.clear();
            }

            Thermal.step(level, c, dt);

            // Gravité : tend vers la cible (générateur actif ou valeur par défaut)
            if (!Double.isNaN(c.setpointAccum)) {
                c.activeSetpoint = c.setpointAccum;
                c.setpointAccum = Double.NaN;
            }
            double target = c.isGravityGeneratorActive(time) ? c.activeSetpoint : defaultG;
            if (time < c.gravityFactorUntil) target *= c.gravityFactor;
            if (Double.isNaN(c.gravity)) c.gravity = defaultG;
            double step = RebirthConfig.GRAVITY_CHANGE_G_PER_SECOND.get() * dt;
            if (!Double.isNaN(c.gravityOverride)) c.gravity = c.gravityOverride;
            else if (Math.abs(target - c.gravity) <= step) c.gravity = target;
            else c.gravity += Math.signum(target - c.gravity) * step;
        }
        setDirty();
    }

    /**
     * Constante de temps de vidange (s) d'une pièce percée : τ = V / (k·A). Une pièce de 100 m³ percée d'un trou de
     * 1 m² se vide en quelques secondes ; tout un pont ouvert (≈ 3 000 m³) met plusieurs minutes, le temps que les
     * portes étanches se ferment.
     */
    public static double leakTau(Compartment c) {
        double area = Math.max(1, c.holeArea);
        return Math.max(0.6, Math.max(1, c.volume()) / (RebirthConfig.LEAK_SPEED.get() * area));
    }

    // ------------------------------------------------------------------ Scan

    private record ScanResult(Kind kind, LongSet cells, LongSet vents) {
        enum Kind { SEALED, LEAK, ABORTED }
    }

    /** @return vrai si un scan a réellement été effectué (compte dans le budget). */
    private boolean scan(ServerLevel level, Compartment c) {
        // Choisit une bouche chargée et valide
        BlockPos origin = null;
        List<Long> invalid = new ArrayList<>();
        LongIterator vit = c.vents.iterator();
        while (vit.hasNext()) {
            long v = vit.nextLong();
            BlockPos p = BlockPos.of(v);
            if (!level.isLoaded(p)) continue;
            if (!(level.getBlockState(p).getBlock() instanceof VentBlock)) {
                invalid.add(v);
                continue;
            }
            origin = p;
            break;
        }
        for (long v : invalid) removeVent(BlockPos.of(v));
        if (!compartments.containsKey(c.id)) return false;
        if (origin == null) {
            // Aucune bouche chargée : on réessaiera plus tard
            c.dirty = false;
            c.lastScan = level.getGameTime();
            return false;
        }

        if (!shipVents && fr.wecraft.rebirth.nav.SableCompat.onSubLevel(level, net.minecraft.world.phys.Vec3.atCenterOf(origin))) shipVents = true;
        ScanResult result = floodFill(level, origin);
        c.lastScan = level.getGameTime();
        c.dirty = false;

        switch (result.kind) {
            case ABORTED -> markDirtyLater(c, level);
            case LEAK -> applyLeak(level, c, result);
            case SEALED -> applySealed(c, result);
        }
        setDirty();
        return true;
    }

    private void markDirtyLater(Compartment c, ServerLevel level) {
        // Un chunk n'est pas chargé : on garde l'état actuel et on retente au prochain re-scan périodique
        c.lastScan = level.getGameTime();
    }

    private ScanResult floodFill(ServerLevel level, BlockPos origin) {
        int max = RebirthConfig.MAX_COMPARTMENT_VOLUME.get();
        LongSet visited = new LongOpenHashSet();
        LongSet foundVents = new LongOpenHashSet();
        foundVents.add(origin.asLong());
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();

        BlockState ventState = level.getBlockState(origin);
        Direction front = ventState.getValue(VentBlock.FACING);
        BlockPos seed = origin.relative(front);
        if (!level.isLoaded(seed)) return new ScanResult(ScanResult.Kind.ABORTED, visited, foundVents);
        if (level.isOutsideBuildHeight(seed)) return new ScanResult(ScanResult.Kind.LEAK, visited, foundVents);
        BlockState seedState = level.getBlockState(seed);
        if (Airtightness.isSolidWall(level, seed, seedState) || Airtightness.blocks(level, seed, seedState, front)) {
            // Bouche obstruée : compartiment vide
            return new ScanResult(ScanResult.Kind.SEALED, visited, foundVents);
        }
        visited.add(seed.asLong());
        queue.enqueue(seed.asLong());

        BlockPos.MutableBlockPos cur = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            cur.set(queue.dequeueLong());
            BlockState curState = level.getBlockState(cur);
            for (Direction d : Direction.values()) {
                if (Airtightness.blocks(level, cur, curState, d)) continue;
                next.setWithOffset(cur, d);
                long nk = next.asLong();
                if (visited.contains(nk)) continue;
                if (level.isOutsideBuildHeight(next)) return new ScanResult(ScanResult.Kind.LEAK, visited, foundVents);
                if (!level.isLoaded(next)) {
                    // Sur une navette, une parcelle vide n'est pas « non chargée » : c'est l'extérieur de la navette
                    if (shipVents && fr.wecraft.rebirth.nav.SableCompat.onSubLevel(level, net.minecraft.world.phys.Vec3.atCenterOf(origin))) return new ScanResult(ScanResult.Kind.LEAK, visited, foundVents);
                    return new ScanResult(ScanResult.Kind.ABORTED, visited, foundVents);
                }
                BlockState ns = level.getBlockState(next);
                if (ns.getBlock() instanceof VentBlock) {
                    // Une autre bouche dont la face avant donne dans cette pièce
                    if (ns.getValue(VentBlock.FACING) == d.getOpposite()) foundVents.add(nk);
                    continue;
                }
                if (Airtightness.isSolidWall(level, next, ns)) continue;
                if (Airtightness.blocks(level, next, ns, d)) continue;
                visited.add(nk);
                if (visited.size() > max) return new ScanResult(ScanResult.Kind.LEAK, visited, foundVents);
                queue.enqueue(nk);
            }
        }
        return new ScanResult(ScanResult.Kind.SEALED, visited, foundVents);
    }

    private void applyLeak(ServerLevel level, Compartment c, ScanResult r) {
        boolean wasSealed = c.status == Compartment.Status.SEALED;
        c.status = Compartment.Status.BREACHED;
        // Surface des trous (m²) : cases de fuite qui touchent la pièce ; règle la vitesse de vidange
        if (!c.positions.isEmpty()) {
            int area = 0;
            for (LongIterator it = r.cells.iterator(); it.hasNext() && area < 400; ) {
                long k = it.nextLong();
                if (c.positions.contains(k)) continue;
                BlockPos hp = BlockPos.of(k);
                for (Direction d : Direction.values()) if (c.positions.contains(hp.relative(d).asLong())) { area++; break; }
            }
            c.holeArea = Math.max(1, area);
        }
        if (wasSealed && !c.positions.isEmpty()) EmergencySeal.closeAround(level, c);
        if (wasSealed && !c.positions.isEmpty()) {
            // Trous : cellules atteintes par le scan, hors de l'ancienne pièce, qui la touchent
            java.util.List<BlockPos> holes = new ArrayList<>();
            java.util.List<net.minecraft.world.phys.Vec3> outward = new ArrayList<>();
            for (LongIterator it = r.cells.iterator(); it.hasNext() && holes.size() < 64; ) {
                long k = it.nextLong();
                if (c.positions.contains(k)) continue;
                BlockPos hole = BlockPos.of(k);
                net.minecraft.world.phys.Vec3 dir = net.minecraft.world.phys.Vec3.ZERO;
                BlockState hs = level.getBlockState(hole);
                for (Direction d : Direction.values()) {
                    BlockPos n = hole.relative(d);
                    if (c.positions.contains(n.asLong()) && !Airtightness.blocks(level, hole, hs, d)
                            && !Airtightness.blocks(level, n, level.getBlockState(n), d.getOpposite())) {
                        dir = dir.add(-d.getStepX(), -d.getStepY(), -d.getStepZ());
                    }
                }
                if (dir.lengthSqr() > 0) {
                    holes.add(hole);
                    outward.add(dir.normalize());
                }
            }
            Decompression.start(level, c, holes, outward);
        }
        // On garde les positions connues (la pièce se dépressurise), mais les autres bouches touchées doivent se re-scanner
        for (long v : r.vents) {
            Compartment other = byVent.get(v);
            if (other != null && other != c) markDirty(other);
        }
    }

    private void applySealed(Compartment target, ScanResult r) {
        LongSet cells = r.cells;

        // Compartiments impliqués : ceux des bouches trouvées + celui-ci
        Set<Compartment> involved = new LinkedHashSet<>();
        involved.add(target);
        for (long v : r.vents) {
            Compartment o = byVent.get(v);
            if (o != null) involved.add(o);
        }

        // Récupère le gaz des anciens compartiments au prorata du recouvrement
        GasMix merged = new GasMix();
        boolean anyInitialized = false;
        double bestGravity = Double.NaN;
        double tSum = 0, tVol = 0;
        for (Compartment o : involved) {
            double fraction = overlapFraction(o, cells, r.vents);
            double vw = fraction * Math.max(1, o.volume());
            tSum += o.temperature * vw; tVol += vw;
            if (!o.fresh) anyInitialized = true;
            if (o != target) {
                merged.addAll(o.gas.takeFraction(fraction));
            } else {
                merged.addAll(o.gas.copy().takeFraction(fraction));
            }
            if (Double.isNaN(bestGravity) || (!Double.isNaN(o.gravity) && o.gravity > bestGravity)) bestGravity = o.gravity;
            if (o.lastGravityPulse > target.lastGravityPulse) {
                target.lastGravityPulse = o.lastGravityPulse;
                target.activeSetpoint = o.activeSetpoint;
            }
        }

        // Les autres compartiments perdent les bouches et cellules absorbées
        for (Compartment o : involved) {
            if (o == target) continue;
            for (long v : r.vents) o.vents.remove(v);
            if (o.vents.isEmpty()) {
                deleteCompartment(o);
            } else {
                unindexCells(o, cells);
                markDirty(o);
            }
        }

        // Ré-indexe la cible
        unindexAll(target);
        target.positions.clear();
        target.positions.addAll(cells);
        for (LongIterator it = cells.iterator(); it.hasNext(); ) byPos.put(it.nextLong(), target);
        // Les bouches de la cible qui ne donnent plus dans ce volume en sont détachées
        LongSet lost = new LongOpenHashSet(target.vents);
        lost.removeAll(r.vents);
        target.vents.clear();
        target.vents.addAll(r.vents);
        for (long v : r.vents) byVent.put(v, target);
        for (LongIterator it = lost.iterator(); it.hasNext(); ) {
            long v = it.nextLong();
            byVent.remove(v);
            registerVent(BlockPos.of(v));
        }

        target.knownVolume = cells.size();
        target.status = Compartment.Status.SEALED;
        target.gravity = bestGravity;
        if (tVol > 0) target.temperature = tSum / tVol;
        target.gas.clear();
        target.gas.addAll(merged);

        if (!anyInitialized) {
            if (RebirthConfig.INITIAL_ATMOSPHERE.get() == RebirthConfig.InitialAtmosphere.STANDARD) {
                target.setPartialPressures(Gas.STD_O2_KPA, Gas.STD_N2_KPA, Gas.STD_CO2_KPA);
            } else {
                target.gas.clear();
                target.fresh = false;
            }
        } else {
            target.fresh = false;
        }
    }

    /** Part du gaz d'un ancien compartiment qui se retrouve dans le nouveau volume. */
    private static double overlapFraction(Compartment o, LongSet cells, LongSet vents) {
        if (o.positions.isEmpty()) {
            if (o.vents.isEmpty()) return 1.0;
            int inside = 0;
            for (LongIterator it = o.vents.iterator(); it.hasNext(); ) if (vents.contains(it.nextLong())) inside++;
            return (double) inside / o.vents.size();
        }
        int overlap = 0;
        for (LongIterator it = o.positions.iterator(); it.hasNext(); ) if (cells.contains(it.nextLong())) overlap++;
        return (double) overlap / o.positions.size();
    }

    private void unindexAll(Compartment c) {
        for (LongIterator it = c.positions.iterator(); it.hasNext(); ) {
            long p = it.nextLong();
            if (byPos.get(p) == c) byPos.remove(p);
        }
    }

    private void unindexCells(Compartment c, LongSet cells) {
        for (LongIterator it = cells.iterator(); it.hasNext(); ) {
            long p = it.nextLong();
            if (c.positions.remove(p) && byPos.get(p) == c) byPos.remove(p);
        }
    }

    private void deleteCompartment(Compartment c) {
        unindexAll(c);
        for (LongIterator it = c.vents.iterator(); it.hasNext(); ) {
            long v = it.nextLong();
            if (byVent.get(v) == c) byVent.remove(v);
        }
        compartments.remove(c.id);
        dirtyQueue.remove(c);
        setDirty();
    }

    // ------------------------------------------------------------------ Dimension

    /** Gaz extérieurs pour {@code volume} m³ : vide, atmosphère planétaire ou air standard. */
    public static GasMix ambientGas(ServerLevel level, double volume) {
        fr.wecraft.rebirth.nav.NavCatalog.Env planet = fr.wecraft.rebirth.nav.PlanetEnv.of(level);
        if (planet != null) return fr.wecraft.rebirth.nav.PlanetEnv.gas(planet, volume);
        return isVacuumDimension(level) ? new GasMix() : GasMix.standardAir(volume);
    }

    public static boolean isZeroGravityDimension(ServerLevel level) {
        String dim = level.dimension().location().toString();
        for (String s : RebirthConfig.ZERO_GRAVITY_DIMENSIONS.get()) if (dim.equals(s)) return true;
        return false;
    }

    /** Gravité (g) sans générateur : 0 dans une dimension spatiale/apesanteur, sinon la valeur configurée. */
    public static double defaultGravity(ServerLevel level) {
        fr.wecraft.rebirth.nav.NavCatalog.Env planet = fr.wecraft.rebirth.nav.PlanetEnv.of(level);
        if (planet != null) return planet.g;
        if (isZeroGravityDimension(level)) return 0.0;
        if (isVacuumDimension(level)) return RebirthConfig.DEFAULT_GRAVITY_VACUUM_DIM.get();
        return RebirthConfig.DEFAULT_GRAVITY_NORMAL_DIM.get();
    }

    public static boolean isVacuumDimension(ServerLevel level) {
        fr.wecraft.rebirth.nav.NavCatalog.Env planet = fr.wecraft.rebirth.nav.PlanetEnv.of(level);
        if (planet != null) return fr.wecraft.rebirth.nav.PlanetEnv.pressureKPa(planet) < 1.0;
        ResourceLocation dim = level.dimension().location();
        // 1. Réglage enregistré avec le monde (/rebirth vide)
        Boolean forced = WorldFlags.get(level.getServer()).vacuum(dim.toString());
        if (forced != null) return forced;
        // 2. L'espace : dimension du vaisseau, espace d'attente et dimensions spatiales du mod, toujours sans air
        if (isSpace(dim)) return true;
        // 3. Config
        for (String s : RebirthConfig.VACUUM_DIMENSIONS.get()) {
            if (dim.toString().equals(s)) return true;
        }
        return false;
    }

    /** Dimension spatiale (vide par nature), indépendamment de la config. */
    public static boolean isSpace(ResourceLocation dim) {
        String d = dim.toString();
        if (d.equals(fr.wecraft.rebirth.RebirthConfig.SPACE_DIMENSION.get())) return true;
        return dim.getNamespace().equals(fr.wecraft.rebirth.RebirthMod.MODID) && (dim.getPath().equals("deep_space") || dim.getPath().startsWith("space"));
    }

    // ------------------------------------------------------------------ Persistance

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Compartment c : compartments.values()) list.add(c.save());
        tag.put("compartments", list);
        return tag;
    }

    private static CompartmentManager load(CompoundTag tag, HolderLookup.Provider registries) {
        CompartmentManager m = new CompartmentManager();
        ListTag list = tag.getList("compartments", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Compartment c = Compartment.load(list.getCompound(i));
            m.compartments.put(c.id, c);
            for (LongIterator it = c.vents.iterator(); it.hasNext(); ) m.byVent.put(it.nextLong(), c);
            m.dirtyQueue.add(c);
        }
        return m;
    }
}
