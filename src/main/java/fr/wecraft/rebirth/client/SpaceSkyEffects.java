package fr.wecraft.rebirth.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.space.ClientHyperspace;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Ciel de l'espace (effets de dimension « rebirth:space », utilisés par l'Overworld) :
 * étoiles et bande galactique, pas de nuages ni de météo ; pendant un saut, la vidéo hyperespace
 * est projetée en tunnel autour de l'axe de déplacement (centre de l'image devant, bords tout autour).
 */
public class SpaceSkyEffects extends DimensionSpecialEffects {
    public static final ResourceLocation ID = RebirthMod.id("space");

    private static final String[] FACES = {"px", "nx", "py", "ny", "pz", "nz"};
    /** Pour chaque face : normale, axe u, axe v (même convention que la génération des textures). */
    private static final int[][][] FACE_AXES = {
            {{1, 0, 0}, {0, 0, -1}, {0, -1, 0}},
            {{-1, 0, 0}, {0, 0, 1}, {0, -1, 0}},
            {{0, 1, 0}, {1, 0, 0}, {0, 0, 1}},
            {{0, -1, 0}, {1, 0, 0}, {0, 0, -1}},
            {{0, 0, 1}, {1, 0, 0}, {0, -1, 0}},
            {{0, 0, -1}, {-1, 0, 0}, {0, -1, 0}},
    };
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[6];

    static {
        for (int i = 0; i < 6; i++) TEXTURES[i] = RebirthMod.id("textures/sky/space_" + FACES[i] + ".png");
    }

    private static final float R = 100.0F;
    private static final int RINGS = 48, SEGMENTS = 64;

    public SpaceSkyEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return Vec3.ZERO;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        long ht = ClientHyperspace.elapsed();
        if (ClientHyperspace.phase(ht) != ClientHyperspace.Phase.NONE) {
            // Les étoiles s'étirent puis le tunnel prend le relais (et l'inverse à l'arrivée)
            float k = HyperspaceTunnel.intensity(ht);
            if (k < 1) renderStars(modelViewMatrix);
            HyperspaceTunnel.render(modelViewMatrix, ClientHyperspace.axis(), ht);
            if (ClientHyperspace.phase(ht) == ClientHyperspace.Phase.INTRO) HyperspacePortal.render(modelViewMatrix, ClientHyperspace.axis(), ht);
        } else {
            // Meridian mobile : le ciel étoilé tourne avec l'univers quand le vaisseau vire
            Matrix4f mv = new Matrix4f(modelViewMatrix);
            if (ClientShipPose.ready() && fr.wecraft.rebirth.nav.ClientPlanets.current.framed()) mv.rotateY((float) -ClientShipPose.yaw(partialTick));
            renderStars(mv);
        }

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void renderStars(Matrix4f mv) {
        for (int f = 0; f < 6; f++) {
            RenderSystem.setShaderTexture(0, TEXTURES[f]);
            int[][] a = FACE_AXES[f];
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            corner(b, mv, a, 0, 0);
            corner(b, mv, a, 0, 1);
            corner(b, mv, a, 1, 1);
            corner(b, mv, a, 1, 0);
            MeshData data = b.build();
            if (data != null) BufferUploader.drawWithShader(data);
        }
    }

    private static void corner(BufferBuilder b, Matrix4f mv, int[][] a, float u, float v) {
        float su = u * 2 - 1, sv = v * 2 - 1;
        float x = (a[0][0] + su * a[1][0] + sv * a[2][0]) * R;
        float y = (a[0][1] + su * a[1][1] + sv * a[2][1]) * R;
        float z = (a[0][2] + su * a[1][2] + sv * a[2][2]) * R;
        b.addVertex(mv, x, y, z).setUv(u, v);
    }

    /**
     * Sphère dont chaque point de direction d (angle θ avec l'axe, angle φ autour) reçoit le pixel de la vidéo
     * à distance θ/π · demi-diagonale du centre, dans la direction φ : on est « dans » le tunnel.
     */
    private static void renderTunnel(Matrix4f mv, Direction axisDir) {
        RenderSystem.setShaderTexture(0, HyperspaceVideo.TEXTURE);
        Vector3f axis = new Vector3f(axisDir.getStepX(), axisDir.getStepY(), axisDir.getStepZ());
        Vector3f ref = Math.abs(axis.y) > 0.9F ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        Vector3f bAx = new Vector3f(ref).cross(axis).normalize();
        Vector3f cAx = new Vector3f(axis).cross(bAx).normalize();
        // Demi-diagonale d'une image 16:9, en hauteurs d'image : sqrt((16/9 / 2)² + 0.5²)
        float halfDiag = (float) Math.sqrt((16.0 / 9.0 / 2.0) * (16.0 / 9.0 / 2.0) + 0.25);

        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < RINGS; i++) {
            float t0 = (float) Math.PI * i / RINGS, t1 = (float) Math.PI * (i + 1) / RINGS;
            for (int j = 0; j < SEGMENTS; j++) {
                float p0 = (float) (2 * Math.PI * j / SEGMENTS), p1 = (float) (2 * Math.PI * (j + 1) / SEGMENTS);
                tunnelVertex(b, mv, axis, bAx, cAx, t0, p0, halfDiag);
                tunnelVertex(b, mv, axis, bAx, cAx, t1, p0, halfDiag);
                tunnelVertex(b, mv, axis, bAx, cAx, t1, p1, halfDiag);
                tunnelVertex(b, mv, axis, bAx, cAx, t0, p1, halfDiag);
            }
        }
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
    }

    private static void tunnelVertex(BufferBuilder b, Matrix4f mv, Vector3f axis, Vector3f bAx, Vector3f cAx,
                                     float theta, float phi, float halfDiag) {
        float st = (float) Math.sin(theta), ct = (float) Math.cos(theta);
        float cp = (float) Math.cos(phi), sp = (float) Math.sin(phi);
        float x = (axis.x * ct + (bAx.x * cp + cAx.x * sp) * st) * R;
        float y = (axis.y * ct + (bAx.y * cp + cAx.y * sp) * st) * R;
        float z = (axis.z * ct + (bAx.z * cp + cAx.z * sp) * st) * R;
        // r en « hauteurs d'image » : 0 au centre, demi-diagonale (≈ 1.02) à l'arrière.
        // Pixels carrés : un même r couvre 9/16 de largeur pour 1 de hauteur.
        float r = theta / (float) Math.PI * halfDiag;
        float u = 0.5F + r * cp * (9.0F / 16.0F);
        float v = 0.5F - r * sp;
        b.addVertex(mv, x, y, z).setUv(Math.max(0, Math.min(1, u)), Math.max(0, Math.min(1, v)));
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, com.mojang.blaze3d.vertex.PoseStack poseStack,
                                double camX, double camY, double camZ, Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture,
                                     double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return true;
    }
}
