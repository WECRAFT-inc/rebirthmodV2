package fr.wecraft.rebirth.salle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.giant.Accessoires;
import fr.wecraft.rebirth.registry.ModSounds;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Salles préfabriquées posées dans une dimension : montage progressif, couche par couche, et retour en arrière. Ce qui se trouvait là
 * avant (blocs et contenus) est gardé avec la salle : la démonter rend le lieu tel qu'il était.
 */
public final class Chantiers extends SavedData {
    /** Une salle posée ou en cours de montage. */
    public static final class Pose {
        public final Salle salle; public final Salle.Lieu lieu; public final boolean nue; public final String qui; public final java.util.UUID id; public final long quand;
        /** Avancement : nombre d'éléments posés, blocs puis machines. */
        int fait; boolean fini;
        /** Posée par un organisateur : une fois montée, la salle devient une zone incassable, comme le reste du vaisseau. */
        boolean staff; int zone;
        /** Montée depuis son cœur : chaque bloc en part et vole jusqu'à sa place. Lancés : ceux qui sont en l'air ou posés. */
        boolean eclos; private int lances; private final java.util.ArrayDeque<int[]> vols = new java.util.ArrayDeque<>();
        private final LongArrayList cases = new LongArrayList(); private final IntArrayList etats = new IntArrayList(); private final List<BlockState> palette = new ArrayList<>(); private final List<CompoundTag> contenus = new ArrayList<>();
        private List<Salle.Bloc> ordre;
        Pose(Salle s, Salle.Lieu l, boolean nue, String qui, java.util.UUID id, long quand) { salle = s; lieu = l; this.nue = nue; this.qui = qui; this.id = id; this.quand = quand; }

        /** Ordre de montage : du bas vers le haut, du fond vers l'entrée. */
        List<Salle.Bloc> ordre() {
            if (ordre == null) { ordre = new ArrayList<>(); for (Salle.Bloc b : salle.blocs) if (!nue || !b.coque()) ordre.add(b); ordre.sort(eclos ? java.util.Comparator.comparingDouble(this::rang) : java.util.Comparator.comparingInt((Salle.Bloc b) -> b.y()).thenComparingInt(b -> -b.p()).thenComparingInt(b -> Math.abs(b.x()))); }
            return ordre;
        }
        /** Éclosion : le plancher s'étend en cercles depuis le cœur, les murs montent en tournant, le plafond se referme vers le centre. */
        private double rang(Salle.Bloc b) {
            Salle.Machine m = salle.machines.get(0); double x = b.x() - m.x(), z = b.p() - m.p() - (m.bloc().spec.d() - 1) / 2.0, d = Math.sqrt(x * x + z * z), a = (Math.atan2(z, x) + Math.PI) / (2 * Math.PI);
            return b.y() == salle.bas ? d + a * 0.6 : b.y() == salle.haut ? 10000 - d + a * 0.6 : 100 + b.y() * 20 + a * 19;
        }
        public int total() { return ordre().size() + salle.machines.size(); }
        public boolean fini() { return fini; }
        public int pourcent() { return fini ? 100 : 100 * fait / Math.max(1, total()); }
        public BlockPos plaque() { for (Salle.Bloc b : salle.blocs) if (b.etat().getBlock() instanceof PlaqueModule) return lieu.at(b.x(), b.y(), b.p()); return lieu.o(); }
    }

