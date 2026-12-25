package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.block.VentBlock;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Avaries : fissure (petite fuite vers le vide, réparable) et panneau extérieur (trouvé sur la coque, ouvrable). */
final class DamageSelfTest {
    private static final int X0 = 30, X1 = 34, Y0 = 130, Y1 = 132, Z0 = 2, Z1 = 6;
    private final ServerLevel level;
    private final BlockPos vent = new BlockPos(X0 - 1, 131, 4);
    private int tick;
    private double p0;
    private String crackKey;
    private final StringBuilder report = new StringBuilder();

    DamageSelfTest(ServerLevel level) { this.level = level; }

    private Compartment room() { return CompartmentManager.get(level).byVent(vent); }

    boolean tick() {
        tick++;
        try {
            switch (tick) {
                case 1 -> build();
                case 40 -> crack();
                case 140 -> { checkLeak(); exterior(); }
                case 145 -> { scorch(); ventFault(); breachForVent(); }
                case 200 -> checkVentLock();
                case 205 -> build();
                case 250 -> hull();
                case 254 -> give();
                case 285 -> { checkGive(); virus(); finish(); return true; }
                default -> {}
            }
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL damage exception", t);
            return true;
        }
        return false;
    }

    private void build() {
        for (int x = X0 - 1; x <= X1 + 1; x++)
            for (int y = Y0 - 1; y <= Y1 + 1; y++)
                for (int z = Z0 - 1; z <= Z1 + 1; z++) {
                    boolean wall = x == X0 - 1 || x == X1 + 1 || y == Y0 - 1 || y == Y1 + 1 || z == Z0 - 1 || z == Z1 + 1;
                    level.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
        level.setBlock(vent, ModBlocks.VENT.get().defaultBlockState().setValue(VentBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        CompartmentManager.get(level).registerVent(vent);
    }

    private void crack() {
        Compartment c = room();
        if (c == null || c.status() != Compartment.Status.SEALED) { fail("pièce non scellée : " + (c == null ? "aucune" : c.status())); return; }
        c.setPartialPressures(21.2, 79.0, 0.04);
        p0 = c.pressureKPa();
        Damage d = Damage.get(level.getServer());
        if (!d.crack(level, c, "auto-test")) { fail("aucune paroi fissurable trouvée"); return; }
        for (var f : d.telemetry()) if ("crack".equals(f.getAsJsonObject().get("kind").getAsString())) crackKey = f.getAsJsonObject().get("id").getAsString();
        report.append(String.format(java.util.Locale.ROOT, "p0=%.1f ", p0));
    }

    private void checkLeak() {
        if (crackKey == null) return;
        double p = room().pressureKPa();
        report.append(String.format(java.util.Locale.ROOT, "p5s=%.1f ", p));
        if (!(p < p0 - 0.2 && p > p0 * 0.5)) fail(String.format(java.util.Locale.ROOT, "fuite anormale p0=%.1f p=%.1f", p0, p));
        Damage.get(level.getServer()).clear(crackKey);
    }

    private void exterior() {
        Damage d = Damage.get(level.getServer());
        BlockPos center = new BlockPos((X0 + X1) / 2, Y0 + 1, (Z0 + Z1) / 2);
        if (!d.exterior(level, center, Damage.Kind.STRUCT, "auto-test")) { fail("coque extérieure introuvable"); return; }
        String key = null; BlockPos pos = null;
        for (var f : d.telemetry()) {
            var o = f.getAsJsonObject();
            if ("struct".equals(o.get("kind").getAsString())) { key = o.get("id").getAsString(); pos = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()); }
        }
        if (pos == null) { fail("panneau non enregistré"); return; }
        report.append("panneau=").append(pos.toShortString()).append(' ');
        if (d.openPanel(level, pos, Direction.UP) == null || !d.at(level, pos).open) fail("panneau impossible à ouvrir");
        d.clear(key);
    }

    /** Ventilation : la panne ferme la bouche de la pièce visée, la réparation la rend. */
    private void ventFault() {
        Damage d = Damage.get(level.getServer());
        if (room() == null) return;
        String err = Damage.fault(level.getServer(), "vent.fail", null, true, room());
        if (err != null || !Damage.ventStopped(level, room())) { fail("ventilation non mise en panne : " + err); return; }
        Damage.fault(level.getServer(), "vent.fail", null, false, room());
        if (Damage.ventStopped(level, room())) fail("ventilation non rétablie"); else report.append("ventilation=ok ");
        d.setDirty();
    }

    private BlockPos hull;

    /** Module de coque enfoncé : grosse fuite, puis la paroi cède si personne ne la remplace. */
    private void hull() {
        Damage d = Damage.get(level.getServer());
        if (room() == null) { fail("coque : pièce perdue"); return; }
        String err = Damage.fault(level.getServer(), "ring.hull", null, true, room());
        if (err != null || !d.any(Damage.Kind.HULL)) { fail("coque non enfoncée : " + err); return; }
        for (var f : d.telemetry()) { var o = f.getAsJsonObject(); if ("hull".equals(o.get("kind").getAsString())) hull = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()); }
    }

    private void give() { if (hull != null) Damage.get(level.getServer()).at(level, hull).area = 1; }

    private void checkGive() {
        if (hull == null) return;
        if (Damage.get(level.getServer()).any(Damage.Kind.HULL) || !level.getBlockState(hull).isAir()) fail("la coque n'a pas cédé"); else report.append("coque=ok ");
    }

    private void virus() {
        String a = fr.wecraft.rebirth.health.Outbreaks.virus(level.getServer(), null, true), b = room() == null ? null : fr.wecraft.rebirth.health.Outbreaks.virus(level.getServer(), room(), true);
        fr.wecraft.rebirth.health.Outbreaks.virus(level.getServer(), null, false);
        if (a == null || b != null) fail("virus : " + a + " / " + b); else report.append("virus=ok ");
    }

    private void scorch() {
        var sc = fr.wecraft.rebirth.damage.Scorch.get(level.getServer());
        BlockPos floor = new BlockPos(X0, Y0 - 1, Z0);
        sc.scorch(level, floor, 2);
        if (!sc.scorched(level, floor)) { fail("suie non enregistrée"); return; }
        if (sc.clean(level, floor.above(), 1) < 1 || sc.scorched(level, floor)) fail("suie non nettoyée");
        else report.append("suie=ok ");
    }

    private BlockPos hole;
    private void breachForVent() {
        hole = new BlockPos(X1 + 1, Y0, Z1);
        level.setBlock(hole, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    private void checkVentLock() {
        boolean locked = level.getBlockEntity(vent) instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity v && v.isLocked();
        boolean shown = level.getBlockState(vent).getValue(VentBlock.CLOSED);
        report.append("grille=").append(locked ? "verrouillée" : "ouverte").append(' ');
        if (!locked || !shown) fail("grille non verrouillée sur brèche (status=" + (room() == null ? "?" : room().status()) + ")");
        level.setBlock(hole, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
    }

    private boolean failed;
    private void fail(String why) { if (!failed) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL damage {} {}", why, report); failed = true; }

    private void finish() {
        if (!failed && crackKey != null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK damage {}", report);
        else fail("incomplet");
    }
}
