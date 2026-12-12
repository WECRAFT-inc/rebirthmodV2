package fr.wecraft.rebirth.local;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.meridian.ShipSnapshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Sas connus (chargés) : télémétrie, réglages et ordres du site. */
public final class Airlocks {
    private Airlocks() {}
    public static final Set<AirlockPanelBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private static AirlockPanelBlockEntity find(String id) {
        for (AirlockPanelBlockEntity b : LOADED) if (!b.isRemoved() && b.airlockId().equals(id)) return b;
        return null;
    }

    public static JsonArray telemetry(MinecraftServer server) {
        JsonArray a = new JsonArray();
        for (AirlockPanelBlockEntity b : LOADED.toArray(new AirlockPanelBlockEntity[0])) {
            if (b.isRemoved() || !(b.getLevel() instanceof ServerLevel l)) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", b.airlockId());
            o.addProperty("phase", b.phase().name().toLowerCase());
            o.addProperty("side", b.outside() ? "out" : "in");
            o.addProperty("kpa", Math.round(b.pressure(l) * 10) / 10.0);
            o.addProperty("locked", b.locked()); o.addProperty("restricted", b.restricted());
            o.addProperty("doors", b.doorCount()); o.addProperty("vents", b.ventCount());
            String deck = ShipSnapshot.deckIdAt(server, l, b.getBlockPos().getX() + .5, b.getBlockPos().getY() + .5, b.getBlockPos().getZ() + .5);
            if (deck != null) o.addProperty("deck", deck);
            double[] xz = ShipSnapshot.planXZ(server, l, b.getBlockPos().getX() + .5, b.getBlockPos().getY() + .5, b.getBlockPos().getZ() + .5);
            o.addProperty("x", Math.round(xz[0] * 10) / 10.0); o.addProperty("z", Math.round(xz[1] * 10) / 10.0);
            a.add(o);
        }
        return a;
    }

    /** Réglages poussés par le site : { "SAS-…": { locked, restricted } }. */
    public static void configure(MinecraftServer server, JsonObject cfg) {
        for (AirlockPanelBlockEntity b : LOADED) {
            JsonObject o = cfg.has(b.airlockId()) && cfg.get(b.airlockId()).isJsonObject() ? cfg.getAsJsonObject(b.airlockId()) : null;
            boolean lk = o != null && o.has("locked") && o.get("locked").getAsBoolean();
            boolean rs = o != null && o.has("restricted") && o.get("restricted").getAsBoolean();
            if (lk != b.locked || rs != b.restricted) { b.locked = lk; b.restricted = rs; b.setChanged(); }
        }
    }

    /** Ordre « airlock.set » : { id, cycle: "in"|"out" } et/ou { locked, restricted }. */
    public static String command(MinecraftServer server, JsonObject c) {
        AirlockPanelBlockEntity b = find(c.get("id").getAsString());
        if (b == null || !(b.getLevel() instanceof ServerLevel l)) return "Sas introuvable (zone non chargée ?)";
        if (c.has("locked")) b.locked = c.get("locked").getAsBoolean();
        if (c.has("restricted")) b.restricted = c.get("restricted").getAsBoolean();
        b.setChanged();
        if (c.has("cycle")) return b.cycle(l, null, c.get("cycle").getAsString().equals("out"));
        return null;
    }
}
