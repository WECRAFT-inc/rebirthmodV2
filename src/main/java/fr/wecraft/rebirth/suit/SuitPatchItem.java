package fr.wecraft.rebirth.suit;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Rustine de combinaison : rend un tiers d'étanchéité à la combinaison portée, la sienne ou celle d'un équipier. */
public class SuitPatchItem extends Item {
    public SuitPatchItem(Properties p) { super(p); }

    private static boolean patch(ServerPlayer by, LivingEntity on, ItemStack st) {
        boolean any = false;
        for (var s : SuitKind.SLOTS) { ItemStack x = on.getItemBySlot(s); any |= SuitKind.of(x) != null && x.getDamageValue() > 0; }
        if (!any) { by.displayClientMessage(Component.literal("Aucune pièce de combinaison à réparer.").withStyle(ChatFormatting.GRAY), true); return false; }
        SuitKind.wear(on, -0.34);
        on.level().playSound(null, on.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.8f, 1.3f);
        by.displayClientMessage(Component.literal("Combinaison rapiécée : étanchéité " + Math.round(SuitKind.integrity(on) * 100) + " %.").withStyle(ChatFormatting.AQUA), true);
        if (!by.isCreative()) st.shrink(1);
        by.getCooldowns().addCooldown(st.getItem(), 30);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        if (p instanceof ServerPlayer sp) patch(sp, sp, st);
        return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack st, Player p, LivingEntity t, InteractionHand h) {
        if (!(t instanceof Player)) return InteractionResult.PASS;
        if (p instanceof ServerPlayer sp) patch(sp, t, p.getItemInHand(h));
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Rend un tiers d'étanchéité à la combinaison portée.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Clic : sur soi, ou sur la personne visée.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
