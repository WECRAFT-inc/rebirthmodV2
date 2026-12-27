package fr.wecraft.rebirth.suit;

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
 * Combinaison de protection contre les radiations : complète, elle divise la dose reçue par deux et demi. Aucune réserve
 * d'air (il faut un LIFEPACK), et le vide spatial la perce en quatre minutes.
 */
public class HazmatSuitItem extends ArmorItem {
    public HazmatSuitItem(Holder<ArmorMaterial> m, Type t, Properties p) { super(m, t, p.durability(SuitKind.HAZMAT.durability)); }

    public static boolean full(LivingEntity e) {
        for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (!(e.getItemBySlot(s).getItem() instanceof HazmatSuitItem)) return false;
        return true;
    }

    @Override public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @javax.annotation.Nullable T e, java.util.function.Consumer<net.minecraft.world.item.Item> broken) { return SuitKind.hurt(s, amount); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Complète : la meilleure protection contre les radiations.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal(SuitKind.HAZMAT.conditionText(s)).withStyle(SuitKind.condition(s) < 0.35 ? ChatFormatting.RED : ChatFormatting.GRAY));
        l.add(Component.literal("Pas d'air sans LIFEPACK. Le vide spatial la perce en 4 min.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
