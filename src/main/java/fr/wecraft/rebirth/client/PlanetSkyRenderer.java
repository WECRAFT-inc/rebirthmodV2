package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Ciel vu depuis la surface d'une planète : les autres planètes et les étoiles du système à leur vraie position
 * (orbites comprises), et le Meridian là où il se trouve, en maquette à sa taille apparente. Le ciel tourne avec la
 * rotation propre de la planète. Les astres restent des cubes (anneaux carrés compris).
 */
public final class PlanetSkyRenderer {
    /** Le Meridian mesure ~1 250 blocs ; sa maquette en fait 39 px (2,44 blocs). */
    private static final double SHIP_LENGTH = 1250, MODEL_LENGTH = 39 / 16.0;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(fr.wecraft.rebirth.client.monde.Geante::onRender);
        NeoForge.EVENT_BUS.addListener(PlanetSkyRenderer::onRender);
    }

    /** Planète où se trouve le joueur (dans sa dimension), ou null. */
    @javax.annotation.Nullable
    public static PlanetsPayload.Visual home() {
        Minecraft mc = Minecraft.getInstance();
        PlanetsPayload data = ClientPlanets.current;
        if (mc.level == null || data.here().isEmpty() || mc.level.dimension().location().toString().equals(data.dimension())) return null;
        for (PlanetsPayload.Visual v : data.planets()) if (v.id().equals(data.here())) return v;
        return null;
    }

    private static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        PlanetsPayload data = ClientPlanets.current;
        if (mc.level == null || data.here().isEmpty() || mc.level.dimension().location().toString().equals(data.dimension())) return;
        PlanetsPayload.Visual home = null;
        for (PlanetsPayload.Visual v : data.planets()) if (v.id().equals(data.here())) home = v;
        if (home == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = fr.wecraft.rebirth.nav.NavClock.at(mc.level.getGameTime() + partial);
        double[] h = home.at(time);
        Vec3 here = new Vec3(h[0], h[1] + home.size() / 2.0, h[2]);
        double D = Math.max(64, Math.min(600, mc.gameRenderer.getDepthFar() * 0.45));
        // de jour, les astres pâlissent dans le ciel
        float day = 1f - mc.level.getStarBrightness(partial) * 2f;
        // Matrice de vue exacte de la caméra, une seule fois (la pile reçue la contenait déjà en partie : les astres
        // montaient et descendaient avec le regard)
        PoseStack pose = new PoseStack();
        org.joml.Matrix4fStack mvs = RenderSystem.getModelViewStack();
        mvs.pushMatrix();
        mvs.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(1.0e6f);
        RenderSystem.setShaderFogEnd(2.0e6f);
        pose.pushPose();
        Vec3 sun = null;
        for (PlanetsPayload.Visual v : data.planets()) if ("star".equals(v.style())) { sun = new Vec3(v.x(), v.y(), v.z()); break; }
        // Le ciel tourne comme celui du jeu (même axe, même vitesse que le soleil), et l'étoile du système est
        // posée exactement sur le soleil : levers, couchers et planètes restent cohérents.
        pose.mulPose(Axis.YP.rotationDegrees(-90f));
        pose.mulPose(Axis.XP.rotationDegrees(mc.level.getTimeOfDay(partial) * 360f));
        if (sun != null) {
            Vec3 sd = sun.subtract(here);
            if (sd.lengthSqr() > 1e-6) {
                Vec3 n = sd.normalize();
                pose.mulPose(new org.joml.Quaternionf().rotationTo((float) n.x, (float) n.y, (float) n.z, 0f, 1f, 0f));
            }
        }
        for (PlanetsPayload.Visual v : data.planets()) {
            if (v == home) continue;
            double[] q = v.at(time);
            Vec3 rel = new Vec3(q[0], q[1], q[2]).subtract(here);
            double dist = rel.length();
            if (dist < 1) continue;
            // taille apparente conservée, avec un minimum pour rester visible
            double half = Math.max(0.6, v.size() * 0.5 * D / dist);
            if (day > 0.4f && !"star".equals(v.style()) && half < 1.2) continue;   // trop pâle en plein jour
            Vec3 at = rel.scale(D / dist);
            if (sun != null) PlanetRenderer.setLight(sun.subtract(new Vec3(q[0], q[1], q[2])).normalize());
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            PlanetRenderer.drawBody(pose, buffers, v, (float) half, (float) ((time * v.spin() * 6.0) % 360.0));
            pose.popPose();
        }
        // Le Meridian
        if (data.framed() && ClientShipPose.ready()) {
            Vec3 rel = ClientShipPose.ship(partial).subtract(here);
            double dist = rel.length();
            if (dist > 1) {
                // longueur apparente à la distance D : SHIP_LENGTH·D/dist blocs ; au moins 0,35 bloc pour rester un point visible
                double modelScale = Math.max(0.35, SHIP_LENGTH * D / dist) / MODEL_LENGTH;
                Vec3 at = rel.scale(D / dist);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                // orientation : l'avant du vaisseau suit son cap dans le système
                Vec3 f = fr.wecraft.rebirth.nav.ShipFrame.heading(ClientShipPose.forward(), ClientShipPose.yaw(partial));
                pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(-f.z, f.x))));
                pose.scale((float) modelScale, (float) modelScale, (float) modelScale);
                pose.translate(-0.5, -0.6, -0.5);
                var state = ModBlocks.MERIDIAN_MODEL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
                mc.getBlockRenderer().renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                buffers.endBatch();
                pose.popPose();
            }
        }
        pose.popPose();
        buffers.endBatch();
        mvs.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    private PlanetSkyRenderer() {}
}
