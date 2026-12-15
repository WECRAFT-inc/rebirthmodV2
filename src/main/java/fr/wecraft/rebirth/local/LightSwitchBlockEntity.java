package fr.wecraft.rebirth.local;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.chip.ShipLightBlock;
import fr.wecraft.rebirth.chip.ShipLights;
import fr.wecraft.rebirth.power.ToolLinkable;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Interrupteur : allume ou éteint les éclairages de bord qui lui sont reliés, ouvre ou ferme les rideaux extérieurs reliés
 * (tout leur tablier). Liaisons à la trousse : clic sur l'interrupteur, puis sur chaque lumière ou rideau (re-clic = retirer).
 */
public class LightSwitchBlockEntity extends BlockEntity implements ToolLinkable {
    static final int MAX_LINKS = 48, RANGE = 32;
    private final List<BlockPos> links = new ArrayList<>();

    public LightSwitchBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.LIGHT_SWITCH.get(), pos, state); }

    @Override
    public String toolLink(ServerLevel level, BlockPos target) {
        if (target.equals(worldPosition)) return null;
        BlockState s = level.getBlockState(target);
        if (s.getBlock() instanceof fr.wecraft.rebirth.window.WindowBlock && level.getBlockEntity(target) instanceof fr.wecraft.rebirth.window.WindowBlockEntity wb && wb.controller() != null)
            target = wb.controller().getBlockPos();
        boolean light = s.getBlock() instanceof ShipLightBlock, shutter = s.getBlock() instanceof ExteriorShutterBlock || s.getBlock() instanceof fr.wecraft.rebirth.window.WindowBlock;
        if (!light && !shutter) return "Un interrupteur se relie à un éclairage de bord, à un rideau extérieur ou à une fenêtre.";
        if (target.distSqr(worldPosition) > RANGE * RANGE) return "Trop loin (" + RANGE + " blocs maximum).";
        if (links.remove(target)) { setChanged(); return (light ? "Éclairage" : "Rideau") + " retiré de l'interrupteur (" + links.size() + ")."; }
        if (links.size() >= MAX_LINKS) return "Interrupteur complet (" + MAX_LINKS + " liaisons).";
        links.add(target.immutable()); setChanged();
        return (light ? "Éclairage relié" : "Rideau relié (tout son tablier suivra)") + " · " + links.size() + " liaison(s).";
    }

    @Override public List<BlockPos> toolLinks() { return links; }
    @Override public String toolHint() { return "Interrupteur sélectionné : cliquez les éclairages et les rideaux extérieurs à commander (re-clic = retirer)."; }

    /** Bascule : lumières (toutes éteintes si l'une est allumée, sinon toutes allumées), rideaux (idem, ouverts/fermés). */
    public String toggle(ServerLevel level) {
        links.removeIf(p -> level.isLoaded(p) && !(level.getBlockState(p).getBlock() instanceof ShipLightBlock || level.getBlockState(p).getBlock() instanceof ExteriorShutterBlock
                || level.getBlockState(p).getBlock() instanceof fr.wecraft.rebirth.window.WindowBlock));
        List<BlockPos> lights = new ArrayList<>(), shutters = new ArrayList<>();
        for (BlockPos p : links) {
            if (!level.isLoaded(p)) continue;
            if (level.getBlockState(p).getBlock() instanceof ShipLightBlock) lights.add(p); else shutters.add(p);
        }
        if (lights.isEmpty() && shutters.isEmpty()) return "Aucun éclairage ni rideau relié : liez-les à la trousse à outils.";
        StringBuilder sb = new StringBuilder();
        if (!lights.isEmpty()) {
            boolean anyOn = lights.stream().anyMatch(p -> !ShipLights.isOff(level, p));
            for (BlockPos p : lights) ShipLights.setOff(level, p, anyOn);
            sb.append(anyOn ? "Lumières éteintes" : "Lumières allumées").append(" (").append(lights.size()).append(")");
        }
        if (!shutters.isEmpty()) {
            boolean anyClosed = shutters.stream().anyMatch(p -> level.getBlockEntity(p) instanceof fr.wecraft.rebirth.window.WindowBlockEntity wb ? !wb.isOpen()
                    : level.getBlockState(p).hasProperty(ExteriorShutterBlock.OPEN) && !level.getBlockState(p).getValue(ExteriorShutterBlock.OPEN));
            for (BlockPos p : shutters) {
                if (level.getBlockEntity(p) instanceof fr.wecraft.rebirth.window.WindowBlockEntity wb) wb.setOpen(anyClosed);
                else ExteriorShutterBlock.setOpen(level, p, anyClosed);
            }
            if (sb.length() > 0) sb.append(" · ");
            sb.append(anyClosed ? "rideaux ouverts" : "rideaux fermés");
        }
        setChanged();
        return sb.toString();
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        ListTag l = new ListTag(); for (BlockPos p : links) l.add(LongTag.valueOf(p.asLong())); t.put("links", l);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        links.clear();
        for (Tag x : t.getList("links", Tag.TAG_LONG)) links.add(BlockPos.of(((LongTag) x).getAsLong()));
    }
}
