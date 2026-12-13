package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/**
 * Ceintures d'astéroïdes des systèmes réels (ceinture principale et de Kuiper du Système solaire, disques de débris
 * d'Epsilon Eridani, Tau Ceti, Bêta Pictoris, HR 8799). Économe : seuls les rochers des cases voisines du joueur sont
 * générés (au hasard mais toujours les mêmes), en un seul lot de rendu, éclairés par l'étoile.
 */
public final class AsteroidBelts {
    private AsteroidBelts() {}

    /** Échelle du catalogue réel : rayon de jeu = UA × a^0,6 (voir tools/galaxy/construire.py). */
    private static final double AU = 72000;
    private static final double CELL = 192;

    private static final Map<String, double[][]> BELTS = Map.of(
            "Système solaire", new double[][]{{2.1, 3.3}, {32, 48}},
            "Epsilon de l'Éridan", new double[][]{{2.6, 3.1}, {18, 22}},
            "Tau de la Baleine", new double[][]{{6, 20}},
            "Bêta du Peintre", new double[][]{{20, 60}},
            "HR 8799", new double[][]{{6, 15}});

    private static double game(double au) { return AU * Math.pow(au, 0.6); }

    /** Rochers dessinés à la dernière image (auto-test) et raison d'un rendu vide. */
    public static int lastDrawn;
    public static String lastWhy = "";

    static int level() { return RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.ASTEROIDS.get() : 1; }

    /** Combien de ceintures dans le système affiché (pour l'auto-test). */
    public static int count() {
        double[][] b = BELTS.get(ClientPlanets.current.system());
        return b == null ? 0 : b.length;
    }

