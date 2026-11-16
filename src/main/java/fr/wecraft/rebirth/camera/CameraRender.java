package fr.wecraft.rebirth.camera;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Image d'une caméra, calculée sur le serveur par lancer de rayons dans les blocs (vraie texture du bloc quand un client l'a fournie, sinon couleur de carte ; ombrage
 * des faces, lumière du lieu, brouillard de distance) et les personnes présentes. 320 × 180, couleurs RVB 5-6-5,
 * contours soulignés (changement d'objet ou de face) et joints des blocs, pour que l'image reste lisible.
 */
public final class CameraRender {
    private CameraRender() {}

    public static final int W = 320, H = 180;
    static final double MAX = 40;

    /** Identifiant de ce que le dernier rayon a touché (bloc + face, entité, ciel) et sa distance. */
    private static int hitId;
    private static double hitDist;

    /** Image en RVB 5-6-5, deux octets par pixel (poids fort d'abord). */
    public static byte[] render(ServerLevel level, Vec3 eye, float yawDeg, float pitchDeg, float fovDeg, boolean space) {
        Vec3 f = Vec3.directionFromRotation(-pitchDeg, yawDeg);
        Vec3 up0 = Math.abs(f.y) > 0.98 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 r = f.cross(up0).normalize(), u = r.cross(f).normalize();
        double tx = Math.tan(Math.toRadians(fovDeg / 2)), ty = tx * H / W;
        AABB area = new AABB(eye, eye).inflate(MAX);
        List<Entity> ents = level.getEntities((Entity) null, area, e -> e.isAlive() && !e.isSpectator() && e.isPickable() || e instanceof Player);
        int[] rgb = new int[W * H], id = new int[W * H];
        float[] dist = new float[W * H];
        for (int j = 0; j < H; j++) {
            double sy = (1 - 2 * (j + 0.5) / H) * ty;
            for (int i = 0; i < W; i++) {
                double sx = (2 * (i + 0.5) / W - 1) * tx;
                Vec3 d = f.add(r.scale(sx)).add(u.scale(sy)).normalize();
                hitId = 0; hitDist = MAX;
                int k = j * W + i;
                rgb[k] = trace(level, eye, d, ents, space);
                id[k] = hitId; dist[k] = (float) hitDist;
            }
        }
        // Contours : un pixel dont un voisin montre autre chose (et qui est devant) est assombri.
        byte[] out = new byte[W * H * 2];
        for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
            int k = j * W + i, c = rgb[k];
            if (id[k] != 0) {
                boolean edge = false;
                if (i > 0 && differs(id, dist, k, k - 1)) edge = true;
                else if (i < W - 1 && differs(id, dist, k, k + 1)) edge = true;
                else if (j > 0 && differs(id, dist, k, k - W)) edge = true;
                else if (j < H - 1 && differs(id, dist, k, k + W)) edge = true;
                if (edge) c = mul(c, 0.55);
            }
            int v = ((c >> 19) & 31) << 11 | ((c >> 10) & 63) << 5 | ((c >> 3) & 31);
            out[2 * k] = (byte) (v >> 8); out[2 * k + 1] = (byte) v;
        }
        return out;
    }

    private static boolean differs(int[] id, float[] dist, int a, int b) {
        return id[a] != id[b] && dist[a] <= dist[b] + 0.35f;
    }

    private static int clamp(int v) { return v < 0 ? 0 : Math.min(255, v); }

    private static int trace(ServerLevel level, Vec3 o, Vec3 d, List<Entity> ents, boolean space) {
        // personne la plus proche sur ce rayon
        double te = MAX; Entity hitE = null; Vec3 endE = null;
        Vec3 far = o.add(d.scale(MAX));
        for (Entity e : ents) {
            var h = e.getBoundingBox().clip(o, far);
            if (h.isPresent()) { double t = h.get().distanceTo(o); if (t < te) { te = t; hitE = e; endE = h.get(); } }
        }
        // blocs (Amanatides-Woo)
        int x = (int) Math.floor(o.x), y = (int) Math.floor(o.y), z = (int) Math.floor(o.z);
        int sx = d.x > 0 ? 1 : -1, sy = d.y > 0 ? 1 : -1, sz = d.z > 0 ? 1 : -1;
        double tdx = Math.abs(1 / (d.x == 0 ? 1e-9 : d.x)), tdy = Math.abs(1 / (d.y == 0 ? 1e-9 : d.y)), tdz = Math.abs(1 / (d.z == 0 ? 1e-9 : d.z));
        double tmx = ((sx > 0 ? x + 1 - o.x : o.x - x)) * tdx, tmy = ((sy > 0 ? y + 1 - o.y : o.y - y)) * tdy, tmz = ((sz > 0 ? z + 1 - o.z : o.z - z)) * tdz;
        double tint = 0; int tintRgb = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double t = 0; int guard = 0;
        boolean first = true;
        while (t < Math.min(MAX, te) && guard++ < 160) {
            p.set(x, y, z);
            if (!first) {
                if (!level.isLoaded(p)) break;
                BlockState st = level.getBlockState(p);
                if (!st.isAir()) {
                    if (st.getFluidState().is(FluidTags.WATER)) { tint = Math.min(0.7, tint + 0.12); tintRgb = 0x2050A0; }
                    else if (st.getBlock() instanceof TransparentBlock || st.getBlock() instanceof IronBarsBlock) { tint = Math.min(0.5, tint + 0.08); tintRgb = 0x9FC8D0; }
                    else {
                        VoxelShape vs = st.getShape(level, p);
                        if (!vs.isEmpty()) {
                            var h = vs.clip(o, o.add(d.scale(MAX)), p);
                            if (h != null && h.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                                double th = h.getLocation().distanceTo(o);
                                if (th < te) { hitId = (int) (p.asLong() * 31 + h.getDirection().ordinal()) | 1; hitDist = th; return shade(level, st, p, h.getDirection(), th, tint, tintRgb, h.getLocation()); }
                            }
                        }
                    }
                }
            }
            first = false;
            if (tmx < tmy && tmx < tmz) { x += sx; t = tmx; tmx += tdx; }
            else if (tmy < tmz) { y += sy; t = tmy; tmy += tdy; }
            else { z += sz; t = tmz; tmz += tdz; }
        }
        if (hitE != null) {
            hitId = hitE.getId() * 7919 + 3; hitDist = te;
            int c;
            if (hitE instanceof Player) {
                double rel = (endE.y - hitE.getY()) / Math.max(0.1, hitE.getBbHeight());
                c = rel > 0.78 ? 0xD9A877 : rel > 0.38 ? (0x30 + (hitE.getUUID().hashCode() & 0x3F)) << 16 | (0x40 + ((hitE.getUUID().hashCode() >> 6) & 0x3F)) << 8 | (0x60 + ((hitE.getUUID().hashCode() >> 12) & 0x5F)) : 0x2A2E36;
            } else c = 0x6FAF5F;
            int light = level.getMaxLocalRawBrightness(BlockPos.containing(endE));
            return fog(mul(c, 0.25 + 0.75 * light / 15.0), te, tint, tintRgb);
        }
        if (space) {
            int hsh = (int) (d.x * 9973) * 31 + (int) (d.y * 7919) * 17 + (int) (d.z * 6007);
            return (hsh & 0x3FF) == 7 ? 0xE8EEF4 : 0x02040A;
        }
        return mix(0x6C8AA8, tintRgb, tint);
    }

    private static int shade(ServerLevel level, BlockState st, BlockPos p, Direction face, double dist, double tint, int tintRgb, Vec3 at) {
        // Vraie texture du bloc (envoyée par les clients), sinon couleur de carte.
        double fu, fv;
        switch (face.getAxis()) {
            case X -> { fu = at.z - Math.floor(at.z); fv = 1 - (at.y - Math.floor(at.y)); if (face == Direction.EAST) fu = 1 - fu; }
            case Y -> { fu = at.x - Math.floor(at.x); fv = at.z - Math.floor(at.z); }
            default -> { fu = at.x - Math.floor(at.x); fv = 1 - (at.y - Math.floor(at.y)); if (face == Direction.NORTH) fu = 1 - fu; }
        }
        int tx = CamTextures.texel(st.getBlock(), face, fu, fv);
        boolean textured = (tx >>> 24) != 0;
        int col;
        if (textured) col = tx & 0xFFFFFF;
        else {
            col = st.getMapColor(level, p).col;
            if (st.getMapColor(level, p) == MapColor.NONE || col == 0) col = 0x8A8F96;
            // léger grain par bloc : deux blocs identiques côte à côte restent distincts
            long hs = p.asLong() * 0x9E3779B97F4A7C15L;
            col = mul(col, 0.94 + ((hs >>> 59) & 7) / 7.0 * 0.12);
        }
        // joints des blocs : bord de face légèrement sombre (seulement assez près pour être vus)
        if (!textured && dist < 18) {
            double a, b;
            switch (face.getAxis()) {
                case X -> { a = at.y - Math.floor(at.y); b = at.z - Math.floor(at.z); }
                case Y -> { a = at.x - Math.floor(at.x); b = at.z - Math.floor(at.z); }
                default -> { a = at.x - Math.floor(at.x); b = at.y - Math.floor(at.y); }
            }
            double e = 0.045 + dist * 0.004;
            if (a < e || a > 1 - e || b < e || b > 1 - e) col = mul(col, 0.8);
        }
        double f = switch (face) { case UP -> 1.0; case DOWN -> 0.55; case NORTH, SOUTH -> 0.82; default -> 0.68; };
        int light = Math.max(st.getLightEmission(level, p), level.getMaxLocalRawBrightness(p.relative(face)));
        double b = f * (0.16 + 0.84 * light / 15.0);
        if (st.getLightEmission(level, p) > 8) b = Math.max(b, 1.1);
        return fog(mul(col, b), dist, tint, tintRgb);
    }

    private static int fog(int c, double dist, double tint, int tintRgb) {
        double k = Math.pow(Math.min(1, dist / MAX), 1.4) * 0.85;
        return mix(mix(c, 0x05080C, k), tintRgb, tint);
    }

    private static int mul(int c, double k) {
        return (clamp((int) (((c >> 16) & 255) * k)) << 16) | (clamp((int) (((c >> 8) & 255) * k)) << 8) | clamp((int) ((c & 255) * k));
    }

    private static int mix(int a, int b, double k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k), g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k), bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(bl);
    }
}
