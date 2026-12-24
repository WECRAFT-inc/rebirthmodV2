package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Lifepack : réserve d'oxygène gazeux sous pression. Tant qu'il en reste, son porteur respire dans le vide ou un air
 * irrespirable. Se recharge dans un compresseur LIFEPACK.
 */
public class LifepackItem extends Item {
    public LifepackItem(Properties properties) {
        super(properties);
    }

    public static double capacity() {
        return RebirthConfig.LIFEPACK_CAPACITY_MOL.get();
    }

    public static double oxygen(ItemStack stack) {
        Double d = stack.get(ModDataComponents.OXYGEN.get());
        return d == null ? 0 : d;
    }

    public static void setOxygen(ItemStack stack, double mol) {
        stack.set(ModDataComponents.OXYGEN.get(), Math.max(0, Math.min(capacity(stack), mol)));
    }

    /** Réservoir d'O₂ rechargeable : lifepack ou combinaison EVA (pièce de torse). */
    public static boolean isTank(ItemStack stack) {
        return stack.getItem() instanceof LifepackItem || EvaSuitItem.isTank(stack);
    }

    public static double capacity(ItemStack stack) {
        return EvaSuitItem.isTank(stack) ? EvaSuitItem.capacity(stack) : capacity();
    }

    public static ItemStack full() {
        ItemStack s = new ItemStack(ModItems.LIFEPACK.get());
        setOxygen(s, capacity());
        return s;
    }

    /** Prélève {@code mol} d'O₂ dans un lifepack de l'inventaire (le moins plein d'abord). Vrai si tout a été fourni. */
    public static boolean breathe(Player player, double mol) {
        ItemStack best = ItemStack.EMPTY;
        ItemStack worn = fr.wecraft.rebirth.health.Gear.lifepack(player);
        if (worn.getItem() instanceof LifepackItem && oxygen(worn) > 1e-9) best = worn;   // le LIFEPACK porté d'abord
        if (best.isEmpty()) {
            for (ItemStack s : player.getInventory().items) best = pick(best, s);
            for (ItemStack s : player.getInventory().offhand) best = pick(best, s);
            for (ItemStack s : player.getInventory().armor) best = pick(best, s);
        }
        if (best.isEmpty()) return false;
        double have = oxygen(best);
        if (have >= mol) {
            setOxygen(best, have - mol);
            return true;
        }
        setOxygen(best, 0);
        return breathe(player, mol - have);
    }

    private static ItemStack pick(ItemStack best, ItemStack s) {
        if (!(s.getItem() instanceof LifepackItem) || oxygen(s) <= 1e-9) return best;
        return best.isEmpty() || oxygen(s) < oxygen(best) ? s : best;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * oxygen(stack) / capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return oxygen(stack) / capacity() < 0.2 ? 0xFF5555 : 0x55CCFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        double o2 = oxygen(stack);
        double rate = RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get();
        tooltip.add(Component.translatable("tooltip.rebirth.lifepack",
                String.format(Locale.ROOT, "%.2f", o2), String.format(Locale.ROOT, "%.0f", capacity()),
                rate > 0 ? String.format(Locale.ROOT, "%.0f", o2 / rate / 60.0) : "∞").withStyle(ChatFormatting.GRAY));
    }
}
