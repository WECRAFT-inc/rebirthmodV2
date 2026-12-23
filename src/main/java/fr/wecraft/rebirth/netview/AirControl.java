package fr.wecraft.rebirth.netview;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.power.ShipPlace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Console : fermer / rouvrir les grilles d'aération d'une pièce (couper l'air), et état des grilles par pièce. */
public final class AirControl {
    private AirControl() {}

    /** Ferme (closed=true) ou rouvre toutes les grilles d'aération de la pièce. Renvoie une erreur ou null. */
    public static String setRoom(MinecraftServer server, String room, boolean closed) {
        int n = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Compartment c : CompartmentManager.get(level).all()) {
                for (long v : c.vents().toLongArray()) {
                    BlockPos p = BlockPos.of(v);
                    if (!level.isLoaded(p) || !(level.getBlockEntity(p) instanceof VentBlockEntity be) || be.isGrille()) continue;
                    if (!room.equals(roomOf(level, p))) continue;
                    be.setClosed(closed); n++;
                    level.playSound(null, p, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, closed ? 0.7f : 1.2f);
                }
            }
        }
        return n == 0 ? "Aucune grille d'aération dans cette pièce." : null;
    }

    /** Met toutes les bouches de la pièce dans un mode (normal, pause, vidage, remplissage). */
    public static String setMode(MinecraftServer server, String room, String mode) {
        VentBlockEntity.Mode m;
        try { m = VentBlockEntity.Mode.valueOf(mode.toUpperCase(java.util.Locale.ROOT)); } catch (IllegalArgumentException e) { return "Mode inconnu : " + mode; }
        int n = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Compartment c : CompartmentManager.get(level).all()) {
                for (long v : c.vents().toLongArray()) {
                    BlockPos p = BlockPos.of(v);
                    if (!level.isLoaded(p) || !(level.getBlockEntity(p) instanceof VentBlockEntity be) || be.isGrille()) continue;
                    if (!room.equals(roomOf(level, p))) continue;
                    be.setMode(m); n++;
                }
            }
        }
        return n == 0 ? "Aucune bouche dans cette pièce." : null;
    }

    /** { room: {vents, closed, locked, mode} } pour la page Réseau. */
    public static JsonObject telemetry(MinecraftServer server) {
        JsonObject out = new JsonObject();
        for (ServerLevel level : server.getAllLevels()) {
            for (Compartment c : CompartmentManager.get(level).all()) {
                for (long v : c.vents().toLongArray()) {
                    BlockPos p = BlockPos.of(v);
                    if (!level.isLoaded(p) || !(level.getBlockEntity(p) instanceof VentBlockEntity be) || be.isGrille()) continue;
                    String room = roomOf(level, p);
                    JsonObject r = out.has(room) ? out.getAsJsonObject(room) : new JsonObject();
                    r.addProperty("vents", (r.has("vents") ? r.get("vents").getAsInt() : 0) + 1);
                    if (be.isManuallyClosed()) r.addProperty("closed", (r.has("closed") ? r.get("closed").getAsInt() : 0) + 1);
                    if (be.isFailed()) r.addProperty("failed", true);
                    if (be.isLocked()) r.addProperty("locked", (r.has("locked") ? r.get("locked").getAsInt() : 0) + 1);
                    r.addProperty("mode", be.mode().name().toLowerCase(java.util.Locale.ROOT));
                    out.add(room, r);
                }
            }
        }
        return out;
    }

    private static final java.util.Map<String, String> ROOM = new java.util.HashMap<>();
    private static final java.util.Map<String, Long> AT = new java.util.HashMap<>();

    /** Pièce d'une grille, recalculée toutes les 30 s au plus. */
    static String roomOf(ServerLevel level, BlockPos p) {
        String k = level.dimension().location() + "|" + p.asLong();
        long now = level.getGameTime();
        Long at = AT.get(k);
        if (at == null || now - at > 600) { ROOM.put(k, ShipPlace.of(level, p).room()); AT.put(k, now); }
        return ROOM.get(k);
    }
}
