package fr.wecraft.rebirth.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Rendu des planètes : un cube géant texturé (pixels procéduraux) qui tourne lentement, entouré de couches
 * d'atmosphère translucides. Au-delà de la distance d'affichage, la planète est rapprochée et réduite d'autant
 * (même taille apparente) pour rester visible de très loin.
 */
public final class PlanetRenderer {
    private static final float[][] FACES = {
            // normale, puis 4 coins (sens trigonométrique vu de l'extérieur)
            {0, 1, 0, -1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1},
            {0, -1, 0, -1, -1, -1, 1, -1, -1, 1, -1, 1, -1, -1, 1},
            {0, 0, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1, -1},
            {0, 0, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1},
            {1, 0, 0, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1},
            {-1, 0, 0, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1},
    };
    private static final Vec3 LIGHT = new Vec3(0.45, 0.7, 0.55).normalize();
    /** Direction de l'étoile la plus proche pour la planète en cours de dessin. */
    private static Vec3 light = LIGHT;
    /** Part de lumière reçue (1 = plein soleil, moins pendant une éclipse). */
    private static double eclipse = 1.0;

    static int quality() {
        return RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.PLANET_QUALITY.get() : 1;
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PlanetRenderer::onRender);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ClientPlanets.clear();
            PlanetTextures.clear();
        });
    }

    private static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        PlanetsPayload data = ClientPlanets.current;
        if (mc.level == null || data.planets().isEmpty() || !mc.level.dimension().location().toString().equals(data.dimension())) return;
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = fr.wecraft.rebirth.nav.NavClock.at(mc.level.getGameTime() + partial);
        double maxD = Math.max(96, mc.gameRenderer.getDepthFar() * 0.7);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // Pas de brouillard sur les planètes : elles sont bien au-delà de la distance d'affichage
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(1.0e6f);
        RenderSystem.setShaderFogEnd(2.0e6f);
        // Meridian mobile : l'univers se déplace et tourne autour du vaisseau
        boolean framed = data.framed() && ClientShipPose.ready();
        float shipYawDeg = framed ? (float) Math.toDegrees(ClientShipPose.yaw(partial)) : 0f;
        // Étoiles du système (monde) : éclairent les planètes du côté où elles se trouvent
        java.util.List<Vec3> stars = new java.util.ArrayList<>();
        for (PlanetsPayload.Visual p : data.planets()) if ("star".equals(p.style()))
            stars.add(framed ? ClientShipPose.world(p.x(), p.y(), p.z(), partial) : new Vec3(p.x(), p.y(), p.z()));
        for (PlanetsPayload.Visual p : data.planets()) {
            double[] q = p.at(time);
            Vec3 center = framed ? ClientShipPose.world(q[0], q[1], q[2], partial) : new Vec3(q[0], q[1], q[2]);
            Vec3 sunDir = LIGHT;
            double best = Double.MAX_VALUE;
            for (Vec3 st : stars) { double d = st.distanceToSqr(center); if (d < best && d > 1) { best = d; sunDir = st.subtract(center).normalize(); } }
            light = sunDir;
            // Éclipse : un autre astre entre cette planète et son étoile lui fait de l'ombre
            eclipse = 1.0;
            if (!"star".equals(p.style()) && best < Double.MAX_VALUE) {
                double dist = Math.sqrt(best);
                for (PlanetsPayload.Visual o : data.planets()) {
                    if (o == p || "star".equals(o.style())) continue;
                    double[] oq = o.at(time);
                    Vec3 oc = framed ? ClientShipPose.world(oq[0], oq[1], oq[2], partial) : new Vec3(oq[0], oq[1], oq[2]);
                    Vec3 to = oc.subtract(center);
                    double along = to.dot(sunDir);
                    if (along <= 0 || along >= dist) continue;
                    double perp = to.subtract(sunDir.scale(along)).length();
                    double reach = (o.size() + p.size()) * 0.5;
                    if (perp < reach) eclipse = Math.min(eclipse, 0.15 + 0.85 * Math.min(1, perp / reach) * Math.min(1, perp / reach));
                }
            }
            Vec3 rel = center.subtract(cam);
            double d = rel.length();
            double scale = d > maxD ? maxD / d : 1.0;
            double size = p.size() * scale;
            Vec3 at = rel.scale(scale);
            float angle = (float) ((time * p.spin() * 6.0 - shipYawDeg) % 360.0);

            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            drawBody(pose, buffers, p, (float) (size * 0.5), angle);
            pose.popPose();
        }
        AsteroidBelts.render(pose, buffers, cam, partial, time, framed);
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }


    /** Dessine un astre déjà placé (repère centré sur lui) : cube texturé, couronne ou atmosphère et anneau. */
    static void drawBody(PoseStack pose, MultiBufferSource.BufferSource buffers, PlanetsPayload.Visual p, float half, float angle) {
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        ResourceLocation tex = PlanetTextures.get(p.id(), p.style(), p.atmosphere());
        boolean star = "star".equals(p.style());
        cube(pose, buffers.getBuffer(RenderType.entitySolid(tex)), half, angle, true, 0xFFFFFFFF, star);
        buffers.endBatch(RenderType.entitySolid(tex));
        int rgb = p.atmosphere() & 0xFFFFFF;
        if (star) {
            // Couronne : halos lumineux qui s'additionnent
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            for (int i = 0; i < 7; i++) cube(pose, glow, half * (1.05f + 0.14f * i * i * 0.35f + 0.05f * i), angle, false, ((int) (60 / (1 + i * 0.9)) << 24) | rgb, true);
            buffers.endBatch(RenderType.lightning());
            return;
        }
        // Atmosphère : couches translucides de plus en plus fines (selon la qualité choisie)
        int q = quality();
        VertexConsumer air = buffers.getBuffer(RenderType.entityTranslucent(PlanetTextures.white()));
        int layers = q == 0 ? 0 : q == 1 ? 6 : 10;
        for (int i = 0; i < layers; i++) {
            float h = half * (1.02f + 0.022f * (i + 1) * 6f / layers * (float) (Navigation.ATMOSPHERE_MARGIN / 0.12));
            int alpha = (int) (new int[] {34, 24, 17, 12, 8, 5}[Math.min(5, i * 6 / layers)] * 6f / layers * (q == 2 ? 1.1f : 1f));
            cube(pose, air, h, angle, false, (Math.max(2, alpha) << 24) | rgb, false);
        }
        if (p.ring()) ring(pose, air, half, 0x90000000 | rgb, angle, q == 2 ? 24 : 8);
        buffers.endBatch(RenderType.entityTranslucent(PlanetTextures.white()));
        if (q == 2 && !p.rethium()) {
            // Halo : liseré lumineux additif du côté de l'étoile
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            cube(pose, glow, half * 1.16f, angle, false, (40 << 24) | rgb, false);
            buffers.endBatch(RenderType.lightning());
        }
    }

    static void setLight(Vec3 dir) { light = dir; eclipse = 1.0; }

    private static void cube(PoseStack pose, VertexConsumer vc, float half, float angleDeg, boolean textured, int argb, boolean emissive) {
        Matrix4f m = pose.last().pose();
        double rad = Math.toRadians(angleDeg);
        for (int f = 0; f < 6; f++) {
            float[] F = FACES[f];
            // Normale dans le monde (le cube tourne autour de Y) pour un éclairage fixe
            double nx = F[0] * Math.cos(rad) + F[2] * Math.sin(rad), nz = -F[0] * Math.sin(rad) + F[2] * Math.cos(rad);
            // côté jour pleinement éclairé, côté nuit très sombre (lumière d'appoint 12 %)
            double lum = emissive ? 1.0 : 0.12 + 0.88 * eclipse * Math.max(0, nx * light.x + F[1] * light.y + nz * light.z);
            int a = (argb >>> 24) & 255;
            int r = (int) (((argb >> 16) & 255) * (textured ? lum : 0.6 + 0.4 * lum));
            int g = (int) (((argb >> 8) & 255) * (textured ? lum : 0.6 + 0.4 * lum));
            int b = (int) ((argb & 255) * (textured ? lum : 0.6 + 0.4 * lum));
            for (int k = 0; k < 4; k++) {
                float x = F[3 + k * 3], y = F[4 + k * 3], z = F[5 + k * 3];
                float u = 0, v = 0;
                if (textured) {
                    float[] uv = uv(f, x * 0.5f, y * 0.5f, z * 0.5f);
                    u = uv[0];
                    v = (f + uv[1]) / 6f;
                }
                vc.addVertex(m, x * half, y * half, z * half).setColor(r, g, b, a).setUv(u, v)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), F[0], F[1], F[2]);
            }
        }
    }

    /** Coordonnées de texture d'un coin, inverses de la projection utilisée par PlanetTextures. */
    private static float[] uv(int face, float x, float y, float z) {
        return switch (face) {
            case 0 -> new float[] {x + 0.5f, z + 0.5f};
            case 1 -> new float[] {x + 0.5f, 0.5f - z};
            case 2 -> new float[] {0.5f - x, 0.5f - y};
            case 3 -> new float[] {x + 0.5f, 0.5f - y};
            case 4 -> new float[] {0.5f - z, 0.5f - y};
            default -> new float[] {z + 0.5f, 0.5f - y};
        };
    }

    /**
     * Anneau plat (carré évidé) autour de l'équateur, découpé en cases : chaque case est éclairée selon l'étoile et
     * assombrie quand elle passe dans l'ombre de la planète.
     */
    private static void ring(PoseStack pose, VertexConsumer vc, float half, int argb, float angleDeg, int cells) {
        Matrix4f m = pose.last().pose();
        float in = half * 1.35f, out = half * 2.1f;
        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        double rad = Math.toRadians(angleDeg);
        // Lumière dans le repère de la planète (qui tourne autour de Y)
        double lx = light.x * Math.cos(rad) - light.z * Math.sin(rad), lz = light.x * Math.sin(rad) + light.z * Math.cos(rad), ly = light.y;
        float step = 2 * out / cells;
        for (int i = 0; i < cells; i++) for (int j = 0; j < cells; j++) {
            float x0 = -out + i * step, z0 = -out + j * step, x1 = x0 + step, z1 = z0 + step;
            float cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
            if (Math.abs(cx) < in && Math.abs(cz) < in) continue;
            // Ombre de la planète : point derrière elle par rapport à l'étoile, à moins d'un rayon de l'axe
            double along = cx * lx + cz * lz;
            double px = cx - along * lx, py = -along * ly, pz = cz - along * lz;
            boolean shadow = along < 0 && Math.sqrt(px * px + py * py + pz * pz) < half;
            double lum = (shadow ? 0.18 : 0.55 + 0.45 * Math.abs(ly)) * eclipse;
            int rr = (int) (r * lum), gg = (int) (g * lum), bb = (int) (b * lum);
            for (int side = 0; side < 2; side++) {
                float ny = side == 0 ? 1 : -1;
                float[][] c = side == 0
                        ? new float[][] {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}}
                        : new float[][] {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
                for (float[] pt : c) {
                    vc.addVertex(m, pt[0], 0, pt[1]).setColor(rr, gg, bb, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, ny, 0);
                }
            }
        }
    }

    private PlanetRenderer() {}
}
