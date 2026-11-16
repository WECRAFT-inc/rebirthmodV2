package fr.wecraft.rebirth.identity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Puce d'identité. Celle qu'on porte décide de qui l'on est pour le vaisseau : portes, consoles, présentations.
 * Clic droit : porter cette puce (utile pour celle d'un autre, ramassée sur un mort).
 */
public class ChipItem extends Item {
    public ChipItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) Identity.wear(sp, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        Identity.Chip c = Identity.chipOf(stack);
        return c == null ? Component.translatable("item.rebirth.chip.blank") : Component.translatable("item.rebirth.chip.named", c.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Identity.Chip c = Identity.chipOf(stack);
        if (c == null) { tooltip.add(Component.translatable("tooltip.rebirth.chip.blank").withStyle(ChatFormatting.GRAY)); return; }
        tooltip.add(Component.literal(String.format("N° %06d", c.serial())).withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.rebirth.chip.use").withStyle(ChatFormatting.GRAY));
    }
}
