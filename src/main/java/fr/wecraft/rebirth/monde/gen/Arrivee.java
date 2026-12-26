package fr.wecraft.rebirth.monde.gen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Où se poser, et vers où regarder. Un bon endroit est plat, dégagé, au sec, et l'on y voit de face ce que le lieu a de plus grand : assez
 * loin pour l'embrasser du regard, sans crête ni feuillage entre les deux. Tout se juge d'après le générateur, sans faire naître de terrain.
 */
public final class Arrivee {
    /** Pieds du promeneur, cap et inclinaison du regard ; vise : le géant regardé, {x, sommet, z, hauteur, rayon, pied}, ou null. */
    public record Lieu(int x, int y, int z, double note, float cap, float pente, int[] vise) {}
    private static final int PORTEE = 170;

    private final Genese g; private final int etage; private final double voit; private final List<int[]> geants; private final Map<Long, short[]> vus = new HashMap<>();
    private Arrivee(Genese g, int x, int z, boolean haut, double voit) { this.g = g; etage = haut ? 1 : 0; this.voit = voit; geants = g.geants(x, z, PORTEE + 70); }

    /** Les meilleurs endroits à moins de quatre-vingts blocs, du meilleur au moins bon. voit : jusqu'où porte le regard ici. */
    public static List<Lieu> autour(Genese g, double X, double Z, boolean haut, double voit) {
        Arrivee a = new Arrivee(g, (int) Math.floor(X), (int) Math.floor(Z), haut, voit); List<Lieu> t = new ArrayList<>();
        for (int i = 0; i < 700 && (i < 80 || t.size() < 20); i++) {
            double u = i * 2.4, r = 9 * Math.sqrt(i); int x = (int) Math.floor(X + Math.cos(u) * r), z = (int) Math.floor(Z + Math.sin(u) * r), y = g.sol(x, z, a.etage) + 1; if (y < 8 || y <= g.mer + 1 || haut && y < 158) continue;
            double n = -i / 12.; for (int k = 0; k < 16; k++) { double v = k * Math.PI / 4 + (k > 7 ? .4 : 0), R = k > 7 ? 13 : 5; int h = a.sol(x + Math.cos(v) * R, z + Math.sin(v) * R); if (h <= y + (k > 7 ? 5 : 2)) n++; if (Math.abs(h - y) <= 3) n++; }
            if (g.dansBulle(x + .5, y + 1, z + .5)) n += 60;
            for (int[] q : a.geants) if (Math.hypot(q[0] - x, q[2] - z) < q[4] * .75 + 5) n -= 14;   // sous une couronne ou contre un pied, on ne voit rien
            t.add(a.regard(x, y, z, n));
        }
        t.sort(Comparator.comparingDouble(k -> -k.note)); int m = Math.min(22, t.size()); List<Lieu> b = new ArrayList<>(); for (int i = 0; i < m; i++) { Lieu l = t.get(i); b.add(new Lieu(l.x, l.y, l.z, l.note + a.degage(l), l.cap, l.pente, l.vise)); }
        b.sort(Comparator.comparingDouble(k -> -k.note)); b.addAll(t.subList(m, Math.min(34, t.size()))); return b;
    }
    /**
     * Où faire entrer une navette : au-dessus du relief et des géants, là où il reste de l'air sous le plafond du monde. large : son rayon.
     * Renvoie {x, z, plus haut obstacle}.
     */
    public static int[] survol(Genese g, double X, double Z, double large, int plafond) {
        List<int[]> gs = g.geants((int) X, (int) Z, 230); int[] r = null; for (int i = 0; i < 60; i++) {
            double u = i * 2.4, d = 12 * Math.sqrt(i); int x = (int) Math.floor(X + Math.cos(u) * d), z = (int) Math.floor(Z + Math.sin(u) * d), h = g.mer; double R = large + 8;
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) h = Math.max(h, Math.max(g.sol((int) (x + a * R / 2), (int) (z + b * R / 2), 0), g.sol((int) (x + a * R / 2), (int) (z + b * R / 2), 1)));
            for (int[] q : gs) if (Math.hypot(q[0] - x, q[2] - z) < q[4] + R) h = Math.max(h, q[1]);
            if (r == null || h < r[2]) r = new int[]{x, z, h}; if (h <= plafond) return new int[]{x, z, h};
        }
        return r;
    }

    private int sol(double x, double z) { return g.sol((int) Math.floor(x), (int) Math.floor(z), etage) + 1; }

    private Lieu regard(int x, int y, int z, double n) {
        double ex = x + .5, ey = y + 1.62, ez = z + .5, best = 0; int[] vise = null; int nb = 0; double[] attrait = new double[geants.size()]; Integer[] rang = new Integer[attrait.length];
        for (int[] q : geants) {
            double d = Math.hypot(q[0] + .5 - ex, q[2] + .5 - ez), k = d / q[3]; int i = nb++; rang[i] = i; if (d > Math.min(PORTEE, voit * .85) || d < q[4] * .8 + 10) continue;
            attrait[i] = Math.min(1.2, q[3] / 90.) * 24 * (k < .7 ? .2 + 1.15 * k : k < 1.7 ? 1 : Math.max(0, 1 - (k - 1.7) / 2.2)) * (q[6] > 0 ? 1.15 : 1);
        }
        java.util.Arrays.sort(rang, (a, b) -> Double.compare(attrait[b], attrait[a]));
        for (int r = 0; r < Math.min(6, nb) && vise == null; r++) {   // le plus attirant qu'on voie vraiment
            int[] q = geants.get(rang[r]); double s = attrait[rang[r]]; if (s <= 0) break; double dx = q[0] + .5 - ex, dz = q[2] + .5 - ez, d = Math.hypot(dx, dz), mi = q[5] + q[3] * .5, bas = q[5] + q[3] * .15; boolean vu = true, pied = true;
            for (double u = 5; u < d - q[4] * .5 && vu; u += u < 40 ? 6 : 14) { double h = sol(ex + dx * u / d, ez + dz * u / d); if (h > ey + (mi - ey) * u / d) vu = false; if (h > ey + (bas - ey) * u / d) pied = false; }
            for (int[] o : geants) if (vu && o != q) { double u = ((o[0] - ex) * dx + (o[2] - ez) * dz) / d; if (u < 0 || u > d - q[4]) continue; double e = Math.abs((o[0] - ex) * dz - (o[2] - ez) * dx) / d; if (e < o[4] * .55 && o[1] > ey + (mi - ey) * u / d && o[5] + o[3] * .3 < ey + (mi - ey) * u / d) vu = false; }
            if (vu) { best = pied ? s * 1.25 : s; vise = q; }
        }
        if (vise != null) { double dx = vise[0] + .5 - ex, dz = vise[2] + .5 - ez, dy = vise[5] + vise[3] * .5 - ey; return new Lieu(x, y, z, n + best, cap(dx, dz), (float) Math.max(-32, Math.min(8, -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))))), vise); }
        // rien d'assez grand en vue : le plus bel horizon, dégagé devant et haut derrière
        double m = -99, c = 0, p = 0; for (int i = 0; i < 16; i++) { double u = i * Math.PI / 8, pres = -9, loin = -9; for (double r = 4; r < Math.min(PORTEE, voit * .85); r += r < 34 ? 5 : 12) { double e = Math.toDegrees(Math.atan2(sol(ex + Math.cos(u) * r, ez + Math.sin(u) * r) - ey, r)); if (r < 34) pres = Math.max(pres, e); else loin = Math.max(loin, e); } double s = Math.min(loin, 24) - 2 * Math.max(0, pres - 4); if (s > m) { m = s; c = u; p = Math.max(pres, loin); } }
        return new Lieu(x, y, z, n + Math.max(-10, Math.min(8, m * .4)), cap(Math.cos(c), Math.sin(c)), (float) Math.max(-20, Math.min(4, -p * .5)), null);
    }
    private static float cap(double dx, double dz) { return (float) Math.toDegrees(Math.atan2(dz, dx)) - 90; }

    /** Ce que valent les vingt-quatre premiers blocs du regard, arbres et rochers compris : 0 le nez dans un mur, 40 une vue libre. */
    private double degage(Lieu l) {
        double ex = l.x + .5, ey = l.y + 1.62, ez = l.z + .5, s = 0, w = 0; for (int i = 0; i < 3; i++) if (plein(ex, l.y + .5 + i, ez)) return -60;
        for (int a = -2; a <= 2; a++) for (int b = -1; b <= 1; b++) {
            double y = Math.toRadians(l.cap + 90 + a * 14), p = Math.toRadians(-l.pente + b * 13), k = a == 0 ? 2 : 1, d = 1; double vx = Math.cos(y) * Math.cos(p), vy = Math.sin(p), vz = Math.sin(y) * Math.cos(p);
            while (d < 24 && !plein(ex + vx * d, ey + vy * d, ez + vz * d)) d += .8; s += k * Math.min(24, d) / 24; w += k;
        }
        double r = 0; for (int i = 0; i < 8; i++) { double u = i * Math.PI / 4; for (double d : new double[]{1.6, 3.2, 7}) if (!plein(ex + Math.cos(u) * d, ey, ez + Math.sin(u) * d)) r++; }
        for (int c = -1; c <= 1; c += 2) for (int b = 0; b < 2; b++) { double y = Math.toRadians(l.cap + 90 + c * 42), d = 1; while (d < 12 && !plein(ex + Math.cos(y) * d, ey + b * d * .4, ez + Math.sin(y) * d)) d += .8; r += d / 1.6; }   // les bords de l'image comptent aussi
        return 32 * s / w + r / 2;
    }
    private boolean plein(double x, double y, double z) {
        int X = (int) Math.floor(x), Y = (int) Math.floor(y), Z = (int) Math.floor(z); if (Y < 0 || Y >= Genese.H) return false;
        short[] t = vus.computeIfAbsent((long) (X >> 4) << 32 | (Z >> 4) & 0xFFFFFFFFL, k -> { short[] o = new short[256 * Genese.H]; g.tranche(X >> 4, Z >> 4, o); return o; }); return t[Y << 8 | (Z & 15) << 4 | X & 15] != 0;
    }
}
