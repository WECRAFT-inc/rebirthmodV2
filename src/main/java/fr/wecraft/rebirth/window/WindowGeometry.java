package fr.wecraft.rebirth.window;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Géométrie en relief d'un modèle de fenêtre, calculée au pixel (1/16 de bloc) puis regroupée en pavés : cadre,
 * rebord saillant, chanfrein en gradins vers la vitre, croisillons/rayons, rivets, vitre. Mise en cache par modèle.
 */
public final class WindowGeometry {
    public enum Layer { FRAME, LIP, BEVEL1, BEVEL2, BEVEL3, DECO, BOLT, GLASS, INTERIOR }

    /** Pavé en blocs (x, y dans le plan de la fenêtre, z dans l'épaisseur). */
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1) {}

    private static final Map<WindowKind, WindowGeometry> CACHE = new EnumMap<>(WindowKind.class);
    public final Map<Layer, List<Box>> layers = new EnumMap<>(Layer.class);
    public final int bevel;

    public static synchronized WindowGeometry of(WindowKind k) { return CACHE.computeIfAbsent(k, WindowGeometry::new); }

    private WindowGeometry(WindowKind k) {
        int W = k.w * 16, H = k.h * 16;
        int m = k.w == 1 && k.h == 1 ? 3 : Math.max(3, Math.min(7, Math.round(Math.min(W, H) * 0.1f)));
        if (k.shape == WindowKind.Shape.PILL && Math.min(k.w, k.h) == 1) m = 3;
        bevel = Math.min(W, H) <= 32 ? 2 : 3;
        float a = (W - 2f * m) / 2f, b = (H - 2f * m) / 2f;
        boolean[] open = new boolean[W * H];
        for (int v = 0; v < H; v++) for (int u = 0; u < W; u++) open[v * W + u] = inside(k.shape, u + 0.5f - W / 2f, v + 0.5f - H / 2f, a, b);
        int[] din = distance(open, W, H, true);    // dans l'ouverture : distance au cadre
        int[] dout = distance(open, W, H, false);  // dans le cadre : distance à l'ouverture
        Layer[] cell = new Layer[W * H];
        for (int v = 0; v < H; v++) for (int u = 0; u < W; u++) {
            int i = v * W + u;
            if (!open[i]) {
                boolean edge = u < 2 || v < 2 || u >= W - 2 || v >= H - 2;
                cell[i] = edge ? Layer.LIP : Layer.FRAME;
            } else if (din[i] <= bevel) cell[i] = din[i] == 1 ? Layer.BEVEL1 : din[i] == 2 ? Layer.BEVEL2 : Layer.BEVEL3;
            else cell[i] = deco(k, u + 0.5f - W / 2f, v + 0.5f - H / 2f, a, b) ? Layer.DECO : Layer.GLASS;
        }
        for (Layer l : Layer.values()) layers.put(l, new ArrayList<>());
        float[][] z = {
                {4.5f, 11.5f}, {3.5f, 12.5f}, {5.4f, 10.6f}, {6.2f, 9.8f}, {6.9f, 9.1f}, {6.6f, 9.4f}, {0, 0}, {7.6f, 8.4f}, {0, 0}};
        for (Layer l : new Layer[]{Layer.FRAME, Layer.LIP, Layer.BEVEL1, Layer.BEVEL2, Layer.BEVEL3, Layer.DECO, Layer.GLASS}) {
            boolean[] mask = new boolean[W * H];
            for (int i = 0; i < mask.length; i++) mask[i] = cell[i] == l;
            rects(mask, W, H, z[l.ordinal()][0], z[l.ordinal()][1], layers.get(l));
        }
        // intérieur (vitre + croisillons) : zone couverte par le rideau
        boolean[] inner = new boolean[W * H];
        for (int i = 0; i < inner.length; i++) inner[i] = cell[i] == Layer.GLASS || cell[i] == Layer.DECO;
        rects(inner, W, H, 10.0f, 11.0f, layers.get(Layer.INTERIOR));
        // rivets : tout autour de l'ouverture, sur les deux faces
        List<int[]> ring = new ArrayList<>();
        for (int v = 0; v < H; v++) for (int u = 0; u < W; u++) if (!open[v * W + u] && dout[v * W + u] == Math.max(2, m / 2) && cell[v * W + u] == Layer.FRAME) ring.add(new int[]{u, v});
        ring.sort((p, q) -> Double.compare(Math.atan2(p[1] - H / 2.0, p[0] - W / 2.0), Math.atan2(q[1] - H / 2.0, q[0] - W / 2.0)));
        int step = Math.max(6, ring.size() / Math.max(6, (W + H) / 6));
        for (int i = 0; i < ring.size(); i += step) {
            float x = ring.get(i)[0] / 16f, y = ring.get(i)[1] / 16f, s = 1 / 16f;
            layers.get(Layer.BOLT).add(new Box(x, y, 3.9f / 16, x + s, y + s, 4.5f / 16));
            layers.get(Layer.BOLT).add(new Box(x, y, 11.5f / 16, x + s, y + s, 12.1f / 16));
        }
    }

    static boolean inside(WindowKind.Shape s, float x, float y, float a, float b) {
        float ax = Math.abs(x), ay = Math.abs(y);
        return switch (s) {
            case RECT -> ax <= a && ay <= b;
            case ROUNDED -> rounded(ax, ay, a, b, Math.min(a, b) * 0.38f);
            case PILL -> rounded(ax, ay, a, b, Math.min(a, b));
            case ROUND -> (x * x) / (a * a) + (y * y) / (b * b) <= 1;
            case HEX -> ax <= a * 0.9f && ay <= b - ax * (b * 0.5f) / (a * 0.9f);
            case OCTA -> ax <= a && ay <= b && ax / a + ay / b <= 1.55f;
            case DIAMOND -> ax / a + ay / b <= 1;
            case ARCH -> y > b - a ? x * x + (y - (b - a)) * (y - (b - a)) <= a * a : ax <= a && y >= -b;
        };
    }

    private static boolean rounded(float ax, float ay, float a, float b, float r) {
        if (ax > a || ay > b) return false;
        float cx = a - r, cy = b - r;
        if (ax <= cx || ay <= cy) return true;
        return (ax - cx) * (ax - cx) + (ay - cy) * (ay - cy) <= r * r;
    }

    static boolean deco(WindowKind k, float x, float y, float a, float b) {
        float t = 0.9f;
        int W = k.w * 16, H = k.h * 16;
        float u = x + W / 2f, v = y + H / 2f;
        return switch (k.deco) {
            case NONE -> false;
            case CROSS -> Math.abs(x) < t || Math.abs(y) < t;
            case MULLIONS -> k.w > 1 && near(u, 16, t, W);
            case GRID -> near(u, 16, t, W) || near(v, 16, t, H);
            case SPOKES, SPOKES_RING -> {
                int n = k.shape == WindowKind.Shape.HEX ? 3 : 4;
                boolean sp = false;
                for (int i = 0; i < n; i++) {
                    double th = Math.PI * i / n + (k.shape == WindowKind.Shape.HEX ? Math.PI / 2 : 0);
                    if (Math.abs(x * Math.sin(th) - y * Math.cos(th)) < t) sp = true;
                }
                double r = Math.sqrt(x * x + y * y) / Math.min(a, b);
                if (r < 0.12) sp = true;
                if (k.deco == WindowKind.Deco.SPOKES_RING && Math.abs(r - 0.55) * Math.min(a, b) < t) sp = true;
                yield sp;
            }
            case HONEY -> {
                // alvéoles : rangées décalées de cellules hexagonales (approchées) de 10 px
                float row = 9f, col = 10f;
                int r = (int) Math.floor(v / row);
                float off = (r & 1) == 0 ? 0 : col / 2;
                float lu = ((u + off) % col + col) % col, lv = ((v % row) + row) % row;
                yield lv < t || lu < t;
            }
        };
    }

    private static boolean near(float p, int period, float t, int max) {
        if (p < 3 || p > max - 3) return false;
        float m = p % period;
        return m < t || period - m < t;
    }

    /** Distance (8-voisins) au bord de la région (inside = true : cases de l'ouverture). */
    private static int[] distance(boolean[] open, int W, int H, boolean inside) {
        int[] d = new int[W * H];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int i = 0; i < d.length; i++) {
            if (open[i] != inside) { d[i] = 0; q.add(i); } else d[i] = Integer.MAX_VALUE;
        }
        // au bord du cadre, l'extérieur compte comme « non-ouverture »
        if (inside) for (int v = 0; v < H; v++) for (int u = 0; u < W; u++) {
            int i = v * W + u;
            if (open[i] && (u == 0 || v == 0 || u == W - 1 || v == H - 1)) { d[i] = 1; q.add(i); }
        }
        while (!q.isEmpty()) {
            int i = q.poll(), u = i % W, v = i / W;
            for (int dv = -1; dv <= 1; dv++) for (int du = -1; du <= 1; du++) {
                int nu = u + du, nv = v + dv;
                if (nu < 0 || nv < 0 || nu >= W || nv >= H) continue;
                int j = nv * W + nu;
                if (d[j] > d[i] + 1) { d[j] = d[i] + 1; q.add(j); }
            }
        }
        return d;
    }

    /** Regroupe un masque en pavés, sans dépasser une case de bloc (la texture se répète par bloc). */
    private static void rects(boolean[] mask, int W, int H, float z0, float z1, List<Box> out) {
        boolean[] used = new boolean[mask.length];
        for (int by = 0; by < H; by += 16) for (int bx = 0; bx < W; bx += 16) {
            int ex = Math.min(W, bx + 16), ey = Math.min(H, by + 16);
            for (int v = by; v < ey; v++) for (int u = bx; u < ex; u++) {
                int i = v * W + u;
                if (!mask[i] || used[i]) continue;
                int u1 = u;
                while (u1 + 1 < ex && mask[v * W + u1 + 1] && !used[v * W + u1 + 1]) u1++;
                int v1 = v;
                outer:
                while (v1 + 1 < ey) {
                    for (int uu = u; uu <= u1; uu++) if (!mask[(v1 + 1) * W + uu] || used[(v1 + 1) * W + uu]) break outer;
                    v1++;
                }
                for (int vv = v; vv <= v1; vv++) for (int uu = u; uu <= u1; uu++) used[vv * W + uu] = true;
                out.add(new Box(u / 16f, v / 16f, z0 / 16f, (u1 + 1) / 16f, (v1 + 1) / 16f, z1 / 16f));
            }
        }
    }
}
