package fr.wecraft.rebirth.damage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Avaries « système » du catalogue Meridian qui ne tiennent pas à un bloc : communications (brouillage, panne,
 * anomalie, perte de liaison navette), gravité déréglée ou coupée dans une pièce, brèche (paroi arrachée),
 * fuite de matière noire. Le brouillage peut aussi venir d'un joueur muni d'un boîtier d'intrusion.
 */
public final class SystemFaults extends SavedData {
    private static final String NAME = "rebirth_system_faults";

    /** comms.jam, comms.down, comms.anomaly, comms.shuttle (déclenchés depuis la console). */
    final Set<String> active = new HashSet<>();
    /** Pièce (identifiant de compartiment) → "chaos" (0–3 g, pics à 4 g) ou "off". */
    final Map<UUID, String> gravity = new HashMap<>();

    /* Brouilleurs portés (boîtier d'intrusion) : joueur → fin (ms). Pas sauvegardé. */
    private static final Map<UUID, long[]> JAMMERS = new ConcurrentHashMap<>();
    /** Écoutes parasites (anomalie) : joueur qui parle → joueur qui l'entend en plus. Lu par le pont vocal. */
    private static final Map<UUID, UUID> CROSSTALK = new ConcurrentHashMap<>();
    private static volatile boolean jamFlag, downFlag, anomalyFlag, shuttleFlag;
    private static final Set<UUID> REMOTE = ConcurrentHashMap.newKeySet();
    public static final long JAM_MS = 3 * 60_000L, JAM_DETECT_MS = 60_000L;

