package fr.wecraft.rebirth.giant;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Moteur de saut (7 × 7 × 12) : ses condensateurs accumulent l'énergie électrique du saut ; la matière noire des cuves
 * fournit le reste. Il faut un moteur chargé et sous tension pour sauter. Il gronde et s'illumine pendant le saut,
 * ronronne au repos une fois chargé.
 */
public class JumpDrive extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("jump_drive", 7, 7, 12);
    private static final Set<JumpDrive> LOADED = new HashSet<>();
    double charge; // J
    double want;

    public JumpDrive(BlockPos p, BlockState s) { super(ModBlockEntities.JUMP_DRIVE.get(), p, s); }
    @Override public GiantSpec spec() { return SPEC; }
    static double cap() { return RebirthConfig.JUMP_CHARGE_J.get(); }
    static double chargeRate() { return RebirthConfig.JUMP_CHARGE_W.get(); }

    @Override public double powerDemand() { return want; }
    @Override public String runSound() { return "giant.jump.run"; }
    @Override public String idleSound() { return charge > cap() * 0.05 ? "giant.jump.idle" : null; }
    @Override protected float spinSpeed() { return 10f; }

    @Override
    protected void serverTick(ServerLevel level) {
        LOADED.add(this);
        double f = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
        boolean jumping = Hyperspace.isActive();
        // Maintien : 20 kW ; charge : jusqu'à 800 kW ; pendant le saut : 400 kW de confinement
        double hold = 20_000;
        double rate = charge < cap() ? chargeRate() : 0;
        want = hold + rate + (jumping ? 400_000 : 0);
        charge = Math.min(cap(), charge + rate * f / 20.0);
        if (f < 0.5) charge = Math.max(0, charge - cap() * 0.002 / 20.0); // fuite sans alimentation
        running = jumping;
        intensity = jumping ? 1f : (float) (charge / cap());
        if (jumping && ticks % 20 == 0) fr.wecraft.rebirth.atmosphere.Thermal.addJoules(level, worldPosition, 200_000);
    }

    @Override
    protected void info(List<Component> l) {
        l.add(Component.literal(String.format(java.util.Locale.ROOT, "Condensateurs : %.0f %% (%.0f / %.0f MJ)", charge / cap() * 100, charge / 1e6, cap() / 1e6)));
        l.add(Component.literal(Hyperspace.isActive() ? "Saut en cours." : charge >= cap() * 0.99 ? "Prêt au saut (matière noire : cuves du vaisseau)." : "En charge…")
                .withStyle(charge >= cap() * 0.99 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
    }

    @Override protected void removed() { super.removed(); LOADED.remove(this); }
    @Override public void setRemoved() { LOADED.remove(this); super.setRemoved(); }

    /** Raison d'empêcher un saut, ou null si un moteur chargé et sous tension est prêt. */
    /** Auto-test du serveur : pas de moteur physique dans le monde de test. */
    public static boolean bypass;

    /** Position d'un moteur de saut chargé en mémoire (pour situer une avarie moteur), ou null. */
    @javax.annotation.Nullable public static net.minecraft.core.BlockPos anyPos() {
        LOADED.removeIf(d -> d.isRemoved() || d.getLevel() == null);
        return LOADED.isEmpty() ? null : LOADED.iterator().next().getBlockPos();
    }

    public static String notReady(MinecraftServer server) {
        if (bypass) return null;
        String eng = fr.wecraft.rebirth.damage.Damage.engineBlock(server);
        if (eng != null) return eng;
        LOADED.removeIf(d -> d.isRemoved() || d.getLevel() == null);
        if (LOADED.isEmpty()) return "Aucun moteur de saut à bord (ou zone du moteur non chargée).";
        for (JumpDrive d : LOADED) {
            if (d.charge >= cap() * 0.99 && PowerGrid.get(server).fraction(d.getLevel(), d.getBlockPos()) > 0.5) return null;
        }
        JumpDrive best = LOADED.stream().max((a, b) -> Double.compare(a.charge, b.charge)).get();
        if (PowerGrid.get(server).fraction(best.getLevel(), best.getBlockPos()) <= 0.5) return "Moteur de saut hors tension (plomb, panneau ou alimentation de secours).";
        return String.format(java.util.Locale.ROOT, "Moteur de saut en charge : %.0f %%.", best.charge / cap() * 100);
    }

    /** Décharge le moteur prêt (au départ du saut). */
    public static void discharge() {
        for (JumpDrive d : LOADED) if (d.charge >= cap() * 0.99) { d.charge = 0; d.setChanged(); return; }
    }

    public static double chargeFraction() {
        double best = 0;
        for (JumpDrive d : LOADED) best = Math.max(best, d.charge / cap());
        return best;
    }

    @Override protected void saveClient(CompoundTag t) { t.putDouble("charge", charge); }
    @Override protected void loadClient(CompoundTag t) { if (t.contains("charge")) charge = t.getDouble("charge"); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putDouble("charge", charge); }
}
