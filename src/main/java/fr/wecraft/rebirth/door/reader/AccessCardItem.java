package fr.wecraft.rebirth.door.reader;

import java.util.List;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

/** Carte d'accès : un identifiant unique. Accroupi + clic droit sur un lecteur : la lie (ou la retire) pour sa porte. */
public class AccessCardItem extends Item {
    public AccessCardItem(Properties p) { super(p); }

    private static CompoundTag tag(ItemStack st) { return st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    /** Identifiant déjà attribué, ou "" (carte vierge) — sans en créer. */
    public static String existingId(ItemStack st) { return tag(st).getString("cardId"); }

    public static String id(ItemStack st, RandomSource r) {
        String id = tag(st).getString("cardId");
        if (!id.isEmpty()) return id;
        id = String.format("%08X", r.nextInt() & 0x7FFFFFFF);
        CompoundTag t = tag(st); t.putString("cardId", id);
        st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return id;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player pl = ctx.getPlayer();
        if (pl == null || !pl.isShiftKeyDown() || !(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof CardReaderBlock rb)) return InteractionResult.PASS;
        if (ctx.getLevel() instanceof ServerLevel sl && pl instanceof ServerPlayer sp && sl.getBlockEntity(ctx.getClickedPos()) instanceof CardReaderBlockEntity be) {
            PressureDoorBlockEntity d = be.door(sl);
            if (d == null) { sp.displayClientMessage(Component.literal("Lecteur lié à aucune porte.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
            ItemStack card = ctx.getItemInHand();
            boolean wasLinked = CardCopyRecipe.linked(card) && d.cardOk(id(card, sp.getRandom()));
            // Première carte : n'importe qui peut la lier. Ensuite plus aucune nouvelle carte : on duplique la carte
            // liée (carte liée + carte vierge à l'artisanat). La carte liée peut toujours être retirée par son porteur.
            if (!wasLinked && d.cardCount() > 0) {
                sp.displayClientMessage(Component.literal("Cette porte a déjà sa carte : impossible d'en lier une autre. Copiez la carte liée (carte liée + carte vierge à l'artisanat).")
                        .withStyle(ChatFormatting.RED), true);
                sl.playSound(null, ctx.getClickedPos(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.6f, 0.6f);
                return InteractionResult.CONSUME;
            }
            if (!CardCopyRecipe.linked(card) && card.getCount() > 1) {
                // Pile de cartes vierges : on n'en lie qu'une, prise sur la pile.
                ItemStack one = card.split(1);
                id(one, sp.getRandom());
                if (!sp.getInventory().add(one)) sp.drop(one, false);
                card = one;
            }
            String id = id(card, sp.getRandom());
            boolean linked = d.toggleCard(id);
            sp.displayClientMessage(Component.literal(linked ? "Carte " + id + " liée à la porte " + d.doorId() + " (tous ses lecteurs)." : "Carte " + id + " retirée de la porte " + d.doorId() + ".")
                    .withStyle(linked ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
            sl.playSound(null, ctx.getClickedPos(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.6f, linked ? 1.6f : 0.8f);
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        String id = tag(st).getString("cardId");
        lines.add(Component.literal(id.isEmpty() ? "Carte vierge" : "Carte n° " + id).withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("Accroupi + clic droit sur un lecteur : lier à sa porte (seulement si elle n'a pas encore de carte), ou retirer.").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("Copie : cette carte + une carte vierge à l'artisanat.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
