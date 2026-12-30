package fr.wecraft.rebirth.monde;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Ce que le Cœur de colonie demande pour chaque module préfabriqué : data/rebirth/salles/couts.json, écrit par tools/salles/salles.py. */
public final class Couts {
    private Couts() {}
    private static Map<String, Map<Item, Integer>> tous;
    public static synchronized Map<String, Map<Item, Integer>> tous() {
        if (tous == null) {
            Map<String, Map<Item, Integer>> m = new LinkedHashMap<>();
            try (var in = new InputStreamReader(Couts.class.getResourceAsStream("/data/rebirth/salles/couts.json"), StandardCharsets.UTF_8)) {
                for (var e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) { Map<Item, Integer> c = new LinkedHashMap<>(); for (var i : e.getValue().getAsJsonObject().entrySet()) c.put(BuiltInRegistries.ITEM.get(ResourceLocation.parse(i.getKey())), i.getValue().getAsInt()); m.put(e.getKey(), c); }
            } catch (Exception ex) { RebirthMod.LOGGER.error("Coûts des modules illisibles", ex); }
            tous = m;
        }
        return tous;
    }
    public static Map<Item, Integer> de(String module) { return tous().getOrDefault(module, Map.of()); }
    public static int possede(Player p, Item i) { int n = 0; for (int k = 0; k < p.getInventory().getContainerSize(); k++) { ItemStack s = p.getInventory().getItem(k); if (s.is(i)) n += s.getCount(); } return n; }
    public static boolean assez(Player p, String module) { if (p.isCreative()) return true; for (var e : de(module).entrySet()) if (possede(p, e.getKey()) < e.getValue()) return false; return true; }
    static void prendre(Player p, String module) {
        if (p.isCreative()) return;
        for (var e : de(module).entrySet()) { int n = e.getValue(); for (int k = 0; k < p.getInventory().getContainerSize() && n > 0; k++) { ItemStack s = p.getInventory().getItem(k); if (!s.is(e.getKey())) continue; int q = Math.min(n, s.getCount()); s.shrink(q); n -= q; } }
        p.getInventory().setChanged();
    }
    /** Durée de fabrication, en ticks : de dix à quarante-cinq secondes selon la matière. */
    public static int duree(String module) { int n = 0; for (int v : de(module).values()) n += v; return Math.max(200, Math.min(900, 120 + n * 2)); }
}
