package fr.wecraft.rebirth.damage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Avaries du vaisseau. Un bloc avarié reste en place ; il se répare à la trousse à outils (accroupi + clic droit),
 * avec des pièces de rechange sauf pour l'usure.
 *
 * <ul>
 *   <li><b>Machines</b> : court-circuit (le plomb saute en boucle, risque d'incendie), grillée (surcharge de demande),
 *       usure, choc (explosion), incendie.</li>
 *   <li><b>Fissure de coque</b> : un bloc de paroi fissuré laisse fuir l'air vers l'espace (petit débit, sifflement,
 *       filet de gaz). Elle s'élargit lentement si on la laisse.</li>
 *   <li><b>Module de coque enfoncé</b> : grosse fuite, paroi froissée ; il faut un module neuf. Laissé neuf minutes, il cède.</li>
 *   <li><b>Fuite de conduite</b> : un tuyau de gaz percé vide son réseau dans la pièce (ou dans le vide).</li>
 *   <li><b>Avaries extérieures</b> (anneau, moteur, structure) : un panneau de coque à ouvrir en EVA (clic droit à la
 *       trousse), puis à réparer. Anneau : gravité instable autour ; moteur : saut impossible ; structure : des fissures
 *       apparaissent autour tant que ce n'est pas réparé.</li>
 * </ul>
 */
public final class Damage extends SavedData {
    private static final String NAME = "rebirth_damage";

    public enum Kind {
        SHORT("short", "Court-circuit"), BURNT("burnt", "Grillé (surcharge)"), WORN("worn", "Panne d'usure"), IMPACT("impact", "Endommagé par un choc"),
        CRACK("crack", "Fuite de coque"), HULL("hull", "Module de coque enfoncé"), LEAK("leak", "Fuite de conduite"), FUEL("fuel", "Fuite de matière noire"),
        RING("ring", "Fixation d'anneau endommagée"), ENGINE("engine", "Moteur endommagé"), STRUCT("struct", "Structure endommagée"),
        VENT("vent", "Ventilation en panne"), FOUL("foul", "Ventilation encrassée");
        public final String id, label;
        Kind(String id, String label) { this.id = id; this.label = label; }
        static Kind of(String s) { for (Kind k : values()) if (k.id.equals(s)) return k; return WORN; }
        public boolean exterior() { return this == RING || this == ENGINE || this == STRUCT; }
        /** Paroi qui fuit, dessinée sur la face côté pièce. */
        public boolean wall() { return this == CRACK || this == HULL; }
        public boolean machine() { return this == SHORT || this == BURNT || this == WORN || this == IMPACT; }
    }

    public static final class Fault {
        public final String key;
        public Kind kind;
        public String cause = "", label = "", room = "?";
        public long since;
        /** Avancement de la réparation, 0 → 1. */
        public double repair;
        /** Fissure : face tournée vers la pièce ; panneau : face extérieure. -1 si sans objet. */
        public int face = -1;
        /** Fissure : surface de fuite (m²). */
        public double area;
        /** Panneau extérieur ouvert (et heure de jeu de l'ouverture / fermeture). */
        public boolean open;
        public long openedAt;
        long lastSpawn;
        Fault(String key) { this.key = key; }
        public boolean needsParts() { return kind != Kind.WORN && kind != Kind.HULL; }
        public int parts() { return kind.exterior() ? 2 : 1; }
        public BlockPos pos() { String[] p = key.split("\\|"); return new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])); }
        public String dim() { return key.split("\\|")[0]; }
        @Nullable public Direction dir() { return face < 0 ? null : Direction.from3DDataValue(face); }
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("k", key); t.putString("kind", kind.id); t.putString("cause", cause); t.putString("label", label);
            t.putString("room", room); t.putLong("since", since); t.putDouble("rep", repair);
            t.putInt("face", face); t.putDouble("area", area); t.putBoolean("open", open); t.putLong("ls", lastSpawn);
            return t;
        }
        static Fault load(CompoundTag t) {
            Fault f = new Fault(t.getString("k"));
            f.kind = Kind.of(t.getString("kind")); f.cause = t.getString("cause"); f.label = t.getString("label");
            f.room = t.getString("room"); f.since = t.getLong("since"); f.repair = t.getDouble("rep");
            f.face = t.contains("face") ? t.getInt("face") : -1; f.area = t.getDouble("area"); f.open = t.getBoolean("open"); f.lastSpawn = t.getLong("ls");
            return f;
        }
    }

    final Map<String, Fault> faults = new LinkedHashMap<>();
    private static Damage cached;
    private static MinecraftServer cachedServer;
    /** Les panneaux ont changé : à renvoyer aux clients. */
    private boolean panelsDirty = true;

    public static Damage get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Damage::new, Damage::load), NAME);
        cachedServer = server;
        return cached;
    }

    public static Damage maybe() { return cached; }

    public Fault at(String key) { return faults.get(key); }
    public Fault at(Level level, BlockPos pos) { return faults.get(PowerGrid.key(level, pos)); }
    public boolean broken(Level level, BlockPos pos) { return at(level, pos) != null; }
    public int count() { return faults.size(); }
    public boolean any(Kind k) { for (Fault f : faults.values()) if (f.kind == k) return true; return false; }

    /** Inflige une avarie (sans effet si le bloc est déjà avarié, sauf pour aggraver une usure). */
    public Fault inflict(ServerLevel level, BlockPos pos, Kind kind, String cause) { return inflict(level, pos, kind, cause, -1); }

    public Fault inflict(ServerLevel level, BlockPos pos, Kind kind, String cause, int face) {
        String key = PowerGrid.key(level, pos);
        Fault f = faults.get(key);
        if (f != null && !(f.kind == Kind.WORN && kind != Kind.WORN)) return f;
        if (f == null) f = new Fault(key);
        f.kind = kind; f.cause = cause; f.since = System.currentTimeMillis(); f.repair = 0; f.face = face; f.open = false;
        f.lastSpawn = level.getGameTime();
        if (kind == Kind.CRACK) f.area = 0.004 + level.random.nextDouble() * 0.01;
        if (kind == Kind.HULL) f.area = HULL_START;
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        f.label = switch (kind) {
            case HULL -> "Module de coque";
            case CRACK -> "Paroi (" + fr.wecraft.rebirth.util.Noms.de(st) + ")";
            case RING -> "Panneau de fixation d'anneau";
            case FUEL -> "Cuve de matière noire";
            case ENGINE -> "Panneau moteur";
            case STRUCT -> "Panneau de structure";
            case VENT, FOUL -> "Bouche d'aération";
            default -> be instanceof PowerNode n ? n.powerLabel() : fr.wecraft.rebirth.util.Noms.de(st);
        };
        BlockPos inside = kind.wall() && face >= 0 ? pos.relative(Direction.from3DDataValue(face)) : pos;
        try { f.room = fr.wecraft.rebirth.power.ShipPlace.of(level, inside).room(); } catch (RuntimeException ignored) {}
        if (kind.exterior()) f.room = "coque extérieure";
        faults.put(key, f);
        setDirty();
        if (kind.exterior() || kind.wall()) panelsDirty = true;
        double x = pos.getX() + .5, y = pos.getY() + .8, z = pos.getZ() + .5;
        switch (kind) {
            case SHORT, RING, ENGINE, STRUCT -> level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 20, .3, .3, .3, .05);
            case HULL -> { level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, .6f); level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.2f, .4f); level.sendParticles(ParticleTypes.CRIT, x, y, z, 40, .8, .8, .8, .3); }
            case CRACK -> level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, .6f, .5f);
            case LEAK -> level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, 1.6f);
            default -> level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 20, .3, .3, .3, .05);
        }
        if (kind == Kind.SHORT) level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, .5f, 1.8f);
        if (kind.machine() && kind != Kind.SHORT) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, .7f);
        event(level.getServer(), String.format(Locale.ROOT, "Avarie : %s · %s (%s, %d %d %d) — %s.", f.label, kind.label.toLowerCase(Locale.ROOT), f.room,
                pos.getX(), pos.getY(), pos.getZ(), cause), kind.wall() || kind == Kind.LEAK || kind == Kind.SHORT ? "crit" : "power");
        return f;
    }

    public void clear(String key) {
        Fault f = faults.remove(key);
        if (f == null) return;
        setDirty();
        if (f.kind.exterior() || f.kind.wall()) panelsDirty = true;
        if (f.kind.wall() && cachedServer != null) {
            ServerLevel lv = level(cachedServer, f);
            if (lv != null) lv.destroyBlockProgress(breakerId(f), f.pos(), -1);
        }
    }

    public void forget(Level level, BlockPos pos) { clear(PowerGrid.key(level, pos)); }

    /** Une étape de réparation (ou de colmatage). `done[0]` passe à vrai quand c'est fini. */
    public String repairStep(ServerLevel level, BlockPos pos, ServerPlayer p, boolean[] done) {
        Fault f = at(level, pos);
        if (f == null) return null;
        if (f.kind.exterior() && !f.open) return "Ouvrez d'abord le panneau : clic droit à la trousse à outils.";
        if (f.repair <= 0 && f.needsParts() && !p.getAbilities().instabuild) {
            int need = f.parts();
            if (countParts(p) < need) return need > 1 ? "Il faut " + need + " lots de pièces de rechange." : "Il faut un lot de pièces de rechange.";
            takeParts(p, need);
        }
        if (f.repair <= 0 && f.kind == Kind.HULL && !p.getAbilities().instabuild) {
            int s = p.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.HULL_MODULE.get()));
            if (s < 0) return "Il faut un module de coque (à fabriquer à l'atelier).";
            p.getInventory().getItem(s).shrink(1);
        }
        f.repair = Math.min(1, f.repair + (f.kind == Kind.WORN ? 0.34 : f.kind.exterior() ? 0.125 : 0.2));
        level.sendParticles(f.kind == Kind.CRACK ? ParticleTypes.WAX_ON : ParticleTypes.CRIT, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 6, .25, .2, .25, .1);
        level.playSound(null, pos, f.kind == Kind.CRACK ? SoundEvents.HONEY_BLOCK_PLACE : SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .35f, f.kind == Kind.CRACK ? .8f : 1.6f);
        setDirty();
        if (f.repair >= 1) {
            if (f.kind.exterior()) { f.open = false; f.openedAt = level.getGameTime(); panelsDirty = true; }
            clear(f.key);
            done[0] = true;
            String con = consoleKey(f.kind);
            if (con != null) ConsoleFaults.done(level.getServer(), con, null, "réparé par " + fr.wecraft.rebirth.identity.Identity.shipName(p));
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, .7f, .9f);
            event(level.getServer(), f.label + " (" + f.room + ") " + (f.kind == Kind.CRACK ? "colmaté" : "réparé") + " par " + p.getGameProfile().getName() + ".", "power");
            return f.label + (f.kind == Kind.CRACK ? " colmatée." : " réparé.");
        }
        return String.format(Locale.ROOT, "%s de %s : %d %%", f.kind == Kind.CRACK ? "Colmatage" : "Réparation", f.label, Math.round(f.repair * 100));
    }

    /** Ouvre un panneau extérieur avarié (clic droit à la trousse). */
    public String openPanel(ServerLevel level, BlockPos pos, Direction clicked) {
        Fault f = at(level, pos);
        if (f == null || !f.kind.exterior()) return null;
        if (f.open) return "Panneau ouvert : accroupi + clic droit pour réparer (" + f.parts() + " lots de pièces).";
        f.open = true; f.openedAt = level.getGameTime(); f.face = clicked.get3DDataValue();
        panelsDirty = true; setDirty();
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, .8f, .8f);
        return f.kind.label + " — " + f.cause + ". Accroupi + clic droit pour réparer.";
    }

    static int countParts(ServerPlayer p) {
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(fr.wecraft.rebirth.registry.ModItems.REPAIR_PARTS.get())) n += inv.getItem(i).getCount();
        return n;
    }

    public static boolean takeParts(ServerPlayer p, int n) {
        if (p.getAbilities().instabuild) return true;
        if (countParts(p) < n) return false;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            var s = inv.getItem(i);
            if (s.is(fr.wecraft.rebirth.registry.ModItems.REPAIR_PARTS.get())) { int k = Math.min(n, s.getCount()); s.shrink(k); n -= k; }
        }
        return true;
    }

    /* ------------------------------------------------------------ causes */

    public void onOverload(ServerLevel level, BlockPos device, double ratio, RandomSource rnd) {
        if (ratio < 1.25 || rnd.nextDouble() > Math.min(0.6, (ratio - 1.15) * 0.5) || broken(level, device) || !Rythme.grille(level.getServer())) return;
        inflict(level, device, Kind.BURNT, String.format(Locale.ROOT, "demande à %.0f %% du calibre du panneau", ratio * 100));
    }

    public void wear(ServerLevel level, BlockPos pos, double watts, double stepSeconds, RandomSource rnd) {
        double perHour = RebirthConfig.MACHINE_FAILURES_PER_HOUR.get();
        if (perHour <= 0 || watts <= 0) return;
        double scale = Math.max(0.3, Math.min(3, watts / 5000.0));
        if (rnd.nextDouble() < perHour * scale * stepSeconds / 3600.0 && !broken(level, pos) && Rythme.libre(level.getServer())) {
            Rythme.noter(level.getServer());
            inflict(level, pos, rnd.nextDouble() < 0.3 ? Kind.SHORT : Kind.WORN, rnd.nextDouble() < 0.3 ? "court-circuit dans le câblage" : "usure normale");
        }
    }

    public static void onExplosion(ExplosionEvent.Detonate e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        Damage d = get(sl.getServer());
        PowerGrid g = PowerGrid.get(sl.getServer());
        List<BlockPos> keep = new ArrayList<>();
        for (BlockPos p : e.getAffectedBlocks()) {
            BlockEntity be = sl.getBlockEntity(p);
            BlockState st = sl.getBlockState(p);
            if (be instanceof PowerNode || st.is(PowerGrid.APPLIANCES) || g.linkOf(sl, p) != null) keep.add(p.immutable());
        }
        e.getAffectedBlocks().removeAll(keep);
        for (BlockPos p : keep) d.inflict(sl, p, Kind.IMPACT, "explosion");
    }

    /* ------------------------------------------------------------ localisation */

    private static Iterable<BlockPos> sample(Compartment c, RandomSource rnd, int n) {
        List<BlockPos> out = new ArrayList<>();
        int size = c.positions().size();
        if (size == 0) return out;
        for (int k = 0; k < n; k++) {
            int skip = rnd.nextInt(size);
            LongIterator it = c.positions().iterator();
            while (skip-- > 0 && it.hasNext()) it.nextLong();
            if (it.hasNext()) out.add(BlockPos.of(it.nextLong()));
        }
        return out;
    }

    /** Une case extérieure : de l'air hors de toute pièce (et la suite du rayon aussi). */
    private static boolean outside(ServerLevel lv, CompartmentManager cm, BlockPos p, Direction d) {
        for (int k = 0; k < 4; k++) {
            BlockPos q = p.relative(d, k);
            if (!lv.isLoaded(q)) return false;
            if (!lv.getBlockState(q).getCollisionShape(lv, q).isEmpty() || cm.at(q) != null) return false;
        }
        return true;
    }

    /** Un bloc de paroi entre la pièce et l'espace : [bloc, face vers la pièce]. */
    @Nullable
    public static Object[] crackSpot(ServerLevel lv, Compartment c, RandomSource rnd) {
        CompartmentManager cm = CompartmentManager.get(lv);
        for (BlockPos start : sample(c, rnd, 40)) {
            Direction d = Direction.getRandom(rnd);
            BlockPos p = start;
            int k = 0;
            while (k++ < 8 && lv.getBlockState(p.relative(d)).getCollisionShape(lv, p.relative(d)).isEmpty()) p = p.relative(d);
            BlockPos wall = p.relative(d);
            if (lv.getBlockState(wall).isAir() || lv.getBlockEntity(wall) != null) continue;
            BlockPos q = wall;
            int t = 0;
            while (t++ < 4 && !lv.getBlockState(q.relative(d)).getCollisionShape(lv, q.relative(d)).isEmpty()) q = q.relative(d);
            if (outside(lv, cm, q.relative(d), d)) return new Object[] {wall, d.getOpposite()};
        }
        return null;
    }

    /** Un bloc de la coque extérieure près d'un point : [bloc, face extérieure]. */
    @Nullable
    public static Object[] hullSpot(ServerLevel lv, BlockPos ref, RandomSource rnd) {
        CompartmentManager cm = CompartmentManager.get(lv);
        Object[] best = null;
        int bestDist = Integer.MAX_VALUE;
        Direction[] dirs = Direction.values();
        for (int tries = 0; tries < 12; tries++) {
            Direction d = dirs[rnd.nextInt(dirs.length)];
            BlockPos origin = ref.offset(rnd.nextInt(9) - 4, rnd.nextInt(5) - 2, rnd.nextInt(9) - 4);
            boolean seenSolid = false;
            BlockPos lastSolid = null;
            for (int s = 1; s < 200; s++) {
                BlockPos p = origin.relative(d, s);
                if (!lv.isLoaded(p)) break;
                boolean solid = !lv.getBlockState(p).getCollisionShape(lv, p).isEmpty();
                if (solid) { seenSolid = true; lastSolid = p; continue; }
                if (seenSolid && cm.at(p) == null && outside(lv, cm, p, d)) {
                    if (s < bestDist && lv.getBlockEntity(lastSolid) == null) { bestDist = s; best = new Object[] {lastSolid.immutable(), d}; }
                    break;
                }
            }
        }
        return best;
    }

    @Nullable
    static BlockPos centerOf(Compartment c) {
        long sx = 0, sy = 0, sz = 0; int n = 0;
        for (LongIterator it = c.positions().iterator(); it.hasNext() && n < 400; n++) {
            BlockPos p = BlockPos.of(it.nextLong()); sx += p.getX(); sy += p.getY(); sz += p.getZ();
        }
        return n == 0 ? null : new BlockPos((int) (sx / n), (int) (sy / n), (int) (sz / n));
    }

    /** Crée une fissure dans cette pièce. */
    public boolean crack(ServerLevel lv, Compartment c, String cause) {
        Object[] s = crackSpot(lv, c, lv.random);
        if (s == null) return false;
        BlockPos p = (BlockPos) s[0];
        if (broken(lv, p)) return false;
        inflict(lv, p, Kind.CRACK, cause, ((Direction) s[1]).get3DDataValue());
        return true;
    }

    /** Perce un tuyau de gaz qui longe cette pièce. */
    public boolean leak(ServerLevel lv, Compartment c, String cause) {
        CompartmentManager cm = CompartmentManager.get(lv);
        List<BlockPos> pipes = new ArrayList<>();
        for (GasNetworks.Network n : GasNetworks.get(lv).networks(lv))
            for (LongIterator it = n.pipes.iterator(); it.hasNext(); ) {
                BlockPos p = BlockPos.of(it.nextLong());
                if (cm.adjacentTo(p) == c) pipes.add(p);
            }
        pipes.removeIf(p -> broken(lv, p));
        if (pipes.isEmpty()) return false;
        inflict(lv, pipes.get(lv.random.nextInt(pipes.size())), Kind.LEAK, cause);
        return true;
    }

    /** Avarie extérieure près d'un point (ou d'un moteur de saut pour le moteur). */
    public boolean exterior(ServerLevel lv, @Nullable BlockPos ref, Kind kind, String cause) {
        if (ref == null && kind == Kind.ENGINE) ref = fr.wecraft.rebirth.giant.JumpDrive.anyPos();
        if (ref == null) {
            List<Compartment> all = new ArrayList<>(CompartmentManager.get(lv).all());
            all.removeIf(c -> c.positions().isEmpty());
            if (all.isEmpty()) return false;
            ref = centerOf(all.get(lv.random.nextInt(all.size())));
        }
        if (ref == null) return false;
        Object[] s = hullSpot(lv, ref, lv.random);
        if (s == null) return false;
        inflict(lv, (BlockPos) s[0], kind, cause, ((Direction) s[1]).get3DDataValue());
        return true;
    }

    @Nullable public static String engineBlock(MinecraftServer server) {
        Damage d = get(server);
        for (Fault f : d.faults.values()) if (f.kind == Kind.ENGINE)
            return "Moteur endommagé : panneau extérieur à réparer en EVA (" + f.pos().toShortString() + ").";
        return null;
    }

    /* ------------------------------------------------------------ effets */

    private static int breakerId(Fault f) { return -1_000_000 - (f.key.hashCode() & 0xFFFFF); }

    @Nullable
    private static ServerLevel level(MinecraftServer server, Fault f) {
        return server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(f.dim())));
    }

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        Damage d = get(server);
        if (d.panelsDirty || server.getTickCount() % 200 == 0) { d.panelsDirty = false; DamagePayloads.sendPanels(server, d); }
        if (server.getTickCount() % 20 != 7) return;
        randomFaults(server, d);
        if (d.faults.isEmpty()) return;
        RandomSource rnd = server.overworld().getRandom();
        List<String> gone = new ArrayList<>();
        for (Fault f : new ArrayList<>(d.faults.values())) {
            ServerLevel lv = level(server, f);
            if (lv == null) continue;
            BlockPos pos = f.pos();
            if (!lv.isLoaded(pos)) continue;
            if (lv.getBlockState(pos).isAir()) { gone.add(f.key); continue; }
            double x = pos.getX() + .5, y = pos.getY() + .9, z = pos.getZ() + .5;
            switch (f.kind) {
                case SHORT -> {
                    lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 8, .35, .25, .35, .25);
                    if (rnd.nextInt(3) == 0) lv.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, .5f, 1.4f + rnd.nextFloat() * .4f);
                    // laissé un quart d'heure sans réparation, il finit par mettre le feu ; puis un départ par quart d'heure, pas davantage
                    if (lv.getGameTime() - f.lastSpawn > 18_000 && rnd.nextDouble() < RebirthConfig.SHORT_FIRE_CHANCE.get()) { f.lastSpawn = lv.getGameTime(); d.setDirty(); fr.wecraft.rebirth.power.Appliances.sparkFireAt(lv, pos, rnd); }
                }
                case BURNT -> lv.sendParticles(ParticleTypes.SMOKE, x, y, z, 3, .2, .1, .2, .01);
                case IMPACT -> { lv.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, .25, .1, .25, .01); if (rnd.nextInt(4) == 0) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 3, .3, .2, .3, .2); }
                case WORN -> { if (rnd.nextInt(3) == 0) lv.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, .15, .05, .15, .005); }
                case CRACK, HULL -> crackTick(lv, d, f, pos, rnd);
                case LEAK -> leakTick(lv, f, pos, rnd);
                case RING, ENGINE, STRUCT -> panelTick(lv, d, f, pos, rnd);
                case VENT, FOUL -> ventTick(lv, f, pos, rnd);
                case FUEL -> {
                    // La cuve perd 0,5 % de son contenu par minute ; seul un léger sifflement la trahit de près.
                    fr.wecraft.rebirth.nav.Navigation.drainTank(lv, pos, 0.005 / 60);
                    if (rnd.nextInt(8) == 0) lv.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.08f, 2f);
                }
            }
        }
        for (String k : gone) d.clear(k);
    }

    /**
     * Ventilation : en panne, toutes les bouches de la pièce restent fermées (voir {@link #ventStopped}) et le CO₂ des
     * occupants s'accumule ; encrassée, la bouche rejette de l'air vicié (l'O₂ de la pièce devient peu à peu du CO₂).
     */
    private static void ventTick(ServerLevel lv, Fault f, BlockPos pos, RandomSource rnd) {
        double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
        if (f.kind == Kind.VENT) {
            if (rnd.nextInt(3) == 0) lv.sendParticles(ParticleTypes.SMOKE, x, y, z, 3, .3, .3, .3, .01);
            if (rnd.nextInt(5) == 0) lv.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, .35f, .5f + rnd.nextFloat() * .2f);
            return;
        }
        lv.sendParticles(ParticleTypes.WHITE_ASH, x, y, z, 6, .4, .4, .4, .02);
        if (rnd.nextInt(4) == 0) lv.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .15f, .6f);
        Compartment c = CompartmentManager.get(lv).byVent(pos);
        if (c == null || c.status() != Compartment.Status.SEALED || c.co2KPa() >= 4 || c.o2KPa() <= 14) return;
        double step = 0.012;   // ≈ 0,7 kPa par minute : gênant en deux minutes, dangereux en cinq
        c.setPartialPressures(c.o2KPa() - step, c.n2KPa(), c.co2KPa() + step);
    }

    /** La pièce de cette bouche a-t-elle sa ventilation en panne ? */
    public static boolean ventStopped(ServerLevel lv, Compartment c) {
        Damage d = get(lv.getServer());
        String dim = null;
        for (Fault f : d.faults.values()) if (f.kind == Kind.VENT) {
            if (dim == null) dim = lv.dimension().location().toString();
            if (f.dim().equals(dim) && CompartmentManager.get(lv).byVent(f.pos()) == c) return true;
        }
        return false;
    }

    /** Met en panne (VENT) ou encrasse (FOUL) la ventilation d'une pièce, sur une de ses bouches. */
    public boolean vent(ServerLevel lv, Compartment c, Kind kind, String cause) {
        List<BlockPos> l = new ArrayList<>();
        for (long v : c.vents().toLongArray()) {
            BlockPos p = BlockPos.of(v);
            if (lv.isLoaded(p) && lv.getBlockEntity(p) instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity be && !be.isGrille() && !broken(lv, p)) l.add(p);
        }
        if (l.isEmpty()) return false;
        inflict(lv, l.get(lv.random.nextInt(l.size())), kind, cause);
        return true;
    }

    /** Fissure : l'air de la pièce fuit vers l'espace par un petit orifice. */
    private static void crackTick(ServerLevel lv, Damage d, Fault f, BlockPos pos, RandomSource rnd) {
        Direction in = f.dir();
        if (in == null) return;
        if (lv.getGameTime() % 200 < 20) lv.destroyBlockProgress(breakerId(f), pos, f.kind == Kind.HULL ? 9 : Math.min(9, 5 + (int) (f.area / 0.012)));
        // s'élargit lentement (+10 % toutes les 10 minutes, jusqu'à 0,05 m²) ; un module enfoncé quadruple en 9 minutes, puis cède
        if (f.kind == Kind.HULL) {
            if (f.repair <= 0) f.area *= Math.pow(4, 1.0 / 540);
            if (rnd.nextInt(6) == 0) lv.playSound(null, pos, SoundEvents.WARDEN_DIG, SoundSource.BLOCKS, .8f, .5f);
            if (rnd.nextInt(3) == 0) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + .5 + in.getStepX() * .7, pos.getY() + .5 + in.getStepY() * .7, pos.getZ() + .5 + in.getStepZ() * .7, 4, .6, .6, .6, .1);
            if (f.area >= HULL_START * 4) { hullGives(lv, d, f, pos, in); return; }
        } else f.area = Math.min(0.05, f.area * Math.pow(1.1, 1.0 / 600));
        CompartmentManager cm = CompartmentManager.get(lv);
        Compartment c = cm.at(pos.relative(in));
        double p = 0;
        if (c != null && c.status() == Compartment.Status.SEALED && CompartmentManager.isVacuumDimension(lv)) {
            p = c.pressureKPa();
            double tau = Math.max(0.6, Math.max(1, c.volume()) / (RebirthConfig.LEAK_SPEED.get() * f.area));
            double k = 1.0 - Math.exp(-1.0 / tau);
            for (Substance s : Substance.VALUES) c.gas().set(s, c.gas().get(s) * (1 - k));
        }
        if (p > 2) {
            // filet de gaz aspiré vers la fissure, côté pièce ; jet vers l'extérieur de l'autre côté
            Vec3 face = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(in.getNormal()).scale(0.52));
            Vec3 v = Vec3.atLowerCornerOf(in.getNormal()).scale(-0.08);
            int n = 2 + (int) Math.min(6, p / 20);
            for (int i = 0; i < n; i++) {
                Vec3 o = face.add(Vec3.atLowerCornerOf(in.getNormal()).scale(0.6 + rnd.nextDouble() * 0.6)).add((rnd.nextDouble() - .5) * .5, (rnd.nextDouble() - .5) * .5, (rnd.nextDouble() - .5) * .5);
                lv.sendParticles(ParticleTypes.WHITE_ASH, o.x, o.y, o.z, 0, v.x, v.y, v.z, 1);
            }
            lv.sendParticles(ParticleTypes.CLOUD, face.x, face.y, face.z, 0, -v.x * .3, -v.y * .3, -v.z * .3, 1);
            Direction outDir = in.getOpposite();
            BlockPos q = pos;
            for (int t = 0; t < 4 && !lv.getBlockState(q.relative(outDir)).getCollisionShape(lv, q.relative(outDir)).isEmpty(); t++) q = q.relative(outDir);
            Vec3 ext = Vec3.atCenterOf(q).add(Vec3.atLowerCornerOf(outDir.getNormal()).scale(0.55));
            Vec3 jet = Vec3.atLowerCornerOf(outDir.getNormal()).scale(0.25);
            for (int i = 0; i < n; i++) lv.sendParticles(ParticleTypes.CLOUD, ext.x, ext.y, ext.z, 0, jet.x + (rnd.nextDouble() - .5) * .05, jet.y + (rnd.nextDouble() - .5) * .05, jet.z + (rnd.nextDouble() - .5) * .05, 1);
            if (rnd.nextInt(2) == 0) lv.playSound(null, pos.relative(in), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.12f + (float) Math.min(.3, p / 400), 1.7f + rnd.nextFloat() * .2f);
        }
    }

    private static final double HULL_START = 0.02;

    /** Avarie de la console à laquelle répond cette panne (plusieurs clés possibles, séparées par « | »). */
    @Nullable
    private static String consoleKey(Kind k) {
        return switch (k) {
            case CRACK -> "hull.crack"; case HULL -> "ring.hull"; case LEAK -> "pipe.leak"; case STRUCT -> "struct.beam|ring.crack"; case RING -> "ring.mount"; case ENGINE -> "engine.damage";
            case VENT -> "vent.fail"; case FOUL -> "vent.foul"; case FUEL -> "fuel.leak"; case SHORT -> "machine.short|power.surge"; case WORN -> "machine.fail"; default -> null;
        };
    }

    /** Module de coque : enfonce un pan de paroi de la pièce. */
    public boolean hull(ServerLevel lv, Compartment c, String cause) {
        Object[] s = null;
        // de préférence au milieu d'un pan plein : la déformation couvre trois blocs sur trois
        for (int t = 0; t < 14; t++) {
            Object[] k = crackSpot(lv, c, lv.random);
            if (k == null) break;
            if (broken(lv, (BlockPos) k[0])) continue;
            if (s == null) s = k;
            Direction in = (Direction) k[1]; int n = 0;
            if (in.getAxis().isVertical()) continue;
            for (int u = -1; u < 2; u++) for (int v = -1; v < 2; v++) { BlockPos q = ((BlockPos) k[0]).relative(in.getClockWise(), u).above(v); if (!lv.getBlockState(q).getCollisionShape(lv, q).isEmpty() && lv.getBlockState(q.relative(in)).getCollisionShape(lv, q.relative(in)).isEmpty()) n++; }
            if (n == 9) { s = k; break; }
        }
        if (s == null) return false;
        inflict(lv, (BlockPos) s[0], Kind.HULL, cause, ((Direction) s[1]).get3DDataValue());
        return true;
    }

    /** Laissé trop longtemps, le module cède : trou en croix, sur toute l'épaisseur. */
    private static void hullGives(ServerLevel lv, Damage d, Fault f, BlockPos pos, Direction in) {
        d.clear(f.key);
        Direction out = in.getOpposite();
        List<BlockPos> hit = new ArrayList<>(List.of(pos));
        for (Direction k : Direction.values()) if (k.getAxis() != in.getAxis()) hit.add(pos.relative(k));
        for (BlockPos p : hit) for (int t = 0; t < 5; t++) {
            BlockPos q = p.relative(out, t);
            if (lv.getBlockState(q).getCollisionShape(lv, q).isEmpty() || lv.getBlockEntity(q) != null) break;
            lv.levelEvent(2001, q, net.minecraft.world.level.block.Block.getId(lv.getBlockState(q)));
            lv.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        lv.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3f, 1.1f);
        lv.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5, .8, .8, .8, 0);
        event(lv.getServer(), String.format(Locale.ROOT, "Le module de coque a cédé (%s, %d %d %d) : brèche. Reboucher le trou.", f.room, pos.getX(), pos.getY(), pos.getZ()), "crit");
        ConsoleFaults.done(lv.getServer(), "ring.hull", null, "le module a cédé : brèche à reboucher");
    }

    /** Conduite percée : son réseau se vide dans la pièce autour (ou dans le vide). */
    private static void leakTick(ServerLevel lv, Fault f, BlockPos pos, RandomSource rnd) {
        GasNetworks.Network net = GasNetworks.get(lv).networkOfPipe(lv, pos);
        Compartment c = CompartmentManager.get(lv).adjacentTo(pos);
        double moved = 0;
        if (net != null) {
            List<GasHolder> hs = GasNetworks.holders(lv, net);
            double total = 0;
            for (GasHolder h : hs) if (!h.infinite() && (c == null || h.key() != c)) total += h.gas().total();
            double frac = total <= 0 ? 0 : Math.min(0.04, 3.0 / total);
            for (GasHolder h : hs) {
                if (h.infinite() || (c != null && h.key() == c)) continue;
                for (Substance s : Substance.VALUES) {
                    double m = h.gas().get(s) * frac;
                    if (m <= 0) continue;
                    h.gas().add(s, -m);
                    if (c != null) c.gas().add(s, m);
                    moved += m;
                }
            }
        }
        if (moved > 1e-4) {
            Direction d = Direction.getRandom(rnd);
            Vec3 o = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(d.getNormal()).scale(0.4));
            Vec3 v = Vec3.atLowerCornerOf(d.getNormal()).scale(0.18);
            for (int i = 0; i < 6; i++) lv.sendParticles(ParticleTypes.CLOUD, o.x, o.y, o.z, 0, v.x + (rnd.nextDouble() - .5) * .08, v.y + (rnd.nextDouble() - .5) * .08, v.z + (rnd.nextDouble() - .5) * .08, 1);
            lv.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.9f);
        } else if (rnd.nextInt(4) == 0) lv.sendParticles(ParticleTypes.DRIPPING_WATER, pos.getX() + .5, pos.getY() + .2, pos.getZ() + .5, 1, .1, 0, .1, 0);
    }

    /** Panneau extérieur : étincelles visibles de loin ; effets selon le système touché. */
    private static void panelTick(ServerLevel lv, Damage d, Fault f, BlockPos pos, RandomSource rnd) {
        Direction out = f.dir() == null ? Direction.UP : f.dir();
        Vec3 o = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(out.getNormal()).scale(0.6));
        if (rnd.nextInt(2) == 0) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, o.x, o.y, o.z, 4, .25, .25, .25, .15);
        if (rnd.nextInt(5) == 0) lv.sendParticles(ParticleTypes.SMOKE, o.x, o.y, o.z, 2, .2, .2, .2, .01);
        long now = lv.getGameTime();
        switch (f.kind) {
            case STRUCT -> {
                // La structure travaille : une fissure apparaît dans une pièce proche toutes les quelques minutes
                if (now - f.lastSpawn > Math.max(24_000, RebirthConfig.STRUCT_CRACK_INTERVAL_SECONDS.get() * 20) && d.count() < RebirthConfig.AVARIES_MAX.get() + 2) {
                    f.lastSpawn = now; d.setDirty();
                    Compartment best = null; double bd = Double.MAX_VALUE;
                    for (Compartment c : CompartmentManager.get(lv).all()) {
                        if (c.positions().isEmpty() || c.status() != Compartment.Status.SEALED) continue;
                        BlockPos cc = centerOf(c); if (cc == null) continue;
                        double dist = cc.distSqr(pos);
                        if (dist < bd && dist < 48 * 48) { bd = dist; best = c; }
                    }
                    if (best != null) d.crack(lv, best, "contraintes de la structure endommagée");
                }
            }
            case RING -> {
                // Fixations d'anneau : la gravité des pièces voisines vacille
                for (Compartment c : CompartmentManager.get(lv).all()) {
                    BlockPos cc = centerOf(c);
                    if (cc == null || cc.distSqr(pos) > 40 * 40) continue;
                    c.gravityFactor = 0.45 + 0.4 * rnd.nextDouble();
                    c.gravityFactorUntil = now + 40;
                }
            }
            default -> {}
        }
    }

    /** Avaries spontanées (fissures, fuites, panneaux) dans les dimensions du vaisseau. */
    private static void randomFaults(MinecraftServer server, Damage d) {
        double crackH = RebirthConfig.HULL_CRACKS_PER_HOUR.get(), leakH = RebirthConfig.PIPE_LEAKS_PER_HOUR.get(), extH = RebirthConfig.EXTERIOR_FAULTS_PER_HOUR.get(), ventH = RebirthConfig.VENT_FAULTS_PER_HOUR.get();
        if (crackH + leakH + extH + ventH <= 0 || !Rythme.libre(server)) return;
        for (ServerLevel lv : server.getAllLevels()) {
            if (!CompartmentManager.isVacuumDimension(lv) || lv.players().isEmpty()) continue;
            List<Compartment> rooms = new ArrayList<>();
            for (Compartment c : CompartmentManager.get(lv).all()) if (c.status() == Compartment.Status.SEALED && !c.positions().isEmpty()) rooms.add(c);
            if (rooms.isEmpty()) continue;
            RandomSource rnd = lv.random; int avant = d.count();
            if (rnd.nextDouble() < crackH / 3600.0) d.crack(lv, rooms.get(rnd.nextInt(rooms.size())), "micro-météorite");
            if (rnd.nextDouble() < leakH / 3600.0) d.leak(lv, rooms.get(rnd.nextInt(rooms.size())), "joint usé");
            if (rnd.nextDouble() < ventH / 3600.0) { boolean foul = rnd.nextBoolean(); d.vent(lv, rooms.get(rnd.nextInt(rooms.size())), foul ? Kind.FOUL : Kind.VENT, foul ? "filtre saturé" : "moteur de ventilation grippé"); }
            if (rnd.nextDouble() < extH / 3600.0) {
                Kind k = switch (rnd.nextInt(3)) { case 0 -> Kind.RING; case 1 -> Kind.ENGINE; default -> Kind.STRUCT; };
                d.exterior(lv, k == Kind.ENGINE ? null : centerOf(rooms.get(rnd.nextInt(rooms.size()))), k,
                        k == Kind.RING ? "fatigue des fixations" : k == Kind.ENGINE ? "vibrations du moteur" : "micro-météorite");
            }
            if (d.count() > avant) { Rythme.noter(server); return; }
        }
    }

    public static void event(MinecraftServer server, String text, String kind) {
        fr.wecraft.rebirth.salle.Journal.ajouter(server, text);
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
        if (svc != null && svc.link() != null) svc.link().event("A.T.L.A.S.", text, kind);
    }

    /* ------------------------------------------------------------ console */

    /** Avaries du catalogue déclenchées depuis Meridian. Renvoie null si traité, un message d'erreur, ou SKIP. */
    public static final String SKIP = "\u0000";

    public static String fault(MinecraftServer server, String key, @Nullable JsonObject target, boolean on, @Nullable Compartment room) {
        Kind kind = switch (key) {
            case "hull.crack" -> Kind.CRACK;
            case "ring.hull" -> Kind.HULL;
            case "pipe.leak" -> Kind.LEAK;
            case "ring.crack", "struct.beam" -> Kind.STRUCT;
            case "ring.mount" -> Kind.RING;
            case "engine.damage" -> Kind.ENGINE;
            case "vent.fail" -> Kind.VENT;
            case "vent.foul" -> Kind.FOUL;
            default -> null;
        };
        if (kind == null) return SKIP;
        Damage d = get(server);
        if (!on) {
            Set<String> only = null;   // ventilation : seulement la pièce visée
            if ((kind == Kind.VENT || kind == Kind.FOUL) && room != null) { only = new java.util.HashSet<>(); for (long v : room.vents().toLongArray()) only.add(BlockPos.of(v).toShortString()); }
            for (Fault f : new ArrayList<>(d.faults.values())) if (f.kind == kind && (only == null || only.contains(f.pos().toShortString()))) d.clear(f.key);
            return null;
        }
        ServerLevel lv = server.overworld();
        if (room != null) for (ServerLevel l : server.getAllLevels()) if (CompartmentManager.get(l).all().contains(room)) { lv = l; break; }
        boolean ok = switch (kind) {
            case CRACK -> room != null && d.crack(lv, room, "avarie déclenchée");
            case HULL -> room != null && d.hull(lv, room, "choc extérieur");
            case LEAK -> room != null && d.leak(lv, room, "avarie déclenchée");
            case VENT, FOUL -> room != null && d.vent(lv, room, kind, "avarie déclenchée");
            default -> d.exterior(lv, room == null ? null : centerOf(room), kind, "avarie déclenchée");
        };
        if (ok) return null;
        return switch (kind) {
            case CRACK, HULL -> room == null ? "Choisissez une pièce." : "Aucune paroi de cette pièce ne donne sur l'espace.";
            case VENT, FOUL -> room == null ? "Choisissez une pièce." : "Aucune bouche d'aération en état dans cette pièce.";
            case LEAK -> room == null ? "Choisissez une pièce." : "Aucun tuyau de gaz ne longe cette pièce.";
            default -> "Coque extérieure introuvable autour de ce point.";
        };
    }

    public JsonArray telemetry() {
        JsonArray a = new JsonArray();
        for (Fault f : faults.values()) {
            BlockPos p = f.pos();
            JsonObject j = new JsonObject();
            j.addProperty("id", f.key);
            j.addProperty("label", f.label);
            j.addProperty("kind", f.kind.id);
            j.addProperty("kindName", f.kind.label);
            j.addProperty("cause", f.cause);
            j.addProperty("room", f.room);
            j.addProperty("since", f.since);
            j.addProperty("repair", Math.round(f.repair * 100));
            j.addProperty("parts", f.needsParts() ? f.parts() : 0);
            j.addProperty("ext", f.kind.exterior());
            if (f.kind == Kind.HULL) j.addProperty("need", "1 module de coque");
            if (f.kind.exterior()) j.addProperty("open", f.open);
            if (f.kind.wall()) j.addProperty("area", Math.round(f.area * 10000) / 10000.0);
            j.addProperty("x", p.getX()); j.addProperty("y", p.getY()); j.addProperty("z", p.getZ());
            a.add(j);
        }
        return a;
    }

    /** Panneaux extérieurs : pour l'affichage côté client. */
    List<Fault> panels(String dim) {
        List<Fault> out = new ArrayList<>();
        for (Fault f : faults.values()) if ((f.kind.exterior() || f.kind.wall()) && f.dim().equals(dim)) out.add(f);
        return out;
    }

    public String command(MinecraftServer server, JsonObject c) {
        String key = c.has("id") ? c.get("id").getAsString() : "";
        if (c.has("clear") && c.get("clear").getAsBoolean()) { clear(key); return null; }
        return "Commande d'avarie inconnue.";
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag l = new ListTag();
        for (Fault f : faults.values()) l.add(f.save());
        tag.put("faults", l);
        return tag;
    }

    static Damage load(CompoundTag tag, HolderLookup.Provider reg) {
        Damage d = new Damage();
        for (Tag t : tag.getList("faults", Tag.TAG_COMPOUND)) { Fault f = Fault.load((CompoundTag) t); d.faults.put(f.key, f); }
        return d;
    }
}
