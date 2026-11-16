package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Câble SAFELINE : clic droit sur une poignée SAFELINE pour s'y attacher. */
public class SafelineItem extends Item {
    public SafelineItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rebirth.safeline",
                String.format(Locale.ROOT, "%.0f", RebirthConfig.SAFELINE_LENGTH.get())).withStyle(ChatFormatting.GRAY));
    }
}
