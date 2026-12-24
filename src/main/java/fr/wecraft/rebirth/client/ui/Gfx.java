package fr.wecraft.rebirth.client.ui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Dessin vectoriel lissé pour les interfaces de bord : formes tracées au pixel réel de l'écran, bords adoucis
 * (dégradé d'un pixel vers le transparent, en guise d'anticrénelage), dégradés, lueurs, coins arrondis, et police
 * vectorielle Chakra Petch. Les coordonnées passées sont en unités d'interface, sauf mention « px ».
 */
public final class Gfx {
    private Gfx() {}

    public static final ResourceLocation UI = RebirthMod.id("ui"), UI_BOLD = RebirthMod.id("ui_bold");
    static final float AA = 1.1f;

    public static float scale() { return (float) Minecraft.getInstance().getWindow().getGuiScale(); }

    /** Passe en pixels réels ; à refermer par {@link #end}. */
    public static float begin(GuiGraphics g) { float s = scale(); g.pose().pushPose(); g.pose().scale(1 / s, 1 / s, 1); return s; }
    public static void end(GuiGraphics g) { g.pose().popPose(); }

    public static int a(int c, float f) { int al = Math.round(((c >>> 24) & 255) * Math.max(0, Math.min(1, f))); return (al << 24) | (c & 0x00FFFFFF); }
    public static int clear(int c) { return c & 0x00FFFFFF; }
    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int sh = 0; sh < 32; sh += 8) { int x = (a >>> sh) & 255, y = (b >>> sh) & 255; r |= Math.round(x + (y - x) * t) << sh; }
        return r;
    }

    /** Quadrilatère (px) ; sens de rotation normalisé. */
    public static void quad(GuiGraphics g, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int ca, int cb, int cc, int cd) {
        float area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
        if (area == 0) area = (cx - ax) * (dy - ay) - (dx - ax) * (cy - ay);
        Matrix4f m = g.pose().last().pose();
        VertexConsumer v = g.bufferSource().getBuffer(RenderType.gui());
        if (area > 0) {
            v.addVertex(m, ax, ay, 0).setColor(ca); v.addVertex(m, dx, dy, 0).setColor(cd);
            v.addVertex(m, cx, cy, 0).setColor(cc); v.addVertex(m, bx, by, 0).setColor(cb);
        } else {
            v.addVertex(m, ax, ay, 0).setColor(ca); v.addVertex(m, bx, by, 0).setColor(cb);
            v.addVertex(m, cx, cy, 0).setColor(cc); v.addVertex(m, dx, dy, 0).setColor(cd);
        }
    }

    /** Image carrée découpée en rond (avatar). */
    public static void disc(GuiGraphics g, net.minecraft.resources.ResourceLocation tex, float cx, float cy, float r) {
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, tex);
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        Matrix4f m = g.pose().last().pose();
        var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX);
        int n = 40;
        for (int i = 0; i < n; i++) {
            double a0 = -2 * Math.PI * i / n, a1 = -2 * Math.PI * (i + 1) / n;
            float x0 = (float) Math.cos(a0), y0 = (float) Math.sin(a0), x1 = (float) Math.cos(a1), y1 = (float) Math.sin(a1);
            b.addVertex(m, cx, cy, 0).setUv(0.5f, 0.5f);
            b.addVertex(m, cx + x0 * r, cy + y0 * r, 0).setUv(0.5f + x0 / 2, 0.5f + y0 / 2);
            b.addVertex(m, cx + x1 * r, cy + y1 * r, 0).setUv(0.5f + x1 / 2, 0.5f + y1 / 2);
        }
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /* ------------------------------------------------------------ polygone convexe lissé (px) */

    /** Remplit un polygone convexe (px) avec une couleur par sommet, bords adoucis. */
    public static void poly(GuiGraphics g, float[] xs, float[] ys, int[] cols) {
        int n = xs.length;
        float mx = 0, my = 0;
        for (int i = 0; i < n; i++) { mx += xs[i]; my += ys[i]; }
        mx /= n; my /= n;
        int mc = cols[0];
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            quad(g, mx, my, xs[i], ys[i], xs[j], ys[j], xs[j], ys[j], mixAll(cols), cols[i], cols[j], cols[j]);
        }
        // anneau adouci vers l'extérieur
        float[] nx = new float[n], ny = new float[n];
        for (int i = 0; i < n; i++) {
            float dx = xs[i] - mx, dy = ys[i] - my, l = (float) Math.max(1e-4, Math.hypot(dx, dy));
            // normale moyenne des deux arêtes
            int p = (i + n - 1) % n, q = (i + 1) % n;
            float e1x = ys[i] - ys[p], e1y = -(xs[i] - xs[p]), e2x = ys[q] - ys[i], e2y = -(xs[q] - xs[i]);
            float ax = e1x + e2x, ay = e1y + e2y, al = (float) Math.max(1e-4, Math.hypot(ax, ay));
            ax /= al; ay /= al;
            if (ax * dx + ay * dy < 0) { ax = -ax; ay = -ay; }
            nx[i] = ax * AA; ny[i] = ay * AA;
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            quad(g, xs[i], ys[i], xs[j], ys[j], xs[j] + nx[j], ys[j] + ny[j], xs[i] + nx[i], ys[i] + ny[i], cols[i], cols[j], clear(cols[j]), clear(cols[i]));
        }
    }

    static int mixAll(int[] c) {
        long a = 0, r = 0, gg = 0, b = 0;
        for (int x : c) { a += (x >>> 24) & 255; r += (x >> 16) & 255; gg += (x >> 8) & 255; b += x & 255; }
        int n = c.length;
        return (int) (a / n) << 24 | (int) (r / n) << 16 | (int) (gg / n) << 8 | (int) (b / n);
    }

    /** Contour d'un rectangle arrondi (px), sens horaire, ~6 points par coin. */
    static float[][] rrect(float x, float y, float w, float h, float r) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int k = r < 1 ? 1 : Math.min(18, 6 + (int) (r / 12));
        float[] xs = new float[4 * k], ys = new float[4 * k];
        float[][] c = {{x + w - r, y + r, -90}, {x + w - r, y + h - r, 0}, {x + r, y + h - r, 90}, {x + r, y + r, 180}};
        int i = 0;
        for (float[] cc : c)
            for (int j = 0; j < k; j++) {
                double ang = Math.toRadians(cc[2] + 90.0 * j / Math.max(1, k - 1));
                xs[i] = cc[0] + (float) Math.cos(ang) * r; ys[i] = cc[1] + (float) Math.sin(ang) * r; i++;
            }
        return new float[][]{xs, ys};
    }

    /** Rectangle arrondi à dégradé vertical (unités d'interface). */
    public static void roundRect(GuiGraphics g, float x, float y, float w, float h, float r, int top, int bottom) {
        float s = begin(g);
        float[][] p = rrect(x * s, y * s, w * s, h * s, r * s);
        int[] cols = new int[p[0].length];
        for (int i = 0; i < cols.length; i++) cols[i] = mix(top, bottom, (p[1][i] - y * s) / Math.max(1, h * s));
        poly(g, p[0], p[1], cols);
        end(g);
    }

    /**
     * Contour d'un rectangle à deux coins opposés coupés, en px. mode 0 : haut-gauche et bas-droit ; 1 : haut-droit et
     * bas-gauche (miroir) ; 2 : aucun coin coupé.
     */
    static int CUT_MODE = 0;

    /** Pente (hauteur / largeur) des coins coupés ; les indicateurs et l'onglet d'alerte du HUD la reprennent. */
    public static final float CHAMFER = 0.8375f;

    static float[][] cut(float x, float y, float w, float h, float c) {
        float d = c * CHAMFER;
        if (CUT_MODE == 2) return new float[][]{{x, x + w, x + w, x}, {y, y, y + h, y + h}};
        if (CUT_MODE == 1) return new float[][]{{x, x + w - c, x + w, x + w, x + c, x}, {y, y, y + d, y + h, y + h, y + h - d}};
        return new float[][]{{x + c, x + w, x + w, x + w - c, x, x}, {y, y, y + h - d, y + h, y + h, y + d}};
    }

    /** Choisit les coins coupés des prochains cutRect / cutStroke (voir cut). */
    public static void cutMode(int m) { CUT_MODE = m; }

    /** Rectangle biseauté (coins haut-droit et bas-gauche coupés), dégradé vertical, unités d'interface. */
    public static void cutRect(GuiGraphics g, float x, float y, float w, float h, float c, int top, int bottom) {
        float s = begin(g);
        float[][] p = cut(x * s, y * s, w * s, h * s, c * s);
        int[] cols = new int[p[0].length];
        for (int i = 0; i < cols.length; i++) cols[i] = mix(top, bottom, (p[1][i] - y * s) / Math.max(1, h * s));
        poly(g, p[0], p[1], cols);
        end(g);
    }

    public static void cutStroke(GuiGraphics g, float x, float y, float w, float h, float c, float px, int col) {
        float s = begin(g);
        float[][] p = cut(x * s, y * s, w * s, h * s, c * s);
        strokePx(g, p[0], p[1], true, px, col, col);
        end(g);
    }

    /**
     * Parallélogramme (unités d'interface) : bord haut décalé de sk vers la droite (sk > 0 → « / », sk < 0 → « \ »).
     * Tous les biseaux d'un même côté de l'écran utilisent le même sk/h : les diagonales restent parallèles.
     */
    public static void para(GuiGraphics g, float x, float y, float w, float h, float sk, int top, int bottom) {
        if (w <= 0) return;
        float s = begin(g);
        float[] xs = {(x + sk) * s, (x + w + sk) * s, (x + w) * s, x * s}, ys = {y * s, y * s, (y + h) * s, (y + h) * s};
        poly(g, xs, ys, new int[]{top, top, bottom, bottom});
        end(g);
    }

    public static void paraStroke(GuiGraphics g, float x, float y, float w, float h, float sk, float px, int col) {
        float s = begin(g);
        float[] xs = {(x + sk) * s, (x + w + sk) * s, (x + w) * s, x * s}, ys = {y * s, y * s, (y + h) * s, (y + h) * s};
        strokePx(g, xs, ys, true, px, col, col);
        end(g);
    }

    /** Contour arrondi d'épaisseur px (en pixels réels), bords adoucis des deux côtés. */
    public static void roundStroke(GuiGraphics g, float x, float y, float w, float h, float r, float px, int col) {
        float s = begin(g);
        float[][] p = rrect(x * s, y * s, w * s, h * s, r * s);
        strokePx(g, p[0], p[1], true, px, col, col);
        end(g);
    }

    /** Lueur douce autour d'un rectangle arrondi. */
    public static void glow(GuiGraphics g, float x, float y, float w, float h, float r, int col, float spread) {
        float s = begin(g);
        float[][] p = rrect(x * s, y * s, w * s, h * s, r * s);
        int n = p[0].length;
        float mx = (x + w / 2) * s, my = (y + h / 2) * s, d = spread * s;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float[] ni = out(p, i, mx, my), nj = out(p, j, mx, my);
            quad(g, p[0][i], p[1][i], p[0][j], p[1][j], p[0][j] + nj[0] * d, p[1][j] + nj[1] * d, p[0][i] + ni[0] * d, p[1][i] + ni[1] * d, col, col, clear(col), clear(col));
        }
        end(g);
    }

    static float[] out(float[][] p, int i, float mx, float my) {
        float dx = p[0][i] - mx, dy = p[1][i] - my, l = (float) Math.max(1e-4, Math.hypot(dx, dy));
        return new float[]{dx / l, dy / l};
    }

    /** Trait (px) le long d'une polyligne, adouci ; couleurs de début et de fin. */
    public static void strokePx(GuiGraphics g, float[] xs, float[] ys, boolean closed, float w, int c0, int c1) {
        int n = xs.length;
        float[] nx = new float[n], ny = new float[n];
        for (int i = 0; i < n; i++) {
            int p = closed ? (i + n - 1) % n : Math.max(0, i - 1), q = closed ? (i + 1) % n : Math.min(n - 1, i + 1);
            float tx = xs[q] - xs[p], ty = ys[q] - ys[p], l = (float) Math.max(1e-4, Math.hypot(tx, ty));
            nx[i] = -ty / l; ny[i] = tx / l;
        }
        int segs = closed ? n : n - 1;
        float h = w / 2;
        for (int i = 0; i < segs; i++) {
            int j = (i + 1) % n;
            int ci = mix(c0, c1, i / (float) Math.max(1, segs)), cj = mix(c0, c1, (i + 1) / (float) Math.max(1, segs));
            quad(g, xs[i] + nx[i] * h, ys[i] + ny[i] * h, xs[j] + nx[j] * h, ys[j] + ny[j] * h, xs[j] - nx[j] * h, ys[j] - ny[j] * h, xs[i] - nx[i] * h, ys[i] - ny[i] * h, ci, cj, cj, ci);
            float o = h + AA;
            quad(g, xs[i] + nx[i] * h, ys[i] + ny[i] * h, xs[j] + nx[j] * h, ys[j] + ny[j] * h, xs[j] + nx[j] * o, ys[j] + ny[j] * o, xs[i] + nx[i] * o, ys[i] + ny[i] * o, ci, cj, clear(cj), clear(ci));
            quad(g, xs[i] - nx[i] * h, ys[i] - ny[i] * h, xs[j] - nx[j] * h, ys[j] - ny[j] * h, xs[j] - nx[j] * o, ys[j] - ny[j] * o, xs[i] - nx[i] * o, ys[i] - ny[i] * o, ci, cj, clear(cj), clear(ci));
        }
    }

    /** Quadrilatère en unités d'interface : bord haut (a, b) puis bas (c, d), une couleur pour chacun. */
    public static void quad2(GuiGraphics g, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int top, int bottom) {
        float s = begin(g);
        poly(g, new float[]{ax * s, bx * s, cx * s, dx * s}, new float[]{ay * s, by * s, cy * s, dy * s}, new int[]{top, top, bottom, bottom});
        end(g);
    }

    /** Ligne droite (unités d'interface) d'épaisseur px. */
    public static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float px, int c0, int c1) {
        float s = begin(g);
        strokePx(g, new float[]{x0 * s, x1 * s}, new float[]{y0 * s, y1 * s}, false, px, c0, c1);
        end(g);
    }

    /* ------------------------------------------------------------ texte vectoriel */

    public static MutableComponent ui(String s) { return Component.literal(s).withStyle(st -> st.withFont(UI)); }
    public static MutableComponent bold(String s) { return Component.literal(s).withStyle(st -> st.withFont(UI_BOLD)); }

    public static int width(Font f, String s, boolean b) { return f.width(b ? bold(s) : ui(s)); }

    /**
     * Corps (px réels) des polices font/hud/r<n> et b<n>. Chaque texte prend la police dont le corps est celui affiché :
     * un pixel de lettre = un pixel d'écran, donc des lettres nettes au lieu d'une grande police réduite (hachée).
     */
    private static final int[] BODY = {6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 36, 40, 44, 48, 56, 64};
    private static final ResourceLocation[][] SIZED = new ResourceLocation[2][BODY.length];
    static {
        for (int i = 0; i < BODY.length; i++) { SIZED[0][i] = RebirthMod.id("hud/r" + BODY[i]); SIZED[1][i] = RebirthMod.id("hud/b" + BODY[i]); }
    }

    /** Largeur réelle d'un texte dessiné par {@link #text} à l'échelle k (1 = taille normale). */
    public static float measure(Font f, String s, boolean b, float k) {
        float want = 10 * k * scale();
        int n = 0;
        for (int i = 1; i < BODY.length; i++) if (Math.abs(BODY[i] - want) < Math.abs(BODY[n] - want)) n = i;
        ResourceLocation id = SIZED[b ? 1 : 0][n];
        return f.getSplitter().stringWidth(Component.literal(s).withStyle(st -> st.withFont(id))) * BODY[n] / Math.max(0.01f, 10 * scale());
    }

    public static void text(GuiGraphics g, Font f, String s, float x, float y, int col, boolean b) {
        Matrix4f m = g.pose().last().pose();
        float S = scale(), eff = (float) Math.hypot(m.m00(), m.m01()) * S, want = 10 * eff;
        int k = 0;
        for (int i = 1; i < BODY.length; i++) if (Math.abs(BODY[i] - want) < Math.abs(BODY[k] - want)) k = i;
        float fix = BODY[k] / Math.max(0.01f, want), base = y + 7.5f;
        if (Math.abs(m.m01()) < 1e-4f && m.m00() > 0 && m.m11() > 0) {   // texte droit : calé sur la grille de l'écran
            x += (Math.round((m.m00() * x + m.m30()) * S) - (m.m00() * x + m.m30()) * S) / (m.m00() * S);
            base += (Math.round((m.m11() * base + m.m31()) * S) - (m.m11() * base + m.m31()) * S) / (m.m11() * S);
        }
        ResourceLocation id = SIZED[b ? 1 : 0][k];
        g.pose().pushPose();
        g.pose().translate(x, base - 7 * fix, 0);
        g.pose().scale(fix, fix, 1);
        g.drawString(f, Component.literal(s).withStyle(st -> st.withFont(id)), 0, 0, col, false);
        g.pose().popPose();
    }

    /** Texte espacé (titres). */
    public static void spaced(GuiGraphics g, Font f, String s, float x, float y, int col, float track, boolean b) {
        float cx = x;
        for (char ch : s.toCharArray()) { String t = String.valueOf(ch); text(g, f, t, cx, y, col, b); cx += f.getSplitter().stringWidth(b ? bold(t) : ui(t)) + track; }
    }

    public static float spacedWidth(Font f, String s, float track, boolean b) {
        float w = 0; for (char ch : s.toCharArray()) w += f.getSplitter().stringWidth(b ? bold(String.valueOf(ch)) : ui(String.valueOf(ch))) + track; return w - track;
    }
}
