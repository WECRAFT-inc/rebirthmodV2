package com.wecraft.rebirth.meridian;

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

    public boolean isLockedDown(String doorId) {
        DoorAcl d = doors.get(doorId);
        return d != null && (d.lockdown || d.locked);
    }
}
