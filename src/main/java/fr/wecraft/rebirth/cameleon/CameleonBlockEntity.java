package fr.wecraft.rebirth.cameleon;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

public class CameleonBlockEntity extends BlockEntity {
    public static final ModelProperty<BlockState> MATIERE = new ModelProperty<>();
    @Nullable private BlockState matiere;
    public CameleonBlockEntity(BlockPos p, BlockState s) { super(ModBlockEntities.CAMELEON.get(), p, s); }
    @Nullable public BlockState matiere() { return matiere; }
    public void montrer(@Nullable BlockState m) { matiere = m; setChanged(); if (level != null) { level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); level.getLightEngine().checkBlock(worldPosition); } }
    @Override public ModelData getModelData() { return matiere == null ? ModelData.EMPTY : ModelData.builder().with(MATIERE, matiere).build(); }
    private void redessiner() { if (level != null && level.isClientSide) { requestModelDataUpdate(); level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8); level.getLightEngine().checkBlock(worldPosition); } }
    @Override public void onDataPacket(Connection c, ClientboundBlockEntityDataPacket k, HolderLookup.Provider r) { super.onDataPacket(c, k, r); redessiner(); }
    @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider r) { super.handleUpdateTag(t, r); redessiner(); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (matiere != null) t.put("matiere", NbtUtils.writeBlockState(matiere)); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); BlockState m = t.contains("matiere") ? NbtUtils.readBlockState(r.lookupOrThrow(Registries.BLOCK), t.getCompound("matiere")) : null; matiere = m == null || m.isAir() ? null : m; }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
