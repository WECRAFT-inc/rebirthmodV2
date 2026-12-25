package fr.wecraft.rebirth.monde.gen;

/** Bruits à graine fixe : tirage par bloc, Perlin 2D et 3D, somme d'octaves, crêtes, cellules de Voronoï. Aucun lien avec le jeu. */
public final class Bruit {
    private Bruit() {}

    public static int h(int x, int y, int z, int g) {
        int h = x * 374761393 + y * 668265263 + z * 2147483647 + g * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177; h = (h ^ (h >>> 16)) * -2048144777;
        return h ^ (h >>> 13);
    }
    /** Tirage de 0 à 1 propre à ce bloc. */
    public static double blanc(int x, int y, int z, int g) { return (h(x, y, z, g) & 0x7FFFFFFF) / 2147483647.0; }

    public static double lisse(double t) { t = t < 0 ? 0 : t > 1 ? 1 : t; return t * t * (3 - 2 * t); }
    public static double borne(double v, double a, double b) { return v < a ? a : v > b ? b : v; }
    public static double mel(double a, double b, double t) { return a + (b - a) * t; }
    private static double f(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }
    private static int sol(double v) { int i = (int) v; return v < i ? i - 1 : i; }

    private static double g2(int h, double x, double z) {
        return switch (h & 7) { case 0 -> x + z; case 1 -> x - z; case 2 -> -x + z; case 3 -> -x - z; case 4 -> 1.4142 * x; case 5 -> -1.4142 * x; case 6 -> 1.4142 * z; default -> -1.4142 * z; };
    }
    public static double perlin(double x, double z, int g) {
        int i = sol(x), k = sol(z); x -= i; z -= k; double u = f(x), w = f(z);
        double a = g2(h(i, 0, k, g), x, z), b = g2(h(i + 1, 0, k, g), x - 1, z), c = g2(h(i, 0, k + 1, g), x, z - 1), d = g2(h(i + 1, 0, k + 1, g), x - 1, z - 1);
        double p = a + (b - a) * u, q = c + (d - c) * u; return p + (q - p) * w;
    }
    private static double g3(int h, double x, double y, double z) { h &= 15; double u = h < 8 ? x : y, v = h < 4 ? y : h == 12 || h == 14 ? x : z; return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v); }
    public static double perlin(double x, double y, double z, int g) {
        int i = sol(x), j = sol(y), k = sol(z); x -= i; y -= j; z -= k; double u = f(x), v = f(y), w = f(z), r = 0;
        for (int b = 0; b < 2; b++) {
            double a0 = g3(h(i, j, k + b, g), x, y, z - b), a1 = g3(h(i + 1, j, k + b, g), x - 1, y, z - b), b0 = g3(h(i, j + 1, k + b, g), x, y - 1, z - b), b1 = g3(h(i + 1, j + 1, k + b, g), x - 1, y - 1, z - b);
            double p = a0 + (a1 - a0) * u, q = b0 + (b1 - b0) * u; r += (p + (q - p) * v) * (b == 0 ? 1 - w : w);
        }
        return r;
    }
    /** Somme d'octaves, environ −1 à 1. ech : taille en blocs du plus grand motif. */
    public static double fbm(double x, double z, double ech, int oct, int g) {
        x /= ech; z /= ech; double a = 1, s = 0, n = 0;
        for (int o = 0; o < oct; o++) { s += a * perlin(x, z, g + o * 101); n += a; a *= 0.5; x *= 2.03; z *= 2.03; }
        return s / n * 1.25;
    }
    public static double fbm(double x, double y, double z, double ech, int oct, int g) {
        x /= ech; y /= ech; z /= ech; double a = 1, s = 0, n = 0;
        for (int o = 0; o < oct; o++) { s += a * perlin(x, y, z, g + o * 101); n += a; a *= 0.5; x *= 2.03; y *= 2.03; z *= 2.03; }
        return s / n;
    }
    /** Arêtes vives : 1 sur la crête. */
    public static double crete(double x, double z, double ech, int oct, int g) {
        x /= ech; z /= ech; double a = 1, s = 0, n = 0;
        for (int o = 0; o < oct; o++) { s += a * (1 - 2 * Math.abs(perlin(x, z, g + o * 101))); n += a; a *= 0.5; x *= 2.03; z *= 2.03; }
        return s / n;
    }

    /** Cellule la plus proche : r = {distance au centre, distance au second, centre x, centre z, tirage de la cellule 0..1, distance au bord}. */
    public static void cellule(double x, double z, double c, double jeu, int g, double[] r) {
        double px = x / c, pz = z / c; int i = sol(px), k = sol(pz); double d1 = 1e9, d2 = 1e9, bx = 0, bz = 0, sx = 0, sz = 0; int bi = 0, bk = 0;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            int I = i + a, K = k + b; double qx = I + 0.5 + (blanc(I, 1, K, g) - 0.5) * jeu, qz = K + 0.5 + (blanc(I, 2, K, g) - 0.5) * jeu, d = (qx - px) * (qx - px) + (qz - pz) * (qz - pz);
            if (d < d1) { d2 = d1; sx = bx; sz = bz; d1 = d; bx = qx; bz = qz; bi = I; bk = K; } else if (d < d2) { d2 = d; sx = qx; sz = qz; }
        }
        double nx = sx - bx, nz = sz - bz, n = Math.max(1e-6, Math.sqrt(nx * nx + nz * nz));
        r[0] = Math.sqrt(d1) * c; r[1] = Math.sqrt(d2) * c; r[2] = bx * c; r[3] = bz * c; r[4] = blanc(bi, 3, bk, g);
        r[5] = Math.abs(((bx + sx) * 0.5 - px) * nx + ((bz + sz) * 0.5 - pz) * nz) / n * c;
    }
}
