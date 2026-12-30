package fr.wecraft.rebirth.nav;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Données persistantes de navigation (dans l'Overworld) : catalogue, système actuel, carburant, saut, liaisons com. */
public final class NavState extends SavedData {
    private static final String ID = "rebirth_navigation";

    /** Catalogue édité (null = catalogue par défaut du mod). */
    @Nullable
    String catalogJson;
    @Nullable
    String current;
    /** "tanks" : somme des cuves de matière noire ; "manual" : valeur fixée par un admin. */
    String fuelMode = "tanks";
    double manualFuel;
    /** Cuves à matière noire : "dimension|x,y,z" → grammes. Fait autorité même quand la cuve n'est pas chargée. */
    final Map<String, Double> tanks = new LinkedHashMap<>();
    /** Saut en cours : destination, durée (s), direction, tick serveur de départ ; null = aucun. */
    @Nullable
    String jumpTo;
    int jumpSeconds;
    /** Système de départ du saut en cours ; destination annoncée (≠ jumpTo si une anomalie détourne le saut). */
    String jumpFrom, jumpAnnounced;
    /** Le prochain saut sera détourné vers un système à mi-chemin (commande admin). */
    boolean anomalyNext;
    /** Systèmes où le vaisseau est passé, dans l'ordre. */
    final java.util.Set<String> visited = new java.util.LinkedHashSet<>();
    /** Montée de la charge en Rethium du système de départ : heure de jeu du début (0 : calme), durée ; système où ressortira le saut dévié (vide : au hasard). */
    long chargeAt; int chargeTicks; String egare = "";
    /** Mondes dont le sol et l'air ont été analysés sur place : planète → qui et quand. */
    final Map<String, String> analyses = new LinkedHashMap<>();
    /** Mondes décrétés aptes à la colonisation : planète → les deux officiers. Cœurs de colonie encore à remettre : planète → personne. */
    final Map<String, String> decrets = new LinkedHashMap<>(), coeurs = new LinkedHashMap<>();
    /** Colonies posées : planète → { nom, jour, ouverte }. */
    final Map<String, CompoundTag> colonies = new LinkedHashMap<>();
    String jumpDirection = "north";
    long jumpElapsedMs;
    /** Meridian mobile : position dans le système, cap relatif (rad), vitesses et consignes (voir ShipMotion). */
    boolean poseSet;
    double sx, sy, sz, yaw, speed, yawRate, throttle, turn;
    /** Passerelle : planète visée par le pilote automatique (null = aucun) ; condition d'alerte (verte, jaune, rouge). */
    @Nullable
    String autoTarget;
    String alert = "verte";
    /** Horloge des astres (voir NavClock). */
    double clockFactor = 1, clockTime;
    long clockTick;
    /** Avant du vaisseau dans le monde (direction horizontale). */
    String forward = "east";
    /** Volume du vaisseau (exclu du mouvement inverse) ; absent = déduit des compartiments. */
    boolean zoneSet;
    int zx0, zy0, zz0, zx1, zy1, zz1;
    /** Liaisons com : id → (nom, dimension, position). */
    final Map<String, ComLinkInfo> comlinks = new LinkedHashMap<>();
    /** Naufragés de l'espace profond : UUID (entité ou navette) → système où ils sont restés. */
    final Map<String, String> stranded = new LinkedHashMap<>();
    /** Dernière planète visitée : UUID → id de planète (pour ressortir au bon endroit). */
    final Map<String, String> origins = new LinkedHashMap<>();

    public static final class ComLinkInfo {
        public String id, name, dimension;
        public double x, y, z;
        public long lastSeen;
        public boolean onSubLevel;

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id);
            t.putString("name", name == null ? id : name);
            t.putString("dim", dimension == null ? "" : dimension);
            t.putDouble("x", x);
            t.putDouble("y", y);
            t.putDouble("z", z);
            t.putLong("seen", lastSeen);
            t.putBoolean("sub", onSubLevel);
            return t;
        }

        static ComLinkInfo load(CompoundTag t) {
            ComLinkInfo c = new ComLinkInfo();
            c.id = t.getString("id");
            c.name = t.getString("name");
            c.dimension = t.getString("dim");
            c.x = t.getDouble("x");
            c.y = t.getDouble("y");
            c.z = t.getDouble("z");
            c.lastSeen = t.getLong("seen");
            c.onSubLevel = t.getBoolean("sub");
            return c;
        }
    }

    public static NavState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(NavState::new, NavState::load, null), ID);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (catalogJson != null) tag.putString("catalog", catalogJson);
        if (current != null) tag.putString("current", current);
        if (autoTarget != null) tag.putString("autoTarget", autoTarget);
        tag.putString("alert", alert);
        tag.putDouble("clockFactor", clockFactor);
        tag.putDouble("clockTime", clockTime);
        tag.putLong("clockTick", clockTick);
        tag.putString("fuelMode", fuelMode);
        tag.putBoolean("anomalyNext", anomalyNext);
        tag.putString("visited", String.join(",", visited));
        tag.putLong("chargeAt", chargeAt); tag.putInt("chargeTicks", chargeTicks); tag.putString("egare", egare);
        CompoundTag an = new CompoundTag(); analyses.forEach(an::putString); tag.put("analyses", an);
        CompoundTag de = new CompoundTag(), co = new CompoundTag(), cl = new CompoundTag(); decrets.forEach(de::putString); coeurs.forEach(co::putString); colonies.forEach(cl::put); tag.put("decrets", de); tag.put("coeurs", co); tag.put("colonies", cl);
        tag.putDouble("manualFuel", manualFuel);
        CompoundTag t = new CompoundTag();
        tanks.forEach(t::putDouble);
        tag.put("tanks", t);
        if (jumpTo != null) {
            CompoundTag j = new CompoundTag();
            j.putString("to", jumpTo);
            j.putInt("seconds", jumpSeconds);
            j.putString("dir", jumpDirection);
            j.putLong("elapsed", jumpElapsedMs);
            if (jumpFrom != null) j.putString("from", jumpFrom);
            if (jumpAnnounced != null) j.putString("announced", jumpAnnounced);
            tag.put("jump", j);
        }
        CompoundTag m = new CompoundTag();
        m.putBoolean("set", poseSet);
        m.putDouble("sx", sx); m.putDouble("sy", sy); m.putDouble("sz", sz); m.putDouble("yaw", yaw);
        m.putDouble("speed", speed); m.putDouble("yawRate", yawRate); m.putDouble("throttle", throttle); m.putDouble("turn", turn);
        m.putString("forward", forward);
        if (zoneSet) m.putIntArray("zone", new int[] {zx0, zy0, zz0, zx1, zy1, zz1});
        tag.put("motion", m);
        CompoundTag c = new CompoundTag();
        comlinks.forEach((k, v) -> c.put(k, v.save()));
        tag.put("comlinks", c);
        CompoundTag st = new CompoundTag();
        stranded.forEach(st::putString);
        tag.put("stranded", st);
        CompoundTag or = new CompoundTag();
        origins.forEach(or::putString);
        tag.put("origins", or);
        return tag;
    }

    private static NavState load(CompoundTag tag, HolderLookup.Provider registries) {
        NavState s = new NavState();
        if (tag.contains("catalog")) s.catalogJson = tag.getString("catalog");
        if (tag.contains("current")) s.current = tag.getString("current");
        if (tag.contains("autoTarget")) s.autoTarget = tag.getString("autoTarget");
        if (tag.contains("alert")) s.alert = tag.getString("alert");
        if (tag.contains("clockFactor")) { s.clockFactor = tag.getDouble("clockFactor"); s.clockTime = tag.getDouble("clockTime"); s.clockTick = tag.getLong("clockTick"); }
        s.fuelMode = tag.contains("fuelMode") ? tag.getString("fuelMode") : "tanks";
        s.manualFuel = tag.getDouble("manualFuel");
        CompoundTag t = tag.getCompound("tanks");
        for (String k : t.getAllKeys()) s.tanks.put(k, t.getDouble(k));
        if (tag.contains("jump")) {
            CompoundTag j = tag.getCompound("jump");
            s.jumpTo = j.getString("to");
            s.jumpSeconds = j.getInt("seconds");
            s.jumpDirection = j.getString("dir");
            s.jumpElapsedMs = j.getLong("elapsed");
            if (j.contains("from")) s.jumpFrom = j.getString("from");
            if (j.contains("announced")) s.jumpAnnounced = j.getString("announced");
        }
        s.anomalyNext = tag.getBoolean("anomalyNext");
        for (String q : tag.getString("visited").split(",")) if (!q.isEmpty()) s.visited.add(q);
        s.chargeAt = tag.getLong("chargeAt"); s.chargeTicks = tag.getInt("chargeTicks"); s.egare = tag.getString("egare");
        CompoundTag an = tag.getCompound("analyses"); for (String k : an.getAllKeys()) s.analyses.put(k, an.getString(k));
        CompoundTag de = tag.getCompound("decrets"), co = tag.getCompound("coeurs"), cl = tag.getCompound("colonies");
        for (String k : de.getAllKeys()) s.decrets.put(k, de.getString(k)); for (String k : co.getAllKeys()) s.coeurs.put(k, co.getString(k)); for (String k : cl.getAllKeys()) s.colonies.put(k, cl.getCompound(k));
        if (tag.contains("motion")) {
            CompoundTag m = tag.getCompound("motion");
            s.poseSet = m.getBoolean("set");
            s.sx = m.getDouble("sx"); s.sy = m.getDouble("sy"); s.sz = m.getDouble("sz"); s.yaw = m.getDouble("yaw");
            s.speed = m.getDouble("speed"); s.yawRate = m.getDouble("yawRate"); s.throttle = m.getDouble("throttle"); s.turn = m.getDouble("turn");
            if (m.contains("forward")) s.forward = m.getString("forward");
            int[] z = m.getIntArray("zone");
            if (z.length == 6) { s.zoneSet = true; s.zx0 = z[0]; s.zy0 = z[1]; s.zz0 = z[2]; s.zx1 = z[3]; s.zy1 = z[4]; s.zz1 = z[5]; }
        }
        CompoundTag c = tag.getCompound("comlinks");
        for (String k : c.getAllKeys()) s.comlinks.put(k, ComLinkInfo.load(c.getCompound(k)));
        CompoundTag st = tag.getCompound("stranded");
        for (String k : st.getAllKeys()) s.stranded.put(k, st.getString(k));
        CompoundTag or = tag.getCompound("origins");
        for (String k : or.getAllKeys()) s.origins.put(k, or.getString(k));
        return s;
    }
}
