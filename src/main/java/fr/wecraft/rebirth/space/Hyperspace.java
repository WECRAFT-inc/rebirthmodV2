package fr.wecraft.rebirth.space;

import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Saut hyperespace (côté serveur) : déroulé partagé par tous les joueurs.
 *
 * Chronologie (t = 0 au lancement, D = durée demandée) :
 *  0 → 5 s       : début de la vidéo (étoiles → flash → tunnel)
 *  5 s → 3 s + D : tunnel en boucle
 *  3 s → 3 s + D : compte à rebours de D affiché
 *  3 s + D → 8 s + D : arrivée (5 premières secondes de la vidéo à l'envers)
 */
public final class Hyperspace {
    public static final long INTRO_MS = 9000, TIMER_DELAY_MS = 3000, ARRIVAL_MS = 5000;

    private static boolean active;
    private static int durationSeconds;
    private static long startTick;
    private static Direction axis = Direction.NORTH;

    public static void start(MinecraftServer server, int seconds, Direction direction) {
        active = true;
        durationSeconds = seconds;
        startTick = server.getTickCount();
        axis = direction;
        broadcast(server);
    }

    public static void stop(MinecraftServer server) {
        active = false;
        broadcast(server);
    }

    public static boolean isActive() {
        return active;
    }

    public static long elapsedMillis(MinecraftServer server) {
        return (server.getTickCount() - startTick) * 50L;
    }

    public static long totalMillis() {
        return TIMER_DELAY_MS + durationSeconds * 1000L + ARRIVAL_MS;
    }

    /** Fin automatique une fois l'arrivée terminée. */
    public static void tick(MinecraftServer server) {
        if (active && elapsedMillis(server) > totalMillis()) {
            active = false;
            broadcast(server);
        }
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, payload(player.server));
    }

    private static void broadcast(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(payload(server));
    }

    private static HyperspacePayload payload(MinecraftServer server) {
        return new HyperspacePayload(active, durationSeconds, active ? elapsedMillis(server) : 0, axis);
    }

    public static void reset() {
        active = false;
    }

    private Hyperspace() {}
}
