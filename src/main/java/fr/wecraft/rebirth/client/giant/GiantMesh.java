package fr.wecraft.rebirth.client.giant;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Maillage d'une machine (assets/rebirth/giant/&lt;id&gt;.rbm, produit par tools/kit) : quadrilatères déjà placés, ombre
 * cuite dans les couleurs, parties lumineuses, vitrages et groupes animés (rotation, flottement, respiration).
 * Les faces sont rangées de la plus grande à la plus petite : de loin, on ne dessine que celles qui se voient.
 */
public final class GiantMesh {
    private static final ResourceLocation MACHINES = RebirthMod.id("textures/giant/kit.png"), SUITS = RebirthMod.id("textures/giant/armure.png"), BEASTS = RebirthMod.id("textures/giant/bete.png"), CLOTHES = RebirthMod.id("textures/giant/uniforme.png"), BLOCKS = RebirthMod.id("textures/block/kit.png"), LARGE = RebirthMod.id("textures/giant/kit_grand.png");
    private static final int V = 9, Q = V * 4 + 3;

    private static final class Part {
        float px, py, pz, speed, bob, pulse, dx, dy = 1, dz; char axis; int parent;
        /** Opaque, lumineux, vitré, vitré lumineux ; puis les mêmes, teintés à la demande (métier, grade). */
        final float[][] quads = new float[KINDS][];
        final float[][] area = new float[KINDS][];
    }
    private static final int KINDS = 8;
    private final Part[] parts;
    private final ResourceLocation texture;

    private static final Map<String, GiantMesh> CACHE = new HashMap<>();
    private static final GiantMesh NONE = new GiantMesh(new Part[0], MACHINES);

    private GiantMesh(Part[] p, ResourceLocation t) { parts = p; texture = t; }

    public static void clear() { CACHE.clear(); }

    /** null : cette machine n'a pas de maillage (ancien modèle en boîtes). */
    @Nullable
    public static GiantMesh get(String id) {
        GiantMesh m = CACHE.computeIfAbsent(id, GiantMesh::load);
        return m == NONE ? null : m;
    }

