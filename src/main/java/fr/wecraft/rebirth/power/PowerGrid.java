package fr.wecraft.rebirth.power;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Réseau électrique du vaisseau, en une règle.
 *
 * <pre>
 *  Salle des machines (réacteur, piles, batteries) ──► compteur de PONT ──► compteur de PIÈCE (facultatif) ──► appareils
 * </pre>
 *
 * <ul>
 *   <li>Chaque appareil se rattache tout seul au compteur de sa pièce, ou à défaut à celui de son pont.</li>
 *   <li>Tout consomme : machines, lumières, portes, ordinateurs, tables, fours… Chaque appareil s'allume ou s'éteint.</li>
 *   <li>Si la consommation dépasse la production (batteries comprises), les plombs de pont sautent : <b>délestage</b>.
 *       Seule la survie reste alimentée (air, lumières passées au rouge, portes, ordinateurs et postes, tables de
 *       craft, chaîne du carburant, gravité). Pour relancer, on réarme les plombs de pont une fois la production
 *       suffisante.</li>
 *   <li>Avaries : un plomb (pièce ou pont) qui saute sans raison, un incendie électrique près d'un compteur.</li>
 * </ul>
 */
public final class PowerGrid extends SavedData {
    public static final TagKey<net.minecraft.world.level.block.Block> APPLIANCES = TagKey.create(Registries.BLOCK, RebirthMod.id("electric_appliances"));
    /** Blocs de survie : restent alimentés pendant un délestage. */
    public static final TagKey<net.minecraft.world.level.block.Block> SURVIVAL = TagKey.create(Registries.BLOCK, RebirthMod.id("power_survival"));
    private static final String NAME = "rebirth_power";
    private static final int STEP = 10; // ticks
    private static final double LIGHT_W = 12;

