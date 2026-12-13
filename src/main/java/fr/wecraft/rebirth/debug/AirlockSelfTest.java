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
                    geo = new AirlockGeo(new BlockPos(3000, 120, 3000), Direction.EAST, Direction.UP, Direction.SOUTH, 3, 3, 3, AirlockShape.OCTO);
                    for (int x = -2; x < 8; x++) for (int y = -2; y < 12; y++) for (int z = -2; z < 8; z++) level.setBlock(new BlockPos(3000 + x, 120 + y, 3000 + z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    String err = AirlockKitItem.build(level, geo, true);
                    if (err != null) { fail("build " + err); return true; }
                    if (!(level.getBlockEntity(geo.cell(0, 0, 0)) instanceof AirlockCoreBlockEntity c)) { fail("core absent"); return true; }
                    core = c;
                    String e1 = core.installGate(level, geo.cell(2, 2, geo.D() - 1), Direction.SOUTH, GateType.LATERAL, null);
                    String e2 = core.installGate(level, geo.cell(2, geo.H() - 1, 2), Direction.UP, GateType.LIFT_UP, null);
                    String e3 = core.installGate(level, geo.cell(geo.W() - 1, 2, 2), Direction.EAST, GateType.LIFT_UP, null);
                    if (e1 != null || e2 != null || e3 == null || core.gates().size() != 2) fail("gates e1=" + e1 + " e2=" + e2 + " e3=" + e3 + " n=" + core.gates().size());
                    report.append(" gates=").append(core.gates().size());
                    if (!level.getBlockState(geo.cell(2, 1, 2)).is(ModBlocks.AIRLOCK_PLATFORM.get())) fail("plateforme absente");
                    String c1 = core.cycle(level, true);
                    if (c1 != null) fail("cycle out " + c1);
                }
                case 200 -> {
                    report.append(" out=").append(core.outside()).append(" phase=").append(core.phase());
                    BlockPos top = geo.cell(2, geo.H(), 2);
                    if (!core.outside() || core.phase() != AirlockCoreBlockEntity.Phase.IDLE || !level.getBlockState(top).is(ModBlocks.AIRLOCK_PLATFORM.get()))
                        fail("sortie outside=" + core.outside() + " phase=" + core.phase() + " top=" + level.getBlockState(top) + " " + core.status(level).getString());
                    String c2 = core.cycle(level, false);
                    if (c2 != null) fail("cycle in " + c2);
                }
                case 700 -> {
                    double p = maxIn;
                    report.append(" back=").append(!core.outside()).append(" kPa=").append(Math.round(p));
                    if (core.outside() || core.phase() != AirlockCoreBlockEntity.Phase.IDLE || !level.getBlockState(geo.cell(2, 1, 2)).is(ModBlocks.AIRLOCK_PLATFORM.get()))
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
}
