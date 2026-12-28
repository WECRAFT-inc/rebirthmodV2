package fr.wecraft.rebirth.damage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Brouillage des communications : lancé depuis la console, ou par un joueur muni d'un boîtier d'intrusion.
 */
public final class SystemFaults extends SavedData {
    private static final String NAME = "rebirth_system_faults";

    /** Brouillage lancé depuis la console. */
    private boolean console;
    /* Brouilleurs portés (boîtier d'intrusion) : joueur → fin (ms). Pas sauvegardé. */
    private static final Map<UUID, long[]> JAMMERS = new ConcurrentHashMap<>();
    private static volatile boolean jamFlag;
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
        tag.putBoolean("jam", console);
        return tag;
    }

    static SystemFaults load(CompoundTag tag, HolderLookup.Provider reg) {
        SystemFaults s = new SystemFaults();
        s.console = tag.getBoolean("jam"); for (var t : tag.getList("active", 8)) if (t.getAsString().equals("comms.jam")) s.console = true;
        return s;
    }

    private void flags() { jamFlag = console || !JAMMERS.isEmpty(); }

    /* ------------------------------------------------------------ état des communications */

    /** Brouillage (console ou boîtier). */
    public static boolean jammed() { return jamFlag; }
    /** Raison pour laquelle un appel entre ces deux joueurs échoue, ou null. */
    @Nullable
    public static String callBlocked(UUID a, @Nullable UUID b, RandomSource rnd) {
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

    public static String fault(MinecraftServer server, String key, boolean on) {
        if (!key.equals("comms.jam")) return Damage.SKIP;
        SystemFaults s = get(server);
        s.console = on; if (!on) JAMMERS.clear();
        s.setDirty(); s.flags();
        return null;
    }

    /* ------------------------------------------------------------ boucle */

    private static int ticks;

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        SystemFaults s = get(server);
        ticks++;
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
        // Brouillage : les appels en cours coupent par moments.
        if (jamFlag && server.overworld().random.nextInt(25) == 0) fr.wecraft.rebirth.chip.ChipService.dropRandomCall(server, "Communication coupée (brouillage).");
    }

    /** Pour Meridian : état des communications. */
    public static JsonObject telemetry(MinecraftServer server) {
        get(server);
        JsonObject o = new JsonObject();
        o.addProperty("jam", jamFlag);
        o.addProperty("jammer", !JAMMERS.isEmpty());
        return o;
    }

    static { RebirthMod.LOGGER.debug("Avaries système prêtes"); }
}
