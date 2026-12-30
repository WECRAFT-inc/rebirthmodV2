package fr.wecraft.rebirth.security;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lecteur électronique d'une porte : sa serrure, la porte liée, le voyant (accepté / refusé). */
public class SecurityReaderBlockEntity extends BlockEntity implements Lockable {
    @Nullable private BlockPos door;
    private final SecurityLock lock;
    /** Voyant : 1 accepté, -1 refusé, jusqu'à feedbackUntil (heure de jeu). */
    private int feedback;
    private long feedbackUntil;

    public SecurityReaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SECURITY_READER.get(), pos, state);
        lock = new SecurityLock(state.getBlock() instanceof SecurityReaderBlock b ? b.kind.defaultModes : SecurityLock.CODE);
        if (state.getBlock() instanceof SecurityReaderBlock b && b.kind == SecurityReaderBlock.Kind.MULTI) lock.modes = SecurityLock.CARD | SecurityLock.CODE;
    }

    /** Vrai juste après la pose, si ce lecteur a repris les réglages de sa porte. */
    public boolean reprise;

    public SecurityReaderBlock.Kind kind() {
        return getBlockState().getBlock() instanceof SecurityReaderBlock b ? b.kind : SecurityReaderBlock.Kind.KEYPAD;
    }

    @Override public SecurityLock lock() { return lock; }

    public int feedback(long now) { return now < feedbackUntil ? feedback : 0; }

    private static double dist(BlockPos p, AABB b) {
        Vec3 c = Vec3.atCenterOf(p);
        double dx = Math.max(0, Math.max(b.minX - c.x, c.x - b.maxX)), dy = Math.max(0, Math.max(b.minY - c.y, c.y - b.maxY)), dz = Math.max(0, Math.max(b.minZ - c.z, c.z - b.maxZ));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Nullable
    public PressureDoorBlockEntity bind(ServerLevel level) {
        PressureDoorBlockEntity best = null;
        double bd = 2.5;
        for (PressureDoorBlockEntity d : Doors.controllersIn(level, new AABB(worldPosition).inflate(16))) {
            double k = dist(worldPosition, d.box());
            if (k < bd) { bd = k; best = d; }
        }
        if (best != null) {
            door = best.getBlockPos();
            // un lecteur ajouté à une porte prend les réglages des lecteurs déjà en place : impossible de se créer un
            // accès en posant son propre pavé à côté d'une porte verrouillée
            boolean repris = false;
            for (SecurityReaderBlockEntity o : siblings(level, best)) if (o.lock().configured() || o.lock().owner != null) { lock.copyConfig(o.lock()); repris = true; break; }
            // la porte se souvient de son dernier lecteur : cassé puis remis (ou remplacé), il retrouve code, empreintes, propriétaire et modes
            CompoundTag m = best.serrure();
            if (!repris && m.contains("lock")) { SecurityLock vieux = new SecurityLock(lock.modes); vieux.load(m.getCompound("lock")); lock.copyConfig(vieux); repris = true; }
            if (m.contains("modes_" + kind().name())) lock.modes = m.getInt("modes_" + kind().name());
            reprise = repris;
            best.addReader(worldPosition, false);
            setChanged();
        }
        return best;
    }

    /** Les autres lecteurs électroniques liés à la même porte. */
    public java.util.List<SecurityReaderBlockEntity> siblings(ServerLevel level, PressureDoorBlockEntity d) {
        java.util.List<SecurityReaderBlockEntity> l = new java.util.ArrayList<>();
        for (long k : d.readerPositions()) {
            BlockPos q = BlockPos.of(k);
            if (q.equals(worldPosition) || !level.isLoaded(q)) continue;
            if (level.getBlockEntity(q) instanceof SecurityReaderBlockEntity r) l.add(r);
        }
        return l;
    }

    /** Recopie les réglages de ce lecteur sur tous les lecteurs de sa porte. */
    public void propagate(ServerLevel level) {
        PressureDoorBlockEntity d = door(level);
        if (d == null) return;
        for (SecurityReaderBlockEntity o : siblings(level, d)) { o.lock().copyConfig(lock); o.changed(); }
    }

    public void unbind(ServerLevel level) {
        PressureDoorBlockEntity d = door(level);
        if (d == null) return;
        if (lock.configured() || lock.owner != null) { CompoundTag m = d.serrure().copy(); m.put("lock", lock.save()); m.putInt("modes_" + kind().name(), lock.modes); d.serrure(m); }
        d.removeReader(worldPosition);
    }

    @Nullable
    public PressureDoorBlockEntity door(ServerLevel level) {
        if (door == null || !level.isLoaded(door)) return null;
        return level.getBlockEntity(door) instanceof PressureDoorBlockEntity d && d.isController() ? d : null;
    }

    @Override
    public String label() {
        String id = level instanceof ServerLevel sl && door(sl) != null ? " — porte " + door(sl).doorId() : "";
        return kind().label + id;
    }

    @Override
    public boolean cardPresented(ServerPlayer p) {
        if (!(level instanceof ServerLevel sl)) return false;
        PressureDoorBlockEntity d = door(sl);
        if (d == null) return false;
        for (String id : SecurityService.presentedCards(p)) if (d.cardOk(id)) return true;
        return false;
    }

    @Override
    public void grant(ServerPlayer p) {
        flash(1);
        if (level instanceof ServerLevel sl) {
            PressureDoorBlockEntity d = door(sl);
            if (d == null) { p.displayClientMessage(Component.literal("Lecteur lié à aucune porte.").withStyle(ChatFormatting.GOLD), true); return; }
            d.useByReader(p, true, true);
        }
    }

    @Override
    public void deny(ServerPlayer p, String why) {
        flash(-1);
        p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true);
        if (level != null) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
    }

    public void flash(int f) {
        if (level == null) return;
        feedback = f;
        feedbackUntil = level.getGameTime() + 30;
        if (f > 0) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6f, 1.8f);
        changed();
    }

    @Override public int hackSeconds() { return switch (kind()) { case KEYPAD -> 25; case BIOMETRIC -> 40; case MULTI -> 55; }; }
    @Override public int hackLevel() { return switch (kind()) { case KEYPAD -> 1; case BIOMETRIC -> 2; case MULTI -> 3; }; }

    @Override
    public void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.saveAdditional(tag, r);
        if (door != null) tag.put("door", NbtUtils.writeBlockPos(door));
        tag.put("lock", lock.save());
        tag.putInt("fb", feedback);
        tag.putLong("fbUntil", feedbackUntil);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.loadAdditional(tag, r);
        door = NbtUtils.readBlockPos(tag, "door").orElse(null);
        lock.load(tag.getCompound("lock"));
        feedback = tag.getInt("fb");
        feedbackUntil = tag.getLong("fbUntil");
    }

    /** Côté client : voyant et état seulement (jamais le code). */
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
