package fr.wecraft.rebirth.screen;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Regroupe les écrans voisins (même variante, même orientation, même plan) en un seul grand écran
 * lorsqu'ils forment un rectangle plein. Sinon chaque bloc reste un écran indépendant.
 */
public final class ScreenFormation {
    public static final int MAX_W = 16, MAX_H = 12;
    private static final int MAX_BLOCKS = MAX_W * MAX_H;

    public static void recompute(Level level, BlockPos start) {
        BlockState st = level.getBlockState(start);
        if (!(st.getBlock() instanceof ScreenBlock)) return;
        Block block = st.getBlock();
        Direction facing = st.getValue(ScreenBlock.FACING);
        Direction right = facing.getCounterClockWise();

        Set<BlockPos> group = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start.immutable());
        group.add(start.immutable());
        boolean tooBig = false;
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : new Direction[] {right, right.getOpposite(), Direction.UP, Direction.DOWN}) {
                BlockPos n = p.relative(d);
                if (group.contains(n)) continue;
                BlockState ns = level.getBlockState(n);
                if (!ns.is(block) || ns.getValue(ScreenBlock.FACING) != facing) continue;
                if (group.size() >= MAX_BLOCKS * 2) { tooBig = true; break; }
                group.add(n.immutable());
                todo.add(n.immutable());
            }
        }

        // Coordonnées dans le plan : u le long de « droite » (vue de face), v vers le haut.
        int minU = Integer.MAX_VALUE, maxU = Integer.MIN_VALUE, minV = Integer.MAX_VALUE, maxV = Integer.MIN_VALUE;
        for (BlockPos p : group) {
            int u = u(p, right), v = p.getY();
            minU = Math.min(minU, u); maxU = Math.max(maxU, u);
            minV = Math.min(minV, v); maxV = Math.max(maxV, v);
        }
        int w = maxU - minU + 1, h = maxV - minV + 1;
        boolean rectangle = !tooBig && w * h == group.size() && w <= MAX_W && h <= MAX_H;

        if (rectangle) {
            BlockPos ctrl = null;
            for (BlockPos p : group) if (u(p, right) == minU && p.getY() == minV) ctrl = p;
            for (BlockPos p : group) {
                if (level.getBlockEntity(p) instanceof ScreenBlockEntity be) {
                    be.ensureId(level);
                    if (p.equals(ctrl)) be.setFormation(p, w, h);
                    else {
                        if (be.isController()) Screens.forget(level, be); // il cesse d'être un écran à part entière
                        be.setFormation(ctrl, 1, 1);
                    }
                }
            }
        } else {
            for (BlockPos p : group) if (level.getBlockEntity(p) instanceof ScreenBlockEntity be) {
                be.ensureId(level);
                be.setFormation(p, 1, 1);
            }
        }
        // Déclare tout de suite les écrans au registre (sans attendre leur tick, qui n'a lieu que près d'un joueur).
        for (BlockPos p : group)
            if (level.getBlockEntity(p) instanceof ScreenBlockEntity be && be.isController()) Screens.report(level, be);
        Screens.markDirty();
    }

    private static int u(BlockPos p, Direction right) {
        return p.getX() * right.getStepX() + p.getZ() * right.getStepZ();
    }

    private ScreenFormation() {}
}
