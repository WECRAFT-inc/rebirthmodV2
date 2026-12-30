package fr.wecraft.rebirth.client.monde;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import fr.wecraft.rebirth.client.security.ClientSecurity;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.client.ui.Hud;
import fr.wecraft.rebirth.monde.Colonie;
import fr.wecraft.rebirth.monde.Couts;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.salle.Salle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Écran du Cœur : à gauche la colonie et son décret, au milieu les modules, à droite ce que coûte celui qu'on a choisi. */
public class ColonieScreen extends MeridianPanel {
    private static final String[][] SERIES = {{"base", "Base"}, {"dome", "Dômes"}, {"vaisseau", "Bord"}, {"machines", "Machines"}};
    private static final String[] ESS = {"vie", "feu", "froid", "mémoire"};
    private static final int[] TEINTES = {0xFF5CE69A, 0xFFF5A83A, 0xFF7FC4FF, 0xFFA88DFF};
    private static final int LIG = 20;
    private static String serie = "base", choix = "";
    private final BlockPos pos;
    private JsonObject d;
    private double defile; private int age, reste;
    private boolean nommer; private EditBox champ;
    private final List<Salle> liste = new ArrayList<>();

    public ColonieScreen(BlockPos pos, JsonObject d) { super("Cœur de colonie"); this.pos = pos; pw = 520; ph = 284; lire(d); }
    public void update(JsonObject o) { lire(o); if (!nommer) rebuildWidgets(); }
    private void lire(JsonObject o) { d = o; reste = i("reste"); tag = s("monde").isEmpty() ? "en sommeil" : s("monde") + " · jour " + i("jour"); }
    /** Captures de contrôle. */
    public static void choisir(String serie, String choix) { ColonieScreen.serie = serie; ColonieScreen.choix = choix; }

    private String s(String k) { return d.has(k) ? d.get(k).getAsString() : ""; }
    private int i(String k) { return d.has(k) ? d.get(k).getAsInt() : 0; }
    private boolean b(String k) { return d.has(k) && d.get(k).getAsBoolean(); }
    private void send(String op, String v) { JsonObject o = new JsonObject(); o.addProperty("op", "col." + op); o.addProperty("v", v); ClientSecurity.send(pos, o); }

    /* ------------------------------------------------------------ mise en place */

    private int haut() { return py + 33; }
    private int bas() { return py + ph - 12; }
    private int gw() { return Math.min(136, (pw - 28) * 29 / 100); }
    private int mx0() { return px + 14 + gw() + 16; }
    private int mw() { return (px + pw - 14 - mx0() - 14) * 50 / 100; }
    private int dx0() { return mx0() + mw() + 14; }
    private int dw() { return px + pw - 14 - dx0(); }
    private int listeHaut() { return haut() + 24; }
    private int listeBas() { return bas() - (reste > 0 ? 30 : 0); }
    private static String rayon(Salle s) { return s.id.startsWith("dome_") ? "dome" : s.serie; }
    private static String court(Salle s) { String n = s.nom.startsWith("Base : ") || s.nom.startsWith("Dôme : ") ? s.nom.substring(7) : s.nom; return Character.toUpperCase(n.charAt(0)) + n.substring(1); }

    @Override
    protected void init() {
        super.init(); champ = null; int gx = px + 14, w = gw();
        liste.clear(); for (Salle q : Salle.toutes().values()) if (rayon(q).equals(serie) && Couts.tous().containsKey(q.id)) liste.add(q);
        if (liste.stream().noneMatch(q -> q.id.equals(choix)) && !liste.isEmpty()) choix = liste.get(0).id;
        button("Panneau de la base", gx, bas() - (b("peut") ? 68 : 20), w, Style.GHOST, () -> send("panneau", "")).active = b("marche");
        if (b("peut")) {
            if (nommer) { champ = field(gx, bas() - 44, w, "Nom de la colonie", 32); champ.setValue(s("nom")); setInitialFocus(champ); button("Enregistrer", gx, bas() - 20, w, Style.SOLID, () -> { send("nom", champ.getValue()); nommer = false; rebuildWidgets(); }); }
            else {
                button("Renommer", gx, bas() - 44, w, Style.GHOST, () -> { nommer = true; rebuildWidgets(); });
                var o = button(b("ouverte") ? "Fermer la colonie" : "Déclarer ouverte", gx, bas() - 20, w, b("ouverte") ? Style.GHOST : Style.SOLID, () -> send("ouvrir", "")); o.active = b("marche");
            }
        }
        int nb = SERIES.length; int[] lt = new int[nb]; int som = 0; for (int k = 0; k < nb; k++) som += lt[k] = Gfx.width(minecraft.font, SERIES[k][1], false); int jeu = Math.max(0, mw() - 2 * nb - som) / nb;
        for (int k = 0, tx = mx0(); k < nb; tx += lt[k] + jeu + 2, k++) { String id = SERIES[k][0]; button(SERIES[k][1], tx, haut() - 4, lt[k] + jeu, Style.TAB, () -> { serie = id; defile = 0; rebuildWidgets(); }).selected(serie.equals(id)); }
        var f = button("Fabriquer", dx0(), bas() - 20, dw(), Style.SOLID, () -> send("faire", choix)); f.active = reste == 0 && minecraft.player != null && Couts.assez(minecraft.player, choix);
    }

