package fr.wecraft.rebirth.screen;

import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Un bloc d'écran. Le bloc en bas à gauche (vu de face) d'un ensemble est le « contrôleur » : il porte
 * l'identifiant connu du Meridian et la taille de l'ensemble ; les autres pointent vers lui.
 */
public class ScreenBlockEntity extends BlockEntity {
    private String id = "";
    /** Contrôleur de l'ensemble (soi-même si seul). */
    private BlockPos controller;
    private int width = 1, height = 1;
    /** Contenu imposé par un relais (JSON de réglage d'écran, "" = aucun). */
    private String override = "";
    private String relayId = "";

    public ScreenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCREEN.get(), pos, state);
        controller = pos;
    }

    public String id() {
        return id;
    }

    public void ensureId(Level level) {
        if (id.isEmpty()) {
            id = String.format(Locale.ROOT, "SCR-%04X", level.random.nextInt(0x10000));
            setChanged();
        }
    }

    public BlockPos controller() {
        return controller;
    }

    public boolean isController() {
        return controller.equals(worldPosition);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public String override() {
        return override;
    }

    public String relayId() {
        return relayId;
    }

    public ScreenBlock.Kind kind() {
        return getBlockState().getBlock() instanceof ScreenBlock b ? b.kind() : ScreenBlock.Kind.SCREEN;
    }

    public Direction facing() {
        return getBlockState().hasProperty(ScreenBlock.FACING) ? getBlockState().getValue(ScreenBlock.FACING) : Direction.NORTH;
    }

    /** Contrôleur de l'ensemble auquel ce bloc appartient (lui-même s'il est seul ou si le lien est rompu). */
    public ScreenBlockEntity controllerEntity() {
        if (level != null && !isController() && level.getBlockEntity(controller) instanceof ScreenBlockEntity c) return c;
        return this;
    }

    void setFormation(BlockPos ctrl, int w, int h) {
        if (ctrl.equals(controller) && w == width && h == height) return;
        controller = ctrl;
        width = w;
        height = h;
        changedAndSync();
    }

    /** Réglage imposé par un relais. relay = identifiant du relais (vide pour effacer). */
    public void setOverride(String json, String relay) {
        if (json.equals(override) && relay.equals(relayId)) return;
        override = json;
        relayId = relay;
        changedAndSync();
        if (level instanceof ServerLevel sl) {
            ScreenBlockEntity c = controllerEntity();
            if (c.isController()) Screens.report(sl, c);
            Screens.markDirty();
        }
    }

    /** Premier réglage de relais trouvé parmi les blocs de l'ensemble (appelé sur le contrôleur). */
    public String effectiveOverride() {
        if (!override.isEmpty() || level == null) return override;
        Direction right = facing().getCounterClockWise();
        for (int u = 0; u < width; u++)
            for (int v = 0; v < height; v++) {
                if (level.getBlockEntity(worldPosition.relative(right, u).above(v)) instanceof ScreenBlockEntity m && !m.override.isEmpty()) return m.override;
            }
        return "";
    }

    private void changedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ScreenBlockEntity be) {
        if (level.getGameTime() % 40 != (pos.asLong() & 31)) return;
        be.ensureId(level);
        if (be.isController()) Screens.report(level, be);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide && !isController() && !(level.getBlockEntity(controller) instanceof ScreenBlockEntity)) {
            // Contrôleur disparu pendant que la zone était déchargée : on refait l'ensemble.
            ScreenFormation.recompute(level, worldPosition);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeShared(tag);
    }

    private void writeShared(CompoundTag tag) {
        tag.putString("scrId", id);
        tag.put("ctrl", NbtUtils.writeBlockPos(controller));
        tag.putInt("w", width);
        tag.putInt("h", height);
        tag.putString("override", override);
        tag.putString("relay", relayId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        id = tag.getString("scrId");
        controller = NbtUtils.readBlockPos(tag, "ctrl").orElse(worldPosition);
        width = Math.max(1, tag.getInt("w"));
        height = Math.max(1, tag.getInt("h"));
        override = tag.getString("override");
        relayId = tag.getString("relay");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        writeShared(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Le rendu d'un grand écran déborde du bloc contrôleur. */
    public AABB renderBox() {
        Direction right = facing().getCounterClockWise();
        BlockPos far = worldPosition.relative(right, width - 1).above(height - 1);
        return new AABB(worldPosition).minmax(new AABB(far));
    }
}
