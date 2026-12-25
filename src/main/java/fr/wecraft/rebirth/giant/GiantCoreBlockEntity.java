package fr.wecraft.rebirth.giant;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Cœur d'une machine géante. Les sous-classes décrivent leurs ports (gaz, fluides, objets) dans le repère de la
 * machine — lx vers la droite (vue de face), ly vers le haut, lz vers l'avant (0 = façade, négatif = vers l'arrière) —
 * et leur fonctionnement. L'état « en marche » et une intensité (0..1) sont envoyés au client pour l'animation.
 */
public abstract class GiantCoreBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements PowerNode {
    protected boolean running;
    protected float intensity;
    private boolean sentRunning;
    private float sentIntensity;
    protected int ticks;
    /** Client : animation lissée et angle des parties tournantes. */
    public float animLevel, spin, prevSpin;
    public Object sound;

    protected GiantCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    /** Machines chargées, côté serveur comme côté client : les accessoires d'une salle y trouvent la leur. */
    public static final java.util.Set<GiantCoreBlockEntity> CHARGEES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    @Override public void onLoad() { super.onLoad(); CHARGEES.add(this); }
    @Override public void setRemoved() { super.setRemoved(); CHARGEES.remove(this); }

    public abstract GiantSpec spec();
    public Direction facing() { return getBlockState().getValue(GiantCoreBlock.FACING); }
    public boolean running() { return running; }
    public float intensity() { return intensity; }
    /** Mise en marche fictive côté client (captures de contrôle). */
    public void demo() { running = true; intensity = 1; }

    /** Côté monde → côté dans le repère de la machine (SOUTH = façade, EAST = droite). */
    public Direction toLocal(Direction world) {
        if (world.getAxis().isVertical()) return world;
        return Direction.from2DDataValue((world.get2DDataValue() - facing().get2DDataValue() + 4) % 4);
    }

    public boolean hasGasPort(int lx, int ly, int lz) {
        for (Direction d : Direction.values()) if (gasPort(lx, ly, lz, d) != null) return true;
        return false;
    }
    @Nullable public GasHolder gasPort(int lx, int ly, int lz, Direction localSide) { return null; }
    @Nullable public IFluidHandler fluidPort(int lx, int ly, int lz, Direction localSide) { return null; }
    @Nullable public IItemHandler itemPort(int lx, int ly, int lz, Direction localSide) { return null; }

    /** Position monde d'un point de la machine. */
    public BlockPos at(int lx, int ly, int lz) { return GiantCoreBlock.local(worldPosition, facing(), lx, ly, lz); }

    public final void tick() {
        ticks++;
        if (level == null) return;
        if (level.isClientSide) { clientTick(); return; }
        if (ticks == 20) refit((ServerLevel) level);
        serverTick((ServerLevel) level);
        if (ticks % 10 == 0 && (running != sentRunning || Math.abs(intensity - sentIntensity) > 0.05f || ticks % 200 == 0)) {
            sentRunning = running; sentIntensity = intensity;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Machine posée avant un changement de gabarit : on complète son emprise là où la place est libre. */
    private void refit(ServerLevel l) {
        GiantSpec s = spec();
        for (int x = s.minX(); x <= s.maxX(); x++) for (int y = 0; y < s.h(); y++) for (int z = 0; z < s.d(); z++) {
            BlockPos p = at(x, y, -z);
            if (p.equals(worldPosition) || l.getBlockState(p).getBlock() instanceof GiantPartBlock) continue;
            if (!l.getBlockState(p).canBeReplaced()) continue;
            l.setBlock(p, fr.wecraft.rebirth.registry.ModBlocks.GIANT_PART.get().defaultBlockState(), 3);
            if (l.getBlockEntity(p) instanceof GiantPartBlockEntity pb) pb.bind(worldPosition, x, y, -z);
        }
    }

    protected abstract void serverTick(ServerLevel level);

    protected void clientTick() {
        float target = running ? Math.max(0.15f, intensity) : 0f;
        animLevel += (target - animLevel) * 0.03f;
        prevSpin = spin;
        spin += animLevel * spinSpeed();
        GiantClientHooks.tick(this);
    }

    /** Degrés par tick à pleine intensité des parties tournantes. */
    protected float spinSpeed() { return 6f; }

    /** Son en boucle : en marche / au repos (identifiants rebirth:…), ou null. */
    @Nullable public String runSound() { return "giant.hum"; }
    @Nullable public String idleSound() { return null; }

    public InteractionResult use(Player player) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        List<Component> lines = new ArrayList<>();
        lines.add(getBlockState().getBlock().getName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        info(lines);
        PowerGrid.Served s = PowerGrid.get(level.getServer()).served(level, worldPosition);
        if ((powerDemand() > 0 || s != null) && level instanceof ServerLevel sl) lines.add(fr.wecraft.rebirth.power.Appliances.chatLine(sl, worldPosition, powerDemand()));
        for (Component c : lines) player.sendSystemMessage(c);
        return InteractionResult.CONSUME;
    }

    protected abstract void info(List<Component> lines);

    /** Machine retirée : désinscription, objets lâchés. */
    protected void removed() {
        if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).forget(sl, worldPosition);
    }

    public AABB renderBox() {
        GiantSpec s = spec();
        BlockPos a = at(s.minX(), 0, 0), b = at(s.maxX(), s.h() - 1, -(s.d() - 1));
        return new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1).inflate(1);
    }

    /* ------------------------------------------------------------ synchronisation */

    protected void saveClient(CompoundTag t) {}
    protected void loadClient(CompoundTag t) {}

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("run", running); t.putFloat("int", intensity);
        saveClient(t);
        return t;
    }

    @Override
    public void handleUpdateTag(CompoundTag t, HolderLookup.Provider r) { running = t.getBoolean("run"); intensity = t.getFloat("int"); loadClient(t); }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider r) {
        handleUpdateTag(pkt.getTag(), r);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putBoolean("run", running); }
    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); running = t.getBoolean("run"); loadClient(t); }

    @Override public String powerLabel() { return fr.wecraft.rebirth.util.Noms.de(getBlockState()); }
}
