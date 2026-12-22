package fr.wecraft.rebirth.meridian;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Liste d'accès poussée par le Worker : le contrôle des badges se fait en local, sans latence réseau. */
public final class MeridianAcl {
    private record DoorAcl(boolean locked, boolean lockdown, boolean broken, boolean open, Set<String> allow) {}

    private volatile Map<String, DoorAcl> doors = Map.of();
    private volatile Set<String> admins = Set.of();

    void update(JsonObject acl) {
        if (acl.has("uniforms") && acl.get("uniforms").isJsonObject()) {
            JsonObject u = acl.getAsJsonObject("uniforms");
            net.minecraft.server.MinecraftServer srv = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            if (srv != null) srv.execute(() -> fr.wecraft.rebirth.identity.Uniforms.update(srv, u));
        }
        if (acl.has("chip") && acl.get("chip").isJsonObject()) fr.wecraft.rebirth.chip.ChipData.update(acl.getAsJsonObject("chip"));
        Map<String, DoorAcl> next = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : acl.getAsJsonObject("doors").entrySet()) {
            JsonObject d = e.getValue().getAsJsonObject();
            Set<String> allow = new HashSet<>();
            d.getAsJsonArray("allow").forEach(x -> allow.add(x.getAsString()));
            next.put(e.getKey(), new DoorAcl(d.get("locked").getAsBoolean(), d.get("lockdown").getAsBoolean(),
                    d.get("broken").getAsBoolean(), d.get("public").getAsBoolean(), allow));
        }
        Set<String> a = new HashSet<>();
        acl.getAsJsonArray("admins").forEach(x -> a.add(x.getAsString()));
        doors = next;
        admins = a;
        if (acl.has("craft") && acl.get("craft").isJsonObject()) fr.wecraft.rebirth.craft.CraftRules.update(acl.getAsJsonObject("craft"));
        if (acl.has("build") && acl.get("build").isJsonObject()) fr.wecraft.rebirth.zone.BuildRules.update(acl.getAsJsonObject("build"));
        net.minecraft.server.MinecraftServer srv2 = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (srv2 != null) {
            JsonObject power = acl.has("power") && acl.get("power").isJsonObject() ? acl.getAsJsonObject("power") : null;
            JsonObject thermal = acl.has("thermal") && acl.get("thermal").isJsonObject() ? acl.getAsJsonObject("thermal") : null;
            JsonObject diseases = acl.has("diseases") && acl.get("diseases").isJsonObject() ? acl.getAsJsonObject("diseases") : null;
            JsonObject airlocks = acl.has("airlocks") && acl.get("airlocks").isJsonObject() ? acl.getAsJsonObject("airlocks") : null;
            srv2.execute(() -> {
                if (power != null) fr.wecraft.rebirth.power.PowerGrid.configure(power);
                if (thermal != null) {
                    Map<String, Double> sp = new HashMap<>();
                    for (Map.Entry<String, JsonElement> e : thermal.entrySet()) if (e.getValue().isJsonPrimitive()) sp.put(e.getKey(), e.getValue().getAsDouble());
                    fr.wecraft.rebirth.atmosphere.Thermal.configure(sp);
                    for (net.minecraft.server.level.ServerLevel l : srv2.getAllLevels()) fr.wecraft.rebirth.atmosphere.Thermal.applySetpoints(l);
                }
                if (diseases != null) fr.wecraft.rebirth.health.Diseases.configure(diseases);
                if (airlocks != null) fr.wecraft.rebirth.local.Airlocks.configure(srv2, airlocks);
            });
        }
    }

    public boolean isAdmin(UUID player) {
        return admins.contains(player.toString());
    }

    /** Une puce est présentée devant le lecteur de la porte doorId. */
    public boolean canOpen(UUID player, String doorId) {
        String id = player.toString();
        if (admins.contains(id)) return true;
        DoorAcl d = doors.get(doorId);
        if (d == null) return false;            // porte inconnue de l'ordinateur : refus par défaut
        if (d.broken || d.lockdown || d.locked) return false;
        return d.open || d.allow.contains(id);
    }

    /** Porte ouverte à tous (et ni verrouillée ni condamnée) : aucune puce n'est nécessaire. */
    public boolean isPublic(String doorId) {
        DoorAcl d = doors.get(doorId);
        return d != null && d.open && !d.broken && !d.lockdown && !d.locked;
    }

    /** Vrai si l'ordinateur de bord connaît cette porte. */
    public boolean knows(String doorId) {
        return doors.containsKey(doorId);
    }

    public boolean isLockedDown(String doorId) {
        DoorAcl d = doors.get(doorId);
        return d != null && (d.lockdown || d.locked);
    }
}
