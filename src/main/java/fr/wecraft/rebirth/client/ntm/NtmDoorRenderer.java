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
        NtmKeyframes keys = NtmKeyframes.get(d.model());
        for (Map.Entry<String, List<float[][]>> g : m.groups.entrySet()) {
            String tex = d.partTextures().getOrDefault(g.getKey(), skinTex);
            if (tex == null || !shown(d, g.getKey())) continue;
            var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(RebirthMod.id("textures/ntm/doors/" + tex)));
            pose.pushPose();
            List<NtmDoorData.Anim> anims = d.anims().get(g.getKey());
            if (keys.has(g.getKey())) NtmKeyframes.apply(pose, keys.at(g.getKey(), progress));
            else if (anims != null) for (NtmDoorData.Anim a : anims) {
                float k = a.progress(progress);
                if (!a.rotate()) pose.translate(a.x() * k, a.y() * k, a.z() * k);
                else {
                    pose.translate(a.px(), a.py(), a.pz());
                    pose.mulPose(new org.joml.Quaternionf().rotationAxis((float) Math.toRadians(a.angle() * k), a.x(), a.y(), a.z()));
                    pose.translate(-a.px(), -a.py(), -a.pz());
                }
            }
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

    /** Le panneau coulissant 1×2 réutilise le modèle de la porte double : seul son battant mobile est dessiné. */
    static boolean shown(NtmDoorData.Decl d, String group) {
        return !d.id().equals("qe_sliding_panel") || group.equals("Right");
    }
}
