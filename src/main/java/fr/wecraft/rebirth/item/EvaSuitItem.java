package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Combinaison de sortie extravéhiculaire. Les quatre pièces forment une enveloppe étanche : dans le vide, son porteur
 * ne subit ni la décompression ni le froid, et respire la réserve d'O₂ du torse (puis ses lifepacks) tant qu'il en reste.
 * Le torse se recharge dans un compresseur LIFEPACK. Un lifepack seul ne protège que la respiration : quelques secondes
 * dans le vide.
 */
public class EvaSuitItem extends ArmorItem {
    public EvaSuitItem(Holder<ArmorMaterial> material, Type type, Properties p) { super(material, type, p); }

    public static double capacity() { return RebirthConfig.EVA_CAPACITY_MOL.get(); }

    public static boolean isTank(ItemStack s) { return s.getItem() instanceof EvaSuitItem e && e.getType() == Type.CHESTPLATE; }

    public static boolean fullSuit(LivingEntity e) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (!(e.getItemBySlot(slot).getItem() instanceof EvaSuitItem)) return false;
        return true;
    }

    /** Respire {@code mol} d'O₂ dans la réserve du torse. Vrai si tout a été fourni. */
    public static boolean breathe(Player p, double mol) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!isTank(chest)) return false;
        double have = LifepackItem.oxygen(chest);
        if (have >= mol) { LifepackItem.setOxygen(chest, have - mol); return true; }
        LifepackItem.setOxygen(chest, 0);
        return false;
    }

    /** Part d'O₂ restante dans la combinaison portée (0..1), -1 sans torse EVA. */
    public static double fraction(Player p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        return isTank(chest) ? LifepackItem.oxygen(chest) / capacity() : -1;
    }

    @Override public boolean isBarVisible(ItemStack s) { return isTank(s); }
    @Override public int getBarWidth(ItemStack s) { return (int) Math.round(13.0 * LifepackItem.oxygen(s) / capacity()); }
    @Override public int getBarColor(ItemStack s) { return LifepackItem.oxygen(s) / capacity() < 0.2 ? 0xFF5555 : 0x55CCFF; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        if (isTank(s)) {
            double o = LifepackItem.oxygen(s), min = o / Math.max(1e-6, RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get()) / 60.0;
            lines.add(Component.literal(String.format(Locale.ROOT, "O₂ : %.1f / %.0f mol (≈ %.0f min)", o, capacity(), min)).withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("Se recharge dans un compresseur LIFEPACK.").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.literal("Les quatre pièces : étanche dans le vide.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
