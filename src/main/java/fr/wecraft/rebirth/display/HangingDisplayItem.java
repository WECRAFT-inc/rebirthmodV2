package fr.wecraft.rebirth.display;

import java.util.List;

import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public class HangingDisplayItem extends BlockItem {
    public HangingDisplayItem(Block b, Properties p) { super(b, p); }

    @Override
    public Component getName(ItemStack stack) {
        String d = stack.getOrDefault(ModDataComponents.DISPLAY.get(), HangingDesigns.first());
        return Component.translatable("painting.rebirth." + d + ".title");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Se pose n'importe où, la toile pend dans le vide.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Clic droit : autre format. Accroupi + clic droit : autre toile.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
