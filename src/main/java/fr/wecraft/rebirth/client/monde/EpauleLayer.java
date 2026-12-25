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
 * Le petit posé sur l'épaule gauche. Chacun a sa façon de s'y tenir : assis, museau levé, à plat ventre, agrippé, blotti. Il touche
 * vraiment l'épaule (ou l'épaulière), suit le bras, se penche quand son maître court, regarde ailleurs, puis s'endort. L'ordinateur de bord,
 * lui, y projette l'espèce qu'il veut, à l'échelle de son épaule, en hologramme.
 */
public class EpauleLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final class Vu { String espece = ""; int humeur; boolean holo; float peur, joie, sommeil, elan, tour; float saut; double y; long at; }
    private static final Map<Integer, Vu> VUS = new HashMap<>();
    /** Tenue sur l'épaule : lacet, tangage (positif : le museau descend) et roulis vers la joue, en degrés ; ce qu'il s'enfonce et s'avance, en pixels ; demi-largeur de son corps. */
    private record Tenue(float lacet, float tangage, float roulis, float enfonce, float avance, float corps) {}
    private static final Tenue DEFAUT = new Tenue(18, -4, 6, 0.6f, 0, 4.5f);
    private static final Map<String, Tenue> TENUES = Map.of("faux_bourdon", new Tenue(24, 4, 6, 0.7f, 0.3f, 4.2f), "heliote", new Tenue(28, 14, 5, 0.7f, 0.8f, 4f), "lumignon", new Tenue(20, -15, 7, 0.6f, -0.4f, 4.5f), "noctule_de_verre", new Tenue(16, -6, 8, 0.5f, 0, 3f), "oreillard", new Tenue(22, -12, 7, 0.6f, -0.2f, 3.5f),
            "petit_chapelier", new Tenue(16, -4, 6, 0.4f, 0.4f, 6f), "poulpe_de_poche", new Tenue(12, -3, 4, 1.3f, 0.2f, 5f), "rainette_lotus", new Tenue(32, -6, 6, 0.4f, 0.6f, 4.7f), "fouine_des_dunes", new Tenue(8, 2, 3, 1.4f, -0.4f, 2.6f));
    private static Tenue tenue(String id) { return id.equals("luminelle") ? new Tenue(24, 8, 6, 0.8f, 0.5f, 3.6f) : TENUES.getOrDefault(id, DEFAUT); }

    public EpauleLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> p) { super(p); }

    public static void recevoir(MondePayloads.Epaule e) { if (e.espece().isEmpty()) VUS.remove(e.joueur()); else { Vu v = VUS.computeIfAbsent(e.joueur(), k -> new Vu()); v.espece = e.espece(); v.humeur = e.humeur(); v.holo = e.holo(); } }
    public static void vider() { VUS.clear(); }
    /** Captures et essais. */
    public static void montrer(int joueur, String espece, int humeur) { montrer(joueur, espece, humeur, false); }
    public static void montrer(int joueur, String espece, int humeur, boolean holo) { recevoir(new MondePayloads.Epaule(joueur, espece, humeur, holo)); }
    public static String espece(int joueur) { Vu v = VUS.get(joueur); return v == null ? "" : v.espece; }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limbSwing, float limb, float pt, float age, float yaw, float pitch) {
        Vu v = VUS.get(p.getId()); if (v == null || p.isInvisible()) return;
        Mondes.Espece e = Mondes.ESPECES.get(v.espece); GiantMesh m = e == null ? null : GiantMesh.get("bete_" + v.espece); if (m == null) return;
        // humeurs lissées, au rythme de l'image
        long now = System.nanoTime(); float dt = v.at == 0 ? 0 : Math.min(0.1f, (now - v.at) / 1e9f); v.at = now; float k = 1 - (float) Math.exp(-dt * 5);
        v.peur += ((v.humeur == 1 ? 1 : 0) - v.peur) * k; v.joie += ((v.humeur == 2 ? 1 : 0) - v.joie) * k; v.sommeil += ((v.humeur == 3 ? 1 : 0) - v.sommeil) * k * 0.5f; v.elan += (limb - v.elan) * k * 0.6f; v.tour += (Mth.clamp(Mth.wrapDegrees(p.yBodyRot - p.yBodyRotO), -20, 20) - v.tour) * k * 0.7f;
        double y = Mth.lerp(pt, p.yOld, p.getY()), vy = dt > 0 ? (y - v.y) / dt : 0; v.y = y; v.saut += (Mth.clamp((float) -vy * 0.010f, -0.02f, 0.13f) - v.saut) * Math.min(1, k * 1.6f);   // il décolle un peu quand on tombe
        var casque = p.getItemBySlot(EquipmentSlot.HEAD); var buste = p.getItemBySlot(EquipmentSlot.CHEST); boolean longue = v.espece.equals("fouine_des_dunes"); float t = age; Tenue w = tenue(v.espece);
        float joue = SuitKind.of(casque) != null ? 7.2f : casque.isEmpty() ? 4.2f : 5.1f, dessus = SuitKind.of(buste) != null ? 1.1f : buste.isEmpty() ? 0.4f : 0.9f;       // pixels : flanc de la tête, haut de l'épaule
        float ech = e.taille * 0.74f, corps = w.corps * ech;
        if (!e.petit) { float[] q = m.extent(); ech = Math.min(8.5f / Math.max(1, q[1] - q[0]), 6.4f / Math.max(1, q[2])); corps = Math.min(3.4f, q[2] * ech * 0.5f); }   // une grande bête projetée tient sur l'épaule
        float nuque = longue && !v.holo && SuitKind.of(casque) == null && SuitKind.of(buste) == null ? 0.35f * (1 - v.peur) + 0.65f * v.sommeil * v.sommeil * (3 - 2 * v.sommeil) : 0;   // la fouine, elle, se met en écharpe derrière la nuque
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.mulPose(Axis.XP.rotationDegrees(180));                                                                       // haut vers le haut, museau vers l'avant
        var bras = getParentModel().leftArm; ps.translate(5 / 16f, -2 / 16f, 0); ps.mulPose(Axis.XP.rotation(Mth.clamp(bras.xRot * 0.22f, -0.22f, 0.22f) * (1 - nuque))); ps.mulPose(Axis.ZP.rotation(Mth.clamp(-bras.zRot * 0.35f, -0.25f, 0.25f) * (1 - nuque))); ps.translate(-5 / 16f, 2 / 16f, 0);   // l'épaule bouge avec le bras, lui aussi
        float pas = Math.abs(Mth.sin(limbSwing * 0.66f)) * v.elan, px = Mth.lerp(nuque, joue + corps * 0.80f, 0) / 16f, py = (dessus - w.enfonce * (e.petit ? 1 : 0) + v.sommeil * -0.25f) / 16f + v.saut + pas * 0.012f + v.joie * 0.028f * Math.abs(Mth.sin(t * 0.38f)) + (v.holo ? 0.05f + 0.012f * Mth.sin(t * 0.07f) : 0), pz = Mth.lerp(nuque, w.avance / 16f, -0.17f);
        ps.translate(px + v.peur * 0.008f * Mth.sin(t * 2.6f) - v.peur * (1 - nuque) * 0.03f, py, pz);
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(nuque, w.lacet - v.peur * (longue ? 12 : 34) - v.tour * 0.6f, 90)));
        ps.mulPose(Axis.XP.rotationDegrees((w.tangage + v.elan * 7 + v.sommeil * 6 - v.peur * 6) * (1 - nuque) + 1.6f * Mth.sin(t * 0.045f)));
        ps.mulPose(Axis.ZP.rotationDegrees((w.roulis + v.peur * 6 + v.sommeil * 4) * (1 - nuque) + Mth.clamp(v.tour * 1.1f, -14, 14) - v.elan * 4 * Mth.sin(limbSwing * 0.66f)));
        if (v.sommeil > 0.02f) ps.scale(1 + 0.05f * v.sommeil, 1 - 0.20f * v.sommeil + 0.02f * v.sommeil * Mth.sin(t * 0.06f), 1 + 0.05f * v.sommeil);
        ps.scale(1 + pas * 0.02f, 1 - pas * 0.05f - v.peur * 0.10f, 1 + pas * 0.02f);
        float s = ech / 16f; ps.scale(s, s, s);
        float regard = 38 * Mth.sin(t * 0.021f) * Mth.sin(t * 0.0137f + 1.3f) * (1 - v.sommeil) + v.joie * 12 * Mth.sin(t * 0.25f), tete = Mth.clamp(regard, -62, 62), haut = -w.tangage * 0.8f + v.sommeil * 28 - v.peur * 16 + 6 * Mth.sin(t * 0.031f);
        float ph = t * 0.02f, al = 0.06f + v.joie * 0.30f + v.elan * 0.10f, bat = t * (e.vole() ? 0.02f + v.joie * 0.12f + Math.max(0, v.saut) * 0.8f : 0.03f), lent = e.vole() ? 0.25f + v.joie + Math.max(0, v.saut) * 6 : 1;
        if (v.holo) BeteRenderer.holo(m, ps, buf, t * (1 + v.joie), ph, al, bat, tete, haut, v.peur, lent); else BeteRenderer.draw(m, ps, buf, light, 0xFFFFFF, t * (1 + v.joie), ph, al, bat, tete, haut, v.peur, lent);
        ps.popPose();
    }
}
