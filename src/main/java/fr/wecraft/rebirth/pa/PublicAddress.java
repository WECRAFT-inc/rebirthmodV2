package fr.wecraft.rebirth.pa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Diffusion à bord : registre des haut-parleurs et micros, alarmes en boucle, signaux ponctuels,
 * passage à l'antenne et messages enregistrés (ces deux derniers via Simple Voice Chat, voir {@link PaVoice}).
 * L'état (alerte, cibles, haut-parleurs coupés) vient du Meridian (commande « pa.state »).
 */
public final class PublicAddress {
    /** Durée de chaque son, en ticks (pour le rejouer en boucle). */
    private static final Map<String, Integer> DURATION = Map.of("1", 104, "2", 1004, "3", 627, "4", 200, "5", 224);
    private static final float VOLUME = 4f;

    private static MinecraftServer server;
    private static Store store;
    private static boolean dirty = true;
    /** Implémentation vocale (Simple Voice Chat), ou null si absent. */
    @Nullable
    public static PaVoice voice;

    // État reçu du Meridian
    private static String alertLevel;
    private static Set<String> alertSpeakers = Set.of();
    private static String messageId;
    private static int messageInterval;
    private static final Map<String, String> roomAlarms = new HashMap<>();
    private static Set<String> disabled = Set.of();
    private static final Map<String, List<String>> micTargets = new HashMap<>();
    private static long alertStart, nextMessage;
    private static final Map<String, Long> roomStart = new HashMap<>();
    /** Messages enregistrés par niveau : niveau → {id, intervalle en s}. */
    private static final Map<String, Object[]> levelMsgs = new HashMap<>();
    private static final Map<String, Long> roomNextMsg = new HashMap<>();
    /** Début « à jouer au prochain tick » : la boucle part immédiatement, sans attendre un passage complet. */
    private static final long START_NOW = Long.MIN_VALUE;
    /** Signaux programmés : tick → (son, haut-parleurs). */
    private static final List<Object[]> scheduled = new ArrayList<>();
    /** Joueurs à l'antenne : joueur → micro. */
    private static final Map<UUID, String> onAir = new HashMap<>();

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) {
        server = e.getServer();
        store = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_pa");
        dirty = true;
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        server = null;
        store = null;
        onAir.clear();
        scheduled.clear();
        alertLevel = null;
        roomAlarms.clear();
        roomNextMsg.clear();
        levelMsgs.clear();
        PaAudio.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && onAir.containsKey(p.getUUID())) offAir(p, false);
        PaAudio.forget(e.getEntity().getUUID());
    }

    /** Nombre d'appareils enregistrés et alerte en cours (pour les tests). */
    public static String debugState() {
        return (store == null ? 0 : store.devices.size()) + "/" + alertLevel;
    }

    public static void markDirty() {
        dirty = true;
    }

    /* ------------------------------------------------------------ registre */

    static void report(Level level, PaDeviceBlockEntity be) {
        if (store == null || be.id().isEmpty() || !(level instanceof ServerLevel sl)) return;
        CompoundTag t = new CompoundTag();
        t.putString("dim", level.dimension().location().toString());
        t.put("pos", NbtUtils.writeBlockPos(be.getBlockPos()));
        t.putBoolean("speaker", be.isSpeaker());
        String room = roomOf(sl, be.getBlockPos(), be.getBlockState().getValue(PaDeviceBlock.FACING));
        if (room != null) t.putString("room", room);
        if (!t.equals(store.devices.get(be.id()))) {
            store.devices.put(be.id(), t);
            store.setDirty();
            dirty = true;
        }
    }

    static void forget(PaDeviceBlockEntity be) {
        if (store != null && store.devices.remove(be.id()) != null) {
            store.setDirty();
            dirty = true;
        }
    }

    @Nullable
    private static String roomOf(ServerLevel level, BlockPos pos, net.minecraft.core.Direction facing) {
        CompartmentManager cm = CompartmentManager.get(level);
        Compartment c = cm.at(pos.relative(facing));
        if (c == null) c = cm.at(pos);
        if (c == null) c = cm.adjacentTo(pos);
        return c == null ? null : ShipSnapshot.roomId(level, c);
    }

    private static void flush() {
        MeridianLink link = link();
        if (link == null || store == null) return;
        dirty = false;
        JsonObject o = new JsonObject();
        o.addProperty("type", "speakers");
        JsonArray sp = new JsonArray(), mics = new JsonArray();
        for (Map.Entry<String, CompoundTag> e : store.devices.entrySet()) {
            CompoundTag t = e.getValue();
            BlockPos p = NbtUtils.readBlockPos(t, "pos").orElse(BlockPos.ZERO);
            JsonObject j = new JsonObject();
            j.addProperty("id", e.getKey());
            j.addProperty("dim", t.getString("dim"));
            j.addProperty("x", p.getX());
            j.addProperty("y", p.getY());
            j.addProperty("z", p.getZ());
            if (t.contains("room")) j.addProperty("room", t.getString("room"));
            if (t.getBoolean("speaker")) sp.add(j);
            else {
                String who = null;
                for (Map.Entry<UUID, String> a : onAir.entrySet()) if (a.getValue().equals(e.getKey())) {
                    ServerPlayer pl = server.getPlayerList().getPlayer(a.getKey());
                    who = pl == null ? "?" : MeridianService.displayName(pl);
                }
                if (who != null) j.addProperty("onAir", who);
                mics.add(j);
            }
        }
        o.add("list", sp);
        o.add("mics", mics);
        link.send(o);
    }

    private static MeridianLink link() {
        MeridianService s = MeridianService.get();
        return s == null ? null : s.link();
    }

    /** Position et dimension d'un appareil, ou null s'il est inconnu. */
    @Nullable
    public static Object[] locate(String id) {
        if (store == null || server == null) return null;
        CompoundTag t = store.devices.get(id);
        if (t == null) return null;
        ServerLevel lvl = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        BlockPos p = NbtUtils.readBlockPos(t, "pos").orElse(null);
        return lvl == null || p == null ? null : new Object[] {lvl, p};
    }

    /** Haut-parleurs actifs parmi ces identifiants. */
    public static List<String> active(Iterable<String> ids) {
        List<String> out = new ArrayList<>();
        if (store == null) return out;
        for (String id : ids) {
            CompoundTag t = store.devices.get(id);
            if (t != null && t.getBoolean("speaker") && !disabled.contains(id)) out.add(id);
        }
        return out;
    }

    private static List<String> allSpeakers() {
        List<String> out = new ArrayList<>();
        if (store != null) for (Map.Entry<String, CompoundTag> e : store.devices.entrySet()) if (e.getValue().getBoolean("speaker")) out.add(e.getKey());
        return active(out);
    }

    private static List<String> roomSpeakers(String room) {
        List<String> out = new ArrayList<>();
        if (store != null) for (Map.Entry<String, CompoundTag> e : store.devices.entrySet())
            if (e.getValue().getBoolean("speaker") && room.equals(e.getValue().getString("room"))) out.add(e.getKey());
        return active(out);
    }

    /* ------------------------------------------------------------ commandes du Meridian */

    public static String command(JsonObject c) {
        String type = c.get("type").getAsString();
        if (type.equals("pa.play")) {
            String snd = c.get("sound").getAsString();
            List<String> ids = active(strings(c.getAsJsonArray("speakers")));
            if (snd.equals("shift_change")) {
                long now = server.getTickCount();
                // Trois fois, à 5 s d'intervalle entre deux sonneries (4,7 s chacune).
                for (int k = 0; k < 3; k++) scheduled.add(new Object[] {now + k * 194L, ModSounds.SHIFT_CHANGE.get(), ids});
            } else play(soundOf(snd), ids);
            return null;
        }
        if (!type.equals("pa.state")) return "Commande inconnue : " + type;
        JsonElement al = c.get("alert");
        String oldLevel = alertLevel;
        if (al == null || al.isJsonNull()) {
            alertLevel = null;
            alertSpeakers = Set.of();
            messageId = null;
        } else {
            JsonObject a = al.getAsJsonObject();
            alertLevel = a.get("level").getAsString();
            alertSpeakers = new HashSet<>(strings(a.getAsJsonArray("speakers")));
            JsonElement m = a.get("message");
            if (m != null && !m.isJsonNull()) {
                messageId = m.getAsJsonObject().get("id").getAsString();
                messageInterval = Math.max(10, m.getAsJsonObject().get("interval").getAsInt());
                PaAudio.prefetch(messageId);
            } else messageId = null;
        }
        if (!java.util.Objects.equals(oldLevel, alertLevel)) {
            if (oldLevel != null) stopSound(alarmOf(oldLevel));
            alertStart = START_NOW;
            nextMessage = server.getTickCount() + 20L * 4;
        }
        Map<String, String> rooms = new HashMap<>();
        if (c.has("rooms")) for (Map.Entry<String, JsonElement> e : c.getAsJsonObject("rooms").entrySet()) rooms.put(e.getKey(), e.getValue().getAsString());
        for (String r : new ArrayList<>(roomAlarms.keySet())) if (!rooms.containsKey(r)) {
            roomAlarms.remove(r);
            roomStart.remove(r);
        }
        for (String r : new ArrayList<>(roomNextMsg.keySet())) if (!rooms.containsKey(r)) roomNextMsg.remove(r);
        for (Map.Entry<String, String> e : rooms.entrySet()) if (!e.getValue().equals(roomAlarms.put(e.getKey(), e.getValue()))) {
            roomStart.put(e.getKey(), START_NOW);
            roomNextMsg.put(e.getKey(), server.getTickCount() + 20L * 4);
        }
        levelMsgs.clear();
        if (c.has("msgs") && c.get("msgs").isJsonObject()) for (Map.Entry<String, JsonElement> e : c.getAsJsonObject("msgs").entrySet()) {
            JsonObject mo = e.getValue().getAsJsonObject();
            String id = mo.get("id").getAsString();
            levelMsgs.put(e.getKey(), new Object[] {id, Math.max(10, mo.get("interval").getAsInt())});
            PaAudio.prefetch(id);
        }
        disabled = new HashSet<>(strings(c.getAsJsonArray("disabled")));
        micTargets.clear();
        if (c.has("mics")) for (Map.Entry<String, JsonElement> e : c.getAsJsonObject("mics").entrySet()) micTargets.put(e.getKey(), strings(e.getValue().getAsJsonArray()));
        return null;
    }

    private static List<String> strings(@Nullable JsonArray a) {
        List<String> out = new ArrayList<>();
        if (a != null) for (JsonElement e : a) out.add(e.getAsString());
        return out;
    }

    private static SoundEvent soundOf(String snd) {
        return switch (snd) {
            case "comm_start" -> ModSounds.COMM_START.get();
            case "comm_end" -> ModSounds.COMM_END.get();
            case "big_door" -> ModSounds.BIG_DOOR.get();
            default -> ModSounds.SHIFT_CHANGE.get();
        };
    }

    private static SoundEvent alarmOf(String level) {
        return switch (level) {
            case "1" -> ModSounds.ALARM_1.get();
            case "2" -> ModSounds.ALARM_2.get();
            case "3" -> ModSounds.ALARM_3.get();
            case "5" -> ModSounds.ALARM_5.get();
            default -> ModSounds.ALARM_4.get();
        };
    }

    /* ------------------------------------------------------------ boucle */

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (server == null) return;
        long now = server.getTickCount();
        if (dirty && now % 40 == 13) flush();
        // Alerte générale : le son repart à la fin de chaque passage, sur tous les haut-parleurs ciblés en même temps.
        if (alertLevel != null) {
            int dur = DURATION.getOrDefault(alertLevel, 200);
            if (alertStart == START_NOW) alertStart = now;
            if ((now - alertStart) % dur == 0) play(alarmOf(alertLevel), active(alertSpeakers));
            if (messageId != null && now >= nextMessage) {
                // Pas encore chargé : on réessaie dans 1 s au lieu d'attendre un intervalle entier.
                nextMessage = now + (PaAudio.play(messageId, positions(active(alertSpeakers))) ? 20L * messageInterval : 20L);
            }
        }
        // Alarmes de pièce (haut-parleurs de la pièce seulement), avec le message enregistré de leur niveau.
        for (Map.Entry<String, String> r : roomAlarms.entrySet()) {
            long t0 = roomStart.getOrDefault(r.getKey(), START_NOW);
            if (t0 == START_NOW) { t0 = now; roomStart.put(r.getKey(), now); }
            int dur = DURATION.getOrDefault(r.getValue(), 200);
            if ((now - t0) % dur == 0) play(alarmOf(r.getValue()), roomSpeakers(r.getKey()));
            Object[] msg = levelMsgs.get(r.getValue());
            Long next = roomNextMsg.get(r.getKey());
            if (msg != null && next != null && now >= next && !(alertLevel != null && msg[0].equals(messageId))) {
                boolean ok = PaAudio.play((String) msg[0], positions(roomSpeakers(r.getKey())));
                roomNextMsg.put(r.getKey(), now + (ok ? 20L * (Integer) msg[1] : 20L));
            }
        }
        // Signaux programmés
        for (var it = scheduled.iterator(); it.hasNext();) {
            Object[] s = it.next();
            if ((long) s[0] <= now) {
                @SuppressWarnings("unchecked") List<String> ids = (List<String>) s[2];
                play((SoundEvent) s[1], ids);
                it.remove();
            }
        }
        // Antenne : on la coupe si le joueur s'éloigne du micro.
        if (now % 20 == 0 && !onAir.isEmpty()) {
            for (UUID id : new ArrayList<>(onAir.keySet())) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                Object[] loc = locate(onAir.get(id));
                if (p == null || loc == null || p.level() != loc[0] || !fr.wecraft.rebirth.nav.SableCompat.near(p, (BlockPos) loc[1], 8)) {
                    if (p != null) offAir(p, true);
                    else onAir.remove(id);
                }
            }
        }
    }

    /** Joue un son sur chaque haut-parleur listé. */
    public static void play(SoundEvent sound, List<String> ids) {
        for (String id : ids) {
            Object[] loc = locate(id);
            if (loc == null) continue;
            ServerLevel lvl = (ServerLevel) loc[0];
            BlockPos p = (BlockPos) loc[1];
            if (!lvl.isLoaded(p)) continue;
            lvl.playSound(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, SoundSource.BLOCKS, VOLUME, 1f);
        }
    }

    private static void stopSound(SoundEvent sound) {
        if (server != null) server.getPlayerList().broadcastAll(new ClientboundStopSoundPacket(sound.getLocation(), SoundSource.BLOCKS));
    }

    /** Positions (niveau, centre) des haut-parleurs, pour la voix. */
    public static List<Object[]> positions(List<String> ids) {
        List<Object[]> out = new ArrayList<>();
        for (String id : ids) {
            Object[] loc = locate(id);
            if (loc != null) out.add(new Object[] {loc[0], Vec3.atCenterOf((BlockPos) loc[1]), id});
        }
        return out;
    }

    /* ------------------------------------------------------------ micros */

    static void toggleOnAir(ServerPlayer p, PaDeviceBlockEntity mic) {
        if (mic.id().equals(onAir.get(p.getUUID()))) {
            offAir(p, true);
            return;
        }
        if (onAir.containsValue(mic.id())) {
            p.displayClientMessage(Component.translatable("pa.rebirth.mic_busy").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (onAir.containsKey(p.getUUID())) offAir(p, false);
        onAir.put(p.getUUID(), mic.id());
        play(ModSounds.COMM_START.get(), micSpeakers(mic.id()));
        p.displayClientMessage(Component.translatable(voice != null ? "pa.rebirth.on_air" : "pa.rebirth.on_air_novoice").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        dirty = true;
    }

    private static void offAir(ServerPlayer p, boolean chime) {
        String mic = onAir.remove(p.getUUID());
        if (mic == null) return;
        if (chime) play(ModSounds.COMM_END.get(), micSpeakers(mic));
        p.displayClientMessage(Component.translatable("pa.rebirth.off_air").withStyle(ChatFormatting.GRAY), true);
        dirty = true;
    }

    /** Haut-parleurs que ce micro alimente (tous par défaut). */
    public static List<String> micSpeakers(String micId) {
        List<String> t = micTargets.get(micId);
        return t == null ? allSpeakers() : active(t);
    }

    /** Micro sur lequel ce joueur parle, ou null. */
    @Nullable
    public static String onAirMic(UUID player) {
        return onAir.get(player);
    }

    static void describe(ServerPlayer p, PaDeviceBlockEntity be) {
        CompoundTag t = store == null ? null : store.devices.get(be.id());
        String room = t != null && t.contains("room") ? t.getString("room") : "—";
        boolean off = disabled.contains(be.id());
        p.displayClientMessage(Component.translatable("pa.rebirth.speaker_info", be.id(), room,
                Component.translatable(off ? "pa.rebirth.disabled" : "pa.rebirth.enabled")).withStyle(ChatFormatting.AQUA), true);
    }

    /* ------------------------------------------------------------ sauvegarde */

    public static final class Store extends SavedData {
        final Map<String, CompoundTag> devices = new LinkedHashMap<>();

        static Store load(CompoundTag tag, HolderLookup.Provider registries) {
            Store s = new Store();
            CompoundTag l = tag.getCompound("devices");
            for (String k : l.getAllKeys()) s.devices.put(k, l.getCompound(k));
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag l = new CompoundTag();
            devices.forEach(l::put);
            tag.put("devices", l);
            return tag;
        }
    }

    static {
        RebirthMod.LOGGER.debug("Diffusion prête");
    }

    private PublicAddress() {}
}
