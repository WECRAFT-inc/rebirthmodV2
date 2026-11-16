package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.Decompression;
import fr.wecraft.rebirth.block.VentBlock;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.safeline.Safeline;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Décompression explosive : une pièce pressurisée de 5×4×5 perd un pan de mur (trou 1×2) ;
 * le cochon libre doit être éjecté dehors, le cochon attaché par SAFELINE doit rester au bout de son câble.
 */
final class DecompressionSelfTest {
    // Pièce intérieure x 2..6, y 130..133, z 2..6 (chunk de l'apparition, toujours actif)
    private static final int X0 = 2, X1 = 6, Y0 = 130, Y1 = 133, Z0 = 2, Z1 = 6;
    private final ServerLevel level;
    private final BlockPos vent = new BlockPos(X0 - 1, 131, 4);
    private final BlockPos anchor = new BlockPos(3, Y0, 3);
    private Pig free, tied;
    private int tick;
    private int startedBefore;

    DecompressionSelfTest(ServerLevel level) {
        this.level = level;
    }

    boolean tick() {
        tick++;
        try {
            switch (tick) {
                case 1 -> build();
                case 30 -> spawn();
                case 40 -> breach();
                case 110 -> {
                    check();
                    return true;
                }
                default -> {}
            }
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL decompression exception", t);
            return true;
        }
        return false;
    }

    private void build() {
        for (int x = X0 - 1; x <= X1 + 1; x++) {
            for (int y = Y0 - 1; y <= Y1 + 1; y++) {
                for (int z = Z0 - 1; z <= Z1 + 1; z++) {
                    boolean wall = x == X0 - 1 || x == X1 + 1 || y == Y0 - 1 || y == Y1 + 1 || z == Z0 - 1 || z == Z1 + 1;
                    level.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        level.setBlock(vent, ModBlocks.VENT.get().defaultBlockState().setValue(VentBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        level.setBlock(anchor, ModBlocks.SAFELINE_ANCHOR.get().defaultBlockState(), Block.UPDATE_ALL);
        CompartmentManager.get(level).registerVent(vent);
    }

    private void spawn() {
        free = EntityType.PIG.create(level);
        tied = EntityType.PIG.create(level);
        free.moveTo(3.5, Y0 + 1, 5.5, 0, 0);
        tied.moveTo(3.5, Y0 + 1, 3.5, 0, 0);
        level.addFreshEntity(free);
        level.addFreshEntity(tied);
        Safeline.attach(tied, anchor);
        startedBefore = Decompression.started;
    }

    /** Arrache un pan de 1×2 du mur est. */
    private void breach() {
        Compartment c = CompartmentManager.get(level).byVent(vent);
        RebirthMod.LOGGER.info("REBIRTH decompression avant brèche : {} {} kPa", c == null ? "aucun" : c.status(),
                c == null ? 0 : c.pressureKPa());
        level.setBlock(new BlockPos(X1 + 1, Y0, 4), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(X1 + 1, Y0 + 1, 4), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    private void check() {
        Compartment c = CompartmentManager.get(level).byVent(vent);
        boolean triggered = Decompression.started > startedBefore;
        double p = c == null ? -1 : c.pressureKPa();
        boolean ejected = free.isAlive() && free.getX() > X1 + 2;
        Vec3 a = Safeline.anchorPoint(level, anchor);
        double tiedDist = tied.getBoundingBox().getCenter().distanceTo(a);
        boolean held = tied.isAlive() && tiedDist <= RebirthConfig.SAFELINE_LENGTH.get() + 1.0;
        boolean vented = c != null && p < 5.0;
        String report = String.format(java.util.Locale.ROOT, "triggered=%s p=%.2f free=(%.1f,%.1f,%.1f) tiedDist=%.2f",
                triggered, p, free.getX(), free.getY(), free.getZ(), tiedDist);
        if (triggered && ejected && held && vented) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK decompression {}", report);
        else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL decompression ejected={} held={} vented={} {}", ejected, held, vented, report);
        free.discard();
        Safeline.detach(tied, false);
        tied.discard();
    }
}