    public static void render(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial, double time, boolean framed) {
        lastDrawn = 0;
        int lvl = level();
        if (lvl == 0) { lastWhy = "désactivé"; return; }
        PlanetsPayload data = ClientPlanets.current;
        double[][] belts = BELTS.get(data.system());
        if (belts == null) { lastWhy = "pas de ceinture dans " + data.system(); return; }
        PlanetsPayload.Visual star = null;
        for (PlanetsPayload.Visual v : data.planets()) if ("star".equals(v.style())) { star = v; break; }
        if (star == null) return;
        // Caméra dans le repère du système (inverse de ShipFrame.toWorld)
        Vec3 c = cam;
        double yaw = 0;
        if (framed) {
            yaw = ClientShipPose.yaw(partial);
            c = ClientShipPose.ship(partial).add(fr.wecraft.rebirth.nav.ShipFrame.rotY(cam.subtract(ClientShipPose.anchor()), yaw));
        }
        double dx = c.x - star.x(), dz = c.z - star.z(), r = Math.hypot(dx, dz);
        boolean inside = false;
        for (double[] b : belts) if (r > game(b[0]) - 3 * CELL && r < game(b[1]) + 3 * CELL) inside = true;
        if (!inside) { lastWhy = "hors ceinture r=" + Math.round(r); return; }
        lastWhy = "r=" + Math.round(r);
        int span = lvl == 2 ? 3 : 2, per = lvl == 2 ? 4 : 2;
        TextureAtlasSprite[] rocks = {sprite("minecraft:block/tuff"), sprite("minecraft:block/deepslate"), sprite("minecraft:block/basalt_side"), sprite("minecraft:block/andesite")};
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
        int cx0 = (int) Math.floor(c.x / CELL), cy0 = (int) Math.floor(c.y / CELL), cz0 = (int) Math.floor(c.z / CELL);
        for (int ix = -span; ix <= span; ix++) for (int iy = -1; iy <= 1; iy++) for (int iz = -span; iz <= span; iz++) {
            int gx = cx0 + ix, gy = cy0 + iy, gz = cz0 + iz;
            double ccx = (gx + 0.5) * CELL, ccy = (gy + 0.5) * CELL, ccz = (gz + 0.5) * CELL;
            double cr = Math.hypot(ccx - star.x(), ccz - star.z());
            double dens = 0;
            for (double[] b : belts) {
                double a = game(b[0]), z = game(b[1]);
                if (cr < a || cr > z) continue;
                double u = (cr - a) / (z - a);
                double thick = 0.02 * cr;
                double vy = Math.abs(ccy - star.y()) / thick;
                dens = Math.max(dens, Math.sin(Math.PI * u) * Math.exp(-vy * vy));
            }
            if (dens < 0.05) continue;
            long seed = gx * 73856093L ^ gy * 19349663L ^ gz * 83492791L;
            int n = (int) Math.round(per * 3 * dens);
            for (int k = 0; k < n; k++) {
                double hx = hash(seed, k * 4), hy = hash(seed, k * 4 + 1), hz = hash(seed, k * 4 + 2), hs = hash(seed, k * 4 + 3);
                Vec3 p = new Vec3(gx * CELL + hx * CELL, gy * CELL + hy * CELL, gz * CELL + hz * CELL);
                Vec3 w = framed ? ClientShipPose.world(p.x, p.y, p.z, partial) : p;
                Vec3 rel = w.subtract(cam);
                if (rel.lengthSqr() > 600 * 600) continue;
                float size = (float) (2.5 + 20 * hs * hs * hs);
                lastDrawn++;
                Vec3 sun = (framed ? ClientShipPose.world(star.x(), star.y(), star.z(), partial) : new Vec3(star.x(), star.y(), star.z())).subtract(w).normalize();
                Quaternionf q = new Quaternionf().rotateXYZ((float) (hx * 6.28 + time * 0.05 * (hs - 0.5)), (float) (hy * 6.28 + time * 0.03), (float) (hz * 6.28));
                pose.pushPose();
                pose.translate(rel.x, rel.y, rel.z);
                pose.mulPose(q);
                rock(vc, pose, size, (float) (0.6 + 0.8 * hx), (float) (0.6 + 0.8 * hz), rocks[(int) (hy * 4) & 3], q, sun);
                pose.popPose();
            }
        }
        buffers.endBatch(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
    }

    private static TextureAtlasSprite sprite(String id) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ResourceLocation.parse(id));
    }

    private static double hash(long seed, int i) {
        long h = seed * 6364136223846793005L + i * 1442695040888963407L;
        h ^= (h >>> 33); h *= 0xff51afd7ed558ccdL; h ^= (h >>> 33);
        return (h >>> 11) / (double) (1L << 53);
    }

    private static final float[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}};

    /** Rocher : pavé irrégulier (étiré selon sx, sz), éclairé par l'étoile, côté nuit presque noir. */
    private static void rock(VertexConsumer vc, PoseStack pose, float s, float sx, float sz, TextureAtlasSprite sp, Quaternionf q, Vec3 sun) {
        Matrix4f m = pose.last().pose();
        float x = s * sx * 0.5f, y = s * 0.5f, z = s * sz * 0.5f;
        float[][][] f = {
                {{-x, y, -z}, {-x, y, z}, {x, y, z}, {x, y, -z}},
                {{-x, -y, -z}, {x, -y, -z}, {x, -y, z}, {-x, -y, z}},
                {{-x, -y, -z}, {-x, y, -z}, {x, y, -z}, {x, -y, -z}},
                {{-x, -y, z}, {x, -y, z}, {x, y, z}, {-x, y, z}},
                {{x, -y, -z}, {x, y, -z}, {x, y, z}, {x, -y, z}},
                {{-x, -y, -z}, {-x, -y, z}, {-x, y, z}, {-x, y, -z}}};
        float[][] uv = {{sp.getU0(), sp.getV0()}, {sp.getU0(), sp.getV1()}, {sp.getU1(), sp.getV1()}, {sp.getU1(), sp.getV0()}};
        for (int i = 0; i < 6; i++) {
            Vector3f wn = new Vector3f(N[i][0], N[i][1], N[i][2]).rotate(q);
            double lum = 0.06 + 0.94 * Math.max(0, wn.x * sun.x + wn.y * sun.y + wn.z * sun.z);
            int c = (int) (255 * lum);
            for (int k = 0; k < 4; k++)
                vc.addVertex(m, f[i][k][0], f[i][k][1], f[i][k][2]).setColor(c, c, c, 255).setUv(uv[k][0], uv[k][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), N[i][0], N[i][1], N[i][2]);
        }
    }
}
