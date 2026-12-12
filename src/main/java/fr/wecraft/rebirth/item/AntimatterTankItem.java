package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Cuve à matière noire en main : affiche sa charge. */
public class AntimatterTankItem extends BlockItem {
    public AntimatterTankItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Double g = stack.get(ModDataComponents.ANTIMATTER.get());
        tooltip.add(Component.translatable("info.rebirth.antimatter.level", String.format(Locale.ROOT, "%.2f", g == null ? 0 : g),
                String.format(Locale.ROOT, "%.2f", RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get())).withStyle(ChatFormatting.GRAY));
    }
}
