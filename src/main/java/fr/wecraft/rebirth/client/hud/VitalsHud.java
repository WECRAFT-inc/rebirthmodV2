package fr.wecraft.rebirth.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.client.RebirthClientConfig;
import fr.wecraft.rebirth.client.health.ClientHealth;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.network.ClientEnvironment;
import fr.wecraft.rebirth.suit.Jetpack;
import fr.wecraft.rebirth.suit.JetpackItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import fr.wecraft.rebirth.client.ui.Gfx;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tableau de bord du bas de l'écran (d'après le schéma du 22/12) : deux ailes courbes autour de la barre d'outils.
 * À gauche la vie (barre segmentée qui monte en courbe vers la barre d'outils) et l'armure en losanges ; à droite
 * l'oxygène de la bonbonne et la faim ; au centre la température ; sous la barre d'outils le carburant.
 * Tout est tracé en pixels réels de l'écran (pas en pixels d'interface) pour des courbes et des filets fins.
 */
public final class VitalsHud implements LayeredDraw.Layer {
    static final int CY = 0xFF5FD6E6, TXT = 0xFFF2F6F8;
    static final int RED = 0xFFE23E4C, RED_HI = 0xFFFF8088, BLUE = 0xFF3D8FE0, BLUE_HI = 0xFF8CC8FF;
    static final int ARMOR = 0xFF4F9FE0, FOOD = 0xFF8C6418, FUEL = 0xFFF07A1E, FUEL_HI = 0xFFFFB060;
    private static final int CELLS = 10;

    public static boolean enabled() { return !RebirthClientConfig.SPEC.isLoaded() || RebirthClientConfig.HUD_REBIRTH.get(); }

    /* ================================================================ oxygène (consommation observée) */
    private static double lastAmount = -1, rate;
    private static long lastAt, lastDrop;

    record O2(double amount, double cap, boolean tank, boolean consuming, double seconds) {}

    static O2 oxygen(Player p) {
        double amount = 0, cap = 0;
        boolean tank = false;
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (EvaSuitItem.isTank(chest)) { amount += LifepackItem.oxygen(chest); cap += EvaSuitItem.capacity(); tank = true; }
        ItemStack back = fr.wecraft.rebirth.health.Gear.lifepack(p);
        if (back.getItem() instanceof LifepackItem) { amount += LifepackItem.oxygen(back); cap += LifepackItem.capacity(); tank = true; }
        long now = System.currentTimeMillis();
        if (lastAmount < 0) { lastAmount = amount; lastAt = now; }
        else if (now - lastAt >= 1000) {
            double drop = (lastAmount - amount) / ((now - lastAt) / 1000.0);
            if (drop > 1e-6) { rate = rate <= 0 ? drop : rate * 0.7 + drop * 0.3; lastDrop = now; }
            lastAmount = amount; lastAt = now;
        }
        boolean consuming = tank && now - lastDrop < 3500 && rate > 0;
        return new O2(amount, cap, tank, consuming, consuming ? amount / rate : 0);
    }

    /* ================================================================ chemins lissés */

