package fr.wecraft.rebirth.client.cameleon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.cameleon.Cameleon;
import fr.wecraft.rebirth.cameleon.CameleonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;

/** Découpe les faces du bloc montré à la forme du caméléon : mêmes textures, même teinte, au bon endroit de la face. */
public class CameleonModel extends BakedModelWrapper<BakedModel> {
    public CameleonModel(BakedModel base) { super(base); }

    public static void init(IEventBus mod) {
        mod.addListener((ModelEvent.ModifyBakingResult e) -> { Map<net.minecraft.client.resources.model.ModelResourceLocation, BakedModel> m = e.getModels(); for (Block b : Cameleon.blocs()) for (BlockState s : b.getStateDefinition().getPossibleStates()) m.computeIfPresent(BlockModelShaper.stateToModelLocation(s), (k, v) -> v instanceof CameleonModel ? v : new CameleonModel(v)); });
        mod.addListener((RegisterColorHandlersEvent.Block e) -> e.register((s, l, p, i) -> { BlockState m = l == null || p == null ? null : Cameleon.matiere(l, p); return m == null ? -1 : Minecraft.getInstance().getBlockColors().getColor(m, l, p, i); }, Cameleon.blocs()));
    }

    @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) { if (d.has(CameleonBlockEntity.MATIERE)) return d; BlockState m = Cameleon.matiere(l, p); return m == null ? d : ModelData.builder().with(CameleonBlockEntity.MATIERE, m).build(); }
    @Override public ChunkRenderTypeSet getRenderTypes(BlockState s, RandomSource r, ModelData d) { BlockState m = d.get(CameleonBlockEntity.MATIERE); return m == null ? ChunkRenderTypeSet.of(RenderType.solid()) : modele(m).getRenderTypes(m, r, ModelData.EMPTY); }
    @Override public TextureAtlasSprite getParticleIcon(ModelData d) { BlockState m = d.get(CameleonBlockEntity.MATIERE); return m == null ? super.getParticleIcon(d) : modele(m).getParticleIcon(ModelData.EMPTY); }
    private static BakedModel modele(BlockState s) { return Minecraft.getInstance().getBlockRenderer().getBlockModel(s); }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction side, RandomSource r, ModelData d, @Nullable RenderType t) {
        if (s == null) return super.getQuads(null, side, r, d, t);
        BlockState m = d.get(CameleonBlockEntity.MATIERE); List<BakedQuad> out = new ArrayList<>(); boolean pente = s.getBlock() instanceof Cameleon.Forme f && f.genre.equals("pente");
        for (Direction dir : Direction.values()) {
            if (side != null && side != dir) continue;
            List<BakedQuad> faces = m == null ? t == null || t == RenderType.solid() ? originalModel.getQuads(s, dir, r, ModelData.EMPTY, null) : List.of() : modele(m).getQuads(m, dir, r, ModelData.EMPTY, t); if (faces.isEmpty()) continue;
            if (pente) { pente(out, s, dir, side, faces); continue; }
            for (AABB b : s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
                boolean bord = bord(b, dir); if (bord != (side != null)) continue;
                for (BakedQuad q : faces) decouper(out, q, dir, b);
            }
        }
        return out;
    }
    private static boolean bord(AABB b, Direction d) { return switch (d) { case DOWN -> b.minY < 1e-4; case UP -> b.maxY > 1 - 1e-4; case NORTH -> b.minZ < 1e-4; case SOUTH -> b.maxZ > 1 - 1e-4; case WEST -> b.minX < 1e-4; default -> b.maxX > 1 - 1e-4; }; }

    /** Axes d'une face : p et q sont les deux coordonnées du plan. */
    private static int ap(Direction d) { return d.getAxis() == Direction.Axis.X ? 2 : 0; }
    private static int aq(Direction d) { return d.getAxis() == Direction.Axis.Y ? 2 : 1; }
    /** Texture d'une face en fonction de la place sur elle : u = a + b·p + c·q, v de même ; puis l'étendue couverte par la face d'origine. */
    private static float[] plan(BakedQuad q, Direction d) {
        int[] v = q.getVertices(); int n = v.length / 4, ap = ap(d), aq = aq(d); float[][] c = new float[4][];
        for (int i = 0; i < 4; i++) c[i] = new float[]{Float.intBitsToFloat(v[i * n + ap]), Float.intBitsToFloat(v[i * n + aq]), Float.intBitsToFloat(v[i * n + 4]), Float.intBitsToFloat(v[i * n + 5])};
        float e1p = c[1][0] - c[0][0], e1q = c[1][1] - c[0][1], e2p = c[3][0] - c[0][0], e2q = c[3][1] - c[0][1], det = e1p * e2q - e1q * e2p; if (Math.abs(det) < 1e-6) return null;
        float[] r = new float[10]; for (int k = 0; k < 2; k++) { float d1 = c[1][2 + k] - c[0][2 + k], d2 = c[3][2 + k] - c[0][2 + k], bp = (d1 * e2q - d2 * e1q) / det, bq = (d2 * e1p - d1 * e2p) / det; r[k * 3] = c[0][2 + k] - bp * c[0][0] - bq * c[0][1]; r[k * 3 + 1] = bp; r[k * 3 + 2] = bq; }
        r[6] = r[7] = 9; r[8] = r[9] = -9; for (float[] w : c) { r[6] = Math.min(r[6], w[0]); r[7] = Math.min(r[7], w[1]); r[8] = Math.max(r[8], w[0]); r[9] = Math.max(r[9], w[1]); } return r;
    }
    private static void decouper(List<BakedQuad> out, BakedQuad q, Direction d, AABB b) {
        float[] P = plan(q, d); if (P == null) return; double[] lo = {b.minX, b.minY, b.minZ}, hi = {b.maxX, b.maxY, b.maxZ}; int ap = ap(d), aq = aq(d), an = d.getAxis().ordinal();
        double p0 = Math.max(lo[ap], P[6]), p1 = Math.min(hi[ap], P[8]), q0 = Math.max(lo[aq], P[7]), q1 = Math.min(hi[aq], P[9]); if (p1 - p0 < 1e-4 || q1 - q0 < 1e-4) return; double n = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? hi[an] : lo[an];
        double[][] c = {{p0, q0}, {p1, q0}, {p1, q1}, {p0, q1}}; double[][] pts = new double[4][3]; for (int i = 0; i < 4; i++) { pts[i][ap] = c[i][0]; pts[i][aq] = c[i][1]; pts[i][an] = n; } face(out, q, d, P, pts, d.getStepX(), d.getStepY(), d.getStepZ());
    }
    /** Pose une face de quatre points (un triangle répète le dernier), tournée vers (nx, ny, nz), avec la texture du plan P. */
    private static void face(List<BakedQuad> out, BakedQuad q, Direction d, float[] P, double[][] t, double nx, double ny, double nz) {
        double ax = t[1][0] - t[0][0], ay = t[1][1] - t[0][1], az = t[1][2] - t[0][2], bx = t[2][0] - t[0][0], by = t[2][1] - t[0][1], bz = t[2][2] - t[0][2]; boolean inv = (ay * bz - az * by) * nx + (az * bx - ax * bz) * ny + (ax * by - ay * bx) * nz < 0;
        QuadBakingVertexConsumer v = new QuadBakingVertexConsumer(); v.setSprite(q.getSprite()); v.setTintIndex(q.getTintIndex()); v.setDirection(d); v.setShade(q.isShade()); v.setHasAmbientOcclusion(q.hasAmbientOcclusion()); int ap = ap(d), aq = aq(d);
        for (int i = 0; i < 4; i++) { double[] w = t[inv ? 3 - i : i]; float u = (float) (P[0] + P[1] * w[ap] + P[2] * w[aq]), z = (float) (P[3] + P[4] * w[ap] + P[5] * w[aq]); v.addVertex((float) w[0], (float) w[1], (float) w[2]).setColor(-1).setUv(u, z).setNormal((float) nx, (float) ny, (float) nz).setUv2(0, 0).setOverlay(0); }
        out.add(v.bakeQuad());
    }

    /** La pente : dos plein, dessous plein, deux joues en triangle et le rampant, qui porte la texture du dessus. */
    private static void pente(List<BakedQuad> out, BlockState s, Direction dir, @Nullable Direction side, List<BakedQuad> faces) {
        Direction dos = s.getValue(Cameleon.COTE); boolean haut = s.getValue(Cameleon.MOITIE) == Half.TOP; Direction base = haut ? Direction.UP : Direction.DOWN, ramp = base.getOpposite(); AABB un = new AABB(0, 0, 0, 1, 1, 1);
        if (dir == dos || dir == base) { if (side != null) for (BakedQuad q : faces) decouper(out, q, dir, un); return; }
        if (dir == dos.getOpposite()) return; double yb = haut ? 1 : 0, yh = 1 - yb;
        if (dir == ramp) { if (side != null) return; for (BakedQuad q : faces) { float[] P = plan(q, dir); if (P != null) face(out, q, dir, P, new double[][]{point(dos, 0, 0, yb), point(dos, 1, 0, yb), point(dos, 1, 1, yh), point(dos, 0, 1, yh)}, -dos.getStepX() * .7071, ramp.getStepY() * .7071, -dos.getStepZ() * .7071); } return; }
        if (side == null) return; int a = dir == dos.getClockWise() ? 1 : 0;
        for (BakedQuad q : faces) { float[] P = plan(q, dir); if (P != null) face(out, q, dir, P, new double[][]{point(dos, a, 0, yb), point(dos, a, 1, yb), point(dos, a, 1, yh), point(dos, a, 1, yh)}, dir.getStepX(), 0, dir.getStepZ()); }
    }
    /** a : de gauche (0) à droite (1) en regardant le dos ; b : de l'avant (0) au dos (1). */
    private static double[] point(Direction dos, double a, double b, double y) { Direction d = dos.getClockWise(); return new double[]{.5 + d.getStepX() * (a - .5) + dos.getStepX() * (b - .5), y, .5 + d.getStepZ() * (a - .5) + dos.getStepZ() * (b - .5)}; }
}
