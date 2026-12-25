package fr.wecraft.rebirth.client.monde;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.monde.MondePayloads;
import fr.wecraft.rebirth.monde.Mondes;
import fr.wecraft.rebirth.suit.SuitKind;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Le petit posé sur l'épaule gauche : il suit le buste, regarde ailleurs que son maître, se dresse, se blottit, s'endort. Il se tient
 * au bord de la tête ou du casque, sur l'épaulière s'il y en a une. La fouine, elle, s'endort en écharpe derrière la nuque.
 */
public class EpauleLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final class Vu { String espece = ""; int humeur; float peur, joie, sommeil; float saut; double y; long at; }
    private static final Map<Integer, Vu> VUS = new HashMap<>();
    /** Demi-largeur du corps, sans les ailes ni les moustaches, en unités du modèle : ce qui sépare le petit de la joue de son maître. */
    private static final Map<String, Float> CORPS = Map.of("faux_bourdon", 4.2f, "heliote", 4f, "lumignon", 4.5f, "noctule_de_verre", 3f, "oreillard", 3.5f, "petit_chapelier", 6f, "poulpe_de_poche", 5f, "rainette_lotus", 4.7f, "fouine_des_dunes", 2.6f);

    public EpauleLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> p) { super(p); }

    public static void recevoir(MondePayloads.Epaule e) { if (e.espece().isEmpty()) VUS.remove(e.joueur()); else { Vu v = VUS.computeIfAbsent(e.joueur(), k -> new Vu()); v.espece = e.espece(); v.humeur = e.humeur(); } }
    public static void vider() { VUS.clear(); }
    /** Captures et essais. */
    public static void montrer(int joueur, String espece, int humeur) { recevoir(new MondePayloads.Epaule(joueur, espece, humeur)); }
    public static String espece(int joueur) { Vu v = VUS.get(joueur); return v == null ? "" : v.espece; }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limbSwing, float limb, float pt, float age, float yaw, float pitch) {
        Vu v = VUS.get(p.getId()); if (v == null || p.isInvisible()) return;
        Mondes.Espece e = Mondes.ESPECES.get(v.espece); GiantMesh m = e == null ? null : GiantMesh.get("bete_" + v.espece); if (m == null) return;
        // humeurs lissées, au rythme de l'image
        long now = System.nanoTime(); float dt = v.at == 0 ? 0 : Math.min(0.1f, (now - v.at) / 1e9f); v.at = now; float k = 1 - (float) Math.exp(-dt * 5);
        v.peur += ((v.humeur == 1 ? 1 : 0) - v.peur) * k; v.joie += ((v.humeur == 2 ? 1 : 0) - v.joie) * k; v.sommeil += ((v.humeur == 3 ? 1 : 0) - v.sommeil) * k * 0.5f;
        double y = Mth.lerp(pt, p.yOld, p.getY()), vy = dt > 0 ? (y - v.y) / dt : 0; v.y = y; v.saut += (Mth.clamp((float) -vy * 0.012f, -0.10f, 0.16f) - v.saut) * Math.min(1, k * 1.6f);   // il décolle un peu quand on tombe
        var tenue = p.getItemBySlot(EquipmentSlot.HEAD); var buste = p.getItemBySlot(EquipmentSlot.CHEST); boolean longue = v.espece.equals("fouine_des_dunes"); float t = age, s = e.taille * 0.80f / 16f;
        float joue = SuitKind.of(tenue) != null ? 7.35f : tenue.isEmpty() ? 4.3f : 5.2f, dessus = SuitKind.of(buste) != null ? 1.0f : buste.isEmpty() ? 0.1f : 0.9f;       // pixels : flanc de la tête, haut de l'épaule
        float nuque = longue && SuitKind.of(tenue) == null && SuitKind.of(buste) == null ? v.sommeil * v.sommeil * (3 - 2 * v.sommeil) : 0;                                 // glissée derrière la nuque pour dormir
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.mulPose(Axis.XP.rotationDegrees(180));                                                                       // haut vers le haut, museau vers l'avant
        float px = Mth.lerp(nuque, joue + CORPS.getOrDefault(v.espece, 4.5f) * e.taille * 0.68f, 0) / 16f, py = dessus / 16f + v.saut + v.joie * 0.035f * Math.abs(Mth.sin(t * 0.38f)), pz = Mth.lerp(nuque, longue ? -0.03f : 0, -0.17f);
        ps.translate(px + v.peur * 0.008f * Mth.sin(t * 2.6f) - v.peur * (1 - nuque) * 0.035f, py, pz);
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(nuque, (longue ? 6 : 14) - v.peur * (longue ? 12 : 30), 90))); ps.mulPose(Axis.ZP.rotationDegrees(-limb * 7 * Mth.sin(limbSwing * 0.66f)));
        if (v.sommeil > 0.02f) ps.scale(1 + 0.05f * v.sommeil, 1 - 0.20f * v.sommeil + 0.02f * v.sommeil * Mth.sin(t * 0.06f), 1 + 0.05f * v.sommeil);
        if (v.peur > 0.02f) ps.scale(1, 1 - 0.10f * v.peur, 1);
        ps.scale(s, s, s);
        float regard = 34 * Mth.sin(t * 0.021f) * Mth.sin(t * 0.0137f + 1.3f) * (1 - v.sommeil) + v.joie * 12 * Mth.sin(t * 0.25f), tete = Mth.clamp(regard, -62, 62), haut = v.sommeil * 28 - v.peur * 16 + 6 * Mth.sin(t * 0.031f);
        BeteRenderer.draw(m, ps, buf, light, 0xFFFFFF, t * (1 + v.joie), t * 0.02f, 0.12f + v.joie * 0.35f + limb * 0.18f, t * (e.vole() ? 0.035f + v.joie * 0.12f : 0.03f), tete, haut, v.peur, e.vole() ? 0.45f + v.joie : 1);
        ps.popPose();
    }
}
