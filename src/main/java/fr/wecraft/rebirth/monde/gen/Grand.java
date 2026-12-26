package fr.wecraft.rebirth.monde.gen;

import static fr.wecraft.rebirth.monde.gen.Bruit.*;

/**
 * Le grand relief : ce qui se voit de loin et rend petit. Chaînes de montagnes continues, falaises en gradins, gorges, dômes, cirques, buttes. Il
 * s'ajoute au relief propre de chaque région, à la même graine partout : une chaîne traverse les régions sans se couper. Entre deux masses, le sol
 * reste calme : c'est ce contraste qui donne l'échelle.
 */
final class Grand {
    final String forme; final double A, E, a, b, c, s; final int g;
    Grand(Json.Obj o, int g) { forme = o.s("forme", "chaine"); A = o.d("amp", 80); E = o.d("ech", 600); a = o.d("a", Double.NaN); b = o.d("b", Double.NaN); c = o.d("c", Double.NaN); s = o.d("seuil", -.10); this.g = g + 40_000 + 311 * o.i("n", 0); }
    private static double v(double x, double d) { return Double.isNaN(x) ? d : x; }

    /** Ce que ce relief ajoute, en blocs. r : tableau de travail de six cases. */
    double hauteur(double x, double z, double[] r) {
        switch (forme) {
            case "chaine": {   // a : demi-largeur ; seuil : part du monde qui en porte ; crête inégale, cols, contreforts
                double wx = x + E * .26 * fbm(x, z, E * .7, 2, g + 1) + E * .04 * fbm(x, z, E * .15, 2, g + 6), wz = z + E * .26 * fbm(x, z, E * .7, 2, g + 2) + E * .04 * fbm(x, z, E * .15, 2, g + 8), d = Math.abs(fbm(wx, wz, E, 2, g)) / v(a, .22); if (d >= 1) return 0;
                double env = lisse((fbm(x, z, E * 1.4, 2, g + 3) - s) / .24 + .5); if (env <= 0) return 0; double t = 1 - d, p = .30 * lisse(t) + .70 * Math.pow(t, 1.9), rav = crete(wx, wz, E * .17, 3, g + 4), som = .78 + .55 * fbm(x, z, E * .28, 3, g + 5);
                return A * env * Math.max(0, p * (.84 + .40 * rav * (1.15 - t))) * Math.max(.35, som) + A * .09 * env * t * t * crete(x, z, 24, 2, g + 7);
            }
            case "gradins": {   // b : nombre de marches, c : raideur ; par endroits la falaise s'adoucit en rampe, c'est par là qu'on monte
                double q = .5 + 1.05 * fbm(x + E * .10 * fbm(x, z, E * .22, 3, g + 1), z + E * .10 * fbm(x, z, E * .22, 3, g + 2), E, 3, g), n = v(b, 2), e = borne(q, 0, .9999) * n, f = Math.floor(e), w = v(c, .05) * (1 + 7 * lisse((fbm(x, z, E * .55, 2, g + 4) - .12) / .22)); return A * (f + lisse((e - f - .5) / w + .5)) / n;
            }
            case "gorge": {   // un plateau haut, une entaille à fond plat ; a : demi-largeur du fond, c : largeur du mur
                double d = Math.abs(fbm(x + E * .16 * fbm(x, z, E * .4, 2, g + 1), z + E * .16 * fbm(x, z, E * .4, 2, g + 2), E, 2, g)) - v(a, .05), w = v(c, .05) * (1 + 3 * lisse((fbm(x, z, E * .4, 2, g + 4) - .15) / .2)); return A * lisse(d / w) * (.86 + .28 * fbm(x, z, E * .5, 2, g + 3));
            }
            case "domes": {   // a : part de cellules ; un sur deux est tranché net, comme une montagne fendue par un glacier
                cellule(x + 9 * fbm(x, z, 46, 2, g + 1), z + 9 * fbm(x, z, 46, 2, g + 2), E, .75, g, r); double t = r[4] / v(a, .6); if (t > 1) return 0; double R = E * (.17 + .15 * t), u = r[0] / R; if (u >= 1.3) return 0;
                double an = r[4] * 977, h = u < 1 ? Math.pow(1 - Math.pow(u, 2.4), .62) : 0, k = ((x - r[2]) * Math.cos(an) + (z - r[3]) * Math.sin(an)) / R + .05 * fbm(x, z, 30, 2, g + 3); if (r[4] * 1000 % 1 < .55) h *= 1 - .92 * lisse((k - .22) / .11); return lisse(r[5] / (E * .04)) * A * (.5 + .55 * t) * h * (1 + .10 * fbm(x, z, 34, 2, g + 4)) + A * .10 * lisse((1.3 - u) / .5);
            }
            case "pics": {   // des sommets isolés à arêtes ; a : part de cellules
                cellule(x + 12 * fbm(x, z, 60, 2, g + 1), z + 12 * fbm(x, z, 60, 2, g + 2), E, .8, g, r); double t = r[4] / v(a, .6); if (t > 1) return 0; double R = E * (.30 + .16 * t), an = Math.atan2(z - r[3], x - r[2]), u = r[0] / R * (1 + .20 * Math.sin(3 * an + r[4] * 400) + .10 * Math.sin(7 * an + r[4] * 900)); if (u >= 1) return 0;
                double p = (.72 * Math.pow(1 - u, 1.7) + .28 * lisse(1 - u)) * lisse(r[5] / (E * .06)); return A * (.5 + .6 * t) * p * (.88 + .24 * crete(x, z, E * .15, 3, g + 3));
            }
            case "cirque": {   // une enceinte : pente douce dehors, mur dedans, une ou deux brèches ; b : creux du fond
                cellule(x, z, E, .6, g, r); double t = r[4] / v(a, .7); if (t > 1) return 0; double R = E * (.24 + .10 * t), an = Math.atan2(z - r[3], x - r[2]), u = (r[0] + E * .035 * fbm(x, z, E * .16, 3, g + 1)) / R, w = u < 1 ? .075 : .30, m = Math.exp(-(u - 1) * (u - 1) / (w * w)); m *= lisse(r[5] / (E * .07)); double br = lisse((fbm(2.2 * Math.cos(an) + r[4] * 90, 2.2 * Math.sin(an) + r[4] * 50, 1.6, 2, g + 2) + .30) / .22);
                return A * m * (.16 + .84 * br) * (.84 + .30 * crete(x, z, E * .10, 3, g + 3)) - v(b, 0) * lisse((1 - u) / .25);
            }
            case "buttes": {   // des tables à parois droites sur un pied d'éboulis ; a : part de cellules, b : finesse
                cellule(x + 10 * fbm(x, z, 38, 3, g + 1), z + 10 * fbm(x, z, 38, 3, g + 2), E, .85, g, r); double t = r[4] / v(a, .6); if (t > 1) return 0; double R = E * (.10 + .17 * t) * v(b, 1), u = r[0] / R + .10 * fbm(x, z, 26, 2, g + 3); if (u >= 1.75) return 0; return A * (.55 + .5 * t) * (.70 * lisse((1 - u) / .10 + .5) + .30 * Math.pow(lisse((1.75 - u) / .85), 1.4));
            }
            case "murs": {   // de longues murailles parallèles, percées ; a : épaisseur, b : longueur d'un pan, c : cap en tours
                double t = v(c, .13) * 2 * Math.PI, ca = Math.cos(t), sa = Math.sin(t), u = x * ca + z * sa + E * .20 * fbm(x, z, E * .9, 2, g + 1), w = -x * sa + z * ca, n = Math.floor(u / E), f = Math.abs(u / E - n - .5) * E, L = v(b, 190), e = v(a, 13) * (.7 + .7 * blanc((int) n, 4, 0, g)), m = lisse((fbm(w, n * 211, L, 2, g + 2) + .16) / .12);
                return A * m * lisse((e - f) / (e * .55) + .5) * (.80 + .45 * fbm(w, n * 97, L * .4, 3, g + 3)) + A * .14 * m * lisse((e * 3.2 - f) / (e * 2.4));
            }
            default: return A * lisse((Math.abs(fbm(x + E * .2 * fbm(x, z, E * .5, 2, g + 1), z + E * .2 * fbm(x, z, E * .5, 2, g + 2), E, 2, g)) - v(a, .06)) / v(c, .26));   // vallée : fond plat, versants lents
        }
    }
}
