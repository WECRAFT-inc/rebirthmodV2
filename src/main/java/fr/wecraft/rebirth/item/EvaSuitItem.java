package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.suit.SuitKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Combinaisons à réserve d'air : EVA (scaphandre de sortie) et E.T (Exploration de Terrain), voir {@link SuitKind}. Les
 * quatre pièces forment une enveloppe étanche : son porteur ne subit ni la décompression ni le froid, et respire la réserve
 * d'O₂ du torse (puis ses lifepacks) tant qu'il en reste. Le torse se recharge dans un compresseur LIFEPACK. Un lifepack
 * seul ne protège que la respiration : quelques secondes dans le vide.
 */
public class EvaSuitItem extends ArmorItem {
    public final SuitKind kind;

    public EvaSuitItem(Holder<ArmorMaterial> material, Type type, SuitKind kind, Properties p) { super(material, type, p.durability(kind.durability)); this.kind = kind; }

    /** Réserve pleine (mol d'O₂) : la durée de la combinaison au rythme de respiration réglé. */
    public static double capacity(ItemStack s) {
        SuitKind k = SuitKind.of(s);
        return Math.max(1e-6, (k == null ? 0 : k == SuitKind.EVA ? RebirthConfig.EVA_MINUTES.get() : RebirthConfig.ET_MINUTES.get()) * 60 * RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get());
    }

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
        double have = Math.min(capacity(chest), LifepackItem.oxygen(chest));
        if (have >= mol) { LifepackItem.setOxygen(chest, have - mol); return true; }
        LifepackItem.setOxygen(chest, 0);
        return false;
    }

    /** Part d'O₂ restante dans la combinaison portée (0..1), -1 sans torse EVA. */
    public static double fraction(Player p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        return isTank(chest) ? LifepackItem.oxygen(chest) / capacity(chest) : -1;
    }

    @Override public boolean isBarVisible(ItemStack s) { return isTank(s) || super.isBarVisible(s); }
    @Override public int getBarWidth(ItemStack s) { return isTank(s) ? (int) Math.round(13.0 * Math.min(1, LifepackItem.oxygen(s) / capacity(s))) : super.getBarWidth(s); }
    @Override public int getBarColor(ItemStack s) { return !isTank(s) ? super.getBarColor(s) : LifepackItem.oxygen(s) / capacity(s) < 0.2 ? 0xFF5555 : 0x55CCFF; }
    @Override public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @javax.annotation.Nullable T e, java.util.function.Consumer<Item> broken) { return SuitKind.hurt(s, amount); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        if (isTank(s)) {
            double o = LifepackItem.oxygen(s), min = o / Math.max(1e-6, RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get()) / 60.0;
            lines.add(Component.literal(String.format(Locale.ROOT, "O₂ : %.1f / %.0f mol (≈ %.0f min)", o, capacity(s), min)).withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("Se recharge dans un compresseur LIFEPACK.").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.literal(kind.conditionText(s)).withStyle(SuitKind.condition(s) < 0.35 ? ChatFormatting.RED : ChatFormatting.GRAY));
        lines.add(Component.literal(kind == SuitKind.EVA ? "Complète : tient le vide et les planètes, 10 min d'air." : "Complète : 20 min d'air sur une planète. Le vide spatial la perce en 5 min.").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("Arrête " + Math.round(kind.shield * 100) + " % des microbes en parfait état.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
