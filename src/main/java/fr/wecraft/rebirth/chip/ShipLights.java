package fr.wecraft.rebirth.chip;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atlas.Atlas;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.chip.ShipLightBlock.Ambiance;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.fire.Incendies;
import fr.wecraft.rebirth.fire.ShipFires;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import fr.wecraft.rebirth.power.PowerGrid;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ambiance lumineuse du vaisseau. Tout bloc qui porte {@link ShipLightBlock#AMBIANCE} en fait partie. Du plus fort au plus faible :
 *
 * <pre>
 *   éjection, interrupteur, pièce coupée
 *   la pièce   azote, feu détecté, air qui s'échappe, alarme de la pièce          : elle clignote seule
 *   le bord    alerte générale (1 à 5), A.T.L.A.S. hors de contrôle ou éteint, secours
 *   l'heure    briefing, jour, relève, nuit, rapport ; une machine en panne fait grésiller sa pièce
 * </pre>
 *
 * Ce qui vaut pour tout le bord garde une couleur fixe sur les blocs : ses variations d'intensité sont dessinées par chaque
 * client (client/Lueurs.java), sans recalculer la lumière de milliers de blocs plusieurs fois par seconde.
 */
public final class ShipLights {
    private ShipLights() {}

    /** Régime d'un lieu : couleur, creux du clignotement (null : fixe) et sa demi-période en ticks, nom envoyé aux clients. */
    public record Regime(Ambiance haut, @Nullable Ambiance bas, int demi, String nom) {
        Regime(Ambiance a, String nom) { this(a, null, 0, nom); }
    }

    private static final int PER_TICK = 600, PRES = 56, MAX_VIFS = 700;
    private static final Map<ServerLevel, Integer> CURSOR = new HashMap<>();
    /** Éclairages qui clignotent ou grésillent en ce moment, avec leur régime. */
    private static final Map<ServerLevel, Map<Long, Regime>> VIFS = new HashMap<>();
    private static final Set<Long> INSTABLES = new HashSet<>();
    private static final Map<UUID, String> ENVOYE = new HashMap<>();
    private static Set<String> pannes = new HashSet<>();
    private static int ticks;

    /** Captures d'essai : le monde de test n'a pas de quoi alimenter vingt-neuf salles. */
    public static boolean essai;
    /** Captures d'essai : régime imposé partout. */
    @Nullable public static Regime force;

    /* ============================================================ régimes */

    public static Ambiance alertColor(String level) {
        if (level == null) return null;
        return switch (level) { case "1", "2" -> Ambiance.ALERTE_JAUNE; case "3" -> Ambiance.ALERTE_ORANGE; default -> Ambiance.ALERTE_ROUGE; };
    }
    public static Regime alerte(String n) { return new Regime(alertColor(n), "a" + n); }
    /** Alarme d'une seule pièce : plus le niveau monte, plus le clignotement se resserre (un éclat par seconde au plus). */
    public static Regime alarmePiece(String n) {
        int demi = switch (n) { case "1" -> 40; case "2" -> 30; case "3" -> 20; case "5" -> 10; default -> 15; };
        return new Regime(alertColor(n), n.equals("1") || n.equals("2") ? Ambiance.BAS_AMBRE : Ambiance.BAS_ROUGE, demi, "z" + n);
    }
    public static final Regime FEU = new Regime(Ambiance.INCENDIE, Ambiance.BAS_ROUGE, 15, "feu"), AZOTE = new Regime(Ambiance.AZOTE, Ambiance.BAS_BLEU, 10, "azote"),
            FUITE = new Regime(Ambiance.VIDE, Ambiance.BAS_BLEU, 20, "fuite"), VIDE = new Regime(Ambiance.VIDE, "vide"),
            REBELLE = new Regime(Ambiance.ATLAS, "atlas"), MANUEL = new Regime(Ambiance.MANUEL, "manuel"), SECOURS = new Regime(Ambiance.SECOURS, "secours");

    public static Ambiance phaseAmbiance() {
        return switch (ChipData.phaseNow().key()) {
            case "briefing" -> Ambiance.BRIEFING; case "jour" -> Ambiance.JOUR; case "releve" -> Ambiance.RELEVE;
            case "nuit" -> Ambiance.NUIT; case "rapport" -> Ambiance.RAPPORT; default -> Ambiance.HORS;
        };
    }
    private static Regime heure() { Ambiance a = phaseAmbiance(); return new Regime(a, a.getSerializedName()); }

    /** Sur un monde, une base s'éclaire seule : elle ne suit ni le courant de secours, ni les alertes, ni l'horloge du vaisseau. */
    private static boolean terre(ServerLevel l) { return fr.wecraft.rebirth.monde.Mondes.de(l) != null; }
    private static final Regime SOL = new Regime(Ambiance.JOUR, "");
    /** Régime d'une pièce ({@code c} null : hors de toute pièce connue, seul l'état du bord compte). {@code piece} : son nom dans le réseau électrique. */
    public static Regime regime(ServerLevel l, @Nullable Compartment c, String piece) {
        if (force != null) return force;
        long now = l.getGameTime();
        String id = c == null ? null : ShipSnapshot.roomId(l, c);
        if (c != null) {
            if (ShipFires.suppressing(c, now)) return AZOTE;
            if (Incendies.connu(c)) return FEU;
            if (!essai && !(terre(l) && !c.positions().isEmpty() && fr.wecraft.rebirth.monde.Colonie.dans(l, BlockPos.of(c.positions().iterator().nextLong()))) && RebirthConfig.LUMIERE_AIR.get() && !c.neuve() && c.status() != Compartment.Status.UNSCANNED && !c.positions().isEmpty()) {
                double p = c.pressureKPa();
                if (p < 2) return VIDE;
                if (p < 60 || c.status() == Compartment.Status.BREACHED) return FUITE;
            }
        }
        if (terre(l)) return SOL;
        String bord = ChipData.alarmShip();
        if (bord == null) {
            String a = ChipData.alarmFor(id); if (a == null && !piece.isEmpty()) a = ChipData.alarmFor(piece);
            if (a != null) return alarmePiece(a);
        } else return alerte(bord);
        if (Atlas.down()) return MANUEL;
        if (Atlas.hostile()) return REBELLE;
        return heure();
    }
    /** Sous le dôme d'une colonie, l'alerte de la base passe avant le reste, même dans une pièce ouverte sur l'extérieur. */
    private static Regime base(ServerLevel l, BlockPos p, Regime r) { int a = force == null && terre(l) ? fr.wecraft.rebirth.monde.Colonie.alerte(l, p) : 0; return a > 1 ? alerte("4") : a > 0 ? alerte("2") : r; }
    /** Lumière instable dans cette pièce : machine en panne, ou court-circuit qui couve. */
    private static boolean instable(ServerLevel l, @Nullable Compartment c, String piece) {
        return !piece.isEmpty() && pannes.contains(piece) || c != null && (pannes.contains(ShipSnapshot.roomId(l, c)) || Incendies.couve(c));
    }
    private static boolean ordinaire(Regime r) { return r.haut.ordinal() <= Ambiance.HORS.ordinal(); }

    @Nullable private static Compartment lieu(ServerLevel l, BlockPos p, BlockState s) {
        CompartmentManager cm = CompartmentManager.get(l);
        Compartment c = cm.at(p); if (c != null) return c;
        Direction f = s.hasProperty(DirectionalBlock.FACING) ? s.getValue(DirectionalBlock.FACING) : s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.DOWN;
        c = cm.at(p.relative(f)); if (c != null) return c;
        for (Direction d : Direction.values()) { c = cm.at(p.relative(d)); if (c != null) return c; }
        return null;
    }

    /** Ambiance voulue pour un éclairage. */
    public static Ambiance current(Level level, BlockPos pos, BlockState s) { return level instanceof ServerLevel sl ? voulu(sl, pos, s, null) : Ambiance.JOUR; }

    private static Ambiance voulu(ServerLevel l, BlockPos p, BlockState s, @Nullable Map<Compartment, Regime> vus) {
        Map<Long, Regime> vifs = VIFS.computeIfAbsent(l, k -> new HashMap<>()); long cle = p.asLong();
        vifs.remove(cle); INSTABLES.remove(cle);
        Ambiance fl = fr.wecraft.rebirth.eject.Ejection.flash(l, p);
        if (fl != null) return fl;                            // séquence d'éjection : clignotement rouge
        if (isOff(l, p)) return Ambiance.ETEINT;              // éteint à l'interrupteur
        PowerGrid g = PowerGrid.get(l.getServer()); int power = g.lightState(l, p);
        if (power == 0) return Ambiance.ETEINT;
        Compartment c = lieu(l, p, s); Regime r = c == null || vus == null ? null : vus.get(c);
        if (r == null) { r = regime(l, c, g.piece(l, p)); if (c != null && vus != null) vus.put(c, r); }
        r = base(l, p, r);
        if (ordinaire(r) || r == REBELLE) {
            if (power == 1 && !essai && force == null && !terre(l)) r = SECOURS;
            else if (enVague(l, p)) return Ambiance.MANUEL;
        }
        boolean gres = ordinaire(r) && force == null && instable(l, c, g.piece(l, p));
        if ((r.bas != null || gres) && vifs.size() < MAX_VIFS) { vifs.put(cle, r); if (gres) INSTABLES.add(cle); }
        return r.bas != null && creux(l, r) ? r.bas : r.haut;
    }
    private static boolean creux(ServerLevel l, Regime r) { return l.getGameTime() / r.demi % 2 == 1; }

    /* ============================================================ A.T.L.A.S. redémarre : la lumière repart du noyau et gagne le bord */

    private static ServerLevel vagueL; private static BlockPos vagueP; private static long vagueT = Long.MIN_VALUE / 2;
    private static final double VITESSE = 1.1;   // blocs par tick
    public static void vague(ServerLevel l, BlockPos p) { vagueL = l; vagueP = p.immutable(); vagueT = l.getGameTime(); }
    private static boolean enVague(ServerLevel l, BlockPos p) {
        if (vagueL != l) return false; long t = l.getGameTime() - vagueT;
        if (t < 0 || t > 600) { vagueL = null; return false; }
        return Math.sqrt(vagueP.distSqr(p)) > t * VITESSE;
    }

    /* ============================================================ temps */

    private static void mettre(ServerLevel l, BlockPos p, BlockState s, Ambiance a) { if (s.getValue(ShipLightBlock.AMBIANCE) != a) l.setBlock(p, s.setValue(ShipLightBlock.AMBIANCE, a), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); }

    public static void onTick(ServerTickEvent.Post e) {
        if (++ticks % 5 != 0) return;
        MinecraftServer srv = e.getServer();
        if (ticks % 40 == 0) pannes = Damage.piecesEnPanne(srv);
        for (ServerLevel level : srv.getAllLevels()) {
            Store st = store(level);
            if (st.lights.isEmpty()) continue;
            LongArrayList all = new LongArrayList(st.lights);
            int from = CURSOR.getOrDefault(level, 0), n = all.size();
            Map<Compartment, Regime> vus = new IdentityHashMap<>();
            for (int i = 0; i < Math.min(PER_TICK, n); i++) {
                long l = all.getLong((from + i) % n);
                BlockPos p = BlockPos.of(l);
                if (!level.isLoaded(p)) continue;
                BlockState s = level.getBlockState(p);
                if (!s.hasProperty(ShipLightBlock.AMBIANCE)) { st.lights.remove(l); st.setDirty(); continue; }
                mettre(level, p, s, voulu(level, p, s, vus));
            }
            CURSOR.put(level, (from + PER_TICK) % Math.max(1, n));
            battre(level);
        }
        if (ticks % 10 == 0) for (ServerPlayer p : srv.getPlayerList().getPlayers()) dire(srv, p);
    }

    /** Clignotements et grésillements : seulement là où quelqu'un peut les voir. */
    private static void battre(ServerLevel l) {
        Map<Long, Regime> vifs = VIFS.get(l); if (vifs == null || vifs.isEmpty() || l.players().isEmpty()) return;
        for (var en : new HashMap<>(vifs).entrySet()) {
            BlockPos p = BlockPos.of(en.getKey()); if (!l.isLoaded(p)) continue;
            boolean vu = false; for (ServerPlayer q : l.players()) if (q.distanceToSqr(p.getX(), p.getY(), p.getZ()) < PRES * PRES) { vu = true; break; }
            BlockState s = l.getBlockState(p); if (!s.hasProperty(ShipLightBlock.AMBIANCE)) { vifs.remove(en.getKey()); continue; }
            Regime r = en.getValue();
            if (INSTABLES.contains(en.getKey())) mettre(l, p, s, vu && l.random.nextInt(14) == 0 ? Ambiance.ETEINT : r.haut);
            else if (r.bas != null) mettre(l, p, s, vu && creux(l, r) ? r.bas : r.haut);
        }
    }

    /** Dit au client où il se trouve : il teinte la lumière autour de lui et la fait varier (respiration, éclats, battement de cœur). */
    private static void dire(MinecraftServer srv, ServerPlayer p) {
        ServerLevel l = p.serverLevel(); BlockPos at = BlockPos.containing(p.getEyePosition());
        Compartment c = CompartmentManager.get(l).at(at); JsonObject o = new JsonObject(); String nom = "";
        if (c != null || force != null || terre(l) && fr.wecraft.rebirth.monde.Colonie.alerte(l, at) > 0 || fr.wecraft.rebirth.nav.ShipMotion.aboard(srv, l, p.position())) {
            fr.wecraft.rebirth.power.ShipPlace ou = fr.wecraft.rebirth.power.ShipPlace.of(l, at); Regime r = base(l, at, regime(l, c, ou.room())); int power = PowerGrid.get(srv).eclairage(ou.room(), ou.deck());
            if (power == 1 && force == null && !essai && !terre(l) && (ordinaire(r) || r == REBELLE)) r = SECOURS; else if (ordinaire(r) && enVague(l, at)) r = MANUEL;
            nom = r.nom;
            if (r == REBELLE) { o.addProperty("m", Atlas.modulesRetires()); int t = Atlas.restant(); if (t >= 0) o.addProperty("t", t / 5 * 5); }
            if (ordinaire(r)) { ShipStores st = ShipStores.get(srv); double seuil = RebirthConfig.FEU_ETAT.get(); if (st.temps() && seuil > 0 && st.reacteur < seuil) o.addProperty("u", 1); }
        }
        if (terre(l) && fr.wecraft.rebirth.monde.Colonie.dans(l, at)) o.addProperty("b", fr.wecraft.rebirth.monde.Colonie.alerte(l, at));   // sur une base, l'onglet d'alerte est le sien
        o.addProperty("r", nom); String s = o.toString();
        if (!s.equals(ENVOYE.put(p.getUUID(), s))) PacketDistributor.sendToPlayer(p, new ChipPayloads.App("lumiere", s));
    }
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { ENVOYE.remove(e.getEntity().getUUID()); }
    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { VIFS.clear(); INSTABLES.clear(); CURSOR.clear(); ENVOYE.clear(); vagueL = null; pannes = new HashSet<>(); }

    /* ============================================================ registre */

    /** Tronçon chargé : les éclairages posés avant cette version, ou collés avec WorldEdit, rejoignent les autres. */
    public static void onChunk(ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !(e.getChunk() instanceof LevelChunk ch)) return;
        LevelChunkSection[] sec = ch.getSections(); Store st = null; boolean flammes = l.dimension().location().toString().equals(RebirthConfig.SPACE_DIMENSION.get());
        for (int i = 0; i < sec.length; i++) {
            LevelChunkSection q = sec[i];
            if (q == null || q.hasOnlyAir() || !q.maybeHas(b -> b.hasProperty(ShipLightBlock.AMBIANCE) || flammes && Incendies.estFlamme(b))) continue;
            if (st == null) st = store(l);
            int y0 = ch.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState b = q.getBlockState(x, y, z); boolean lampe = b.hasProperty(ShipLightBlock.AMBIANCE); if (!lampe && !(flammes && Incendies.estFlamme(b))) continue;
                BlockPos p = new BlockPos(ch.getPos().getMinBlockX() + x, y0 + y, ch.getPos().getMinBlockZ() + z);
                if (!lampe) Incendies.flammeVue(l, p); else if (st.lights.add(p.asLong())) st.setDirty();
            }
        }
    }

    public static void pose(BlockState s, Level l, BlockPos p, BlockState avant) { if (l instanceof ServerLevel sl && s.hasProperty(ShipLightBlock.AMBIANCE) && !avant.is(s.getBlock())) add(sl, p); }
    public static void retire(BlockState s, Level l, BlockPos p, BlockState apres) { if (l instanceof ServerLevel sl && s.hasProperty(ShipLightBlock.AMBIANCE) && !apres.is(s.getBlock())) remove(sl, p); }

    /** Positions des éclairages de bord de cette dimension. */
    public static LongOpenHashSet positions(ServerLevel level) { return store(level).lights; }

    public static void add(ServerLevel level, BlockPos pos) { Store s = store(level); if (s.lights.add(pos.asLong())) s.setDirty(); }
    public static void remove(ServerLevel level, BlockPos pos) {
        long k = pos.asLong(); Store s = store(level); boolean ch = s.lights.remove(k); ch |= s.off.remove(k); if (ch) s.setDirty();
        INSTABLES.remove(k); Map<Long, Regime> v = VIFS.get(level); if (v != null) v.remove(k);
    }

    /** Éclairage éteint à l'interrupteur ? */
    public static boolean isOff(ServerLevel level, BlockPos pos) { return store(level).off.contains(pos.asLong()); }

    /** Allume ou éteint un éclairage (interrupteur) et met son bloc à jour tout de suite. */
    public static void setOff(ServerLevel level, BlockPos pos, boolean off) {
        Store s = store(level);
        if (off ? s.off.add(pos.asLong()) : s.off.remove(pos.asLong())) s.setDirty();
        BlockState st = level.getBlockState(pos);
        if (st.hasProperty(ShipLightBlock.AMBIANCE)) mettre(level, pos, st, current(level, pos, st));
    }

    /** Auto-test : priorités, couleurs, creux, et une lampe de déco qui suit l'ordre donné. */
    @Nullable public static String autoTest(ServerLevel l, BlockPos p) {
        BlockState avant = l.getBlockState(p);
        try {
            Block b = fr.wecraft.rebirth.deco.Deco.BLOCS.get("spot_bord").get();
            l.setBlock(p, b.defaultBlockState(), 3);
            if (!positions(l).contains(p.asLong())) return "lampe de déco non suivie";
            int plein = l.getBlockState(p).getLightEmission(l, p);
            force = FEU; Ambiance a = current(l, p, l.getBlockState(p)); if (a != Ambiance.INCENDIE && a != Ambiance.BAS_ROUGE) return "feu : " + a;
            force = alerte("5"); if (current(l, p, l.getBlockState(p)) != Ambiance.ALERTE_ROUGE) return "alerte 5";
            force = MANUEL; mettre(l, p, l.getBlockState(p), current(l, p, l.getBlockState(p))); int bas = l.getBlockState(p).getLightEmission(l, p);
            if (bas >= plein || bas < 1) return "lumière en manuel " + bas + " contre " + plein;
            setOff(l, p, true); if (l.getBlockState(p).getLightEmission(l, p) != 0) return "interrupteur sans effet";
            for (String n : new String[]{"1", "2", "3", "4", "5"}) if (20 / (2.0 * alarmePiece(n).demi) > 1.01) return "clignotement trop rapide au niveau " + n;
            if (new Ambiance[]{alerte("1").haut, alerte("3").haut, alerte("4").haut}[1] != Ambiance.ALERTE_ORANGE) return "couleurs d'alerte";
            return null;
        } finally { force = null; l.setBlock(p, avant, 3); if (positions(l).contains(p.asLong()) && !avant.hasProperty(ShipLightBlock.AMBIANCE)) remove(l, p); }
    }

    static Store store(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_ship_lights");
    }

    public static final class Store extends SavedData {
        final LongOpenHashSet lights = new LongOpenHashSet(), off = new LongOpenHashSet();
        static Store load(CompoundTag t, HolderLookup.Provider r) { Store s = new Store(); for (long l : t.getLongArray("l")) s.lights.add(l); for (long l : t.getLongArray("off")) s.off.add(l); return s; }
        @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { t.put("l", new LongArrayTag(lights.toLongArray())); t.put("off", new LongArrayTag(off.toLongArray())); return t; }
    }
}
