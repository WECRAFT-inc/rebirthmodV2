package fr.wecraft.rebirth.client;

import java.util.ArrayList;
import java.util.List;

/**
 * Pavage du bouclier : alvéoles de taille régulière sur un ellipsoïde quelconque. Une texture enroulée se resserre aux
 * pôles et s'étire le long du vaisseau ; ici on répartit des points sur la surface elle-même (rangées décalées le long
 * du grand axe, puis relaxation de Lloyd) et chaque alvéole est la cellule de Voronoï de son point : des hexagones
 * presque partout, avec quelques pentagones là où la courbure l'impose, comme sur un ballon.
 */
public final class ShieldMesh {
    /** Alvéole : centre, normale et coins (x, y, z à la suite), en coordonnées relatives au centre de l'ellipsoïde. */
    public record Cell(double[] c, double[] n, double[] corners) {}

    private ShieldMesh() {}

    public static List<Cell> build(double rx, double ry, double rz, int cells, int relax) {
        double[] r = {rx, ry, rz};
        int ax = rx >= ry && rx >= rz ? 0 : rz >= ry ? 2 : 1, b = (ax + 1) % 3, c = (ax + 2) % 3;
        double p = 1.6075, area = 4 * Math.PI * Math.pow((Math.pow(rx * ry, p) + Math.pow(rx * rz, p) + Math.pow(ry * rz, p)) / 3, 1 / p);
        double side = Math.sqrt(area / cells * 2 / Math.sqrt(3)), row = side * Math.sqrt(3) / 2;
        // rangées : anneaux espacés de « row » le long de la surface, du nez à la queue
        double mean = (r[b] + r[c]) / 2;
        int S = 4000;
        double[] len = new double[S + 1];
        for (int i = 1; i <= S; i++) {
            double t0 = Math.PI * (i - 1) / S, t1 = Math.PI * i / S;
            len[i] = len[i - 1] + Math.hypot(r[ax] * (Math.cos(t1) - Math.cos(t0)), mean * (Math.sin(t1) - Math.sin(t0)));
        }
        int rows = Math.max(3, (int) Math.round(len[S] / row));
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            double want = len[S] * (i + 0.5) / rows;
            int k = 1;
            while (k < S && len[k] < want) k++;
            double t = Math.PI * k / S, sb = r[b] * Math.sin(t), sc = r[c] * Math.sin(t);
            double h = (sb - sc) * (sb - sc) / ((sb + sc) * (sb + sc)), circ = Math.PI * (sb + sc) * (1 + 3 * h / (10 + Math.sqrt(4 - 3 * h)));
            int n = Math.max(1, (int) Math.round(circ / side));
            // pas égal en longueur le long de l'anneau (qui est une ellipse)
            int M = 720;
            double[] cl = new double[M + 1];
            for (int j = 1; j <= M; j++) {
                double u0 = 2 * Math.PI * (j - 1) / M, u1 = 2 * Math.PI * j / M;
                cl[j] = cl[j - 1] + Math.hypot(sb * (Math.cos(u1) - Math.cos(u0)), sc * (Math.sin(u1) - Math.sin(u0)));
            }
            for (int j = 0; j < n; j++) {
                double w = cl[M] * (j + (i % 2 == 0 ? 0 : 0.5)) / n;
                int q = 1;
                while (q < M && cl[q] < w) q++;
                double u = 2 * Math.PI * q / M;
                double[] v = new double[3];
                v[ax] = r[ax] * Math.cos(t); v[b] = sb * Math.cos(u); v[c] = sc * Math.sin(u);
                pts.add(v);
            }
        }
        for (int it = 0; it < relax; it++) {
            List<double[]> next = new ArrayList<>(pts.size());
            for (int i = 0; i < pts.size(); i++) next.add(onSurface(centroid(cell(pts, i, r, side), pts.get(i)), r));
            pts = next;
        }
        List<Cell> out = new ArrayList<>(pts.size());
        for (int i = 0; i < pts.size(); i++) {
            double[][] poly = cell(pts, i, r, side);
            if (poly.length < 3) continue;
            double[] flat = new double[poly.length * 3];
            for (int k = 0; k < poly.length; k++) { double[] s = onSurface(poly[k], r); flat[k * 3] = s[0]; flat[k * 3 + 1] = s[1]; flat[k * 3 + 2] = s[2]; }
            out.add(new Cell(pts.get(i), normal(pts.get(i), r), flat));
        }
        return out;
    }

    /** Ramène un point sur l'ellipsoïde, le long du rayon. */
    private static double[] onSurface(double[] v, double[] r) {
        double k = 1 / Math.sqrt(sq(v[0] / r[0]) + sq(v[1] / r[1]) + sq(v[2] / r[2]));
        return new double[]{v[0] * k, v[1] * k, v[2] * k};
    }

    private static double[] normal(double[] v, double[] r) {
        double x = v[0] / sq(r[0]), y = v[1] / sq(r[1]), z = v[2] / sq(r[2]), l = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / l, y / l, z / l};
    }

    private static double sq(double a) { return a * a; }

    /** Cellule de Voronoï dans le plan tangent : grand carré rogné par la médiatrice de chaque voisin. */
    private static double[][] cell(List<double[]> pts, int i, double[] r, double side) {
        double[] o = pts.get(i), n = normal(o, r);
        double[] h = Math.abs(n[1]) < 0.9 ? new double[]{0, 1, 0} : new double[]{1, 0, 0};
        double[] e = cross(h, n);
        double l = Math.sqrt(sq(e[0]) + sq(e[1]) + sq(e[2]));
        e[0] /= l; e[1] /= l; e[2] /= l;
        double[] f = cross(n, e);
        double R = side * 2, reach = sq(side * 3.2);
        List<double[]> poly = new ArrayList<>(List.of(new double[]{-R, -R}, new double[]{R, -R}, new double[]{R, R}, new double[]{-R, R}));
        for (int j = 0; j < pts.size(); j++) {
            if (j == i) continue;
            double[] q = pts.get(j);
            double dx = q[0] - o[0], dy = q[1] - o[1], dz = q[2] - o[2], d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > reach || d2 < 1e-9) continue;
            double u = dx * e[0] + dy * e[1] + dz * e[2], v = dx * f[0] + dy * f[1] + dz * f[2], pl = Math.hypot(u, v);
            if (pl < 1e-6) continue;
            double k = Math.sqrt(d2) / pl;   // distance réelle gardée dans le plan
            clip(poly, u * k, v * k);
            if (poly.size() < 3) break;
        }
        double[][] out = new double[poly.size()][];
        for (int k = 0; k < out.length; k++) {
            double[] w = poly.get(k);
            out[k] = new double[]{o[0] + e[0] * w[0] + f[0] * w[1], o[1] + e[1] * w[0] + f[1] * w[1], o[2] + e[2] * w[0] + f[2] * w[1]};
        }
        return out;
    }

    /** Garde la partie du polygone plus proche de l'origine que du point (a, b). */
    private static void clip(List<double[]> poly, double a, double b) {
        double m = (a * a + b * b) / 2;
        List<double[]> out = new ArrayList<>();
        for (int k = 0; k < poly.size(); k++) {
            double[] p = poly.get(k), q = poly.get((k + 1) % poly.size());
            double dp = p[0] * a + p[1] * b - m, dq = q[0] * a + q[1] * b - m;
            if (dp <= 0) out.add(p);
            if (dp * dq < 0) { double t = dp / (dp - dq); out.add(new double[]{p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t}); }
        }
        poly.clear();
        poly.addAll(out);
    }

    private static double[] centroid(double[][] poly, double[] fallback) {
        if (poly.length < 3) return fallback;
        double[] o = poly[0];
        double sx = 0, sy = 0, sz = 0, sa = 0;
        for (int k = 1; k + 1 < poly.length; k++) {
            double[] p = poly[k], q = poly[k + 1];
            double[] cr = cross(new double[]{p[0] - o[0], p[1] - o[1], p[2] - o[2]}, new double[]{q[0] - o[0], q[1] - o[1], q[2] - o[2]});
            double a = Math.sqrt(sq(cr[0]) + sq(cr[1]) + sq(cr[2]));
            sx += a * (o[0] + p[0] + q[0]) / 3; sy += a * (o[1] + p[1] + q[1]) / 3; sz += a * (o[2] + p[2] + q[2]) / 3; sa += a;
        }
        return sa < 1e-9 ? fallback : new double[]{sx / sa, sy / sa, sz / sa};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