    /** Polyligne fine (en pixels réels), longueurs cumulées. */
    static final class Path {
        final List<float[]> pts = new ArrayList<>();
        float[] cum;
        void add(float x, float y) { pts.add(new float[]{x, y}); }
        void done() {
            cum = new float[pts.size()];
            for (int i = 1; i < pts.size(); i++) cum[i] = cum[i - 1] + (float) Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[1] - pts.get(i - 1)[1]);
        }
        float len() { return cum[cum.length - 1]; }
        int seg(float s) { int i = 1; while (i < cum.length - 1 && cum[i] < s) i++; return i; }
        float[] at(float s) {
            s = Math.max(0, Math.min(len(), s));
            int i = seg(s); float a = cum[i - 1], b = cum[i], t = b > a ? (s - a) / (b - a) : 0;
            float[] p = pts.get(i - 1), q = pts.get(i);
            return new float[]{p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t};
        }
        /** Normale tournée vers le bas de l'écran. */
        float[] normal(float s) {
            int i = seg(Math.max(0, Math.min(len(), s)));
            float[] p = pts.get(i - 1), q = pts.get(i);
            float dx = q[0] - p[0], dy = q[1] - p[1], l = (float) Math.max(1e-6, Math.hypot(dx, dy));
            float nx = -dy / l, ny = dx / l;
            if (ny < 0) { nx = -nx; ny = -ny; }
            return new float[]{nx, ny};
        }
        float[] off(float s, float d) { float[] p = at(s), n = normal(s); return new float[]{p[0] + n[0] * d, p[1] + n[1] * d}; }
    }

    /**
     * Ligne médiane d'une aile (px) : long palier bas à l'extérieur, montée douce (cosinus), palier haut au-dessus de
     * la barre d'outils — la forme du schéma 2. dir = -1 gauche, +1 droite ; le chemin va de l'extérieur vers l'intérieur.
     */
    static Path wing(float cx, float sh, float s, int dir) {
        Path p = new Path();
        float xo = 172, x1 = 126, x2 = 98, xi = 29, yLow = 16, yHigh = 30.5f;
        for (float x = xo; x > x1; x -= 2) p.add((cx + dir * x) * s, (sh - yLow) * s);
        for (int i = 0; i <= 24; i++) {
            float t = i / 24f, e = (1 - (float) Math.cos(Math.PI * t)) / 2;
            p.add((cx + dir * (x1 - (x1 - x2) * t)) * s, (sh - yLow - (yHigh - yLow) * e) * s);
        }
        for (float x = x2 - 2; x >= xi; x -= 2) p.add((cx + dir * x) * s, (sh - yHigh) * s);
        p.done();
        return p;
    }

    /* ================================================================ primitives lissées (px) */

    /** Ruban le long du chemin entre s0 et s1, centré à la distance off de la ligne médiane, largeur w ; bords adoucis. */
    static void ribbon(GuiGraphics g, Path p, float s0, float s1, float off, float w, int top, int bottom) {
        if (s1 <= s0) return;
        int n = Math.max(1, (int) Math.ceil((s1 - s0) / 2.5f));
        float h = w / 2, aa = 1.1f;
        float[] pc = null, pn = null; float ps = 0;
        for (int i = 0; i <= n; i++) {
            float sv = s0 + (s1 - s0) * i / n;
            float[] c = p.off(sv, off), nn = p.normal(sv);
            if (pc != null) {
                float ax = pc[0] - pn[0] * h, ay = pc[1] - pn[1] * h, bx = c[0] - nn[0] * h, by = c[1] - nn[1] * h;
                float dx = c[0] + nn[0] * h, dy = c[1] + nn[1] * h, ex = pc[0] + pn[0] * h, ey = pc[1] + pn[1] * h;
                Gfx.quad(g, ax, ay, bx, by, dx, dy, ex, ey, top, top, bottom, bottom);
                Gfx.quad(g, ax, ay, bx, by, bx - nn[0] * aa, by - nn[1] * aa, ax - pn[0] * aa, ay - pn[1] * aa, top, top, Gfx.clear(top), Gfx.clear(top));
                Gfx.quad(g, ex, ey, dx, dy, dx + nn[0] * aa, dy + nn[1] * aa, ex + pn[0] * aa, ey + pn[1] * aa, bottom, bottom, Gfx.clear(bottom), Gfx.clear(bottom));
            }
            pc = c; pn = nn; ps = sv;
        }
        cap(g, p, s0, off, h, -1, top, bottom);
        cap(g, p, s1, off, h, 1, top, bottom);
    }

    /**
     * Ruban biseauté : même chose que ribbon, mais le bord haut est décalé de +k le long du chemin et le bord bas de -k,
     * ce qui coupe les deux bouts en diagonale (les encoches et le curseur aussi).
     */
    static void slant(GuiGraphics g, Path p, float s0, float s1, float off, float w, float k, int top, int bottom) {
        if (s1 <= s0) return;
        int n = Math.max(1, (int) Math.ceil((s1 - s0) / 2.5f));
        float h = w / 2, aa = 1.1f;
        float[] pt = null, pb = null, pnt = null, pnb = null;
        for (int i = 0; i <= n; i++) {
            float sv = s0 + (s1 - s0) * i / n;
            float st = Math.max(0, Math.min(p.len(), sv + k)), sb = Math.max(0, Math.min(p.len(), sv - k));
            float[] t = p.off(st, off - h), b = p.off(sb, off + h), nt = p.normal(st), nb = p.normal(sb);
            if (pt != null) {
                Gfx.quad(g, pt[0], pt[1], t[0], t[1], b[0], b[1], pb[0], pb[1], top, top, bottom, bottom);
                Gfx.quad(g, pt[0], pt[1], t[0], t[1], t[0] - nt[0] * aa, t[1] - nt[1] * aa, pt[0] - pnt[0] * aa, pt[1] - pnt[1] * aa, top, top, Gfx.clear(top), Gfx.clear(top));
                Gfx.quad(g, pb[0], pb[1], b[0], b[1], b[0] + nb[0] * aa, b[1] + nb[1] * aa, pb[0] + pnb[0] * aa, pb[1] + pnb[1] * aa, bottom, bottom, Gfx.clear(bottom), Gfx.clear(bottom));
            }
            if (i == 0 || i == n) {   // bout diagonal adouci
                float ex = t[0] - b[0], ey = t[1] - b[1], el = (float) Math.max(1e-4, Math.hypot(ex, ey));
                float fx = -ey / el * aa, fy = ex / el * aa;
                float[] q = p.at(Math.max(0, Math.min(p.len(), sv + (i == 0 ? 1 : -1))));
                float[] c = p.at(sv);
                if ((q[0] - c[0]) * fx + (q[1] - c[1]) * fy > 0) { fx = -fx; fy = -fy; }
                Gfx.quad(g, t[0], t[1], b[0], b[1], b[0] + fx, b[1] + fy, t[0] + fx, t[1] + fy, top, bottom, Gfx.clear(bottom), Gfx.clear(top));
            }
            pt = t; pb = b; pnt = nt; pnb = nb;
        }
    }

    /** Bout adouci d'un ruban (1 px vers l'extérieur, le long de la tangente). */
    static void cap(GuiGraphics g, Path p, float sv, float off, float h, int dir, int top, int bottom) {
        float[] c = p.off(sv, off), n = p.normal(sv);
        float tx = -n[1], ty = n[0];
        float[] q = p.off(Math.min(p.len(), sv + 1), off);
        if ((q[0] - c[0]) * tx + (q[1] - c[1]) * ty < 0) { tx = -tx; ty = -ty; }
        tx *= dir * 1.1f; ty *= dir * 1.1f;
        float ax = c[0] - n[0] * h, ay = c[1] - n[1] * h, bx = c[0] + n[0] * h, by = c[1] + n[1] * h;
        Gfx.quad(g, ax, ay, bx, by, bx + tx, by + ty, ax + tx, ay + ty, top, bottom, Gfx.clear(bottom), Gfx.clear(top));
    }

    static int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f)), gg = Math.min(255, (int) (((c >> 8) & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
        return (c & 0xFF000000) | r << 16 | gg << 8 | b;
    }

    /**
     * Barre continue le long de l'aile, remplie depuis l'extérieur : rail de verre sombre à filet fin, remplissage en
     * dégradé avec halo et reflet, fines encoches tous les 10 %, curseur lumineux en bout de remplissage.
     */
    static void bar(GuiGraphics g, Path p, float s, double f, int lo, int hi, boolean blink) {
        float T = 5.2f * s, px = Math.max(1f, s * 0.42f), k = T * 0.55f;
        float L = p.len(), e = (float) (L * Math.max(0, Math.min(1, f)));
        // rail biseauté
        slant(g, p, k, L - k, 0, T + 2 * px, k, 0x70B8CCD6, 0x70B8CCD6);
        slant(g, p, k + px, L - k - px, 0, T, k, 0xB00A1319, 0xC0060B0F);
        if (e > k + 0.5f) {
            int top = blink ? 0xFFFFFFFF : hi, bot = blink ? 0xFFFFFFFF : lo;
            ribbon(g, p, k, e, 0, T + 6 * s, Gfx.a(lo, 0.08f), Gfx.a(lo, 0.08f));
            ribbon(g, p, k, e, 0, T + 3 * s, Gfx.a(lo, 0.16f), Gfx.a(lo, 0.16f));
            float fe = Math.min(e, L - k - px);
            slant(g, p, k + px, fe, 0, T, k, top, bot);
            // hachures diagonales très légères dans le remplissage
            for (float sv = k + 3 * s; sv < fe - 2 * s; sv += 3.2f * s) slant(g, p, sv, sv + px * 0.8f, 0, T - 2 * px, k, 0x22FFFFFF, 0x10FFFFFF);
            ribbon(g, p, k + px * 2, fe - k, -T / 2 + px * 1.3f, px, 0x80FFFFFF, 0x80FFFFFF);
            if (e < L - k - px) slant(g, p, Math.max(k, e - px * 0.8f), e + px * 0.8f, 0, T + 3 * s, k, 0xF0FFFFFF, 0xF0FFFFFF);
        }
        // encoches diagonales tous les 10 %
        for (int i = 1; i < CELLS; i++) {
            float sv = L * i / CELLS;
            int c = sv < e ? 0x80000000 : 0x40B8CCD6;
            slant(g, p, sv - px * 0.6f, sv + px * 0.6f, 0, T, k, c, c);
        }
        float yb = T / 2 + 2.6f * s, q0 = L * 0.30f, q = L * 0.50f;
        rampLine(g, p, q0, q, yb, px, 0x00E8F0F4, 0x80E8F0F4);
        ribbon(g, p, q, L - 2 * s, yb, px, 0x80E8F0F4, 0x80E8F0F4);
    }

    /** Filet dont la couleur passe de c0 à c1 le long du chemin. */
    static void rampLine(GuiGraphics g, Path p, float s0, float s1, float off, float w, int c0, int c1) {
        int n = 12;
        for (int i = 0; i < n; i++) {
            float a = s0 + (s1 - s0) * i / n, b = s0 + (s1 - s0) * (i + 1) / n;
            int c = Gfx.mix(c0, c1, (i + 0.5f) / n);
            ribbon(g, p, a, b + 0.5f, off, w, c, c);
        }
    }

    /** Losange lissé : plein, à moitié (côté extérieur) ou vide (filet). */
    static void diamond(GuiGraphics g, float x, float y, float r, int units, int color, int outerSide, float px) {
        float[] xs = {x, x + r, x, x - r}, ys = {y - r, y, y + r, y};
        if (units == 2) {
            Gfx.poly(g, xs, ys, new int[]{Gfx.mix(color, 0xFFFFFFFF, 0.35f), color, shade(color, 0.75f), color});
            return;
        }
        Gfx.poly(g, xs, ys, new int[]{0xB00A1319, 0xB00A1319, 0xB00A1319, 0xB00A1319});
        if (units == 1) {
            float sx = outerSide < 0 ? -1 : 1;
            Gfx.poly(g, new float[]{x, x + sx * r, x}, new float[]{y - r, y, y + r}, new int[]{color, color, color});
        }
        Gfx.strokePx(g, xs, ys, true, px, units == 1 ? color : 0xB09FC4E0, units == 1 ? color : 0xB09FC4E0);
    }

    static void diamonds(GuiGraphics g, Path p, float s, int v, int color, int outerSide) {
        float L = p.len(), cell = L / CELLS, px = Math.max(1f, s * 0.42f);
        for (int i = 0; i < CELLS; i++) {
            float[] c = p.off(i * cell + cell / 2, -5.2f * s / 2 - 5f * s);
            diamond(g, c[0], c[1], 2.9f * s, Math.max(0, Math.min(2, v - i * 2)), color, outerSide, px);
        }
    }

    /**
     * Texte vectoriel posé lettre par lettre le long de l'aile (il suit la courbe). Centré sur l'abscisse curviligne
     * at, à la distance off de la ligne médiane ; dir = +1 si le chemin va de gauche à droite, -1 sinon.
     */
    static void curved(GuiGraphics g, Font f, String key, int kc, String val, Path p, float at, float off, int dir, float s) {
        // la ligne de pose est la courbe décalée elle-même : l'espacement reste régulier dans les virages
        Path q = new Path();
        float step = 1.5f * s;
        for (float sv = 0; sv <= p.len(); sv += step) { float[] c = p.off(sv, off); q.add(c[0], c[1]); }
        float[] last = p.off(p.len(), off); q.add(last[0], last[1]);
        // lissage (moyenne glissante) : la courbe décalée ne se plie pas dans les virages serrés
        int n = q.pts.size(), w = 9;
        List<float[]> sm = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            float sx = 0, sy = 0; int c = 0;
            for (int j = Math.max(0, i - w); j <= Math.min(n - 1, i + w); j++) { sx += q.pts.get(j)[0]; sy += q.pts.get(j)[1]; c++; }
            sm.add(new float[]{sx / c, sy / c});
        }
        q.pts.clear(); q.pts.addAll(sm);
        q.done();
        float k = q.len() / Math.max(1e-3f, p.len());
        String all = key + "  " + val;
        float track = 0.7f;
        float W = Gfx.spacedWidth(f, all, track, true) * s;
        float pos = at * k - dir * W / 2;
        for (int i = 0; i < all.length(); i++) {
            String ch = String.valueOf(all.charAt(i));
            float cw = Gfx.width(f, ch, true) * s;
            float mid = pos + dir * cw / 2;
            float[] c = q.at(mid);
            float[] a = q.at(Math.max(0, mid - 4 * s)), b = q.at(Math.min(q.len(), mid + 4 * s));
            float ang = (float) Math.atan2((b[1] - a[1]) * dir, (b[0] - a[0]) * dir);
            if (ch.charAt(0) != ' ') {
                g.pose().pushPose();
                g.pose().translate(c[0], c[1], 0);
                g.pose().mulPose(new org.joml.Quaternionf().rotateZ(ang));
                g.pose().scale(s, s, 1);
                int col = i < key.length() ? kc : TXT;
                Gfx.text(g, f, ch, -cw / s / 2 + 0.4f, -4.2f + 0.4f, 0x90000000, true);
                Gfx.text(g, f, ch, -cw / s / 2, -4.2f, col, true);
                g.pose().popPose();
            }
            pos += dir * (cw + track * s);
        }
    }

    /** Température ressentie : la pièce, sinon le vide ou le climat du lieu. */
    static float temperature(Minecraft mc, Player p) {
        var env = ClientEnvironment.current();
        if (env != null && env.inCompartment() && !Float.isNaN(env.tempC())) return env.tempC();
        String dim = p.level().dimension().location().getPath();
        if (dim.contains("space") || dim.contains("hyperspace") || dim.contains("orbit")) return -270;
        if (env != null && env.managed() && env.pressureKPa() < 5) return -150;
        return Math.round(p.level().getBiome(p.blockPosition()).value().getBaseTemperature() * 25f);
    }

    /* ================================================================ rendu */

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!enabled() || p == null || mc.options.hideGui || p.isSpectator() || mc.getDebugOverlay().showDebugScreen()) return;
        float s = (float) mc.getWindow().getGuiScale();
        float cx = g.guiWidth() / 2f, sh = g.guiHeight();
        Font font = mc.font;
        int tick = p.tickCount;
        boolean survival = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        float px = Math.max(1f, s * 0.42f);
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        Path L = wing(cx, sh, s, -1), R = wing(cx, sh, s, 1);
        String hpTxt = "", o2Txt = "", o2Key = "O²";
        int food = p.getFoodData().getFoodLevel(), armor = p.getArmorValue();
        JsonObject d = ClientHealth.get(p.getId());
        if (survival) {
            double hf = p.getHealth() / Math.max(1, p.getMaxHealth());
            JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
            if (parts != null && !parts.isEmpty()) {
                double tot = 0, max = 0;
                for (var e : parts) { tot += e.getAsJsonObject().get("hp").getAsDouble(); max += e.getAsJsonObject().get("max").getAsDouble(); }
                hf = Math.min(hf, tot / Math.max(1, max));
            }
            bar(g, L, s, hf, RED, RED_HI, hf < 0.25 && (tick / 8) % 2 == 0);
            diamonds(g, L, s, armor, ARMOR, -1);
            hpTxt = Integer.toString((int) Math.round(hf * p.getMaxHealth()));
            O2 o = oxygen(p);
            boolean water = !o.tank() && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            double of = water ? Math.max(0, p.getAirSupply()) / (double) p.getMaxAirSupply() : o.tank() ? o.amount() / Math.max(1e-9, o.cap()) : 0;
            bar(g, R, s, of, of < 0.2 ? 0xFFD83040 : BLUE, of < 0.2 ? 0xFFFF7070 : BLUE_HI, of < 0.15 && (o.consuming() || water) && (tick / 8) % 2 == 0);
            diamonds(g, R, s, food, FOOD, 1);
            if (water) { o2Key = "SOUFFLE"; o2Txt = Math.round(of * 100) + " %"; }
            else if (!o.tank()) o2Txt = "EXT";
            else if (o.consuming()) o2Txt = String.format(Locale.ROOT, "%02d:%02d", (int) (o.seconds() / 60), (int) (o.seconds() % 60));
            else o2Txt = Integer.toString((int) Math.round(of * 20));
        }
        // --- température : trapèze (petite base en haut) posé sur la barre d'outils
        float t = temperature(mc, p);
        int tc = t < 5 ? 0xFF5FA8FF : t > 30 ? 0xFFFF5A4A : t > 25 ? 0xFFF5A83A : 0xFFD0444E;
        {
            float y0 = (sh - 38.5f) * s, y1 = (sh - 26.5f) * s, wt = 15 * s, wb = 22 * s, X = cx * s;
            Gfx.poly(g, new float[]{X - wt, X + wt, X + wb, X - wb}, new float[]{y0, y0, y1, y1},
                    new int[]{Gfx.a(shade(tc, 0.42f), 0.85f), Gfx.a(shade(tc, 0.42f), 0.85f), Gfx.a(shade(tc, 0.2f), 0.92f), Gfx.a(shade(tc, 0.2f), 0.92f)});
            Gfx.strokePx(g, new float[]{X - wt, X + wt, X + wb, X - wb}, new float[]{y0, y0, y1, y1}, true, px, tc, tc);
            Gfx.strokePx(g, new float[]{X - wt + 3 * s, X + wt - 3 * s}, new float[]{y0 + 1.6f * px, y0 + 1.6f * px}, false, px, Gfx.a(0xFFFFFFFF, 0.25f), Gfx.a(0xFFFFFFFF, 0.25f));
        }
        // --- carburant sous la barre d'outils
        ItemStack jp = Jetpack.stack(p);
        double ff = jp.isEmpty() ? -1 : JetpackItem.fuel(jp) / JetpackItem.CAPACITY;
        g.pose().popPose();
        if (ff >= 0) {
            float x0 = cx - 91, w = 182, y0 = sh - 4.8f, h = 3.8f;
            Gfx.roundRect(g, x0, y0, w, h, 1.9f, 0xC0101A21, 0xC0080E12);
            float fw = (float) (w * Math.max(0, Math.min(1, ff)));
            if (fw > 2) {
                Gfx.glow(g, x0, y0, fw, h, 1.9f, 0x40F07A1E, 2.5f);
                Gfx.roundRect(g, x0, y0, fw, h, 1.9f, ff < 0.15 && (tick / 8) % 2 == 0 ? 0xFFFFFFFF : FUEL_HI, FUEL);
            }
        }
        // --- textes (police vectorielle)
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        if (survival) {
            float low = 24 * s, top = L.len() * 0.42f, dn = 5.2f * s / 2 + 6.4f * s, up = -5.2f * s / 2 - 15f * s;
            curved(g, font, "VIE", 0xFFFF8A92, hpTxt, L, low, dn, 1, s);
            if (armor > 0) curved(g, font, "ARMURE", 0xFF8CC8FF, Integer.toString(armor), L, top, up, 1, s);
            curved(g, font, o2Key, 0xFF8CC8FF, o2Txt, R, low, dn, -1, s);
            curved(g, font, "FAIM", 0xFFE0AE50, Integer.toString(food), R, top, up, -1, s);
        }
        g.pose().popPose();
        String ts = Math.round(t) + "°";
        Gfx.text(g, font, ts, cx - Gfx.width(font, ts, true) / 2f, sh - 36.4f, 0xFFFFFFFF, true);
        if (ff >= 0) {
            String fs = "CARBURANT  " + Math.round(ff * 100) + " %";
            g.pose().pushPose();
            float k = 0.62f;
            g.pose().translate(cx - Gfx.width(font, fs, true) * k / 2f, sh - 4.75f, 0);
            g.pose().scale(k, k, 1);
            Gfx.text(g, font, fs, 0.6f, 0.6f, 0x99000000, true);
            Gfx.text(g, font, fs, 0, 0, 0xFFFFF4E8, true);
            g.pose().popPose();
        }
        // --- silhouette des blessures, sang, symptômes
        JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
        if (survival && parts != null) {
            int bx = (int) (cx - 188), by = (int) (sh - 34);
            ClientHealth.drawBody(g, bx, by, 1, parts, -1, tick);
            double blood = d.get("blood").getAsDouble() / 5000.0;
            if (blood < 0.95) { g.fill(bx - 1, by + 18, bx + 9, by + 19, 0xAA0A1418); g.fill(bx - 1, by + 18, bx - 1 + (int) (10 * blood), by + 19, blood > 0.7 ? 0xFFB01E30 : (tick / 6) % 2 == 0 ? 0xFFFF3040 : 0xFF701020); }
            JsonArray sym = d.getAsJsonArray("symptoms");
            String line = d.get("morphine").getAsInt() > 0 ? "Sous morphine" : "";
            if (!sym.isEmpty()) { StringBuilder sb = new StringBuilder(); for (var x : sym) { if (sb.length() > 0) sb.append(" · "); sb.append(x.getAsString()); } line = line.isEmpty() ? sb.toString() : line + " · " + sb; }
            if (!line.isEmpty()) Gfx.text(g, font, line, cx - 160, sh - 66, 0xFFF5A83A, true);
        }
    }
}
