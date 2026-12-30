package fr.wecraft.rebirth.client.salle;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.client.ClearTypes;
import fr.wecraft.rebirth.salle.ModuleItem;
import fr.wecraft.rebirth.salle.Salle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Aperçu d'un module préfabriqué tenu en main : emprise, entrée, machines, et les blocs qui gênent. */
public final class ClientSalle {
    private ClientSalle() {}
    private static Salle.Lieu lieu; private static String id = ""; private static boolean nue; private static long quand = -100;
    private static final List<BlockPos> GENES = new ArrayList<>(); private static int nb;

    /** Salle que monterait l'objet tenu, ou null. */
    private static String tenu(ItemStack st) { return st.getItem() instanceof ModuleItem m ? m.salle : st.getItem() instanceof fr.wecraft.rebirth.monde.CoeurItem ? fr.wecraft.rebirth.monde.CoeurItem.SALLE : null; }

    public static void apercu(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance(); var p = mc.player; if (p == null || mc.level == null) return;
        ItemStack st = tenu(p.getMainHandItem()) != null ? p.getMainHandItem() : p.getOffhandItem(); String mi = tenu(st);
        if (mi == null || !(mc.hitResult instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return;
        Salle s = Salle.de(mi); if (s == null) return;
        Salle.Lieu g = st.getItem() instanceof ModuleItem ? ModuleItem.lieu(h.getBlockPos(), h.getDirection(), p, s) : fr.wecraft.rebirth.monde.CoeurItem.lieu(h.getBlockPos(), h.getDirection(), p); boolean n = st.getItem() instanceof ModuleItem && ModuleItem.nue(st); long t = mc.level.getGameTime();
        if (!g.equals(lieu) || !id.equals(s.id) || nue != n || t - quand > 20 || t < quand) { lieu = g; id = s.id; nue = n; quand = t; chercher(mc, s, g, n); }
        boolean libre = nb == 0; float r = libre ? 0.35f : 1f, v = libre ? 0.9f : 0.55f, b = libre ? 1f : 0.25f;
        Vec3 cam = e.getCamera().getPosition(); PoseStack pose = e.getPoseStack(); pose.pushPose(); pose.translate(-cam.x, -cam.y, -cam.z);
        var buf = mc.renderBuffers().bufferSource();
        dessiner(pose, buf.getBuffer(ClearTypes.TRAITS), s, g, r, v, b, 0.42f);                                                                                     // au travers du mur, en retrait
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest(); buf.endBatch(ClearTypes.TRAITS); com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();   // NO_DEPTH_TEST ne coupe pas le test, il le laisse en l'état
        dessiner(pose, buf.getBuffer(RenderType.lines()), s, g, r, v, b, 1f); pose.popPose(); buf.endBatch(RenderType.lines());
    }
    private static void dessiner(PoseStack pose, VertexConsumer vc, Salle s, Salle.Lieu g, float r, float v, float b, float k) {
        AABB box = s.boite(g); LevelRenderer.renderLineBox(pose, vc, box.inflate(0.01), r, v, b, k); LevelRenderer.renderLineBox(pose, vc, box.deflate(1), r, v, b, 0.35f * k);
        LevelRenderer.renderLineBox(pose, vc, AABB.encapsulatingFullBlocks(g.at(-1, 0, 0), g.at(1, 2, 0)).inflate(0.02), 1f, 0.8f, 0.2f, k);                                                     // l'entrée
        for (Salle.Machine m : s.machines) LevelRenderer.renderLineBox(pose, vc, s.boite(g, m).deflate(0.05), 1f, 1f, 1f, m.bloc().spec.w() * m.bloc().spec.d() >= 6 && m.bloc().spec.h() > 2 ? 0.8f * k : 0.25f * k);
        for (BlockPos q : GENES) LevelRenderer.renderLineBox(pose, vc, new AABB(q).inflate(0.004), 1f, 0.2f, 0.2f, 0.9f * k);
    }
    private static void chercher(Minecraft mc, Salle s, Salle.Lieu g, boolean nue) {
        GENES.clear(); nb = 0; int r = s.largeur / 2;
        for (int y = s.bas; y <= s.haut; y++) for (int p = 0; p < s.profondeur; p++) for (int x = -r; x <= r; x++) {
            if (p == 0 || s.dehors(x, y, p) || nue && (p == s.profondeur - 1 || Math.abs(x) == r || y == s.bas || y == s.haut)) continue;
            BlockPos q = g.at(x, y, p); var st = mc.level.getBlockState(q);
            if (!st.isAir() && !st.canBeReplaced() && !(s.serie.equals("base") && fr.wecraft.rebirth.salle.Chantiers.terrain(mc.level, q, st))) { nb++; if (GENES.size() < 220) GENES.add(q); }
        }
    }
    /** Rappel des dimensions et du réglage, tant que le module est en main. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance(); var p = mc.player; if (p == null || mc.level == null || mc.level.getGameTime() % 20 != 0) return;
        ItemStack st = p.getMainHandItem(); String mi = tenu(st); if (mi == null) return; Salle s = Salle.de(mi); if (s == null) return;
        boolean vise = mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK;
        p.displayClientMessage(Component.literal(s.nom + " · " + s.largeur + " × " + s.hauteur() + " × " + s.profondeur + (ModuleItem.nue(st) ? " · équipement seul" : "") + (vise && nb > 0 ? p.isCreative() ? " · " + nb + " blocs seront remplacés" : " · " + nb + " blocs gênent" : "")).withStyle(vise && nb > 0 ? ChatFormatting.GOLD : ChatFormatting.AQUA), true);
    }
    /** Coupe les arcs restés en mémoire quand on quitte un monde. */
    public static void quitter() { fr.wecraft.rebirth.giant.GiantCoreBlockEntity.CHARGEES.removeIf(b -> b.getLevel() == null || b.getLevel().isClientSide); }
}
