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

/** Menottes : sur une personne maîtrisée (taser) ou qui se rend (accroupie). */
public class HandcuffsItem extends Item {
    public HandcuffsItem(Properties p) { super(p.stacksTo(4)); }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ServerPlayer t) || !(player instanceof ServerPlayer sp)) return target instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
        if (Restraint.cuffed(t)) { sp.displayClientMessage(Component.literal("Déjà menotté.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.CONSUME; }
        if (!Restraint.stunned(t) && !t.isShiftKeyDown()) {
            sp.displayClientMessage(Component.literal("La personne doit être maîtrisée (taser) ou se rendre (accroupie).").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (Restraint.cuff(sp, t) && !sp.isCreative()) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Sur une personne maîtrisée ou qui se rend : plus d'outils, d'inventaire ni de machines.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Laisse ou chaîne en main : la faire suivre, puis l'attacher à un poteau.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
