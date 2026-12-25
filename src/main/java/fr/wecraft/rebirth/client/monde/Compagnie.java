package fr.wecraft.rebirth.client.monde;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.client.ui.Hud;
import fr.wecraft.rebirth.monde.MondePayloads;
import fr.wecraft.rebirth.monde.Mondes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Les compagnons dans l'inventaire : une rangée de cases vivantes sous la ceinture. Un clic pose un petit sur l'épaule ou l'envoie se
 * reposer, un clic droit ouvre sa fiche. L'ordinateur de bord y choisit l'espèce qu'il projette.
 */
public final class Compagnie {
    private Compagnie() {}
    /** rang : −1 celui qui est dehors, −2 l'hologramme, sinon son rang au repos. */
    public record Petit(int rang, String espece, String nom, long depuis, boolean epaule) { public Mondes.Espece e() { return Mondes.ESPECES.get(espece); } public String appel() { return nom.isEmpty() ? e() == null ? espece : e().nom : nom; } }

    static CompoundTag fiche = new CompoundTag();
    private static int page;
    static final int CASES = 5, CASE = 32;

    public static void recevoir(CompoundTag f) { fiche = f; }
    public static void vider() { fiche = new CompoundTag(); page = 0; }
    public static boolean ia() { return fiche.getBoolean("ia"); }
    static long jours(Petit p) { return Math.max(0, (fiche.getLong("maintenant") - p.depuis) / 24000); }
    static void envoyer(String k, int i, String s) { PacketDistributor.sendToServer(new MondePayloads.Compagnie(k, i, s)); }
    static void clic(float h) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, h)); }

    /** Celui qui est dehors d'abord, puis les autres. */
    public static List<Petit> petits() {
        List<Petit> r = new ArrayList<>(); if (!fiche.getString("espece").isEmpty()) r.add(new Petit(-1, fiche.getString("espece"), fiche.getString("nom"), fiche.getLong("depuis"), fiche.getBoolean("epaule")));
        var l = fiche.getList("repos", Tag.TAG_COMPOUND); for (int i = 0; i < l.size(); i++) { CompoundTag q = l.getCompound(i); r.add(new Petit(i, q.getString("espece"), q.getString("nom"), q.getLong("depuis"), false)); } r.removeIf(q -> q.e() == null); return r;
    }
    /** Ce que la rangée montre : les siens ; pour l'ordinateur de bord, les siens puis toutes les espèces projetables. */
    static List<Petit> rangee() { List<Petit> r = petits(); if (ia()) for (var e : Mondes.ESPECES.values()) r.add(new Petit(-2, e.id, "", 0, e.id.equals(fiche.getString("holo")))); return r; }

    /* ---------------------------------------------------------------- dans l'inventaire */
    private static boolean style() { return fr.wecraft.rebirth.client.ContainerStyle.enabledPublic(); }
    /** Place de la rangée : dans notre inventaire ; sous celui d'origine ; en colonne à gauche de celui du mode créatif. */
    private static boolean colonne(AbstractContainerScreen<?> s) { return s instanceof CreativeModeInventoryScreen; }
    private static int x0(AbstractContainerScreen<?> s) { return s.getGuiLeft() + (colonne(s) ? -CASE - 10 : style() ? 130 : 0); }
    private static int y0(AbstractContainerScreen<?> s) { return s.getGuiTop() + (colonne(s) ? -18 : style() ? 150 : 182); }
    private static int cx(AbstractContainerScreen<?> s, int i) { return x0(s) + (colonne(s) ? 0 : i * (CASE + 4)); }
    private static int cy(AbstractContainerScreen<?> s, int i) { return y0(s) + (colonne(s) ? i * (CASE + 3) : 0); }
    private static int pages() { return Math.max(1, (rangee().size() + CASES - 1) / CASES); }
    /** Place à laisser aux flèches au bout du filet de titre. */
    public static int marge() { return pages() > 1 ? 36 : 0; }
    private static int survol(AbstractContainerScreen<?> s, double mx, double my) { for (int i = 0; i < CASES; i++) if (mx >= cx(s, i) && mx < cx(s, i) + CASE && my >= cy(s, i) && my < cy(s, i) + CASE) return i + page * CASES; return -1; }
    private static float fx(AbstractContainerScreen<?> s, int sens) { return colonne(s) ? x0(s) + CASE / 2f + sens * 8 : x0(s) + (sens < 0 ? 154 : 169); }
    private static float fy(AbstractContainerScreen<?> s) { return y0(s) - 8; }
    private static boolean fleche(AbstractContainerScreen<?> s, double mx, double my, int sens) { return pages() > 1 && Math.abs(mx - fx(s, sens)) < 7 && Math.abs(my - fy(s)) < 6; }

    public static void dessiner(GuiGraphics g, Font f, AbstractContainerScreen<?> s, int mx, int my) {
        page = Math.min(page, pages() - 1); List<Petit> l = rangee(); float px = Math.max(1f, Gfx.scale() * 0.4f);
        for (int i = 0; i < CASES; i++) {
            int k = i + page * CASES, cx = cx(s, i), y = cy(s, i); Petit p = k < l.size() ? l.get(k) : null; boolean dehors = p != null && (p.rang == -1 || p.epaule), h = survol(s, mx, my) == k && p != null;
            if (p == null && colonne(s)) continue;
            Hud.cell(g, cx, y, CASE, dehors); if (h) Gfx.roundRect(g, cx, y, CASE, CASE, 3, 0x305FD6E6, 0x105FD6E6);
            if (p == null) continue;
            maquette(g, p.espece, cx + 1, y + 1, CASE - 2, CASE - 2, h ? (System.currentTimeMillis() % 7200) / 20f + 24 : 24, p.rang == -2);
            if (p.rang == -1 && !p.epaule) { g.pose().pushPose(); g.pose().translate(cx + 2.5f, y + CASE - 6.5f, 200); g.pose().scale(0.5f, 0.5f, 1); Gfx.text(g, f, "au sol", 0, 0, 0xFFFFC36B, true); g.pose().popPose(); }
        }
        if (pages() > 1) for (int d : new int[]{-1, 1}) { boolean on = d < 0 ? page > 0 : page < pages() - 1, h = on && fleche(s, mx, my, d); float ax = fx(s, d), ay = fy(s); int c = !on ? 0x405FD6E6 : h ? 0xFFFFFFFF : Hud.CY; Gfx.line(g, ax - d * 2, ay - 3.5f, ax + d * 2, ay, px * 1.3f, c, c); Gfx.line(g, ax + d * 2, ay, ax - d * 2, ay + 3.5f, px * 1.3f, c, c); }
    }
    /** Infobulle, dessinée après tout le reste. */
    private static void bulle(GuiGraphics g, AbstractContainerScreen<?> s, int mx, int my) {
        int k = survol(s, mx, my); List<Petit> l = rangee(); if (k < 0 || !s.getMenu().getCarried().isEmpty()) return;
        if (k >= l.size()) { if (l.isEmpty() && !colonne(s)) g.renderTooltip(Minecraft.getInstance().font, Gfx.ui("Nourrissez un petit d'un monde vivant : il vous suivra ici."), mx, my); return; }
        Petit p = l.get(k); List<net.minecraft.network.chat.Component> t = new ArrayList<>(); t.add(Gfx.bold(p.appel())); if (!p.nom.isEmpty()) t.add(Gfx.ui(p.e().nom).withColor(0x9FB6C0));
        t.add(Gfx.ui(p.rang == -2 ? p.epaule ? "Clic : éteindre la projection" : "Clic : projeter sur l'épaule" : p.rang == -1 ? p.epaule ? "Clic : l'envoyer se reposer" : "Clic : le rappeler sur l'épaule" : "Clic : sur l'épaule").withColor(0x62E6F2)); if (p.rang != -2) t.add(Gfx.ui("Clic droit : sa fiche").withColor(0x9FB6C0));
        g.renderTooltip(Minecraft.getInstance().font, t, java.util.Optional.empty(), mx, my);
    }
    static void choisir(Petit p) {
        clic(1.15f); if (p.rang == -2) envoyer("holo", 0, p.epaule ? "" : p.espece); else if (p.rang == -1) envoyer(p.epaule ? "ranger" : "siffler", 0, ""); else envoyer("equiper", p.rang, "");
    }
    private static AbstractContainerScreen<?> ici(ScreenEvent e) {
        if (e.getScreen() instanceof InventoryScreen s) return s;
        return e.getScreen() instanceof CreativeModeInventoryScreen c && c.isInventoryOpen() && !rangee().isEmpty() ? c : null;
    }
    public static void onOuvrir(ScreenEvent.Init.Post e) { if ((e.getScreen() instanceof InventoryScreen || e.getScreen() instanceof CreativeModeInventoryScreen) && Minecraft.getInstance().getConnection() != null) envoyer("voir", 0, ""); }
    public static void onClic(ScreenEvent.MouseButtonPressed.Pre e) {
        var s = ici(e); if (s == null) return; double mx = e.getMouseX(), my = e.getMouseY();
        for (int d : new int[]{-1, 1}) if (fleche(s, mx, my, d)) { page = Math.max(0, Math.min(pages() - 1, page + d)); clic(1f); e.setCanceled(true); return; }
        int k = survol(s, mx, my); List<Petit> l = rangee(); if (k < 0) return; e.setCanceled(true); if (k >= l.size() || !s.getMenu().getCarried().isEmpty()) return;
        if (e.getButton() == 1 && l.get(k).rang != -2) { clic(1f); Minecraft.getInstance().setScreen(new CompagnonScreen(l.get(k).rang)); } else if (e.getButton() == 0) choisir(l.get(k));
    }
    public static void onMolette(ScreenEvent.MouseScrolled.Pre e) { var s = ici(e); if (s == null || survol(s, e.getMouseX(), e.getMouseY()) < 0) return; page = Math.max(0, Math.min(pages() - 1, page - (int) Math.signum(e.getScrollDeltaY()))); e.setCanceled(true); }
    public static void onRendu(ScreenEvent.Render.Post e) {
        var s = ici(e); if (s == null) return; GuiGraphics g = e.getGuiGraphics(); Font f = Minecraft.getInstance().font;
        if (colonne(s)) dessiner(g, f, s, e.getMouseX(), e.getMouseY());
        else if (!style()) { Gfx.roundRect(g, x0(s) - 6, y0(s) - 15, 188, CASE + 20, 6, 0xB00C1720, 0xC0050A0E); Hud.title(g, f, ia() ? "PROJECTION" : "COMPAGNONS", x0(s), y0(s) - 12, 0xFF9FE4EE); dessiner(g, f, s, e.getMouseX(), e.getMouseY()); }
        bulle(g, s, e.getMouseX(), e.getMouseY());
    }

    /** Maquette d'une espèce, cadrée sur ses dimensions ; holo : en projection. */
    public static void maquette(GuiGraphics g, String espece, int x, int y, int w, int h, float lacet, boolean holo) {
        var m = GiantMesh.get("bete_" + espece); var e = Mondes.ESPECES.get(espece); if (m == null || e == null) return;
        float t = (System.currentTimeMillis() % 1_000_000) / 50f; g.flush(); g.enableScissor(x, y, x + w, y + h); float[] q = m.extent(); float haut = q[1] - q[0], tour = q[2] * 2, k = Math.min(h * 0.90f / (haut * 0.97f + tour * 0.12f), w * 0.92f / tour);
        var ps = g.pose(); ps.pushPose(); ps.translate(x + w / 2f, y + h / 2f, 120); ps.scale(k, -k, k); ps.mulPose(Axis.XP.rotationDegrees(12)); ps.mulPose(Axis.YP.rotationDegrees(lacet)); ps.translate(0, -(q[0] + q[1]) / 2, 0); Lighting.setupForEntityInInventory(); RenderSystem.enableDepthTest();
        float lent = e.corps.equals("raie") ? 0.55f : 1; if (holo) BeteRenderer.holo(m, ps, g.bufferSource(), t, t * 0.05f, 0.1f, t * 0.08f, 0, 0, 0, lent); else BeteRenderer.draw(m, ps, g.bufferSource(), LightTexture.FULL_BRIGHT, 0xFFFFFF, t, t * 0.05f, 0.1f, t * 0.08f, 12 * (float) Math.sin(t * 0.03f), 0, 0, lent);
        g.flush(); Lighting.setupFor3DItems(); ps.popPose(); g.disableScissor();
    }
}
