package fr.wecraft.rebirth.local;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.power.ToolLinkable;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Panneau de sas : gère deux portes (intérieure puis extérieure, dans l'ordre où on les relie) et les bouches de la
 * chambre. Un cycle ferme la porte ouverte, pompe (extraction ou remplissage) jusqu'à la pression voulue, puis ouvre
 * l'autre porte. Jamais les deux portes ouvertes en même temps. Verrouillable comme une porte, ou réservé aux
 * personnes autorisées sur la porte intérieure (réglage du site).
 */
public class AirlockPanelBlockEntity extends BlockEntity implements ToolLinkable, PowerNode {
    public enum Phase { IDLE, TO_OUTSIDE, TO_INSIDE }
    public static final double LOW_KPA = 3, HIGH_KPA = 95;
    private final List<BlockPos> doors = new ArrayList<>(), vents = new ArrayList<>();
    Phase phase = Phase.IDLE;
    /** Côté actuellement « ouvert » au sens du sas : true = côté extérieur. */
    boolean outside;
    boolean locked, restricted;
    String id = "";
    int timer;

    public AirlockPanelBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.AIRLOCK_PANEL.get(), pos, state); }

    public String airlockId() {
        if (id.isEmpty() && level != null) id = "SAS-" + Integer.toHexString((level.dimension().location() + "|" + worldPosition.asLong()).hashCode() & 0xFFFFF).toUpperCase();
        return id;
    }

    /* ------------------------------------------------------------ trousse à outils */

    @Override
    public String toolLink(ServerLevel level, BlockPos target) {
        if (target.distSqr(worldPosition) > 24 * 24) return "Trop loin (24 blocs maximum).";
        if (level.getBlockEntity(target) instanceof PressureDoorBlockEntity d) {
            BlockPos c = d.controller() == null ? target : d.controller().getBlockPos();
            if (doors.remove(c)) { setChanged(); return "Porte retirée du sas."; }
            if (doors.size() >= 2) return "Le sas a déjà ses deux portes (cliquez l'une pour la retirer).";
            doors.add(c.immutable()); setChanged();
            return doors.size() == 1 ? "Porte intérieure reliée. Reliez maintenant la porte extérieure." : "Porte extérieure reliée.";
        }
        if (level.getBlockEntity(target) instanceof VentBlockEntity vb) {
            vb.markAirlock();
            if (vents.remove(target)) { setChanged(); return "Bouche retirée du sas."; }
            vents.add(target.immutable()); setChanged();
            return "Bouche reliée au sas (" + vents.size() + ").";
        }
        return null;
    }

    @Override public List<BlockPos> toolLinks() { List<BlockPos> l = new ArrayList<>(doors); l.addAll(vents); return l; }
    @Override public String toolHint() { return "Sas : cliquez la porte intérieure, puis l'extérieure, puis les bouches de la chambre."; }

    /* ------------------------------------------------------------ alimentation */

    @Override public double powerDemand() { return phase == Phase.IDLE ? 40 : 1500; }
    @Override public boolean vitalPower() { return true; }
    @Override public String powerLabel() { return "Panneau de sas " + airlockId(); }

    /* ------------------------------------------------------------ fonctionnement */

    @Nullable PressureDoorBlockEntity door(ServerLevel l, int i) {
        if (doors.size() <= i) return null;
        return l.getBlockEntity(doors.get(i)) instanceof PressureDoorBlockEntity d ? d : null;
    }

    @Nullable Compartment chamber(ServerLevel l) {
        CompartmentManager m = CompartmentManager.get(l);
        for (BlockPos v : vents) { Compartment c = m.byVent(v); if (c != null) return c; }
        return m.at(worldPosition.relative(getBlockState().getValue(AirlockPanelBlock.FACING)));
    }

    public double pressure(ServerLevel l) { Compartment c = chamber(l); return c == null ? -1 : c.pressureKPa(); }

    /** Sas préfabriqué qui contient ce panneau (il fait alors le cycle lui-même). */
    @Nullable public fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity core(ServerLevel l) {
        return fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity.find(l, worldPosition);
    }

    /** État recopié depuis un sas préfabriqué (pour la console). */
    private int coreGates = -1;
    public void mirror(int phaseOrdinal, boolean out, int gates) {
        Phase ph = Phase.values()[Math.max(0, Math.min(2, phaseOrdinal))];
        if (ph != phase || out != outside || gates != coreGates) { phase = ph; outside = out; coreGates = gates; setChanged(); }
    }

    /** Demande de cycle depuis le panneau ou le site. */
    public String cycle(ServerLevel l, @Nullable ServerPlayer p, @Nullable Boolean toOutside) {
        var core = core(l);
        if (core != null) {
            if (p != null && !p.isCreative() && locked) return "Sas verrouillé.";
            return core.cycle(l, toOutside);
        }
        if (doors.size() < 2) return "Sas incomplet : reliez deux portes avec la trousse à outils.";
        if (p != null && !p.isCreative()) {
            if (locked) return "Sas verrouillé.";
            if (restricted) { PressureDoorBlockEntity in = door(l, 0); if (in != null && !fr.wecraft.rebirth.door.Doors.canOpen(p, in.doorId())) return "Accès refusé : autorisation requise."; }
        }
        if (!PowerGrid.get(l.getServer()).powered(l, worldPosition)) return "Panneau hors tension.";
        boolean dest = toOutside != null ? toOutside : !outside;
        phase = dest ? Phase.TO_OUTSIDE : Phase.TO_INSIDE; timer = 0;
        setChanged();
        l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AirlockPanelBlockEntity be) {
        if (!(level instanceof ServerLevel l) || l.getGameTime() % 5 != 0) return;
        Airlocks.LOADED.add(be);
        if (be.core(l) != null) return; // le sas préfabriqué fait le cycle
        if (be.phase == Phase.IDLE) return;
        be.timer += 5;
        PressureDoorBlockEntity in = be.door(l, 0), out = be.door(l, 1);
        boolean powered = PowerGrid.get(l.getServer()).fraction(l, pos) > 0.2;
        boolean toOut = be.phase == Phase.TO_OUTSIDE;
        PressureDoorBlockEntity closeIt = toOut ? in : out, openIt = toOut ? out : in;
        if (closeIt != null && closeIt.isOpen()) { closeIt.setOpen(false); return; }
        if (closeIt != null && closeIt.progress(1f) > 0.02f) return;   // attend la fermeture
        if (openIt != null && openIt.isOpen() && be.timer < 10) openIt.setOpen(false);
        double p = be.pressure(l);
        boolean done = toOut ? (p < 0 || p <= LOW_KPA || outsidePressure(l, be) > HIGH_KPA) : (p >= HIGH_KPA);
        if (!done && powered) {
            be.setVents(l, toOut ? VentBlockEntity.Mode.EXTRACT : VentBlockEntity.Mode.SUPPLY);
            if (be.timer % 40 == 0) l.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.5f, toOut ? 0.6f : 1.1f);
            if (be.timer < 20 * 120) return;   // délai de sécurité : 2 min
        }
        be.setVents(l, VentBlockEntity.Mode.FREE);
        if (!done) { be.phase = Phase.IDLE; be.setChanged(); return; }
        if (openIt != null) openIt.setOpen(true);
        if (toOut) { Compartment ch = be.chamber(l); if (ch != null && !ch.positions().isEmpty()) fr.wecraft.rebirth.coroner.Coroner.eject(l, boundsOf(ch), be.airlockId()); }
        be.outside = toOut;
        be.phase = Phase.IDLE;
        be.setChanged();
        l.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.4f);
    }

    private static net.minecraft.world.phys.AABB boundsOf(Compartment c) {
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (long l : c.positions()) { int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l); x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z); x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z); }
        return new net.minecraft.world.phys.AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1).inflate(0.5);
    }

    /** Si l'extérieur est pressurisé (sas entre deux pièces), inutile de vider. */
    private static double outsidePressure(ServerLevel l, AirlockPanelBlockEntity be) { return -1; }

    void setVents(ServerLevel l, VentBlockEntity.Mode m) {
        for (BlockPos v : vents) if (l.getBlockEntity(v) instanceof VentBlockEntity vb) { vb.markAirlock(); if (vb.mode() != m) vb.setMode(m); }
    }

    public Component status(ServerLevel l) {
        var core = core(l);
        if (core != null) return core.status(l);
        double p = pressure(l);
        String ph = switch (phase) { case IDLE -> outside ? "côté extérieur" : "côté intérieur"; case TO_OUTSIDE -> "dépressurisation…"; case TO_INSIDE -> "pressurisation…"; };
        return Component.literal("[" + airlockId() + "] " + ph + (p >= 0 ? String.format(" · %.0f kPa", p) : "") + (locked ? " · VERROUILLÉ" : restricted ? " · accès restreint" : ""))
                .withStyle(phase == Phase.IDLE ? ChatFormatting.AQUA : ChatFormatting.GOLD);
    }

    public int doorCount() { return coreGates >= 0 ? coreGates : doors.size(); }
    public int ventCount() { return vents.size(); }
    public Phase phase() { return phase; }
    public boolean outside() { return outside; }
    public boolean locked() { return locked; }
    public boolean restricted() { return restricted; }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        ListTag d = new ListTag(); for (BlockPos p : doors) d.add(LongTag.valueOf(p.asLong())); t.put("doors", d);
        ListTag v = new ListTag(); for (BlockPos p : vents) v.add(LongTag.valueOf(p.asLong())); t.put("vents", v);
        t.putString("phase", phase.name()); t.putBoolean("out", outside); t.putBoolean("locked", locked); t.putBoolean("restricted", restricted); t.putString("id", id);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        doors.clear(); vents.clear();
        for (Tag x : t.getList("doors", Tag.TAG_LONG)) doors.add(BlockPos.of(((LongTag) x).getAsLong()));
        for (Tag x : t.getList("vents", Tag.TAG_LONG)) vents.add(BlockPos.of(((LongTag) x).getAsLong()));
        try { phase = Phase.valueOf(t.getString("phase")); } catch (IllegalArgumentException e) { phase = Phase.IDLE; }
        outside = t.getBoolean("out"); locked = t.getBoolean("locked"); restricted = t.getBoolean("restricted"); id = t.getString("id");
    }

    @Override public void setRemoved() { Airlocks.LOADED.remove(this); super.setRemoved(); }
}
