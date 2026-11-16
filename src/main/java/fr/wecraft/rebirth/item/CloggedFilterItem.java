package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Cartouche encrassée : contient le carbone déposé ; à jeter ou à régénérer dans une centrifugeuse à particules. */
public class CloggedFilterItem extends Item {
    public CloggedFilterItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rebirth.clogged_filter",
                String.format(Locale.ROOT, "%.0f", RebirthConfig.FILTER_CARTRIDGE_CARBON_MOL.get())).withStyle(ChatFormatting.GRAY));
    }
}
