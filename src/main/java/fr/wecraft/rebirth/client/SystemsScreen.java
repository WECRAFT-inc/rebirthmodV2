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
 * tient. À droite, les incendies en cours avec le bouton qui lance l'extinction, puis les machines et les stocks.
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
    private void eteindre(String id) { JsonObject o = new JsonObject(); o.addProperty("op", "sys.fire"); o.addProperty("id", id); ClientSecurity.send(pos, o); }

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
        int y = py + 32 + 12;
        for (JsonObject f : feux()) {
            if (!f.get("on").getAsBoolean() && f.get("can").getAsBoolean()) button("Lancer l'azote", rx() + rw() - 84, y, 84, Style.DANGER, () -> eteindre(f.get("id").getAsString()));
            y += FEU;
        }
    }

    private static final int FEU = 26;
    /** Colonne de droite. */
    private int rx() { return px + 14 + (pw - 28) * 47 / 100 + 22; }
    private int rw() { return pw - 28 - (pw - 28) * 47 / 100 - 22; }
    /** Incendies connus, deux au plus à l'écran. */
    private List<JsonObject> feux() { List<JsonObject> l = new ArrayList<>(); if (d.has("fires")) for (JsonElement e : d.getAsJsonArray("fires")) if (l.size() < 2) l.add(e.getAsJsonObject()); return l; }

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
        int in = pw - 28, cw = in * 47 / 100, lx = px + 14, rx = rx(), rw = rw(), haut = py + 32, bas = py + ph - 12, y = haut;
        String mode = s("mode"); boolean normal = mode.equals("normal"), saute = mode.equals("plombs"), air = b("air") && n("leaks") == 0;
        int pas = Math.min(58, (bas - haut) / 4);
        double usure = d.has("wear") ? n("wear") : 1, seuil = d.has("fireAt") ? n("fireAt") : .4;
        vital(g, lx, y, cw, "Courant", normal, normal ? "assuré" : saute ? "plombs sautés" : "secours",
                saute ? "À réarmer au réacteur à fusion." : (normal ? "Réacteur en marche, état " + pc(usure) + "." : n("fuel") <= 0 ? "Plus de combustible." : "Aucun réacteur en marche.") + (normal && usure < seuil ? " Risque de feu à bord." : ""), -1);
        if (n("reactors") > 0) bar(g, lx, y + (normal && usure < seuil ? font.split(net.minecraft.network.chat.Component.literal("Réacteur en marche, état " + pc(usure) + ". Risque de feu à bord."), cw).size() > 1 ? 34 : 24 : 24), cw, usure, usure < seuil ? RED : usure < .65 ? AMB : CY);
        y += pas;
        vital(g, lx, y, cw, "Combustible", n("fuel") > .10, b("hatch") ? "trappes ouvertes" : pc(n("fuel")), b("hatch") ? pc(n("fuel")) + ", il remonte." : "Encore " + ShipStores.duree(n("fuelMin")) + " de réacteur.", n("fuel")); y += pas;
        vital(g, lx, y, cw, "Air", air, air ? "assuré" : "non assuré", air ? "Réserve d'oxygène : " + pc(n("o2")) + "." : maj(s("o2Why")) + ". Réserve : " + ShipStores.duree(n("o2Min")) + ".", n("o2")); y += pas;
        double wc = n("waterCap"), eau = wc > 0 ? n("water") / wc : 0;
        vital(g, lx, y, cw, "Eau", eau > .10, wc <= 0 ? "aucune cuve" : pc(eau), wc <= 0 ? "Poser une cuve d'eau." : "Encore " + ShipStores.duree(n("waterMin")) + " d'oxygène à produire.", eau);
        // stocks, en bas à droite
        int ys = bas - 54;
        label(g, "Stocks", rx, ys);
        double ec = n("ergolCap"), ac = n("amCap");
        stock(g, rx, ys + 13, rw, "Ergol cryogénique", ec <= 0 ? "aucune unité" : Math.round(n("ergol") / 1000) + " / " + Math.round(ec / 1000) + " seaux", ec > 0 ? n("ergol") / ec : 0);
        stock(g, rx, ys + 35, rw, "Matière noire", ac <= 0 ? "aucune cuve" : String.format(Locale.FRANCE, "%.2f / %.0f g", n("am"), ac), ac > 0 ? n("am") / ac : 0);
        // machines : celles en panne d'abord
        List<JsonObject> feux = feux(); int mt = haut;
        if (!feux.isEmpty()) {
            g.drawString(font, "INCENDIE", rx, haut, RED, false); int fy = haut + 12;
            for (JsonObject f : feux) {
                boolean on = f.get("on").getAsBoolean(), can = f.get("can").getAsBoolean();
                g.drawString(font, fit(f.get("room").getAsString(), rw - (on || !can ? 4 : 92)), rx, fy + 1, TX, false);
                g.drawString(font, on ? "azote en cours, n'entrez pas" : can ? "depuis " + duree(f.get("sec").getAsInt()) : "sans bouche : extincteur", rx, fy + 12, on ? CY : MU, false); fy += FEU;
            }
            mt = fy + 4;
        }
        label(g, "Machines", rx, mt);
        List<JsonObject> ms = new ArrayList<>(); for (JsonElement e : d.getAsJsonArray("machines")) ms.add(e.getAsJsonObject());
        ms.sort(Comparator.comparing(m -> m.get("st").getAsString().equals("panne") ? 0 : 1));
        int my2 = mt + 13, place = Math.max(1, (ys - 6 - my2) / 12);
        for (int i = 0; i < ms.size(); i++) {
            if (i == place - 1 && ms.size() > place) { g.drawString(font, "et " + (ms.size() - i) + " autres", rx, my2, DIM, false); break; }
            JsonObject m = ms.get(i); String st = m.get("st").getAsString();
            int c = st.equals("marche") ? OK : st.equals("panne") ? RED : st.equals("eteinte") ? DIM : AMB; String t = st.equals("marche") ? "en marche" : st.equals("panne") ? "en panne" : st.equals("eteinte") ? "éteinte" : "à l'arrêt";
            g.drawString(font, fit(m.get("name").getAsString(), rw - font.width(t) - 6), rx, my2, TX, false); g.drawString(font, t, rx + rw - font.width(t), my2, c, false); my2 += 12;
        }
        if (ms.isEmpty()) g.drawString(font, "Aucune machine à bord.", rx, my2, DIM, false);
    }
    private static String duree(int s) { return s < 60 ? s + " s" : s / 60 + " min"; }
    private static String pc(double f) { return Math.round(f * 100) + " %"; }
    private static String maj(String t) { return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1); }
}
