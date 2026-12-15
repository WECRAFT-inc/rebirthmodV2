package fr.wecraft.rebirth.security;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Coffre-fort : 27 cases derrière une serrure électronique (code, empreinte, carte selon les réglages). */
public class SafeBlockEntity extends BaseContainerBlockEntity implements Lockable {
    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    private final SecurityLock lock;
    private int feedback;
    private long feedbackUntil;

    public SafeBlockEntity(BlockPos pos, BlockState state) {
        super(fr.wecraft.rebirth.registry.ModBlockEntities.SAFE.get(), pos, state);
        lock = new SecurityLock(state.getBlock() instanceof SafeBlock b && b.biometric ? SecurityLock.BIO : SecurityLock.CODE);
    }

    public boolean biometric() { return getBlockState().getBlock() instanceof SafeBlock b && b.biometric; }
    public int feedback(long now) { return now < feedbackUntil ? feedback : 0; }

    @Override protected Component getDefaultName() { return Component.literal(biometric() ? "Coffre-fort biométrique" : "Coffre-fort"); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> l) { items = l; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return ChestMenu.threeRows(id, inv, this); }
    @Override public int getContainerSize() { return 27; }

    @Override public SecurityLock lock() { return lock; }
    @Override public String label() { return biometric() ? "Coffre-fort biométrique" : "Coffre-fort"; }

    @Override
    public boolean cardPresented(ServerPlayer p) {
        for (String id : SecurityService.presentedCards(p)) if (lock.cards.contains(id)) return true;
        return false;
    }

    @Override
    public void grant(ServerPlayer p) {
        flash(1);
        if (level != null) level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8f, 0.7f);
        p.openMenu(this);
    }

    @Override
    public void deny(ServerPlayer p, String why) {
        flash(-1);
        p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true);
        if (level != null) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
    }

    private void flash(int f) {
        if (level == null) return;
        feedback = f;
        feedbackUntil = level.getGameTime() + 30;
        changed();
    }

    @Override public int hackSeconds() { return biometric() ? 75 : 50; }
    @Override public int hackLevel() { return biometric() ? 3 : 2; }

    @Override
    public void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        ContainerHelper.saveAllItems(t, items, r);
        t.put("lock", lock.save());
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(t, items, r);
        lock.load(t.getCompound("lock"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        t.putInt("fb", feedback);
        t.putLong("fbUntil", feedbackUntil);
        t.putBoolean("burnt", lock.burnt);
        if (lock.owner != null) t.putUUID("owner", lock.owner);
        return t;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider r) {
        feedback = tag.getInt("fb");
        feedbackUntil = tag.getLong("fbUntil");
        lock.burnt = tag.getBoolean("burnt");
        lock.owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider r) {
        handleUpdateTag(pkt.getTag(), r);
    }
}
