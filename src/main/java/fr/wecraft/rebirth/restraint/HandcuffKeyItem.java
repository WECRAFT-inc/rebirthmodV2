package fr.wecraft.rebirth.restraint;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Clé de menottes : ouvre les menottes d'une autre personne, ou les siennes (même au fond de l'inventaire). */
public class HandcuffKeyItem extends Item {
    public HandcuffKeyItem(Properties p) { super(p.stacksTo(1)); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ServerPlayer t) || !(player instanceof ServerPlayer sp)) return target instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
        if (Restraint.cuffed(t)) Restraint.uncuff(t, sp, false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Clic sur une personne menottée : la libérer.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Menotté, avec la clé sur soi : clic droit pour se libérer.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
