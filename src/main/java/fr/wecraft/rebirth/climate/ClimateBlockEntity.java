package fr.wecraft.rebirth.climate;

import java.util.Locale;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thermostat tout ou rien (hystérésis 0,4 °C). Chauffage : résistance de 4 kW (toute l'électricité devient chaleur).
 * Refroidisseur : pompe à chaleur qui retire 4 kW de la pièce pour 1,6 kW électriques (chaleur rejetée vers la coque).
 */
public class ClimateBlockEntity extends BlockEntity implements PowerNode {
    public static final double THERMAL_W = 4000, COOLER_COP = 2.5;
    private double setpoint = 21;
    private boolean on;
    private int t;
    private double lastRoomT = Double.NaN;

    public ClimateBlockEntity(BlockPos pos, BlockState state) { super(fr.wecraft.rebirth.registry.ModBlockEntities.CLIMATE.get(), pos, state); }

    boolean cooler() { return getBlockState().getBlock() instanceof ClimateBlock b && b.cooler; }

    private Compartment room(ServerLevel l) {
        CompartmentManager cm = CompartmentManager.get(l);
        Compartment c = cm.at(worldPosition.relative(getBlockState().getValue(ClimateBlock.FACING)));
        if (c == null) c = cm.at(worldPosition);
        if (c == null) c = cm.adjacentTo(worldPosition);
        return c;
    }

    void serverTick() {
        if (!(level instanceof ServerLevel sl) || ++t % 20 != 0) return;
        Compartment c = room(sl);
        boolean was = on;
        if (c == null) on = false;
        else {
            double temp = c.temperature();
            lastRoomT = temp;
            if (cooler()) on = on ? temp > setpoint - 0.2 : temp > setpoint + 0.2;
            else on = on ? temp < setpoint + 0.2 : temp < setpoint - 0.2;
        }
        double fr = on ? PowerGrid.get(sl.getServer()).fraction(sl, worldPosition) : 0;
        if (fr > 0 && c != null) Thermal.addJoules(c, (cooler() ? -THERMAL_W : THERMAL_W) * fr);
        boolean lit = fr > 0.05;
        if (getBlockState().getValue(ClimateBlock.LIT) != lit) level.setBlock(worldPosition, getBlockState().setValue(ClimateBlock.LIT, lit), Block.UPDATE_CLIENTS);
        if (was != on) setChanged();
    }

    void adjust(Player p, int d) {
        setpoint = Math.max(cooler() ? 4 : 10, Math.min(cooler() ? 30 : 35, setpoint + d));
        setChanged();
        String link = level instanceof ServerLevel sl ? PowerGrid.get(sl.getServer()).linkOf(sl, worldPosition) : "";
        p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "%s · thermostat %.0f °C%s%s",
                cooler() ? "Refroidisseur" : "Chauffage", setpoint,
                Double.isNaN(lastRoomT) ? "" : String.format(Locale.ROOT, " · pièce %.1f °C", lastRoomT),
                link == null ? " · non raccordé (trousse à outils)" : on ? " · en marche" : " · à l'arrêt"))
                .withStyle(link == null ? ChatFormatting.RED : ChatFormatting.AQUA), true);
    }

    @Override public double powerDemand() { return on ? (cooler() ? THERMAL_W / COOLER_COP : THERMAL_W) : 15; }
    @Override public String powerLabel() { return cooler() ? "Refroidisseur" : "Chauffage"; }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) { super.saveAdditional(tag, r); tag.putDouble("sp", setpoint); tag.putBoolean("on", on); }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) { super.loadAdditional(tag, r); if (tag.contains("sp")) setpoint = tag.getDouble("sp"); on = tag.getBoolean("on"); }
}
