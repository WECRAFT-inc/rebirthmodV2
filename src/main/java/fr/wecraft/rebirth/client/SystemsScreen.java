package fr.wecraft.rebirth.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.client.identity.MeridianPanel;
import fr.wecraft.rebirth.client.security.ClientSecurity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

/**
 * État du vaisseau. À gauche, ce qui le fait vivre : courant, air, combustible, eau, chacun dit en clair s'il est assuré et combien de temps on
 * tient. À droite, les machines et les stocks. Rien à régler ; seuls les plombs sautés se réarment d'ici.
 */
public class SystemsScreen extends MeridianPanel {
    private final BlockPos pos;
    private JsonObject d;
    private int refresh;

    public SystemsScreen(BlockPos pos, JsonObject d) {
        super("État du vaisseau");
        this.pos = pos;
        this.d = d;
        tag = "Courant · air · réserves";
        pw = 450; ph = 276;
    }

    public void update(JsonObject o) { d = o; rebuildWidgets(); }
    private void send(String op) { JsonObject o = new JsonObject(); o.addProperty("op", "sys." + op); ClientSecurity.send(pos, o); }

    @Override
    public void tick() {
        super.tick();
        if (++refresh % 40 == 0) send("open");
    }

    private String s(String k) { return d.has(k) ? d.get(k).getAsString() : ""; }
    private double n(String k) { return d.has(k) ? d.get(k).getAsDouble() : 0; }
    private boolean b(String k) { return d.has(k) && d.get(k).getAsBoolean(); }

    @Override
    protected void init() {
        super.init();
        if (s("mode").equals("plombs")) button("Réarmer les plombs", px + 14, py + 46, 118, Style.WARN, () -> send("fuses"));
    }

    private void bar(GuiGraphics g, int x, int y, int w, double f, int color) {
        g.fill(x, y, x + w, y + 5, 0xFF0B1E27);
        g.fill(x, y, x + (int) Math.round(w * Math.max(0, Math.min(1, f))), y + 5, color);
    }
    private static int teinte(double f) { return f < 0.10 ? RED : f < 0.25 ? AMB : CY; }

    /** Une ligne vitale : son nom, son état, une phrase sur deux lignes au plus, et sa jauge s'il y en a une. */
    private void vital(GuiGraphics g, int x, int y, int w, String nom, boolean ok, String etat, String phrase, double jauge) {
        g.drawString(font, nom, x, y, TX, false);
        g.drawString(font, etat, x + w - font.width(etat), y, ok ? OK : RED, false);
        var l = font.split(net.minecraft.network.chat.Component.literal(phrase), w); int yy = y + 12;
        for (int i = 0; i < Math.min(2, l.size()); i++) { g.drawString(font, l.get(i), x, yy, MU, false); yy += 10; }
        if (jauge >= 0) bar(g, x, yy + 2, w, jauge, teinte(jauge));
    }
    private void stock(GuiGraphics g, int x, int y, int w, String nom, String val, double f) {
        g.drawString(font, nom, x, y, TX, false); g.drawString(font, val, x + w - font.width(val), y, MU, false); bar(g, x, y + 11, w, f, CY);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        // hauteur et largeur suivent la fenêtre : petite interface ou grand écran
        int in = pw - 28, cw = in * 47 / 100, lx = px + 14, rx = lx + cw + 22, rw = in - cw - 22, haut = py + 32, bas = py + ph - 12, y = haut;
        String mode = s("mode"); boolean normal = mode.equals("normal"), saute = mode.equals("plombs"), air = b("air") && n("leaks") == 0;
        int tete = saute ? 44 : 36, pas = Math.min(56, (bas - haut - tete) / 3);   // le bouton de réarmement prend un peu plus de place
        vital(g, lx, y, cw, "Courant", normal, normal ? "assuré" : saute ? "plombs sautés" : "secours",
                normal ? "Un réacteur tourne, tout est alimenté." : saute ? "" : n("fuel") <= 0 ? "Plus de combustible." : "Aucun réacteur en marche.", -1); y += tete;
        vital(g, lx, y, cw, "Combustible", n("fuel") > .10, b("hatch") ? "trappes ouvertes" : pc(n("fuel")), b("hatch") ? pc(n("fuel")) + ", il remonte." : "Encore " + ShipStores.duree(n("fuelMin")) + " de réacteur.", n("fuel")); y += pas;
        vital(g, lx, y, cw, "Air", air, air ? "assuré" : "non assuré", air ? "Réserve d'oxygène : " + pc(n("o2")) + "." : maj(s("o2Why")) + ". Réserve : " + ShipStores.duree(n("o2Min")) + ".", n("o2")); y += pas;
        double wc = n("waterCap"), eau = wc > 0 ? n("water") / wc : 0;
        vital(g, lx, y, cw, "Eau", eau > .10, wc <= 0 ? "aucune cuve" : pc(eau), wc <= 0 ? "Poser une cuve d'eau." : "Encore " + ShipStores.duree(n("waterMin")) + " d'oxygène à produire.", eau);
        // stocks, en bas à droite
        int ys = bas - 54;
        label(g, "Stocks", rx, ys);
        double ec = n("ergolCap"), ac = n("amCap");
        stock(g, rx, ys + 13, rw, "Méthane liquide", ec <= 0 ? "aucune unité" : Math.round(n("ergol") / 1000) + " / " + Math.round(ec / 1000) + " seaux", ec > 0 ? n("ergol") / ec : 0);
        stock(g, rx, ys + 35, rw, "Matière noire", ac <= 0 ? "aucune cuve" : String.format(Locale.FRANCE, "%.2f / %.0f g", n("am"), ac), ac > 0 ? n("am") / ac : 0);
        // machines : celles en panne d'abord
        label(g, "Machines", rx, haut);
        List<JsonObject> ms = new ArrayList<>(); for (JsonElement e : d.getAsJsonArray("machines")) ms.add(e.getAsJsonObject());
        ms.sort(Comparator.comparing(m -> m.get("st").getAsString().equals("panne") ? 0 : 1));
        int my2 = haut + 13, place = Math.max(1, (ys - 6 - my2) / 12);
        for (int i = 0; i < ms.size(); i++) {
            if (i == place - 1 && ms.size() > place) { g.drawString(font, "et " + (ms.size() - i) + " autres", rx, my2, DIM, false); break; }
            JsonObject m = ms.get(i); String st = m.get("st").getAsString();
            int c = st.equals("marche") ? OK : st.equals("panne") ? RED : st.equals("eteinte") ? DIM : AMB; String t = st.equals("marche") ? "en marche" : st.equals("panne") ? "en panne" : st.equals("eteinte") ? "éteinte" : "à l'arrêt";
            g.drawString(font, fit(m.get("name").getAsString(), rw - font.width(t) - 6), rx, my2, TX, false); g.drawString(font, t, rx + rw - font.width(t), my2, c, false); my2 += 12;
        }
        if (ms.isEmpty()) g.drawString(font, "Aucune machine à bord.", rx, my2, DIM, false);
    }
    private static String pc(double f) { return Math.round(f * 100) + " %"; }
    private static String maj(String t) { return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1); }
}
