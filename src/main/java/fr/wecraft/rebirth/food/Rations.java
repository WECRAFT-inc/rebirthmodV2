package fr.wecraft.rebirth.food;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Rations lyophilisées : toute la nourriture du jeu est servie en sachets (textures et noms remplacés, propriétés gardées).
 * Ration chaude (aliment de base cuit) : nourrit mieux, réchauffe le corps ; ration froide (aliment cru) : nourrit moins,
 * rafraîchit. Les recettes de cuisine ne se font plus qu'à la station de cuisine.
 */
public final class Rations {
    private Rations() {}

    /** Aliments cuits (rations chaudes). Tout autre aliment est une ration froide. */
    public static final Set<String> HOT = Set.of("cooked_beef", "cooked_porkchop", "cooked_chicken", "cooked_mutton", "cooked_rabbit", "cooked_cod", "cooked_salmon",
            "baked_potato", "bread", "mushroom_stew", "rabbit_stew", "beetroot_soup", "suspicious_stew", "pumpkin_pie", "cookie", "dried_kelp");

    /** Effet thermique d'une ration, en degrés ressentis, pendant 5 minutes après le repas. */
    public static final double HOT_BIAS = 10, COLD_BIAS = -12;
    private static final int BIAS_TICKS = 20 * 60 * 5;
    private static final Map<UUID, double[]> BIAS = new HashMap<>();

    public static boolean isRation(Item it) {
        return BuiltInRegistries.ITEM.getKey(it).getNamespace().equals("minecraft") && it.components().has(DataComponents.FOOD);
    }
    public static boolean isRation(ItemStack st) { return !st.isEmpty() && isRation(st.getItem()); }
    public static boolean isHot(Item it) { return HOT.contains(BuiltInRegistries.ITEM.getKey(it).getPath()); }

    /** Résultat de fabrication réservé à la station de cuisine. */
    public static boolean kitchenOnly(ItemStack result) {
        return !result.isEmpty() && (result.has(DataComponents.FOOD) || result.is(Items.CAKE));
    }

    /** Température ressentie ajoutée par le dernier repas (0 si aucun effet en cours). */
    public static double thermalBias(ServerPlayer p) {
        double[] b = BIAS.get(p.getUUID());
        if (b == null) return 0;
        if (p.level().getGameTime() > b[1]) { BIAS.remove(p.getUUID()); return 0; }
        return b[0];
    }

    /** Chaud : +25 % de nutrition (au moins +1) et +20 % de saturation ; froid : -30 % (au moins 1). */
    public static void onComponents(ModifyDefaultComponentsEvent e) {
        for (Item it : BuiltInRegistries.ITEM) {
            if (!isRation(it)) continue;
            FoodProperties f = it.components().get(DataComponents.FOOD);
            if (f == null) continue;
            boolean hot = isHot(it);
            int n = hot ? f.nutrition() + Math.max(1, Math.round(f.nutrition() * 0.25f)) : Math.max(1, Math.round(f.nutrition() * 0.7f));
            float sat = f.saturation() * (hot ? 1.2f : 0.7f);
            FoodProperties nf = new FoodProperties(n, sat, f.canAlwaysEat(), f.eatSeconds(), f.usingConvertsTo(), f.effects());
            e.modify(it, b -> b.set(DataComponents.FOOD, nf));
        }
    }

    public static void onEaten(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !isRation(e.getItem())) return;
        boolean hot = isHot(e.getItem().getItem());
        BIAS.put(p.getUUID(), new double[]{hot ? HOT_BIAS : COLD_BIAS, p.level().getGameTime() + BIAS_TICKS});
        if (!hot && p.isOnFire()) p.setRemainingFireTicks(Math.max(0, p.getRemainingFireTicks() - 40));
        if (hot) p.setTicksFrozen(Math.max(0, p.getTicksFrozen() - 120));
    }

    public static void onTooltip(ItemTooltipEvent e) {
        if (!isRation(e.getItemStack())) return;
        boolean hot = isHot(e.getItemStack().getItem());
        e.getToolTip().add(1, Component.translatable(hot ? "tooltip.rebirth.ration_hot" : "tooltip.rebirth.ration_cold").withStyle(hot ? ChatFormatting.GOLD : ChatFormatting.AQUA));
    }
}
