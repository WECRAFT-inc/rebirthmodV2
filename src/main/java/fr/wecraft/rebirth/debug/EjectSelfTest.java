package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.eject.Ejection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Pièces éjectables : refus sans mur sur le vide, déclaration, séquence (clignotement), détachement. */
final class EjectSelfTest {
    private static final int X0 = 60, X1 = 64, Y0 = 140, Y1 = 143, Z0 = 2, Z1 = 6;
    private final ServerLevel level;
    private int tick;
    private String id;
    private boolean failed;

    EjectSelfTest(ServerLevel level) { this.level = level; }

    private void fail(String why) { if (!failed) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL eject {}", why); failed = true; }

    boolean tick() {
        tick++;
        try {
            switch (tick) {
                case 1 -> build();
                case 5 -> declare();
                case 10 -> run();
                case 20 -> { if (fr.wecraft.rebirth.compat.sable.SableEject.available()) sableTrace(); check(); }
                default -> {
                    boolean sable = fr.wecraft.rebirth.compat.sable.SableEject.available();
                    if (!sable && tick == 25) { undoCheck(); return true; }
                    if (sable && (tick > 20 && tick % 40 == 0 || tick > 10 && tick < 20)) sableTrace();
                    if (sable && tick == 420) { sableCheck(); warpTest(); undoCheck(); return true; }
                }
            }
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL eject exception", t);
            return true;
        }
        return false;
    }

    private void build() {
        // Pièce (murs de pierre) dans un caisson de pierre plein : aucun mur ne donne sur le vide.
        for (int x = X0 - 2; x <= X1 + 2; x++) for (int y = Y0 - 2; y <= Y1 + 2; y++) for (int z = Z0 - 2; z <= Z1 + 2; z++) {
            boolean inside = x > X0 && x < X1 && y > Y0 && y < Y1 && z > Z0 && z < Z1;
            level.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(X0 + 2, Y0 + 1, Z0 + 2), fr.wecraft.rebirth.registry.ModBlocks.SHIP_LIGHT.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    private void declare() {
        String r = Ejection.add(level, new BlockPos(X0, Y0, Z0), new BlockPos(X1, Y1, Z1), "Test");
        if (r.startsWith("ok:")) { fail("acceptée sans mur sur le vide"); return; }
        // On ouvre le caisson côté est : le mur est de la pièce donne maintenant sur le vide.
        for (int y = Y0 - 2; y <= Y1 + 2; y++) for (int z = Z0 - 2; z <= Z1 + 2; z++) for (int x = X1 + 1; x <= X1 + 2; x++)
            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        r = Ejection.add(level, new BlockPos(X0, Y0, Z0), new BlockPos(X1, Y1, Z1), "Test");
        if (!r.startsWith("ok:")) { fail("refusée : " + r); return; }
        for (var z : Ejection.zones(level.getServer())) if (z.name.equals("Test")) id = z.id;
        if (id == null) { fail("zone non enregistrée"); return; }
        for (var z : Ejection.zones(level.getServer())) if (z.id.equals(id) && z.out != Direction.EAST) fail("mauvais côté du vide : " + z.out);
    }

    private void run() {
        if (id == null) return;
        String err = Ejection.start(level.getServer(), id);
        if (err != null) { fail("lancement : " + err); return; }
        Ejection.fastForward(level.getServer(), id, 20);
        if (Ejection.flash(level, new BlockPos(X0 + 2, Y0 + 1, Z0 + 2)) == null) fail("lumières non clignotantes");
        Ejection.fastForward(level.getServer(), id, 2000);
    }

    private void check() {
        if (id == null || failed) return;
        String st = null;
        for (var z : Ejection.zones(level.getServer())) if (z.id.equals(id)) st = z.state;
        boolean sable = fr.wecraft.rebirth.compat.sable.SableEject.available();
        if (!sable && !"gone".equals(st)) { fail("état après éjection : " + st); return; }
        if (sable && !"ejected".equals(st)) { fail("Sable : état après détachement " + st + " (assemblage raté ?)"); return; }
        if (!sable && !level.getBlockState(new BlockPos(X0, Y0, Z0)).isAir()) { fail("blocs encore présents"); return; }
        if (Ejection.running(id)) { fail("séquence non terminée"); return; }
        checked = "state=" + st + " sable=" + sable;
    }

    private String checked;
    private net.minecraft.world.phys.Vec3 start;

    private java.util.UUID sub() {
        for (var z : Ejection.zones(level.getServer())) if (z.id.equals(id)) return z.sub;
        return null;
    }

    private void sableTrace() {
        java.util.UUID u = sub();
        var p = u == null ? null : fr.wecraft.rebirth.compat.sable.SableEject.position(level, u);
        var v = u == null ? null : fr.wecraft.rebirth.compat.sable.SableEject.velocity(level, u);
        if (start == null && p != null) start = p;
        RebirthMod.LOGGER.info("REBIRTH_SABLE_TRACE t={} sub={} pos={} vel={} {}", tick, u, p, v, u == null ? "" : fr.wecraft.rebirth.compat.sable.SableEject.debug(level, u));
    }

    /** Dimensional Sable : la pièce part dans le Nether. */
    private void warpTest() {
        if (!fr.wecraft.rebirth.nav.SableCompat.canWarp()) { RebirthMod.LOGGER.info("REBIRTH_WARP absent"); return; }
        java.util.UUID u = sub();
        Object o = u == null ? null : fr.wecraft.rebirth.compat.sable.SableEject.object(level, u);
        var nether = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        if (o == null || nether == null) { fail("warp : rien à transférer"); return; }
        boolean ok = fr.wecraft.rebirth.nav.SableCompat.warp(o, nether, new net.minecraft.world.phys.Vec3(60, 100, 4));
        RebirthMod.LOGGER.info("REBIRTH_WARP ok={} resteIci={}", ok, fr.wecraft.rebirth.compat.sable.SableEject.loaded(level, u));
        if (!ok) fail("Dimensional Sable : transfert refusé");
    }

    private void sableCheck() {
        java.util.UUID u = sub();
        if (u == null) { fail("Sable : pas d'entité créée"); return; }
        var p = fr.wecraft.rebirth.compat.sable.SableEject.position(level, u);
        if (p == null) { fail("Sable : entité introuvable après 20 s"); return; }
        if (start == null || p.distanceTo(start) < 0.5) fail("Sable : l'entité n'a pas bougé (" + start + " → " + p + ")");
    }

    private void undoCheck() {
        if (checked == null || failed) return;
        String r = Ejection.undo(level.getServer(), id);
        if (r != null && !r.startsWith("ok:")) { fail("undo : " + r); return; }
        if (!level.getBlockState(new BlockPos(X0, Y0, Z0)).is(Blocks.STONE)) { fail("undo : bloc non remis"); return; }
        if (!level.getBlockState(new BlockPos(X0 + 2, Y0 + 1, Z0 + 2)).is(fr.wecraft.rebirth.registry.ModBlocks.SHIP_LIGHT.get())) { fail("undo : éclairage non remis"); return; }
        for (var z : Ejection.zones(level.getServer())) if (z.id.equals(id) && !z.state.equals("attached")) { fail("undo : état " + z.state); return; }
        RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK eject {} undo=ok", checked);
    }
}
