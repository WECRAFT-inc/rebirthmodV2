package fr.wecraft.rebirth.door.reader;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Porte-carte ouvert (clic droit dans le vide) : 8 emplacements pour cartes d'accès, carte d'identité et puce. */
public class CardHolderMenu extends AbstractContainerMenu {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, fr.wecraft.rebirth.RebirthMod.MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<CardHolderMenu>> TYPE = MENUS.register("card_holder",
            () -> new MenuType<>(CardHolderMenu::new, FeatureFlags.VANILLA_SET));

    private final SimpleContainer box = new SimpleContainer(CardHolderItem.CAPACITY);
    private final Player player;
    private final InteractionHand hand;
    /** Emplacement de l'inventaire qui tient le porte-carte (verrouillé pendant l'ouverture). */
    private final int heldSlot;

    public CardHolderMenu(int id, Inventory inv) { this(id, inv, InteractionHand.MAIN_HAND); }

    public CardHolderMenu(int id, Inventory inv, InteractionHand hand) {
        super(TYPE.get(), id);
        this.player = inv.player;
        this.hand = hand;
        this.heldSlot = hand == InteractionHand.MAIN_HAND ? inv.selected : 40;
        ItemStack holder = holder();
        if (holder.getItem() instanceof CardHolderItem) {
            List<ItemStack> l = CardHolderItem.cards(holder);
            for (int i = 0; i < l.size() && i < box.getContainerSize(); i++) box.setItem(i, l.get(i));
        }
        box.addListener(c -> save());
        for (int i = 0; i < CardHolderItem.CAPACITY; i++)
            addSlot(new Slot(box, i, 8 + i * 18 + 9, 20) {
                @Override public boolean mayPlace(ItemStack s) { return CardHolderItem.accepts(s); }
                @Override public int getMaxStackSize() { return 16; }
            });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, 51 + r * 18));
        for (int c = 0; c < 9; c++) {
            final int idx = c;
            addSlot(new Slot(inv, c, 8 + c * 18, 109) {
                @Override public boolean mayPickup(Player p) { return idx != heldSlot; }
            });
        }
    }

    private ItemStack holder() { return player.getItemInHand(hand); }

    private void save() {
        ItemStack holder = holder();
        if (!(holder.getItem() instanceof CardHolderItem)) return;
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < box.getContainerSize(); i++) if (!box.getItem(i).isEmpty()) l.add(box.getItem(i).copy());
        holder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(l));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player p) {
        if (type == ClickType.SWAP && button == heldSlot) return;   // touche numérique sur le porte-carte lui-même
        super.clicked(slot, button, type, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem(), copy = st.copy();
        int n = CardHolderItem.CAPACITY;
        if (index < n) { if (!moveItemStackTo(st, n, slots.size(), true)) return ItemStack.EMPTY; }
        else if (!CardHolderItem.accepts(st) || !moveItemStackTo(st, 0, n, false)) return ItemStack.EMPTY;
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player p) { return holder().getItem() instanceof CardHolderItem; }

    @Override
    public void removed(Player p) {
        super.removed(p);
        save();
    }
}
