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

    /* ================================================================ oxygène */
    private static double lastAmount = -1, shownLeft = -1;
    private static long lastDrop, shownAt;

    record O2(double amount, double cap, boolean tank, boolean consuming, double seconds) {}

    /**
     * Réserve d'air portée et temps qui reste. La respiration tire toujours le même débit (réglage du serveur) : le temps se
     * calcule, il ne s'estime plus. Entre deux relevés du serveur, le compte descend seconde par seconde ; il ne remonte que si
     * la réserve a vraiment été remplie.
     */
    static O2 oxygen(Player p) {
        double amount = 0, cap = 0;
        boolean tank = false;
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (EvaSuitItem.isTank(chest)) { amount += Math.min(EvaSuitItem.capacity(chest), LifepackItem.oxygen(chest)); cap += EvaSuitItem.capacity(chest); tank = true; }
        ItemStack back = fr.wecraft.rebirth.health.Gear.lifepack(p);
        if (back.getItem() instanceof LifepackItem) { amount += LifepackItem.oxygen(back); cap += LifepackItem.capacity(); tank = true; }
        long now = System.currentTimeMillis();
        if (lastAmount >= 0 && amount < lastAmount - 1e-9) lastDrop = now;
        double left = amount / Math.max(1e-9, fr.wecraft.rebirth.RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get());
        boolean consuming = tank && now - lastDrop < 5000;
        if (!consuming) shownLeft = left;
        else {
            double guess = shownLeft - Math.min(2, (now - shownAt) / 1000.0);
            shownLeft = shownLeft < 0 || Math.abs(guess - left) > 4 ? left : Math.max(left - 1.2, Math.min(guess, left + 1.5));
        }
        shownAt = now; lastAmount = amount;
        return new O2(amount, cap, tank, consuming, Math.max(0, shownLeft));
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
    static final float WING_XO = 150, WING_X1 = 113, WING_X2 = 92, WING_XI = 18.5f;

    static Path wing(float cx, float sh, float s, int dir) { return wing(cx, sh, s, dir, WING_XI); }

    /** xi : distance au centre où l'aile s'arrête, côté intérieur. */
    static Path wing(float cx, float sh, float s, int dir, float xi) {
        Path p = new Path();
        float xo = WING_XO, x1 = WING_X1, x2 = WING_X2, yLow = 17f, yHigh = 31.5f;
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
        slant(g, p, s0, s1, off, w, k, k, top, bottom);
    }

    /** Décalage de biseau en (sv) pour qu'une coupe suive la direction écran fixe D (toutes les coupes parallèles). */
    static float kFix(Path p, float sv, float h, float dx, float dy) {
        float[] a = p.at(Math.max(0, sv - 0.75f)), b = p.at(Math.min(p.len(), sv + 0.75f)), n = p.normal(sv);
        float tx = b[0] - a[0], ty = b[1] - a[1], tl = (float) Math.max(1e-4, Math.hypot(tx, ty));
        tx /= tl; ty /= tl;
        float nd = n[0] * dx + n[1] * dy;
        return Math.abs(nd) < 1e-3 ? 0 : -h * (tx * dx + ty * dy) / nd;
    }

    /** Ruban dont les deux bouts sont coupés selon la pente commune (SLOPE) de l'aile : « / » à gauche, « \\ » à droite. */
    static void cut(GuiGraphics g, Path p, float s0, float s1, float off, float w, int side, int top, int bottom) {
        float dx = side < 0 ? SLOPE : -SLOPE, dy = -1, l = (float) Math.hypot(dx, dy);
        dx /= l; dy /= l;
        float k0 = kFix(p, s0, w / 2, dx, dy), k1 = kFix(p, s1, w / 2, dx, dy);
        slant(g, p, s0, s1, off, w, k0, k1, top, bottom);
    }

    static void slant(GuiGraphics g, Path p, float s0, float s1, float off, float w, float k0, float k1, int top, int bottom) {
        if (s1 <= s0) return;
        int n = Math.max(1, (int) Math.ceil((s1 - s0) / 2.5f));
        float h = w / 2, aa = 1.1f;
        float[] pt = null, pb = null, pnt = null, pnb = null;
        for (int i = 0; i <= n; i++) {
            float sv = s0 + (s1 - s0) * i / n, k = k0 + (k1 - k0) * i / n;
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
        if (env != null && !Float.isNaN(env.tempC())) return env.tempC();   // pièce, ou sol d'une planète
        String dim = p.level().dimension().location().getPath();
        if (dim.contains("space") || dim.contains("hyperspace") || dim.contains("orbit")) return -270;
        if (env != null && env.managed() && env.pressureKPa() < 5) return -150;
        return Math.round(p.level().getBiome(p.blockPosition()).value().getBaseTemperature() * 25f);
    }

    /* ================================================================ rendu */

    /** Pente commune de tous les biseaux (décalage horizontal par unité de hauteur). */
    static final float SLOPE = 0.6f;
    static final int PLATE = 0xC00A1016, MUTED = 0xFF8C9BA6, DIM = 0x50FFFFFF;

    /**
     * Jauge le long de l'aile (forme du schéma) : plaque sombre, remplissage plat à léger dégradé et reflet fin, bouts
     * coupés selon la pente commune — toutes les coupes d'une aile sont parallèles à l'écran.
     */
    static void gauge(GuiGraphics g, Path p, float s, double f, int col, int side, boolean blink) {
        float T = 4.6f * s, pad = 1.2f * s, L = p.len(), m = T;
        cut(g, p, m - pad, L - m + pad, 0, T + 2 * pad, side, PLATE, PLATE);
        cut(g, p, m, L - m, 0, T, side, 0x26FFFFFF, 0x12FFFFFF);
        float e = m + (float) ((L - 2 * m) * Math.max(0, Math.min(1, f)));
        if (e > m + 0.5f) {
            int c = blink ? 0xFFFFFFFF : col;
            // bout de départ : pente commune ; tête du remplissage : biseau constant par rapport à la barre, qui reste
            // net même au milieu de la montée
            float dx = side < 0 ? SLOPE : -SLOPE, dy = -1, l = (float) Math.hypot(dx, dy);
            float k0 = kFix(p, m, T / 2, dx / l, dy / l), kh = T / 2 * SLOPE;
            boolean full = e >= L - m - 0.5f;
            float k1 = full ? kFix(p, L - m, T / 2, dx / l, dy / l) : kh;
            slant(g, p, m, e, 0, T, k0, k1, Gfx.mix(c, 0xFFFFFFFF, 0.2f), shade(c, 0.8f));
            // reflet : fin filet sous le bord haut, coupé dans le même biseau que le remplissage
            float hw = Math.max(1f, T * 0.16f), ho = -T / 2 + T * 0.2f;
            float kk0 = k0 * (hw / T), kk1 = k1 * (hw / T);
            slant(g, p, m + T * 0.5f, e - T * 0.25f, ho, hw, kk0, kk1, Gfx.a(0xFFFFFFFF, 0.38f), Gfx.a(0xFFFFFFFF, 0.38f));
        }
    }

    /**
     * Courbe parallèle à l'aile, d px au-dessus : enveloppe des cercles (elle ne se replie pas dans le creux de la montée,
     * contrairement à un simple décalage), puis lissée.
     */
    static Path above(Path p, float s, float d) {
        List<float[]> src = new ArrayList<>();
        for (float sv = 0; sv <= p.len(); sv += 0.75f * s) src.add(p.at(sv));
        float xa = p.pts.get(0)[0], xb = p.pts.get(p.pts.size() - 1)[0];
        int n = Math.max(2, (int) (Math.abs(xb - xa) / (0.75f * s)));
        float[] y = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float x = xa + (xb - xa) * i / n, best = Float.MAX_VALUE;
            for (float[] q : src) { float dx = x - q[0]; if (Math.abs(dx) < d) best = Math.min(best, q[1] - (float) Math.sqrt(d * d - dx * dx)); }
            y[i] = best;
        }
        Path out = new Path();
        int r = 3;
        for (int i = 0; i <= n; i++) {
            float sum = 0; int c = 0;
            for (int j = Math.max(0, i - r); j <= Math.min(n, i + r); j++) { sum += y[j]; c++; }
            out.add(xa + (xb - xa) * i / n, sum / c);
        }
        out.done();
        return out;
    }

    /**
     * Rangée de 10 segments (armure, faim) au-dessus de la jauge ; v sur 20, demi-segment possible. Les deux bouts tombent
     * dans le prolongement des diagonales de la jauge du dessous. reserve (satiété, sur 20) : liseré clair posé sur le haut
     * des segments encore couverts ; tant qu'il en reste, la faim ne descend pas.
     */
    static void pips(GuiGraphics g, Path p, float cx, float sh, float s, int v, int col, int side, float reserve) {
        float T = 2.4f * s, d = 4.6f * s / 2 + 1.2f * s + 1.6f * s + T / 2, gap = 1.7f * s, k = T / 2 * SLOPE, px = Math.max(1f, s * 0.35f);
        Path q = above(wing(cx, sh, s, side, 10f), s, d);
        // bout de la plaque de la jauge (distance au centre), remonté le long de la pente commune jusqu'aux segments
        float in = Math.abs(p.pts.get(p.pts.size() - 1)[0] - cx * s) + 3.4f * s - SLOPE * d;
        float s0 = 3.4f * s + SLOPE * d, s1 = q.len() - (in - Math.abs(q.pts.get(q.pts.size() - 1)[0] - cx * s));
        float cell = (s1 - s0 - gap * 9) / 10;
        int hi = Gfx.mix(col, 0xFFFFFFFF, 0.2f), lo = shade(col, 0.85f);
        for (int i = 0; i < 10; i++) {
            float a = s0 + i * (cell + gap), b = a + cell;
            int u = Math.max(0, Math.min(2, v - i * 2));
            slant(g, q, a, b, 0, T, k, k, PLATE, PLATE);
            if (u == 2) slant(g, q, a, b, 0, T, k, k, hi, lo);
            else if (u == 1) slant(g, q, a, (a + b) / 2, 0, T, k, k, hi, lo);
            else if (u == 0) slant(g, q, a + px, b - px, 0, T - 2 * px, k * (T - 2 * px) / T, k * (T - 2 * px) / T, 0x1CFFFFFF, 0x1CFFFFFF);
            float cover = Math.max(0, Math.min(1, reserve / 2 - i));
            if (cover > 0.04f) { float lw = Math.max(1f, 0.75f * s), up = -(T / 2 - lw / 2), sh2 = k * 0.75f; slant(g, q, a + sh2, a + sh2 + (b - a) * cover, up, lw, 0, 0, 0xFFFFF3D6, 0xFFFFF3D6); }
        }
    }

    /** Libellé + valeur, ancré contre x (side -1 : texte à gauche de x ; +1 : à droite). */
    static void label(GuiGraphics g, Font f, String key, int kc, String val, float x, float y, int side) {
        float k = 0.78f, kw = Gfx.spacedWidth(f, key, 0.8f, true) * k, vw = Gfx.width(f, val, true) * k, w = kw + 3.5f + vw;
        float x0 = side < 0 ? x - w : x;
        g.pose().pushPose(); g.pose().translate(x0, y, 0); g.pose().scale(k, k, 1);
        Gfx.spaced(g, f, key, 0.6f, 0.6f, 0x90000000, 0.8f, true);
        Gfx.spaced(g, f, key, 0, 0, kc, 0.8f, true);
        g.pose().popPose();
        g.pose().pushPose(); g.pose().translate(x0 + kw + 3.5f, y, 0); g.pose().scale(k, k, 1);
        Gfx.text(g, f, val, 0.6f, 0.6f, 0x90000000, true);
        Gfx.text(g, f, val, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    /** Forme d'un creux (px) : pour chaque colonne, l'abscisse et le haut ; bas commun. La colonne 0 touche la case. */
    record Hollow(float[] xs, float[] top, float yb) {
        float ya() { return top[0]; }
    }

    /**
     * Creux au bout de la barre d'outils : côté droit contre la case, petit plat au niveau du bas de son coin coupé, puis
     * le dessus suit la montée de l'aile (écart constant) jusqu'à un bout droit, court. inset : marge intérieure.
     */
    static Hollow hollow(Path p, float cx, float sh, float s, int side, float inset) {
        float xa = 91 + inset, xe = 109.3f - inset, flat = (sh - 26 + HotbarHud.CUT * Gfx.CHAMFER + inset) * s, d = (2.3f + 1.2f + 1.4f + inset) * s;
        List<float[]> c = new ArrayList<>();   // dessous de l'aile, de l'intérieur vers l'extérieur : distance au centre, hauteur
        for (float sv = p.len(); sv >= 0; sv -= 0.6f * s) { float[] o = p.off(sv, d); c.add(new float[]{Math.abs(o[0] - cx * s), o[1]}); }
        int n = 40;
        float[] xs = new float[n + 1], top = new float[n + 1];
        for (int i = 0, k = 1; i <= n; i++) {
            float x = (xa + (xe - xa) * i / n) * s;
            while (k < c.size() - 1 && c.get(k)[0] < x) k++;
            float[] a = c.get(k - 1), b = c.get(k);
            float t = b[0] - a[0] < 1e-4f ? 0 : Math.max(0, Math.min(1, (x - a[0]) / (b[0] - a[0])));
            xs[i] = cx * s + side * x;
            top[i] = Math.max(flat, a[1] + (b[1] - a[1]) * t);
        }
        return new Hollow(xs, top, (sh - 8 - inset) * s);
    }

    /** Remplit un creux sous la hauteur « level » (px ; au-dessus du haut = tout), dégradé vertical, bord haut adouci. */
    static void fillHollow(GuiGraphics g, Hollow h, float level, int top, int bottom) {
        float span = Math.max(1, h.yb() - h.ya());
        for (int i = 0; i < h.xs().length - 1; i++) {
            float x0 = h.xs()[i], x1 = h.xs()[i + 1], a = Math.min(h.yb(), Math.max(h.top()[i], level)), b = Math.min(h.yb(), Math.max(h.top()[i + 1], level));
            if (a >= h.yb() && b >= h.yb()) continue;
            int ca = Gfx.mix(top, bottom, (a - h.ya()) / span), cb = Gfx.mix(top, bottom, (b - h.ya()) / span);
            Gfx.quad(g, x0, a, x1, b, x1, h.yb(), x0, h.yb(), ca, cb, bottom, bottom);
            Gfx.quad(g, x0, a - 1.1f, x1, b - 1.1f, x1, b, x0, a, Gfx.clear(ca), Gfx.clear(cb), cb, ca);
        }
    }

    /** Indicateur moulé dans le creux : plaque sombre, niveau de couleur qui monte (frac 0 à 1), icône blanche. */
    static void hollowGauge(GuiGraphics g, Path p, float cx, float sh, int side, float frac, int col, String icon) {
        float S = Gfx.begin(g);
        Hollow out = hollow(p, cx, sh, S, side, 0), in = hollow(p, cx, sh, S, side, 1);
        fillHollow(g, out, -1e6f, PLATE, PLATE);
        int n = out.xs().length;
        float[] ox = java.util.Arrays.copyOf(out.xs(), n + 2), oy = java.util.Arrays.copyOf(out.top(), n + 2);
        ox[n] = out.xs()[n - 1]; oy[n] = out.yb(); ox[n + 1] = out.xs()[0]; oy[n + 1] = out.yb();
        Gfx.strokePx(g, ox, oy, true, Math.max(1f, 0.4f * S), 0x40FFFFFF, 0x40FFFFFF);
        fillHollow(g, in, -1e6f, 0x26FFFFFF, 0x12FFFFFF);
        float f = Math.max(0, Math.min(1, frac));
        if (f > 0.01f) {
            float level = in.yb() - (in.yb() - in.ya()) * f;
            fillHollow(g, in, level, Gfx.mix(col, 0xFFFFFFFF, 0.2f), shade(col, 0.72f));
            if (f < 0.97f) {   // surface du niveau : trait clair, arrêté là où la courbe le coupe
                int e = 0;
                while (e < in.xs().length - 1 && in.top()[e + 1] <= level) e++;
                if (e > 0) Gfx.strokePx(g, new float[]{in.xs()[0], in.xs()[e]}, new float[]{level, level}, false, Math.max(1f, 0.5f * S), 0xD0FFFFFF, 0xD0FFFFFF);
            }
        }
        float ix = (cx + side * 97.2f) * S, iy = (sh - 14.4f) * S, r = 3.7f * S;
        icon(g, ix + 0.5f * S, iy + 0.5f * S, r, S, 0xB0000000, icon);
        icon(g, ix, iy, r, S, 0xFFFFFFFF, icon);
        Gfx.end(g);
    }

    private static void disc(GuiGraphics g, float x, float y, float r, int col) {
        int n = 16;
        float[] xs = new float[n], ys = new float[n];
        int[] c = new int[n];
        for (int i = 0; i < n; i++) { double a = 2 * Math.PI * i / n; xs[i] = x + (float) Math.cos(a) * r; ys[i] = y + (float) Math.sin(a) * r; c[i] = col; }
        Gfx.poly(g, xs, ys, c);
    }

    /** Icônes (px, rayon r) : jour, nuit, hors (pause), batterie (éclair), gravite (flèche vers un sol), autre (point). */
    static void icon(GuiGraphics g, float x, float y, float r, float S, int col, String icon) {
        float lw = Math.max(1f, 0.75f * S);
        switch (icon) {
            case "jour" -> {
                disc(g, x, y, r * 0.5f, col);
                for (int i = 0; i < 8; i++) {
                    float c = (float) Math.cos(Math.PI * i / 4), n = (float) Math.sin(Math.PI * i / 4);
                    Gfx.strokePx(g, new float[]{x + c * r * 0.75f, x + c * r * 1.08f}, new float[]{y + n * r * 0.75f, y + n * r * 1.08f}, false, lw, col, col);
                }
            }
            case "nuit" -> {   // croissant plein : arc extérieur et arc intérieur aplati, mêmes pointes
                int k = 18;
                float[] ox = new float[k], oy = new float[k], nx = new float[k];
                float tip = (float) Math.cos(Math.PI * 0.3);
                for (int i = 0; i < k; i++) {
                    double a = Math.PI * 0.3 + Math.PI * 1.4 * i / (k - 1);
                    ox[i] = x + (float) Math.cos(a) * r - r * 0.05f; oy[i] = y + (float) Math.sin(a) * r;
                    nx[i] = x + (tip - (tip - (float) Math.cos(a)) * 0.42f) * r - r * 0.05f;
                }
                for (int i = 0; i < k - 1; i++) Gfx.quad(g, ox[i], oy[i], ox[i + 1], oy[i + 1], nx[i + 1], oy[i + 1], nx[i], oy[i], col, col, col, col);
                Gfx.strokePx(g, ox, oy, false, 0.6f, col, col);
                Gfx.strokePx(g, nx, oy, false, 0.6f, col, col);   // bord intérieur adouci aussi
            }
            case "hors" -> {
                for (int d = -1; d <= 1; d += 2)
                    Gfx.strokePx(g, new float[]{x + d * r * 0.4f, x + d * r * 0.4f}, new float[]{y - r * 0.75f, y + r * 0.75f}, false, lw * 1.6f, col, col);
            }
            case "batterie" -> {
                Gfx.poly(g, new float[]{x + r * 0.35f, x + r * 0.1f, x - r * 0.62f}, new float[]{y - r * 1.1f, y + r * 0.2f, y + r * 0.2f}, new int[]{col, col, col});
                Gfx.poly(g, new float[]{x - r * 0.35f, x - r * 0.1f, x + r * 0.62f}, new float[]{y + r * 1.1f, y - r * 0.2f, y - r * 0.2f}, new int[]{col, col, col});
            }
            case "gravite" -> {
                Gfx.strokePx(g, new float[]{x, x}, new float[]{y - r, y + r * 0.5f}, false, lw, col, col);
                Gfx.strokePx(g, new float[]{x - r * 0.55f, x, x + r * 0.55f}, new float[]{y - r * 0.05f, y + r * 0.5f, y - r * 0.05f}, false, lw, col, col);
                Gfx.strokePx(g, new float[]{x - r * 0.85f, x + r * 0.85f}, new float[]{y + r, y + r}, false, lw, col, col);
            }
            default -> disc(g, x, y, r * 0.5f, col);
        }
    }

    /** Auto-test : force les indicateurs des creux {fraction gauche, icône gauche, fraction droite, icône droite}. */
    public static Object[] testHollows;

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
            gauge(g, L, s, hf, RED, -1, hf < 0.25 && (tick / 8) % 2 == 0);
            pips(g, L, cx, sh, s, armor, ARMOR, -1, 0);
            hpTxt = Integer.toString((int) Math.round(hf * p.getMaxHealth()));
            O2 o = oxygen(p);
            boolean water = !o.tank() && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            double of = water ? Math.max(0, p.getAirSupply()) / (double) p.getMaxAirSupply() : o.tank() ? o.amount() / Math.max(1e-9, o.cap()) : 0;
            gauge(g, R, s, of, of < 0.2 ? 0xFFE5484D : BLUE, 1, of < 0.15 && (o.consuming() || water) && (tick / 8) % 2 == 0);
            pips(g, R, cx, sh, s, food, FOOD, 1, p.getFoodData().getSaturationLevel());
            if (water) { o2Key = "SOUFFLE"; o2Txt = Math.round(of * 100) + " %"; }
            else if (!o.tank()) o2Txt = "EXT";
            else if (o.consuming()) o2Txt = String.format(Locale.ROOT, "%02d:%02d", (int) (o.seconds() / 60), (int) (o.seconds() % 60));
            else o2Txt = Integer.toString((int) Math.round(of * 20));
        }
        // --- température : trapèze inversé ; haut aligné sur le haut des segments armure/faim, bas sur le bas des
        //     jauges vie/O² (palier haut) ; flancs dans la pente commune
        float t = temperature(mc, p);
        int tc = t < 5 ? 0xFF6FB8FF : t > 30 ? 0xFFFF6A5A : t > 25 ? 0xFFF5A83A : 0xFF9BE3F5;
        float tTop = sh - 31.5f - 2.3f - 1.2f - 1.6f - 2.4f, tBot = sh - 31.5f + 2.3f + 1.2f;
        {
            float y0 = tTop * s, y1 = tBot * s, th = tBot - tTop, wt = 14 * s, wb = wt + th * SLOPE * s, X = cx * s;
            Gfx.poly(g, new float[]{X - wt, X + wt, X + wb, X - wb}, new float[]{y0, y0, y1, y1}, new int[]{PLATE, PLATE, PLATE, PLATE});
            Gfx.strokePx(g, new float[]{X - wb + 2.5f * s, X + wb - 2.5f * s}, new float[]{y1 - 0.9f * s, y1 - 0.9f * s}, false, Math.max(1f, 0.9f * s), tc, tc);
        }
        g.pose().popPose();
        // --- carburant : parallélogramme « / » étiré jusque sous la pointe des deux indicateurs, tête de remplissage dans la même pente
        ItemStack jp = Jetpack.stack(p);
        double ff = jp.isEmpty() ? -1 : JetpackItem.fuel(jp) / JetpackItem.CAPACITY;
        float fy0 = sh - 6.2f, fh = 5.2f, fk = fh * SLOPE;
        if (ff >= 0) {
            float x0 = cx - 111 - fk / 2, w = 222;
            Gfx.para(g, x0, fy0, w, fh, fk, 0xD0262E35, 0xD01A2026);
            int fc = ff < 0.15 && (tick / 8) % 2 == 0 ? 0xFFFFFFFF : FUEL;
            float fw = (float) (w * Math.max(0, Math.min(1, ff)));
            if (fw > 0.5f) Gfx.para(g, x0, fy0, fw, fh, fk, Gfx.mix(fc, 0xFFFFFFFF, 0.15f), shade(fc, 0.85f));
            String fs = "carburant : " + Math.round(ff * 100) + "%";
            float kk = 0.5f;
            g.pose().pushPose();
            g.pose().translate(cx - Gfx.width(font, fs, true) * kk / 2f, fy0 + 0.6f, 0);
            g.pose().scale(kk, kk, 1);
            Gfx.text(g, font, fs, 0.8f, 0.8f, 0x90000000, true);
            Gfx.text(g, font, fs, 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
        // --- niveau d'alerte du vaisseau : onglet sous la case centrale (plus courte), entre les coins coupés voisins
        var envNow = fr.wecraft.rebirth.network.ClientEnvironment.current();
        if (envNow != null && envNow.managed()) {
            int ac = fr.wecraft.rebirth.client.ClientBridge.alertColor();
            boolean red = fr.wecraft.rebirth.client.ClientBridge.alert.equals("rouge");
            float ty0 = sh - 27 + 1 + HotbarHud.CENTER_H + 0.8f, ty1 = fy0 - 0.6f, tw0 = 8.7f, tw1 = tw0 + (ty1 - ty0) / Gfx.CHAMFER;   // flancs parallèles aux coins coupés des cases
            float S = Gfx.begin(g);
            // onglet plein de la couleur de l'alerte, lettres sombres : lisible même tout petit
            boolean dim = red && (tick / 10) % 2 == 0;
            int hi = dim ? 0xE0301015 : Gfx.mix(ac, 0xFFFFFFFF, 0.15f), lo = dim ? 0xE0301015 : shade(ac, 0.85f);
            Gfx.poly(g, new float[]{(cx - tw0) * S, (cx + tw0) * S, (cx + tw1) * S, (cx - tw1) * S}, new float[]{ty0 * S, ty0 * S, ty1 * S, ty1 * S}, new int[]{hi, hi, lo, lo});
            Gfx.end(g);
            String al = "ALERTE " + fr.wecraft.rebirth.client.ClientBridge.alert.toUpperCase(Locale.ROOT);
            float k = Math.min(0.46f, (tw0 + tw1 - 2.5f) / Math.max(1, Gfx.spacedWidth(font, al, 0.3f, true)));
            g.pose().pushPose();
            g.pose().translate(cx - Gfx.spacedWidth(font, al, 0.3f, true) * k / 2f, (ty0 + ty1) / 2f - 4f * k, 0);
            g.pose().scale(k, k, 1);
            Gfx.spaced(g, font, al, 0, 0, dim ? ac : 0xFF06120C, 0.3f, true);
            g.pose().popPose();
        }
        // --- creux au bout de la barre d'outils : deux indicateurs moulés dans la forme
        {
            // droite : quart en cours ; niveau = avancement de la session (3 h 30), vide hors session
            Object[] ph = fr.wecraft.rebirth.client.chip.ClientChip.hudPhase();
            String ri = (String) ph[4];
            // couleurs assez soutenues pour que l'icône blanche reste lisible
            int rc = switch (ri) { case "jour" -> 0xFFE8A32E; case "nuit" -> 0xFF5A7BE0; default -> shade((int) ph[2], 0.7f); };
            float rf = ri.equals("hors") ? 0 : (float) ph[3] / 210f;
            // gauche : batterie de la combinaison portée ; sans combinaison, gravité ressentie (plein = 1 g)
            double pw = fr.wecraft.rebirth.suit.Suit.power(p);
            String li = pw >= 0 ? "batterie" : "gravite";
            float lf = pw >= 0 ? (float) pw : envNow == null ? 1 : envNow.gravity();
            int lc = pw < 0 ? 0xFF8E7BFF : pw < 0.15 ? 0xFFE5484D : pw < 0.35 ? 0xFFF5A83A : 0xFF43C98A;
            if (testHollows != null) {
                lf = (float) testHollows[0]; li = (String) testHollows[1]; rf = (float) testHollows[2]; ri = (String) testHollows[3];
                if (li.equals("gravite")) lc = 0xFF8E7BFF;
                rc = ri.equals("nuit") ? 0xFF5A7BE0 : 0xFFF5B83A;
            }
            if (li.equals("batterie") && lf < 0.15f && (tick / 8) % 2 == 0) lc = 0xFFFFFFFF;
            hollowGauge(g, L, cx, sh, -1, lf, lc, li);
            hollowGauge(g, R, cx, sh, 1, rf, rc, ri);
        }
        // --- textes le long des ailes (police vectorielle)
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        g.pose().popPose();
        if (survival) {
            // libellés droits sur le palier bas (plat), calés contre le début de la montée : jamais sur les barres
            float xr = 114, yUp = sh - 17f - 2.3f - 1.2f - 1.6f - 2.4f - 1.6f - 6.2f, yDn = sh - 17f + 2.3f + 1.2f + 1.4f;
            label(g, font, "VIE", 0xFFFF8A92, hpTxt, cx - xr, yDn, -1);
            label(g, font, "ARMURE", 0xFFB9D8FF, Integer.toString(armor), cx - xr, yUp, -1);
            label(g, font, o2Key, 0xFF9BE3F5, o2Txt, cx + xr, yDn, 1);
            label(g, font, "FAIM", 0xFFF0C470, Integer.toString(food), cx + xr, yUp, 1);
        }
        g.pose().pushPose();
        g.pose().popPose();
        String ts = Math.round(t) + "°";
        Gfx.text(g, font, ts, cx - Gfx.width(font, ts, true) / 2f, sh - 38.6f, 0xFFFFFFFF, true);
        // --- sang et symptômes (texte seul, au-dessus de l'aile gauche ; la silhouette a été retirée)
        JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
        if (survival && parts != null) {
            double blood = d.get("blood").getAsDouble() / 5000.0;
            JsonArray sym = d.getAsJsonArray("symptoms");
            List<String> bits = new ArrayList<>();
            if (d.get("morphine").getAsInt() > 0) bits.add("Sous morphine");
            if (blood < 0.95) bits.add("Sang " + Math.round(blood * 100) + " %");
            for (var x : sym) bits.add(x.getAsString());
            if (!bits.isEmpty()) {
                String line = String.join(" · ", bits);
                float k = 0.75f;
                g.pose().pushPose(); g.pose().translate(cx - 150, sh - 52, 0); g.pose().scale(k, k, 1);
                Gfx.text(g, font, line, 0.6f, 0.6f, 0x90000000, true);
                Gfx.text(g, font, line, 0, 0, blood < 0.7 && (tick / 6) % 2 == 0 ? 0xFFFF5060 : 0xFFF5A83A, true);
                g.pose().popPose();
            }
        }
    }
}
