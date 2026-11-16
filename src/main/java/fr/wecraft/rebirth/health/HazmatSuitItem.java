package fr.wecraft.rebirth.health;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Combinaison de protection sanitaire (NRBC) : la cagoule filtre l'air (pas de contamination aérienne), la tenue
 * complète bloque aussi le contact avec les malades. Pas étanche au vide : ce n'est pas une EVA.
 */
public class HazmatSuitItem extends ArmorItem {
    public HazmatSuitItem(Holder<ArmorMaterial> m, Type t, Properties p) { super(m, t, p); }

    public static boolean full(LivingEntity e) {
        for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (!(e.getItemBySlot(s).getItem() instanceof HazmatSuitItem)) return false;
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal(getType() == Type.HELMET ? "Cagoule filtrante : protège de l'air contaminé." : "Tenue complète : protège aussi du contact avec les malades.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Ne protège pas du vide.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
