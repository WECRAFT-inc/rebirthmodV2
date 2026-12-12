package fr.wecraft.rebirth.door;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Case de porte pressurisée. La case de référence (en bas à gauche vue de face) porte tout l'état de la porte :
 * numéro, taille, orientation, ouverture, verrou, scellé, animation.
 */
public class PressureDoorBlockEntity extends BlockEntity implements fr.wecraft.rebirth.power.PowerNode {
    /** Hors tension : le moteur ne peut plus ouvrir la porte (fermer reste possible, par gravité et ressort). */
    private boolean unpowered;
    @Override public double powerDemand() { return !isController() ? 0 : (open ? progress < 1 : progress > 0) ? (isBig() ? 6000 : 1500) : 25; }
    @Override public boolean vitalPower() { return true; }
    @Override public String powerLabel() { return "Porte pressurisée"; }
    private BlockPos ctrl;
    // Référence seulement
    private String doorId = "";
    private int w = 1, h = 1;
    private Direction normal = Direction.SOUTH, right = Direction.EAST, up = Direction.UP;
    private boolean open, locked, lockdown, powered;
    private float progress, prevProgress;
    transient boolean destroying;

    public PressureDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRESSURE_DOOR.get(), pos, state);
        ctrl = pos;
    }

    /* ------------------------------------------------------------ accès */

    public boolean isController() {
        return ctrl.equals(worldPosition);
    }

    @Nullable
    public PressureDoorBlockEntity controller() {
        if (isController()) return this;
        return level != null && level.getBlockEntity(ctrl) instanceof PressureDoorBlockEntity c ? c : null;
    }

    public String doorId() { return doorId; }

    /* ---------------- Lecteurs de carte (door/reader) ---------------- */
    /** Cartes d'accès liées à cette porte (valables sur tous ses lecteurs). */
    private final java.util.Set<String> cards = new java.util.HashSet<>();
    /** Lecteurs liés : position → administré (vrai) ou délié (faux). */
    private final java.util.Map<Long, Boolean> readers = new java.util.HashMap<>();

    public boolean hasReaders() { return !readers.isEmpty(); }
    /** Un lecteur délié coupe la porte du système d'administration. */
    public boolean standalone() { return readers.containsValue(false); }
    public void addReader(BlockPos p, boolean managed) { readers.put(p.asLong(), managed); setChanged(); Doors.changed(); }
    public void removeReader(BlockPos p) { if (readers.remove(p.asLong()) != null) { setChanged(); Doors.changed(); } }
    public boolean cardOk(String id) { return id != null && !id.isEmpty() && cards.contains(id); }
    public int cardCount() { return cards.size(); }
    public boolean toggleCard(String id) { boolean now = !cards.remove(id); if (now) cards.add(id); setChanged(); return now; }

    /** Passage par un lecteur : carte reconnue, ou (lecteur administré, sans carte) puce autorisée. */
    public void useByReader(ServerPlayer p, boolean byCard, boolean ok) {
        if (!gate.isEmpty()) { useBy(p); return; }
        if (lockdown) { p.displayClientMessage(Component.translatable("door.rebirth.sealed", doorId).withStyle(ChatFormatting.RED), true); deny(); return; }
        if (locked) { p.displayClientMessage(Component.translatable("door.rebirth.locked", doorId).withStyle(ChatFormatting.GOLD), true); deny(); return; }
        if (!ok) { p.displayClientMessage(Component.literal(byCard ? "Carte non reconnue." : "Accès refusé : présentez une carte d'accès.").withStyle(ChatFormatting.RED), true); deny(); return; }
        if (level != null) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6f, 1.8f);
        Doors.logPass(p, doorId);
        setOpen(!open);
    }
    public int width() { return w; }
    public int height() { return h; }
    public Direction normal() { return normal; }
    public Direction right() { return right; }
    public Direction up() { return up; }
    public boolean isOpen() { return open; }
    public boolean isLocked() { return locked; }
    public boolean isLockedDown() { return lockdown; }
    /** Style d'habillage ; -1 = celui de la taille. */
    private int style = -1;
    public DoorStyle style() { return style < 0 ? DoorStyle.auto(w, h, doorId) : DoorStyle.byIndex(style); }
    /** Passe au style suivant (clic accroupi d'un admin). */
    public DoorStyle cycleStyle() { style = (style().ordinal() + 1) % DoorStyle.values().length; sync(); return style(); }

    public float progress(float partial) {
        return prevProgress + (progress - prevProgress) * partial;
    }

    public BlockPos part(int u, int v) {
        return worldPosition.relative(right, u).relative(up, v);
    }

    /** Volume complet de la porte (pour le rendu et les obstacles). */
    public AABB box() {
        return new AABB(worldPosition).minmax(new AABB(part(w - 1, h - 1)));
    }

    /** Durée de l'animation (ticks) : plus la porte est grande, plus elle est lente. */
    private int duration() {
        return 14 + 3 * Math.max(w, h);
    }

    /** Le son des grandes portes s'arrête quand les panneaux sont en butée. */
    private void stopBigSound() {
        if (!isBig() || !(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        var pkt = new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(ModSounds.BIG_DOOR.getId(), SoundSource.BLOCKS);
        Vec3 c = box().getCenter();
        for (net.minecraft.server.level.ServerPlayer p : sl.players()) if (p.distanceToSqr(c) < 64 * 64) p.connection.send(pkt);
    }

    public boolean isBig() {
        return w * h >= 12;
    }

    /* ------------------------------------------------------------ mise en place */

    void setupController(String id, int w, int h, Direction normal, Direction right, Direction up) {
        this.doorId = id;
        this.w = w;
        this.h = h;
        this.normal = normal;
        this.right = right;
        this.up = up;
        this.ctrl = worldPosition;
        sync();
    }

    void setController(BlockPos ctrl) {
        this.ctrl = ctrl.immutable();
        setChanged();
    }

    /* ------------------------------------------------------------ manœuvre */

    /** Clic d'un joueur sur la porte. */
    /** Porte d'un sas préfabriqué (type de porte, voir airlock.GateType) : seul le boîtier de commande la manœuvre. */
    private String gate = "";
    public String gate() { return gate; }
    public void setupGate(String type, DoorStyle st) {
        gate = type;
        style = st.ordinal();
        locked = true;
        sync();
    }

    void useBy(ServerPlayer p) {
        if (!gate.isEmpty()) {
            p.displayClientMessage(Component.literal("Porte de sas : elle se manœuvre depuis le panneau de sas.").withStyle(ChatFormatting.GOLD), true);
            deny();
            return;
        }
        if (hasReaders()) {
            p.displayClientMessage(Component.literal("Cette porte s'ouvre avec son lecteur de carte.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (lockdown) {
            p.displayClientMessage(Component.translatable("door.rebirth.sealed", doorId).withStyle(ChatFormatting.RED), true);
            deny();
            return;
        }
        if (locked) {
            p.displayClientMessage(Component.translatable("door.rebirth.locked", doorId).withStyle(ChatFormatting.GOLD), true);
            deny();
            return;
        }
        if (!Doors.canOpen(p, doorId)) {
            p.displayClientMessage(Component.translatable("door.rebirth.denied", doorId).withStyle(ChatFormatting.RED), true);
            deny();
            return;
        }
        Doors.logPass(p, doorId);
        setOpen(!open);
    }

    private void deny() {
        if (level != null) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
    }

    /** Ouvre ou ferme (refusé si scellée, sauf pour fermer). */
    public boolean setOpen(boolean want) {
        if (want == open) return true;
        if (want && lockdown) return false;
        // Les portes marchent même sans électricité (secours mécanique) : pas de refus faute de courant.
        open = want;
        Level lvl = level;
        if (lvl != null) {
            Vec3 c = box().getCenter();
            if (isBig()) lvl.playSound(null, c.x, c.y, c.z, ModSounds.BIG_DOOR.get(), SoundSource.BLOCKS, 2.5f, 1f);
            else lvl.playSound(null, c.x, c.y, c.z, want ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.7f, 0.7f);
            lvl.playSound(null, c.x, c.y, c.z, want ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.6f, 0.6f);
        }
        sync();
        Doors.changed();
        return true;
    }

    public void setLocked(boolean v) {
        locked = v;
        sync();
    }

    /** Scellé : la porte se ferme et ne s'ouvre plus. */
    public void setLockdown(boolean v) {
        lockdown = v;
        if (v) setOpen(false);
        sync();
    }

    void redstoneChanged() {
        if (level == null) return;
        boolean p = false;
        for (int u = 0; u < w && !p; u++) for (int v = 0; v < h && !p; v++) p = level.hasNeighborSignal(part(u, v));
        if (p == powered) return;
        powered = p;
        if (!lockdown && !locked) setOpen(p);
    }

    private void setPartsOpen(boolean o) {
        if (level == null) return;
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = part(u, v);
            BlockState s = level.getBlockState(q);
            if (s.is(ModBlocks.PRESSURE_DOOR.get()) && s.getValue(PressureDoorBlock.OPEN) != o) level.setBlock(q, s.setValue(PressureDoorBlock.OPEN, o), 3);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PressureDoorBlockEntity be) {
        if (!be.isController()) return;
        be.prevProgress = be.progress;
        float step = 1f / be.duration();
        if (be.open && be.progress < 1) {
            be.progress = Math.min(1, be.progress + step);
            if (be.progress >= 1) be.stopBigSound();
            // L'air passe dès que les panneaux s'écartent.
            if (be.progress >= 0.1f && !state.getValue(PressureDoorBlock.OPEN)) be.setPartsOpen(true);
        } else if (!be.open && be.progress > 0) {
            be.progress = Math.max(0, be.progress - step);
            if (be.progress == 0) be.stopBigSound();
            if (be.progress == 0) {
                // Sécurité : on ne se referme pas sur quelqu'un (sauf scellé d'urgence).
                boolean blocked = !level.getEntities((Entity) null, be.box().deflate(0.05), e -> e.isAlive() && !e.isSpectator() && !(e instanceof ItemEntity)).isEmpty();
                if (blocked && !be.lockdown) {
                    be.open = true;
                    be.sync();
                } else be.setPartsOpen(false);
            }
        }
        if (!be.open && be.progress == 0 && state.getValue(PressureDoorBlock.OPEN)) be.setPartsOpen(false);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PressureDoorBlockEntity be) {
        if (!be.isController()) return;
        be.prevProgress = be.progress;
        float step = 1f / be.duration();
        be.progress = be.open ? Math.min(1, be.progress + step) : Math.max(0, be.progress - step);
    }

    /** Une case est cassée : toute la porte disparaît et rend un seul objet. */
    void destroy(BlockPos broken) {
        if (level == null) return;
        destroying = true;
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = part(u, v);
            if (!q.equals(broken) && level.getBlockState(q).is(ModBlocks.PRESSURE_DOOR.get())) level.setBlock(q, Blocks.AIR.defaultBlockState(), 3 | Block.UPDATE_SUPPRESS_DROPS);
        }
        net.minecraft.world.item.Item item = gate.isEmpty() ? DoorSizes.item(w, h) : fr.wecraft.rebirth.airlock.AirlockGateItem.itemFor(gate);
        if (item != null) Block.popResource(level, broken, new net.minecraft.world.item.ItemStack(item));
        Doors.forget(doorId);
    }

    /* ------------------------------------------------------------ sauvegarde et synchro */

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        if (level instanceof ServerLevel && isController()) Doors.register(level, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag);
    }

    private void write(CompoundTag tag) {
        tag.put("ctrl", NbtUtils.writeBlockPos(ctrl));
        if (!isController()) return;
        tag.putString("doorId", doorId);
        tag.putInt("w", w);
        tag.putInt("h", h);
        tag.putString("normal", normal.getName());
        tag.putString("right", right.getName());
        tag.putString("up", up.getName());
        tag.putBoolean("open", open);
        tag.putBoolean("locked", locked);
        tag.putBoolean("lockdown", lockdown);
        tag.putFloat("progress", progress);
        if (style >= 0) tag.putInt("style", style);
        if (!gate.isEmpty()) tag.putString("gate", gate);
        if (!cards.isEmpty()) {
            net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
            for (String c : cards) l.add(net.minecraft.nbt.StringTag.valueOf(c));
            tag.put("cards", l);
        }
        if (!readers.isEmpty()) {
            CompoundTag r = new CompoundTag();
            for (var e : readers.entrySet()) r.putBoolean(Long.toString(e.getKey()), e.getValue());
            tag.put("readers", r);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ctrl = NbtUtils.readBlockPos(tag, "ctrl").orElse(worldPosition);
        if (!tag.contains("doorId")) return;
        doorId = tag.getString("doorId");
        w = Math.max(1, tag.getInt("w"));
        h = Math.max(1, tag.getInt("h"));
        normal = dir(tag.getString("normal"), Direction.SOUTH);
        right = dir(tag.getString("right"), Direction.EAST);
        up = dir(tag.getString("up"), Direction.UP);
        open = tag.getBoolean("open");
        locked = tag.getBoolean("locked");
        lockdown = tag.getBoolean("lockdown");
        style = tag.contains("style") ? tag.getInt("style") : -1;
        gate = tag.getString("gate");
        cards.clear();
        for (var c : tag.getList("cards", 8)) cards.add(c.getAsString());
        readers.clear();
        CompoundTag rt = tag.getCompound("readers");
        for (String k : rt.getAllKeys()) try { readers.put(Long.parseLong(k), rt.getBoolean(k)); } catch (NumberFormatException ignored) {}
        float p = tag.getFloat("progress");
        // Côté client, on garde l'animation en cours au lieu de sauter à la valeur reçue.
        if (level == null || !level.isClientSide) progress = prevProgress = p;
    }

    private static Direction dir(String s, Direction def) {
        Direction d = Direction.byName(s);
        return d == null ? def : d;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel && isController() && !doorId.isEmpty()) Doors.register(level, this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
