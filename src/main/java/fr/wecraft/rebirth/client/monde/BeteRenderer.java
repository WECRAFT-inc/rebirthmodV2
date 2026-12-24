package fr.wecraft.rebirth.client.monde;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.monde.Bete;
import fr.wecraft.rebirth.monde.Mondes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Rendu des formes de vie : le maillage du kit, dont chaque groupe connaît son rôle (patte, aile, tête, queue, souffle, mâchoire,
 * roulade, tentacule). La marche suit la distance parcourue, les ailes leur propre rythme ; rien ne glisse sur le sol.
 */
public class BeteRenderer extends EntityRenderer<Bete> {
    public BeteRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public ResourceLocation getTextureLocation(Bete e) { return RebirthMod.id("textures/giant/bete.png"); }
    @Override protected float getShadowRadius(Bete e) { return e.espece().vole() || e.espece().conduite.equals("sable") ? 0 : e.getBbWidth() * 0.55f; }

    @Override
    public void render(Bete e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        Mondes.Espece s = e.espece();
        GiantMesh m = GiantMesh.get("bete_" + s.id);
        if (m == null) return;
        float t = e.tickCount + pt, corps = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), tete = Mth.wrapDegrees(Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot) - corps), haut = Mth.lerp(pt, e.xRotO, e.getXRot());
        float phase = Mth.lerp(pt, e.phaseO, e.phase), allure = Mth.lerp(pt, e.allureO, e.allure), bat = Mth.lerp(pt, e.battementO, e.battement);
        boolean vole = s.vole() || s.nage() || s.conduite.equals("sable");
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-corps));
        if (e.deathTime > 0) { float k = Math.min(1, (e.deathTime + pt) / 14f); ps.mulPose(Axis.ZP.rotationDegrees(90 * k * k)); }
        if (e.humeur() == 3) { ps.translate(0, -0.18 * s.taille, 0); ps.scale(1.06f, 0.72f, 1.06f); }   // couchée
        if (vole && !s.corps.equals("meduse")) { ps.translate(0, e.getBbHeight() * 0.4, 0); ps.mulPose(Axis.XP.rotationDegrees(haut * 0.8f)); ps.mulPose(Axis.ZP.rotationDegrees(Mth.clamp(Mth.wrapDegrees(e.yBodyRot - e.yBodyRotO) * 5, -32, 32))); ps.translate(0, -e.getBbHeight() * 0.4, 0); }
        else if (!vole) ps.translate(0, Math.abs(Math.sin(phase)) * allure * 0.06 * s.taille, 0);
        float k = s.taille / 16f;
        ps.scale(k, k, k);
        draw(m, ps, buf, light, e.hurtTime > 0 || e.deathTime > 0 ? 0xFF8078 : 0xFFFFFF, t, phase, allure, bat, Mth.clamp(tete, -60, 60), vole ? 0 : Mth.clamp(haut, -40, 40), e.humeur() == 2 ? 1 : 0, s.corps.equals("raie") ? 0.55f : 1);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    /** Dessine l'espèce dans le repère courant (px), membres animés. */
    public static void draw(GiantMesh m, PoseStack ps, MultiBufferSource buf, int light, int tint, float t, float phase, float allure, float bat, float tete, float haut, float colere, float lent) {
        for (int g = 0; g < m.groups(); g++) {
            int role = Math.round(m.role(g)); float a = m.amplitude(g), ph = m.phase(g) * Mth.TWO_PI; float[] p = m.pivot(g);
            ps.pushPose();
            if (g > 0) {
                ps.translate(p[0], p[1], p[2]);
                float r = switch (role) {
                    case 1 -> a * allure * Mth.sin(phase + ph);
                    case 2 -> a * Mth.sin(bat * (Math.abs(a) > 40 ? 9 : 2.2f * lent) + ph);
                    case 4 -> a * (0.45f + 0.55f * allure) * Mth.sin(t * 0.09f + phase * 0.5f + ph);
                    case 6 -> a > 0 && m.axis(g) == 'x' ? a * (0.15f + 0.85f * colere) * (0.6f + 0.4f * Mth.sin(t * 0.3f)) : a * Mth.sin(t * 0.08f + ph) * (0.6f + colere);
                    case 7 -> a > 0 ? Mth.wrapDegrees(phase * 57.3f * 0.6f) : 0;
                    case 8 -> a * Mth.sin(t * 0.07f + ph) * (0.6f + 0.6f * allure);
                    default -> 0;
                };
                if (role == 3) { ps.mulPose(Axis.YP.rotationDegrees(-tete * a)); ps.mulPose(Axis.XP.rotationDegrees(haut * a + 1.5f * Mth.sin(t * 0.05f))); }
                else if (role == 5) { float q = a * Mth.sin(t * 0.11f); ps.scale(1 + q, 1 - q * 0.8f, 1 + q); }
                else if (r != 0) ps.mulPose((m.axis(g) == 'x' ? Axis.XP : m.axis(g) == 'y' ? Axis.YP : Axis.ZP).rotationDegrees(r));
                ps.translate(-p[0], -p[1], -p[2]);
            }
            m.limb(ps.last(), buf, light, g, tint);
            ps.popPose();
        }
    }
}
