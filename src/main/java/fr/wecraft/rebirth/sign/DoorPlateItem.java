package fr.wecraft.rebirth.sign;

import java.util.List;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Plaque de porte : clic sur une porte 1×2, 2×2, 2×3 ou 3×3 pour y graver un nom et une fonction ; accroupi : la retirer. */
public class DoorPlateItem extends Item {
    public DoorPlateItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof PressureDoorBlockEntity part)) return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        PressureDoorBlockEntity door = part.controller();
        if (door == null || !(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (sp.isShiftKeyDown()) SignService.removeDoor(sp, door);
        else SignService.openDoor(sp, door);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Clic sur une porte 1×2, 2×2, 2×3 ou 3×3 : nom et fonction de la pièce ou de l'occupant.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Accroupi : retirer la plaque.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
