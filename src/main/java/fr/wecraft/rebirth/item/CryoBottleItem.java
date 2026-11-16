package fr.wecraft.rebirth.item;

import java.util.List;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;

/** Bouteille cryogénique : contient un liquide (O₂, N₂, H₂, CH₄ liquides ou ergol). Compatible avec tout tuyau à fluides. */
public class CryoBottleItem extends Item {
    public CryoBottleItem(Properties properties) {
        super(properties);
    }

    public static int capacity() {
        return RebirthConfig.CRYO_BOTTLE_CAPACITY_MB.get();
    }

    public static FluidHandlerItemStack handler(ItemStack stack) {
        return new FluidHandlerItemStack(ModDataComponents.FLUID, stack, capacity());
    }

    public static FluidStack contents(ItemStack stack) {
        SimpleFluidContent c = stack.get(ModDataComponents.FLUID.get());
        return c == null ? FluidStack.EMPTY : c.copy();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !contents(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * contents(stack).getAmount() / capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x9FD8FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        FluidStack f = contents(stack);
        if (f.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.rebirth.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.rebirth.fluid", f.getHoverName(), f.getAmount(), capacity())
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
