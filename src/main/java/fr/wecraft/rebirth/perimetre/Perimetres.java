package fr.wecraft.rebirth.perimetre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.drone.DroneEntity;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.monde.Bete;
import fr.wecraft.rebirth.monde.Mondes;
import fr.wecraft.rebirth.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Périmètres de sécurité d'un monde. Les piquets proches forment un groupe ; on cherche la boucle la plus courte qui passe par tous, et
 * si l'un d'eux a du courant, des cases de champ invisibles se placent entre eux. Ce sont de vrais blocs : rien à calculer par créature,
 * les chemins des bêtes en tiennent compte tout seuls. Une boucle fermée interdit en plus toute apparition à l'intérieur.
 */
public final class Perimetres extends SavedData {
    /** Écart le plus grand entre deux piquets reliés ; hauteur de la barrière au-dessus du pied. */
    public static final int ECART = 32, HAUT = 5;
    private static final int FOND = 6;

    public static final class Groupe {
        public final List<BlockPos> tour; public final boolean ferme; boolean courant, marche;
        private double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9; double longueur;
        Groupe(List<BlockPos> tour, boolean ferme) { this.tour = tour; this.ferme = ferme; for (BlockPos p : tour) { x0 = Math.min(x0, p.getX()); z0 = Math.min(z0, p.getZ()); x1 = Math.max(x1, p.getX() + 1); z1 = Math.max(z1, p.getZ() + 1); } }
        public boolean actif() { return courant && marche && tour.size() > 1; }
        /** Le piquet suivant, ou null si le côté est trop long ou si la chaîne s'arrête là. */
        @Nullable BlockPos suivant(int i) { if (i == tour.size() - 1 && !ferme) return null; BlockPos a = tour.get(i), b = tour.get((i + 1) % tour.size()); return loin(a, b) > ECART ? null : b; }
        boolean contient(double x, double z) {
            if (!ferme || x < x0 || x > x1 || z < z0 || z > z1) return false; boolean in = false;
            for (int i = 0, j = tour.size() - 1; i < tour.size(); j = i++) { double ax = tour.get(i).getX() + .5, az = tour.get(i).getZ() + .5, bx = tour.get(j).getX() + .5, bz = tour.get(j).getZ() + .5; if (az > z != bz > z && x < (bx - ax) * (z - az) / (bz - az) + ax) in = !in; }
            return in;
        }
        /** Distance à la barrière, et dans out le point le plus proche. */
        double bord(double x, double z, double[] out) {
            double m = 1e9;
            for (int i = 0; i < tour.size(); i++) {
                BlockPos b = suivant(i); if (b == null) continue; double ax = tour.get(i).getX() + .5, az = tour.get(i).getZ() + .5, dx = b.getX() + .5 - ax, dz = b.getZ() + .5 - az, k = Mth.clamp(((x - ax) * dx + (z - az) * dz) / Math.max(1e-6, dx * dx + dz * dz), 0, 1), px = ax + dx * k, pz = az + dz * k, d = Math.hypot(x - px, z - pz);
                if (d < m) { m = d; out[0] = px; out[1] = pz; }
            }
            return m;
        }
    }

    private final Map<BlockPos, Boolean> piquets = new LinkedHashMap<>();
    private final LongOpenHashSet champs = new LongOpenHashSet(), voulus = new LongOpenHashSet();
    private List<Groupe> groupes = new ArrayList<>(); private boolean refaire = true, retard;

    public static Perimetres get(ServerLevel l) { return l.getDataStorage().computeIfAbsent(new Factory<>(Perimetres::new, Perimetres::load), "rebirth_perimetres"); }
    private static double loin(BlockPos a, BlockPos b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }

