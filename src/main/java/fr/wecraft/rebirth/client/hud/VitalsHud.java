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
    static final int RED = 0xFFE8404C, RED_HI = 0xFFFF8088, BLUE = 0xFF2FB5E0, BLUE_HI = 0xFF8CE0FF;
    static final int ARMOR = 0xFF8FB8E8, FOOD = 0xFFE0A23A, FUEL = 0xFFF08A2E, FUEL_HI = 0xFFFFB060;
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
    static final int BLOCKS = 12;

    /** Coins d'un bloc biseauté entre a et b (le haut décalé de +k, le bas de -k), demi-épaisseur h. */
    static float[][] block(Path p, float a, float b, float h, float k) {
        float L = p.len();
        float[] t0 = p.off(Math.max(0, Math.min(L, a + k)), -h), t1 = p.off(Math.max(0, Math.min(L, b + k)), -h);
        float[] b1 = p.off(Math.max(0, Math.min(L, b - k)), h), b0 = p.off(Math.max(0, Math.min(L, a - k)), h);
        return new float[][]{{t0[0], t1[0], b1[0], b0[0]}, {t0[1], t1[1], b1[1], b0[1]}};
    }

    /**
     * Barre en blocs biseautés séparés (inspirée de la référence) : chaque bloc plein a sa couleur, un liseré clair
     * sur le dessus et un léger dégradé le long de l'aile ; le dernier bloc se remplit en partie ; les blocs vides
     * restent lisibles sur fond clair comme sombre (verre sombre + filet). Halo doux sous la partie pleine et filet
     * blanc fin sous le palier haut.
     */
    static void bar(GuiGraphics g, Path p, float s, double f, int lo, int hi, boolean blink) {
        float T = 6f * s, h = T / 2, px = Math.max(1f, s * 0.42f), k = T * 0.42f, gap = 1.6f * s;
        float L = p.len(), usable = L - 2 * k, cell = (usable - gap * (BLOCKS - 1)) / BLOCKS;
        double ff = Math.max(0, Math.min(1, f));
        float e = (float) (ff * BLOCKS);
        // halo sous la partie pleine
        if (ff > 0) {
            float ee = k + (float) (usable * ff);
            ribbon(g, p, k, ee, 0, T + 7 * s, Gfx.a(lo, 0.07f), Gfx.a(lo, 0.07f));
            ribbon(g, p, k, ee, 0, T + 3.5f * s, Gfx.a(lo, 0.13f), Gfx.a(lo, 0.13f));
        }
        for (int i = 0; i < BLOCKS; i++) {
            float a = k + i * (cell + gap), b = a + cell;
            float fill = Math.max(0, Math.min(1, e - i));
            float t = (i + 0.5f) / BLOCKS;
            int base = blink ? 0xFFFFFFFF : Gfx.mix(lo, hi, t * 0.6f);
            if (fill < 1) {
                float[][] q = block(p, a, b, h, k);
                Gfx.poly(g, q[0], q[1], new int[]{0xA00A1319, 0xA00A1319, 0xB0060B0F, 0xB0060B0F});
                Gfx.strokePx(g, q[0], q[1], true, px, 0x90C8D8E2, 0x90C8D8E2);
            }
            if (fill > 0) {
                float bb = a + cell * fill;
                float[][] q = block(p, a, bb, h, k);
                int top = Gfx.mix(base, 0xFFFFFFFF, 0.18f), bot = shade(base, 0.78f);
                Gfx.poly(g, q[0], q[1], new int[]{top, top, bot, bot});
                // liseré clair sur le dessus du bloc
                float[][] r = block(p, a + px * 0.4f, bb - px * 0.4f, h, k);
                float[] u0 = {r[0][0], r[1][0]}, u1 = {r[0][1], r[1][1]};
                Gfx.strokePx(g, new float[]{u0[0], u1[0]}, new float[]{u0[1] + px * 0.9f, u1[1] + px * 0.9f}, false, px, Gfx.mix(base, 0xFFFFFFFF, 0.6f), Gfx.mix(base, 0xFFFFFFFF, 0.6f));
            }
        }
        // filet blanc fin au-dessus du palier bas, qui s'éteint dans la montée (le palier haut touche la barre d'outils)
        float yb = -h - 1.6f * s;
        ribbon(g, p, 1.5f * s, L * 0.22f, yb, px, 0x90F2F6F8, 0x90F2F6F8);
        rampLine(g, p, L * 0.22f, L * 0.42f, yb, px, 0x90F2F6F8, 0x00F2F6F8);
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

    /**
     * Petits carrés posés le long de l'aile (orientés selon la courbe, comme sur la référence) : pleins, à moitié (moitié
     * extérieure) ou vides (verre sombre + filet, visibles sur tout fond).
     */
    static void diamonds(GuiGraphics g, Path p, float s, int v, int color, int outerSide) {
        float L = p.len(), k = 6f * s * 0.42f, cell = (L - 2 * k) / CELLS, r = 2.4f * s, px = Math.max(1f, s * 0.4f);
        for (int i = 0; i < CELLS; i++) {
            float sv = k + i * cell + cell / 2;
            float[] c = p.off(sv, -3f * s - 5.4f * s), n = p.normal(sv);
            float tx = -n[1], ty = n[0];
            float[] xs = new float[4], ys = new float[4];
            float[][] sg = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
            for (int j = 0; j < 4; j++) { xs[j] = c[0] + (tx * sg[j][0] + n[0] * sg[j][1]) * r; ys[j] = c[1] + (ty * sg[j][0] + n[1] * sg[j][1]) * r; }
            int u = Math.max(0, Math.min(2, v - i * 2));
            int top = Gfx.mix(color, 0xFFFFFFFF, 0.3f), bot = shade(color, 0.8f);
            if (u == 2) { Gfx.poly(g, xs, ys, new int[]{top, top, bot, bot}); continue; }
            Gfx.poly(g, xs, ys, new int[]{0xA00A1319, 0xA00A1319, 0xA00A1319, 0xA00A1319});
            if (u == 1) {
                // moitié côté extérieur de l'aile (début du chemin)
                float[] hx = {xs[0], (xs[0] + xs[1]) / 2, (xs[3] + xs[2]) / 2, xs[3]}, hy = {ys[0], (ys[0] + ys[1]) / 2, (ys[3] + ys[2]) / 2, ys[3]};
                Gfx.poly(g, hx, hy, new int[]{top, top, bot, bot});
            }
            Gfx.strokePx(g, xs, ys, true, px, u == 1 ? color : 0xA0C8D8E2, u == 1 ? color : 0xA0C8D8E2);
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

    /** Pente commune de tous les biseaux (décalage horizontal par unité de hauteur). */
    static final float SLOPE = 0.6f;
    static final int PLATE = 0xC00A1016, EDGE = 0x55FFFFFF, MUTED = 0xFF8C9BA6, DIM = 0x50FFFFFF;

    /**
     * Jauge principale : plaque sombre biseautée, remplissage plat (léger dégradé vertical, filet clair en haut, bord
     * net en bout). side = -1 : aile gauche (« / », se remplit depuis la gauche) ; +1 : aile droite (miroir).
     */
    static void gauge(GuiGraphics g, float x, float y, float w, float h, double f, int col, int side, boolean blink) {
        float sk = -side * h * SLOPE, pad = 1.2f;
        Gfx.para(g, x - pad, y - pad, w + 2 * pad, h + 2 * pad, -side * (h + 2 * pad) * SLOPE, PLATE, PLATE);
        Gfx.para(g, x, y, w, h, sk, 0x30FFFFFF, 0x18FFFFFF);
        float fw = (float) (w * Math.max(0, Math.min(1, f)));
        if (fw > 0.3f) {
            int c = blink ? 0xFFFFFFFF : col;
            float fx = side < 0 ? x : x + w - fw;
            Gfx.para(g, fx, y, fw, h, sk, Gfx.mix(c, 0xFFFFFFFF, 0.22f), shade(c, 0.82f));
            Gfx.para(g, fx + (side < 0 ? sk * 0.1f : 0), y, fw, Math.max(0.5f, h * 0.18f), sk * 0.18f, Gfx.a(0xFFFFFFFF, 0.35f), Gfx.a(0xFFFFFFFF, 0.1f));
        }
    }

    /** Rangée de petits segments biseautés (armure, faim) : v sur 20, demi-segment possible. */
    static void pips(GuiGraphics g, float x, float y, float w, float h, int v, int col, int side) {
        int n = 10;
        float gap = 1.4f, cw = (w - gap * (n - 1)) / n, sk = -side * h * SLOPE;
        for (int i = 0; i < n; i++) {
            int idx = side < 0 ? i : n - 1 - i;   // on remplit toujours depuis l'extérieur
            float cx = x + i * (cw + gap);
            int u = Math.max(0, Math.min(2, v - idx * 2));
            Gfx.para(g, cx, y, cw, h, sk, PLATE, PLATE);
            if (u == 2) Gfx.para(g, cx, y, cw, h, sk, Gfx.mix(col, 0xFFFFFFFF, 0.2f), shade(col, 0.85f));
            else if (u == 1) Gfx.para(g, side < 0 ? cx : cx + cw / 2, y, cw / 2, h, sk, Gfx.mix(col, 0xFFFFFFFF, 0.2f), shade(col, 0.85f));
            else Gfx.paraStroke(g, cx, y, cw, h, sk, Math.max(1f, Gfx.scale() * 0.35f), DIM);
        }
    }

    /** Onglet de valeur sous la jauge : libellé discret + grande valeur colorée + « /max » discret. */
    static void tab(GuiGraphics g, Font f, float x, float y, int side, String key, String val, String max, int col) {
        float k = 0.62f, kv = 0.9f;
        float wk = Gfx.spacedWidth(f, key, 1f, true) * k, wv = Gfx.width(f, val, true) * kv, wm = max.isEmpty() ? 0 : Gfx.width(f, max, true) * k;
        float w = wk + 5 + wv + (max.isEmpty() ? 0 : 1 + wm) + 9, h = 8.4f;
        float tx = side < 0 ? x : x - w;
        Gfx.para(g, tx, y, w, h, -side * h * SLOPE, PLATE, PLATE);
        float cx = tx + 4 + (side < 0 ? 0 : h * SLOPE);
        g.pose().pushPose(); g.pose().translate(cx, y + 2.6f, 0); g.pose().scale(k, k, 1);
        Gfx.spaced(g, f, key, 0, 0, MUTED, 1f, true);
        g.pose().popPose();
        cx += wk + 5;
        g.pose().pushPose(); g.pose().translate(cx, y + 0.9f, 0); g.pose().scale(kv, kv, 1);
        Gfx.text(g, f, val, 0, 0, col, true);
        g.pose().popPose();
        if (!max.isEmpty()) {
            g.pose().pushPose(); g.pose().translate(cx + wv + 1, y + 2.6f, 0); g.pose().scale(k, k, 1);
            Gfx.text(g, f, max, 0, 0, MUTED, true);
            g.pose().popPose();
        }
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!enabled() || p == null || mc.options.hideGui || p.isSpectator() || mc.getDebugOverlay().showDebugScreen()) return;
        float cx = g.guiWidth() / 2f, sh = g.guiHeight();
        Font font = mc.font;
        int tick = p.tickCount;
        boolean survival = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        // gabarit : deux blocs compacts de part et d'autre de la barre d'outils (±91), alignés sur elle
        float gw = 82, gh = 5.2f, inner = 121, yBar = sh - 18.5f, yPip = yBar - 6.2f, yTab = yBar + gh + 2.4f;
        JsonObject d = ClientHealth.get(p.getId());
        if (survival) {
            int food = p.getFoodData().getFoodLevel(), armor = p.getArmorValue();
            double hf = p.getHealth() / Math.max(1, p.getMaxHealth());
            JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
            if (parts != null && !parts.isEmpty()) {
                double tot = 0, max = 0;
                for (var e : parts) { tot += e.getAsJsonObject().get("hp").getAsDouble(); max += e.getAsJsonObject().get("max").getAsDouble(); }
                hf = Math.min(hf, tot / Math.max(1, max));
            }
            // gauche : armure au-dessus, vie, onglet
            float lx = cx - inner - gw;
            pips(g, lx + gh * SLOPE * 0.4f, yPip, gw * 0.62f, 2.6f, armor, ARMOR, -1);
            gauge(g, lx, yBar, gw, gh, hf, RED, -1, hf < 0.25 && (tick / 8) % 2 == 0);
            tab(g, font, lx - 2, yTab, -1, "VIE", Integer.toString((int) Math.round(hf * p.getMaxHealth())), "/" + (int) p.getMaxHealth(), 0xFFFF7A82);
            if (armor > 0) {
                String a = Integer.toString(armor);
                Gfx.text(g, font, a, lx + gw * 0.62f + 4, yPip - 2.6f, 0xFFB9D8FF, true);
            }
            // droite : faim au-dessus, oxygène, onglet
            float rx = cx + inner;
            O2 o = oxygen(p);
            boolean water = !o.tank() && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            double of = water ? Math.max(0, p.getAirSupply()) / (double) p.getMaxAirSupply() : o.tank() ? o.amount() / Math.max(1e-9, o.cap()) : 0;
            pips(g, rx + gw * 0.38f - gh * SLOPE * 0.4f, yPip, gw * 0.62f, 2.6f, food, FOOD, 1);
            gauge(g, rx, yBar, gw, gh, of, of < 0.2 ? 0xFFE5484D : BLUE, 1, of < 0.15 && (o.consuming() || water) && (tick / 8) % 2 == 0);
            String key = water ? "SOUFFLE" : "O²", val, max = "";
            if (water) val = Math.round(of * 100) + "%";
            else if (!o.tank()) val = "EXT";
            else if (o.consuming()) val = String.format(Locale.ROOT, "%02d:%02d", (int) (o.seconds() / 60), (int) (o.seconds() % 60));
            else { val = Integer.toString((int) Math.round(of * 20)); max = "/20"; }
            tab(g, font, rx + gw + 2, yTab, 1, key, val, max, 0xFF9BE3F5);
            String fv = Integer.toString(food);
            Gfx.text(g, font, fv, rx + gw * 0.38f - 4 - Gfx.width(font, fv, true), yPip - 2.6f, 0xFFF0C470, true);
        }
        // --- centre, au-dessus de la barre d'outils : température dans un onglet, carburant de part et d'autre
        float t = temperature(mc, p);
        int tc = t < 5 ? 0xFF6FB8FF : t > 30 ? 0xFFFF6A5A : t > 25 ? 0xFFF5A83A : 0xFF9BE3F5;
        String ts = Math.round(t) + "°";
        float tw = Math.max(22, Gfx.width(font, ts, true) + 10), th = 9, ty = sh - 37;
        Gfx.para(g, cx - tw / 2 - th * SLOPE / 2, ty, tw, th, 0, PLATE, PLATE);
        float s0 = Gfx.scale();
        {   // biseaux symétriques de l'onglet central
            float sx = Gfx.begin(g);
            float x0 = (cx - tw / 2) * sx, x1 = (cx + tw / 2) * sx, y0 = ty * sx, y1 = (ty + th) * sx, k = th * SLOPE * sx;
            Gfx.poly(g, new float[]{x0, x1, x1 + k, x0 - k}, new float[]{y0, y0, y1, y1}, new int[]{PLATE, PLATE, PLATE, PLATE});
            Gfx.strokePx(g, new float[]{x0 - k + 3 * sx, x1 + k - 3 * sx}, new float[]{y1 - 0.6f * sx, y1 - 0.6f * sx}, false, Math.max(1f, sx * 0.7f), tc, tc);
            Gfx.end(g);
        }
        Gfx.text(g, font, ts, cx - Gfx.width(font, ts, true) / 2f, ty + 0.6f, 0xFFFFFFFF, true);
        ItemStack jp = Jetpack.stack(p);
        double ff = jp.isEmpty() ? -1 : JetpackItem.fuel(jp) / JetpackItem.CAPACITY;
        if (ff >= 0) {
            float fy = ty + th / 2 - 1.1f, fh = 2.2f, half = 91 - tw / 2 - 8;
            double lf = Math.min(1, ff * 2), rf = Math.max(0, ff * 2 - 1);
            int fc = ff < 0.15 && (tick / 8) % 2 == 0 ? 0xFFFFFFFF : FUEL;
            // gauche : se remplit vers le centre ; droite : depuis le centre
            Gfx.para(g, cx - 91, fy, half, fh, 0, 0x90050A0E, 0x90050A0E);
            Gfx.para(g, cx - 91 + half * (1 - (float) lf), fy, half * (float) lf, fh, 0, fc, shade(fc, 0.85f));
            Gfx.para(g, cx + 91 - half, fy, half, fh, 0, 0x90050A0E, 0x90050A0E);
            Gfx.para(g, cx + 91 - half, fy, half * (float) rf, fh, 0, fc, shade(fc, 0.85f));
            String fs = "CARBURANT " + Math.round(ff * 100) + "%";
            float k = 0.55f;
            g.pose().pushPose(); g.pose().translate(cx + 91 - Gfx.spacedWidth(font, fs, 0.8f, true) * k, fy - 5.4f, 0); g.pose().scale(k, k, 1);
            Gfx.spaced(g, font, fs, 0, 0, MUTED, 0.8f, true);
            g.pose().popPose();
        }
        // --- silhouette des blessures, sang, symptômes (au-dessus de l'aile gauche)
        JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
        if (survival && parts != null) {
            int bx = (int) (cx - inner - gw), by = (int) (sh - 52);
            ClientHealth.drawBody(g, bx, by, 1, parts, -1, tick);
            double blood = d.get("blood").getAsDouble() / 5000.0;
            if (blood < 0.95) { g.fill(bx - 1, by + 18, bx + 9, by + 19, 0xAA0A1418); g.fill(bx - 1, by + 18, bx - 1 + (int) (10 * blood), by + 19, blood > 0.7 ? 0xFFB01E30 : (tick / 6) % 2 == 0 ? 0xFFFF3040 : 0xFF701020); }
            JsonArray sym = d.getAsJsonArray("symptoms");
            String line = d.get("morphine").getAsInt() > 0 ? "Sous morphine" : "";
            if (!sym.isEmpty()) { StringBuilder sb = new StringBuilder(); for (var x : sym) { if (sb.length() > 0) sb.append(" · "); sb.append(x.getAsString()); } line = line.isEmpty() ? sb.toString() : line + " · " + sb; }
            if (!line.isEmpty()) Gfx.text(g, font, line, bx + 14, by + 4, 0xFFF5A83A, true);
        }
    }
}
