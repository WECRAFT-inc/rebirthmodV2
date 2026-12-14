package fr.wecraft.rebirth.client;

import java.util.HashMap;
import java.util.Map;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.display.HangingDesigns;
import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** Icône d'inventaire = l'image de la toile ou du tableau (modèles générés par tools/models/display_icons.py). */
public final class DisplayIcons {
    private DisplayIcons() {}

    private static final Map<String, Integer> INDEX = new HashMap<>();
    static {
        for (int i = 0; i < HangingDesigns.ALL.size(); i++) INDEX.put(HangingDesigns.ALL.get(i).id(), i + 1);
    }

    static void register() {
        ItemProperties.register(ModItems.HANGING_DISPLAY.get(), RebirthMod.id("design"),
                (st, l, e, s) -> INDEX.getOrDefault(st.getOrDefault(ModDataComponents.DISPLAY.get(), ""), 0));
        ItemProperties.register(Items.PAINTING, RebirthMod.id("design"), (st, l, e, s) -> painting(st));
    }

    private static float painting(ItemStack st) {
        CustomData d = st.get(DataComponents.ENTITY_DATA);
        if (d == null) return 0;
        String v = d.copyTag().getString("variant");
        if (!v.startsWith(RebirthMod.MODID + ":")) return 0;
        return INDEX.getOrDefault(v.substring(RebirthMod.MODID.length() + 1), 0);
    }
}
