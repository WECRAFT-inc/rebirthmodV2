package fr.wecraft.rebirth.window;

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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Case de fenêtre ; la case de référence (coin bas-gauche) porte la taille, le style et le rideau. */
public class WindowBlockEntity extends BlockEntity {
    @Nullable private BlockPos ctrl;
    private int w = 1, h = 1, finish = 0;
    /** Modèle (catalogue), vide pour les anciennes fenêtres. */
    private String kind = "";
    /** Teinte de la vitre (couleur RVB d'un colorant), -1 = verre clair. */
    private int tint = -1;
    private Direction normal = Direction.SOUTH, right = Direction.EAST, up = Direction.UP;
    /** Rideau : true = levé (on voit dehors). */
    private boolean open = true, powered;
    private float progress = 1, prevProgress = 1;
    boolean destroying;

    public WindowBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.WINDOW.get(), pos, state); }

    public boolean isController() { return ctrl != null && ctrl.equals(worldPosition); }
    public int width() { return w; }
    public int height() { return h; }
    public Direction normal() { return normal; }
    public Direction right() { return right; }
    public Direction up() { return up; }
    public boolean isOpen() { return open; }
    public WindowKind kind() {
        WindowKind k = WindowKind.byId(kind);
        return k != null ? k : WindowKind.closest(w, h);
    }
    public WindowKind.Finish finish() { return WindowKind.Finish.values()[Math.floorMod(finish, WindowKind.Finish.values().length)]; }
    public int tint() { return tint; }

    public void setTint(int rgb) { tint = rgb; sync(); }
    public float progress(float partial) { return prevProgress + (progress - prevProgress) * partial; }

    @Nullable
    public WindowBlockEntity controller() {
        if (ctrl == null || level == null) return null;
        if (ctrl.equals(worldPosition)) return this;
        return level.getBlockEntity(ctrl) instanceof WindowBlockEntity c ? c : null;
    }

    void setup(WindowKind k, Direction normal, Direction right, Direction up) {
        this.w = k.w; this.h = k.h; this.kind = k.id; this.normal = normal; this.right = right; this.up = up; this.ctrl = worldPosition;
        sync();
    }

    void setController(BlockPos c) { ctrl = c.immutable(); setChanged(); }

    public BlockPos part(int u, int v) { return worldPosition.relative(right, u).relative(up, v); }

    public AABB box() { return new AABB(worldPosition).minmax(new AABB(part(w - 1, h - 1))); }

    public void toggle() { setOpen(!open); }

    public void setOpen(boolean o) {
        if (o == open) return;
        open = o;
        if (level != null) {
            var c = box().getCenter();
            level.playSound(null, c.x, c.y, c.z, o ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.6f, o ? 1.4f : 1.1f);
        }
        sync();
    }

    void redstone(boolean on) {
        if (on == powered) return;
        powered = on;
        if (on) toggle();
    }

    public String cycleStyle(int dir) {
        finish = Math.floorMod(finish + dir, WindowKind.Finish.values().length);
        sync();
        return kind().label + " · " + finish().label;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, WindowBlockEntity be) {
        if (!be.isController()) return;
        be.prevProgress = be.progress;
        float step = 1f / (10 + 2 * be.h);
        be.progress = be.open ? Math.min(1, be.progress + step) : Math.max(0, be.progress - step);
    }

    void destroy(BlockPos broken) {
        if (level == null) return;
        destroying = true;
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = part(u, v);
            if (!q.equals(broken) && level.getBlockState(q).getBlock() instanceof WindowBlock) level.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
        }
        var it = WindowItem.item(kind());
        if (it != null && !(level.getNearestPlayer(broken.getX(), broken.getY(), broken.getZ(), 8, false) instanceof net.minecraft.world.entity.player.Player p && p.isCreative()))
            net.minecraft.world.level.block.Block.popResource(level, broken, new ItemStack(it));
    }

    void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (ctrl != null) t.put("ctrl", NbtUtils.writeBlockPos(ctrl));
        t.putInt("w", w); t.putInt("h", h); t.putString("kind", kind); t.putInt("finish", finish); t.putInt("tint", tint);
        t.putString("normal", normal.getName()); t.putString("right", right.getName()); t.putString("up", up.getName());
        t.putBoolean("open", open); t.putBoolean("powered", powered);
        t.putFloat("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        ctrl = NbtUtils.readBlockPos(t, "ctrl").orElse(null);
        w = Math.max(1, t.getInt("w")); h = Math.max(1, t.getInt("h"));
        kind = t.getString("kind"); finish = t.getInt("finish"); tint = t.contains("tint") ? t.getInt("tint") : -1;
        Direction n = Direction.byName(t.getString("normal")), rr = Direction.byName(t.getString("right")), u = Direction.byName(t.getString("up"));
        if (n != null) normal = n;
        if (rr != null) right = rr;
        if (u != null) up = u;
        open = !t.contains("open") || t.getBoolean("open");
        powered = t.getBoolean("powered");
        if (level == null || !level.isClientSide) progress = prevProgress = t.contains("progress") ? t.getFloat("progress") : 1f;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
