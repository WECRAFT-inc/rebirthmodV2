package fr.wecraft.rebirth.monde.gen;

import static fr.wecraft.rebirth.monde.gen.Bruit.*;

/** Formes du sol, en blocs autour de la hauteur de base du biome. Chaque biome en choisit une et la règle ; le moteur fond les voisines. */
final class Relief {
    final String forme; final double base, A, E, a, b, c, rug, monts, montsE, montsS; final int g; private final Grand[] grands;
    /** g : graine du biome ; monde : graine de la planète, commune à tout le grand relief. */
    Relief(Json.Obj o, int g, int monde) {
        java.util.List<Json.Obj> l = o.os("grands"); grands = new Grand[l.size()]; for (int i = 0; i < grands.length; i++) grands[i] = new Grand(l.get(i), monde); this.g = g; forme = o.s("forme", "plaine"); base = o.d("base", 90); A = o.d("amp", 12); E = o.d("ech", 90); a = o.d("a", Double.NaN); b = o.d("b", Double.NaN); c = o.d("c", Double.NaN);
        rug = o.d("rug", 1.2); monts = o.d("monts", 0); montsE = o.d("montsE", 260); montsS = o.d("montsS", .22);
    }
    private static double v(double x, double d) { return Double.isNaN(x) ? d : x; }

    /** Massif à crêtes, tordu par lui-même, de 0 à 1. */
    static double massif(double x, double z, int g, double E, double crete) {
        double dx = E * .35 * fbm(x, z, E * .9, 2, g + 1), dz = E * .35 * fbm(x, z, E * .9, 2, g + 2);
        double p = borne(.5 + .62 * fbm(x + dx, z + dz, E, 5, g), 0, 1), q = borne(.5 + .5 * crete(x + dx, z + dz, E * .8, 4, g + 3), 0, 1);
        return (1 - crete) * p + crete * Math.pow(q, 1.3);
    }
    private static double gauss(double u) { return Math.exp(-u * u); }

    /** Hauteur (blocs). r : tableau de travail de six cases ; eau[0] reçoit le niveau d'une eau locale, ou reste à −1. */
    double hauteur(double x, double z, double[] r, double[] eau) {
        double h = base + forme(x, z, r, eau);
        if (monts > 0) { double m = lisse((fbm(x, z, montsE, 3, g + 700) - montsS) / .28); if (m > 0) h += monts * m * (.35 + .9 * massif(x, z, g + 710, 70, .75)); }
        for (Grand q : grands) h += q.hauteur(x, z, r);
        return rug > 0 ? h + rug * fbm(x, z, 11, 2, g + 40) : h;
    }