    private static SystemFaults cached; private static MinecraftServer cachedServer;
    public static SystemFaults get(MinecraftServer server) {
        if (cached == null || cachedServer != server) {
            cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(SystemFaults::new, SystemFaults::load), NAME);
            cachedServer = server;
            cached.flags();
        }
        return cached;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag a = new ListTag();
        for (String k : active) a.add(StringTag.valueOf(k));
        tag.put("active", a);
        CompoundTag g = new CompoundTag();
        for (var e : gravity.entrySet()) g.putString(e.getKey().toString(), e.getValue());
        tag.put("gravity", g);
        return tag;
    }

    static SystemFaults load(CompoundTag tag, HolderLookup.Provider reg) {
        SystemFaults s = new SystemFaults();
        for (var t : tag.getList("active", 8)) s.active.add(t.getAsString());
        CompoundTag g = tag.getCompound("gravity");
        for (String k : g.getAllKeys()) try { s.gravity.put(UUID.fromString(k), g.getString(k)); } catch (IllegalArgumentException ignored) {}
        return s;
    }

    private void flags() {
        jamFlag = active.contains("comms.jam") || !JAMMERS.isEmpty();
        downFlag = active.contains("comms.down");
        anomalyFlag = active.contains("comms.anomaly");
        shuttleFlag = active.contains("comms.shuttle");
    }

    /* ------------------------------------------------------------ état des communications */

    /** Brouillage (console ou boîtier). */
    public static boolean jammed() { return jamFlag; }
    /** Plus aucun appel. */
    public static boolean down() { return downFlag; }
    /** Appels qui se mélangent. */
    public static boolean anomaly() { return anomalyFlag; }
    /** Ce joueur est coupé du vaisseau (perte de liaison navette et hors du vaisseau). */
    public static boolean cutOff(UUID player) { return shuttleFlag && REMOTE.contains(player); }
    /** Écoute parasite de ce joueur, ou null. */
    @Nullable public static UUID crosstalk(UUID speaker) { return anomalyFlag ? CROSSTALK.get(speaker) : null; }

    /** Raison pour laquelle un appel entre ces deux joueurs échoue, ou null. */
    @Nullable
    public static String callBlocked(UUID a, @Nullable UUID b, RandomSource rnd) {
        if (downFlag) return "Réseau de communication hors service.";
        if (cutOff(a) || (b != null && cutOff(b))) return "Liaison avec le vaisseau perdue : correspondant injoignable.";
        if (fr.wecraft.rebirth.suit.Suit.commsDown(a) || (b != null && fr.wecraft.rebirth.suit.Suit.commsDown(b)))
            return "Combinaison sans batterie : communications coupées.";
        if (jamFlag && rnd.nextInt(2) == 0) return "Réseau brouillé : l'appel n'aboutit pas.";
        return null;
    }

    /** Texte d'appel abîmé par le brouillage. */
    public static String garble(String t, RandomSource rnd) {
        if (!jamFlag) return t;
        StringBuilder sb = new StringBuilder(t.length());
        for (char ch : t.toCharArray()) sb.append(ch != ' ' && rnd.nextInt(3) == 0 ? '░' : ch);
        return sb.toString();
    }

    /** Boîtier d'intrusion utilisé en l'air : brouille les communications quelques minutes. */
    public static void startJammer(ServerPlayer p) {
        long now = System.currentTimeMillis();
        long[] j = JAMMERS.get(p.getUUID());
        if (j != null && j[0] > now) {
            JAMMERS.remove(p.getUUID());
            p.displayClientMessage(Component.literal("Brouilleur coupé.").withStyle(ChatFormatting.GRAY), true);
        } else {
            JAMMERS.put(p.getUUID(), new long[] {now + JAM_MS, now, 0});
            p.displayClientMessage(Component.literal("Brouilleur actif : les communications du bord sont brouillées 3 minutes. Restez discret.").withStyle(ChatFormatting.DARK_PURPLE), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4f, 2f);
        }
        get(p.server).flags();
    }

    /* ------------------------------------------------------------ console */

    public static String fault(MinecraftServer server, String key, @Nullable Compartment room, boolean on) {
        SystemFaults s = get(server);
        switch (key) {
            case "comms.jam", "comms.down", "comms.anomaly", "comms.shuttle" -> {
                if (on) s.active.add(key); else s.active.remove(key);
                if (!on && key.equals("comms.jam")) JAMMERS.clear();
                s.setDirty(); s.flags();
                if (on && key.equals("comms.down")) fr.wecraft.rebirth.chip.ChipService.dropAllCalls(server, "Réseau coupé.");
                return null;
            }
            case "gravity.fault", "gravity.off" -> {
                if (room == null) return "Choisissez une pièce.";
                if (on) s.gravity.put(room.id, key.equals("gravity.off") ? "off" : "chaos"); else s.gravity.remove(room.id);
                s.setDirty();
                if (!on) { room.gravityOverride = Double.NaN; }
                return null;
            }
            case "hull.breach" -> {
                if (!on) return null;
                if (room == null) return "Choisissez une pièce.";
                ServerLevel lv = levelOf(server, room);
                if (lv == null) return "Pièce introuvable dans le monde.";
                return breach(lv, room) ? null : "Aucune paroi de cette pièce ne donne sur le vide.";
            }
            case "fuel.leak" -> {
                Damage d = Damage.get(server);
                if (!on) { for (Damage.Fault f : new ArrayList<>(d.faults.values())) if (f.kind == Damage.Kind.FUEL) d.clear(f.key); return null; }
                return fuelLeak(server, "avarie déclenchée") ? null : "Aucune cuve de matière noire à bord.";
            }
            default -> { return Damage.SKIP; }
        }
    }

    @Nullable
    static ServerLevel levelOf(MinecraftServer server, Compartment c) {
        for (ServerLevel l : server.getAllLevels()) if (CompartmentManager.get(l).all().contains(c)) return l;
        return null;
    }

    /** Brèche : la paroi (toute son épaisseur, 5 blocs au plus) qui sépare la pièce du vide est arrachée. */
    public static boolean breach(ServerLevel lv, Compartment c) {
        Object[] s = Damage.crackSpot(lv, c, lv.random);
        if (s == null) return false;
        BlockPos wall = (BlockPos) s[0];
        Direction out = ((Direction) s[1]).getOpposite();
        BlockPos q = wall;
        List<BlockPos> torn = new ArrayList<>();
        for (int t = 0; t < 5 && !lv.getBlockState(q).getCollisionShape(lv, q).isEmpty(); t++) { torn.add(q); q = q.relative(out); }
        for (BlockPos p : torn) {
            lv.levelEvent(2001, p, Block.getId(lv.getBlockState(p)));
            lv.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        lv.playSound(null, wall, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2f, 1.3f);
        lv.playSound(null, wall, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.5f, 0.5f);
        lv.sendParticles(ParticleTypes.EXPLOSION, wall.getX() + .5, wall.getY() + .5, wall.getZ() + .5, 3, .3, .3, .3, 0);
        Damage.event(lv.getServer(), String.format(java.util.Locale.ROOT, "Brèche : paroi arrachée (%d %d %d). Reboucher le trou.", wall.getX(), wall.getY(), wall.getZ()), "crit");
        return true;
    }

    /** Fuite de matière noire sur une cuve prise au hasard. */
    public static boolean fuelLeak(MinecraftServer server, String cause) {
        List<String> keys = fr.wecraft.rebirth.nav.Navigation.tankKeys();
        if (keys.isEmpty()) return false;
        String k = keys.get(server.overworld().random.nextInt(keys.size()));
        int bar = k.indexOf('|');
        ServerLevel lv = fr.wecraft.rebirth.nav.Navigation.level(server, k.substring(0, bar));
        String[] xyz = k.substring(bar + 1).split(",");
        if (lv == null || xyz.length != 3) return false;
        BlockPos pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
        Damage.get(server).inflict(lv, pos, Damage.Kind.FUEL, cause);
        return true;
    }

    /* ------------------------------------------------------------ boucle */

    private static int ticks;

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        SystemFaults s = get(server);
        ticks++;
        // Gravité déréglée : à chaque seconde une nouvelle valeur, pics brefs à 4 g.
        if (!s.gravity.isEmpty() && ticks % 5 == 0) {
            long now = System.currentTimeMillis();
            for (ServerLevel lv : server.getAllLevels())
                for (Compartment c : CompartmentManager.get(lv).all()) {
                    String mode = s.gravity.get(c.id);
                    if (mode == null) continue;
                    if (mode.equals("off")) { c.gravityOverride = 0; continue; }
                    RandomSource r = lv.random;
                    if (now < c.gravitySpikeUntil) continue;
                    if (r.nextInt(40) == 0) { c.gravityOverride = 4.0; c.gravitySpikeUntil = now + 300 + r.nextInt(500); }
                    else if (ticks % 20 == 0) c.gravityOverride = Math.round(r.nextDouble() * 30) / 10.0;
                }
        }
        if (ticks % 20 != 0) return;
        long now = System.currentTimeMillis();
        // Brouilleurs portés : expiration, repérage par l'ordinateur de bord au bout d'une minute.
        boolean changed = JAMMERS.entrySet().removeIf(en -> en.getValue()[0] < now || server.getPlayerList().getPlayer(en.getKey()) == null);
        for (var en : JAMMERS.entrySet()) {
            long[] j = en.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) continue;
            if (ticks % 60 == 0) p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 2, .2, .2, .2, .02);
            if (j[2] == 0 && now - j[1] > JAM_DETECT_MS) {
                j[2] = 1;
                String where;
                try { where = fr.wecraft.rebirth.power.ShipPlace.of(p.serverLevel(), p.blockPosition()).room(); } catch (RuntimeException ex) { where = "?"; }
                Damage.event(server, "Brouillage des communications détecté · source localisée : " + where + ".", "crit");
            }
        }
        if (changed) s.flags();
        // Perte de liaison : joueurs hors du vaisseau (navette, autre dimension).
        REMOTE.clear();
        if (shuttleFlag) {
            ServerLevel ship = shipLevel(server);
            for (ServerPlayer p : server.getPlayerList().getPlayers())
                if (ship == null || p.level() != ship || fr.wecraft.rebirth.nav.SableCompat.onSubLevel(p.level(), p.position())) REMOTE.add(p.getUUID());
            for (UUID u : REMOTE) fr.wecraft.rebirth.chip.ChipService.dropCallsOf(server, u, "Liaison avec le vaisseau perdue.");
        }
        // Anomalie : chaque appelant est entendu par une autre personne prise au hasard, qui change souvent.
        CROSSTALK.clear();
        if (anomalyFlag) {
            List<ServerPlayer> all = new ArrayList<>(server.getPlayerList().getPlayers());
            if (all.size() > 2) for (ServerPlayer p : all) {
                UUID peer = fr.wecraft.rebirth.chip.ChipService.peerOf(p.getUUID());
                if (peer == null) continue;
                ServerPlayer x = all.get(server.overworld().random.nextInt(all.size()));
                if (!x.getUUID().equals(p.getUUID()) && !x.getUUID().equals(peer)) CROSSTALK.put(p.getUUID(), x.getUUID());
            }
        }
        // Brouillage : les appels en cours coupent par moments.
        if (jamFlag && server.overworld().random.nextInt(25) == 0) fr.wecraft.rebirth.chip.ChipService.dropRandomCall(server, "Communication coupée (brouillage).");
    }

    private static ServerLevel shipCache; private static long shipAt;
    /** Dimension du vaisseau : celle qui compte le plus de compartiments. */
    @Nullable
    static ServerLevel shipLevel(MinecraftServer server) {
        long now = System.currentTimeMillis();
        if (shipCache != null && now - shipAt < 30_000) return shipCache;
        ServerLevel best = null; int n = 0;
        for (ServerLevel l : server.getAllLevels()) { int k = CompartmentManager.get(l).all().size(); if (k > n) { n = k; best = l; } }
        shipCache = best; shipAt = now;
        return best;
    }

    /** Pour Meridian : état des communications. */
    public static JsonObject telemetry(MinecraftServer server) {
        get(server);
        JsonObject o = new JsonObject();
        o.addProperty("jam", jamFlag);
        o.addProperty("jammer", !JAMMERS.isEmpty());
        o.addProperty("down", downFlag);
        o.addProperty("anomaly", anomalyFlag);
        o.addProperty("shuttle", shuttleFlag);
        o.addProperty("remote", REMOTE.size());
        return o;
    }

    static { RebirthMod.LOGGER.debug("Avaries système prêtes"); }
}
