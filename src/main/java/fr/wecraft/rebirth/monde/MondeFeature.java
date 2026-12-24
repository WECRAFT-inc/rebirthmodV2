package fr.wecraft.rebirth.monde;

import com.google.gson.JsonArray;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Décor des mondes : aiguilles, arches, champignons, squelettes, orgues, temples… dessinés d'après la liste « deco » de chaque monde. */
public class MondeFeature extends Feature<NoneFeatureConfiguration> {
    public MondeFeature() { super(NoneFeatureConfiguration.CODEC); }

    private WorldGenLevel l; private RandomSource r; private ChunkPos c; private int mer;

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> x) {
        Mondes.Monde m = Mondes.MONDES.get(x.level().getLevel().dimension().location().getPath());
        if (m == null) return false;
        MondeFeature f = new MondeFeature();   // un exemplaire par tronçon : la génération se fait sur plusieurs fils
        f.l = x.level(); f.r = x.random(); f.c = new ChunkPos(x.origin()); f.mer = m.id.equals("trappist_1b") ? 0 : m.mer;
        for (var e : m.deco) f.deco(m, e.getAsJsonArray());
        return true;
    }

    private void deco(Mondes.Monde m, JsonArray d) {
        String k = d.get(0).getAsString(), b = d.get(2).getAsString(); int rare = d.get(3).getAsInt();
        BlockState A = Mondes.etat(d.get(1).getAsString()), B = b.isEmpty() ? A : Mondes.etat(b);
        switch (k) {
            case "touffes" -> { int n = Math.max(2, 26 - rare * 3); for (int i = 0; i < n; i++) plante(A); }
            case "semis" -> { if (r.nextInt(1 + rare / 4) == 0) for (int i = 0; i < 2 + r.nextInt(3); i++) { BlockPos p = sol(2); if (p != null) pose(p.above(), A); } }
            case "nappe" -> { for (int i = 0; i < 3 - Math.min(2, rare / 2); i++) nappe(A, 3 + r.nextInt(3)); }
            case "noeud" -> noeud(A, B);
            case "event" -> { if (r.nextInt(1 + rare / 3) == 0) event(A, B); }
            case "radeau" -> { if (r.nextInt(2) == 0) radeau(m, A, B); }
            default -> { if (r.nextInt(rare + 1) != 0 && !(rare == 0)) return; for (int i = 0; i < (rare == 0 ? 2 : 1); i++) grand(k, A, B); }
        }
    }

    private void grand(String k, BlockState A, BlockState B) {
        BlockPos p = sol(4); if (p == null) return; int x = p.getX(), y = p.getY(), z = p.getZ();
        switch (k) {
            case "rocher" -> boule(p, 1.4 + r.nextDouble() * 2.2, 0.75, A, B, 0.18);
            case "aiguille" -> { double h = 7 + r.nextInt(16), R = 1.4 + h * 0.11, pen = (r.nextDouble() - 0.5) * 0.35, pe2 = (r.nextDouble() - 0.5) * 0.35; for (int i = -4; i < h; i++) { double q = R * Math.pow(1 - Math.max(0, i) / h, 0.8); disque(x + pen * Math.max(0, i), y + i, z + pe2 * Math.max(0, i), Math.max(0.4, q), i > h * 0.72 ? B : A, B, 0.1); } }
            case "dalle_dressee" -> { int h = 5 + r.nextInt(9), w = 2 + r.nextInt(2); boolean ax = r.nextBoolean(); double pen = (r.nextDouble() - 0.3) * 0.3; for (int i = -3; i < h; i++) for (int j = -w; j <= w; j++) { if (i > h - 3 && Math.abs(j) == w && r.nextInt(2) == 0) continue; int o = (int) Math.round(pen * Math.max(0, i)); pose(new BlockPos(ax ? x + j : x + o, y + i, ax ? z + o : z + j), i == h - 1 || r.nextInt(14) == 0 ? B : A); } }
            case "arche" -> { double R = 6 + r.nextInt(6), a = r.nextDouble() * Math.PI, w = 1.3 + r.nextDouble() * 0.9; for (int i = 0; i <= 44; i++) { double t = Math.PI * i / 44, px = Math.cos(t) * R, py = Math.sin(t) * R * (0.9 + 0.2 * Math.sin(a)) - 2, e = w * (0.8 + 0.5 * Math.abs(Math.cos(t))); boule(BlockPos.containing(x + px * Math.cos(a), y + py, z + px * Math.sin(a)), e, 1, A, B, 0.12); } }
            case "champignon" -> {
                int h = 6 + r.nextInt(8); double R = 3 + h * 0.28 + r.nextDouble(); double inc = (r.nextDouble() - 0.5) * 0.3;
                for (int i = -2; i < h; i++) disque(x + inc * i, y + i, z, i < 1 ? 1.6 : h > 9 ? 1.2 : 0.6, A, A, 0);
                for (int i = -1; i <= 2; i++) { double q = i == -1 ? R : R * Math.sqrt(1 - Math.pow((i + 0.2) / 3.0, 2)); for (int dx = -Mth.ceil(q); dx <= q; dx++) for (int dz = -Mth.ceil(q); dz <= q; dz++) { double d = Math.hypot(dx, dz); if (d > q || i == -1 && d < q - 1.3) continue; pose(BlockPos.containing(x + inc * h + dx, y + h + i, z + dz), B); } }
                if (B.getLightEmission() == 0 && A.getLightEmission() > 0) for (int i = 0; i < 5; i++) { double a = r.nextDouble() * 6.28, q = R * 0.6; int n = 1 + r.nextInt(3); for (int j = 0; j < n; j++) pose(BlockPos.containing(x + inc * h + Math.cos(a) * q, y + h - 1 - j, z + Math.sin(a) * q), A); }
            }
            case "arbre" -> {
                int h = 8 + r.nextInt(7); double px = x, pz = z, vx = (r.nextDouble() - 0.5) * 0.5, vz = (r.nextDouble() - 0.5) * 0.5;
                for (int i = -2; i < h; i++) { disque(px, y + i, pz, i < 2 ? 1.3 : 0.6, A, A, 0); if (i > 0) { px += vx; pz += vz; vx += (r.nextDouble() - 0.5) * 0.3; vz += (r.nextDouble() - 0.5) * 0.3; vx = Mth.clamp(vx, -0.6, 0.6); vz = Mth.clamp(vz, -0.6, 0.6); } }
                boolean feuille = !(B.getBlock() instanceof MondePlante);
                for (int q = 0; q < 4; q++) { double a = q * 1.57 + r.nextDouble(); double bx = px, bz = pz, by = y + h - 2; for (int i = 0; i < 4; i++) { bx += Math.cos(a); bz += Math.sin(a); by += 0.6; pose(BlockPos.containing(bx, by, bz), A); } if (feuille) boule(BlockPos.containing(bx, by, bz), 2.1 + r.nextDouble(), 0.6, B, B, 0); }
                if (feuille) { boule(BlockPos.containing(px, y + h + 1, pz), 2.8, 0.55, B, B, 0); for (int i = 0; i < 9; i++) { BlockPos t = BlockPos.containing(px + r.nextGaussian() * 2.6, y + h - 1, pz + r.nextGaussian() * 2.6); for (int j = 0; j < 1 + r.nextInt(3); j++) if (l.getBlockState(t.below(j)).isAir() && (l.getBlockState(t.below(j - 1)) == B)) pose(t.below(j), B); } }
                else for (int i = 0; i < 24; i++) { BlockPos t = BlockPos.containing(px + r.nextGaussian() * 3, y + h + r.nextInt(3), pz + r.nextGaussian() * 3); if (l.getBlockState(t).isAir() && l.getBlockState(t.below()).is(A.getBlock())) pose(t, B); }
            }
            case "arbre_mort" -> { int h = 5 + r.nextInt(6); for (int i = -2; i < h; i++) pose(p.above(i), A); for (int q = 0; q < 3 + r.nextInt(3); q++) { double a = r.nextDouble() * 6.28, bx = x, bz = z, by = y + 2 + r.nextInt(Math.max(1, h - 2)); for (int i = 0; i < 2 + r.nextInt(3); i++) { bx += Math.cos(a); bz += Math.sin(a); by += r.nextInt(2); pose(BlockPos.containing(bx + 0.5, by, bz + 0.5), A); } } }
            case "corail" -> { for (int q = 0; q < 4 + r.nextInt(4); q++) { double a = r.nextDouble() * 6.28, bx = x, bz = z; int h = 3 + r.nextInt(8); for (int i = -1; i < h; i++) { pose(BlockPos.containing(bx, y + i, bz), A); if (i % 2 == 0 && i > 0) { bx += Math.cos(a) * 0.9; bz += Math.sin(a) * 0.9; } } } }
            case "fleur_geante" -> {
                int h = 14 + r.nextInt(14); double px = x + 0.5, pz = z + 0.5, a = r.nextDouble() * 6.28;
                for (int i = -2; i < h; i++) { disque(px, y + i, pz, i < 3 ? 1.5 : 0.9, A, A, 0); px += Math.cos(a) * 0.12 * Math.sin(i * 0.2); pz += Math.sin(a) * 0.12 * Math.sin(i * 0.2); if (i > 3 && i % 6 == 0) { double f = a + i; for (int j = 1; j < 6; j++) for (int w = -1; w <= 1; w++) if (j < 5 || w == 0) pose(BlockPos.containing(px + Math.cos(f) * j - Math.sin(f) * w, y + i + Math.min(j, 6 - j) * 0.5, pz + Math.sin(f) * j + Math.cos(f) * w), A); } }
                int np = 6 + r.nextInt(3); for (int q = 0; q < np; q++) { double f = q * 6.283 / np; for (double j = 1; j < 7; j += 0.5) for (double w = -1.6; w <= 1.6; w += 0.5) if (Math.abs(w) < 1.7 * Math.sin(j / 7 * Math.PI) + 0.3) pose(BlockPos.containing(px + Math.cos(f) * j - Math.sin(f) * w, y + h + 0.2 + Math.sin(j / 7 * 2.2) * 2.2, pz + Math.sin(f) * j + Math.cos(f) * w), B); }
                boule(BlockPos.containing(px, y + h, pz), 1.8, 0.7, Mondes.etat("prairie_haute"), A, 0.3);
            }
            case "cotes" -> { double a = r.nextDouble() * 3.14; int n = 5 + r.nextInt(4); double R = 5 + r.nextInt(4); for (int q = 0; q < n; q++) { double ox = (q - n / 2.0) * 3.2, k2 = 1 - Math.abs(q - n / 2.0) / n; for (int i = 0; i <= 26; i++) { double t = Math.PI * (0.02 + 0.40 * i / 26); for (int s = -1; s <= 1; s += 2) { double w = Math.cos(t) * R * k2 * s, h = Math.sin(t) * R * 1.4 * k2 - 2; pose(BlockPos.containing(x + Math.cos(a) * ox - Math.sin(a) * w, y + h, z + Math.sin(a) * ox + Math.cos(a) * w), A); } } } }
            case "orgues" -> { int n = 9 + r.nextInt(9); for (int q = 0; q < n; q++) { int dx = r.nextInt(7) - 3, dz = r.nextInt(7) - 3, h = 4 + r.nextInt(13) - (Math.abs(dx) + Math.abs(dz)); for (int i = -4; i < h; i++) pose(new BlockPos(x + dx, y + i, z + dz), A); } }
            case "racines" -> { for (int q = 0; q < 3 + r.nextInt(3); q++) { double a = r.nextDouble() * 6.28, bx = x, bz = z; for (int i = 0; i < 9 + r.nextInt(8); i++) { bx += Math.cos(a); bz += Math.sin(a); a += (r.nextDouble() - 0.5) * 0.9; int h = haut(Mth.floor(bx), Mth.floor(bz)); if (h > 2 && Math.abs(h - y) < 7) pose(new BlockPos(Mth.floor(bx), h - 1, Mth.floor(bz)), A); } } }
            case "temple" -> {
                BlockState D = Mondes.etat("dalle_ancienne"); for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) { int q = Math.max(Math.abs(dx), Math.abs(dz)); for (int i = -6; i <= 0; i++) pose(new BlockPos(x + dx, y + i, z + dz), D); if (q <= 4) pose(new BlockPos(x + dx, y + 1, z + dz), D); if (q <= 2) pose(new BlockPos(x + dx, y + 2, z + dz), D); for (int i = q <= 2 ? 3 : q <= 4 ? 2 : 1; i < 9; i++) vide(new BlockPos(x + dx, y + i, z + dz)); }
                for (int q = 0; q < 8; q++) { double a = q * Math.PI / 4; int px = x + (int) Math.round(Math.cos(a) * 5), pz = z + (int) Math.round(Math.sin(a) * 5), h = q % 2 == 0 ? 6 + r.nextInt(3) : 3 + r.nextInt(3); for (int i = 1; i <= h; i++) pose(new BlockPos(px, y + i, pz), A); }
                pose(new BlockPos(x, y + 3, z), B);
            }
            default -> {}
        }
    }

    /* ---------------- petites formes */
    private void nappe(BlockState A, int R) { BlockPos p = sol(3); if (p == null) return; for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) if (Math.hypot(dx, dz) < R - 0.4 + r.nextDouble() * 0.9) { int h = haut(p.getX() + dx, p.getZ() + dz); if (Math.abs(h - p.getY() - 1) < 4) pose(new BlockPos(p.getX() + dx, h - 1, p.getZ() + dz), A); } }
    private void plante(BlockState A) {
        BlockPos p = sol(1); if (p == null) return; BlockState d = l.getBlockState(p), h = l.getBlockState(p.above());
        boolean eau = h.is(Blocks.WATER); if (!h.isAir() && !(eau && A.hasProperty(MondePlante.EAU))) return;
        if (d.getBlock() instanceof MondeBloc) l.setBlock(p.above(), eau ? A.setValue(MondePlante.EAU, true) : A, 2);
    }
    /** Évent : un cône bas ouvert au sommet, le bloc actif au milieu. */
    private void event(BlockState A, BlockState B) { BlockPos p = sol(3); if (p == null) return; for (int i = -2; i <= 2; i++) disque(p.getX(), p.getY() + i, p.getZ(), 3.6 - Math.max(0, i) * 0.9, B, B, 0); for (int i = -1; i <= 2; i++) pose(p.above(i), A); for (int i = 3; i < 8; i++) if (l.getBlockState(p.above(i)).getBlock() instanceof Mondes.Vivant) vide(p.above(i)); }
    private void noeud(BlockState A, BlockState B) {
        int cx = Math.floorDiv(c.getMiddleBlockX(), 96), cz = Math.floorDiv(c.getMiddleBlockZ(), 96); BlockPos n = Mondes.noeud(cx, cz); if (n.getX() >> 4 != c.x || n.getZ() >> 4 != c.z) return;
        int h = haut(n.getX(), n.getZ()); BlockPos p = new BlockPos(n.getX(), h - 1, n.getZ());
        disque(p.getX(), p.getY(), p.getZ(), 4.2, B, B, 0); for (int i = 1; i < 7; i++) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) vide(p.offset(dx, i, dz));
        disque(p.getX(), p.getY() + 1, p.getZ(), 2.2, B, B, 0); pose(p.above(2), A); for (Direction d : Direction.Plane.HORIZONTAL) pose(p.above(2).relative(d), A);
        for (int q = 0; q < 6; q++) { double a = q * 1.047; for (int i = 0; i < 5; i++) pose(BlockPos.containing(p.getX() + 0.5 + Math.cos(a) * (4.4 - i * i * 0.12), p.getY() + 1 + i, p.getZ() + 0.5 + Math.sin(a) * (4.4 - i * i * 0.12)), Mondes.etat("chair_de_chapeau")); }
    }
    private void radeau(Mondes.Monde m, BlockState A, BlockState B) {
        int x = c.getMinBlockX() + 4 + r.nextInt(8), z = c.getMinBlockZ() + 4 + r.nextInt(8), y = m.mer - 1; if (!l.getBlockState(new BlockPos(x, y, z)).is(Blocks.WATER)) return;
        double R = 3 + r.nextInt(5); boolean dur = r.nextInt(3) == 0;
        for (int dx = (int) -R; dx <= R; dx++) for (int dz = (int) -R; dz <= R; dz++) { double d = Math.hypot(dx, dz); BlockPos q = new BlockPos(x + dx, y, z + dz); if (d < R - 0.5 + r.nextDouble() && l.getBlockState(q).is(Blocks.WATER)) { l.setBlock(q, dur && d < R * 0.6 ? B : A, 2); if (r.nextInt(7) == 0) l.setBlock(q.above(), Mondes.etat("mat_de_jonc"), 2); } }
    }

    /* ---------------- outils */
    /** Sol du tronçon, au hasard, à {@code marge} blocs du bord ; null dans le vide. */
    private BlockPos sol(int marge) { int x = c.getMinBlockX() + r.nextInt(16), z = c.getMinBlockZ() + r.nextInt(16); int h = l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z); if (l.getLevel().dimension().location().getPath().equals("kepler_22_b")) h = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z); return h < 8 ? null : new BlockPos(x, h - 1, z); }
    private int haut(int x, int z) { return dedans(x, z) ? l.getHeight(l.getLevel().dimension().location().getPath().equals("kepler_22_b") ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.OCEAN_FLOOR_WG, x, z) : -1; }
    private boolean dedans(int x, int z) { return Math.abs((x >> 4) - c.x) <= 1 && Math.abs((z >> 4) - c.z) <= 1; }
    private void pose(BlockPos p, BlockState s) { if (!dedans(p.getX(), p.getZ()) || p.getY() < 6 || p.getY() > 360 || l.getBlockState(p).is(Blocks.BEDROCK)) return; l.setBlock(p, s.getBlock() instanceof MondePlante && l.getBlockState(p).is(Blocks.WATER) ? s.setValue(MondePlante.EAU, true) : s, 2); }
    private void vide(BlockPos p) { if (dedans(p.getX(), p.getZ()) && !l.getBlockState(p).isAir()) l.setBlock(p, (p.getY() < mer ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2); }
    private void disque(double x, int y, double z, double R, BlockState A, BlockState B, double part) { int q = Mth.ceil(R); for (int dx = -q; dx <= q; dx++) for (int dz = -q; dz <= q; dz++) if (Math.hypot(dx, dz) <= R + 0.2) pose(BlockPos.containing(x + dx, y, z + dz), part > 0 && r.nextDouble() < part ? B : A); }
    private void boule(BlockPos p, double R, double ap, BlockState A, BlockState B, double part) { int q = Mth.ceil(R); for (int dx = -q; dx <= q; dx++) for (int dy = -q; dy <= q; dy++) for (int dz = -q; dz <= q; dz++) if (dx * dx + dy * dy / (ap * ap) + dz * dz <= R * R * (0.86 + r.nextDouble() * 0.24)) pose(p.offset(dx, dy, dz), part > 0 && r.nextDouble() < part ? B : A); }
}
