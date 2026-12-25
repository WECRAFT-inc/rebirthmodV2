package fr.wecraft.rebirth.client;

/**
 * Les planètes sont des cubes, dans l'espace comme sur les fiches et dans le ciel. Peint un astre cubique par lancer de rayons : faces à
 * grosses cases, air qui déborde des arêtes, anneau carré, ombres de l'un sur l'autre. Pur calcul, sans rien du jeu.
 */
public final class CubePeint {
    private CubePeint() {}

    /** Couleur (rgb) d'une case ; f : 0 haut, 1 bas, 2 nord, 3 sud, 4 est, 5 ouest ; u, v en cases. */
    public interface Peau { int rgb(int f, int u, int v); }
    /** Anneau carré : couleur (argb) à la distance q du centre, 1 étant le flanc du cube. */
    public interface Anneau { int argb(double q); }

    /** Orientation : lacet, tangage puis roulis (degrés), et la lumière dans le repère de l'image (x à droite, y en haut, z vers l'œil). */
    public static double[] pose(double lacet, double tangage, double roulis) {
        double a = Math.toRadians(lacet), b = Math.toRadians(tangage), c = Math.toRadians(roulis), ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b), cc = Math.cos(c), sc = Math.sin(c);
        double[] m = {ca, 0, sa, sb * sa, cb, -sb * ca, -cb * sa, sb, cb * ca}, r = new double[9];
        for (int j = 0; j < 3; j++) { r[j] = cc * m[j] - sc * m[3 + j]; r[3 + j] = sc * m[j] + cc * m[3 + j]; r[6 + j] = m[6 + j]; }
        return r;
    }

    /** Entrée d'un rayon dans le cube de demi-côté h : t, puis la face ; t = NaN s'il passe à côté. */
    private static double entre(double[] o, double[] d, double h, int[] face) {
        double t0 = -1e9, t1 = 1e9; int f = 0;
        for (int k = 0; k < 3; k++) {
            if (Math.abs(d[k]) < 1e-9) { if (Math.abs(o[k]) > h) return Double.NaN; continue; }
            double a = (-h - o[k]) / d[k], b = (h - o[k]) / d[k]; boolean bas = a < b; if (!bas) { double q = a; a = b; b = q; }
            if (a > t0) { t0 = a; f = k == 1 ? bas ? 1 : 0 : k == 2 ? bas ? 2 : 3 : bas ? 5 : 4; }
            t1 = Math.min(t1, b);
        }
        face[0] = f; return t0 <= t1 ? t0 : Double.NaN;
    }
    private static final int[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}};
    private static double borne(double v) { return Math.max(0, Math.min(1, v)); }

    /**
     * n : côté de l'image ; h : demi-côté du cube en pixels ; cases par face ; air : débord de l'atmosphère (0 : aucune) ; dedans, dehors :
     * bords de l'anneau (anneau nul : aucun) ; fin : échantillons par pixel et par axe. Rend des argb non prémultipliés.
     */
    public static void peindre(int[] out, int n, double h, double[] R, double[] L, int cases, Peau peau, int atmo, double air, Anneau an, double dedans, double dehors, int fin) {
        double ln = Math.sqrt(L[0] * L[0] + L[1] * L[1] + L[2] * L[2]); double[] l = new double[3], d = new double[3], o = new double[3], p = new double[3], q = new double[3]; int[] F = new int[1];
        for (int k = 0; k < 3; k++) { l[k] = (R[k] * L[0] + R[3 + k] * L[1] + R[6 + k] * L[2]) / ln; d[k] = -R[6 + k]; }
        double[] ac = {(atmo >> 16 & 255), (atmo >> 8 & 255), atmo & 255}; int couches = 5;
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            double sr = 0, sg = 0, sb = 0, sa = 0;
            for (int e = 0; e < fin * fin; e++) {
                double u = (i + (e % fin + .5) / fin - n / 2.0) / h, v = (n / 2.0 - j - (e / fin + .5) / fin) / h; for (int k = 0; k < 3; k++) o[k] = R[k] * u + R[3 + k] * v + R[6 + k] * 10;
                double t = entre(o, d, 1, F), r = 0, g = 0, b = 0, a = 0; int f = F[0];
                if (!Double.isNaN(t)) {
                    for (int k = 0; k < 3; k++) p[k] = o[k] + d[k] * t;
                    double U, V; switch (f) { case 0 -> { U = p[0]; V = p[2]; } case 1 -> { U = p[0]; V = -p[2]; } case 2 -> { U = -p[0]; V = -p[1]; } case 3 -> { U = p[0]; V = -p[1]; } case 4 -> { U = -p[2]; V = -p[1]; } default -> { U = p[2]; V = -p[1]; } }
                    int cu = (int) Math.max(0, Math.min(cases - 1, Math.floor((U + 1) / 2 * cases))), cv = (int) Math.max(0, Math.min(cases - 1, Math.floor((V + 1) / 2 * cases)));
                    int c = peau.rgb(f, cu, cv); double x = (cu + .5) / cases * 2 - 1, y = (cv + .5) / cases * 2 - 1;
                    switch (f) { case 0 -> { q[0] = x; q[1] = 1; q[2] = y; } case 1 -> { q[0] = x; q[1] = -1; q[2] = -y; } case 2 -> { q[0] = -x; q[1] = -y; q[2] = -1; } case 3 -> { q[0] = x; q[1] = -y; q[2] = 1; } case 4 -> { q[0] = 1; q[1] = -y; q[2] = -x; } default -> { q[0] = -1; q[1] = -y; q[2] = x; } }
                    double nl = 0, nn = 0; for (int k = 0; k < 3; k++) { double w = N[f][k] + q[k] * .30; nl += w * l[k]; nn += w * w; } double lit = Math.max(0, nl / Math.sqrt(nn));
                    if (an != null && l[1] * q[1] < 0) { double s = -q[1] / l[1], z = Math.max(Math.abs(q[0] + s * l[0]), Math.abs(q[2] + s * l[2])); if (z > dedans && z < dehors) lit *= 1 - .62 * (an.argb(z) >>> 24) / 255.0; }
                    double lum = .17 + .98 * lit, bord = Math.pow(Math.max(Math.abs(x), Math.abs(y)), 7) * .34 * (air > 0 ? 1 : 0) * (.15 + lit);
                    r = Math.min(255, (c >> 16 & 255) * lum) * (1 - bord) + ac[0] * bord; g = Math.min(255, (c >> 8 & 255) * lum) * (1 - bord) + ac[1] * bord; b = Math.min(255, (c & 255) * lum) * (1 - bord) + ac[2] * bord; a = 1;
                } else if (air > 0) {   // l'air, en gradins, plus vif du côté du soleil
                    double s = 0; if (!Double.isNaN(entre(o, d, 1 + air, F))) for (int k = 1; k <= couches; k++) if (!Double.isNaN(entre(o, d, 1 + air * k / couches, F))) { int[] w = N[F[0]]; s += (.075 - .008 * k) * (.25 + 1.5 * Math.max(0, w[0] * l[0] + w[1] * l[1] + w[2] * l[2])); }
                    if (s > 0) { a = Math.min(.8, s); r = ac[0]; g = ac[1]; b = ac[2]; }
                }
                if (an != null && Math.abs(d[1]) > 1e-6) {
                    double tr = -o[1] / d[1]; if (Double.isNaN(t) || tr < t) {
                        double x = o[0] + d[0] * tr, z = o[2] + d[2] * tr, pas = 2.0 / cases; x = (Math.floor(x / pas) + .5) * pas; z = (Math.floor(z / pas) + .5) * pas; double m = Math.max(Math.abs(x), Math.abs(z));
                        if (m > dedans && m < dehors) {
                            int c = an.argb(m); p[0] = x; p[1] = 0; p[2] = z; double ombre = entre(p, l, 1, F); double lum = !Double.isNaN(ombre) && ombre > 0 ? .16 : .55 + .5 * Math.abs(l[1]), k = (c >>> 24) / 255.0, A = k + a * (1 - k);
                            if (A > 0) { r = ((c >> 16 & 255) * lum * k + r * a * (1 - k)) / A; g = ((c >> 8 & 255) * lum * k + g * a * (1 - k)) / A; b = ((c & 255) * lum * k + b * a * (1 - k)) / A; a = A; }
                        }
                    }
                }
                sr += r * a; sg += g * a; sb += b * a; sa += a;
            }
            out[j * n + i] = sa <= 0 ? 0 : (int) Math.round(255 * borne(sa / (fin * fin))) << 24 | oct(sr / sa) << 16 | oct(sg / sa) << 8 | oct(sb / sa);
        }
    }
    private static int oct(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    /* ==================================================== la géante d'Alpha */
    private static double pas(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }
    private static final double[][] BANDES = {{238, 224, 232}, {196, 176, 216}, {146, 152, 208}, {214, 190, 206}, {112, 128, 194}, {228, 208, 214}, {170, 160, 214}, {126, 116, 184}};
    /** Bandes de nuages qui font le tour des quatre flancs et se referment en carrés sur les pôles ; une tempête au sud. */
    public static int[][] geante(int cases) {
        int[][] t = new int[6][cases * cases];
        for (int f = 0; f < 6; f++) for (int j = 0; j < cases; j++) for (int i = 0; i < cases; i++) {
            double x = (i + .5) / cases * 2 - 1, y = (j + .5) / cases * 2 - 1, tour, lat;
            if (f < 2) { double m = Math.max(Math.abs(x), Math.abs(y)); lat = (f == 0 ? 1 : -1) * (2 - m); tour = Math.atan2(y, x) * 1.27 * m; }
            else { lat = -y; tour = x + (f == 3 ? 0 : f == 4 ? 2 : f == 2 ? 4 : 6); }
            double w = .10 * fr.wecraft.rebirth.monde.gen.Bruit.fbm(tour * 1.7, lat * 8, .9, 4, 71) + .05 * fr.wecraft.rebirth.monde.gen.Bruit.fbm(tour * 7, lat * 20, .8, 3, 72), b = (lat + 2 + w) * 5.4; int k = (int) Math.floor(b); double q = pas(.30, .70, b - k);
            double[] A = BANDES[Math.floorMod(k * 3, 8)], B = BANDES[Math.floorMod(k * 3 + 3, 8)], c = new double[3]; for (int u = 0; u < 3; u++) c[u] = A[u] + (B[u] - A[u]) * q;
            if (f == 3 || f == 5) { double ox = (x - (f == 3 ? .30 : -.4)) / (f == 3 ? .34 : .16), oy = (lat + (f == 3 ? .34 : -.42)) / (f == 3 ? .15 : .08), o = ox * ox + oy * oy + .35 * fr.wecraft.rebirth.monde.gen.Bruit.fbm(ox * 2, oy * 2, .8, 3, 73); if (o < 1.5) { double m = pas(.2, 1.5, o); double[] S = {250, 224, 206}; for (int u = 0; u < 3; u++) c[u] = S[u] + (c[u] - S[u]) * m; } }
            double g = fr.wecraft.rebirth.monde.gen.Bruit.fbm(tour * 12, lat * 34, .8, 2, 74) * 18; t[f][j * cases + i] = oct(c[0] + g) << 16 | oct(c[1] + g) << 8 | oct(c[2] + g);
        }
        return t;
    }
    /** Son anneau : des pistes inégales, une coupure franche. */
    public static int anneauGeante(double q) {
        double d = .80 + .42 * fr.wecraft.rebirth.monde.gen.Bruit.fbm(q * 13, 0, .9, 2, 75), e = Math.abs(q - 1.60) < .03 ? .06 : 1, k = borne(d * e) * .9, t = pas(1.3, 1.95, q);
        return (int) (k * 255) << 24 | oct(228 + (168 - 228) * t) << 16 | oct(212 + (178 - 212) * t) << 8 | oct(226 + (222 - 226) * t);
    }
}
