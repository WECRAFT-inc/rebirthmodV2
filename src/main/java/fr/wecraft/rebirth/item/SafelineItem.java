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

    /** Clic droit dans le vide en étant attaché : on se décroche, où qu'on soit. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (fr.wecraft.rebirth.safeline.Safeline.get(player) == null && !level.isClientSide) return net.minecraft.world.InteractionResultHolder.pass(stack);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) unclip(sp);
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void unclip(net.minecraft.server.level.ServerPlayer sp) {
        var t = fr.wecraft.rebirth.safeline.Safeline.get(sp);
        if (t == null) return;
        fr.wecraft.rebirth.safeline.Safeline.detach(sp, !sp.getAbilities().instabuild);
        sp.level().playSound(null, sp.blockPosition(), net.minecraft.sounds.SoundEvents.CHAIN_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.2f);
        sp.displayClientMessage(Component.translatable("info.rebirth.safeline.detached"), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rebirth.safeline",
                String.format(Locale.ROOT, "%.0f", RebirthConfig.SAFELINE_LENGTH.get())).withStyle(ChatFormatting.GRAY));
    }
}
