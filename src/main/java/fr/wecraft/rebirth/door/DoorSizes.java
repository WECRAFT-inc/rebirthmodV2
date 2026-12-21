package fr.wecraft.rebirth.door;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/** Tailles des portes pressurisées (largeur × hauteur), de la trappe 1×1 au joint de transition 26×24. */
public final class DoorSizes {
    public static final int[][] SIZES = {
        {1, 1}, {1, 2}, {2, 2}, {2, 3}, {3, 3}, {4, 3}, {4, 4}, {5, 4}, {5, 5}, {6, 4}, {6, 5}, {7, 4}, {7, 5}, {7, 6}, {8, 5}, {8, 6}, {9, 6}, {10, 6}, {11, 7}, {12, 7}, {13, 12}, {26, 24}
    };
    /** Rempli à l'enregistrement des objets. */
    public static final Map<String, DeferredItem<PressureDoorItem>> ITEMS = new LinkedHashMap<>();

    public static String key(int w, int h) {
        return w + "x" + h;
    }

    @Nullable
    public static Item item(int w, int h) {
        DeferredItem<PressureDoorItem> d = ITEMS.get(key(w, h));
        return d == null ? null : d.get();
    }

    private DoorSizes() {}
}
