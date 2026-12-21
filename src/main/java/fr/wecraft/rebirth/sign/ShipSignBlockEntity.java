package fr.wecraft.rebirth.sign;

import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Panneau de bord ou plaque mémorielle : son contenu et celui qui l'a posé. */
public class ShipSignBlockEntity extends BlockEntity {
    private SignData data;
    @Nullable private UUID owner;

    public ShipSignBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHIP_SIGN.get(), pos, state);
        data = SignData.of(state.getBlock() instanceof ShipSignBlock b ? b.kind : SignData.Kind.DIRECTION);
    }

    public SignData data() { return data; }
    @Nullable public UUID owner() { return owner; }
    public void setOwner(UUID u) { owner = u; setChanged(); }

    public void set(SignData d) {
        data = d;
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.put("sign", data.save());
        if (owner != null) t.putUUID("owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        if (t.contains("sign")) data = SignData.load(t.getCompound("sign"));
        owner = t.hasUUID("owner") ? t.getUUID("owner") : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = super.getUpdateTag(r);
        t.put("sign", data.save());
        return t;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
