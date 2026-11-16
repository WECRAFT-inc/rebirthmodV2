package fr.wecraft.rebirth.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Centrifugeuse à particules : décolle le carbone d'une cartouche encrassée.
 * Rend une cartouche propre et le carbone retenu (capacité de la cartouche, 1 objet = 1 mol), poussé automatiquement
 * vers les blocs voisins (catalyseur à méthane collé à la centrifugeuse).
 */
public class CentrifugeBlockEntity extends GasMachineBlockEntity {
    public static final int SLOT_IN = 0, SLOT_FILTER = 1, SLOT_CARBON = 2;

    private final ItemStackHandler inv = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_IN -> stack.is(ModItems.CLOGGED_FILTER.get());
                case SLOT_FILTER -> stack.is(ModItems.FILTER_CARTRIDGE.get());
                default -> stack.is(ModItems.CARBON.get());
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_FILTER ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new MachineItemHandler(inv) {
        @Override
        protected boolean canInsert(int slot, ItemStack stack) {
            return slot == SLOT_IN && stack.is(ModItems.CLOGGED_FILTER.get());
        }

        @Override
        protected boolean canExtract(int slot) {
            return slot != SLOT_IN;
        }
    };
    private int progress;
    /** Carbone récupéré pas encore converti en objet entier (mol). */
    private double carbonBuffer;

    public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CENTRIFUGE.get(), pos, state, 40_000, 2_000);
    }

    @Override
    protected ItemStackHandler inventory() {
        return inv;
    }

    @Nullable
    @Override
    public IItemHandler itemHandler(@Nullable Direction side) {
        return automation;
    }

    @Override
    protected boolean tickServer(ServerLevel level) {
        pushItems(level, SLOT_CARBON);
        flushCarbon();
        if (inv.getStackInSlot(SLOT_IN).isEmpty()) {
            progress = 0;
            return false;
        }
        // Sortie pleine : on attend que la cartouche propre ou le carbone soient retirés
        if (!inv.getStackInSlot(SLOT_FILTER).isEmpty() || carbonBuffer >= 1.0) return false;
        if (!useEnergy(RebirthConfig.CENTRIFUGE_FE_PER_TICK.get())) return false;
        if (++progress < RebirthConfig.CENTRIFUGE_TICKS_PER_FILTER.get()) {
            setChanged();
            return true;
        }
        progress = 0;
        inv.extractItem(SLOT_IN, 1, false);
        inv.setStackInSlot(SLOT_FILTER, new ItemStack(ModItems.FILTER_CARTRIDGE.get()));
        carbonBuffer += RebirthConfig.FILTER_CARTRIDGE_CARBON_MOL.get();
        flushCarbon();
        setChanged();
        return true;
    }

    private void flushCarbon() {
        while (carbonBuffer >= 1.0) {
            int n = (int) Math.min(64, Math.floor(carbonBuffer));
            ItemStack rest = inv.insertItem(SLOT_CARBON, new ItemStack(ModItems.CARBON.get(), n), false);
            int inserted = n - rest.getCount();
            carbonBuffer -= inserted;
            if (inserted == 0) return;
        }
    }

    @Override
    public ItemInteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        if (!stack.is(ModItems.CLOGGED_FILTER.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level != null && !level.isClientSide) {
            ItemStack rest = inv.insertItem(SLOT_IN, stack.copy(), false);
            stack.setCount(rest.getCount());
        }
        return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide);
    }

    @Override
    public boolean sneakUse(Player player) {
        boolean any = false;
        for (int slot : new int[] {SLOT_FILTER, SLOT_CARBON}) {
            ItemStack s = inv.getStackInSlot(slot);
            if (s.isEmpty()) continue;
            inv.setStackInSlot(slot, ItemStack.EMPTY);
            if (!player.getInventory().add(s)) player.drop(s, false);
            any = true;
        }
        return any;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        int total = RebirthConfig.CENTRIFUGE_TICKS_PER_FILTER.get();
        lines.add(Component.translatable("info.rebirth.centrifuge.status", inv.getStackInSlot(SLOT_IN).getCount(),
                progress * 100 / Math.max(1, total), inv.getStackInSlot(SLOT_FILTER).getCount(), inv.getStackInSlot(SLOT_CARBON).getCount()));
        lines.add(Component.translatable("info.rebirth.centrifuge.hint"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("progress", progress);
        tag.putDouble("carbonBuffer", carbonBuffer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = tag.getInt("progress");
        carbonBuffer = tag.getDouble("carbonBuffer");
    }
}
