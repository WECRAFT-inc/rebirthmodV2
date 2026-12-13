package fr.wecraft.rebirth.blockentity;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Compresseur LIFEPACK : ne prélève que l'oxygène (membrane sélective) et le comprime à l'état gazeux dans le lifepack
 * posé dedans. Aspire par l'arrière (tuyau) ou directement dans la pièce voisine.
 */
public class LifepackCompressorBlockEntity extends GasMachineBlockEntity {
    /** Pression de remplissage d'un lifepack (kPa) : 20 MPa. */
    private static final double FILL_KPA = 20_000;
    /** On ne fait pas descendre l'O₂ de la pièce sous ce seuil (kPa). */
    private static final double ROOM_O2_FLOOR_KPA = 18.0;

    private final Port intake = addPort("intake", Side.BACK, true);
    private final ItemStackHandler inv = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return LifepackItem.isTank(stack);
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
            return LifepackItem.isTank(stack);
        }

        @Override
        protected boolean canExtract(int slot) {
            return LifepackItem.oxygen(inv.getStackInSlot(slot)) >= LifepackItem.capacity(inv.getStackInSlot(slot)) - 1e-6;
        }
    };

    public LifepackCompressorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LIFEPACK_COMPRESSOR.get(), pos, state, 40_000, 4_000);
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
        ItemStack pack = inv.getStackInSlot(0);
        if (pack.isEmpty()) return false;
        double have = LifepackItem.oxygen(pack);
        double room = LifepackItem.capacity(pack) - have;
        // Torse de combinaison : la batterie se recharge aussi (≈ 10 s)
        boolean charged = false;
        if (fr.wecraft.rebirth.suit.Suit.power(pack) < 1 && useEnergy(400)) {
            ItemStack c = pack.copy();
            fr.wecraft.rebirth.suit.Suit.setPower(c, fr.wecraft.rebirth.suit.Suit.power(pack) + 0.005);
            inv.setStackInSlot(0, c);
            pack = c;
            charged = true;
        }
        if (room <= 1e-9) return charged;
        GasHolder source = intake(level, intake);
        if (source == null) return false;
        double pO2 = source.gas().kPa(Substance.O2, source.volume());
        double floor = source == intake.buffer ? 0.5 : ROOM_O2_FLOOR_KPA;
        if (pO2 <= floor) return false;
        double mol = Math.min(RebirthConfig.LIFEPACK_COMPRESSOR_MOL_PER_SECOND.get() / 20.0, room);
        mol = Math.min(mol, source.gas().get(Substance.O2));
        if (mol <= 1e-9) return false;
        if (!useEnergy(compressionFe(mol, pO2, FILL_KPA))) return false;
        double taken = source.gas().take(Substance.O2, mol);
        source.changed();
        ItemStack copy = pack.copy();
        LifepackItem.setOxygen(copy, have + taken);
        inv.setStackInSlot(0, copy);
        return true;
    }

    @Override
    public ItemInteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        if (!LifepackItem.isTank(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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
        if (s.isEmpty()) lines.add(Component.translatable("info.rebirth.lifepack.empty_slot"));
        else lines.add(Component.translatable("info.rebirth.lifepack.charging",
                String.format(Locale.ROOT, "%.2f", LifepackItem.oxygen(s)), String.format(Locale.ROOT, "%.0f", LifepackItem.capacity(s))));
        lines.add(Component.translatable("info.rebirth.lifepack.hint"));
    }
}
