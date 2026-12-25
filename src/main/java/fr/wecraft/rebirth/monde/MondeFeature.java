package fr.wecraft.rebirth.monde;

import com.google.gson.JsonArray;

import fr.wecraft.rebirth.monde.terrain.Planete;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Ce qui se joue dans le décor d'un monde : nœuds, évents, gueules, cristaux mémoire, cuivres dressés… d'après la liste « deco » de sa fiche.
 * Le paysage lui-même (relief, arbres, cristaux, plantes) vient du générateur, {@link fr.wecraft.rebirth.monde.gen.Genese}.
 */
public class MondeFeature extends Feature<NoneFeatureConfiguration> {
    public MondeFeature() { super(NoneFeatureConfiguration.CODEC); }

    private WorldGenLevel l; private RandomSource r; private ChunkPos c; private Planete pl; private boolean dessus;

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> x) {
        Mondes.Monde m = Mondes.MONDES.get(x.level().getLevel().dimension().location().getPath());
        if (m == null) return false;
        MondeFeature f = new MondeFeature();   // un exemplaire par tronçon : la génération se fait sur plusieurs fils
        f.l = x.level(); f.r = x.random(); f.c = new ChunkPos(x.origin()); f.pl = Planete.de(m.id);
        for (var e : m.deco) { f.dessus = f.pl.g.forme().equals("etages") && f.r.nextInt(3) > 0; f.deco(e.getAsJsonArray()); }
        return true;
    }

    private void deco(JsonArray d) {
        String k = d.get(0).getAsString(), b = d.get(2).getAsString(); int rare = d.get(3).getAsInt();
        BlockState A = Mondes.etat(d.get(1).getAsString()), B = b.isEmpty() ? A : Mondes.etat(b);
        switch (k) {
            case "semis" -> { if (r.nextInt(1 + rare / 4) == 0) for (int i = 0; i < 2 + r.nextInt(3); i++) { BlockPos p = sol(2); if (p != null && libre(p.above())) pose(p.above(), A); } }
            case "nappe" -> { for (int i = 0; i < 3 - Math.min(2, rare / 2); i++) nappe(A, 3 + r.nextInt(3)); }
            case "noeud" -> noeud(A, B);
            case "event" -> { if (r.nextInt(1 + rare / 3) == 0) event(A, B); }
            default -> { if (r.nextInt(rare + 1) == 0) grand(k, A, B); }
        }
    }

    private void grand(String k, BlockState A, BlockState B) {
        BlockPos p = sol(4); if (p == null || !libre(p.above())) return; int x = p.getX(), y = p.getY(), z = p.getZ();
        switch (k) {
            case "aiguille" -> { double h = 7 + r.nextInt(16), R = 1.4 + h * 0.11, pen = (r.nextDouble() - 0.5) * 0.35, pe2 = (r.nextDouble() - 0.5) * 0.35; for (int i = -4; i < h; i++) { double q = R * Math.pow(1 - Math.max(0, i) / h, 0.8); disque(x + pen * Math.max(0, i), y + i, z + pe2 * Math.max(0, i), Math.max(0.4, q), i > h * 0.72 ? B : A, B, 0.1); } }
            case "racines" -> { for (int q = 0; q < 3 + r.nextInt(3); q++) { double a = r.nextDouble() * 6.28, bx = x, bz = z; for (int i = 0; i < 9 + r.nextInt(8); i++) { bx += Math.cos(a); bz += Math.sin(a); a += (r.nextDouble() - 0.5) * 0.9; int h = haut(Mth.floor(bx), Mth.floor(bz)); if (h > 2 && Math.abs(h - y) < 7) pose(new BlockPos(Mth.floor(bx), h - 1, Mth.floor(bz)), A); } } }
            case "affleurement" -> {   // un cristal mémoire au milieu d'un vieil amas de cubes, sur une butte de roche
                BlockState D = Mondes.etat("dalle_ancienne"), G = Mondes.etat("dalle_gravee"); double ph = r.nextDouble() * 6.28;
                for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) { double q = Math.hypot(dx, dz) + 1.3 * Math.sin(3 * Math.atan2(dz, dx) + ph); int s = haut(x + dx, z + dz); if (s < 0 || q > 6.6) continue; int top = q < 2.6 ? y + 1 : y + (int) Math.round(1 - (q - 2.6) * 0.35); for (int i = Math.min(s, y) - 3; i <= top; i++) { pose(new BlockPos(x + dx, i, z + dz), r.nextInt(3) == 0 ? G : D); } for (int i = 1; i <= 5; i++) if (q < 3.4) vide(new BlockPos(x + dx, top + i, z + dz)); }
                for (int q = 0, n = 6 + r.nextInt(4); q < n; q++) { double a = ph + q * 6.283 / n + (r.nextDouble() - 0.5) * 0.5, d = 4.2 + r.nextDouble() * 1.6; int c0 = 1 + r.nextInt(2) + (q % 3 == 0 ? 1 : 0), px = x + (int) Math.round(Math.cos(a) * d), pz = z + (int) Math.round(Math.sin(a) * d), h = y - 1 + r.nextInt(2); for (int i = 0; i <= c0; i++) for (int j = 0; j <= c0 + r.nextInt(2); j++) for (int k0 = 0; k0 <= c0; k0++) pose(new BlockPos(px + i - c0 / 2, h + j, pz + k0 - c0 / 2), (i + j + k0) % 4 == 0 ? G : A); }
                pose(new BlockPos(x, y + 2, z), B);
            }
            default -> {}
        }
    }

    /* ---------------- petites formes */
    private void nappe(BlockState A, int R) { BlockPos p = sol(3); if (p == null) return; for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) if (Math.hypot(dx, dz) < R - 0.4 + r.nextDouble() * 0.9) { int h = haut(p.getX() + dx, p.getZ() + dz); if (Math.abs(h - p.getY() - 1) < 4) pose(new BlockPos(p.getX() + dx, h - 1, p.getZ() + dz), A); } }
    /** Évent : un cône bas ouvert au sommet, le bloc actif au milieu, et rien au-dessus. */
    private void event(BlockState A, BlockState B) { BlockPos p = sol(3); if (p == null) return; for (int i = -2; i <= 2; i++) disque(p.getX(), p.getY() + i, p.getZ(), 3.6 - Math.max(0, i) * 0.9, B, B, 0); for (int i = -1; i <= 2; i++) pose(p.above(i), A); for (int i = 3; i < 10; i++) if (!l.getBlockState(p.above(i)).isAir() && l.getBlockState(p.above(i)).getFluidState().isEmpty()) vide(p.above(i)); }
    private void noeud(BlockState A, BlockState B) {
        int cx = Math.floorDiv(c.getMiddleBlockX(), 96), cz = Math.floorDiv(c.getMiddleBlockZ(), 96); BlockPos n = Mondes.noeud(cx, cz); if (n.getX() >> 4 != c.x || n.getZ() >> 4 != c.z) return;
        int h = haut(n.getX(), n.getZ()); BlockPos p = new BlockPos(n.getX(), Math.max(h, pl.g.mer + 2) - 1, n.getZ());
        for (int i = -4; i < 0; i++) disque(p.getX(), p.getY() + i, p.getZ(), 4.2 + i * 0.4, B, B, 0);
        disque(p.getX(), p.getY(), p.getZ(), 4.2, B, B, 0); for (int i = 1; i < 9; i++) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) vide(p.offset(dx, i, dz));
        disque(p.getX(), p.getY() + 1, p.getZ(), 2.2, B, B, 0); pose(p.above(2), A); for (Direction d : Direction.Plane.HORIZONTAL) pose(p.above(2).relative(d), A);
        for (int q = 0; q < 6; q++) { double a = q * 1.047; for (int i = 0; i < 5; i++) pose(BlockPos.containing(p.getX() + 0.5 + Math.cos(a) * (4.4 - i * i * 0.12), p.getY() + 1 + i, p.getZ() + 0.5 + Math.sin(a) * (4.4 - i * i * 0.12)), Mondes.etat("chair_de_chapeau")); }
    }

    /* ---------------- outils */
    /** Sol du tronçon, au hasard, à {@code marge} blocs du bord ; null dans le vide. */
    private BlockPos sol(int marge) { int m = Math.min(marge, 7), x = c.getMinBlockX() + m + r.nextInt(16 - 2 * m), z = c.getMinBlockZ() + m + r.nextInt(16 - 2 * m), h = pl.sol(x, z, dessus); return h < 8 ? null : new BlockPos(x, h - 1, z); }
    private int haut(int x, int z) { return dedans(x, z) ? pl.sol(x, z, dessus) : -1; }
    private boolean libre(BlockPos p) { BlockState s = l.getBlockState(p); return s.isAir() || s.canBeReplaced() || s.is(Blocks.WATER); }
    private boolean dedans(int x, int z) { return Math.abs((x >> 4) - c.x) <= 1 && Math.abs((z >> 4) - c.z) <= 1; }
    private void pose(BlockPos p, BlockState s) { if (!dedans(p.getX(), p.getZ()) || p.getY() < 6 || p.getY() > 360 || l.getBlockState(p).is(Blocks.BEDROCK)) return; l.setBlock(p, s, 2); }
    private void vide(BlockPos p) { if (dedans(p.getX(), p.getZ()) && !l.getBlockState(p).isAir()) l.setBlock(p, (p.getY() <= pl.g.mer ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2); }
    private void disque(double x, int y, double z, double R, BlockState A, BlockState B, double part) { int q = Mth.ceil(R); for (int dx = -q; dx <= q; dx++) for (int dz = -q; dz <= q; dz++) if (Math.hypot(dx, dz) <= R + 0.2) pose(BlockPos.containing(x + dx, y, z + dz), part > 0 && r.nextDouble() < part ? B : A); }
}
