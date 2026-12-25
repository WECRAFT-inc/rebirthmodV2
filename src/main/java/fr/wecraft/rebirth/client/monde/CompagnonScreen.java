package fr.wecraft.rebirth.client.monde;

import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.client.ui.Hud;
import fr.wecraft.rebirth.monde.Mondes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Fiche d'un compagnon : lui, son nom, d'où il vient, ce qu'il sent pour vous, et ce qu'on peut faire ensemble. */
public final class CompagnonScreen extends Screen {
    private static final int W = 270, H = 158;
    private final int rang; private EditBox nom; private float lacet = 24; private boolean sur; private double tire = Double.NaN;
    public CompagnonScreen(int rang) { super(Component.literal("Compagnon")); this.rang = rang; }
    /** Retour à l'inventaire : un écran neuf, l'ancien a rendu son contenu en se fermant. */
    private void retour() { minecraft.setScreen(minecraft.player == null ? null : new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player)); }

    private Compagnie.Petit petit() { for (var p : Compagnie.petits()) if (p.rang() == rang) return p; return null; }
    private int gx() { return (width - W) / 2; }
    private int gy() { return (height - H) / 2; }

    @Override
    protected void init() {
        var p = petit(); nom = new EditBox(font, gx() + 121, gy() + 27, 134, 12, Component.literal("Nom")); nom.setBordered(false); nom.setMaxLength(24); nom.setTextColor(0xFFFFFF); nom.setFormatter((s, i) -> Gfx.ui(s).getVisualOrderText());
        if (p != null) { nom.setValue(p.nom()); nom.setHint(Gfx.ui("Donnez-lui un nom").withColor(0x6F8794)); } addWidget(nom);
    }
    private void valider() { var p = petit(); if (p != null && !nom.getValue().trim().equals(p.nom())) Compagnie.envoyer("renommer", rang, nom.getValue().trim()); }
    @Override public void onClose() { valider(); retour(); }
    @Override public boolean isPauseScreen() { return false; }

    /** Ce que ce petit sent avant les machines. */
    static String sens(String id) {
        return switch (id) {
            case "heliote" -> "Referme sa collerette avant une éruption."; case "petit_chapelier" -> "S'enfonce sous son chapeau près d'une vesse."; case "noctule_de_verre" -> "Crie quand un traqueur approche dans le noir."; case "poulpe_de_poche" -> "Pâlit quand votre air s'épuise.";
            case "rainette_lotus" -> "Coasse avant qu'un tapis ne cède."; case "fouine_des_dunes" -> "Se dresse quand quelque chose nage sous la dune."; case "faux_bourdon" -> "Les ouvrières vous laissent dix secondes de plus."; case "oreillard" -> "Se blottit quand l'Écouteur est là."; case "lumignon" -> "Sa lampe vous éclaire tant que rien ne l'inquiète.";
            case "luminelle" -> "Vous retient quand vous tombez de haut."; default -> "Gronde quand on vous chasse.";
        };
    }
    private String[] boutons(Compagnie.Petit p) { return new String[]{p.rang() == -1 ? p.epaule() ? "Repos" : "Rappeler" : "Sur l'épaule", p.rang() == -1 && p.epaule() ? "Poser au sol" : "", sur ? "Confirmer ?" : "Rendre à son monde"}; }
    private int[] zone(int i) { int x = gx() + 121, y = gy() + H - 24; return i == 0 ? new int[]{x, y - 19, 66} : i == 1 ? new int[]{x + 70, y - 19, 66} : new int[]{x, y, 136}; }
    private int bouton(double mx, double my) { var p = petit(); if (p == null) return -1; String[] b = boutons(p); for (int i = 0; i < 3; i++) { int[] z = zone(i); if (!b[i].isEmpty() && mx >= z[0] && mx < z[0] + z[2] && my >= z[1] && my < z[1] + 15) return i; } return -1; }

    @Override
    public boolean mouseClicked(double mx, double my, int k) {
        var p = petit(); int b = bouton(mx, my);
        if (p != null && k == 0 && b >= 0) {
            Compagnie.clic(1.1f); if (b != 2) sur = false;
            if (b == 0) { valider(); Compagnie.choisir(p); retour(); }
            else if (b == 1) { valider(); Compagnie.envoyer("siffler", 0, ""); minecraft.setScreen(null); }
            else if (!sur) sur = true; else { Compagnie.envoyer("liberer", rang, ""); minecraft.setScreen(null); }
            return true;
        }
        if (mx >= gx() + 10 && mx < gx() + 112 && my >= gy() + 24 && my < gy() + H - 10) { tire = mx; return true; }
        return super.mouseClicked(mx, my, k);
    }
    @Override public boolean mouseDragged(double mx, double my, int k, double dx, double dy) { if (!Double.isNaN(tire)) { lacet += (float) dx * 1.4f; return true; } return super.mouseDragged(mx, my, k, dx, dy); }
    @Override public boolean mouseReleased(double mx, double my, int k) { tire = Double.NaN; return super.mouseReleased(mx, my, k); }
    @Override public boolean keyPressed(int k, int sc, int m) { if ((k == 257 || k == 335) && nom.isFocused()) { valider(); nom.setFocused(false); return true; } return super.keyPressed(k, sc, m); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); var p = petit(); if (p == null) { retour(); return; }
        int x = gx(), y = gy(); float px = Math.max(1f, Gfx.scale() * 0.4f); Mondes.Espece e = p.e(); Mondes.Monde m = Mondes.MONDES.get(e.monde); if (Double.isNaN(tire)) lacet += 0.25f;
        Gfx.glow(g, x, y, W, H, 8, 0x205FD6E6, 8); Gfx.roundRect(g, x, y, W, H, 8, 0xC80C1720, 0xD8050A0E); Gfx.roundStroke(g, x, y, W, H, 8, px, 0x605FD6E6); Hud.brackets(g, x - 3, y - 3, W + 6, H + 6, 12, Hud.CY);
        Hud.title(g, font, "COMPAGNON", x + 10, y + 7, Hud.CY); Gfx.line(g, x + 8, y + 19, x + W - 8, y + 19, px, 0xB05FD6E6, 0x005FD6E6);
        Gfx.roundRect(g, x + 10, y + 25, 102, H - 35, 5, 0x3814323C, 0x40050A0E); Gfx.roundStroke(g, x + 10, y + 25, 102, H - 35, 5, px, 0x405FD6E6); Compagnie.maquette(g, p.espece(), x + 12, y + 27, 98, H - 39, lacet, false);
        // le nom, puis ce qu'on sait de lui
        nom.render(g, mx, my, pt); Gfx.line(g, x + 121, y + 39, x + W - 12, y + 39, px, nom.isFocused() ? Hud.CY : 0x605FD6E6, 0x105FD6E6);
        int ty = y + 45; long j = Compagnie.jours(p); Gfx.text(g, font, e.nom, x + 121, ty, 0xFF9FE4EE, false); ty += 11;
        if (m != null) { for (var l : font.split(Gfx.ui(m.planete), W - 133)) { g.drawString(font, l, x + 121, ty, 0xFF8AA0AB, false); ty += 10; } } ty += 2;
        for (var l : font.split(Gfx.ui(sens(e.id)), W - 133)) { g.drawString(font, l, x + 121, ty, 0xFFD6E4E9, false); ty += 10; }
        ty += 2; Gfx.text(g, font, j <= 0 ? "Avec vous depuis aujourd'hui" : "Avec vous depuis " + j + (j > 1 ? " jours" : " jour"), x + 121, ty, 0xFF8AA0AB, false);
        String[] b = boutons(p); int h = bouton(mx, my); for (int i = 0; i < 3; i++) if (!b[i].isEmpty()) { int[] z = zone(i); if (i == 2 && sur) { Gfx.roundRect(g, z[0], z[1], z[2], 15, 4, 0x90501A1A, 0x90301010); Gfx.roundStroke(g, z[0], z[1], z[2], 15, 4, px, 0xFFFF7A6B); float tw = Gfx.width(font, b[i], false); Gfx.text(g, font, b[i], z[0] + (z[2] - tw) / 2f, z[1] + 3.5f, 0xFFFFC9C0, false); } else Hud.button(g, font, z[0], z[1], z[2], 15, b[i], h == i, true, true); }
    }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { renderTransparentBackground(g); }
}
