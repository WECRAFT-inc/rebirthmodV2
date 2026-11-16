package fr.wecraft.rebirth.screen;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Configurateur d'écrans : clic sur un relais pour le sélectionner, puis clic sur des écrans (relier / délier)
 * ou sur un ordinateur (le relais lui obéit). Accroupi + clic dans le vide : désélectionne.
 */
public class ScreenLinkerItem extends Item {
    public ScreenLinkerItem(Properties properties) {
        super(properties);
    }

    private static BlockPos selected(ItemStack stack) {
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return t.contains("relay") ? BlockPos.of(t.getLong("relay")) : null;
    }

    private static void select(ItemStack stack, BlockPos pos) {
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (pos == null) t.remove("relay");
        else t.putLong("relay", pos.asLong());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();
        ItemStack stack = ctx.getItemInHand();
        if (level.isClientSide || player == null) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(pos) instanceof ScreenRelayBlockEntity relay) {
            relay.ensureId(level);
            select(stack, pos);
            say(player, Component.translatable("screen.rebirth.linker.selected", relay.id(), relay.screens().size()), ChatFormatting.AQUA);
            return InteractionResult.CONSUME;
        }
        BlockPos sel = selected(stack);
        ScreenRelayBlockEntity relay = sel != null && level.getBlockEntity(sel) instanceof ScreenRelayBlockEntity r ? r : null;
        if (level.getBlockEntity(pos) instanceof ScreenBlockEntity) {
            if (relay == null) return fail(player);
            boolean on = relay.toggleScreen(pos);
            if (!on && relay.screens().size() >= ScreenRelayBlockEntity.MAX_SCREENS)
                say(player, Component.translatable("screen.rebirth.linker.full", ScreenRelayBlockEntity.MAX_SCREENS), ChatFormatting.RED);
            else say(player, Component.translatable(on ? "screen.rebirth.linker.linked" : "screen.rebirth.linker.unlinked", relay.id(), relay.screens().size()), ChatFormatting.AQUA);
            return InteractionResult.CONSUME;
        }
        if (ComputerService.isComputer(level, pos)) {
            if (relay == null) return fail(player);
            relay.setComputer(pos);
            say(player, Component.translatable("screen.rebirth.linker.computer", relay.id(), pos.toShortString()), ChatFormatting.AQUA);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && selected(stack) != null) {
            if (!level.isClientSide) {
                select(stack, null);
                say(player, Component.translatable("screen.rebirth.linker.cleared"), ChatFormatting.GRAY);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    private static InteractionResult fail(Player player) {
        say(player, Component.translatable("screen.rebirth.linker.none"), ChatFormatting.RED);
        return InteractionResult.FAIL;
    }

    private static void say(Player p, Component c, ChatFormatting color) {
        p.displayClientMessage(c.copy().withStyle(color), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        BlockPos sel = selected(stack);
        tooltip.add(Component.translatable("screen.rebirth.linker.tip").withStyle(ChatFormatting.GRAY));
        if (sel != null) tooltip.add(Component.translatable("screen.rebirth.linker.current", sel.toShortString()).withStyle(ChatFormatting.AQUA));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return selected(stack) != null;
    }
}