    public void ajouter(BlockPos p) { if (piquets.putIfAbsent(p.immutable(), true) == null) { refaire = true; setDirty(); } }
    public void retirer(BlockPos p) { if (piquets.remove(p) != null) { refaire = true; setDirty(); } }
    @Nullable public Groupe groupe(BlockPos p) { for (Groupe g : groupes) if (g.tour.contains(p)) return g; return null; }
    /** Coupe ou remet la barrière de tout le groupe de ce piquet. */
    public void basculer(BlockPos p) {
        Groupe g = groupe(p); boolean v = !piquets.getOrDefault(p, true); for (BlockPos q : g == null ? List.of(p) : g.tour) piquets.put(q, v); refaire = true; setDirty();
    }
    public boolean enMarche(BlockPos p) { return piquets.getOrDefault(p, true); }
    /** Vrai pour une case que la barrière occupe encore : les autres se défont toutes seules. */
    boolean garde(BlockPos p) { return voulus.contains(p.asLong()) || refaire; }

    /** À l'intérieur d'un périmètre fermé et alimenté. */
    public static boolean protege(ServerLevel l, double x, double z) { for (Groupe g : get(l).groupes) if (g.actif() && g.contient(x, z)) return true; return false; }

    /* ======================================================== le tour */

    /** Groupes de piquets proches, puis la boucle la plus courte de chacun (insertion, puis croisements défaits deux à deux). */
    static List<Groupe> ranger(Set<BlockPos> tous) {
        List<Groupe> r = new ArrayList<>(); Set<BlockPos> reste = new HashSet<>(tous);
        for (BlockPos d : tous) {
            if (!reste.remove(d)) continue; List<BlockPos> g = new ArrayList<>(List.of(d));
            for (int i = 0; i < g.size(); i++) { BlockPos a = g.get(i); for (var it = reste.iterator(); it.hasNext();) { BlockPos b = it.next(); if (loin(a, b) <= ECART && Math.abs(a.getY() - b.getY()) <= 16) { g.add(b); it.remove(); } } }
            r.add(tour(g));
        }
        return r;
    }
    private static Groupe tour(List<BlockPos> g) {
        if (g.size() < 3) return new Groupe(g, false);
        List<BlockPos> t = new ArrayList<>(g.subList(0, 2));
        for (int i = 2; i < g.size(); i++) { int ou = 0; double m = 1e9; for (int k = 0; k < t.size(); k++) { BlockPos a = t.get(k), b = t.get((k + 1) % t.size()); double d = loin(a, g.get(i)) + loin(g.get(i), b) - loin(a, b); if (d < m) { m = d; ou = k + 1; } } t.add(ou, g.get(i)); }
        int n = t.size();
        for (int tours = 0, mieux = 1; mieux > 0 && tours < 60; tours++) {
            mieux = 0;
            for (int i = 0; i < n - 1; i++) for (int j = i + 2; j < n; j++) {
                if (i == 0 && j == n - 1) continue; BlockPos a = t.get(i), b = t.get(i + 1), c = t.get(j), d = t.get((j + 1) % n);
                if (loin(a, c) + loin(b, d) + 1e-6 < loin(a, b) + loin(c, d)) { java.util.Collections.reverse(t.subList(i + 1, j + 1)); mieux++; }
            }
        }
        // un seul côté trop long : la chaîne commence et finit là
        int trous = 0, ou = 0; for (int i = 0; i < n; i++) if (loin(t.get(i), t.get((i + 1) % n)) > ECART) { trous++; ou = i; }
        if (trous > 0) java.util.Collections.rotate(t, -(ou + 1));
        return new Groupe(t, trous == 0);
    }

