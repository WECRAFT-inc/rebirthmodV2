package fr.wecraft.rebirth.zone;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.power.ShipPlace;
import fr.wecraft.rebirth.ship.ShipPlacement;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Construction à bord : qui peut casser et poser des blocs dans le vaisseau. Règles poussées par la console
 * (page Construction) avec la liste d'accès : zone de chaque pièce (publique, privée, sécurisée), personnes
 * autorisées (partout en zone publique, ou pièce par pièce, avec une échéance), ingénieurs du bâtiment,
 * blocs libres et blocs protégés. Hors du vaisseau, ou protection coupée : rien n'est bloqué.
 */
public final class BuildRules {
    private static volatile boolean enabled;
    private static volatile Map<String, String> zones = Map.of();
    private static volatile Map<String, Long> builders = Map.of();
    private static volatile Map<String, Map<String, Long>> grants = Map.of();
    private static volatile Set<String> engineers = Set.of(), allow = Set.of(), deny = Set.of();

    public static void update(JsonObject b) {
        enabled = b.has("enabled") && b.get("enabled").getAsBoolean();
        Map<String, String> z = new HashMap<>();
        if (b.has("zones")) for (Map.Entry<String, JsonElement> e : b.getAsJsonObject("zones").entrySet()) z.put(e.getKey(), e.getValue().getAsString());
        zones = z;
        builders = times(b.has("builders") ? b.getAsJsonObject("builders") : null);
        Map<String, Map<String, Long>> g = new HashMap<>();
        if (b.has("grants")) for (Map.Entry<String, JsonElement> e : b.getAsJsonObject("grants").entrySet()) g.put(e.getKey(), times(e.getValue().getAsJsonObject()));
        grants = g;
        engineers = set(b, "engineers");
        allow = set(b, "allow");
        deny = set(b, "deny");
    }

    private static Map<String, Long> times(@Nullable JsonObject o) {
        Map<String, Long> m = new HashMap<>();
        if (o != null) for (Map.Entry<String, JsonElement> e : o.entrySet()) m.put(e.getKey(), e.getValue().isJsonPrimitive() ? e.getValue().getAsLong() : 0L);
        return m;
    }

    private static Set<String> set(JsonObject b, String k) {
        Set<String> s = new HashSet<>();
        if (b.has(k) && b.get(k).isJsonArray()) b.getAsJsonArray(k).forEach(x -> s.add(x.getAsString()));
        return s;
    }

    private static boolean live(@Nullable Map<String, Long> m, String id) {
        if (m == null) return false;
        Long t = m.get(id);
        return t != null && (t == 0 || t > System.currentTimeMillis());
    }

    /** Raison du refus, ou null si le joueur peut casser ou poser ce bloc ici. */
    @Nullable
    public static String refuse(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
        if (!enabled || p.hasPermissions(2)) return null;
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        if (link == null || !link.online()) return null;
        if (link.acl().isAdmin(p.getUUID())) return null;
        ShipPlace sp = ShipPlace.of(level, pos);
        boolean inRoom = !"?".equals(sp.room());
        if (!inRoom && !Boolean.TRUE.equals(ShipPlacement.aboard(level.getServer(), level, Vec3.atCenterOf(pos)))) return null;
        String id = p.getUUID().toString();
        String block = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (deny.contains(block)) return "Bloc protégé : seul l'admin peut le modifier.";
        String zone = inRoom ? zones.getOrDefault(sp.room(), "public") : "public";
        boolean granted = inRoom && live(grants.get(sp.room()), id);
        if ("secure".equals(zone)) {
            if (state.getBlock().getClass().getPackageName().startsWith("fr.wecraft.rebirth.door"))
                return "Porte d'une zone sécurisée : seul l'admin peut la démonter.";
            return granted ? null : "Zone sécurisée : il faut l'autorisation d'un niveau 5 ou plus (console, page Construction).";
        }
        if (allow.contains(block) || granted || engineers.contains(id)) return null;
        if ("private".equals(zone)) return "Pièce privée : seuls ses occupants autorisés et les ingénieurs du bâtiment y construisent.";
        return live(builders, id) ? null : "Construire à bord demande une autorisation (console, page Construction).";
    }

    public static void onBreak(BlockEvent.BreakEvent ev) {
        if (!(ev.getPlayer() instanceof ServerPlayer p) || !(ev.getLevel() instanceof ServerLevel sl)) return;
        String why = refuse(p, sl, ev.getPos(), ev.getState());
        if (why != null) { ev.setCanceled(true); p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); }
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !(ev.getLevel() instanceof ServerLevel sl)) return;
        String why = refuse(p, sl, ev.getPos(), ev.getPlacedBlock());
        if (why != null) { ev.setCanceled(true); p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); p.containerMenu.broadcastChanges(); }
    }

    private BuildRules() {}
}
