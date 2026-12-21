package fr.wecraft.rebirth.ship;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.nav.Navigation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/**
 * Garde tout le Meridian chargé, même loin des joueurs : générateurs de bouclier, réseau électrique, machines de
 * survie et moteur de saut continuent de tourner où qu'ils soient à bord. Les tickets ne sont pas enregistrés dans
 * la sauvegarde : ils sont reposés au démarrage et suivent la zone du vaisseau.
 */
public final class ShipChunkLoader {
    private ShipChunkLoader() {}

    /** Niveau 31 (distance 2) : entités et blocs à tic, comme un chunk forcé. */
    private static final TicketType<ChunkPos> SHIP = TicketType.create(RebirthMod.MODID + ":ship", Comparator.comparingLong(ChunkPos::toLong));
    private static final int MAX_CHUNKS = 2500;
    private static final Set<Long> held = new HashSet<>();
    private static ServerLevel heldIn;

    public static void tick(MinecraftServer srv) {
        if (heldIn != null && heldIn.getServer() != srv) reset();       // nouveau monde : les anciens tickets n'existent plus
        if (srv.getTickCount() % 200 != 37) return;
        ServerLevel space = Navigation.spaceLevel(srv);
        // seulement une zone connue du vaisseau (calée sur le schematic, ou réglée par commande) : jamais la zone par
        // défaut, qui ferait charger (et générer) des milliers de chunks vides
        AABB z = null;
        if (RebirthConfig.KEEP_SHIP_LOADED.get() && space != null) {
            if (fr.wecraft.rebirth.nav.ShipMotion.zoneIsSet()) z = fr.wecraft.rebirth.nav.ShipMotion.zone(srv);
            else z = fr.wecraft.rebirth.ship.ShipPlacement.box(srv);
        }
        Set<Long> want = new HashSet<>();
        if (z != null) {
            int x0 = ((int) Math.floor(z.minX)) >> 4, x1 = ((int) Math.floor(z.maxX)) >> 4, z0 = ((int) Math.floor(z.minZ)) >> 4, z1 = ((int) Math.floor(z.maxZ)) >> 4;
            if ((long) (x1 - x0 + 1) * (z1 - z0 + 1) <= MAX_CHUNKS)
                for (int x = x0; x <= x1; x++) for (int c = z0; c <= z1; c++) want.add(ChunkPos.asLong(x, c));
        }
        if (heldIn != null && heldIn != space) release();
        for (long k : held) if (!want.contains(k)) heldIn.getChunkSource().removeRegionTicket(SHIP, new ChunkPos(k), 2, new ChunkPos(k));
        for (long k : want) if (!held.contains(k)) space.getChunkSource().addRegionTicket(SHIP, new ChunkPos(k), 2, new ChunkPos(k));
        held.clear();
        held.addAll(want);
        heldIn = want.isEmpty() ? null : space;
    }

    private static void release() {
        for (long k : held) heldIn.getChunkSource().removeRegionTicket(SHIP, new ChunkPos(k), 2, new ChunkPos(k));
        held.clear();
        heldIn = null;
    }

    /** Arrêt du serveur : on oublie les tickets (ils ne sont pas sauvegardés). */
    public static void reset() { held.clear(); heldIn = null; }

    public static int held() { return held.size(); }
}
