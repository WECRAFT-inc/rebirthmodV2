package fr.wecraft.rebirth.client;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.client.chip.GlassScreen;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

/** Fiches des planètes du système : le cube de chacune, qui tourne, conditions au sol, verdict de sortie, données connues. */
public class PlanetScreen extends GlassScreen {
    private static final int MU_ = 0xFF8FA8B0;
    private final JsonObject sys;
    private final List<JsonObject> planets = new ArrayList<>();
    private int sel;

    public PlanetScreen(String json, String focus) {
        super("Planètes");
        sys = JsonParser.parseString(json).getAsJsonObject();
        for (JsonElement e : sys.getAsJsonArray("planets")) { if (e.getAsJsonObject().get("id").getAsString().equals(focus)) sel = planets.size(); planets.add(e.getAsJsonObject()); }
    }

    public static void open(fr.wecraft.rebirth.nav.PlanetSheets.Open p) { net.minecraft.client.Minecraft.getInstance().setScreen(new PlanetScreen(p.json(), p.focus())); }

    @Override protected void init() { size(470, 262); }

    private static String s(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private static String fr(double v, int d) { return String.format(Locale.FRANCE, "%." + d + "f", v); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        beginFrame(g, mouseX, mouseY, pt);
        JsonObject p = planets.get(sel);
        String sn = s(sys, "name"); caps(g, sn.toLowerCase(Locale.ROOT).startsWith("syst") ? sn : "Système " + sn, px + 14, py + 12, CY);
        String star = s(sys, "star"); if (!star.isEmpty()) small(g, trim(star, 200), px + pw - 14 - smallWidth(trim(star, 200)), py + 13, MU_);
        Gfx.line(g, px + 14, py + 24, px + pw - 14, py + 24, hair(), al(CY, 0x90), al(CY, 0x10));
        // liste des astres
        int lx = px + 12, y = py + 32, lw = 104, rows = Math.min(planets.size(), (ph - 44) / 17), first = Math.max(0, Math.min(sel - rows / 2, planets.size() - rows));
        for (int i = first; i < first + rows; i++) {
            JsonObject q = planets.get(i); int k = i; boolean on = i == sel, over = mouseX >= lx && mouseX < lx + lw && mouseY >= y && mouseY < y + 15;
            if (on || over) Gfx.roundRect(g, lx, y, lw, 15, 4, on ? al(CY, 0x40) : ROW, on ? al(CY, 0x28) : ROW);
            dot(g, lx + 6, y + 6, q.get("rethium").getAsBoolean() ? 0xFFC08AFF : on ? CY : MU_);
            text(g, trim(s(q, "name"), lw - 20), lx + 14, y + 3, on ? 0xFFFFFFFF : TXT);
            hit(lx, y, lw, 15, () -> sel = k); y += 17;
        }
        // l'astre
        int gx = lx + lw + 12, gy = py + 34, r = 118;
        astre(g, p, gx, gy, r);
        // colonne de droite
        int x = gx + r + 16, w = px + pw - 14 - x; y = py + 32;
        bold(g, s(p, "name"), x, y, 1.5f, 0xFFFFFFFF); y += 18;
        boolean su = !p.has("su") || p.get("su").getAsBoolean(); if (p.has("note")) { int n = p.get("note").getAsInt(); for (int i = 0; i < 5; i++) Gfx.para(g, px + pw - 14 - 60 + i * 12, y - 15, 10, 4, 1.2f, i < n ? n >= 3 ? GREEN : AMB : ROW, i < n ? n >= 3 ? GREEN : AMB : ROW); }
        List<String[]> cond = new ArrayList<>(); List<Object[]> warn = new ArrayList<>();
        if (p.has("t")) {
            double t = p.get("t").getAsDouble(), gr = p.get("g").getAsDouble(), sum = 0, o2 = 0, co2 = 0, bad = 0; StringBuilder air = new StringBuilder();
            for (Map.Entry<String, JsonElement> e : p.getAsJsonObject("atm").entrySet()) { double v = e.getValue().getAsDouble(); sum += v; if (e.getKey().equals("O2")) o2 = v; else if (e.getKey().equals("CO2")) co2 = v; else if (!e.getKey().equals("N2")) bad += v; }
            for (Map.Entry<String, JsonElement> e : p.getAsJsonObject("atm").entrySet()) if (sum > 0 && e.getValue().getAsDouble() / sum > 0.005) air.append(air.isEmpty() ? "" : " · ").append(sub(e.getKey())).append('\u00A0').append(Math.round(e.getValue().getAsDouble() / sum * 100)).append("\u00A0%");
            String[][] st = {{fr(t, 0) + " °C", "TEMP."}, {fr(gr, 2) + " g", "GRAVITÉ"}, {!su ? "?" : sum < 0.1 ? "vide" : fr(sum, sum < 10 ? 1 : 0) + " kPa", smallWidth("PRESSION") <= (w - 8) / 3 - 9 ? "PRESSION" : "PRESS."}};
            int cw = (w - 8) / 3;
            for (int i = 0; i < 3; i++) {
                int cx = x + i * (cw + 4), tone = i == 0 ? (t < -20 || t > 45 ? AMB : TXT) : i == 1 ? (gr > 1.4 ? AMB : TXT) : !su ? MU_ : sum < 6 ? AMB : TXT;
                Gfx.roundRect(g, cx, y, cw, 25, 4, ROW, ROW); text(g, trim(st[i][0], cw - 8), cx + 5, y + 4, tone); small(g, st[i][1], cx + 5, y + 15, MU_);
            }
            y += 31; cond.add(new String[]{"Air", air.isEmpty() ? "aucun" : su ? air.toString() : String.join(" · ", p.getAsJsonObject("atm").keySet().stream().map(PlanetScreen::sub).toList())});
            boolean breath = o2 >= 16 && o2 <= 50 && co2 < 1 && bad < 0.5 && sum > 45 && sum < 200;
            if (p.get("rethium").getAsBoolean()) warn.add(new Object[]{"Rethium : repartez avant que la coque n'explose", 0xFFC08AFF});
            if (!su) { warn.add(new Object[]{"Sol et air inconnus : posez-y un analyseur de terrain pour savoir ce qu'il en coûterait de vivre là", CY}); warn.add(new Object[]{"D'ici là, gardez le casque", AMB}); }
            else warn.add(breath ? new Object[]{"Air respirable sans casque", GREEN} : new Object[]{sum < 6 ? "Combinaison pressurisée obligatoire" : "Air irrespirable : casque et réserve d'O₂", AMB});
            if (t < -20 || t > 45) warn.add(new Object[]{t < 0 ? "Froid dangereux : combinaison chauffée" : "Chaleur dangereuse : séjour court", t < -80 || t > 70 ? RED : AMB});
            if (gr > 1.4) warn.add(new Object[]{"Forte gravité : chutes et fatigue", AMB}); else if (gr < 0.5) warn.add(new Object[]{"Faible gravité : sauts longs, attachez-vous", CY});
        } else warn.add(new Object[]{"Conditions au sol inconnues", MU_});
        for (String[] c : cond) { small(g, c[0], x, y + 1, MU_); List<net.minecraft.util.FormattedCharSequence> l = wrap(c[1], w - 24); for (var q : l) { g.drawString(font, q, x + 24, y, TXT, false); y += 11; } }
        y += 4; Gfx.line(g, x, y, x + w, y, hair(), al(CY, 0x60), al(CY, 0x08)); y += 5;
        for (Object[] c : warn) { dot(g, x + 3, y + 3, (int) c[1]); for (var q : wrap((String) c[0], w - 12)) { g.drawString(font, q, x + 11, y, (int) c[1], false); y += 11; } }
        y += 4; Gfx.line(g, x, y, x + w, y, hair(), al(CY, 0x60), al(CY, 0x08)); y += 5;
        for (JsonElement e : p.getAsJsonArray("info")) {
            if (y > py + ph - 20) break;
            JsonArray a = e.getAsJsonArray(); String k = a.get(0).getAsString(); int kw = Math.max(46, smallWidth(k) + 6);
            small(g, k, x, y + 1, MU_); for (var q : wrap(a.get(1).getAsString(), w - kw)) { if (y > py + ph - 16) break; g.drawString(font, q, x + kw, y, TXT, false); y += 10; }
        }
        // sous l'astre : description du système
        int dy = gy + r + 10;
        if (p.has("orbit")) { small(g, "Orbite : " + fr(p.get("orbit").getAsDouble(), 1) + " h de vol", gx, dy, MU_); dy += 12; }
        float kd = 1; var ld = wrap(s(sys, "desc"), r + 6); while (kd > 0.62f && ld.size() * 10 * kd > py + ph - 8 - dy) { kd -= 0.06f; ld = wrap(s(sys, "desc"), (int) ((r + 6) / kd)); }   // tout le texte tient, quitte à être plus petit
        g.pose().pushPose(); g.pose().translate(gx, dy, 0); g.pose().scale(kd, kd, 1); for (int i = 0; i < ld.size(); i++) g.drawString(font, ld.get(i), 0, i * 10, MU_, false); g.pose().popPose();
        endFrame(g, mouseX, mouseY, pt);
    }

    private static String sub(String f) { return f.replace('2', '₂').replace('3', '₃').replace('4', '₄'); }

    /** Le cube de l'astre, tel qu'on le voit par les hublots. */
    private void astre(GuiGraphics g, JsonObject p, int x, int y, int d) {
        int atmo = 0xAACCFF; try { atmo = Integer.parseInt(s(p, "atmo").replace("#", ""), 16); } catch (NumberFormatException ignored) {}
        AstreCube.vignette(g, s(p, "id"), s(p, "style"), atmo, p.get("ring").getAsBoolean(), x, y, d, true, 1);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) { sel = Math.floorMod(sel - (int) Math.signum(dy), planets.size()); return true; }

    @Override
    public boolean keyPressed(int key, int sc, int mods) {
        if (key == 264 || key == 262) { sel = (sel + 1) % planets.size(); return true; }
        if (key == 265 || key == 263) { sel = Math.floorMod(sel - 1, planets.size()); return true; }
        return super.keyPressed(key, sc, mods);
    }
}
