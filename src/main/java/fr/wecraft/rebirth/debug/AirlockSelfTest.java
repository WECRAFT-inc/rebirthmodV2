package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity;
import fr.wecraft.rebirth.airlock.AirlockGeo;
import fr.wecraft.rebirth.airlock.AirlockKitItem;
import fr.wecraft.rebirth.airlock.AirlockShape;
import fr.wecraft.rebirth.airlock.GateType;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Sas préfabriqué : construction, porte latérale + ascenseur montant, cycle vers l'extérieur puis retour. */
final class AirlockSelfTest {
    private final ServerLevel level;
    private int tick;
    private boolean ok = true;
    private final StringBuilder report = new StringBuilder();
    private AirlockCoreBlockEntity core;
    private AirlockGeo geo;
    private double maxIn = -1;

    AirlockSelfTest(ServerLevel level) { this.level = level; }

    private void fail(String what) {
        ok = false;
        RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL prefab-airlock {}", what);
    }

    boolean tick() {
        tick++;
        try {
            // Zone sans joueur : on fait avancer le sas et ses portes à la main.
            if (core != null && !core.isRemoved()) {
                AirlockCoreBlockEntity.serverTick(level, core.getBlockPos(), core.getBlockState(), core);
                for (AirlockCoreBlockEntity.Gate g : core.gates())
                    if (level.getBlockEntity(g.door()) instanceof PressureDoorBlockEntity d) PressureDoorBlockEntity.serverTick(level, d.getBlockPos(), d.getBlockState(), d);
            }
            if (core != null && core.phase() == AirlockCoreBlockEntity.Phase.TO_INSIDE && geo != null) {
                var ch = fr.wecraft.rebirth.atmosphere.CompartmentManager.get(level).at(geo.cell(2, 2, 2));
                if (ch != null) maxIn = Math.max(maxIn, ch.pressureKPa());
            }
            switch (tick) {
                case 1 -> {
                    AirlockCoreBlockEntity.testPower = true;
                    handmade();
                    geo = new AirlockGeo(new BlockPos(3000, 120, 3000), Direction.EAST, Direction.UP, Direction.SOUTH, 3, 3, 3, AirlockShape.OCTO);
                    for (int x = -2; x < 8; x++) for (int y = -2; y < 12; y++) for (int z = -2; z < 8; z++) level.setBlock(new BlockPos(3000 + x, 120 + y, 3000 + z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    String err = AirlockKitItem.build(level, geo, true);
                    if (err != null) { fail("build " + err); return true; }
                    if (!(level.getBlockEntity(geo.cell(0, 0, 0)) instanceof AirlockCoreBlockEntity c)) { fail("core absent"); return true; }
                    core = c;
                    String e1 = core.installGate(level, geo.cell(2, 2, geo.D() - 1), Direction.SOUTH, GateType.LATERAL, null);
                    String e2 = core.installGate(level, geo.cell(2, geo.H() - 1, 2), Direction.UP, GateType.LIFT_UP, null);
                    String e3 = core.installGate(level, geo.cell(geo.W() - 1, 2, 2), Direction.EAST, GateType.LIFT_UP, null);
                    // e3 : second ascenseur → bascule de mode (montant → descendant), puis retour au montant
                    boolean down = core.gates().stream().anyMatch(g -> g.type() == GateType.LIFT_DOWN);
                    String e4 = core.toggleLift(level, null);
                    boolean up = core.gates().stream().anyMatch(g -> g.type() == GateType.LIFT_UP);
                    if (e1 != null || e2 != null || e3 != null || e4 != null || !down || !up || core.gates().size() != 2)
                        fail("gates e1=" + e1 + " e2=" + e2 + " e3=" + e3 + " e4=" + e4 + " down=" + down + " up=" + up + " n=" + core.gates().size());
                    report.append(" mode=ok");
                    report.append(" gates=").append(core.gates().size());
                    if (!level.getBlockState(geo.cell(2, 1, 2)).is(ModBlocks.AIRLOCK_LIFT_DECK.get())) fail("plateforme absente");
                    String c1 = core.cycle(level, true);
                    if (c1 != null) fail("cycle out " + c1);
                }
                case 200 -> {
                    report.append(" out=").append(core.outside()).append(" phase=").append(core.phase());
                    BlockPos top = geo.cell(2, geo.H(), 2);
                    if (!core.outside() || core.phase() != AirlockCoreBlockEntity.Phase.IDLE || !level.getBlockState(top).is(ModBlocks.AIRLOCK_LIFT_DECK.get()))
                        fail("sortie outside=" + core.outside() + " phase=" + core.phase() + " top=" + level.getBlockState(top) + " " + core.status(level).getString());
                    String c2 = core.cycle(level, false);
                    if (c2 != null) fail("cycle in " + c2);
                }
                case 700 -> {
                    double p = maxIn;
                    report.append(" back=").append(!core.outside()).append(" kPa=").append(Math.round(p));
                    if (core.outside() || core.phase() != AirlockCoreBlockEntity.Phase.IDLE || !level.getBlockState(geo.cell(2, 1, 2)).is(ModBlocks.AIRLOCK_LIFT_DECK.get()))
                        fail("retour outside=" + core.outside() + " phase=" + core.phase());
                    if (p < 80) fail("pression max pendant le retour " + p);
                    // Une seule porte ouverte à la fois : la porte latérale (intérieure) ouverte, la trappe fermée
                    long open = core.gates().stream().filter(g -> level.getBlockEntity(g.door()) instanceof PressureDoorBlockEntity d && d.isOpen()).count();
                    if (open != 1) fail("portes ouvertes ensemble : " + open);
                    core.dismantle(level);
                    if (!level.getBlockState(geo.cell(1, 1, 1)).isAir() && !level.getBlockState(geo.cell(0, 1, 1)).isAir()) fail("démontage");
                    AirlockCoreBlockEntity.testPower = false;
                    if (ok) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK prefab-airlock{}", report);
                    return true;
                }
                default -> { }
            }
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL prefab-airlock", t);
            return true;
        }
        return false;
    }

    /** Sas fait main : pavé 3×3×3 fermé de coque, plancher en plateformes → ascenseur descendant ; porte latérale ajoutée. */
    private void handmade() {
        BlockPos o = new BlockPos(3100, 120, 3000);
        for (int x = -1; x < 6; x++) for (int y = -6; y < 7; y++) for (int z = -1; z < 6; z++) level.setBlock(o.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) for (int z = 0; z < 5; z++) {
            boolean shell = x == 0 || x == 4 || y == 0 || y == 4 || z == 0 || z == 4;
            if (!shell) continue;
            int edges = (x == 0 || x == 4 ? 1 : 0) + (y == 0 || y == 4 ? 1 : 0) + (z == 0 || z == 4 ? 1 : 0);
            var b = edges >= 2 ? ModBlocks.AIRLOCK_FRAME : y == 0 ? ModBlocks.AIRLOCK_PLATFORM : ModBlocks.AIRLOCK_HULL;
            level.setBlock(o.offset(x, y, z), b.get().defaultBlockState(), 2);
        }
        var r = fr.wecraft.rebirth.airlock.AirlockScan.fromWall(level, o.offset(2, 2, 0), Direction.NORTH);
        if (r.geo() == null) { fail("fait main : non reconnu " + r.error()); return; }
        if (r.geo().w() != 3 || r.geo().h() != 3 || r.geo().d() != 3) { fail("fait main : dimensions " + r.geo()); return; }
        AirlockCoreBlockEntity c = fr.wecraft.rebirth.airlock.AirlockScan.create(level, r.geo());
        if (c == null) { fail("fait main : pas de cœur"); return; }
        fr.wecraft.rebirth.airlock.AirlockScan.autoLift(level, c);
        String e = c.installGate(level, o.offset(2, 2, 0), Direction.NORTH, GateType.LATERAL, null);
        boolean lift = c.gates().stream().anyMatch(g -> g.type() == GateType.LIFT_DOWN);
        if (e != null || !lift || c.gates().size() != 2) fail("fait main : portes e=" + e + " ascenseur=" + lift + " n=" + c.gates().size());
        report.append(" faitmain=").append(c.gates().size());
        c.dismantle(level);
        if (!level.getBlockState(o.offset(2, 2, 0)).is(ModBlocks.AIRLOCK_HULL.get()) || !level.getBlockState(o.offset(2, 0, 2)).is(ModBlocks.AIRLOCK_PLATFORM.get()))
            fail("fait main : parois non rebouchées au démontage");
    }
}
