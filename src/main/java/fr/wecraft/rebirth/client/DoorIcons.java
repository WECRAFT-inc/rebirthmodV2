package fr.wecraft.rebirth.client;

import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.door.DoorSizes;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.client.renderer.item.ItemProperties;

/** Icône d'une porte selon son style (« rebirth:style » → modèles item/door_icon/*, liste dans door_icon_keys.json). */
public final class DoorIcons {
    private static final Map<String, Integer> INDEX = new HashMap<>();

    public static void register() {
        try (var in = DoorIcons.class.getResourceAsStream("/assets/rebirth/door_icon_keys.json")) {
            if (in != null) {
                JsonArray a = JsonParser.parseReader(new InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray();
                for (int i = 0; i < a.size(); i++) INDEX.put(a.get(i).getAsString(), i);
            }
        } catch (Exception e) { RebirthMod.LOGGER.warn("Icônes de portes : {}", e.toString()); }
        for (var d : DoorSizes.ITEMS.values())
            ItemProperties.register(d.get(), RebirthMod.id("style"), (stack, level, entity, seed) -> {
                String k = stack.get(ModDataComponents.DOOR_STYLE.get());
                Integer i = k == null ? null : INDEX.get(k);
                return i == null ? 0f : (i + 1) / 1000f;
            });
    }

    private DoorIcons() {}
}
