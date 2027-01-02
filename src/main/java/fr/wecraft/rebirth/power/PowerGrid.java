package fr.wecraft.rebirth.power;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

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
 * Le courant du vaisseau, en une règle : tant qu'un réacteur à fusion tourne, tout est alimenté.
 *
 * <ul>
 *   <li><b>normal</b> : un réacteur tourne, tous les appareils allumés ont du courant ;</li>
 *   <li><b>secours</b> : plus de réacteur. Seule la survie reste alimentée (postes et ordinateurs, portes, tables de craft, bouches
 *       d'aération), l'éclairage passe au rouge. Une pile à combustible ou un banc de batteries à bord garde en plus la gravité et l'éclairage ;</li>
 *   <li><b>plombs</b> : les plombs ont sauté. Comme au secours, mais toutes les portes s'ouvrent, sauf les sas, celles qui donnent sur le vide et
 *       les biométriques, et le restent jusqu'au réarmement au réacteur à fusion (clic droit maintenu).</li>
 * </ul>
 *
 * Un compteur de pièce sert à couper ou rendre le courant d'une pièce ; chaque appareil a son propre bouton marche/arrêt.
 */
public final class PowerGrid extends SavedData {
    public static final TagKey<net.minecraft.world.level.block.Block> APPLIANCES = TagKey.create(Registries.BLOCK, RebirthMod.id("electric_appliances"));
    /** Blocs de survie : restent alimentés pendant un délestage. */
    public static final TagKey<net.minecraft.world.level.block.Block> SURVIVAL = TagKey.create(Registries.BLOCK, RebirthMod.id("power_survival"));
    private static final String NAME = "rebirth_power";
    private static final int STEP = 10; // ticks

    /** Plomb : de pièce (« room:&lt;compteur&gt; ») ou de pont (« deck:&lt;pont&gt; »). */
    public static final class Breaker {
        public final String id;
        public String name = "";
        public double rating;
        public boolean manualOpen, tripped;
        public String reason = "";
        public double health = 1.0;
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

    /** État d'un appareil au dernier calcul. */
    public record Served(double demand, double fraction, boolean vital, String panel, String label) {}

    private final Map<String, Breaker> breakers = new LinkedHashMap<>();
    private final Map<String, Panel> panels = new LinkedHashMap<>();
    /** Appareils connus (rattachement automatique). */
    private final Set<String> nodes = new HashSet<>();
    /** Appareils éteints (bouton marche/arrêt, ou depuis le site). */
    private final Set<String> cut = new HashSet<>();
    /** Pièces dont le courant est coupé depuis le site. */
    private final Set<String> roomsOff = new HashSet<>();
    private final Map<String, String[]> place = new HashMap<>();
    private final Map<String, Long> placeAt = new HashMap<>();
    /** Plombs sautés, et pourquoi. */
    private boolean plombs; private String plombsCause = "";
    private boolean secoursABord;
    private String mode = "normal";
    private final Map<String, Served> served = new HashMap<>();
    private int tick;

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

    /** Fait connaître un appareil au réseau (appelé à la pose, à l'usage, au chargement, ou quand il demande sa part). */
    public void register(Level level, BlockPos pos) {
        if (level.isClientSide || level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.deco.Grands.Decor) return;
        if (nodes.add(key(level, pos))) setDirty();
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
        boolean ch = nodes.remove(k) | cut.remove(k);
        place.remove(k); placeAt.remove(k);
        if (ch) setDirty();
    }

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
    public boolean plombsSautes() { return plombs; }
    public String plombsCause() { return plombsCause; }
    /** Plus de réacteur en marche (ou plombs sautés). */
    public boolean surSecours() { return !"normal".equals(mode); }
    public boolean isOn(Level level, BlockPos pos) { return !cut.contains(key(level, pos)); }

    /** Pièce (identifiant de la console) où se trouve ce bloc, "" si inconnue. */
    public String piece(ServerLevel level, BlockPos pos) { String[] pl = placeOf(level.getServer(), key(level, pos), level, pos, level.getGameTime()); return pl == null || pl[0] == null ? "" : pl[0]; }

    /** Éclairage : allumé, de secours (rouge) ou éteint. 0 éteint, 1 secours, 2 normal. */
    public int lightState(ServerLevel level, BlockPos pos) {
        String[] pl = placeOf(level.getServer(), key(level, pos), level, pos, level.getGameTime());
        return pl == null ? 2 : eclairage(pl[0], pl[1]);
    }
    /** La même chose pour un lieu déjà connu (joueurs : leur position change sans cesse, on ne la met pas en cache). */
    public int eclairage(String piece, String pont) {
        String[] pl = {piece, pont};
        if (roomsOff.contains(pl[0])) return 0;
        String m = roomMeter(pl[0]);
        Breaker rb = m == null ? null : breakers.get("room:" + m);
        if (rb != null && !rb.closed()) return 0;
        Breaker db = breakers.get("deck:" + pl[1]);
        if (db != null && !db.closed()) return 0;
        return "normal".equals(mode) || "secours".equals(mode) && secoursABord ? 2 : 1;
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
            if (be instanceof PowerNode) g.register(sl, be.getBlockPos());
            else if (be.getBlockState().is(APPLIANCES)) g.register(sl, be.getBlockPos());
        }
    }

    private String roomMeter(String room) {
        for (Panel p : new ArrayList<>(panels.values())) if (!p.deckMeter && room.equals(p.room)) return p.key;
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

    /** Auto-test : refait le calcul tout de suite. */
    public void calculer(MinecraftServer s) { step(s); }

    /** Deux fois par seconde : d'où vient le courant, et qui l'a. */
    private void step(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        // lieux des compteurs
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
        // d'où vient le courant
        fr.wecraft.rebirth.damage.Damage dmg = fr.wecraft.rebirth.damage.Damage.get(server);
        secoursABord = false;
        for (var m : fr.wecraft.rebirth.giant.GiantCoreBlockEntity.CHARGEES)
            if (m instanceof fr.wecraft.rebirth.giant.Machines.Secours && !m.isRemoved() && m.getLevel() instanceof ServerLevel l && l.getServer() == server && !dmg.broken(l, m.getBlockPos()) && isOn(l, m.getBlockPos())) { secoursABord = true; break; }
        String avant = mode;
        mode = plombs ? "plombs" : fr.wecraft.rebirth.giant.Machines.Fusion.enMarche(server) ? "normal" : "secours";
        if (!mode.equals(avant) && tick > 200) {
            if (mode.equals("secours") && avant.equals("normal")) fr.wecraft.rebirth.atmosphere.ShipStores.alerte(server, "Réacteur à l'arrêt : vaisseau sur le courant de secours.", true);
            else if (mode.equals("normal")) fr.wecraft.rebirth.atmosphere.ShipStores.alerte(server, "Courant rétabli dans tout le vaisseau.", false);
        }
        if (plombs && tick % 40 == 0) fr.wecraft.rebirth.door.Doors.relacher(server, true);

        served.clear();
        List<String> stale = new ArrayList<>();
        for (String k : new ArrayList<>(nodes)) {
            ServerLevel lv = levelOf(server, k);
            BlockPos pos = posOf(k);
            if (lv == null || !lv.isLoaded(pos)) continue;
            BlockEntity be = lv.getBlockEntity(pos);
            BlockState st = lv.getBlockState(pos);
            double d; boolean vital; String label;
            if (be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity pd && !pd.isController()) { stale.add(k); continue; }
            if (be instanceof PowerNode n) { d = n.powerDemand(); vital = n.vitalPower() || st.is(SURVIVAL); label = n.powerLabel(); }
            else if (st.is(APPLIANCES)) { d = Appliances.demand(lv, pos, st, be); vital = st.is(SURVIVAL); label = fr.wecraft.rebirth.util.Noms.de(st); }
            else { stale.add(k); continue; }
            String[] pl = placeOf(server, k, lv, pos, now);
            String meter = roomMeter(pl[0]);
            Breaker rb = meter == null ? null : breakers.get("room:" + meter), db = deck(pl[1]);
            boolean on = !cut.contains(k) && dmg.at(k) == null && !roomsOff.contains(pl[0]) && (rb == null || rb.closed()) && db.closed()
                    && (mode.equals("normal") || fr.wecraft.rebirth.monde.Mondes.de(lv) != null || vital || be instanceof fr.wecraft.rebirth.giant.GravityCore && secoursABord && !plombs);
            served.put(k, new Served(Math.max(0, d), on ? 1 : 0, vital, rb != null ? rb.id : db.id, label));
            if (on && d > 1) fr.wecraft.rebirth.atmosphere.Thermal.addJoules(lv, pos, d * 0.5 * STEP / 20.0);
        }
        for (String k : stale) { nodes.remove(k); place.remove(k); placeAt.remove(k); }
        setDirty();
    }

    /** Les plombs sautent : plus que le secours, et toutes les portes qui ne sont pas biométriques s'ouvrent. */
    public void sauter(MinecraftServer server, String cause) {
        if (plombs) return;
        plombs = true; plombsCause = cause; mode = "plombs"; setDirty();
        for (Panel p : new ArrayList<>(panels.values())) {
            ServerLevel lv = levelOf(server, p.key); BlockPos pos = posOf(p.key); if (lv == null || !lv.isLoaded(pos)) continue;
            lv.playSound(null, pos, fr.wecraft.rebirth.registry.ModSounds.BREAKER_TRIP.get(), SoundSource.BLOCKS, 1.4f, 1f);
            lv.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 12, .3, .3, .3, .2);
            Appliances.refreshPanel(lv, pos);
        }
        fr.wecraft.rebirth.door.Doors.relacher(server, true);
        fr.wecraft.rebirth.atmosphere.ShipStores.alerte(server, "Plombs sautés (" + cause + ") : les portes s'ouvrent, sauf les sas, celles qui donnent sur le vide et les biométriques. À réarmer au réacteur à fusion.", true);
    }
    /** Où réarmer, si un réacteur est à bord ; null : aucun réacteur, un compteur suffit. */
    @javax.annotation.Nullable
    public static String auReacteur(MinecraftServer server) {
        for (var f : new ArrayList<>(fr.wecraft.rebirth.giant.Machines.Fusion.LOADED)) if (!f.isRemoved() && f.getLevel() instanceof ServerLevel l && l.getServer() == server)
            return "Plombs sautés : ils se réarment au réacteur à fusion (" + f.getBlockPos().toShortString() + "), clic droit maintenu.";
        return null;
    }
    /** Réarme les plombs. Renvoie faux s'ils n'avaient pas sauté. */
    public boolean rearmer(MinecraftServer server, String qui) {
        if (!plombs) return false;
        plombs = false; plombsCause = ""; setDirty();
        for (Panel p : new ArrayList<>(panels.values())) { ServerLevel lv = levelOf(server, p.key); if (lv != null && lv.isLoaded(posOf(p.key))) Appliances.refreshPanel(lv, posOf(p.key)); }
        fr.wecraft.rebirth.door.Doors.relacher(server, false);
        fr.wecraft.rebirth.atmosphere.ShipStores.alerte(server, "Plombs réarmés" + (qui == null || qui.isEmpty() ? "" : " par " + qui) + ".", false);
        fr.wecraft.rebirth.damage.ConsoleFaults.done(server, "fuses.blow", null, "réarmés" + (qui == null || qui.isEmpty() ? "" : " par " + qui));
        return true;
    }

    String label(Breaker b) {
        if (!b.name.isEmpty()) return b.name;
        if (b.id.startsWith("room:")) { Panel p = panels.get(b.id.substring(5)); return p == null ? "pièce" : "Pièce " + p.room; }
        return b.id;
    }

    public static String fmt(double w) { return fr.wecraft.rebirth.energy.EnergyUnits.si(w, "W"); }

    /* ------------------------------------------------------------ commandes (site, compteurs) */

    /** Rend le courant d'un compteur coupé ; {@code repair} : le compteur est aussi réparé. */
    public String reset(MinecraftServer server, String id, boolean repair) {
        Breaker b = breakers.get(id);
        if (b == null && id.startsWith("deck:")) b = deck(id.substring(5));
        if (b == null) return "Compteur inconnu : " + id;
        if (repair) b.health = 1.0;
        if (b.health <= 0) return "Compteur détruit : réparez-le avec la trousse à outils.";
        b.tripped = false; b.reason = "";
        if (b.id.startsWith("room:")) { ServerLevel lv = levelOf(server, b.id.substring(5)); if (lv != null) Appliances.refreshPanel(lv, posOf(b.id.substring(5))); }
        setDirty();
        return null;
    }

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

    /* ------------------------------------------------------------ télémétrie */

    public JsonObject telemetry(MinecraftServer server) {
        JsonObject o = new JsonObject();
        o.addProperty("mode", mode);
        o.addProperty("blown", plombs); o.addProperty("why", plombsCause); o.addProperty("backup", secoursABord);
        JsonObject bs = new JsonObject();
        for (Breaker b : new ArrayList<>(breakers.values())) {
            JsonObject j = new JsonObject();
            j.addProperty("name", label(b));
            j.addProperty("kind", b.id.startsWith("deck:") ? "deck" : "room");
            j.addProperty("closed", b.closed());
            j.addProperty("open", b.manualOpen);
            j.addProperty("health", Math.round(b.health * 100));
            if (b.parent != null) j.addProperty("parent", b.parent);
            if (b.id.startsWith("room:")) { Panel p = panels.get(b.id.substring(5)); if (p != null) { j.addProperty("room", p.room); j.addProperty("deck", p.deck); } }
            else j.addProperty("deck", b.id.substring(5));
            bs.add(b.id, j);
        }
        o.add("breakers", bs);
        JsonArray devs = new JsonArray();
        for (var e : served.entrySet()) {
            JsonObject j = new JsonObject();
            String[] pl = place.get(e.getKey());
            j.addProperty("id", e.getKey());
            j.addProperty("label", e.getValue().label());
            j.addProperty("f", e.getValue().fraction());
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
            a.add(plombs ? 1 : b == null || b.closed() ? 0 : 2);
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
        o.addProperty("mode", mode); o.addProperty("blown", plombs); o.addProperty("why", plombsCause);
        JsonArray chain = new JsonArray();
        List<Breaker> list = new ArrayList<>();
        if (!p.deckMeter && breakers.get("room:" + k) != null) list.add(breakers.get("room:" + k));
        list.add(deck(p.deck));
        for (Breaker b : list) {
            JsonObject j = new JsonObject();
            j.addProperty("id", b.id); j.addProperty("name", label(b)); j.addProperty("closed", b.closed()); j.addProperty("open", b.manualOpen);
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
        ListTag cl = new ListTag(); for (String s : cut) { CompoundTag t = new CompoundTag(); t.putString("k", s); cl.add(t); } tag.put("cut", cl);
        ListTag rl = new ListTag(); for (String s : roomsOff) { CompoundTag t = new CompoundTag(); t.putString("k", s); rl.add(t); } tag.put("roomsOff", rl);
        tag.putBoolean("plombs", plombs); tag.putString("plombsCause", plombsCause);
        return tag;
    }

    static PowerGrid load(CompoundTag tag, HolderLookup.Provider reg) {
        PowerGrid g = new PowerGrid();
        for (Tag t : tag.getList("breakers", Tag.TAG_COMPOUND)) {
            Breaker b = Breaker.load((CompoundTag) t);
            if (b.id.startsWith("section:")) continue; // les plombs de section n'existent plus
            b.tripped = false; b.reason = "";              // ni les plombs qui sautent un par un
            g.breakers.put(b.id, b);
        }
        for (Tag t : tag.getList("panels", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) t; Panel p = new Panel(c.getString("k")); p.deckMeter = c.getBoolean("deck"); g.panels.put(p.key, p); }
        for (Tag t : tag.getList("nodes", Tag.TAG_COMPOUND)) g.nodes.add(((CompoundTag) t).getString("k"));
        // anciens branchements à la trousse : les appareils deviennent des appareils connus
        CompoundTag lk = tag.getCompound("links"); g.nodes.addAll(lk.getAllKeys());
        for (Tag t : tag.getList("cut", Tag.TAG_COMPOUND)) g.cut.add(((CompoundTag) t).getString("k"));
        for (Tag t : tag.getList("roomsOff", Tag.TAG_COMPOUND)) g.roomsOff.add(((CompoundTag) t).getString("k"));
        g.plombs = tag.getBoolean("plombs"); g.plombsCause = tag.getString("plombsCause");
        return g;
    }
}
