package fr.wecraft.rebirth.camera;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Caméras du vaisseau : inventaire (télémétrie), commandes d'orientation, et diffusion des images demandées par
 * la console (une image toutes les quelques secondes par caméra regardée, dans la limite d'un budget par seconde).
 */
public final class Cameras {
    private Cameras() {}

    record Ref(ServerLevel level, BlockPos pos) {}
    private static final Map<String, Ref> LOADED = new HashMap<>();
    private static final Map<BlockPos, String> BY_POS = new HashMap<>();
    private static final Set<String> WANTED = new LinkedHashSet<>();
    private static int cursor, ticks;
    /** Images par seconde, toutes caméras confondues. */
    public static int framesPerSecond = 4;

    static void register(CameraBlockEntity be) {
        if (!(be.getLevel() instanceof ServerLevel sl) || be.id().isEmpty()) return;
        LOADED.put(be.id(), new Ref(sl, be.getBlockPos()));
        BY_POS.put(be.getBlockPos(), be.id());
    }

    static void unregister(BlockPos pos) { String id = BY_POS.remove(pos); if (id != null) LOADED.remove(id); }

    static CameraBlockEntity find(String id) {
        Ref r = LOADED.get(id);
        if (r == null || !r.level.isLoaded(r.pos)) return null;
        BlockEntity be = r.level.getBlockEntity(r.pos);
        return be instanceof CameraBlockEntity c && c.id().equals(id) ? c : null;
    }

    /** Liste demandée par l'ordinateur de bord (caméras affichées quelque part). */
    public static void want(JsonObject m) {
        synchronized (WANTED) {
            WANTED.clear();
            for (JsonElement e : m.has("ids") ? m.getAsJsonArray("ids") : new JsonArray()) WANTED.add(e.getAsString());
        }
    }

    public static void onTick(ServerTickEvent.Post e) {
        int every = Math.max(1, 20 / Math.max(1, framesPerSecond));
        if (++ticks % every != 0) return;
        List<String> ids;
        synchronized (WANTED) { ids = new ArrayList<>(WANTED); }
        MeridianService svc = MeridianService.get();
        boolean online = svc != null && svc.link() != null && svc.link().online();
        if (!online) ids.clear();
        for (String w : CameraHack.watched()) if (!ids.contains(w)) ids.add(w);
        if (ids.isEmpty()) return;
        String id = ids.get(cursor++ % ids.size());
        byte[] px;
        if (id.startsWith("pc:")) {
            // Caméra portative : l'œil du porteur, un peu en avant pour ne pas filmer sa propre tête.
            net.minecraft.server.level.ServerPlayer h = PortableCams.holder(e.getServer(), id.substring(3));
            fr.wecraft.rebirth.drone.DroneEntity dr = h == null ? fr.wecraft.rebirth.drone.DroneEntity.byCode(id.substring(3)) : null;
            if (h == null && dr == null) return;
            // Drone : même code à 5 caractères, l'objectif est sous le nez de l'appareil.
            net.minecraft.world.entity.Entity src = h != null ? h : dr;
            ServerLevel l = (ServerLevel) src.level();
            net.minecraft.world.phys.Vec3 eye = src.getEyePosition().add(src.getLookAngle().scale(0.45));
            px = CameraRender.render(l, eye, src.getYRot(), -src.getXRot(), 75, fr.wecraft.rebirth.atmosphere.CompartmentManager.isVacuumDimension(l));
        } else {
            CameraBlockEntity c = find(id);
            if (c == null) return;
            ServerLevel l = (ServerLevel) c.getLevel();
            boolean space = fr.wecraft.rebirth.atmosphere.CompartmentManager.isVacuumDimension(l);
            px = CameraRender.render(l, c.eye(), c.absYaw(), c.absPitch(), c.fov(), space);
        }
        CameraHack.deliver(e.getServer(), id, px);
        if (!online) return;
        synchronized (WANTED) { if (!WANTED.contains(id)) return; }
        JsonObject o = new JsonObject();
        o.addProperty("type", "cam.frame");
        o.addProperty("id", id);
        o.addProperty("w", CameraRender.W);
        o.addProperty("h", CameraRender.H);
        o.addProperty("f", "565z");
        o.addProperty("d", Base64.getEncoder().encodeToString(deflate(px)));
        svc.link().send(o);
    }

    /** Compression zlib (le site la défait avec DecompressionStream("deflate")). */
    static byte[] deflate(byte[] in) {
        java.util.zip.Deflater d = new java.util.zip.Deflater(6);
        d.setInput(in); d.finish();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(in.length / 3 + 64);
        byte[] buf = new byte[8192];
        while (!d.finished()) { int n = d.deflate(buf); bo.write(buf, 0, n); }
        d.end();
        return bo.toByteArray();
    }

    /** Télémétrie : caméras chargées. */
    public static JsonArray telemetry(MinecraftServer server) {
        JsonArray a = new JsonArray();
        for (String id : new ArrayList<>(LOADED.keySet())) {
            CameraBlockEntity c = find(id);
            if (c == null) { LOADED.remove(id); continue; }
            JsonObject o = new JsonObject();
            o.addProperty("id", id); o.addProperty("name", c.name());
            BlockPos p = c.getBlockPos();
            o.addProperty("x", p.getX()); o.addProperty("y", p.getY()); o.addProperty("z", p.getZ());
            o.addProperty("yaw", Math.round(c.yaw())); o.addProperty("pitch", Math.round(c.pitch())); o.addProperty("fov", Math.round(c.fov()));
            var cm = fr.wecraft.rebirth.atmosphere.CompartmentManager.get((ServerLevel) c.getLevel());
            var comp = cm.at(p.relative(c.mount()));
            if (comp != null) o.addProperty("room", fr.wecraft.rebirth.meridian.ShipSnapshot.roomId((ServerLevel) c.getLevel(), comp));
            a.add(o);
        }
        return a;
    }

    /** Commande « cam.set » : orientation (absolue ou relative) et nom. */
    public static String command(JsonObject c) {
        CameraBlockEntity cam = find(c.get("cam").getAsString());
        if (cam == null) return "Caméra introuvable ou hors de portée.";
        float y = cam.yaw(), p = cam.pitch(), f = cam.fov();
        if (c.has("yaw")) y = c.get("yaw").getAsFloat();
        if (c.has("pitch")) p = c.get("pitch").getAsFloat();
        if (c.has("fov")) f = c.get("fov").getAsFloat();
        if (c.has("dyaw")) y += c.get("dyaw").getAsFloat();
        if (c.has("dpitch")) p += c.get("dpitch").getAsFloat();
        if (c.has("dfov")) f += c.get("dfov").getAsFloat();
        cam.set(y, p, f);
        if (c.has("name")) cam.setName(c.get("name").getAsString());
        return null;
    }
}
