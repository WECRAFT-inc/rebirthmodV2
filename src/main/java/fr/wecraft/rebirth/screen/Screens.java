package fr.wecraft.rebirth.screen;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.nav.SableCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Registre serveur des écrans : liste envoyée au Meridian (page « Écrans »), adresse de lecture seule
 * transmise aux clients, et relais posés (pour les ordinateurs).
 */
public final class Screens {
    private static MinecraftServer server;
    private static Store store;
    private static volatile boolean dirty = true;
    private static String displayUrl = "";
    private static long displayFetchedAt;
    private static boolean fetching;
    /** Relais chargés, par « dimension|position ». */
    private static final Map<String, ScreenRelayBlockEntity> RELAYS = new HashMap<>();

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) {
        server = e.getServer();
        store = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_screens");
        displayUrl = "";
        dirty = true;
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        server = null;
        store = null;
        RELAYS.clear();
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (server == null) return;
        long t = server.getTickCount();
        if (t % 40 == 7 && dirty) flush();
        // Jeton d'écran : renouvelé chaque jour (il est valable 30 jours).
        if (t % 1200 == 11 && !displayUrl.isEmpty() && System.currentTimeMillis() - displayFetchedAt > 86_400_000L) fetchDisplayUrl();
    }

    public static void markDirty() {
        dirty = true;
    }

    /* ------------------------------------------------------------ écrans */

    /** Appelé régulièrement par chaque contrôleur chargé. */
    static void report(Level level, ScreenBlockEntity be) {
        if (store == null || be.id().isEmpty()) return;
        CompoundTag t = new CompoundTag();
        t.putString("type", be.kind().id);
        t.putString("dim", level.dimension().location().toString());
        Vec3 world = SableCompat.projectOut(level, Vec3.atCenterOf(be.getBlockPos()));
        t.putInt("x", (int) Math.floor(world.x));
        t.putInt("y", (int) Math.floor(world.y));
        t.putInt("z", (int) Math.floor(world.z));
        t.putInt("w", be.width());
        t.putInt("h", be.height());
        t.putString("override", be.effectiveOverride());
        t.putString("relay", be.relayId());
        CompoundTag old = store.screens.get(be.id());
        if (!t.equals(old)) {
            store.screens.put(be.id(), t);
            store.setDirty();
            dirty = true;
        }
    }

    /** Écran cassé ou absorbé dans un ensemble plus grand. */
    static void forget(Level level, ScreenBlockEntity be) {
        if (store != null && store.screens.remove(be.id()) != null) {
            store.setDirty();
            dirty = true;
        }
    }

    public static int count() {
        return store == null ? 0 : store.screens.size();
    }

    private static void flush() {
        MeridianLink link = link();
        if (link == null || store == null) return;
        dirty = false;
        JsonObject o = new JsonObject();
        o.addProperty("type", "screens");
        JsonArray list = new JsonArray();
        for (Map.Entry<String, CompoundTag> e : store.screens.entrySet()) {
            CompoundTag t = e.getValue();
            JsonObject j = new JsonObject();
            j.addProperty("id", e.getKey());
            j.addProperty("type", t.getString("type"));
            j.addProperty("dim", t.getString("dim"));
            j.addProperty("x", t.getInt("x"));
            j.addProperty("y", t.getInt("y"));
            j.addProperty("z", t.getInt("z"));
            j.addProperty("w", t.getInt("w"));
            j.addProperty("h", t.getInt("h"));
            if (!t.getString("relay").isEmpty()) j.addProperty("relay", t.getString("relay"));
            String ov = t.getString("override");
            if (!ov.isEmpty()) {
                try {
                    j.add("override", JsonParser.parseString(ov));
                } catch (Exception ignored) {
                }
            }
            list.add(j);
        }
        o.add("list", list);
        link.send(o);
    }

    /* ---------------------------------------------------- adresse d'affichage */

    public static void onLinkConnected() {
        dirty = true;
        fetchDisplayUrl();
    }

    private static void fetchDisplayUrl() {
        MeridianLink link = link();
        if (link == null || fetching) return;
        fetching = true;
        link.requestDisplayUrl().whenComplete((url, err) -> {
            MinecraftServer srv = server;
            if (srv == null) return;
            srv.execute(() -> {
                fetching = false;
                if (err != null) {
                    RebirthMod.LOGGER.warn("Écrans Meridian : adresse indisponible ({})", err.getMessage());
                    return;
                }
                displayUrl = url;
                displayFetchedAt = System.currentTimeMillis();
                PacketDistributor.sendToAllPlayers(new ScreenPayloads.DisplayUrl(url));
            });
        });
    }

    public static void sendDisplayUrl(ServerPlayer p) {
        if (!displayUrl.isEmpty()) PacketDistributor.sendToPlayer(p, new ScreenPayloads.DisplayUrl(displayUrl));
    }

    private static MeridianLink link() {
        MeridianService s = MeridianService.get();
        return s == null ? null : s.link();
    }

    /* ------------------------------------------------------------ relais */

    private static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.asLong();
    }

    static void addRelay(ScreenRelayBlockEntity r) {
        if (r.getLevel() != null && !r.getLevel().isClientSide) RELAYS.put(key(r.getLevel(), r.getBlockPos()), r);
    }

    static void removeRelay(ScreenRelayBlockEntity r) {
        if (r.getLevel() != null && !r.getLevel().isClientSide) RELAYS.remove(key(r.getLevel(), r.getBlockPos()), r);
    }

    /** Relais reliés à l'ordinateur placé en pos (même dimension). */
    public static java.util.List<ScreenRelayBlockEntity> relaysFor(Level level, BlockPos computer) {
        java.util.List<ScreenRelayBlockEntity> out = new java.util.ArrayList<>();
        for (ScreenRelayBlockEntity r : RELAYS.values())
            if (!r.isRemoved() && r.getLevel() == level && Objects.equals(r.computer(), computer)) out.add(r);
        return out;
    }

    /** Ordre reçu d'un ordinateur : applique le mode à tous ses relais. */
    public static void setMode(ServerPlayer player, BlockPos computer, String mode, String page, String text) {
        Level level = player.level();
        if (player.distanceToSqr(Vec3.atCenterOf(computer)) > 10 * 10 && !SableCompat.onSubLevel(level, Vec3.atCenterOf(computer))) return;
        for (ScreenRelayBlockEntity r : relaysFor(level, computer)) r.setMode(mode, page, text, player.getUUID().toString());
    }

    /* ------------------------------------------------------------ sauvegarde */

    public static final class Store extends SavedData {
        final Map<String, CompoundTag> screens = new LinkedHashMap<>();

        static Store load(CompoundTag tag, HolderLookup.Provider registries) {
            Store s = new Store();
            CompoundTag l = tag.getCompound("screens");
            for (String k : l.getAllKeys()) if (l.get(k) != null && l.get(k).getId() == Tag.TAG_COMPOUND) s.screens.put(k, l.getCompound(k));
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag l = new CompoundTag();
            screens.forEach(l::put);
            tag.put("screens", l);
            return tag;
        }
    }

    private Screens() {}
}
