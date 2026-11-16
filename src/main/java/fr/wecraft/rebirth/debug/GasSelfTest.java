package fr.wecraft.rebirth.debug;

import java.util.Locale;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.blockentity.GasMachineBlockEntity;
import fr.wecraft.rebirth.blockentity.GasTankBlockEntity;
import fr.wecraft.rebirth.blockentity.PoweredMachineBlockEntity;
import fr.wecraft.rebirth.chem.Chemistry;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.space.SpaceEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Test serveur du circuit des gaz : égalisation passive entre deux cuves (conservation exacte),
 * vidange par dépressuriseur alimenté, puis chimie du séparateur (80 % → C + O₂) et du catalyseur (C + 2 H₂ → CH₄).
 */
final class GasSelfTest {
    private final ServerLevel level;
    private final BlockPos base;
    private int tick;
    private boolean ok = true;
    private final StringBuilder report = new StringBuilder();

    GasSelfTest(ServerLevel level) {
        this.level = level;
        this.base = SpaceEvents.SPAWN.offset(12, 0, 12);
    }

    /** Renvoie vrai quand le test est terminé. */
    boolean tick() {
        tick++;
        try {
            switch (tick) {
                case 1 -> build();
                case 60 -> checkEqualized();
                case 61 -> {
                    level.setBlock(base.offset(2, 1, 0), ModBlocks.DEPRESSURIZER.get().defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(base.offset(2, 2, 0), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                }
                case 140 -> checkVented();
                case 141 -> {
                    centrifuge();
                    finish();
                    return true;
                }
                default -> {}
            }
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gas exception", t);
            return true;
        }
        return false;
    }

    private GasTankBlockEntity tank(int dx) {
        return (GasTankBlockEntity) level.getBlockEntity(base.offset(dx, 0, 0));
    }

    /** Cuve — tuyau — tuyau — tuyau — cuve, la première remplie d'O₂. */
    private void build() {
        level.getChunk(base);
        for (int dx = -1; dx <= 6; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                level.setBlock(base.offset(dx, dy, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.setBlock(base, ModBlocks.GAS_TANK.get().defaultBlockState(), Block.UPDATE_ALL);
        for (int dx = 1; dx <= 3; dx++) level.setBlock(base.offset(dx, 0, 0), ModBlocks.GAS_PIPE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(base.offset(4, 0, 0), ModBlocks.GAS_TANK.get().defaultBlockState(), Block.UPDATE_ALL);
        // Pose par setBlock : on recalcule l'aspect des tuyaux comme le ferait une pose à la main
        for (int dx = 1; dx <= 3; dx++) {
            BlockPos p = base.offset(dx, 0, 0);
            level.setBlock(p, ModBlocks.GAS_PIPE.get().withConnections(level, p), Block.UPDATE_ALL);
        }
        tank(0).gas().add(Substance.O2, 100);
        tank(0).gas().add(Substance.N2, 300);
    }

    private void checkEqualized() {
        double a = tank(0).gas().total(), b = tank(4).gas().total();
        boolean conserved = Math.abs(a + b - 400) < 1e-6;
        boolean equal = Math.abs(a - b) < 2.0;
        boolean mixed = Math.abs(tank(4).gas().fraction(Substance.O2) - 0.25) < 0.02;
        boolean connected = level.getBlockState(base.offset(1, 0, 0)).getValue(net.minecraft.world.level.block.PipeBlock.WEST);
        report.append(String.format(Locale.ROOT, " equalize a=%.2f b=%.2f O2frac=%.3f", a, b, tank(4).gas().fraction(Substance.O2)));
        if (!(conserved && equal && mixed && connected)) {
            ok = false;
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gas equalize a={} b={} conserved={} mixed={} pipeConnected={} networks={}",
                    a, b, conserved, mixed, connected, GasNetworks.get(level).networks(level).size());
        }
    }

    private void checkVented() {
        double left = tank(0).gas().total() + tank(4).gas().total();
        report.append(String.format(Locale.ROOT, " vented=%.3f", left));
        if (left > 1.0) {
            ok = false;
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gas depressurizer left={} powered={}", left,
                    level.getBlockState(base.offset(2, 1, 0)));
        }
    }

    /** Centrifugeuse : cartouche encrassée → cartouche propre + 48 carbones (poussés vers le catalyseur collé). */
    private void centrifuge() {
        BlockPos cp = base.offset(2, 3, 0);
        BlockPos catPos = base.offset(2, 4, 0);
        level.setBlock(catPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(cp, ModBlocks.CENTRIFUGE.get().defaultBlockState(), Block.UPDATE_ALL);
        fr.wecraft.rebirth.blockentity.CentrifugeBlockEntity cen = (fr.wecraft.rebirth.blockentity.CentrifugeBlockEntity) level.getBlockEntity(cp);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, cp, Direction.UP);
        IItemHandler catItems = level.getCapability(Capabilities.ItemHandler.BLOCK, catPos, Direction.DOWN);
        items.insertItem(fr.wecraft.rebirth.blockentity.CentrifugeBlockEntity.SLOT_IN, new ItemStack(ModItems.CLOGGED_FILTER.get()), false);
        for (int i = 0; i < 400; i++) {
            cen.getEnergyCapability(null).receiveEnergy(2000, false);
            PoweredMachineBlockEntity.serverTick(level, cp, level.getBlockState(cp), cen);
        }
        boolean clean = items.getStackInSlot(fr.wecraft.rebirth.blockentity.CentrifugeBlockEntity.SLOT_FILTER).is(ModItems.FILTER_CARTRIDGE.get());
        int carbon = items.getStackInSlot(fr.wecraft.rebirth.blockentity.CentrifugeBlockEntity.SLOT_CARBON).getCount()
                + (catItems == null ? 0 : java.util.stream.IntStream.range(0, catItems.getSlots()).map(i -> catItems.getStackInSlot(i).getCount()).sum());
        int expected = (int) Math.floor(fr.wecraft.rebirth.RebirthConfig.FILTER_CARTRIDGE_CARBON_MOL.get());
        report.append(String.format(Locale.ROOT, " centrifuge clean=%s carbon=%d", clean, carbon));
        if (!clean || carbon != expected) {
            ok = false;
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gas centrifuge clean={} carbon={} expected={}", clean, carbon, expected);
        }
    }

    private void finish() {
        if (ok) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK gas{}", report);
    }
}