    /** Cases d'un côté : une ligne sans coin ouvert, du sol (jusqu'à six blocs plus bas dans un creux) au haut de la barrière. */
    private static void tracer(ServerLevel l, BlockPos a, BlockPos b, LongOpenHashSet out) {
        int x = a.getX(), z = a.getZ(), dx = Math.abs(b.getX() - x), dz = Math.abs(b.getZ() - z), sx = Integer.signum(b.getX() - x), sz = Integer.signum(b.getZ() - z), n = dx + dz;
        for (int i = 0, ix = 0, iz = 0; i <= n; i++) {
            int y = Math.round(a.getY() + (b.getY() - a.getY()) * (n == 0 ? 0 : i / (float) n)); int bas = y;
            if (l.hasChunk(x >> 4, z >> 4)) for (int k = 0; k < FOND && libre(l.getBlockState(new BlockPos(x, bas - 1, z))); k++) bas--;
            for (int k = bas; k < y + HAUT; k++) out.add(BlockPos.asLong(x, k, z));
            if ((1 + 2 * ix) * dz < (1 + 2 * iz) * dx) { x += sx; ix++; } else { z += sz; iz++; }
        }
    }
    private static boolean libre(BlockState s) { return s.isAir() || s.is(ModBlocks.CHAMP_PERIMETRE.get()) || s.canBeReplaced() && s.getFluidState().isEmpty(); }

