package fr.wecraft.rebirth.security;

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

/**
 * Module détecteur de mouvement : accroupi + clic sur une porte pour l'y monter (ou le reprendre). La porte s'ouvre
 * à l'approche des personnes autorisées et se referme derrière elles.
 */
public class MotionModuleItem extends Item {
    public MotionModuleItem(Properties p) { super(p.stacksTo(16)); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof PressureDoorBlockEntity be)) return InteractionResult.PASS;
        if (ctx.getPlayer() == null || !ctx.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        PressureDoorBlockEntity c = be.controller();
        if (c == null || !(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (c.hasMotion()) {
            c.setMotion(false);
            if (!sp.getAbilities().instabuild) sp.getInventory().placeItemBackInInventory(new ItemStack(this));
            sp.displayClientMessage(Component.literal("Détecteur retiré de la porte " + c.doorId() + ".").withStyle(ChatFormatting.AQUA), true);
        } else {
            c.setMotion(true);
            if (!sp.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
            sp.displayClientMessage(Component.literal("Détecteur monté : la porte " + c.doorId() + " s'ouvre à votre approche.").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Accroupi + clic sur une porte : monter / reprendre.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Ouvre aux personnes autorisées, referme derrière elles.").withStyle(ChatFormatting.GRAY));
    }
}
