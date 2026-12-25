package fr.wecraft.rebirth.door.reader;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Porte-carte : range jusqu'à 8 cartes d'accès. Présenté à un lecteur, il ouvre la porte si l'une de ses cartes y est
 * liée, sans sortir la carte. Dans l'inventaire, comme un sac : poser une carte dessus la range, clic droit dessus
 * (curseur vide) ressort la dernière.
 */
public class CardHolderItem extends Item {
    public static final int CAPACITY = 8;

    public CardHolderItem(Properties p) { super(p.stacksTo(1)); }

    public static List<ItemStack> cards(ItemStack holder) {
        List<ItemStack> out = new ArrayList<>();
        holder.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemsCopy().forEach(out::add);
        return out;
    }

    private static void store(ItemStack holder, List<ItemStack> cards) {
        holder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(cards));
    }

    /** Identifiants des cartes rangées (les cartes vierges n'en ont pas). */
    public static List<String> ids(ItemStack holder) {
        List<String> out = new ArrayList<>();
        for (ItemStack c : cards(holder)) {
            if (!(c.getItem() instanceof AccessCardItem)) continue;
            String id = AccessCardItem.existingId(c);
            if (!id.isEmpty()) out.add(id);
        }
        return out;
    }

    private static int count(List<ItemStack> l) { int n = 0; for (ItemStack s : l) n += s.getCount(); return n; }

    /** Ce qu'on peut ranger : cartes d'accès, carte d'identité, puce d'identité. Rien d'autre. */
    public static boolean accepts(ItemStack s) {
        return s.getItem() instanceof AccessCardItem || s.getItem() instanceof fr.wecraft.rebirth.identity.IdCardItem
                || s.getItem() instanceof fr.wecraft.rebirth.identity.ChipItem;
    }

    /** Clic droit dans le vide : ouvre le porte-carte. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp)
            sp.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, p) -> new CardHolderMenu(id, inv, hand), Component.literal("Porte-carte")));
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.6f, 1.4f);
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    /** Range des cartes depuis la pile donnée ; renvoie le nombre rangé. */
    private static int insert(ItemStack holder, ItemStack from) {
        if (!accepts(from)) return 0;
        List<ItemStack> l = cards(holder);
        int room = CAPACITY - count(l);
        int n = Math.min(room, from.getCount());
        if (n <= 0) return 0;
        ItemStack moved = from.split(n);
        boolean merged = false;
        for (ItemStack s : l) if (ItemStack.isSameItemSameComponents(s, moved) && s.getCount() + moved.getCount() <= s.getMaxStackSize()) { s.grow(moved.getCount()); merged = true; break; }
        if (!merged) l.add(moved);
        store(holder, l);
        return n;
    }

    private static ItemStack removeLast(ItemStack holder) {
        List<ItemStack> l = cards(holder);
        if (l.isEmpty()) return ItemStack.EMPTY;
        ItemStack last = l.remove(l.size() - 1);
        store(holder, l);
        return last;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack holder, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) return false;
        ItemStack other = slot.getItem();
        if (other.isEmpty()) {
            ItemStack out = removeLast(holder);
            if (!out.isEmpty()) { slot.safeInsert(out); player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.2f); }
        } else if (insert(holder, other) > 0) player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.2f);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack holder, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (carried.isEmpty()) {
            ItemStack out = removeLast(holder);
            if (!out.isEmpty()) { access.set(out); player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.2f); }
        } else if (insert(holder, carried) > 0) player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1.2f);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        List<ItemStack> l = cards(st);
        lines.add(Component.literal(count(l) + " / " + CAPACITY + " cartes").withStyle(ChatFormatting.AQUA));
        for (ItemStack c : l) {
            String id = c.getItem() instanceof AccessCardItem ? AccessCardItem.existingId(c) : "";
            String what = c.getItem() instanceof AccessCardItem ? (id.isEmpty() ? "carte vierge" : "carte n° " + id) : fr.wecraft.rebirth.util.Noms.de(c);
            lines.add(Component.literal(" • " + what + (c.getCount() > 1 ? " ×" + c.getCount() : "")).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.literal("Clic droit sur un lecteur : ouvre si une carte rangée est liée à la porte.").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("Clic droit dans le vide : ouvrir. Cartes d'accès, carte d'identité et puce.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