    private void appliquer(ServerLevel l) {
        voulus.clear(); for (Groupe g : groupes) { g.longueur = 0; for (int i = 0; i < g.tour.size(); i++) { BlockPos b = g.suivant(i); if (b == null) continue; g.longueur += loin(g.tour.get(i), b); if (g.actif()) tracer(l, g.tour.get(i), b, voulus); } }
        for (Groupe g : groupes) for (int i = 0; i < g.tour.size(); i++) if (l.isLoaded(g.tour.get(i)) && l.getBlockEntity(g.tour.get(i)) instanceof PiquetBlockEntity be) be.montrer(g.suivant(i), g.actif());
        retard = false; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); BlockState champ = ModBlocks.CHAMP_PERIMETRE.get().defaultBlockState();
        for (var it = champs.iterator(); it.hasNext();) { long k = it.nextLong(); if (voulus.contains(k)) continue; q.set(k); if (!l.isLoaded(q)) { retard = true; continue; } if (l.getBlockState(q).is(champ.getBlock())) l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16); it.remove(); }
        for (var it = voulus.iterator(); it.hasNext();) { long k = it.nextLong(); q.set(k); if (!l.isLoaded(q)) { retard = true; continue; } BlockState s = l.getBlockState(q); if (s.is(champ.getBlock())) { champs.add(k); continue; } if (libre(s)) { l.setBlock(q, champ, 2 | 16); champs.add(k); } }
        setDirty();
    }

    /* ======================================================== chaque seconde */

    @SubscribeEvent public static void onTick(LevelTickEvent.Post e) { if (e.getLevel() instanceof ServerLevel l && l.getGameTime() % 10 == 0) get(l).tick(l); }
    private void tick(ServerLevel l) {
        if (piquets.isEmpty() && champs.isEmpty() && !refaire) return;
        boolean change = refaire;
        if (refaire) { Map<Long, Boolean> c = new HashMap<>(); for (Groupe g : groupes) for (BlockPos p : g.tour) c.put(p.asLong(), g.courant); groupes = ranger(piquets.keySet()); for (Groupe g : groupes) g.courant = g.tour.stream().anyMatch(p -> c.getOrDefault(p.asLong(), false)); refaire = false; }
        for (Groupe g : groupes) {
            boolean vu = false, c = false; for (BlockPos p : g.tour) if (l.isLoaded(p)) { vu = true; if (l.getBlockEntity(p) instanceof PiquetBlockEntity be && be.alimente(l)) { c = true; break; } }
            boolean m = g.tour.stream().allMatch(p -> piquets.getOrDefault(p, true)); boolean av = g.actif(); if (vu) g.courant = c; g.marche = m;
            if (g.actif() != av) { change = true; for (BlockPos p : g.tour) if (l.isLoaded(p)) l.playSound(null, p, g.actif() ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.5f, 1.5f); }
            if (g.actif()) repousser(l, g);
        }
        if (change || retard && l.getGameTime() % 40 == 0) appliquer(l);
    }

    /** Ce qui touche la barrière prend une décharge ; ce qui est passé par-dessus est rejeté dehors. */
    private static void repousser(ServerLevel l, Groupe g) {
        BlockPos o = g.tour.get(0); if (!l.hasNearbyAlivePlayer(o.getX(), o.getY(), o.getZ(), 160)) return; double[] q = new double[2];
        for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(g.x0 - 2, o.getY() - 24, g.z0 - 2, g.x1 + 2, o.getY() + 48, g.z1 + 2), m -> !passe(m) && !m.isNoAi())) {
            double d = g.bord(m.getX(), m.getZ(), q); boolean dedans = g.contient(m.getX(), m.getZ()), contact = d < m.getBbWidth() / 2 + 1.1 && m.getY() < o.getY() + HAUT + 8; if (!contact && !(dedans && m instanceof Enemy)) continue;
            Vec3 v = new Vec3(q[0] - m.getX(), 0, q[1] - m.getZ()); v = (dedans ? v : v.reverse()).normalize(); double f = contact ? 0.55 : 0.9;
            if (dedans && !(m instanceof Enemy)) continue;                 // les bêtes paisibles de la base y restent
            m.setDeltaMovement(v.x * f, dedans ? 0.55 : 0.25, v.z * f); m.hurtMarked = true; m.hurt(l.damageSources().lightningBolt(), 1); m.getNavigation().stop();
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, m.getX(), m.getY() + m.getBbHeight() / 2, m.getZ(), 14, 0.3, 0.4, 0.3, 0.2); l.playSound(null, m.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.BLOCKS, 0.5f, 1.8f);
        }
    }

    /** Côté client : le joueur local a-t-il une puce ? */
    public static Predicate<Player> puce = p -> true;
    /** L'équipage (puce sur soi), ce qu'il monte, ses compagnons, ses drones, ses tirs et les objets passent ; le reste non. */
    public static boolean passe(Entity e) {
        if (e instanceof Player p) return p.isCreative() || p.isSpectator() || (p instanceof ServerPlayer s ? Identity.shipIdentity(s) != null : puce.test(p));
        if (e instanceof Projectile t) return t.getOwner() instanceof Player;
        if (e instanceof Bete b) return b.maitre() != null || b.hasControllingPassenger();
        if (e instanceof TamableAnimal t && t.isTame()) return true;
        return !(e instanceof Mob) || e instanceof DroneEntity || e.hasControllingPassenger() || ((Mob) e).isLeashed() || e.getType().getCategory() == net.minecraft.world.entity.MobCategory.MISC;
    }

    @SubscribeEvent public static void onSpawn(MobSpawnEvent.PositionCheck e) {
        MobSpawnType t = e.getSpawnType(); if (t != MobSpawnType.NATURAL && t != MobSpawnType.PATROL && t != MobSpawnType.EVENT && t != MobSpawnType.REINFORCEMENT && t != MobSpawnType.JOCKEY && t != MobSpawnType.SPAWNER) return;
        if (protege(e.getLevel().getLevel(), e.getX(), e.getZ())) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    /* ======================================================== sauvegarde */

    private static Perimetres load(CompoundTag t, HolderLookup.Provider r) {
        Perimetres p = new Perimetres(); long[] a = t.getLongArray("piquets"); byte[] m = t.getByteArray("marche"); for (int i = 0; i < a.length; i++) p.piquets.put(BlockPos.of(a[i]), i >= m.length || m[i] != 0);
        for (long k : t.getLongArray("champs")) p.champs.add(k); return p;
    }
    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.put("piquets", new LongArrayTag(piquets.keySet().stream().mapToLong(BlockPos::asLong).toArray())); byte[] m = new byte[piquets.size()]; int i = 0; for (boolean b : piquets.values()) m[i++] = (byte) (b ? 1 : 0); t.putByteArray("marche", m);
        t.put("champs", new LongArrayTag(champs.toLongArray())); return t;
    }
    /** Un monde où l'on peut fonder une base, pour savoir d'où vient le courant. */
    static boolean planete(ServerLevel l) { return Mondes.de(l) != null; }
}
