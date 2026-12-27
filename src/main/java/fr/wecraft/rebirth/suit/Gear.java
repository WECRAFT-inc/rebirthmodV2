package fr.wecraft.rebirth.suit;

import java.util.function.Supplier;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.identity.ChipItem;
import fr.wecraft.rebirth.item.LifepackItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Deux emplacements d'équipement dans l'inventaire : la puce d'identité et un LIFEPACK. */
public final class Gear {
    private Gear() {}
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RebirthMod.MODID);
    private static final Supplier<AttachmentType<Store>> GEAR = ATTACHMENTS.register("gear", () -> AttachmentType.serializable(Store::new).copyOnDeath().build());
    public static final int CHIP = 0, LIFEPACK = 1;
    /** Indice du premier emplacement dans le menu d'inventaire (fixé par le mixin). */
    public static int firstMenuSlot = -1;

    public static final class Store extends ItemStackHandler implements INBTSerializable<CompoundTag> {
        public Store() { super(2); }
        @Override public boolean isItemValid(int slot, ItemStack s) { return slot == CHIP ? s.getItem() instanceof ChipItem : s.getItem() instanceof LifepackItem || s.getItem() instanceof fr.wecraft.rebirth.suit.JetpackItem; }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public CompoundTag serializeNBT(HolderLookup.Provider r) { return super.serializeNBT(r); }
        @Override public void deserializeNBT(HolderLookup.Provider r, CompoundTag t) { super.deserializeNBT(r, t); }
    }

    public static Store of(Player p) { return p.getData(GEAR); }

    /**
     * Vue « vivante » des emplacements pour le menu d'inventaire. Le menu est créé avec le joueur, avant le chargement
     * de ses données et avant la copie à la réapparition, qui remplacent l'objet {@link Store} : les emplacements doivent
     * donc relire l'équipement du joueur à chaque accès, sinon ils écrivent dans une copie morte (objets refusés ou perdus).
     */
    public static final class Live implements net.neoforged.neoforge.items.IItemHandlerModifiable {
        private final Player owner;
        public Live(Player owner) { this.owner = owner; }
        private Store s() { return of(owner); }
        @Override public int getSlots() { return 2; }
        @Override public ItemStack getStackInSlot(int i) { return s().getStackInSlot(i); }
        @Override public ItemStack insertItem(int i, ItemStack st, boolean sim) { return s().insertItem(i, st, sim); }
        @Override public ItemStack extractItem(int i, int n, boolean sim) { return s().extractItem(i, n, sim); }
        @Override public int getSlotLimit(int i) { return 1; }
        @Override public boolean isItemValid(int i, ItemStack st) { return s().isItemValid(i, st); }
        @Override public void setStackInSlot(int i, ItemStack st) { s().setStackInSlot(i, st); }
    }

    /** Position des emplacements : colonne d'équipement à côté des armures (survie : à droite du joueur ; créatif : à droite des jambières). */
    public static final int SURVIVAL_X = 77, CREATIVE_X = 127;

    /** Indice d'équipement (0 puce, 1 LIFEPACK) d'un emplacement de menu, ou -1. */
    public static int gearIndex(net.minecraft.world.inventory.Slot s) {
        return s instanceof net.neoforged.neoforge.items.SlotItemHandler h && (h.getItemHandler() instanceof Store || h.getItemHandler() instanceof Live) ? h.getSlotIndex() : -1;
    }
    public static ItemStack chip(Player p) { return of(p).getStackInSlot(CHIP); }
    public static ItemStack lifepack(Player p) { return of(p).getStackInSlot(LIFEPACK); }

    /** Une puce ramassée va d'elle-même dans son emplacement, s'il est libre. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) { if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p && p.isAlive() && p.tickCount % 20 == 0) fr.wecraft.rebirth.identity.Identity.keepChipSlotted(p); }

    /** À la mort, l'équipement tombe comme le reste (sauf règle « keepInventory »). */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Player p) || p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        Store s = of(p);
        for (int i = 0; i < s.getSlots(); i++) {
            ItemStack st = s.getStackInSlot(i);
            if (st.isEmpty()) continue;
            e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.5, p.getZ(), st.copy()));
            s.setStackInSlot(i, ItemStack.EMPTY);
        }
    }
}
