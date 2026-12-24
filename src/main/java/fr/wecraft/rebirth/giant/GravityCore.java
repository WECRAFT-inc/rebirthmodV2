package fr.wecraft.rebirth.giant;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Générateur de gravité central, dans sa propre salle des machines : tant qu'il est alimenté, toutes les pièces à
 * l'intérieur de la coque (tous les compartiments du vaisseau, même percés) tendent vers sa consigne. Dehors : 0 g.
 * 50 kW + 250 kW par g.
 */
public class GravityCore extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("gravity_core", 5, 5, 5);
    private double setpoint = 1.0, want;
    private int rooms;

    public GravityCore(BlockPos p, BlockState s) { super(ModBlockEntities.GRAVITY_CORE.get(), p, s); setpoint = RebirthConfig.GRAVITY_TARGET_G.get(); }
    @Override public GiantSpec spec() { return SPEC; }
    @Override public boolean vitalPower() { return true; }
    @Override public double powerDemand() { return want; }

    public double getSetpoint() { return setpoint; }
    public void setSetpoint(double g) { setpoint = Math.max(0, Math.min(RebirthConfig.GRAVITY_MAX_G.get(), Math.round(g * 20) / 20.0)); setChanged(); }

    @Override protected void serverTick(ServerLevel level) {
        if (ticks % 10 != 0) return;
        want = 50_000 + 250_000 * setpoint;
        double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
        running = fr > 0.5;
        intensity = (float) Math.min(1, setpoint / 1.5);
        if (!running) return;
        rooms = 0;
        long t = level.getGameTime();
        for (Compartment c : CompartmentManager.get(level).all()) { c.pulseGravityGenerator(t, setpoint * Math.min(1, fr)); rooms++; }
        if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, want * 0.1);
    }

    @Override protected float spinSpeed() { return (float) (2 + 6 * setpoint); }

    @Override protected void info(List<Component> l) {
        l.add(Component.literal(String.format(Locale.ROOT, "Consigne %.2f g · %d pièce(s) sous gravité · %s", setpoint, rooms, PowerGrid.fmt(want))));
        MutableComponent c = Component.literal("Régler : ").withStyle(ChatFormatting.GRAY);
        for (double g : new double[] {0, 0.5, 0.8, 1.0, 1.2, 1.5}) {
            if (g > RebirthConfig.GRAVITY_MAX_G.get()) continue;
            String cmd = "/gravite " + worldPosition.getX() + " " + worldPosition.getY() + " " + worldPosition.getZ() + " " + g;
            c.append(Component.literal(String.format(Locale.ROOT, "[%.1f g] ", g)).withStyle(s -> s.withColor(Math.abs(g - setpoint) < 0.01 ? ChatFormatting.AQUA : ChatFormatting.DARK_AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))));
        }
        l.add(c);
        l.add(Component.literal("N'agit qu'à l'intérieur de la coque. Dehors, et sans courant : apesanteur.").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putDouble("sp", setpoint); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); if (t.contains("sp")) setpoint = t.getDouble("sp"); }

    /** /gravite x y z g : réglage depuis le chat (à 8 blocs au plus, ou opérateur). */
    public static void onCommands(net.neoforged.neoforge.event.RegisterCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("gravite")
                .then(net.minecraft.commands.Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                .then(net.minecraft.commands.Commands.argument("g", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0, 3)).executes(c -> {
                    var src = c.getSource();
                    BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(c, "pos");
                    if (src.getPlayer() != null && !src.hasPermission(2) && src.getPlayer().distanceToSqr(pos.getCenter()) > 100) return 0;
                    if (!(src.getLevel().getBlockEntity(pos) instanceof GravityCore gc)) return 0;
                    gc.setSetpoint(com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "g"));
                    src.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Gravité du vaisseau réglée à %.2f g.", gc.getSetpoint())), false);
                    return 1;
                }))));
    }
}