    private double forme(double x, double z, double[] r, double[] eau) {
        switch (forme) {
            case "massif": {   // crêtes et vallées sinueuses ; a : part des crêtes
                double m = massif(x, z, g, E, v(a, .55)), val = Math.abs(fbm(x + 30 * fbm(x, z, 60, 2, g + 9), z, E * 1.4, 3, g + 50));
                return A * 2.1 * (m - .30) * lisse(val * 7 + .12) + 4 * fbm(x, z, 24, 3, g + 4);
            }
            case "collines": { double m = .5 + .5 * fbm(x, z, E, 4, g); return A * Math.pow(borne(m, 0, 1), v(a, 1.4)) * 1.25 - A * .3; }
            case "dunes": {   // a : cap en tours ; pente douce au vent, abrupte sous le vent
                double t = v(a, .1) * 2 * Math.PI, ca = Math.cos(t), sa = Math.sin(t), u = x * ca + z * sa, w = -x * sa + z * ca; u += E * .55 * fbm(w * .6, u * .25, E * 1.1, 2, g) + 6 * fbm(x, z, 40, 2, g + 1);
                double f = u / E - Math.floor(u / E), p = f < .72 ? lisse(f / .72) : 1 - lisse((f - .72) / .28), k = .3 + .9 * lisse(.5 + .8 * fbm(x, z, E * 2.4, 2, g + 2)); return A * p * k + A * .25 * fbm(x, z, E * 3.2, 2, g + 3);
            }
            case "vagues": {   // rouleaux figés, crête mince ; b : part de creux
                double t = v(a, .07) * 2 * Math.PI, ca = Math.cos(t), sa = Math.sin(t), u = (x * ca + z * sa + E * .5 * fbm(x, z, E * 1.9, 2, g)) / E, f = u - Math.floor(u), n = Math.floor(u);
                double k = .35 + .75 * lisse(.5 + .9 * fbm(-x * sa + z * ca + n * 97, n * 31, E * 2.6, 2, g + 1)); return A * k * (f < .82 ? Math.pow(f / .82, 2.6) : 1 - lisse((f - .82) / .18)) + A * .2 * fbm(x, z, E * 3, 2, g + 3);
            }
            case "canyon": {   // plateau à gradins entaillé ; a : largeur du fond, b : gradins, c : part de ravins
                double wx = x + E * .28 * fbm(x, z, E * .7, 2, g + 1), wz = z + E * .28 * fbm(x, z, E * .7, 2, g + 2), p = Math.abs(fbm(wx, wz, E * 1.25, 3, g)), q = Math.abs(fbm(wx, wz, E * .55, 2, g + 5));
                double w = v(a, .035), s = lisse((p - w) / .17), rv = lisse((q - .02) / .11), k = Math.min(s, mel(1, .35 + .65 * rv, v(c, .5))), n = v(b, 4), e = k * n, f = Math.floor(e); k = (f + lisse((e - f - .35) / .3)) / n;
                return A * (k - .55) + A * .14 * fbm(x, z, E * .9, 3, g + 7);
            }
            case "pitons": {   // tours isolées ; a : part de cellules occupées, b : finesse
                cellule(x + 7 * fbm(x, z, 26, 2, g + 1), z + 7 * fbm(x, z, 26, 2, g + 2), E, .8, g, r); double t = r[4], R = E * (.13 + .17 * t) * v(b, 1), p = 0;
                if (t < v(a, .7)) { double u = r[0] / R; p = A * (.45 + .75 * t) * (u < .55 ? 1 - .12 * u : (1 - .066) * (1 - lisse((u - .55) / .75))); }
                return p + A * .10 * fbm(x, z, E * 1.6, 3, g + 3);
            }
            case "aiguilles": {   // forêt de pointes ; plusieurs tailles
                double p = 0; for (int i = 0; i < 2; i++) { double e = i == 0 ? E : E * .42; cellule(x, z, e, .85, g + i * 7, r); double t = r[4], m = lisse(.55 + fbm(x, z, E * 5, 2, g + 9)); double R = e * (.20 + .16 * t), u = r[0] / R; if (u < 1) p = Math.max(p, A * (i == 0 ? 1 : .42) * (.25 + .9 * t * t) * m * Math.pow(1 - u, 1.25)); }
                return p + A * .12 * fbm(x, z, E * 6, 3, g + 3);
            }
            case "colonnes": {   // orgues : chaque prisme est plat ; a : taille d'un prisme, b : saut
                cellule(x, z, v(a, 5), .55, g + 3, r); double cx = r[2], cz = r[3], t = r[4]; double m = massif(cx, cz, g, E, .5), q = lisse((fbm(cx, cz, E * .8, 2, g + 60) + .15) / .3);
                return A * (1.7 * (m - .32)) * (.25 + .75 * q) + v(b, 3) * (t - .5) * 2 * q;
            }
            case "terrasses": {   // a : hauteur d'une marche
                double s = v(a, 6), n = (.5 + .5 * fbm(x, z, E, 3, g)) * A / s, f = Math.floor(n), q = n - f; return s * (f + lisse((q - .74) / .26)) - A * .4;
            }
            case "bassins": {   // vasques de travertin, chacune pleine d'eau ; a : marche, b : taille d'une vasque
                double s = v(a, 4), n = (.5 + .55 * fbm(x, z, E, 3, g)) * A / s, f = Math.floor(n), q = n - f, h = s * (f + lisse((q - .72) / .28)) - A * .4; h = Math.round(h + base) - base;
                if (q > .10 && q < .64) { cellule(x + 2.5 * fbm(x, z, 9, 2, g + 8), z + 2.5 * fbm(x, z, 9, 2, g + 9), v(b, 13), .8, g + 5, r); if (r[5] > 1.3 && r[4] < v(c, .82)) { eau[0] = base + h; return h - (r[5] > 3.2 ? 2 : 1); } }
                return h;
            }
            case "crateres": {   // trois tailles, bourrelet, piton central
                double h = A * .25 * fbm(x, z, E * 1.7, 3, g + 9);
                for (int i = 0; i < 3; i++) {
                    double e = E / (i == 0 ? 1 : i == 1 ? 2.6 : 6.5); cellule(x, z, e, .7, g + 11 * i, r); double t = r[4]; if (t > (i == 0 ? .75 : .6)) continue; double R = e * (.17 + .25 * t), u = (r[0] + e * .02 * fbm(x, z, 14, 2, g + 5)) / R, k = A * (i == 0 ? 1 : i == 1 ? .45 : .2) * (.6 + .6 * t);
                    if (u < 1) h += -k * .62 * (1 - u * u * u) + (u < .24 && i == 0 ? k * .55 * (1 - lisse(u / .24)) : 0); h += k * .42 * gauss((u - 1.02) / (u < 1 ? .13 : .34));
                }
                return h;
            }
            case "plaques": {   // dalles basculées, fentes entre elles ; a : inclinaison, b : largeur des fentes, c : profondeur
                cellule(x + 5 * fbm(x, z, 30, 2, g + 1), z + 5 * fbm(x, z, 30, 2, g + 2), E, .9, g, r); double t = r[4], an = t * 61.7, k = v(a, .5) * (.3 + .7 * blanc((int) r[2], 5, (int) r[3], g));
                double h = A * (t - .5) + ((x - r[2]) * Math.cos(an) + (z - r[3]) * Math.sin(an)) * k, w = v(b, 2.2); return r[5] < w ? h - v(c, 7) * (1 - r[5] / w * .5) : h;
            }
            case "alveoles": {   // murs aux bords des cellules ; a : épaisseur
                cellule(x, z, E, .45, g, r); double w = v(a, 2); return A * (1 - lisse((r[5] - w * .5) / w)) * (.75 + .5 * r[4]) - v(b, 0) * lisse(r[5] / E * 3);
            }
            case "toile": {   // nervures en réseau ; a : seuil
                double n = 1 - Math.abs(fbm(x + 9 * fbm(x, z, 34, 2, g + 1), z + 9 * fbm(x, z, 34, 2, g + 2), E, 2, g)) * 4.2, m = 1 - Math.abs(fbm(x, z, E * .45, 2, g + 6)) * 6; return A * Math.pow(Math.max(0, n), 1.5) + A * .32 * Math.max(0, m) * .8 + A * .3 * fbm(x, z, E * 1.6, 2, g + 3);
            }
            case "anneaux": {   // cercles concentriques ; a : pas des anneaux, b : hauteur d'une ride
                cellule(x, z, E, .6, g, r); double R = E * (.36 + .12 * r[4]), u = r[0] / R, p = v(a, 9), f = lisse((1.05 - u) / .2); return v(b, 3) * f * (.5 + .5 * Math.cos(r[0] / p * 2 * Math.PI)) + A * (.5 + .5 * fbm(x, z, E * .7, 3, g + 3)) * (1 - f) + A * .55 * gauss((u - 1.08) / .12);
            }
            case "archipel": {   // b : profondeur, a : part de terre
                double n = fbm(x, z, E, 4, g) + v(a, 0) + .12 * crete(x, z, E * .3, 2, g + 2); if (n < 0) return -v(b, 26) * lisse(-n / .34); return A * (n < .10 ? n / .10 * .12 : .12 + .88 * Math.pow(borne((n - .10) / .5, 0, 1), 1.5));
            }
            case "marais": return A * (fbm(x, z, E, 3, g) + .35 * fbm(x, z, E * .22, 2, g + 1) + v(a, 0));
            case "nervures": {   // lames de roche dressées ; a : épaisseur, b : longueur, c : écart
                double t = v(c, .12) * 2 * Math.PI, ca = Math.cos(t), sa = Math.sin(t), u = x * ca + z * sa + 12 * fbm(x, z, 60, 2, g + 1), w = -x * sa + z * ca, f = u / E - Math.floor(u / E) - .5, n = Math.floor(u / E), l = v(a, 4.5) * (.7 + .6 * blanc((int) n, 4, 0, g));
                double m = lisse((fbm(w, n * 53, v(b, 60), 2, g + 2) + .10) / .22), d = Math.abs(f) * E; return A * m * (1 - lisse((d - l * .6) / (l * .7))) * (.75 + .4 * fbm(w, n * 91, 26, 2, g + 3)) + A * .10 * fbm(x, z, 70, 3, g + 5);
            }
            case "rift": {   // longue faille ; a : demi-largeur, b : profondeur
                double t = v(c, .2) * 2 * Math.PI, u = x * Math.cos(t) + z * Math.sin(t) + 26 * fbm(x, z, 120, 3, g + 1), f = (u / E - Math.floor(u / E) - .5) * E, w = v(a, 14) * (1 + .5 * fbm(x, z, 60, 2, g + 2)), s = lisse((Math.abs(f) - w) / 5); return -v(b, 40) * (1 - s) + A * (.5 + .5 * fbm(x, z, 80, 4, g + 3)) * s;
            }
            case "miroir": return A * .5 * Math.round(2 * fbm(x, z, E, 2, g));   // presque plat, par marches d'un bloc
            default: return A * fbm(x, z, E, 3, g) + A * .15 * fbm(x, z, E / 5, 2, g + 1);
        }
    }
}
