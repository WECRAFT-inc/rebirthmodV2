package fr.wecraft.rebirth.damage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.giant.AntimatterSynth;
import fr.wecraft.rebirth.giant.Cuves;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GravityCore;
import fr.wecraft.rebirth.giant.JumpDrive;
import fr.wecraft.rebirth.giant.Machines;
import fr.wecraft.rebirth.giant.Nitrogen;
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
 * Les avaries du vaisseau. Il n'y en a que deux.
 *
 * <ul>
 *   <li><b>Panne</b> : une machine s'arrête. C'est la même panne pour toutes ; ce qui change, c'est ce que la machine donnait.</li>
 *   <li><b>Dommage de coque</b> : une paroi enfoncée laisse fuir l'air. Tant que la pièce est ventilée, la fuite vide la réserve d'oxygène.</li>
 * </ul>
 *
 * Aucune n'empire et aucun compte à rebours ne tourne : elles attendent la trousse à outils (accroupi + clic droit) et un lot de pièces
 * de rechange. Elles arrivent au hasard, au rythme de {@link Rythme}, ou depuis la console.
 */
public final class Damage extends SavedData {
    private static final String NAME = "rebirth_damage";

    public enum Kind {
        PANNE("panne", "En panne"), COQUE("hull", "Dommage de coque");
        public final String id, label;
        Kind(String id, String label) { this.id = id; this.label = label; }
        /** Les anciennes avaries deviennent l'une des deux ; celles qui n'existent plus disparaissent. */
        @Nullable static Kind of(String s) { return switch (s) { case "panne", "short", "burnt", "worn", "impact" -> PANNE; case "hull", "crack" -> COQUE; default -> null; }; }
    }