    @Override public void tick() { super.tick(); if (reste > 0) reste--; if (++age % 40 == 0) send("voir", ""); }
    private int max() { return Math.max(0, liste.size() * LIG - (listeBas() - listeHaut())); }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) { defile = Mth.clamp(defile - sy * LIG * 2, 0, max()); return true; }
    @Override
    public boolean mouseClicked(double mx, double my, int bt) {
        if (mx >= mx0() && mx < mx0() + mw() && my >= listeHaut() && my < listeBas()) { int k = (int) ((my - listeHaut() + defile) / LIG); if (k >= 0 && k < liste.size()) { choix = liste.get(k).id; minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.3f, 0.3f)); rebuildWidgets(); return true; } }
        return super.mouseClicked(mx, my, bt);
    }

    /* ------------------------------------------------------------ dessin */

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); float fil = Math.max(1f, Gfx.scale() * 0.4f); defile = Mth.clamp(defile, 0, max());
        colonie(g, px + 14, haut(), gw());
        Gfx.line(g, mx0() - 8, haut(), mx0() - 8, bas(), fil, LINE, LINE); Gfx.line(g, dx0() - 7, haut(), dx0() - 7, bas(), fil, LINE, LINE);
        // les modules
        int x = mx0(), w = mw(), y0 = listeHaut(), y1 = listeBas(); g.enableScissor(x, y0, x + w, y1);
        for (int k = 0; k < liste.size(); k++) {
            Salle q = liste.get(k); int y = y0 + k * LIG - (int) Math.round(defile); if (y > y1 || y + LIG < y0) continue;
            boolean sel = q.id.equals(choix), vol = mx >= x && mx < x + w && my >= Math.max(y0, y) && my < Math.min(y1, y + LIG), pret = Couts.assez(minecraft.player, q.id);
            if (sel || vol) Gfx.roundRect(g, x, y + 1, w - 4, LIG - 2, 4, sel ? 0x505FD6E6 : 0x24BFE4EC, sel ? 0x305FD6E6 : 0x18BFE4EC); if (sel) Gfx.roundStroke(g, x, y + 1, w - 4, LIG - 2, 4, fil, 0xA05FD6E6);
            g.renderItem(new ItemStack(ModItems.module(q.id)), x + 3, y + 2); g.drawString(font, fit(court(q), w - 38), x + 23, y + 6, sel ? 0xFFFFFFFF : pret ? TX : MU, false);
            if (pret) Gfx.roundRect(g, x + w - 13, y + 8, 4, 4, 2, OK, OK);
        }
        g.disableScissor();
        if (max() > 0) { float hh = (y1 - y0) * (float) (y1 - y0) / (liste.size() * LIG), yy = y0 + (float) (defile / max()) * (y1 - y0 - hh); Gfx.roundRect(g, x + w - 1.5f, yy, 1.5f, hh, 0.7f, 0x905FD6E6, 0x905FD6E6); }
        if (reste > 0) { Salle q = Salle.de(s("travail")); float f = 1 - reste / (float) Math.max(1, i("total")); int y = bas() - 22; g.drawString(font, fit(q == null ? "En fabrication" : court(q), w - 32), x, y, CY, false); String t = (reste + 19) / 20 + " s"; g.drawString(font, t, x + w - 4 - font.width(t), y, MU, false); Gfx.roundRect(g, x, y + 13, w - 4, 4, 2, 0xFF0B1E27, 0xFF0B1E27); Gfx.roundRect(g, x, y + 13, Math.max(3, (w - 4) * f), 4, 2, CY, CY2); }
        module(g, dx0(), haut(), dw(), mx, my);
    }

    private void ligne(GuiGraphics g, String a, String b, int x, int y, int w, int c) { g.drawString(font, a, x, y, MU, false); g.drawString(font, b, x + w - font.width(b), y, c, false); }
    private void colonie(GuiGraphics g, int x, int y, int w) {
        boolean marche = b("marche"), ouverte = b("ouverte");
        for (var l : font.split(net.minecraft.network.chat.Component.literal(s("nom")), w)) { g.drawString(font, l, x, y, 0xFFFFFFFF, false); y += 10; }
        y += 4; pill(g, !marche ? "Endormi" : ouverte ? "Ouverte" : "Pas encore ouverte", x, y, !marche ? DIM : ouverte ? OK : AMB); y += 20;
        if (!marche) { text(g, "Il ne bat qu'à la surface d'une planète.", x, y, w, MU); return; }
        ligne(g, "Présents", String.valueOf(i("gens")), x, y, w, TX); y += 12; ligne(g, "Dôme", i("rayon") + " blocs", x, y, w, TX); y += 12;
        if (i("pose") < 100) { ligne(g, "Montage", i("pose") + " %", x, y, w, CY); y += 12; } else if (ouverte && !s("par").isEmpty()) { ligne(g, "Décrétée par", "", x, y, w, TX); y += 11; g.drawString(font, fit(s("par"), w), x, y, TX, false); y += 12; }
        if (i("alerte") > 0) { ligne(g, "Alerte", i("alerte") > 1 ? "évacuation" : "vigilance", x, y, w, i("alerte") > 1 ? RED : AMB); y += 12; }
        y += 6; label(g, "Essences", x, y); y += 13; int e = i("ess"), dw = (w - 6) / 2;
        for (int k = 0; k < 4; k++) { boolean a = (e & 1 << k) != 0; int cx = x + (k % 2) * (dw + 6), cy = y + k / 2 * 13; Gfx.roundRect(g, cx, cy + 1, 6, 6, 3, a ? TEINTES[k] : 0x30BFE4EC, a ? TEINTES[k] : 0x20BFE4EC); g.drawString(font, ESS[k], cx + 10, cy, a ? TX : DIM, false); }
        y += 28; int fin = bas() - (b("peut") ? 74 : 26); if (y + 30 <= fin) text(g, e == 15 ? "Le dôme est au plus large." : "Chacune, posée en main sur le cœur, élargit le dôme de 4 blocs.", x, y, w, DIM);
    }

    private void module(GuiGraphics g, int x, int y, int w, int mx, int my) {
        Salle q = Salle.de(choix); if (q == null) return; ItemStack bulle = null;
        Gfx.roundRect(g, x, y, 40, 40, 5, 0x40182630, 0x500A1218); Gfx.roundStroke(g, x, y, 40, 40, 5, Math.max(1f, Gfx.scale() * 0.4f), LINE); g.pose().pushPose(); g.pose().translate(x + 4, y + 4, 0); g.pose().scale(2, 2, 1); g.renderItem(new ItemStack(ModItems.module(q.id)), 0, 0); g.pose().popPose();
        int tx = x + 47, ty = y + 1, n = 0; for (var l : font.split(net.minecraft.network.chat.Component.literal(court(q)), w - 47)) { if (n++ > 1) break; g.drawString(font, l, tx, ty, 0xFFFFFFFF, false); ty += 10; }
        g.drawString(font, q.largeur + " × " + q.hauteur() + " × " + q.profondeur, tx, ty + 2, CY, false); g.drawString(font, "à monter en " + (Couts.duree(q.id) + 19) / 20 + " s", tx, ty + 13, DIM, false);
        Map<Item, Integer> c = Couts.de(q.id); int rangs = (c.size() + 1) / 2, cy = bas() - 28 - rangs * 21, yy = y + 47; n = 0;
        List<String> tx2 = new ArrayList<>(); font.getSplitter().splitLines(q.texte, w, net.minecraft.network.chat.Style.EMPTY, false, (st, a, z) -> tx2.add(q.texte.substring(a, z).trim())); int place = Math.max(1, (cy - 18 - yy) / 10);
        for (int k = 0; k < Math.min(place, tx2.size()); k++) { String l = tx2.get(k); if (k == place - 1 && tx2.size() > place) { while (font.width(l + "…") > w && l.length() > 1) l = l.substring(0, l.length() - 1); l += "…"; } g.drawString(font, l, x, yy, MU, false); yy += 10; }
        label(g, "Il faut (sur soi)", x, cy - 13); int k = 0, cw = w / 2;
        for (var e : c.entrySet()) {
            int ix = x + k % 2 * cw, iy = cy + k / 2 * 21; k++; int a = Couts.possede(minecraft.player, e.getKey()); boolean bon = minecraft.player.isCreative() || a >= e.getValue(); ItemStack st = new ItemStack(e.getKey());
            Hud.cell(g, ix, iy, 18, false); g.renderItem(st, ix + 1, iy + 1); g.drawString(font, String.valueOf(e.getValue()), ix + 22, iy + 1, bon ? TX : RED, false); g.pose().pushPose(); g.pose().translate(ix + 22, iy + 11, 0); g.pose().scale(.8f, .8f, 1); g.drawString(font, "(" + a + ")", 0, 0, DIM, false); g.pose().popPose();
            if (mx >= ix && mx < ix + 18 && my >= iy && my < iy + 18) bulle = st;
        }
        if (bulle != null) g.renderTooltip(font, bulle, mx, my);
    }
    static { assert Colonie.ESSENCES.size() == ESS.length; }
}
