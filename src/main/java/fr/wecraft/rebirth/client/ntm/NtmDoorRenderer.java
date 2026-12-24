package fr.wecraft.rebirth.client.ntm;

import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.door.NtmDoorData;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Dessin d'une porte reprise de NTM Doors dans le repère de nos portes (x vers la droite, y vers le haut, z = épaisseur,
 * 0..w × 0..h × 0..1) : la case centrale NTM est posée au milieu de sa colonne, la face avant tournée vers celui qui a
 * posé la porte, puis chaque groupe du modèle suit ses mouvements (translations et rotations, en douceur).
 */
public final class NtmDoorRenderer {
    private NtmDoorRenderer() {}

    /** Porte détruite : cadre intact, pièces mobiles figées ouvertes, assombries et légèrement faussées. */
    public static void renderBroken(NtmDoorData.Decl d, int skin, int w, PoseStack pose, MultiBufferSource buffers, int light) {
        broken = true;
        try { render(d, skin, 1f, w, pose, buffers, light); } finally { broken = false; }
    }

    private static boolean broken;

    public static void render(NtmDoorData.Decl d, int skin, float progress, int w, PoseStack pose, MultiBufferSource buffers, int light) {
        ObjModel m = ObjModel.get(d.model());
        if (m.groups.isEmpty()) return;
        String skinTex = d.skins().isEmpty() ? null : d.skins().get(Math.floorMod(skin, d.skins().size()));
        pose.pushPose();
        place(d, w, pose);
        NtmKeyframes keys = NtmKeyframes.get(d.model());
        for (Map.Entry<String, List<float[][]>> g : m.groups.entrySet()) {
            String tex = d.partTextures().getOrDefault(g.getKey(), skinTex);
            if (tex == null || !shown(d, g.getKey())) continue;
            var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(RebirthMod.id("textures/ntm/doors/" + tex)));
            pose.pushPose();
            List<NtmDoorData.Anim> anims = d.anims().get(g.getKey());
            move(d, g.getKey(), progress, pose);
            int li = light;
            if (broken && (anims != null || keys.has(g.getKey()))) {
                // calciné (lumière très basse) et faussé : petit décalage propre à chaque pièce
                int hsh = g.getKey().hashCode();
                pose.translate(((hsh & 7) - 3.5f) * 0.012f, -0.04f - (hsh >>> 3 & 3) * 0.015f, ((hsh >>> 5 & 7) - 3.5f) * 0.01f);
                li = net.minecraft.client.renderer.LightTexture.pack(1, 2);
            }
            m.draw(g.getKey(), pose, vc, li, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Du repère de nos portes à celui du modèle. */
    private static void place(NtmDoorData.Decl d, int w, PoseStack pose) {
        // face avant vers le poseur : demi-tour autour de l'axe vertical du milieu de la porte
        pose.translate(w / 2f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180f));
        pose.translate(-w / 2f, 0, -0.5f);
        // copie réduite : on place le modèle comme la porte d'origine, puis on le réduit autour du milieu du bas de la porte
        NtmDoorData.Decl place = d;
        if (d.base() != null && NtmDoorData.byId(d.base()) != null) {
            place = NtmDoorData.byId(d.base());
            pose.translate(w / 2f, 0, 0.5f);
            pose.scale(d.scale(), d.scale(), d.scale());
            pose.translate(-place.w() / 2f, 0, -0.5f);
        }
        // case centrale NTM (x = 0 du modèle) : colonne -minX
        pose.translate(0.5f - place.minX(), 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(place.yaw()));
        pose.translate(place.ox(), place.oy(), place.oz());
    }

    /** Mouvement d'une pièce du modèle à cet instant de la manœuvre. */
    private static void move(NtmDoorData.Decl d, String group, float progress, PoseStack pose) {
        NtmKeyframes keys = NtmKeyframes.get(d.model());
        List<NtmDoorData.Anim> anims = d.anims().get(group);
        if (keys.has(group)) NtmKeyframes.apply(pose, keys.at(group, progress));
        else if (anims != null) for (NtmDoorData.Anim a : anims) {
            float k = a.progress(progress);
            if (!a.rotate()) pose.translate(a.x() * k, a.y() * k, a.z() * k);
            else {
                pose.translate(a.px(), a.py(), a.pz());
                pose.mulPose(new org.joml.Quaternionf().rotationAxis((float) Math.toRadians(a.angle() * k), a.x(), a.y(), a.z()));
                pose.translate(-a.px(), -a.py(), -a.pz());
            }
        }
    }

    /** Battant fermé derrière un point de la porte : pièce du modèle, faces arrière et avant (z), bords (x) à cette hauteur. */
    public record Leaf(String group, float z0, float z1, float x0, float x1) {}
    private static final Map<String, java.util.Optional<Leaf>> LEAVES = new java.util.HashMap<>();
    public static void clear() { LEAVES.clear(); }

    @javax.annotation.Nullable
    public static Leaf leaf(NtmDoorData.Decl d, int w, float x, float y) {
        return LEAVES.computeIfAbsent(d.id() + "|" + w + "|" + x + "|" + y, k -> java.util.Optional.ofNullable(find(d, w, x, y))).orElse(null);
    }

    @javax.annotation.Nullable
    private static Leaf find(NtmDoorData.Decl d, int w, float x, float y) {
        ObjModel m = ObjModel.get(d.model());
        NtmKeyframes keys = NtmKeyframes.get(d.model());
        Leaf best = null;
        for (Map.Entry<String, List<float[][]>> g : m.groups.entrySet()) {
            if (!shown(d, g.getKey()) || !keys.has(g.getKey()) && !d.anims().containsKey(g.getKey())) continue;
            PoseStack ps = new PoseStack();
            place(d, w, ps);
            move(d, g.getKey(), 0, ps);
            org.joml.Matrix4f mt = ps.last().pose();
            float z0 = 9e9f, z1 = -9e9f, x0 = 9e9f, x1 = -9e9f;
            for (float[][] f : g.getValue()) {
                org.joml.Vector3f[] v = new org.joml.Vector3f[f.length];
                for (int i = 0; i < f.length; i++) v[i] = mt.transformPosition(new org.joml.Vector3f(f[i][0], f[i][1], f[i][2]));
                float lo = 9e9f, hi = -9e9f;
                for (var p : v) { lo = Math.min(lo, p.y); hi = Math.max(hi, p.y); }
                if (lo <= y && hi >= y) for (var p : v) { x0 = Math.min(x0, p.x); x1 = Math.max(x1, p.x); }
                for (int i = 1; i + 1 < v.length; i++) {
                    org.joml.Vector3f a = v[0], b = v[i], c = v[i + 1];
                    float den = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y);
                    if (Math.abs(den) < 1e-7f) continue;
                    float s = ((b.y - c.y) * (x - c.x) + (c.x - b.x) * (y - c.y)) / den, t = ((c.y - a.y) * (x - c.x) + (a.x - c.x) * (y - c.y)) / den;
                    if (s < 0 || t < 0 || s + t > 1) continue;
                    float z = s * a.z + t * b.z + (1 - s - t) * c.z;
                    z0 = Math.min(z0, z); z1 = Math.max(z1, z);
                }
            }
            if (z1 >= z0 && (best == null || x1 - x0 > best.x1 - best.x0)) best = new Leaf(g.getKey(), z0, z1, x0, x1);
        }
        return best;
    }

    /** Emmène le repère de la porte avec un battant : ce qu'on y pose suit son mouvement. */
    public static void follow(NtmDoorData.Decl d, int w, String group, float progress, PoseStack pose) {
        PoseStack a = new PoseStack(), b = new PoseStack();
        place(d, w, a); move(d, group, progress, a);
        place(d, w, b); move(d, group, 0, b);
        pose.mulPose(new org.joml.Matrix4f(a.last().pose()).mul(new org.joml.Matrix4f(b.last().pose()).invert()));
    }

    /** Le panneau coulissant 1×2 réutilise le modèle de la porte double : seul son battant mobile est dessiné. */
    static boolean shown(NtmDoorData.Decl d, String group) {
        return !d.id().equals("qe_sliding_panel") || group.equals("Right");
    }
}
