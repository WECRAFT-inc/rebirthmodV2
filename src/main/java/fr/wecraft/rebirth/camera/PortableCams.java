package fr.wecraft.rebirth.camera;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Caméras portatives allumées : code → porteur (vu il y a moins de 2 s). */
public final class PortableCams {
    private PortableCams() {}

    private record Holder(UUID player, long seen) {}
    private static final Map<String, Holder> ON = new ConcurrentHashMap<>();

    static void seen(String code, ServerPlayer p) { ON.put(code, new Holder(p.getUUID(), System.currentTimeMillis())); }

    /** Porteur d'une caméra portative allumée, ou null. */
    @Nullable
    public static ServerPlayer holder(MinecraftServer server, String code) {
        Holder h = ON.get(code);
        if (h == null) return null;
        if (System.currentTimeMillis() - h.seen > 2000) { ON.remove(code); return null; }
        return server.getPlayerList().getPlayer(h.player);
    }

    public static int count() { return ON.size(); }
}