    public static final class Fault {
        public final String key;
        public Kind kind;
        public String cause = "", label = "", room = "?";
        /** Avarie de la console à laquelle elle répond (vide : arrivée toute seule). */
        public String console = "";
        public long since;
        /** Avancement de la réparation, 0 à 1. */
        public double repair;
        /** Coque : face tournée vers la pièce, −1 sans objet. */
        public int face = -1;
        /** Déclenchée en silence depuis la console : ni annonce ni journal, l'équipage la découvre sur place. */
        public boolean muette;
        Fault(String key) { this.key = key; }
        public BlockPos pos() { return PowerGrid.posAt(key); }
        public String dim() { return key.split("\\|")[0]; }
        @Nullable public Direction dir() { return face < 0 ? null : Direction.from3DDataValue(face); }
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("k", key); t.putString("kind", kind.id); t.putString("cause", cause); t.putString("label", label); t.putString("console", console);
            t.putString("room", room); t.putLong("since", since); t.putDouble("rep", repair); t.putInt("face", face); if (muette) t.putBoolean("muette", true);
            return t;
        }
        @Nullable static Fault load(CompoundTag t) {
            Fault f = new Fault(t.getString("k")); f.kind = Kind.of(t.getString("kind")); if (f.kind == null) return null;
            f.cause = t.getString("cause"); f.label = t.getString("label"); f.console = t.getString("console");
            f.room = t.getString("room"); f.since = t.getLong("since"); f.repair = t.getDouble("rep"); f.face = t.contains("face") ? t.getInt("face") : -1; f.muette = t.getBoolean("muette");
            return f;
        }
    }

    final Map<String, Fault> faults = new LinkedHashMap<>();
    /** Seconde de jeu de la dernière avarie arrivée seule (−1 : aucune encore). */
    long derniere = -1;
    /** Seconde de jeu du dernier dommage de coque arrivé seul (−1 : aucun encore). */
    long derniereCoque = -1;
    private static Damage cached;
    private static MinecraftServer cachedServer;
    /** Les parois abîmées ont changé : à renvoyer aux clients. */
    private boolean panelsDirty = true;

    public static Damage get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Damage::new, Damage::load), NAME);
        cachedServer = server;
        return cached;
    }

    public Fault at(String key) { return faults.get(key); }
    public Fault at(Level level, BlockPos pos) { return faults.get(PowerGrid.key(level, pos)); }
    public boolean broken(Level level, BlockPos pos) { return at(level, pos) != null; }
    public int count() { return faults.size(); }
    public boolean any(Kind k) { for (Fault f : faults.values()) if (f.kind == k) return true; return false; }

    /* ------------------------------------------------------------ mettre en panne, percer */

    /** Met une machine en panne (sans effet si elle l'est déjà). */
    public Fault panne(ServerLevel level, BlockPos pos, String cause) { return inflict(level, pos, Kind.PANNE, cause, -1); }

    private Fault inflict(ServerLevel level, BlockPos pos, Kind kind, String cause, int face) {
        String key = PowerGrid.key(level, pos);
        Fault f = faults.get(key);
        if (f != null) return f;
        f = new Fault(key); f.kind = kind; f.cause = cause; f.since = System.currentTimeMillis(); f.face = face;
        BlockState st = level.getBlockState(pos);
        f.label = kind == Kind.COQUE ? "Coque" : level.getBlockEntity(pos) instanceof PowerNode n ? n.powerLabel() : fr.wecraft.rebirth.util.Noms.de(st);
        try { f.room = fr.wecraft.rebirth.power.ShipPlace.of(level, face >= 0 ? pos.relative(Direction.from3DDataValue(face)) : pos).room(); } catch (RuntimeException ignored) {}
        faults.put(key, f); setDirty();
        Vec3 c = centre(level, pos);
        if (kind == Kind.COQUE) {
            panelsDirty = true;
            level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, .6f); level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.2f, .4f);
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 30, .8, .8, .8, .3);
        } else {
            level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, .5f, 1.8f); level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, .7f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 30, .6, .6, .6, .1); level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 20, .5, .5, .5, .03);
        }
        if (level.getBlockEntity(pos) instanceof Machines.Fusion) { ShipStores st0 = ShipStores.get(level.getServer()); if (silence) st0.reacteur = Math.max(0, st0.reacteur - RebirthConfig.USURE_PANNE.get()); else st0.user(level.getServer(), RebirthConfig.USURE_PANNE.get()); }
        String ou = String.format(Locale.ROOT, "%s, %d %d %d", f.room, pos.getX(), pos.getY(), pos.getZ());
        if (!silence) ShipStores.alerte(level.getServer(), kind == Kind.COQUE ? "Dommage de coque (" + ou + ") : " + cause + ". L'air fuit." : f.label + " en panne (" + ou + ") : " + cause + ".", true);
        return f;
    }

    /** Milieu de ce qu'on voit : la machine entière, ou le bloc. */
    private static Vec3 centre(ServerLevel l, BlockPos p) { return l.getBlockEntity(p) instanceof GiantCoreBlockEntity g ? g.renderBox().getCenter() : Vec3.atCenterOf(p).add(0, .3, 0); }

    /** Machines qui peuvent tomber en panne d'elles-mêmes : celles qui font vivre le vaisseau. */
    static boolean essentielle(GiantCoreBlockEntity m) {
        return m instanceof Machines.Fusion || m instanceof Machines.Electrolyzer || m instanceof Machines.Recycler || m instanceof Machines.Hvac || m instanceof GravityCore || m instanceof JumpDrive
                || m instanceof AntimatterSynth || m instanceof Cuves.Ergol || m instanceof Cuves.Bouclier || m instanceof Nitrogen.Compactor || m instanceof Nitrogen.Digester || m instanceof Nitrogen.Cracker;
    }
    /** Machines essentielles chargées, dans la dimension du vaisseau. */
    /** Pièces où une machine est en panne : la lumière y grésille. */
    public static java.util.Set<String> piecesEnPanne(MinecraftServer s) {
        java.util.Set<String> r = new java.util.HashSet<>(); Damage d = get(s); if (d.count() == 0) return r;
        for (GiantCoreBlockEntity m : machines(s)) if (d.broken(m.getLevel(), m.getBlockPos())) r.add(fr.wecraft.rebirth.power.ShipPlace.of((ServerLevel) m.getLevel(), m.getBlockPos()).room());
        return r;
    }
    static List<GiantCoreBlockEntity> machines(MinecraftServer s) {
        List<GiantCoreBlockEntity> l = new ArrayList<>(); String d = RebirthConfig.SPACE_DIMENSION.get();
        for (GiantCoreBlockEntity m : GiantCoreBlockEntity.CHARGEES) if (essentielle(m) && !m.isRemoved() && m.getLevel() instanceof ServerLevel w && w.getServer() == s && w.dimension().location().toString().equals(d)) l.add(m);
        l.sort(java.util.Comparator.comparing((GiantCoreBlockEntity m) -> m.powerLabel()).thenComparing(m -> m.getBlockPos()));
        return l;
    }
    /** Une machine au hasard ; le réacteur deux fois moins souvent que les autres. */
    @Nullable Fault panneAuHasard(MinecraftServer s, String cause) {
        List<GiantCoreBlockEntity> l = new ArrayList<>();
        for (GiantCoreBlockEntity m : machines(s)) if (!broken(m.getLevel(), m.getBlockPos())) { l.add(m); if (!(m instanceof Machines.Fusion)) l.add(m); }
        if (l.isEmpty()) return null;
        GiantCoreBlockEntity m = l.get(s.overworld().random.nextInt(l.size()));
        return panne((ServerLevel) m.getLevel(), m.getBlockPos(), cause);
    }
    /** Une pièce au hasard dont une paroi donne sur l'espace. */
    @Nullable Fault coqueAuHasard(MinecraftServer s, String cause) {
        for (ServerLevel lv : s.getAllLevels()) {
            if (!lv.dimension().location().toString().equals(RebirthConfig.SPACE_DIMENSION.get()) || !CompartmentManager.isVacuumDimension(lv)) continue;
            List<Compartment> l = new ArrayList<>(); for (Compartment c : CompartmentManager.get(lv).all()) if (c.status() == Compartment.Status.SEALED && !c.positions().isEmpty()) l.add(c);
            for (int i = 0; i < 12 && !l.isEmpty(); i++) { Fault f = coque(lv, l.remove(lv.random.nextInt(l.size())), cause); if (f != null) return f; }
        }
        return null;
    }
    /** Enfonce un pan de paroi de cette pièce. Renvoie null si aucune paroi ne donne sur l'espace. */
    @Nullable public Fault coque(ServerLevel lv, Compartment c, String cause) {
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
        if (s == null) return null;
        return inflict(lv, (BlockPos) s[0], Kind.COQUE, cause, ((Direction) s[1]).get3DDataValue());
    }

    public void clear(String key) {
        Fault f = faults.remove(key);
        if (f == null) return;
        setDirty();
        if (f.kind == Kind.COQUE) {
            panelsDirty = true;
            ServerLevel lv = cachedServer == null ? null : PowerGrid.levelAt(cachedServer, f.key);
            if (lv != null) lv.destroyBlockProgress(breakerId(f), f.pos(), -1);
        }
    }

    public void forget(Level level, BlockPos pos) { clear(PowerGrid.key(level, pos)); }

    /** Une étape de réparation. `done[0]` passe à vrai quand c'est fini. */
    public String repairStep(ServerLevel level, BlockPos pos, ServerPlayer p, boolean[] done) {
        Fault f = at(level, pos);
        if (f == null) return null;
        if (f.repair <= 0 && !takeParts(p, 1)) return "Il faut un lot de pièces de rechange.";
        f.repair = Math.min(1, f.repair + 0.2);
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 6, .25, .2, .25, .1);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .35f, 1.6f);
        setDirty();
        if (f.repair < 1) return String.format(Locale.ROOT, "%s : réparation %d %%", f.label, Math.round(f.repair * 100));
        clear(f.key);
        done[0] = true;
        String qui = fr.wecraft.rebirth.identity.Identity.shipName(p);
        if (!f.console.isEmpty()) ConsoleFaults.done(level.getServer(), f.kind == Kind.COQUE ? "hull.breach" : "machine.fail", f.console, "réparé par " + qui);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, .7f, .9f);
        ShipStores.alerte(level.getServer(), (f.kind == Kind.COQUE ? "Coque réparée" : f.label + " : remise en marche") + " (" + f.room + ") par " + qui + ".", false);
        return f.kind == Kind.COQUE ? "Coque réparée." : f.label + " : en état de marche.";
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
        for (BlockPos p : keep) d.panne(sl, p, "explosion");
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

    @Nullable public static String engineBlock(MinecraftServer server) {
        for (GiantCoreBlockEntity m : machines(server)) if (m instanceof JumpDrive && get(server).broken(m.getLevel(), m.getBlockPos())) return "Moteur de saut en panne : à réparer à la trousse à outils (" + m.getBlockPos().toShortString() + ").";
        return null;
    }

    /** Coques percées dont la pièce est ventilée : ce sont elles qui vident la réserve d'oxygène. */
    public int fuites(MinecraftServer s) {
        int n = 0;
        for (Fault f : faults.values()) if (f.kind == Kind.COQUE && f.dir() != null) {
            ServerLevel lv = PowerGrid.levelAt(s, f.key); if (lv == null || !CompartmentManager.isVacuumDimension(lv)) continue;
            Compartment c = CompartmentManager.get(lv).at(f.pos().relative(f.dir())); if (c != null && ShipStores.get(s).ventilatedRooms().contains(c)) n++;
        }
        return n;
    }

    /* ------------------------------------------------------------ effets */

    private static int breakerId(Fault f) { return -1_000_000 - (f.key.hashCode() & 0xFFFFF); }

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        Damage d = get(server);
        if (d.panelsDirty || server.getTickCount() % 200 == 0) { d.panelsDirty = false; DamagePayloads.sendPanels(server, d); }
        if (server.getTickCount() % 20 != 7) return;
        Rythme.seconde(server, d);
        if (d.faults.isEmpty()) return;
        RandomSource rnd = server.overworld().getRandom();
        for (Fault f : new ArrayList<>(d.faults.values())) {
            ServerLevel lv = PowerGrid.levelAt(server, f.key);
            BlockPos pos = f.pos();
            if (lv == null || !lv.isLoaded(pos)) continue;
            if (lv.getBlockState(pos).isAir()) { d.clear(f.key); continue; }   // machine démontée, paroi remplacée
            if (f.kind == Kind.COQUE) { fuite(lv, f, pos, rnd); continue; }
            Vec3 c = centre(lv, pos);
            lv.sendParticles(ParticleTypes.SMOKE, c.x, c.y, c.z, 4, .5, .4, .5, .01);
            if (rnd.nextInt(3) == 0) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 6, .6, .4, .6, .2);
            if (rnd.nextInt(6) == 0) lv.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, .4f, 1.4f + rnd.nextFloat() * .4f);
        }
    }

    /** L'air de la pièce s'échappe : 1 % par seconde, que les bouches compensent tant que la réserve d'oxygène tient. */
    private static void fuite(ServerLevel lv, Fault f, BlockPos pos, RandomSource rnd) {
        Direction in = f.dir();
        if (in == null) return;
        if (lv.getGameTime() % 200 < 20) lv.destroyBlockProgress(breakerId(f), pos, 9);
        CompartmentManager cm = CompartmentManager.get(lv);
        Compartment c = cm.at(pos.relative(in));
        double p = 0;
        if (c != null && c.status() == Compartment.Status.SEALED && CompartmentManager.isVacuumDimension(lv)) {
            p = c.pressureKPa();
            for (Substance s : Substance.VALUES) c.gas().set(s, c.gas().get(s) * 0.99);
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

    /** Vrai le temps de créer une avarie silencieuse : rien n'est annoncé. */
    private static boolean silence;

    public static void event(MinecraftServer server, String text, String kind) {
        if (silence) return;
        fr.wecraft.rebirth.salle.Journal.ajouter(server, text);
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
        if (svc != null && svc.link() != null) svc.link().event("A.T.L.A.S.", text, kind);
    }

    /* ------------------------------------------------------------ console */

    /** Réponse de {@link #fault} quand l'avarie demandée n'est pas de son ressort. */
    public static final String SKIP = "\u0000";

    /**
     * Avarie déclenchée (ou levée) depuis la console. Cible : une machine, une pièce, ou rien (au hasard). Renvoie null si c'est fait, sinon pourquoi.
     */
    public static String fault(MinecraftServer server, String id, String key, String quoi, String cible, boolean on, boolean muette, @Nullable Compartment room) {
        silence = muette;
        try { return fault(server, id, key, quoi, cible, on, room, muette); } finally { silence = false; }
    }

    private static String fault(MinecraftServer server, String id, String key, String quoi, String cible, boolean on, @Nullable Compartment room, boolean muette) {
        Damage d = get(server); boolean coque = key.equals("hull.breach");
        if (!coque && !key.equals("machine.fail")) return SKIP;
        if (!on) { for (Fault f : new ArrayList<>(d.faults.values())) if (f.console.equals(id)) d.clear(f.key); return null; }
        Fault f;
        if (coque) {
            if (room == null) f = d.coqueAuHasard(server, "choc extérieur");
            else { ServerLevel lv = levelOf(server, room); f = lv == null ? null : d.coque(lv, room, "choc extérieur"); }
            if (f == null) return room == null ? "Aucune paroi du vaisseau ne donne sur l'espace." : "Aucune paroi de cette pièce ne donne sur l'espace.";
        } else if (quoi.equals("machine")) {
            ServerLevel lv = cible.isEmpty() ? null : PowerGrid.levelAt(server, cible); if (lv == null || !(lv.getBlockEntity(PowerGrid.posAt(cible)) instanceof PowerNode)) return "Machine introuvable.";
            if (d.at(cible) != null) return "Cette machine est déjà en panne.";
            f = d.panne(lv, PowerGrid.posAt(cible), "panne soudaine");
        } else if (quoi.equals("room")) {
            List<String> l = PowerGrid.get(server).devicesInRoom(cible); l.removeIf(k -> { ServerLevel w = PowerGrid.levelAt(server, k); return d.at(k) != null || w == null || !(w.getBlockEntity(PowerGrid.posAt(k)) instanceof GiantCoreBlockEntity g) || !essentielle(g); });
            if (l.isEmpty()) return "Aucune machine en état dans cette pièce.";
            String k = l.get(server.overworld().random.nextInt(l.size())); f = d.panne(PowerGrid.levelAt(server, k), PowerGrid.posAt(k), "panne soudaine");
        } else { f = d.panneAuHasard(server, "panne soudaine"); if (f == null) return "Aucune machine en état à bord."; }
        f.console = id; f.muette = muette; d.setDirty();
        return null;
    }

    @Nullable static ServerLevel levelOf(MinecraftServer server, Compartment c) { for (ServerLevel l : server.getAllLevels()) if (CompartmentManager.get(l).all().contains(c)) return l; return null; }

    public JsonArray telemetry() {
        JsonArray a = new JsonArray();
        for (Fault f : faults.values()) {
            BlockPos p = f.pos();
            JsonObject j = new JsonObject();
            j.addProperty("id", f.key); j.addProperty("label", f.label); j.addProperty("kind", f.kind.id); j.addProperty("kindName", f.kind.label); j.addProperty("cause", f.cause);
            j.addProperty("room", f.room); j.addProperty("since", f.since); j.addProperty("repair", Math.round(f.repair * 100)); if (!f.console.isEmpty()) j.addProperty("fault", f.console); if (f.muette) j.addProperty("silent", true);
            j.addProperty("x", p.getX()); j.addProperty("y", p.getY()); j.addProperty("z", p.getZ());
            a.add(j);
        }
        return a;
    }

    /** Les machines du bord et leur état, pour la console. */
    public static JsonArray machinesJson(MinecraftServer s) {
        JsonArray a = new JsonArray(); Damage d = get(s); PowerGrid g = PowerGrid.get(s);
        for (GiantCoreBlockEntity m : machines(s)) {
            JsonObject j = new JsonObject(); ServerLevel l = (ServerLevel) m.getLevel(); BlockPos p = m.getBlockPos();
            j.addProperty("id", PowerGrid.key(l, p)); j.addProperty("name", m.powerLabel()); j.addProperty("room", fr.wecraft.rebirth.power.ShipPlace.of(l, p).room());
            j.addProperty("st", d.broken(l, p) ? "panne" : !g.isOn(l, p) ? "eteinte" : m.running() ? "marche" : "arret"); a.add(j);
        }
        return a;
    }

    /** Parois abîmées : pour l'affichage côté client. */
    List<Fault> panels(String dim) {
        List<Fault> out = new ArrayList<>();
        for (Fault f : faults.values()) if (f.kind == Kind.COQUE && f.dim().equals(dim)) out.add(f);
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
        tag.put("faults", l); tag.putLong("derniere", derniere); tag.putLong("derniereCoque", derniereCoque);
        return tag;
    }

    static Damage load(CompoundTag tag, HolderLookup.Provider reg) {
        Damage d = new Damage();
        for (Tag t : tag.getList("faults", Tag.TAG_COMPOUND)) { Fault f = Fault.load((CompoundTag) t); if (f != null) d.faults.put(f.key, f); }
        d.derniere = tag.contains("derniere") ? tag.getLong("derniere") : -1; d.derniereCoque = tag.contains("derniereCoque") ? tag.getLong("derniereCoque") : -1;
        return d;
    }
}
