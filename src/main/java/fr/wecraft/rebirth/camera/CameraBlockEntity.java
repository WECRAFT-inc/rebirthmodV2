package fr.wecraft.rebirth.camera;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Caméra : identifiant, nom, orientation (cap relatif au support, inclinaison) et champ de vision. */
public class CameraBlockEntity extends BlockEntity {
    private String id = "", name = "";
    private float yaw, pitch = -15, fov = 70;

    public CameraBlockEntity(BlockPos pos, BlockState state) { super(fr.wecraft.rebirth.registry.ModBlockEntities.CAMERA.get(), pos, state); }

    public String id() { return id; }
    public String name() { return name.isEmpty() ? id : name; }
    public float yaw() { return yaw; }
    public float pitch() { return pitch; }
    public float fov() { return fov; }

    void serverTick() {
        if (level == null) return;
        if (id.isEmpty()) { id = String.format(Locale.ROOT, "CAM-%04X", level.random.nextInt(0x10000)); setChanged(); }
        Cameras.register(this);
    }

    public void setName(String n) { name = n == null ? "" : n.length() > 40 ? n.substring(0, 40) : n; setChanged(); }

    /** Décalages (degrés) : cap limité à ±80° autour de l'axe du support, inclinaison de -70° à +30°, champ de 25° à 100°. */
    public void move(float dYaw, float dPitch, float dFov) { set(yaw + dYaw, pitch + dPitch, fov + dFov); }

    public void set(float y, float p, float f) {
        yaw = Math.max(-80, Math.min(80, y));
        pitch = Math.max(-70, Math.min(30, p));
        fov = Math.max(25, Math.min(100, f));
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Direction de base (vers où regarde la caméra) selon le support. */
    public Direction mount() { return getBlockState().hasProperty(CameraBlock.FACING) ? getBlockState().getValue(CameraBlock.FACING) : Direction.NORTH; }

    /** Cap absolu (degrés Minecraft : 0 = sud) et inclinaison absolue (négatif = vers le bas). */
    public float absYaw() {
        Direction m = mount();
        float base = m.getAxis().isHorizontal() ? m.toYRot() : 0;
        return base + yaw;
    }

    public float absPitch() {
        Direction m = mount();
        if (m == Direction.DOWN) return Math.max(-90, -60 + pitch);  // au plafond : regarde vers le bas
        if (m == Direction.UP) return Math.min(90, 30 + pitch);
        return pitch;
    }

    public Vec3 eye() {
        Direction m = mount();
        return Vec3.atCenterOf(worldPosition).add(m.getStepX() * 0.3, m.getStepY() * 0.3, m.getStepZ() * 0.3);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.putString("id", id); t.putString("name", name); t.putFloat("yaw", yaw); t.putFloat("pitch", pitch); t.putFloat("fov", fov);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        id = t.getString("id"); name = t.getString("name"); yaw = t.getFloat("yaw"); pitch = t.contains("pitch") ? t.getFloat("pitch") : -15; fov = t.contains("fov") ? t.getFloat("fov") : 70;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
