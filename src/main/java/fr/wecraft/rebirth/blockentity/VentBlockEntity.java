package fr.wecraft.rebirth.blockentity;

import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.atmosphere.Gas;
import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.block.VentBlock;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ancre d'un compartiment : s'enregistre auprès du gestionnaire dès qu'elle est chargée.
 * Sa face arrière se raccorde aux tuyaux de gaz. Trois réglages (accroupi + clic droit) :
 * <ul>
 *   <li>LIBRE : le réseau échange avec la pièce dans les deux sens (ou avec l'espace si la pièce est percée) ;</li>
 *   <li>SOUFFLAGE : distribution centralisée. Le gaz du réseau n'entre que vers la pièce, et seulement jusqu'à
 *       101,3 kPa et 21,2 kPa d'O₂ (détendeur). Le clapet se ferme si la pièce est percée ;</li>
 *   <li>REPRISE : l'air de la pièce n'en sort que vers le réseau (vers le filtreur central), jamais l'inverse.
 *       Fermée si la pièce est percée.</li>
 * </ul>
 */
public class VentBlockEntity extends BlockEntity implements GasNode {
    public enum Mode { FREE, SUPPLY, EXTRACT }

    public static final double TARGET_KPA = 101.3, TARGET_O2_KPA = 21.2, BUFFER_M3 = 1.0;
    private boolean registered;
    private Mode mode = Mode.FREE;
    /** Tampon du clapet (soufflage / reprise) : il s'équilibre avec le réseau, la bouche le vide ou le remplit. */
    private final Holders.Buffer buffer = new Holders.Buffer(BUFFER_M3, this::setChanged);

    public Mode mode() { return mode; }

    /** Fermée à la main (console). */
    private boolean closed;
    /** Verrouillage automatique : pièce percée ou pression qui chute vite. */
    private boolean locked;
    private int lockTimer;
    private double lastKPa = -1;
    static final double DROP_KPA_PER_S = 1.5;

    /** Bouche pilotée par un panneau de sas : elle vide la chambre volontairement, la chute de pression ne la verrouille pas. */
    private boolean airlock;
    public void markAirlock() { if (!airlock) { airlock = true; setChanged(); } }

    public boolean isManuallyClosed() { return closed; }
    public boolean isLocked() { return locked; }
    /** La grille laisse-t-elle passer l'air ? */
    public boolean isOpen() { return !closed && !locked; }

    public void setClosed(boolean c) {
        if (closed == c) return;
        closed = c; setChanged(); syncState();
    }

    private void syncState() {
        if (level == null || level.isClientSide) return;
        BlockState s = getBlockState();
        if (!s.hasProperty(VentBlock.CLOSED)) return;
        boolean want = !isOpen();
        if (s.getValue(VentBlock.CLOSED) != want) level.setBlock(worldPosition, s.setValue(VentBlock.CLOSED, want), 3);
        if (level instanceof ServerLevel server) GasNetworks.get(server).markDirty();
    }

    /** Une fois par seconde : verrouille la grille d'une pièce percée ou qui se vide, la rouvre quand c'est fini. */
    private void watch(ServerLevel server) {
        CompartmentManager m = CompartmentManager.get(server);
        Compartment c = m.byVent(worldPosition);
        if (c == null) return;
        double kPa = c.pressureKPa();
        boolean breached = c.status() == Compartment.Status.BREACHED;
        boolean dropping = !airlock && lastKPa >= 0 && c.status() == Compartment.Status.SEALED && lastKPa - kPa > DROP_KPA_PER_S;
        lastKPa = kPa;
        if (breached || dropping) lockTimer = 10;
        else if (lockTimer > 0) lockTimer--;
        boolean want = lockTimer > 0;
        if (want != locked) {
            locked = want; setChanged(); syncState();
            if (want) server.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.7F);
        }
    }

    public void setMode(Mode m) {
        if (mode == m) return;
        mode = m;
        setChanged();
        if (level instanceof ServerLevel server) GasNetworks.get(server).markDirty();
    }

    public Mode cycleMode() {
        mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        setChanged();
        if (level instanceof ServerLevel server) GasNetworks.get(server).markDirty();
        return mode;
    }

    /** Clapet : une fois par tick, passe le gaz entre le tampon et la pièce dans le sens autorisé. */
    private void valve(ServerLevel server) {
        if (mode == Mode.FREE) return;
        CompartmentManager m = CompartmentManager.get(server);
        Compartment c = m.byVent(worldPosition);
        if (c == null || c.status() != Compartment.Status.SEALED) return; // pièce percée : clapet fermé
        GasHolder room = Holders.compartment(c, m);
        double vR = room.volume(), vB = buffer.volume();
        double nR = room.gas().total(), nB = buffer.gas().total();
        double rate = fr.wecraft.rebirth.RebirthConfig.PIPE_MAX_MOL_PER_SECOND.get() / 20.0;
        if (mode == Mode.SUPPLY) {
            // Passage naturel (le réseau est à plus haute pression), plafonné par le détendeur.
            double free = Math.max(0, (nB * vR - nR * vB) / (vR + vB));
            double capTotal = Math.max(0, Gas.moles(TARGET_KPA, vR) - nR);
            double xO2 = nB > 1e-9 ? buffer.gas().get(Substance.O2) / nB : 0;
            double capO2 = xO2 > 1e-6 ? Math.max(0, (Gas.moles(TARGET_O2_KPA, vR) - room.gas().get(Substance.O2)) / xO2) : Double.MAX_VALUE;
            double n = Math.min(Math.min(rate, free), Math.min(capTotal, capO2));
            if (n > 1e-9) { room.gas().addAll(buffer.gas().takeMoles(n)); room.changed(); setChanged(); }
        } else {
            double free = Math.max(0, (nR * vB - nB * vR) / (vR + vB));
            double n = Math.min(rate, free);
            if (n > 1e-9) { buffer.gas().addAll(room.gas().takeMoles(n)); room.changed(); setChanged(); }
        }
    }

    public VentBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VENT.get(), pos, state);
    }

    public boolean isGrille() { return getBlockState().is(fr.wecraft.rebirth.registry.ModBlocks.TRANSFER_GRILLE.get()); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VentBlockEntity be) {
        if (!(level instanceof ServerLevel server)) return;
        if (!be.registered) {
            CompartmentManager m = CompartmentManager.get(server);
            if (m.byVent(pos) == null) m.registerVent(pos);
            be.registered = true;
        }
        if (server.getGameTime() % 20 == Math.floorMod(pos.asLong(), 20)) be.watch(server);
        if (!be.isOpen()) return;
        if (be.isGrille()) be.transfer(server); else be.valve(server);
    }

    /** Clapet anti-retour fermé : écart de pression trop fort (une des pièces est percée). */
    public boolean damperClosed;

    /**
     * Grille de transfert : l'air passe à travers la paroi entre la pièce devant (dont la grille est la « bouche ») et la
     * pièce derrière, jusqu'à égaliser les pressions. Le clapet se ferme si un côté est percé ou si l'écart dépasse 40 kPa.
     */
    private void transfer(ServerLevel server) {
        CompartmentManager m = CompartmentManager.get(server);
        Compartment a = m.byVent(worldPosition), b = m.at(worldPosition.relative(front().getOpposite()));
        if (a == null || b == null || a == b) { damperClosed = false; return; }
        boolean shut = a.status() != Compartment.Status.SEALED || b.status() != Compartment.Status.SEALED
                || Math.abs(a.pressureKPa() - b.pressureKPa()) > 40;
        if (shut != damperClosed) { damperClosed = shut; setChanged(); }
        if (shut) return;
        GasHolder ha = Holders.compartment(a, m), hb = Holders.compartment(b, m);
        double va = ha.volume(), vb = hb.volume(), na = ha.gas().total(), nb = hb.gas().total();
        double free = (na * vb - nb * va) / (va + vb);      // moles à déplacer de a vers b pour égaliser
        double n = free * 0.04;                               // ≈ 1 s de demi-vie par grille (0,2 m² utiles)
        double cap = 4.0;
        n = Math.max(-cap, Math.min(cap, n));
        if (Math.abs(n) < 1e-6) return;
        if (n > 0) { hb.gas().addAll(ha.gas().takeMoles(n)); } else { ha.gas().addAll(hb.gas().takeMoles(-n)); }
        ha.changed(); hb.changed();
    }

    private Direction front() {
        BlockState s = getBlockState();
        return s.hasProperty(VentBlock.FACING) ? s.getValue(VentBlock.FACING) : Direction.NORTH;
    }

    @Override
    public boolean connectsGas(Direction side) {
        return !isGrille() && side == front().getOpposite();
    }

    @Nullable
    @Override
    public GasHolder gasHolder(Direction side) {
        if (!(level instanceof ServerLevel server) || side != front().getOpposite() || isGrille() || !isOpen()) return null;
        if (mode != Mode.FREE) return buffer;
        CompartmentManager m = CompartmentManager.get(server);
        Compartment c = m.byVent(worldPosition);
        if (c == null) return null;
        return switch (c.status()) {
            case SEALED -> Holders.compartment(c, m);
            case BREACHED -> Holders.outside(server);
            case UNSCANNED -> null;
        };
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putString("mode", mode.name());
        tag.putBoolean("closed", closed);
        tag.putBoolean("locked", locked);
        tag.putBoolean("airlock", airlock);
        tag.put("buffer", buffer.gas().save());
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        closed = tag.getBoolean("closed");
        locked = tag.getBoolean("locked");
        airlock = tag.getBoolean("airlock");
        try { mode = Mode.valueOf(tag.getString("mode")); } catch (IllegalArgumentException e) { mode = Mode.FREE; }
        if (tag.contains("buffer")) { buffer.gas().takeFraction(1.0); buffer.gas().addAll(fr.wecraft.rebirth.chem.GasMix.load(tag.getCompound("buffer"))); }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) GasNetworks.get(server).register(worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        registered = false;
        if (level instanceof ServerLevel server) GasNetworks.get(server).unregister(worldPosition);
    }
}
