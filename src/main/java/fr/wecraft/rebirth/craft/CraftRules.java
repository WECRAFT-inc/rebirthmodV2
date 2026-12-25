package fr.wecraft.rebirth.craft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Règles de fabrication venues de l'ordinateur de bord (page « Fabrication ») : recette d'origine libre, réservée
 * à une liste de personnes (métiers déjà résolus par le Worker) ou interdite, plus des recettes de remplacement 3×3.
 * Gardées sur disque : elles s'appliquent même si la liaison est coupée.
 */
public final class CraftRules {
    public record Alt(String[] grid, int count, boolean all, Set<String> allow) {}

    public record Rule(String mode, Set<String> allow, List<Alt> alts) {}

    private static volatile Map<Item, Rule> rules = Map.of();
    private static volatile String lastJson = "";
    /** Grilles dont le résultat affiché vient d'une recette de remplacement (consommation gérée par nous). */
    private static final Map<CraftingContainer, Boolean> ALT_ACTIVE = Collections.synchronizedMap(new WeakHashMap<>());

    /* ------------------------------------------------------------ mise à jour */

    public static void update(@Nullable JsonObject craft) {
        if (craft == null) return;
        String json = craft.toString();
        if (json.equals(lastJson)) return;
        lastJson = json;
        Map<Item, Rule> next = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : craft.entrySet()) {
            Item item = item(e.getKey());
            if (item == null) continue;
            JsonObject r = e.getValue().getAsJsonObject();
            List<Alt> alts = new ArrayList<>();
            for (JsonElement ae : r.has("alts") ? r.getAsJsonArray("alts") : new JsonArray()) {
                JsonObject a = ae.getAsJsonObject();
                String[] grid = new String[9];
                JsonArray g = a.getAsJsonArray("grid");
                for (int i = 0; i < 9; i++) grid[i] = i < g.size() ? g.get(i).getAsString() : "";
                alts.add(new Alt(grid, Math.max(1, a.has("count") ? a.get("count").getAsInt() : 1), a.has("all") && a.get("all").getAsBoolean(), set(a.getAsJsonArray("allow"))));
            }
            next.put(item, new Rule(r.has("mode") ? r.get("mode").getAsString() : "all", set(r.getAsJsonArray("allow")), alts));
        }
        rules = next;
        MinecraftServer srv = ServerLifecycleHooks.getCurrentServer();
        if (srv != null) srv.execute(() -> {
            Store st = store(srv);
            st.json = json;
            st.setDirty();
        });
        RebirthMod.LOGGER.info("Fabrication : {} règle(s) reçue(s) de l'ordinateur de bord", next.size());
    }

    /** Au démarrage : dernières règles connues. */
    public static void load(MinecraftServer srv) {
        lastJson = "";
        rules = Map.of();
        String json = store(srv).json;
        if (json != null && !json.isEmpty()) {
            try {
                update(JsonParser.parseString(json).getAsJsonObject());
            } catch (Exception ex) {
                RebirthMod.LOGGER.warn("Règles de fabrication illisibles : {}", ex.toString());
            }
        }
    }

    private static Set<String> set(@Nullable JsonArray a) {
        Set<String> s = new HashSet<>();
        if (a != null) a.forEach(x -> s.add(x.getAsString()));
        return s;
    }

    @Nullable
    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) return null;
        return BuiltInRegistries.ITEM.get(rl);
    }

    public static int count() {
        return rules.size();
    }

    /* ------------------------------------------------------------ décisions */

    private static boolean isAdmin(Player p) {
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        return link != null && link.acl().isAdmin(p.getUUID());
    }

    /** La recette normale de cet objet est-elle permise à ce joueur ? */
    public static boolean originalAllowed(Player p, ItemStack result) {
        Rule r = rules.get(result.getItem());
        if (r == null || "all".equals(r.mode)) return true;
        if (isAdmin(p)) return true;
        return "restricted".equals(r.mode) && r.allow.contains(p.getUUID().toString());
    }

    /** Résultat d'une recette de remplacement correspondant à la grille, pour ce joueur (vide sinon). */
    public static ItemStack alternative(Player p, CraftingContainer grid) {
        if (rules.isEmpty()) return ItemStack.EMPTY;
        String[] g = trim(names(grid), grid.getWidth(), grid.getHeight());
        if (g == null) return ItemStack.EMPTY;
        String id = p.getUUID().toString();
        boolean admin = isAdmin(p);
        for (Map.Entry<Item, Rule> e : rules.entrySet()) {
            for (Alt a : e.getValue().alts) {
                if (!(a.all || admin || a.allow.contains(id))) continue;
                String[] pat = trim(a.grid, 3, 3);
                if (pat != null && matches(pat, g)) return new ItemStack(e.getKey(), a.count);
            }
        }
        return ItemStack.EMPTY;
    }

    public static void markAlt(CraftingContainer grid, boolean on) {
        if (on) ALT_ACTIVE.put(grid, Boolean.TRUE);
        else ALT_ACTIVE.remove(grid);
    }

    public static boolean isAlt(CraftingContainer grid) {
        return ALT_ACTIVE.containsKey(grid);
    }

    /** Restes d'une recette de remplacement : seulement les contenants (seau vide…), le reste est consommé. */
    public static NonNullList<ItemStack> altRemainders(net.minecraft.world.item.crafting.RecipeInput input) {
        NonNullList<ItemStack> out = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (!s.isEmpty() && s.hasCraftingRemainingItem()) out.set(i, s.getCraftingRemainingItem());
        }
        return out;
    }

    private static String[] names(CraftingContainer grid) {
        String[] n = new String[grid.getWidth() * grid.getHeight()];
        for (int i = 0; i < n.length; i++) {
            ItemStack s = grid.getItem(i);
            n[i] = s.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        }
        return n;
    }

    /** Grille réduite à sa boîte englobante, encodée « w,h » + cases ; null si vide. */
    @Nullable
    private static String[] trim(String[] cells, int w, int h) {
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            String c = cells[x + y * w];
            if (c == null || c.isEmpty()) continue;
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
        }
        if (x1 < 0) return null;
        int tw = x1 - x0 + 1, th = y1 - y0 + 1;
        String[] out = new String[tw * th + 1];
        out[0] = tw + "," + th;
        for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
            String c = cells[(x0 + x) + (y0 + y) * w];
            out[1 + x + y * tw] = c == null ? "" : c;
        }
        return out;
    }

    private static boolean matches(String[] a, String[] b) {
        return java.util.Arrays.equals(a, b);
    }

    /* ------------------------------------------------------------ liste d'objets pour le site */

    public static JsonObject itemsMessage() {
        JsonObject o = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Item it : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(it);
            if (id.getPath().equals("air")) continue;
            JsonArray e = new JsonArray();
            e.add(id.toString());
            String name;
            try {
                name = fr.wecraft.rebirth.util.Noms.de(new ItemStack(it));
            } catch (Exception ex) {
                name = "";
            }
            e.add(name.startsWith("item.") || name.startsWith("block.") ? "" : name);
            arr.add(e);
            if (arr.size() >= 20000) break;
        }
        o.add("items", arr);
        return o;
    }

    /* ------------------------------------------------------------ sauvegarde */

    private static Store store(MinecraftServer srv) {
        return srv.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load, null), "rebirth_craft_rules");
    }

    public static final class Store extends SavedData {
        String json = "";

        static Store load(CompoundTag tag, HolderLookup.Provider registries) {
            Store s = new Store();
            s.json = tag.getString("rules");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putString("rules", json == null ? "" : json);
            return tag;
        }
    }

    /** Pour les auto-tests. */
    public static UUID testUuid() {
        return UUID.nameUUIDFromBytes("rebirth-craft-test".getBytes());
    }

    private CraftRules() {}
}