    private final List<Pose> poses = new ArrayList<>();
    public static Chantiers de(ServerLevel l) { return l.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Chantiers::new, Chantiers::charger), "rebirth_salles"); }
    public List<Pose> poses() { return poses; }

    /** Salle dont l'emprise contient ce point. */
    @Nullable public Pose a(BlockPos p) { for (Pose q : poses) if (q.salle.boite(q.lieu).contains(p.getCenter())) return q; return null; }

    /** Première case qui gêne, ou null. force : seuls les bords du monde et les autres salles arrêtent. */
    @Nullable public static BlockPos gene(ServerLevel l, Salle s, Salle.Lieu g, boolean nue, boolean force) {
        int r = s.largeur / 2;
        for (int y = s.bas; y <= s.haut; y++) for (int p = 0; p < s.profondeur; p++) for (int x = -r; x <= r; x++) {
            boolean mur = p == 0 || p == s.profondeur - 1 || Math.abs(x) == r || y == s.bas || y == s.haut;
            if (s.dehors(x, y, p)) continue; BlockPos q = g.at(x, y, p);
            if (l.isOutsideBuildHeight(q) || !l.getWorldBorder().isWithinBounds(q)) return q;
            if (force || nue && mur) continue;
            BlockState st = l.getBlockState(q);
            if (st.isAir() || st.canBeReplaced() || s.serie.equals("base") && terrain(l, q, st)) continue;
            if (p == 0 && l.getBlockEntity(q) == null && !fr.wecraft.rebirth.zone.Protected.at(l, q)) continue;          // la paroi d'entrée prend la place du mur visé
            return q;
        }
        return null;
    }

    /** Sol, roche et plantes d'un monde : une base s'y fait sa place. Ni minerai rare, ni bloc posé par quelqu'un. */
    public static boolean terrain(net.minecraft.world.level.Level l, BlockPos p, BlockState s) {
        return l.getBlockEntity(p) == null && s.getDestroySpeed(l, p) >= 0 && !fr.wecraft.rebirth.zone.Protected.at(l, p) && (s.getBlock() instanceof fr.wecraft.rebirth.monde.Mondes.Vivant || s.is(net.minecraft.tags.BlockTags.OVERWORLD_CARVER_REPLACEABLES) || s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.ICE));
    }
    /** Pieds d'une base : sous chaque coin et au milieu des grands côtés, jusqu'au sol, douze blocs au plus. */
    private static List<BlockPos> pieds(ServerLevel l, Salle s, Salle.Lieu g) {
        List<BlockPos> r = new ArrayList<>(); if (!s.serie.equals("base")) return r; int R = s.largeur / 2, D = s.profondeur - 1;
        for (int x : s.largeur > 9 ? new int[]{-R, 0, R} : new int[]{-R, R}) for (int p : s.profondeur > 9 ? new int[]{0, D / 2, D} : new int[]{0, D}) {
            if (s.ronde() && x != 0 && p != D / 2) continue;
            List<BlockPos> c = new ArrayList<>(); BlockPos q = g.at(x, s.bas - 1, p); int n = 0; while (n < 12 && !l.isOutsideBuildHeight(q) && (l.getBlockState(q).isAir() || l.getBlockState(q).canBeReplaced())) { c.add(q); q = q.below(); n++; } if (n < 12) r.addAll(c);
        }
        return r;
    }

    /** Monte la salle depuis son cœur (première machine du plan), qui se pose d'abord ; le reste en sort. */
    public Pose eclore(ServerLevel l, Salle s, Salle.Lieu g, String qui, java.util.UUID id) {
        Pose q = commencer(l, s, g, false, qui, id, true); Salle.Machine m = s.machines.get(0); BlockPos p = g.at(m.x(), m.y(), m.p());
        m.bloc().poser(l, p, s.facade(g, m)); Vec3 v = s.boite(g, m).getCenter(); l.playSound(null, v.x, v.y, v.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2f, 0.7f); l.sendParticles(ParticleTypes.END_ROD, v.x, v.y + 1, v.z, 160, 0.6, 1.2, 0.6, 0.18);
        return q;
    }
    public Pose commencer(ServerLevel l, Salle s, Salle.Lieu g, boolean nue, String qui, java.util.UUID id) { return commencer(l, s, g, nue, qui, id, false); }
    private Pose commencer(ServerLevel l, Salle s, Salle.Lieu g, boolean nue, String qui, java.util.UUID id, boolean eclos) {
        Pose q = new Pose(s, g, nue, qui, id, System.currentTimeMillis()); q.eclos = eclos; var pose = l.getServer().getPlayerList().getPlayer(id); q.staff = pose != null && (pose.isCreative() || pose.hasPermissions(2));
        Map<BlockState, Integer> ix = new HashMap<>(); int r = s.largeur / 2;
        // photographie du lieu : tout ce que la salle va toucher
        java.util.LinkedHashSet<BlockPos> touche = new java.util.LinkedHashSet<>();
        for (Salle.Bloc b : q.ordre()) touche.add(g.at(b.x(), b.y(), b.p()));
        for (Salle.Machine m : s.machines) touche.addAll(s.cases(g, m)); if (!nue) for (Salle.Porte d : s.portes) touche.addAll(s.cases(g, d)); List<BlockPos> pieds = nue ? List.of() : pieds(l, s, g); touche.addAll(pieds);
        for (int y = s.bas; y <= s.haut; y++) for (int p = 0; p < s.profondeur; p++) for (int x = -r; x <= r; x++) {
            boolean mur = p == 0 || p == s.profondeur - 1 || Math.abs(x) == r || y == s.bas || y == s.haut;
            if (nue && mur || s.dehors(x, y, p)) continue;
            BlockPos c = g.at(x, y, p); if (!l.getBlockState(c).isAir()) touche.add(c);
        }
        for (BlockPos c : touche) {
            BlockState st = l.getBlockState(c); q.cases.add(c.asLong()); q.etats.add(ix.computeIfAbsent(st, k -> { q.palette.add(k); return q.palette.size() - 1; }).intValue());
            BlockEntity be = l.getBlockEntity(c); if (be != null) { CompoundTag t = be.saveWithFullMetadata(l.registryAccess()); q.contenus.add(t); net.minecraft.world.Clearable.tryClear(be); }
        }
        // le volume se vide d'abord : ce qui doit rester libre le devient
        int solY = g.o().getY() + s.bas;   // éclosion : le sol reste sous les pieds jusqu'à ce que le plancher le remplace
        for (BlockPos c : touche) if (!l.getBlockState(c).isAir() && !(eclos && c.getY() == solY)) l.setBlock(c, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        for (BlockPos c : pieds) l.setBlock(c, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(fr.wecraft.rebirth.RebirthMod.id("poutre_treillis")).defaultBlockState(), Block.UPDATE_CLIENTS);
        poses.add(q); setDirty(); return q;
    }

    public static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        Chantiers c = de(l); if (c.poses.isEmpty()) return;
        for (Pose q : List.copyOf(c.poses)) if (!q.fini && l.isLoaded(q.lieu.o())) { if (q.eclos && q.fait < q.ordre().size()) c.envoler(l, q); else c.avancer(l, q, Math.max(10, q.ordre().size() / 90)); c.setDirty(); }
    }

    /** Éclosion : les blocs suivants quittent le cœur, ceux partis il y a VOL ticks se posent. Vingt secondes environ. */
    private void envoler(ServerLevel l, Pose q) {
        List<Salle.Bloc> o = q.ordre(); var tour = q.lieu.tour(); int n = Math.max(2, (o.size() + 399) / 400), t = l.getServer().getTickCount(); if (q.lances < q.fait) q.lances = q.fait;
        Salle.Machine m = q.salle.machines.get(0); BlockPos c = q.lieu.at(m.x(), m.y(), m.p()).relative(q.lieu.dir(), (m.bloc().spec.d() - 1) / 2);
        int k = Math.min(n, o.size() - q.lances);
        if (k > 0) {
            long[] cs = new long[k]; int[] es = new int[k]; for (int i = 0; i < k; i++) { Salle.Bloc b = o.get(q.lances + i); cs[i] = q.lieu.at(b.x(), b.y(), b.p()).asLong(); es[i] = Block.getId(b.etat().rotate(tour)); }
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersNear(l, null, c.getX(), c.getY(), c.getZ(), 128, new Montage(c, cs, es)); q.lances += k; q.vols.add(new int[]{t + Montage.VOL, k});
            float f = q.lances / (float) o.size(); if (t % 4 == 0) l.playSound(null, c.getX(), c.getY() + 2, c.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 0.6f + 1.2f * f); if (t % 2 == 0) l.sendParticles(ParticleTypes.END_ROD, c.getX() + .5, c.getY() + 3.2, c.getZ() + .5, 2, .2, .3, .2, .06);
        }
        while (!q.vols.isEmpty() && q.vols.peek()[0] <= t) avancer(l, q, q.vols.poll()[1]);
        if (q.vols.isEmpty() && q.lances >= o.size() && q.fait < o.size()) avancer(l, q, o.size() - q.fait);
    }

    /** Pose n éléments de plus. Les blocs d'abord, puis une machine tous les quatre ticks. */
    public void avancer(ServerLevel l, Pose q, int n) {
        List<Salle.Bloc> o = q.ordre(); var tour = q.lieu.tour(); var r = l.random;
        if (q.fait < o.size()) {
            int y0 = o.get(q.fait).y();
            for (int i = 0; i < n && q.fait < o.size(); i++, q.fait++) {
                Salle.Bloc b = o.get(q.fait); BlockPos p = q.lieu.at(b.x(), b.y(), b.p());
                l.setBlock(p, b.etat().rotate(tour), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (r.nextInt(9) == 0) { Vec3 v = p.getCenter(); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.x, v.y, v.z, 3, 0.4, 0.4, 0.4, 0.15); }
            }
            Vec3 v = q.salle.boite(q.lieu).getCenter(); double y = q.lieu.o().getY() + y0;
            if (l.getGameTime() % 3 == 0) l.playSound(null, v.x, y, v.z, r.nextInt(3) == 0 ? SoundEvents.ANVIL_LAND : SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.5f, 0.7f + r.nextFloat() * 0.6f);
            return;
        }
        int k = q.fait - o.size();
        if (k < q.salle.machines.size()) {
            if (n < Integer.MAX_VALUE / 2 && l.getGameTime() % 4 != 0) return;
            Salle.Machine m = q.salle.machines.get(k); BlockPos p = q.lieu.at(m.x(), m.y(), m.p()); q.fait++; if (q.eclos && l.getBlockState(p).is(m.bloc())) return; m.bloc().poser(l, p, q.salle.facade(q.lieu, m));
            if (m.lien() >= 0 && l.getBlockEntity(p) instanceof Accessoires.Accessoire a) { Salle.Machine c = q.salle.machines.get(m.lien()); a.lier(q.lieu.at(c.x(), c.y(), c.p())); }
            Vec3 v = q.salle.boite(q.lieu, m).getCenter(); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.x, v.y, v.z, 16, 0.6, 0.8, 0.6, 0.3); l.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8f, 0.6f + r.nextFloat() * 0.3f);
            return;
        }
        // portes, sur les cases laissées libres
        if (!q.nue) for (Salle.Porte d : q.salle.portes) { Direction dr = q.lieu.dir().getClockWise(); BlockPos p = q.lieu.at(d.x(), d.y(), d.p()); boolean libre = true; for (BlockPos c : q.salle.cases(q.lieu, d)) libre &= l.getBlockState(c).isAir(); if (libre) fr.wecraft.rebirth.door.Doors.placeForTest(l, p, d.w(), d.h(), q.lieu.dir().getOpposite(), dr, Direction.UP); }
        // dernière passe : garde-corps, voisins, air de la pièce
        for (Salle.Bloc b : o) { BlockPos p = q.lieu.at(b.x(), b.y(), b.p()); if (b.etat().getBlock() instanceof Passerelle || b.etat().getBlock() instanceof EscalierPasserelle) { BlockState s = l.getBlockState(p), t = s.getBlock() instanceof Passerelle ? Passerelle.regler(s, l, p) : s.getBlock() instanceof EscalierPasserelle ? EscalierPasserelle.regler(s, l, p) : s; if (t != s) l.setBlock(p, t, Block.UPDATE_CLIENTS); } }
        for (Salle.Bloc b : o) if (b.coque()) { BlockPos p = q.lieu.at(b.x(), b.y(), b.p()); l.updateNeighborsAt(p, l.getBlockState(p).getBlock()); }
        fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).markAllDirty();
        Vec3 v = q.salle.boite(q.lieu).getCenter(); l.playSound(null, v.x, v.y, v.z, ModSounds.LAME_FERME.get(), SoundSource.BLOCKS, 2f, 0.8f);
        q.fini = true;
        if (q.staff && !q.nue) { int r2 = q.salle.largeur / 2; q.zone = fr.wecraft.rebirth.zone.Protected.get(l.getServer()).add(l, q.lieu.at(-r2, q.salle.bas, 0), q.lieu.at(r2, q.salle.haut, q.salle.profondeur - 1), q.salle.nom).id(); }
        var p = l.getServer().getPlayerList().getPlayer(q.id); if (p != null) p.displayClientMessage(net.minecraft.network.chat.Component.literal(q.salle.nom + " montée" + (q.zone > 0 ? ", et protégée comme le reste du vaisseau" : "") + ". La plaque à droite de l'entrée permet de la démonter.").withStyle(net.minecraft.ChatFormatting.AQUA), false);
    }
    /** Tout d'un coup (auto-tests, commandes). */
    public void finir(ServerLevel l, Pose q) { for (int i = 0; i < 100000 && !q.fini; i++) avancer(l, q, Integer.MAX_VALUE - 8); setDirty(); }

    /** Démonte la salle et rend le lieu à son état d'avant. */
    public void demonter(ServerLevel l, Pose q) {
        if (q.zone > 0) fr.wecraft.rebirth.zone.Protected.get(l.getServer()).remove(q.zone);
        for (Salle.Machine m : q.salle.machines) { BlockPos p = q.lieu.at(m.x(), m.y(), m.p()); if (l.getBlockState(p).is(m.bloc())) l.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS); }
        for (int k = 0; k < 2; k++) for (int i = 0; i < q.cases.size(); i++) {
            BlockPos p = BlockPos.of(q.cases.getLong(i)); BlockState s = q.palette.get(q.etats.getInt(i));
            if (k == 0 ? !l.getBlockState(p).isAir() : !s.isAir()) l.setBlock(p, k == 0 ? Blocks.AIR.defaultBlockState() : s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
        for (CompoundTag t : q.contenus) { BlockPos p = BlockEntity.getPosFromTag(t); BlockEntity be = l.getBlockEntity(p); if (be != null) { be.loadWithComponents(t, l.registryAccess()); be.setChanged(); l.sendBlockUpdated(p, be.getBlockState(), be.getBlockState(), 3); } }
        for (int i = 0; i < q.cases.size(); i++) { BlockPos p = BlockPos.of(q.cases.getLong(i)); l.updateNeighborsAt(p, l.getBlockState(p).getBlock()); }
        fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).markAllDirty();
        l.playSound(null, q.lieu.o(), SoundEvents.ANVIL_DESTROY, SoundSource.BLOCKS, 1f, 0.6f);
        poses.remove(q); setDirty();
    }

    /* ------------------------------------------------------------ sauvegarde */

    private static Chantiers charger(CompoundTag t, HolderLookup.Provider r) {
        Chantiers c = new Chantiers(); var blocs = r.lookupOrThrow(Registries.BLOCK);
        for (Tag x : t.getList("poses", Tag.TAG_COMPOUND)) {
            CompoundTag n = (CompoundTag) x; Salle s = Salle.de(n.getString("salle")); if (s == null) continue;
            Pose q = new Pose(s, new Salle.Lieu(BlockPos.of(n.getLong("o")), Direction.from2DDataValue(n.getByte("dir"))), n.getBoolean("nue"), n.getString("qui"), n.hasUUID("id") ? n.getUUID("id") : new java.util.UUID(0, 0), n.getLong("quand"));
            q.fait = n.getInt("fait"); q.fini = n.getBoolean("fini"); q.staff = n.getBoolean("staff"); q.eclos = n.getBoolean("eclos"); q.zone = n.getInt("zone"); for (long l : n.getLongArray("cases")) q.cases.add(l); for (int i : n.getIntArray("etats")) q.etats.add(i);
            for (Tag b : n.getList("palette", Tag.TAG_COMPOUND)) q.palette.add(NbtUtils.readBlockState(blocs, (CompoundTag) b)); for (Tag b : n.getList("contenus", Tag.TAG_COMPOUND)) q.contenus.add((CompoundTag) b);
            c.poses.add(q);
        }
        return c;
    }
    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        ListTag l = new ListTag();
        for (Pose q : poses) {
            CompoundTag n = new CompoundTag(); n.putString("salle", q.salle.id); n.putLong("o", q.lieu.o().asLong()); n.putByte("dir", (byte) q.lieu.dir().get2DDataValue()); n.putBoolean("nue", q.nue); n.putString("qui", q.qui); n.putUUID("id", q.id); n.putLong("quand", q.quand); n.putInt("fait", q.fait); n.putBoolean("fini", q.fini); n.putBoolean("staff", q.staff); n.putBoolean("eclos", q.eclos); n.putInt("zone", q.zone);
            n.putLongArray("cases", q.cases.toLongArray()); n.putIntArray("etats", q.etats.toIntArray()); ListTag p = new ListTag(); for (BlockState s : q.palette) p.add(NbtUtils.writeBlockState(s)); n.put("palette", p); ListTag b = new ListTag(); b.addAll(q.contenus); n.put("contenus", b); l.add(n);
        }
        t.put("poses", l); return t;
    }
}
