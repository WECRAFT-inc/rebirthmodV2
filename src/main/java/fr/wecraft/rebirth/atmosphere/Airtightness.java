package fr.wecraft.rebirth.atmosphere;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Détermine si l'air peut traverser un bloc selon un axe.
 *
 * Règle : un bloc bloque l'air sur un axe si la projection de sa forme de collision
 * couvre entièrement la face perpendiculaire (ex : bloc plein, porte fermée, trappe fermée,
 * vitre connectée). Les tags permettent de forcer le comportement.
 */
public final class Airtightness {
    /** Blocs toujours étanches, quelle que soit leur forme. */
    public static final TagKey<Block> AIRTIGHT = TagKey.create(Registries.BLOCK, RebirthMod.id("airtight"));
    /** Blocs jamais étanches (grilles, feuillages...). */
    public static final TagKey<Block> LEAKY = TagKey.create(Registries.BLOCK, RebirthMod.id("leaky"));

    private static final int RES = 16;
    /** Cache par état de bloc : bit 0 = axe X bloqué, bit 1 = Y, bit 2 = Z. */
    private static final Map<BlockState, Integer> CACHE = new IdentityHashMap<>();

    /** Vrai si l'air ne peut pas traverser ce bloc dans la direction donnée. */
    public static boolean blocks(BlockGetter level, BlockPos pos, BlockState state, Direction dir) {
        if (state.isAir()) return false;
        if (state.is(LEAKY)) return false;
        if (state.is(AIRTIGHT)) return true;
        int mask = CACHE.computeIfAbsent(state, s -> computeMask(level, pos, s));
        return (mask & (1 << dir.getAxis().ordinal())) != 0;
    }

    /** Vrai si le bloc est complètement étanche sur les 3 axes (il ne fait pas partie du volume). */
    public static boolean isSolidWall(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.is(LEAKY)) return false;
        if (state.is(AIRTIGHT)) return true;
        int mask = CACHE.computeIfAbsent(state, s -> computeMask(level, pos, s));
        return mask == 0b111;
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private static int computeMask(BlockGetter level, BlockPos pos, BlockState state) {
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) return 0;
        List<AABB> boxes = shape.toAabbs();
        int mask = 0;
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (coversProjection(boxes, axis)) mask |= 1 << axis.ordinal();
        }
        return mask;
    }

    /** Rasterise la projection des boîtes sur le plan perpendiculaire à l'axe, et vérifie qu'elle couvre tout. */
    private static boolean coversProjection(List<AABB> boxes, Direction.Axis axis) {
        boolean[] grid = new boolean[RES * RES];
        for (AABB b : boxes) {
            double u0, u1, v0, v1;
            switch (axis) {
                case X -> { u0 = b.minY; u1 = b.maxY; v0 = b.minZ; v1 = b.maxZ; }
                case Y -> { u0 = b.minX; u1 = b.maxX; v0 = b.minZ; v1 = b.maxZ; }
                default -> { u0 = b.minX; u1 = b.maxX; v0 = b.minY; v1 = b.maxY; }
            }
            int iu0 = clamp((int) Math.floor(u0 * RES + 1e-6));
            int iu1 = clamp((int) Math.ceil(u1 * RES - 1e-6));
            int iv0 = clamp((int) Math.floor(v0 * RES + 1e-6));
            int iv1 = clamp((int) Math.ceil(v1 * RES - 1e-6));
            for (int u = iu0; u < iu1; u++) {
                for (int v = iv0; v < iv1; v++) {
                    grid[u * RES + v] = true;
                }
            }
        }
        for (boolean cell : grid) if (!cell) return false;
        return true;
    }

    private static int clamp(int i) {
        return Math.max(0, Math.min(RES, i));
    }

    private Airtightness() {}
}