    private static GiantMesh load(String id) {
        var res = Minecraft.getInstance().getResourceManager().getResource(RebirthMod.id("giant/" + id + ".rbm"));
        if (res.isEmpty()) return NONE;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(res.get().open()))) {
            ByteBuffer b = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            int tete = b.getInt();
            if (tete != 0x324D4252 && tete != 0x334D4252 && tete != 0x344D4252) throw new IOException("en-tête inconnu");
            int groups = b.getShort() & 0xFFFF, n = b.getInt();
            Part[] ps = new Part[groups];
            for (int g = 0; g < groups; g++) {
                Part p = ps[g] = new Part();
                p.px = b.getFloat(); p.py = b.getFloat(); p.pz = b.getFloat(); p.axis = "xyz".charAt(b.get());
                p.speed = b.getFloat(); p.bob = b.getFloat(); p.pulse = b.getFloat();
                if (tete == 0x334D4252) { p.dx = b.getFloat(); p.dy = b.getFloat(); p.dz = b.getFloat(); }
                if (tete == 0x344D4252) p.parent = b.get() & 0xFF;
            }
            @SuppressWarnings("unchecked") java.util.List<float[]>[][] lists = new java.util.List[groups][KINDS];
            for (var l : lists) for (int k = 0; k < KINDS; k++) l[k] = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                int g = b.get() & 0xFF, fl = b.get(); float a = (b.get() & 0xFF) / 255f;
                float[] q = new float[Q + 1];
                q[V * 4] = b.get() / 127f; q[V * 4 + 1] = b.get() / 127f; q[V * 4 + 2] = b.get() / 127f;
                for (int v = 0; v < 4; v++) {
                    int o = v * V;
                    q[o] = b.getShort() / 64f; q[o + 1] = b.getShort() / 64f; q[o + 2] = b.getShort() / 64f;
                    q[o + 3] = (b.getShort() & 0xFFFF) / 65535f; q[o + 4] = (b.getShort() & 0xFFFF) / 65535f;
                    q[o + 5] = (b.get() & 0xFF) / 255f; q[o + 6] = (b.get() & 0xFF) / 255f; q[o + 7] = (b.get() & 0xFF) / 255f; q[o + 8] = a;
                }
                float ux = q[V * 2] - q[0], uy = q[V * 2 + 1] - q[1], uz = q[V * 2 + 2] - q[2], wx = q[V * 3] - q[V], wy = q[V * 3 + 1] - q[V + 1], wz = q[V * 3 + 2] - q[V + 2];
                float cx = uy * wz - uz * wy, cy = uz * wx - ux * wz, cz = ux * wy - uy * wx;
                q[Q] = (float) Math.sqrt(cx * cx + cy * cy + cz * cz) / 2;
                lists[g][fl & 7].add(q);
            }
            for (int g = 0; g < groups; g++) for (int k = 0; k < KINDS; k++) {
                var l = lists[g][k];
                if (l.isEmpty()) continue;
                l.sort((x, y) -> Float.compare(y[Q], x[Q]));
                float[] f = new float[l.size() * Q], ar = new float[l.size()];
                for (int i = 0; i < l.size(); i++) { System.arraycopy(l.get(i), 0, f, i * Q, Q); ar[i] = l.get(i)[Q]; }
                ps[g].quads[k] = f; ps[g].area[k] = ar;
            }
            return new GiantMesh(ps, id.startsWith("armure") ? SUITS : id.startsWith("bete") ? BEASTS : id.startsWith("uniforme") ? CLOTHES : id.startsWith("anim_") ? BLOCKS : id.startsWith("grand_") ? LARGE : MACHINES);
        } catch (Exception ex) {
            RebirthMod.LOGGER.error("Maillage de machine illisible ({}) : {}", id, ex.toString());
            return NONE;
        }
    }

    /**
     * Dessine la machine. La pose est déjà au 1/16 de bloc, façade vers +z.
     * @param on   marche, 0 à 1 (lumières, animations)
     * @param spin angle des rotors, en degrés
     * @param time horloge en ticks, pour le flottement
     * @param dist distance à la caméra, en blocs
     */
    public void render(PoseStack pose, MultiBufferSource buffers, int light, float on, float spin, float time, float dist) {
        // de loin, une face plus petite qu'environ un pixel ne vaut pas son coût
        float min = dist < 10 ? 0 : (float) Math.pow((dist - 6) * 0.045f, 2);
        for (int pass = 0; pass < 4; pass++) {
            VertexConsumer vc = null;
            for (Part p : parts) {
                float[] f = p.quads[pass];
                if (f == null) continue;
                if (vc == null) vc = buffers.getBuffer(pass < 2 ? RenderType.entityCutout(texture) : RenderType.entityTranslucent(texture));
                boolean moved = p.speed != 0 || p.bob != 0 || p.pulse != 0;
                if (moved) {
                    pose.pushPose();
                    float bob = p.bob == 0 ? 0 : p.bob * on * (float) Math.sin(time * 0.055f);
                    pose.translate(p.px + p.dx * bob, p.py + p.dy * bob, p.pz + p.dz * bob);
                    // à partir de 1000 : un va-et-vient, dont l'amplitude en degrés est ce qui dépasse
                    if (p.speed >= 1000) pose.mulPose((p.axis == 'x' ? Axis.XP : p.axis == 'y' ? Axis.YP : Axis.ZP).rotationDegrees((p.speed - 1000) * on * (float) Math.sin(time * 0.022f)));
                    else if (p.speed != 0) pose.mulPose((p.axis == 'x' ? Axis.XP : p.axis == 'y' ? Axis.YP : Axis.ZP).rotationDegrees(spin * p.speed % 360f));
                    if (p.pulse != 0) { float s = 1 + p.pulse * on * (float) Math.sin(time * 0.21f); pose.scale(s, s, s); }
                    pose.translate(-p.px, -p.py, -p.pz);
                }
                boolean glow = (pass & 1) != 0;
                float k = glow ? 0.22f + 0.78f * on : 1f;
                draw(vc, pose.last(), f, count(p.area[pass], min), glow && on > 0.05f ? LightTexture.FULL_BRIGHT : light, k, -1);
                if (moved) pose.popPose();
            }
        }
    }

    private float[] box;
    /** Encombrement au repos : bas, haut, et plus grand rayon autour de l'axe vertical. */
    public float[] extent() {
        if (box != null) return box;
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE, r = 0;
        for (Part p : parts) for (float[] f : p.quads) if (f != null) for (int i = 0; i < f.length; i += Q) for (int v = 0; v < 4; v++) { int o = i + v * V; lo = Math.min(lo, f[o + 1]); hi = Math.max(hi, f[o + 1]); r = Math.max(r, (float) Math.hypot(f[o], f[o + 2])); }
        return box = hi < lo ? new float[]{0, 1, 1} : new float[]{lo, hi, r};
    }
    public int groups() { return parts.length; }
    /** Réglages d'un groupe tels qu'écrits par le kit : pivot, axe (x, y, z), rôle ou vitesse, amplitude, phase. */
    public float[] pivot(int g) { return new float[]{parts[g].px, parts[g].py, parts[g].pz}; }
    public char axis(int g) { return parts[g].axis; }
    public float role(int g) { return parts[g].speed; }
    public float amplitude(int g) { return parts[g].bob; }
    public float phase(int g) { return parts[g].pulse; }
    /** Groupe dont celui-ci suit le mouvement (0 : le corps). */
    public int parent(int g) { return parts[g].parent; }

    public ResourceLocation texture() { return texture; }
    /** Un groupe dans un tampon choisi par l'appelant (hologramme) ; lit : lumière de chaque face. */
    public void raw(PoseStack.Pose pose, VertexConsumer vc, int group, int tint) {
        if (group < parts.length) for (int k = 0; k < KINDS; k++) if (parts[group].quads[k] != null) draw(vc, pose, parts[group].quads[k], parts[group].area[k].length, LightTexture.FULL_BRIGHT, 1f, tint);
    }

    /** Un membre d'être vivant, déjà placé par l'appelant ; toute la pièce prend la teinte (rouge quand il est blessé). */
    public void limb(PoseStack.Pose pose, MultiBufferSource buffers, int light, int group, int tint) { limb(pose, buffers, light, group, tint, 0); }
    /** min : aire en dessous de laquelle une face ne se voit plus à cette distance. */
    public void limb(PoseStack.Pose pose, MultiBufferSource buffers, int light, int group, int tint, float min) {
        for (int k = 0; k < KINDS; k++) {
            float[] f = parts[group].quads[k];
            if (f == null) continue;
            boolean glow = (k & 1) != 0;
            draw(buffers.getBuffer((k & 2) == 0 ? RenderType.entityCutout(texture) : RenderType.entityTranslucent(texture)), pose, f, count(parts[group].area[k], min), glow ? LightTexture.FULL_BRIGHT : light, 1f, tint);
        }
    }

    /** Dessine un seul groupe, sans animation (pièce de combinaison portée par un membre). tint : couleur des liserés, 0xRRGGBB. */
    public void part(PoseStack.Pose pose, MultiBufferSource buffers, int light, int group, int tint) {
        if (group >= parts.length) return;
        for (int k = 0; k < KINDS; k++) {
            float[] f = parts[group].quads[k];
            if (f == null) continue;
            boolean glow = (k & 1) != 0;
            draw(buffers.getBuffer((k & 2) == 0 ? RenderType.entityCutout(texture) : RenderType.entityTranslucent(texture)), pose, f, parts[group].area[k].length, glow ? LightTexture.FULL_BRIGHT : light, 1f, k >= 4 ? tint : -1);
        }
    }

    private static int count(float[] area, float min) {
        if (min <= 0) return area.length;
        int lo = 0, hi = area.length;
        while (lo < hi) { int m = (lo + hi) >>> 1; if (area[m] >= min) lo = m + 1; else hi = m; }
        return lo;
    }

    private static void draw(VertexConsumer vc, PoseStack.Pose p, float[] f, int n, int light, float k, int tint) {
        float kr = k * (tint >> 16 & 255) / 255f, kg = k * (tint >> 8 & 255) / 255f, kb = k * (tint & 255) / 255f;
        Matrix4f m = p.pose();
        org.joml.Matrix3f nm = p.normal();
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
        for (int i = 0; i < n; i++) {
            int o = i * Q, e = o + V * 4;
            float a = f[e], b = f[e + 1], c = f[e + 2];
            float nx = nm.m00() * a + nm.m10() * b + nm.m20() * c, ny = nm.m01() * a + nm.m11() * b + nm.m21() * c, nz = nm.m02() * a + nm.m12() * b + nm.m22() * c;
            float il = 1 / (float) Math.sqrt(Math.max(1e-8f, nx * nx + ny * ny + nz * nz)); nx *= il; ny *= il; nz *= il;
            for (int v = 0; v < 4; v++) {
                int q = o + v * V;
                float x = f[q], y = f[q + 1], z = f[q + 2];
                int col = (int) (f[q + 8] * 255) << 24 | (int) (f[q + 5] * kr * 255) << 16 | (int) (f[q + 6] * kg * 255) << 8 | (int) (f[q + 7] * kb * 255);
                vc.addVertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32,
                        col, f[q + 3], f[q + 4], OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
            }
        }
    }
}
