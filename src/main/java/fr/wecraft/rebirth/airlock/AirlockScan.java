package fr.wecraft.rebirth.airlock;

import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Sas construit à la main : un volume fermé de blocs de cadre / coque / plancher / lumière / plateforme de sas.
 * L'intérieur (air, panneaux, bouches…) doit former un pavé ; les six parois pleines de blocs de sas (les arêtes et
 * les coins peuvent être autre chose). Un plancher ou un plafond entièrement en plateformes devient un ascenseur.
 */
public final class AirlockScan {
    private AirlockScan() {}

    public static final int MAX = 48;

    /** Résultat : la géométrie, ou un message d'erreur. */
    public record Result(@Nullable AirlockGeo geo, @Nullable String error) {}

    /** Cherche un sas fermé de part et d'autre de la paroi cliquée. */
    public static Result fromWall(ServerLevel l, BlockPos clicked, Direction face) {
        Result first = null;
        for (BlockPos start : List.of(clicked.relative(face.getOpposite()), clicked.relative(face))) {
            Result r = fromInside(l, start);
            if (r.geo != null) return r;
            if (first == null || first.error == null) first = r;
        }
        return first;
    }

    /** Cherche le sas fermé qui contient cette case. */
    public static Result fromInside(ServerLevel l, BlockPos start) {
        if (wall(l.getBlockState(start))) return new Result(null, null);
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start.immutable());
        seen.add(start.immutable());
        int x0 = start.getX(), y0 = start.getY(), z0 = start.getZ(), x1 = x0, y1 = y0, z1 = z0;
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (seen.contains(q) || wall(l.getBlockState(q))) continue;
                x0 = Math.min(x0, q.getX()); x1 = Math.max(x1, q.getX());
                y0 = Math.min(y0, q.getY()); y1 = Math.max(y1, q.getY());
                z0 = Math.min(z0, q.getZ()); z1 = Math.max(z1, q.getZ());
                if (x1 - x0 >= MAX || y1 - y0 >= MAX || z1 - z0 >= MAX || seen.size() > 40_000)
                    return new Result(null, "Volume ouvert ou trop grand (" + MAX + " blocs de côté et 40 000 blocs d'intérieur au plus) : fermez-le avec des blocs de sas.");
                seen.add(q.immutable());
                todo.add(q.immutable());
            }
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1, d = z1 - z0 + 1;
        if (seen.size() != w * h * d) return new Result(null, "L'intérieur du sas doit être un pavé (aucun bloc de sas à l'intérieur).");
        if (h < 2) return new Result(null, "Sas trop bas : 2 blocs de hauteur au moins.");
        // Les six parois (sans arêtes) : uniquement des blocs de sas
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (BlockPos q : List.of(new BlockPos(x, y, z0 - 1), new BlockPos(x, y, z1 + 1)))
            if (!wall(l.getBlockState(q))) return new Result(null, null);
        for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) for (BlockPos q : List.of(new BlockPos(x0 - 1, y, z), new BlockPos(x1 + 1, y, z)))
            if (!wall(l.getBlockState(q))) return new Result(null, null);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (BlockPos q : List.of(new BlockPos(x, y0 - 1, z), new BlockPos(x, y1 + 1, z)))
            if (!wall(l.getBlockState(q))) return new Result(null, null);
        AirlockGeo g = new AirlockGeo(new BlockPos(x0 - 1, y0 - 1, z0 - 1), Direction.EAST, Direction.UP, Direction.SOUTH, w, h, d, AirlockShape.BOX);
        return new Result(g, null);
    }

    /** Bloc qui ferme un sas construit à la main. */
    public static boolean wall(BlockState s) {
        return AirlockKitItem.isStructure(s) || s.is(ModBlocks.PRESSURE_DOOR.get());
    }

    /** Une face entièrement faite de plateformes d'ascenseur ? (face 4 = plancher, 5 = plafond) */
    public static boolean platformFace(ServerLevel l, AirlockGeo g, int face) {
        for (BlockPos q : g.faceRect(face)) if (!l.getBlockState(q).is(ModBlocks.AIRLOCK_PLATFORM.get())) return false;
        return true;
    }

    /**
     * Crée le cœur du sas dans un coin (ou sur une arête) fait d'un bloc de sas, puis transforme en ascenseur un plancher
     * ou un plafond de plateformes. Renvoie le cœur, ou null si aucun coin ne convient.
     */
    @Nullable
    public static AirlockCoreBlockEntity create(ServerLevel l, AirlockGeo g) {
        BlockPos core = null;
        int[] ends = {0, 0};
        outer:
        for (int k : new int[]{0, g.D() - 1}) for (int j : new int[]{0, g.H() - 1}) for (int i : new int[]{0, g.W() - 1}) {
            BlockPos q = g.cell(i, j, k);
            BlockState s = l.getBlockState(q);
            if (AirlockKitItem.isStructure(s) && !s.is(ModBlocks.AIRLOCK_CORE.get()) && l.getBlockEntity(q) == null) { core = q; break outer; }
        }
        if (core == null) {
            // Pas de coin en blocs de sas : une arête fera l'affaire
            for (int i = 1; i < g.W() - 1 && core == null; i++) {
                BlockPos q = g.cell(i, 0, 0);
                if (AirlockKitItem.isStructure(l.getBlockState(q))) core = q;
            }
        }
        if (core == null) return null;
        l.setBlock(core, ModBlocks.AIRLOCK_CORE.get().defaultBlockState(), 3);
        if (!(l.getBlockEntity(core) instanceof AirlockCoreBlockEntity c)) return null;
        c.handmade = true;
        c.setup(g);
        fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).markAllDirty();
        return c;
    }

    /** Plancher ou plafond en plateformes : ascenseur descendant ou montant. */
    public static void autoLift(ServerLevel l, AirlockCoreBlockEntity c) {
        AirlockGeo g = c.geo();
        if (g == null) return;
        for (AirlockCoreBlockEntity.Gate gt : c.gates()) if (gt.type().lift()) return;
        if (platformFace(l, g, 4)) c.installGate(l, g.faceRect(4).get(0), Direction.DOWN, GateType.LIFT_DOWN, null);
        else if (platformFace(l, g, 5)) c.installGate(l, g.faceRect(5).get(0), Direction.UP, GateType.LIFT_UP, null);
    }
}
