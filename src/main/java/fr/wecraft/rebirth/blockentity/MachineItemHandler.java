package fr.wecraft.rebirth.blockentity;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Vue « automatisation » (entonnoirs, tuyaux d'objets) d'un inventaire de machine, avec règles d'entrée/sortie. */
public abstract class MachineItemHandler implements IItemHandler {
    private final ItemStackHandler inv;

    protected MachineItemHandler(ItemStackHandler inv) {
        this.inv = inv;
    }

    protected abstract boolean canInsert(int slot, ItemStack stack);

    protected abstract boolean canExtract(int slot);

    @Override
    public int getSlots() {
        return inv.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inv.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return canInsert(slot, stack) ? inv.insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return canExtract(slot) ? inv.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return inv.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return canInsert(slot, stack);
    }
}