    /** Plomb : de pièce (« room:&lt;compteur&gt; ») ou de pont (« deck:&lt;pont&gt; »). */
    public static final class Breaker {
        public final String id;
        public String name = "";
        public double rating;
        public boolean manualOpen, tripped;
        public String reason = "";
        public double health = 1.0;
        public double load, vitalLoad, want;
        public String parent;
        Breaker(String id, double rating) { this.id = id; this.rating = rating; }
        public boolean closed() { return !manualOpen && !tripped && health > 0; }
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id); t.putString("name", name); t.putDouble("rating", rating);
            t.putBoolean("open", manualOpen); t.putBoolean("tripped", tripped); t.putString("reason", reason); t.putDouble("health", health);
            return t;
        }
        static Breaker load(CompoundTag t) {
            Breaker b = new Breaker(t.getString("id"), t.getDouble("rating"));
            b.name = t.getString("name"); b.manualOpen = t.getBoolean("open"); b.tripped = t.getBoolean("tripped");
            b.reason = t.getString("reason"); b.health = t.contains("health") ? t.getDouble("health") : 1.0;
            return b;
        }
    }

    /** Compteur (de pièce ou de pont) posé dans le vaisseau. */
    public static final class Panel {
        public final String key;
        public String room = "?", section, deck = "?";
        public boolean deckMeter;
        long placeAt = -1;
        Panel(String key) { this.key = key; }
    }

    /**
     * Systèmes, du plus prioritaire au moins prioritaire. Quand la production ne suffit plus, on coupe d'abord le confort,
     * puis les machines, puis l'éclairage normal (secours rouge), puis les portes ; la survie passe en dernier. L'équipage
     * peut aussi couper un système à la main.
     */
    public enum Sys {
        SURVIE("Survie"), PORTES("Portes et sécurité"), ECLAIRAGE("Éclairage"), MACHINES("Machines"), CONFORT("Confort");
        public final String label;
        Sys(String l) { label = l; }
        public static Sys of(String s) { for (Sys x : values()) if (x.name().equalsIgnoreCase(s)) return x; return null; }
    }
    /** Systèmes coupés à la main. */
    private final Set<Sys> sysOff = java.util.EnumSet.noneOf(Sys.class);
    /** Systèmes coupés par manque de production au dernier calcul. */
    private final Set<Sys> sysShed = java.util.EnumSet.noneOf(Sys.class);
    private final Map<Sys, Double> sysDemand = new java.util.EnumMap<>(Sys.class);
    public boolean sysOn(Sys s) { return !sysOff.contains(s) && !sysShed.contains(s); }
    public boolean sysManualOff(Sys s) { return sysOff.contains(s); }
    public boolean sysShed(Sys s) { return sysShed.contains(s); }
    public double sysDemand(Sys s) { return sysDemand.getOrDefault(s, 0.0); }
    public String setSys(Sys s, boolean on) {
        if (on) sysOff.remove(s); else sysOff.add(s);
        setDirty();
        return null;
    }
    public double production() { return production; }
    /** Plombs de pont, dans l'ordre des ponts. */
    public List<Breaker> deckBreakers() {
        List<Breaker> l = new ArrayList<>();
        for (Breaker b : new ArrayList<>(breakers.values())) if (b.id.startsWith("deck:")) l.add(b);
        l.sort(java.util.Comparator.comparing(b -> b.id));
        return l;
    }
    public String breakerLabel(Breaker b) { return label(b); }
    public double demandW() { return demand; }
    public double batteryStored() { return batteryStored; }
    public double batteryCapacity() { return batteryCapacity; }
    public double batteryW() { return batteryW; }

    static Sys sysOf(BlockEntity be, BlockState st, boolean vital) {
        if (vital) return Sys.SURVIE;
        if (be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity || be instanceof fr.wecraft.rebirth.security.SecurityReaderBlockEntity
                || st.getBlock().getDescriptionId().contains("card_reader") || st.getBlock().getDescriptionId().contains("camera")) return Sys.PORTES;
        if (be instanceof PowerNode) return Sys.MACHINES;
        return Sys.CONFORT;
    }

    /** État d'un appareil au dernier calcul. */
    public record Served(double demand, double fraction, boolean vital, String panel, String label) {}

    private final Map<String, Breaker> breakers = new LinkedHashMap<>();
    private final Map<String, Panel> panels = new LinkedHashMap<>();
    /** Appareils connus (rattachement automatique). */
    private final Set<String> nodes = new HashSet<>();
    /** générateurs, batteries */
    private final Set<String> sources = new HashSet<>();
    /** Appareils éteints (bouton marche/arrêt, ou depuis le site). */
    private final Set<String> cut = new HashSet<>();
    /** Pièces dont le courant est coupé depuis le site. */
    private final Set<String> roomsOff = new HashSet<>();
    private final Map<String, String[]> place = new HashMap<>();
    private final Map<String, Long> placeAt = new HashMap<>();
    private double production, demand, delivered, batteryW, batteryStored, batteryCapacity, vitalDemand;
    private String mode = "normal";
    private final Map<String, Served> served = new HashMap<>();
    /** pont → délestage en cours (plomb sauté faute de production) */
    private final Set<String> shedDecks = new HashSet<>();
    private final List<String> events = new ArrayList<>();
    private int tick, lights;

    private static Map<String, String> roomSections = new HashMap<>();
    private static PowerGrid cached;
    private static MinecraftServer cachedServer;

    public static PowerGrid get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(PowerGrid::new, PowerGrid::load), NAME);
        cachedServer = server;
        return cached;
    }

    public static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    static BlockPos posOf(String key) {
        String[] p = key.split("\\|");
        return new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
    }

    static ServerLevel levelOf(MinecraftServer server, String key) {
        String dim = key.substring(0, key.indexOf('|'));
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim)));
    }

    public static ServerLevel levelAt(MinecraftServer server, String key) { return levelOf(server, key); }
    public static BlockPos posAt(String key) { return posOf(key); }

    /* ------------------------------------------------------------ configuration venue du Meridian */

    /** acl.power : { sections: {pièce: section}, roomsOff: [pièce…] } */
    public static void configure(JsonObject p) {
        Map<String, String> s = new HashMap<>();
        if (p.has("sections")) for (var e : p.getAsJsonObject("sections").entrySet()) s.put(e.getKey(), e.getValue().getAsString());
        roomSections = s;
        if (cached != null && p.has("roomsOff")) {
            cached.roomsOff.clear();
            for (var e : p.getAsJsonArray("roomsOff")) cached.roomsOff.add(e.getAsString());
            cached.setDirty();
        }
        if (cached != null) for (Panel pn : cached.panels.values()) pn.placeAt = -1;
    }

    static String sectionOfRoom(String room) { return roomSections.get(room); }

    /* ------------------------------------------------------------ compteurs, appareils, sources */

    public void addPanel(Level level, BlockPos pos) { addMeter(level, pos, false); }

    public void addMeter(Level level, BlockPos pos, boolean deck) {
        String k = key(level, pos);
        panels.computeIfAbsent(k, Panel::new).deckMeter = deck;
        if (!deck) breakers.computeIfAbsent("room:" + k, id -> new Breaker(id, 0));
        setDirty();
    }

    public void removePanel(Level level, BlockPos pos) {
        String k = key(level, pos);
        panels.remove(k);
        breakers.remove("room:" + k);
        setDirty();
    }

    public boolean isPanel(Level level, BlockPos pos) { return panels.containsKey(key(level, pos)); }

    public void addSource(Level level, BlockPos pos) { if (sources.add(key(level, pos))) setDirty(); }
    public void removeSource(Level level, BlockPos pos) { if (sources.remove(key(level, pos))) setDirty(); }

    /** Fait connaître un appareil au réseau (appelé à la pose, à l'usage, au chargement, ou quand il demande sa part). */
    public void register(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        if (nodes.add(key(level, pos))) setDirty();
    }

    /** Ancien branchement à la trousse : désormais automatique. */
    public String toggleLink(Level level, BlockPos device, BlockPos panel) {
        register(level, device);
        return "Raccordement automatique : l'appareil est relié au compteur de sa pièce, ou de son pont.";
    }

    /** Plomb qui alimente cet appareil (pièce si un compteur de pièce existe, sinon pont), ou null si inconnu. */
    public String linkOf(Level level, BlockPos device) {
        String[] pl = place.get(key(level, device));
        if (pl == null) return nodes.contains(key(level, device)) ? "deck:?" : null;
        String m = roomMeter(pl[0]);
        return m != null ? "room:" + m : "deck:" + pl[1];
    }

    /** Position du compteur qui alimente cet appareil (compteur de pièce, sinon compteur du pont), ou null. */
    @javax.annotation.Nullable
    public BlockPos meterPos(Level level, BlockPos device) {
        String l = linkOf(level, device);
        if (l == null) return null;
        if (l.startsWith("room:")) return posOf(l.substring(5));
        String deck = l.substring(5);
        String dim = level.dimension().location().toString();
        BlockPos best = null; double bd = Double.MAX_VALUE;
        for (Panel p : new ArrayList<>(panels.values())) if (p.deckMeter && deck.equals(p.deck) && p.key.startsWith(dim + "|")) {
            BlockPos q = posOf(p.key);
            double d = q.distSqr(device);
            if (d < bd) { bd = d; best = q; }
        }
        return best;
    }

    /** « compteur de la pièce (x y z) » / « compteur du pont P2 (x y z) » pour les fiches des machines. */
    public String meterText(Level level, BlockPos device) {
        String l = linkOf(level, device);
        if (l == null) return "aucun compteur";
        BlockPos m = meterPos(level, device);
        String c = m == null ? " (introuvable)" : " (" + m.getX() + " " + m.getY() + " " + m.getZ() + ")";
        return (l.startsWith("deck:") ? "compteur du pont " + l.substring(5) : "compteur de la pièce") + c;
    }

    public void forget(Level level, BlockPos pos) {
        String k = key(level, pos);
        boolean ch = nodes.remove(k) | sources.remove(k) | cut.remove(k);
        place.remove(k); placeAt.remove(k);
        if (ch) setDirty();
    }

    public List<BlockPos[]> linksNear(Level level, BlockPos center, double r) { return List.of(); }

    /* ------------------------------------------------------------ état pour les appareils */

    /** Part de la demande fournie à cet appareil au dernier calcul. Un appareil inconnu est enregistré et alimenté d'office. */
    public double fraction(Level level, BlockPos pos) {
        String k = key(level, pos);
        Served s = served.get(k);
        if (s == null) { register(level, pos); return cut.contains(k) ? 0 : 1; }
        return s.fraction;
    }

    public boolean powered(Level level, BlockPos pos) { return fraction(level, pos) > 0.5; }
    public Served served(Level level, BlockPos pos) { return served.get(key(level, pos)); }
    public Breaker breaker(String id) { return breakers.get(id); }
    public Panel panel(Level level, BlockPos pos) { return panels.get(key(level, pos)); }
    public String mode() { return mode; }
    public boolean isOn(Level level, BlockPos pos) { return !cut.contains(key(level, pos)); }

    /** Éclairage : allumé, de secours (rouge) ou éteint. 0 éteint, 1 secours, 2 normal. */
    public int lightState(ServerLevel level, BlockPos pos) {
        String[] pl = placeOf(level.getServer(), key(level, pos), level, pos, level.getGameTime());
        if (pl == null) return 2;
        if (roomsOff.contains(pl[0])) return 0;
        String m = roomMeter(pl[0]);
        Breaker rb = m == null ? null : breakers.get("room:" + m);
        if (rb != null && !rb.closed()) return 0;
        Breaker db = breakers.get("deck:" + pl[1]);
        if (db != null && (db.manualOpen || db.health <= 0)) return 0;
        if ((db != null && db.tripped) || "pénurie".equals(mode) || !sysOn(Sys.ECLAIRAGE)) return 1;
        return 2;
    }

    /* ------------------------------------------------------------ calcul */

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        PowerGrid g = get(e.getServer());
        if (++g.tick % STEP == 0) g.step(e.getServer());
    }

    /** Appareils posés : enregistrés tout de suite. */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        BlockState st = e.getPlacedBlock();
        if (st.is(APPLIANCES) || sl.getBlockEntity(e.getPos()) instanceof PowerNode) get(sl.getServer()).register(sl, e.getPos());
    }

    /** Chunk chargé : on recense ses appareils (mondes existants). */
    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || !(e.getChunk() instanceof LevelChunk ch)) return;
        PowerGrid g = get(sl.getServer());
        for (var be : ch.getBlockEntities().values()) {
            if (be instanceof PowerNode n && n.powerOffer() <= 0 && n.batteryCharge() <= 0) g.register(sl, be.getBlockPos());
            else if (be.getBlockState().is(APPLIANCES)) g.register(sl, be.getBlockPos());
        }
    }

    private String roomMeter(String room) {
        for (Panel p : new ArrayList<>(panels.values())) if (!p.deckMeter && room.equals(p.room)) return p.key;
        return null;
    }

    private String deckMeterOf(String deck) {
        for (Panel p : new ArrayList<>(panels.values())) if (p.deckMeter && deck.equals(p.deck)) return p.key;
        return null;
    }

    /** {pièce, pont} d'un appareil, mis en cache et rafraîchi toutes les 30 s. */
    private String[] placeOf(MinecraftServer server, String k, ServerLevel lv, BlockPos pos, long now) {
        String[] pl = place.get(k);
        Long at = placeAt.get(k);
        if (pl == null || at == null || now - at > 600 + (k.hashCode() & 127)) {
            ShipPlace sp = ShipPlace.of(lv, pos);
            pl = new String[] {sp.room(), sp.deck()};
            place.put(k, pl); placeAt.put(k, now);
        }
        return pl;
    }

    private Breaker deck(String deck) {
        Breaker b = breakers.computeIfAbsent("deck:" + deck, id -> new Breaker(id, 0));
        if (b.name.isEmpty()) b.name = "Pont " + deck;
        return b;
    }

    private record Dev(String key, double d, boolean vital, String label, String room, String deck, String feeder, int state, Sys sys) {}

    private void step(MinecraftServer server) {
        RandomSource rnd = server.overworld().getRandom();
        long now = server.overworld().getGameTime();
        // 1. Lieux des compteurs
        for (Panel p : new ArrayList<>(panels.values())) {
            if (p.placeAt < 0 || now - p.placeAt > 200) {
                ServerLevel lv = levelOf(server, p.key);
                if (lv != null && lv.isLoaded(posOf(p.key))) {
                    ShipPlace sp = ShipPlace.of(lv, posOf(p.key));
                    p.room = sp.room(); p.section = sp.section(); p.deck = sp.deck();
                    p.placeAt = now;
                }
            }
            if (p.deckMeter) deck(p.deck);
            else { Breaker rb = breakers.computeIfAbsent("room:" + p.key, id -> new Breaker(id, 0)); rb.parent = "deck:" + p.deck; deck(p.deck); }
        }
        for (Breaker b : new ArrayList<>(breakers.values())) { b.load = 0; b.vitalLoad = 0; b.want = 0; }

        // 2. Appareils : demande, survie, chemin
        fr.wecraft.rebirth.damage.Damage dmg = fr.wecraft.rebirth.damage.Damage.get(server);
        List<Dev> devs = new ArrayList<>();
        List<String> stale = new ArrayList<>();
        for (String k : new ArrayList<>(nodes)) {
            ServerLevel lv = levelOf(server, k);
            BlockPos pos = posOf(k);
            if (lv == null || !lv.isLoaded(pos)) continue;
            BlockEntity be = lv.getBlockEntity(pos);
            BlockState st = lv.getBlockState(pos);
            double d; boolean vital; String label;
            if (be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity pd && !pd.isController()) { stale.add(k); continue; }
            if (be instanceof PowerNode n) {
                if (n.powerOffer() > 0 || n.batteryCharge() > 0 || n.batteryDischarge() > 0) { if (sources.add(k)) setDirty(); }
                d = n.powerDemand(); vital = n.vitalPower() || st.is(SURVIVAL); label = n.powerLabel();
            } else if (st.is(APPLIANCES)) { d = Appliances.demand(lv, pos, st, be); vital = st.is(SURVIVAL); label = fr.wecraft.rebirth.util.Noms.de(st); }
            else { stale.add(k); continue; }
            String[] pl = placeOf(server, k, lv, pos, now);
            String meter = roomMeter(pl[0]);
            Breaker rb = meter == null ? null : breakers.get("room:" + meter);
            Breaker db = deck(pl[1]);
            var fault = dmg.at(k);
            boolean off = cut.contains(k) || fault != null;
            if (fault != null && fault.kind == fr.wecraft.rebirth.damage.Damage.Kind.SHORT) {
                Breaker first = rb != null ? rb : db;
                if (first.closed()) trip(server, first, "court-circuit sur « " + label + " »", rnd);
            }
            int state;
            if (roomsOff.contains(pl[0]) || (rb != null && !rb.closed()) || db.manualOpen || db.health <= 0) state = 0;
            else if (db.tripped) state = 1;
            else state = 2;
            double dd = off ? 0 : Math.max(0, d);
            if (state > 0) db.want += dd;
            if (state > 0 && (vital || state == 2)) { if (rb != null) { rb.load += dd; if (vital) rb.vitalLoad += dd; } db.load += dd; if (vital) db.vitalLoad += dd; }
            devs.add(new Dev(k, dd, vital, label, pl[0], pl[1], rb != null ? rb.id : db.id, off ? 0 : state, sysOf(be, st, vital)));
        }
        for (String k : stale) { nodes.remove(k); place.remove(k); placeAt.remove(k); }

        // Éclairage de bord : 12 W par lampe, compté en survie sur le pont (et la pièce)
        lights = 0;
        for (ServerLevel lv : server.getAllLevels()) {
            var store = fr.wecraft.rebirth.chip.ShipLights.positions(lv);
            if (store == null) continue;
            int n = 0;
            for (long l : store) {
                if (n++ > 4000) break;
                BlockPos pos = BlockPos.of(l);
                if (!lv.isLoaded(pos)) continue;
                if (fr.wecraft.rebirth.chip.ShipLights.isOff(lv, pos)) continue;   // éteint à l'interrupteur : ne consomme rien
                lights++;
                String[] pl = placeOf(server, key(lv, pos), lv, pos, now);
                if (roomsOff.contains(pl[0])) continue;
                String meter = roomMeter(pl[0]);
                Breaker rb = meter == null ? null : breakers.get("room:" + meter);
                if (rb != null) { if (!rb.closed()) continue; rb.load += LIGHT_W; rb.vitalLoad += LIGHT_W; }
                Breaker db = deck(pl[1]);
                if (db.manualOpen || db.health <= 0) continue;
                db.load += LIGHT_W; db.vitalLoad += LIGHT_W; db.want += LIGHT_W;
            }
        }

        // 3. Production et batteries
        double offer = 0, battDis = 0, battCh = 0;
        List<PowerNode> gens = new ArrayList<>(), batts = new ArrayList<>();
        batteryStored = 0; batteryCapacity = 0;
        for (String k : new ArrayList<>(sources)) {
            ServerLevel lv = levelOf(server, k);
            BlockPos pos = posOf(k);
            if (lv == null || !lv.isLoaded(pos) || !(lv.getBlockEntity(pos) instanceof PowerNode n)) continue;
            if (dmg.at(k) != null) continue;
            if (cut.contains(k)) { n.powerResult(0, 0, 0); continue; }      // interrupteur de salle levé : rien ne sort
            if (n.powerOffer() > 0) { offer += n.powerOffer(); gens.add(n); }
            if (n.batteryDischarge() > 0 || n.batteryCharge() > 0) {
                battDis += n.batteryDischarge(); battCh += n.batteryCharge(); batts.add(n);
                if (n instanceof BatteryInfo bi) { batteryStored += bi.storedJ(); batteryCapacity += bi.capacityJ(); }
            }
        }

        // 4. Délestage : la consommation dépasse ce que la salle des machines peut fournir → plombs de pont
        double vital = 0, other = 0;
        for (Breaker b : new ArrayList<>(breakers.values())) if (b.id.startsWith("deck:")) {
            if (b.manualOpen || b.health <= 0) continue;
            vital += b.vitalLoad;
            if (!b.tripped) other += b.load - b.vitalLoad;
        }
        double avail = offer + battDis;
        lastBattDis = batteryStored > 1000 ? battDis : 0;
        // 4a. Priorités par système : on coupe du moins prioritaire au plus prioritaire jusqu'à tenir dans la production
        sysDemand.clear();
        for (Dev v : devs) if (v.state > 0) sysDemand.merge(v.sys, v.d, Double::sum);
        sysDemand.merge(Sys.ECLAIRAGE, lights * LIGHT_W, Double::sum);
        Set<Sys> wasShed = java.util.EnumSet.copyOf(sysShed.isEmpty() ? java.util.EnumSet.noneOf(Sys.class) : sysShed);
        sysShed.clear();
        double want = 0;
        for (Sys x : Sys.values()) if (!sysOff.contains(x)) want += sysDemand.getOrDefault(x, 0.0);
        Sys[] order = Sys.values();
        for (int i = order.length - 1; i >= 1 && want > avail + 1; i--) {
            Sys x = order[i];
            if (sysOff.contains(x)) continue;
            double d = sysDemand.getOrDefault(x, 0.0);
            if (x == Sys.ECLAIRAGE) d *= 0.8;   // l'éclairage de secours reste
            if (d <= 0) continue;
            sysShed.add(x);
            want -= d;
        }
        for (Sys x : sysShed) if (!wasShed.contains(x))
            event(server, "Production insuffisante (" + fmt(avail) + ") : système « " + x.label + " » coupé pour préserver les plus prioritaires.");
        for (Sys x : wasShed) if (!sysShed.contains(x)) event(server, "Système « " + x.label + " » réalimenté.");
        // les appareils des systèmes coupés ne comptent plus sur leurs plombs
        if (!sysShed.isEmpty() || !sysOff.isEmpty()) for (Dev v : devs) {
            if (v.vital || sysOn(v.sys) || v.state == 0) continue;
            Breaker f = breakers.get(v.feeder);
            if (f != null) f.load -= v.d;
            Breaker db = breakers.get("deck:" + v.deck);
            if (db != null && db != f) db.load -= v.d;
        }
        vital = 0; other = 0;
        for (Breaker b : new ArrayList<>(breakers.values())) if (b.id.startsWith("deck:")) {
            if (b.manualOpen || b.health <= 0) continue;
            vital += b.vitalLoad;
            if (!b.tripped) other += Math.max(0, b.load - b.vitalLoad);
        }
        if (vital + other > avail + 1 && other > 0) {
            List<String> names = new ArrayList<>();
            for (Breaker b : new ArrayList<>(breakers.values()))
                if (b.id.startsWith("deck:") && b.closed() && b.load - b.vitalLoad > 0) {
                    b.tripped = true; b.reason = "délestage : consommation supérieure à la production";
                    shedDecks.add(b.id); names.add(label(b));
                    String m = deckMeterOf(b.id.substring(5));
                    ServerLevel lv = m == null ? null : levelOf(server, m);
                    if (lv != null) lv.playSound(null, posOf(m), fr.wecraft.rebirth.registry.ModSounds.BREAKER_TRIP.get(), SoundSource.BLOCKS, 1f, 0.9f);
                }
            event(server, String.format(Locale.ROOT, "Délestage : %s demandés pour %s disponibles. Plombs sautés : %s. Seule la survie reste alimentée ; réarmez les plombs de pont quand la production suffit.",
                    fmt(vital + other), fmt(avail), String.join(", ", names)));
            other = 0;
        }
        double fVital = vital <= 0 ? 1 : Math.min(1, avail / vital);
        boolean shedding = false;
        for (Breaker b : new ArrayList<>(breakers.values())) if (b.id.startsWith("deck:") && b.tripped && shedDecks.contains(b.id)) shedding = true;
        String newMode = fVital < 0.999 ? "pénurie" : shedding ? "délestage" : "normal";
        if (newMode.equals("pénurie") && !mode.equals("pénurie"))
            event(server, String.format(Locale.ROOT, "Pénurie : même la survie n'est plus couverte (%s demandés, %s disponibles).", fmt(vital), fmt(avail)));
        mode = newMode;

        // 5. Qui est alimenté ?
        served.clear();
        delivered = 0;
        for (Dev v : devs) {
            double f = switch (v.state) { case 2 -> v.vital ? fVital : 1; case 1 -> v.vital ? fVital : 0; default -> 0; };
            if (!v.vital && !sysOn(v.sys)) f = 0;
            if (v.state == 0 && !cut.contains(v.key) && dmg.at(v.key) == null) f = 0;
            served.put(v.key, new Served(v.d, f, v.vital, v.feeder, v.label));
            delivered += v.d * f;
            if (v.d > 0 && f > 0.5) { ServerLevel wl = levelOf(server, v.key); if (wl != null) dmg.wear(wl, posOf(v.key), v.d, STEP / 20.0, rnd); }
        }
        double used = delivered + lights * LIGHT_W * Math.min(1, fVital);
        double fromProd = Math.min(offer, used), fromBatt = used - fromProd;
        if (fromBatt <= 0) fromBatt = -Math.min(offer - fromProd, battCh); // charge avec le surplus
        production = offer; demand = vital + other; vitalDemand = vital; batteryW = -fromBatt;
        for (var e : served.entrySet()) {
            double w = e.getValue().demand() * Math.min(1, e.getValue().fraction());
            if (w < 1) continue;
            ServerLevel lv = levelOf(server, e.getKey());
            if (lv != null) fr.wecraft.rebirth.atmosphere.Thermal.addJoules(lv, posOf(e.getKey()), w * 0.5 * STEP / 20.0);
        }

        // 6. Avaries : plomb qui saute sans raison, incendie électrique près d'un compteur
        double perStep = STEP / 20.0 / 3600.0;
        if (!panels.isEmpty() || !breakers.isEmpty()) {
            if (rnd.nextDouble() < RebirthConfig.POWER_RANDOM_TRIPS_PER_HOUR.get() * perStep && fr.wecraft.rebirth.damage.Rythme.libre(server)) {
                List<Breaker> cands = new ArrayList<>();
                for (Breaker b : new ArrayList<>(breakers.values())) if (b.closed() && b.load > 0) cands.add(b);
                if (!cands.isEmpty()) fr.wecraft.rebirth.damage.Rythme.noter(server);
                if (!cands.isEmpty()) trip(server, cands.get(rnd.nextInt(cands.size())), "déclenchement intempestif", rnd);
            }
            if (!panels.isEmpty() && rnd.nextDouble() < RebirthConfig.POWER_FIRES_PER_HOUR.get() * perStep && fr.wecraft.rebirth.damage.Rythme.libre(server)) {
                fr.wecraft.rebirth.damage.Rythme.noter(server);
                List<String> ks = new ArrayList<>(panels.keySet());
                electricalFire(server, ks.get(rnd.nextInt(ks.size())), rnd);
            }
        }

        // 7. Retour aux générateurs et batteries
        gens.sort(java.util.Comparator.comparingInt(PowerNode::powerPriority));
        double left = fromProd + Math.max(0, -fromBatt);
        for (int i = 0; i < gens.size(); ) {
            int pr = gens.get(i).powerPriority(); int j = i; double grp = 0;
            while (j < gens.size() && gens.get(j).powerPriority() == pr) grp += gens.get(j++).powerOffer();
            double take = Math.min(left, grp); left -= take;
            for (int k = i; k < j; k++) { PowerNode g = gens.get(k); g.powerResult(1, grp > 0 ? g.powerOffer() * take / grp : 0, 0); }
            i = j;
        }
        if (fromBatt > 0) { for (PowerNode b : batts) b.powerResult(1, 0, battDis > 0 ? -fromBatt * b.batteryDischarge() / battDis : 0); }
        else { for (PowerNode b : batts) b.powerResult(1, 0, battCh > 0 ? -fromBatt * b.batteryCharge() / battCh : 0); }
        setDirty();
    }

    /** Incendie électrique : étincelles et départ de feu au pied d'un compteur. */
    public boolean electricalFire(MinecraftServer server, String meterKey, RandomSource rnd) {
        ServerLevel lv = levelOf(server, meterKey);
        if (lv == null || !lv.isLoaded(posOf(meterKey))) return false;
        BlockPos pos = posOf(meterKey);
        lv.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 30, .4, .4, .4, .3);
        lv.playSound(null, pos, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, .6f, 1.7f);
        for (int i = 0; i < 4; i++) Appliances.sparkFire(lv, pos, rnd);
        Panel p = panels.get(meterKey);
        event(server, "Incendie électrique près du compteur " + (p == null ? "" : p.deckMeter ? "du pont " + p.deck : "de la pièce " + p.room) + ".");
        return true;
    }

    private void trip(MinecraftServer server, Breaker b, String why, RandomSource rnd) {
        b.tripped = true;
        b.reason = why;
        shedDecks.remove(b.id);
        event(server, "Plomb « " + label(b) + " » sauté : " + why + ".");
        String m = b.id.startsWith("room:") ? b.id.substring(5) : deckMeterOf(b.id.substring(5));
        ServerLevel lv = m == null ? null : levelOf(server, m);
        if (lv != null) {
            BlockPos pos = posOf(m);
            lv.playSound(null, pos, fr.wecraft.rebirth.registry.ModSounds.BREAKER_TRIP.get(), SoundSource.BLOCKS, 1f, 1f);
            lv.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 12, .3, .3, .3, .2);
            Appliances.refreshPanel(lv, pos);
        }
    }

    String label(Breaker b) {
        if (!b.name.isEmpty()) return b.name;
        if (b.id.startsWith("room:")) { Panel p = panels.get(b.id.substring(5)); return p == null ? "pièce" : "Pièce " + p.room; }
        return b.id;
    }

    private void event(MinecraftServer server, String text) {
        fr.wecraft.rebirth.salle.Journal.ajouter(server, text);
        events.add(text);
        if (events.size() > 20) events.remove(0);
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
        if (svc != null && svc.link() != null) svc.link().event("Réseau électrique", text, "power");
    }

    public static String fmt(double w) { return fr.wecraft.rebirth.energy.EnergyUnits.si(w, "W"); }

    /* ------------------------------------------------------------ commandes (site, compteurs) */

    /** Réarme un plomb. Un plomb de pont ne se réarme que si la production couvre la consommation de son pont. */
    public String reset(MinecraftServer server, String id, boolean repair) {
        Breaker b = breakers.get(id);
        if (b == null && id.startsWith("deck:")) b = deck(id.substring(5));
        if (b == null) return "Plomb inconnu : " + id;
        if (repair) b.health = 1.0;
        if (b.health <= 0) return "Compteur détruit : réparez-le avec la trousse à outils.";
        if (b.id.startsWith("deck:") && shedDecks.contains(b.id)) {
            double need = b.want;
            for (Breaker o : breakers.values()) if (o.id.startsWith("deck:") && o != b && !o.manualOpen && o.health > 0) need += o.closed() ? o.load : o.vitalLoad;
            if (need > production + batteryDischargeNow()) {
                return String.format(Locale.ROOT, "Production insuffisante : %s nécessaires pour %s disponibles. Éteignez des appareils ou augmentez la production.",
                        fmt(need), fmt(production + batteryDischargeNow()));
            }
        }
        b.tripped = false; b.reason = "";
        shedDecks.remove(b.id);
        if (b.id.startsWith("room:")) { ServerLevel lv = levelOf(server, b.id.substring(5)); if (lv != null) Appliances.refreshPanel(lv, posOf(b.id.substring(5))); }
        setDirty();
        return null;
    }

    private double lastBattDis;
    private double batteryDischargeNow() { return Math.max(0, lastBattDis); }

    public String setOpen(MinecraftServer server, String id, boolean open) {
        Breaker b = breakers.get(id);
        if (b == null && id.startsWith("deck:")) b = deck(id.substring(5));
        if (b == null) return "Plomb inconnu : " + id;
        b.manualOpen = open;
        if (b.id.startsWith("room:")) { ServerLevel lv = levelOf(server, b.id.substring(5)); if (lv != null) Appliances.refreshPanel(lv, posOf(b.id.substring(5))); }
        setDirty();
        return null;
    }

    /** Éteint / rallume un appareil. */
    public String setCut(String deviceKey, boolean off) {
        if (off) cut.add(deviceKey); else cut.remove(deviceKey);
        setDirty();
        return null;
    }

    public boolean toggle(Level level, BlockPos pos) {
        String k = key(level, pos);
        register(level, pos);
        boolean nowOff = !cut.contains(k);
        setCut(k, nowOff);
        return !nowOff;
    }

    /** Coupe ou rend le courant d'une pièce (depuis le site). */
    public void setRoomOff(String room, boolean off) {
        if (off ? roomsOff.add(room) : roomsOff.remove(room)) setDirty();
    }

    public List<String> devicesInRoom(String room) {
        List<String> out = new ArrayList<>();
        for (String k : new ArrayList<>(nodes)) { String[] pl = place.get(k); if (pl != null && room.equals(pl[0])) out.add(k); }
        return out;
    }

    public List<String> panelsInRoom(String room) {
        List<String> out = new ArrayList<>();
        for (Panel p : new ArrayList<>(panels.values())) if (room.equals(p.room)) out.add(p.key);
        return out;
    }

    public void damagePanel(Level level, BlockPos pos, double amount) {
        Panel p = panels.get(key(level, pos));
        Breaker b = p == null ? null : p.deckMeter ? breakers.get("deck:" + p.deck) : breakers.get("room:" + p.key);
        if (b != null) { b.health = Math.max(0, b.health - amount); setDirty(); }
    }

    /** Avaries déclenchées depuis le site : plomb (pièce/pont) et incendie électrique. */
    public String fault(MinecraftServer server, String key, String roomOrDeck, boolean on) {
        RandomSource rnd = server.overworld().getRandom();
        switch (key) {
            case "power.breaker" -> {
                String m = roomMeter(roomOrDeck);
                Breaker b = m != null ? breakers.get("room:" + m) : null;
                if (b == null) { String[] pl = null; for (var e : place.entrySet()) if (roomOrDeck.equals(e.getValue()[0])) { pl = e.getValue(); break; } if (pl != null) b = deck(pl[1]); }
                if (b == null) return "Aucun compteur pour cette pièce.";
                if (on) trip(server, b, "avarie déclenchée", rnd); else { b.tripped = false; b.reason = ""; }
                return null;
            }
            case "power.deck" -> {
                Breaker b = deck(roomOrDeck);
                if (on) trip(server, b, "avarie déclenchée", rnd); else { b.tripped = false; b.reason = ""; shedDecks.remove(b.id); }
                return null;
            }
            case "power.fire" -> {
                if (!on) return null;
                String m = roomMeter(roomOrDeck);
                if (m == null) for (Panel p : new ArrayList<>(panels.values())) if (p.deckMeter && roomOrDeck.equals(p.deck)) m = p.key;
                if (m == null && !panels.isEmpty()) m = panels.keySet().iterator().next();
                if (m == null) return "Aucun compteur dans le vaisseau.";
                return electricalFire(server, m, rnd) ? null : "Compteur non chargé.";
            }
            default -> { return "?"; }
        }
    }

    /* ------------------------------------------------------------ télémétrie */

    public JsonObject telemetry(MinecraftServer server) {
        JsonObject o = new JsonObject();
        o.addProperty("mode", mode);
        o.addProperty("prod", Math.round(production));
        o.addProperty("demand", Math.round(demand));
        o.addProperty("vital", Math.round(vitalDemand));
        o.addProperty("delivered", Math.round(delivered));
        o.addProperty("battery", Math.round(batteryW));
        o.addProperty("batteryJ", Math.round(batteryStored));
        o.addProperty("batteryCapJ", Math.round(batteryCapacity));
        o.addProperty("lights", lights);
        JsonArray sys = new JsonArray();
        for (Sys x : Sys.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", x.name()); j.addProperty("label", x.label);
            j.addProperty("w", Math.round(sysDemand.getOrDefault(x, 0.0)));
            j.addProperty("off", sysOff.contains(x)); j.addProperty("shed", sysShed.contains(x));
            sys.add(j);
        }
        o.add("systems", sys);
        JsonObject bs = new JsonObject();
        for (Breaker b : new ArrayList<>(breakers.values())) {
            JsonObject j = new JsonObject();
            j.addProperty("name", label(b));
            j.addProperty("kind", b.id.startsWith("deck:") ? "deck" : "room");
            j.addProperty("load", Math.round(b.load));
            j.addProperty("vitalLoad", Math.round(b.vitalLoad));
            j.addProperty("closed", b.closed());
            j.addProperty("open", b.manualOpen);
            j.addProperty("tripped", b.tripped);
            j.addProperty("shed", shedDecks.contains(b.id));
            j.addProperty("reason", b.reason);
            j.addProperty("health", Math.round(b.health * 100));
            if (b.parent != null) j.addProperty("parent", b.parent);
            if (b.id.startsWith("room:")) { Panel p = panels.get(b.id.substring(5)); if (p != null) { j.addProperty("room", p.room); j.addProperty("deck", p.deck); } }
            else { j.addProperty("deck", b.id.substring(5)); j.addProperty("meter", deckMeterOf(b.id.substring(5)) != null); }
            bs.add(b.id, j);
        }
        o.add("breakers", bs);
        JsonArray devs = new JsonArray();
        for (var e : served.entrySet()) {
            JsonObject j = new JsonObject();
            String[] pl = place.get(e.getKey());
            j.addProperty("id", e.getKey());
            j.addProperty("label", e.getValue().label());
            j.addProperty("w", Math.round(e.getValue().demand()));
            j.addProperty("f", Math.round(e.getValue().fraction() * 100) / 100.0);
            j.addProperty("vital", e.getValue().vital());
            j.addProperty("panel", e.getValue().panel());
            j.addProperty("cut", cut.contains(e.getKey()));
            if (pl != null) { j.addProperty("room", pl[0]); j.addProperty("deck", pl[1]); }
            devs.add(j);
            if (devs.size() > 600) break;
        }
        o.add("devices", devs);
        JsonArray ro = new JsonArray();
        for (String r : roomsOff) ro.add(r);
        o.add("roomsOff", ro);
        JsonArray ev = new JsonArray();
        for (String s : events) ev.add(s);
        o.add("events", ev);
        events.clear();
        return o;
    }

    /** Compteurs et appareils sur le plan, par pont (vue réseau du site). */
    public JsonObject planJson(MinecraftServer server) {
        JsonObject out = new JsonObject();
        for (Panel p : new ArrayList<>(panels.values())) {
            ServerLevel lv = levelOf(server, p.key);
            if (lv == null) continue;
            BlockPos pos = posOf(p.key);
            double[] xz = fr.wecraft.rebirth.meridian.ShipSnapshot.planXZ(server, lv, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
            JsonObject d = deckJson(out, p.deck);
            JsonArray a = new JsonArray();
            Breaker b = p.deckMeter ? breakers.get("deck:" + p.deck) : breakers.get("room:" + p.key);
            a.add(Math.round(xz[0] * 10) / 10.0); a.add(Math.round(xz[1] * 10) / 10.0); a.add(p.deckMeter ? "deck:" + p.deck : "room:" + p.key);
            a.add(b == null ? 0 : b.closed() ? 0 : b.tripped ? 1 : 2);
            d.getAsJsonArray("panels").add(a);
        }
        for (var e : served.entrySet()) {
            ServerLevel lv = levelOf(server, e.getKey());
            String[] pl = place.get(e.getKey());
            if (lv == null || pl == null) continue;
            BlockPos pos = posOf(e.getKey());
            double[] xz = fr.wecraft.rebirth.meridian.ShipSnapshot.planXZ(server, lv, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
            JsonArray a = new JsonArray();
            a.add(Math.round(xz[0] * 10) / 10.0); a.add(Math.round(xz[1] * 10) / 10.0); a.add(e.getValue().panel()); a.add(Math.round(e.getValue().fraction() * 100) / 100.0);
            a.add(e.getValue().label()); a.add(e.getKey());
            deckJson(out, pl[1]).getAsJsonArray("devices").add(a);
        }
        return out;
    }

    private static JsonObject deckJson(JsonObject o, String deck) {
        if (!o.has(deck)) { JsonObject d = new JsonObject(); d.add("panels", new JsonArray()); d.add("devices", new JsonArray()); o.add(deck, d); }
        return o.getAsJsonObject(deck);
    }

    /** Écran d'un compteur : son plomb, celui du pont, ses appareils. */
    public JsonObject panelInfo(MinecraftServer server, Level level, BlockPos pos) {
        String k = key(level, pos);
        JsonObject o = new JsonObject();
        Panel p = panels.get(k);
        if (p == null) return o;
        o.addProperty("room", p.room); o.addProperty("deck", p.deck); o.addProperty("deckMeter", p.deckMeter);
        o.addProperty("mode", mode);
        o.addProperty("prod", Math.round(production)); o.addProperty("demand", Math.round(demand));
        JsonArray chain = new JsonArray();
        List<Breaker> list = new ArrayList<>();
        if (!p.deckMeter && breakers.get("room:" + k) != null) list.add(breakers.get("room:" + k));
        list.add(deck(p.deck));
        for (Breaker b : list) {
            JsonObject j = new JsonObject();
            j.addProperty("id", b.id); j.addProperty("name", label(b)); j.addProperty("rating", 0); j.addProperty("load", b.load);
            j.addProperty("closed", b.closed()); j.addProperty("tripped", b.tripped); j.addProperty("open", b.manualOpen); j.addProperty("reason", b.reason);
            j.addProperty("health", b.health);
            chain.add(j);
        }
        o.add("chain", chain);
        JsonArray devs = new JsonArray();
        String feeder = p.deckMeter ? "deck:" + p.deck : "room:" + k;
        for (var e : served.entrySet()) {
            Served s = e.getValue();
            if (!feeder.equals(s.panel()) && !(p.deckMeter && place.get(e.getKey()) != null && p.deck.equals(place.get(e.getKey())[1]))) continue;
            JsonObject j = new JsonObject();
            BlockPos dp = posOf(e.getKey());
            j.addProperty("label", s.label());
            j.addProperty("w", s.demand());
            j.addProperty("f", s.fraction());
            j.addProperty("vital", s.vital());
            j.addProperty("on", !cut.contains(e.getKey()));
            j.addProperty("pos", dp.getX() + " " + dp.getY() + " " + dp.getZ());
            devs.add(j);
            if (devs.size() > 80) break;
        }
        o.add("devices", devs);
        return o;
    }

    /* ------------------------------------------------------------ sauvegarde */

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag bl = new ListTag(); for (Breaker b : new ArrayList<>(breakers.values())) bl.add(b.save()); tag.put("breakers", bl);
        ListTag pl = new ListTag(); for (Panel p : new ArrayList<>(panels.values())) { CompoundTag t = new CompoundTag(); t.putString("k", p.key); t.putBoolean("deck", p.deckMeter); pl.add(t); } tag.put("panels", pl);
        ListTag nl = new ListTag(); for (String s : nodes) { CompoundTag t = new CompoundTag(); t.putString("k", s); nl.add(t); } tag.put("nodes", nl);
        ListTag sl = new ListTag(); for (String s : sources) { CompoundTag t = new CompoundTag(); t.putString("k", s); sl.add(t); } tag.put("sources", sl);
        ListTag cl = new ListTag(); for (String s : cut) { CompoundTag t = new CompoundTag(); t.putString("k", s); cl.add(t); } tag.put("cut", cl);
        ListTag rl = new ListTag(); for (String s : roomsOff) { CompoundTag t = new CompoundTag(); t.putString("k", s); rl.add(t); } tag.put("roomsOff", rl);
        ListTag dl = new ListTag(); for (String s : shedDecks) { CompoundTag t = new CompoundTag(); t.putString("k", s); dl.add(t); } tag.put("shed", dl);
        ListTag yl = new ListTag(); for (Sys x : sysOff) yl.add(net.minecraft.nbt.StringTag.valueOf(x.name())); tag.put("sysOff", yl);
        return tag;
    }

    static PowerGrid load(CompoundTag tag, HolderLookup.Provider reg) {
        PowerGrid g = new PowerGrid();
        for (Tag t : tag.getList("breakers", Tag.TAG_COMPOUND)) {
            Breaker b = Breaker.load((CompoundTag) t);
            if (b.id.startsWith("section:")) continue; // les plombs de section n'existent plus
            g.breakers.put(b.id, b);
        }
        for (Tag t : tag.getList("panels", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) t; Panel p = new Panel(c.getString("k")); p.deckMeter = c.getBoolean("deck"); g.panels.put(p.key, p); }
        for (Tag t : tag.getList("nodes", Tag.TAG_COMPOUND)) g.nodes.add(((CompoundTag) t).getString("k"));
        // anciens branchements à la trousse : les appareils deviennent des appareils connus
        CompoundTag lk = tag.getCompound("links"); g.nodes.addAll(lk.getAllKeys());
        for (Tag t : tag.getList("sources", Tag.TAG_COMPOUND)) g.sources.add(((CompoundTag) t).getString("k"));
        for (Tag t : tag.getList("cut", Tag.TAG_COMPOUND)) g.cut.add(((CompoundTag) t).getString("k"));
        for (Tag t : tag.getList("roomsOff", Tag.TAG_COMPOUND)) g.roomsOff.add(((CompoundTag) t).getString("k"));
        for (Tag t : tag.getList("shed", Tag.TAG_COMPOUND)) g.shedDecks.add(((CompoundTag) t).getString("k"));
        for (Tag t : tag.getList("sysOff", Tag.TAG_STRING)) { Sys x = Sys.of(t.getAsString()); if (x != null) g.sysOff.add(x); }
        return g;
    }

    public interface BatteryInfo { double storedJ(); double capacityJ(); }
}
