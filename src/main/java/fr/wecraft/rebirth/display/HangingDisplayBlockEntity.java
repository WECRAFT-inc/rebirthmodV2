package fr.wecraft.rebirth.display;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class HangingDisplayBlockEntity extends BlockEntity {
    private String design = HangingDesigns.first();

    public HangingDisplayBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.HANGING_DISPLAY.get(), pos, state); }

    public String design() { return design; }

    public void setDesign(String d) {
        if (HangingDesigns.get(d) == null) return;
        design = d;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) { super.saveAdditional(tag, reg); tag.putString("design", design); }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        if (HangingDesigns.get(tag.getString("design")) != null) design = tag.getString("design");
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput in) {
        super.applyImplicitComponents(in);
        String d = in.get(ModDataComponents.DISPLAY.get());
        if (d != null && HangingDesigns.get(d) != null) design = d;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder b) {
        super.collectImplicitComponents(b);
        b.set(ModDataComponents.DISPLAY.get(), design);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg) { return saveWithoutMetadata(reg); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
