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
import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.chip.GlassScreen;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Fiches des planètes du système : globe qui tourne, conditions au sol, verdict de sortie, données connues. */
public class PlanetScreen extends GlassScreen {
    private static final int MU_ = 0xFF8FA8B0, SZ = 144, TW = 256, TH = 128;
    private static final ResourceLocation TEX = RebirthMod.id("planet_globe");
    private final JsonObject sys;
    private final List<JsonObject> planets = new ArrayList<>();
    private int sel;
    /** Surface dépliée de l'astre affiché (longitude × latitude), calculée une fois. */
    private int[] map; private String mapOf = "";
    private DynamicTexture globe;

    public PlanetScreen(String json, String focus) {
        super("Planètes");
        sys = JsonParser.parseString(json).getAsJsonObject();
        for (JsonElement e : sys.getAsJsonArray("planets")) { if (e.getAsJsonObject().get("id").getAsString().equals(focus)) sel = planets.size(); planets.add(e.getAsJsonObject()); }
    }

    public static void open(fr.wecraft.rebirth.nav.PlanetSheets.Open p) { net.minecraft.client.Minecraft.getInstance().setScreen(new PlanetScreen(p.json(), p.focus())); }

    @Override protected void init() { size(470, 262); }

    @Override public void removed() { if (globe != null) { minecraft.getTextureManager().release(TEX); globe = null; } super.removed(); }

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
        // globe
        int gx = lx + lw + 12, gy = py + 34, r = 118;
        globe(g, p, gx, gy, r);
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
        // sous le globe : description du système
        int dy = gy + r + 10;
        if (p.has("orbit")) { small(g, "Orbite : " + fr(p.get("orbit").getAsDouble(), 1) + " h de vol", gx, dy, MU_); dy += 12; }
        float kd = 1; var ld = wrap(s(sys, "desc"), r + 6); while (kd > 0.62f && ld.size() * 10 * kd > py + ph - 8 - dy) { kd -= 0.06f; ld = wrap(s(sys, "desc"), (int) ((r + 6) / kd)); }   // tout le texte tient, quitte à être plus petit
        g.pose().pushPose(); g.pose().translate(gx, dy, 0); g.pose().scale(kd, kd, 1); for (int i = 0; i < ld.size(); i++) g.drawString(font, ld.get(i), 0, i * 10, MU_, false); g.pose().popPose();
        endFrame(g, mouseX, mouseY, pt);
    }

    private static String sub(String f) { return f.replace('2', '₂').replace('3', '₃').replace('4', '₄'); }

    /** Globe éclairé de côté : la surface dépliée est projetée sur une sphère à chaque image. */
    private void globe(GuiGraphics g, JsonObject p, int x, int y, int d) {
        int atmo = 0xAACCFF; try { atmo = Integer.parseInt(s(p, "atmo").replace("#", ""), 16); } catch (NumberFormatException ignored) {}
        if (!mapOf.equals(s(p, "id"))) {
            mapOf = s(p, "id"); map = new int[TW * TH]; long seed = mapOf.hashCode() * 0x9E3779B97F4A7C15L;
            for (int j = 0; j < TH; j++) for (int i = 0; i < TW; i++) { double la = Math.PI * ((j + 0.5) / TH - 0.5), lo = 2 * Math.PI * i / TW; map[j * TW + i] = PlanetTextures.color(s(p, "style"), atmo, seed, Math.cos(la) * Math.cos(lo), -Math.sin(la), Math.cos(la) * Math.sin(lo)); }
        }
        if (globe == null) { globe = new DynamicTexture(new NativeImage(SZ, SZ, false)); globe.setFilter(true, false); minecraft.getTextureManager().register(TEX, globe); }
        NativeImage im = globe.getPixels(); double rot = (System.currentTimeMillis() % 60000) / 60000.0 * TW, R = SZ / 2.0 - 7;
        for (int j = 0; j < SZ; j++) for (int i = 0; i < SZ; i++) {
            double u = (i + 0.5 - SZ / 2.0) / R, v = (j + 0.5 - SZ / 2.0) / R, rr = u * u + v * v;
            if (rr > 1) {   // halo d'atmosphère
                double h = Math.sqrt(rr) - 1, a = Math.max(0, 1 - h / 0.1) * Math.max(0, 0.55 - 0.45 * (u * 0.75 + v * 0.35)); im.setPixelRGBA(i, j, px(atmo, (int) (a * a * 210))); continue;
            }
            double z = Math.sqrt(1 - rr), cv = v * Math.cos(0.35) - z * Math.sin(0.35), cz = v * Math.sin(0.35) + z * Math.cos(0.35);
            int la = (int) Math.min(TH - 1, (Math.asin(Math.max(-1, Math.min(1, cv))) / Math.PI + 0.5) * TH), lo = Math.floorMod((int) (Math.atan2(u, cz) / (2 * Math.PI) * TW + rot), TW);
            int c = map[la * TW + lo]; double lit = Math.max(0.04, Math.min(1.12, 0.25 + 1.05 * (-u * 0.68 - v * 0.38 + z * 0.62))), rim = Math.pow(1 - z, 3) * 0.75 * lit;
            int cr = (int) Math.min(255, ((c >> 16) & 255) * lit + ((atmo >> 16) & 255) * rim), cg = (int) Math.min(255, ((c >> 8) & 255) * lit + ((atmo >> 8) & 255) * rim), cb = (int) Math.min(255, (c & 255) * lit + (atmo & 255) * rim);
            im.setPixelRGBA(i, j, px(cr << 16 | cg << 8 | cb, 255));
        }
        globe.upload();
        Gfx.roundRect(g, x, y, d, d, 8, 0x90030609, 0x900A1218); Gfx.roundStroke(g, x, y, d, d, 8, hair(), al(CY, 0x40));
        for (int i = 0; i < 26; i++) { long hs = (i + 1) * 0x9E3779B97F4A7C15L; int sx = x + 4 + (int) ((hs >>> 40) % (d - 8)), sy = y + 4 + (int) ((hs >>> 12 & 0xFFFFFF) % (d - 8)); g.fill(sx, sy, sx + 1, sy + 1, i % 4 == 0 ? 0xB0FFFFFF : 0x50C8D8E8); }
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(TEX, x + 4, y + 4, d - 8, d - 8, 0, 0, SZ, SZ, SZ, SZ);
        if (p.get("ring").getAsBoolean()) for (int k = 0; k < 5; k++) {
            float a = (d / 2f - 4) * (1.12f + k * 0.05f), b = a * 0.24f; int n = 48; float cx = x + d / 2f, cy = y + d / 2f;
            for (int i = 0; i < n; i++) { double t0 = Math.PI * i / n, t1 = Math.PI * (i + 1) / n; Gfx.line(g, cx + (float) Math.cos(t0) * a * 0.86f, cy + (float) Math.sin(t0) * b, cx + (float) Math.cos(t1) * a * 0.86f, cy + (float) Math.sin(t1) * b, hair() * 1.6f, k % 2 == 0 ? 0xB0E8D8B8 : 0x80A89878, k % 2 == 0 ? 0xB0E8D8B8 : 0x80A89878); }
        }
    }

    private static int px(int rgb, int a) { return a << 24 | (rgb & 255) << 16 | (rgb & 0xFF00) | (rgb >> 16) & 255; }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) { sel = Math.floorMod(sel - (int) Math.signum(dy), planets.size()); return true; }

    @Override
    public boolean keyPressed(int key, int sc, int mods) {
        if (key == 264 || key == 262) { sel = (sel + 1) % planets.size(); return true; }
        if (key == 265 || key == 263) { sel = Math.floorMod(sel - 1, planets.size()); return true; }
        return super.keyPressed(key, sc, mods);
    }
}
