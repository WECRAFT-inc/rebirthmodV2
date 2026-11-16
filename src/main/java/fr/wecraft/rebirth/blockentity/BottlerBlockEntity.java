package fr.wecraft.rebirth.blockentity;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.item.CryoBottleItem;
import fr.wecraft.rebirth.item.GasCylinderItem;
import fr.wecraft.rebirth.registry.ModBlockEntities;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Embouteilleur : remplit le récipient posé dedans.
 *  - bouteille de gaz : compresse le gaz reçu à l'arrière (n'importe quel mélange) jusqu'à la pression max ;
 *  - bouteille cryogénique : la remplit avec le liquide de son réservoir (alimenté par un condenseur, une cuve...).
 * Clic droit avec une bouteille : la dépose ; accroupi + clic droit main vide : la reprend.
 */
public class BottlerBlockEntity extends GasMachineBlockEntity {
    public static final int TANK_CAPACITY = 16_000;
    private static final int LIQUID_MB_PER_TICK = 100;

    private final Port input = addPort("gas_in", Side.BACK, true);
    private final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final ItemStackHandler inv = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof GasCylinderItem || stack.getItem() instanceof CryoBottleItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new MachineItemHandler(inv) {
        @Override
        protected boolean canInsert(int slot, ItemStack stack) {
            return inv.isItemValid(slot, stack);
        }

        @Override
        protected boolean canExtract(int slot) {
            return isFull(inv.getStackInSlot(slot));
        }
    };

    public BottlerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOTTLER.get(), pos, state, 60_000, 6_000);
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

    @Nullable
    @Override
    public IFluidHandler fluidHandler(@Nullable Direction side) {
        return tank;
    }

    private boolean isFull(ItemStack stack) {
        if (stack.getItem() instanceof GasCylinderItem) {
            return GasCylinderItem.pressureKPa(stack) >= RebirthConfig.COMPRESSOR_MAX_KPA.get() * 0.999;
        }
        if (stack.getItem() instanceof CryoBottleItem) {
            return CryoBottleItem.contents(stack).getAmount() >= CryoBottleItem.capacity();
        }
        return false;
    }

    @Override
    protected boolean tickServer(ServerLevel level) {
        ItemStack stack = inv.getStackInSlot(0);
        if (stack.isEmpty() || isFull(stack)) return false;
        if (stack.getItem() instanceof GasCylinderItem) {
            GasMix inside = GasCylinderItem.getGas(stack);
            double vol = GasCylinderItem.volume();
            double mol = Math.min(RebirthConfig.COMPRESSOR_MOL_PER_SECOND.get() / 20.0, input.gas().total());
            double room = fr.wecraft.rebirth.atmosphere.Gas.moles(RebirthConfig.COMPRESSOR_MAX_KPA.get(), vol) - inside.total();
            mol = Math.min(mol, room);
            if (mol <= 1e-9) return false;
            if (!useEnergy(compressionFe(mol, input.kPa(), inside.pressureKPa(vol)))) return false;
            inside.addAll(input.gas().takeMoles(mol));
            ItemStack copy = stack.copy();
            GasCylinderItem.setGas(copy, inside);
            inv.setStackInSlot(0, copy);
            return true;
        }
        if (stack.getItem() instanceof CryoBottleItem && !tank.isEmpty()) {
            ItemStack copy = stack.copy();
            FluidHandlerItemStack h = CryoBottleItem.handler(copy);
            FluidStack offer = tank.getFluid().copyWithAmount(Math.min(LIQUID_MB_PER_TICK, tank.getFluidAmount()));
            int filled = h.fill(offer, IFluidHandler.FluidAction.EXECUTE);
            if (filled <= 0) return false;
            tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
            inv.setStackInSlot(0, h.getContainer());
            return true;
        }
        return false;
    }

    @Override
    public ItemInteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        if (!inv.isItemValid(0, stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level != null && !level.isClientSide) {
            ItemStack old = inv.getStackInSlot(0);
            inv.setStackInSlot(0, stack.split(1));
            if (!old.isEmpty() && !player.getInventory().add(old)) player.drop(old, false);
        }
        return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide);
    }

    @Override
    public boolean sneakUse(Player player) {
        ItemStack s = inv.getStackInSlot(0);
        if (s.isEmpty()) return false;
        inv.setStackInSlot(0, ItemStack.EMPTY);
        if (!player.getInventory().add(s)) player.drop(s, false);
        return true;
    }

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        ItemStack s = inv.getStackInSlot(0);
        if (s.isEmpty()) {
            lines.add(Component.translatable("info.rebirth.bottler.empty"));
        } else if (s.getItem() instanceof GasCylinderItem) {
            lines.add(Component.translatable("info.rebirth.bottler.cylinder",
                    String.format(Locale.ROOT, "%.0f", GasCylinderItem.pressureKPa(s))));
        } else {
            lines.add(Component.translatable("info.rebirth.bottler.cryo", CryoBottleItem.contents(s).getAmount(), CryoBottleItem.capacity()));
        }
        lines.add(Component.translatable("info.rebirth.tank.liquid",
                tank.isEmpty() ? Component.translatable("tooltip.rebirth.empty") : tank.getFluid().getHoverName(),
                tank.getFluidAmount(), TANK_CAPACITY));
        lines.add(Component.translatable("info.rebirth.bottler.hint"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
    }
}
