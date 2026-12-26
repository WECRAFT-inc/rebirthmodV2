package fr.wecraft.rebirth.monde.gen;

import static fr.wecraft.rebirth.monde.gen.Bruit.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Le générateur des planètes. Tout est fonction de la position et d'une graine : un tronçon se calcule seul, sans attendre ses voisins,
 * et un arbre de quatre-vingts blocs se pose par morceaux. Ordre : biomes (cellules tordues, lisières fondues), relief, matières en
 * grandes taches, filons, grandes formes par étages, plantes, lianes, cristaux. Réglages : data/rebirth/genese/&lt;monde&gt;.json, écrits par
 * tools/mondes. Aucune classe du jeu ici : tools/mondes/Apercu.java s'en sert pour montrer une planète sans lancer Minecraft.
 */
public final class Genese {
    public static final int H = 384;
    private static final int M = 3, N = 16 + 2 * M, K = 18;   // marge des hauteurs brutes, côté du carreau, côté avec une case de marge

    public final String id; public final int mer; public final List<Biome> biomes = new ArrayList<>();
    final int g; final double cellule, fondu; final int fluide, socle; final String forme; final Json.Obj vol, riv; final Map<String, Integer> noms = new HashMap<>();
    private final List<String> etats = new ArrayList<>(); private final List<Groupe> groupes = new ArrayList<>(), lieux = new ArrayList<>();
    private final Map<String, Actif> actifs = new HashMap<>(); private final Function<String, byte[]> lecteur;
    private final ConcurrentHashMap<Long, Carreau> carreaux = new ConcurrentHashMap<>(); private final ConcurrentHashMap<Long, Pose> poses = new ConcurrentHashMap<>();
    private final double[] corn = new double[H]; private int nSol;

    /** Recette d'un biome. */
    public final class Biome {
        public final String id; final int n; final double poids, tache, etire, tacheD, colonnes, pente, corniche, strOnd, strEch, strPart; final Relief relief; final int[] falaise, dessus, fond, rive, plafond, sous, sente, grF, grD; final double[] prF, prD;
        final int coeur, epSous, fenteB, croute, crouteB, croutEp; final int[] strates; final List<Semis> semis = new ArrayList<>(); final List<Liane> lianes = new ArrayList<>(); final List<Cristal> cristaux = new ArrayList<>(); final List<Filon> filons = new ArrayList<>();
        final double fEch, fLarg, fProf; final boolean fDroit; final int couche, coucheEp; final double chN; final int chMin; final int[] chute, cime; final double cimeY, peupleE, melange; final int peuples;
        Biome(Json.Obj o, int n) {
            this.n = n; id = o.s("id", "b" + n); poids = o.d("poids", 1); relief = new Relief(o.o("relief"), g + 1000 * (n + 1), g); falaise = etats(o.t("falaise")); dessus = etats(o.t("dessus")); fond = etats(o.t("fond")); rive = etats(o.t("rive")); plafond = etats(o.t("plafond")); sous = etats(o.t("sous")); sente = etats(o.t("sente"));
            coeur = etat(o.s("coeur", "minecraft:stone")); epSous = o.i("epSous", 2); tache = o.d("tache", 13); etire = o.d("etire", 2.6); tacheD = o.d("tacheDessus", 9); colonnes = o.d("colonnes", 1); pente = o.d("pente", 1.5); corniche = o.d("corniche", 0);
            Json.Obj s = o.o("strates"); strates = s == null ? new int[0] : table(etats(s.t("blocs")), s.d("ep", 3), g + 77 * n); strOnd = s == null ? 0 : s.d("ondul", 4); strEch = s == null ? 60 : s.d("ech", 70); strPart = s == null ? 0 : s.d("part", .8);
            Json.Obj f = o.o("fissures"); fEch = f == null ? 0 : f.d("ech", 60); fLarg = f == null ? 0 : f.d("larg", .02); fProf = f == null ? 0 : f.d("prof", 5); fDroit = f != null && f.b("droit"); fenteB = f == null ? 0 : etat(f.s("bloc", "minecraft:magma_block"));
            Json.Obj c = o.o("croute"); croute = c == null ? 0 : etat(c.s("bloc", "")); crouteB = c == null ? 0 : etat(c.s("dessous", "minecraft:lava")); croutEp = c == null ? 0 : c.i("ep", 2);
            Json.Obj q = o.o("couche"); couche = q == null ? 0 : etat(q.s("bloc", "")); coucheEp = q == null ? 0 : q.i("ep", 3);
            Json.Obj h = o.o("chutes"); chN = h == null ? 0 : h.d("n", 6); chMin = h == null ? 0 : h.i("min", 12); chute = h == null ? new int[0] : etats(h.t("blocs"));
            Json.Obj cm = o.o("cimes"); cime = cm == null ? new int[0] : etats(cm.t("blocs")); cimeY = cm == null ? 0 : cm.d("y", 170); Json.Obj pe = o.o("peuples"); peuples = pe == null ? 0 : pe.i("n", 2); peupleE = pe == null ? 100 : pe.d("ech", 110); melange = pe == null ? 0 : pe.d("melange", .05);
            List<Object> gd = o.l("grains"), gf = o.l("grainsFalaise"); grD = new int[gd.size()]; prD = new double[grD.length]; grF = new int[gf.size()]; prF = new double[grF.length]; for (int i = 0; i < grD.length; i++) { List<?> l = (List<?>) gd.get(i); grD[i] = etat((String) l.get(0)); prD[i] = (Double) l.get(1); } for (int i = 0; i < grF.length; i++) { List<?> l = (List<?>) gf.get(i); grF[i] = etat((String) l.get(0)); prF[i] = (Double) l.get(1); }
            for (Json.Obj x : o.os("semis")) semis.add(new Semis(x)); for (Json.Obj x : o.os("lianes")) lianes.add(new Liane(x)); for (Json.Obj x : o.os("cristaux")) cristaux.add(new Cristal(x)); for (Json.Obj x : o.os("filons")) filons.add(new Filon(x));
        }
    }
    private final class Semis { final int[] pile; final double part, ech, seuil; final int[] sols; final boolean eau; final int etage; Semis(Json.Obj o) { pile = etats(o.s("b", "").split("\\|")); part = o.d("part", .1); ech = o.d("ech", 9); seuil = o.d("seuil", -.45); sols = etats(o.t("sols")); eau = o.b("eau"); etage = o.i("etage", -1); } }
    private final class Liane { final double n; final int l, mid, bout, tete; final boolean pierre; Liane(Json.Obj o) { n = o.d("n", 30); l = o.i("l", 8); mid = etat(o.s("mid", "")); bout = etat(o.s("bout", o.s("mid", ""))); tete = etat(o.s("tete", o.s("mid", ""))); pierre = !o.b("feuilles"); } }
    /** Cristaux modélisés : posés sur toutes les faces voulues. Les états portent [facing=…], remplacé par la face trouvée. */
    private final class Cristal { final int[][] b; final double part, ech, seuil; final boolean sol, mur, haut, eau; Cristal(Json.Obj o) { String[] t = o.t("blocs"); b = new int[t.length][6]; for (int i = 0; i < t.length; i++) for (int f = 0; f < 6; f++) b[i][f] = etat(t[i].replace("?", FACES[f])); part = o.d("part", .02); ech = o.d("ech", 14); seuil = o.d("seuil", .1); String f = o.s("faces", "smh"); sol = f.contains("s"); mur = f.contains("m"); haut = f.contains("h"); eau = o.b("eau"); } }
    private final class Filon { final int b; final double p, r; final int y0, y1, e; Filon(Json.Obj o) { b = etat(o.s("b", "minecraft:iron_ore")); p = o.d("p", .4); r = o.d("r", 2.4); y0 = o.i("y0", 4); y1 = o.i("y1", 200); e = o.i("e", 16); } }
    private static final String[] FACES = {"up", "down", "north", "south", "west", "east"};
    private static final int[][] DIR = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    /** Une famille de grandes formes d'un biome : une case de grille par candidat. */
    private final class Groupe {
        final int k, biome, etage, dy, libre; final Actif[] a; final int[][][] pal; final double cote, pente, ech, seuil; final boolean eau, plafond, grand, terrasse, fixe, flotte, interieur; final int rayon, hm, peuple; final String site; final double serre; final int[] sols;
        Groupe(Json.Obj o, int k, int biome) {
            this.k = k; this.biome = biome; String[] t = o.t("a"); a = new Actif[t.length]; pal = new int[t.length][8 * (teintes.size() + 1)][]; int R = 0, h = 0;
            for (int i = 0; i < t.length; i++) { a[i] = actif(t[i]); R = Math.max(R, a[i].rayon); h = Math.max(h, a[i].dy + a[i].oy); for (int q = 0; q < pal[i].length; q++) { pal[i][q] = new int[a[i].palette.length]; for (int e = 0; e < pal[i][q].length; e++) pal[i][q][e] = etat(teinter(Actif.tourner(a[i].palette[e], q & 3, (q & 7) > 3), q >> 3)); } }
            rayon = R; hm = h; cote = 100 / Math.sqrt(Math.max(.02, o.d("n", 1))); pente = o.d("pente", 2); ech = o.d("ech", hm >= 13 ? 52 : 17); seuil = o.d("seuil", hm >= 13 ? -.22 : -.22); etage = o.i("etage", 0); dy = o.i("dy", 0); libre = o.i("libre", 0); eau = o.b("eau"); plafond = o.b("plafond"); terrasse = o.b("terrasse"); fixe = o.b("fixe"); interieur = o.b("interieur"); flotte = o.b("flotte"); grand = o.m.containsKey("grand") ? o.b("grand") : hm >= 20; sols = etats(o.t("sols")); peuple = o.i("peuple", -1); site = o.s("site", ""); serre = o.d("serre", .82);
        }
    }
    /** Le même bloc dans une teinte voisine : une même forme ne ressort jamais deux fois pareille. */
    private String teinter(String e, int k) { if (k == 0) return e; int c = e.indexOf('['); String n = c < 0 ? e : e.substring(0, c), v = teintes.get(k - 1).get(n); return v == null ? e : c < 0 ? v : v + e.substring(c); }
    private record Pose(Groupe gr, int v, int x, int y, int z, int t, boolean m, int r, int c) {}
    private static final Pose RIEN = new Pose(null, 0, 0, 0, 0, 0, false, 0, 0);

    public Genese(String json, Function<String, byte[]> lecteur) {
        this.lecteur = lecteur; Json.Obj o = Json.lire(json); id = o.s("id", "?"); g = o.i("graine", 1); mer = o.i("mer", 0); cellule = o.d("cellule", 300); fondu = o.d("fondu", 16); forme = o.s("forme", ""); vol = o.o("vol") == null ? new Json.Obj(Map.of()) : o.o("vol"); riv = o.o("riviere");
        etat("minecraft:air"); fluide = etat(o.s("fluide", "minecraft:water")); socle = etat("minecraft:bedrock"); coque = etats(o.t("coque"));
        Json.Obj sn = o.o("sentes"); snEch = sn == null ? 0 : sn.d("ech", 150); snLarg = sn == null ? 0 : sn.d("larg", .07);
        for (Object l : o.l("teintes")) { Map<String, String> m = new HashMap<>(); for (Object q : (List<?>) l) { String[] c = ((String) q).split(">"); m.put(c[0], c[1]); } teintes.add(m); }
        for (Json.Obj b : o.os("biomes")) biomes.add(new Biome(b, biomes.size()));
        nSol = Math.min(biomes.size(), vol.i("dedans", biomes.size())); int k = 0; List<Groupe> l = new ArrayList<>(); int bi = 0; for (Json.Obj b : o.os("biomes")) { for (Json.Obj a : b.os("actifs")) l.add(new Groupe(a, k++, bi)); bi++; }
        l.sort((a, b) -> b.hm != a.hm ? b.hm - a.hm : a.k - b.k); for (Groupe q : l) (q.terrasse ? lieux : groupes).add(q);
        for (int y = 0; y < H; y++) { double q = 0; int e = y / 3; q = blanc(e, 0, 0, g + 5) * 2 - 1; corn[y] = q * Math.abs(q) * 2.2 + .5 * (blanc(y, 1, 0, g + 6) - .5); }
    }
    private final int[] coque; private final double snEch, snLarg; private final List<Map<String, String>> teintes = new ArrayList<>();

    /* ==================================================== palette */
    private int etat(String s) { if (s.isEmpty()) return 0; String q = s.contains(":") ? s : "minecraft:" + s; return noms.computeIfAbsent(q, x -> { etats.add(x); return etats.size() - 1; }); }
    private int[] etats(String[] t) { int[] r = new int[t.length]; for (int i = 0; i < r.length; i++) r[i] = etat(t[i]); return r; }
    /** Noms d'état, dans l'ordre des indices écrits par {@link #tranche}. */
    public List<String> palette() { return etats; }
    private Actif actif(String n) { return actifs.computeIfAbsent(n, q -> { try { return new Actif(q, lecteur.apply(q)); } catch (Exception e) { throw new IllegalStateException("actif " + q + " : " + e, e); } }); }
    /** Couches géologiques : 512 niveaux, épaisseurs irrégulières. */
    private static int[] table(int[] b, double ep, int g) { int[] r = new int[512]; int y = 0, n = 0, last = -1; while (y < 512) { int e = Math.max(1, (int) Math.round(ep * (.4 + 1.3 * blanc(n, 0, 0, g)))), q = (int) (blanc(n, 1, 0, g) * b.length) % b.length; if (q == last) q = (q + 1) % b.length; last = q; for (int i = 0; i < e && y < 512; i++) r[y++] = b[q]; n++; } return r; }

    /* ==================================================== biomes */
    private static final class Travail { final double[] r = new double[6], w = new double[16], eau = new double[1]; int bio; double fente, sente; }
    private static final ThreadLocal<Travail> T = ThreadLocal.withInitial(Travail::new), T2 = ThreadLocal.withInitial(Travail::new);

    /** Poids des biomes en ce point (somme 1) ; renvoie le plus fort. */
    private int poids(double x, double z, double[] w) {
        Arrays.fill(w, 0, biomes.size(), 0); if (nSol == 1) { w[0] = 1; return 0; }
        double c = cellule, X = x + c * .26 * fbm(x, z, c * .55, 3, g + 21) + 7 * fbm(x, z, 26, 2, g + 23), Z = z + c * .26 * fbm(x, z, c * .55, 3, g + 22) + 7 * fbm(x, z, 26, 2, g + 24); int i = (int) Math.floor(X / c), k = (int) Math.floor(Z / c); double min = 1e9; double[] d = new double[9]; int[] b = new int[9];
        for (int q = 0; q < 9; q++) { int I = i + q % 3 - 1, L = k + q / 3 - 1; double qx = (I + .5 + (blanc(I, 1, L, g + 25) - .5) * .7) * c - X, qz = (L + .5 + (blanc(I, 2, L, g + 25) - .5) * .7) * c - Z; d[q] = Math.sqrt(qx * qx + qz * qz); b[q] = tirage(I, L); min = Math.min(min, d[q]); }
        double s = 0; for (int q = 0; q < 9; q++) { double e = (d[q] - min) / fondu; if (e < 6) { double p = Math.exp(-e); w[b[q]] += p; s += p; } }
        int best = 0; for (int q = 0; q < biomes.size(); q++) { w[q] /= s; if (w[q] > w[best]) best = q; } return best;
    }
    private int tirage(int i, int k) {   // deux cases voisines portent rarement le même biome
        double t = 0; for (int q = 0; q < nSol; q++) t += biomes.get(q).poids; int v = Math.floorMod(i + 2 * k + (int) (blanc(i >> 1, 7, k >> 1, g + 26) * 5), nSol); if (blanc(i, 8, k, g + 27) < .72 && blanc(i, 5, k, g + 28) < biomes.get(v).poids) return v;
        double u = blanc(i, 4, k, g + 26) * t; for (int q = 0; q < nSol; q++) { u -= biomes.get(q).poids; if (u < 0) return q; } return 0;
    }
    /** Biome des îles ou du dessus : tiré parmi ceux que « dedans » réserve, sinon celui du sol. */
    private int dessus(double x, double z, int s, double[] w) { return nSol < biomes.size() ? nSol + Math.min(biomes.size() - nSol - 1, (int) (blanc((int) Math.floor(x), s, (int) Math.floor(z), g + 29) * (biomes.size() - nSol))) : poids(x, z, w); }
    /** Biome d'un point à cette hauteur (pour le jeu). */
    public int biome(int x, int y, int z) { if (nSol == biomes.size() || forme.equals("bulles")) return biome(x, z); Carreau c = carreau(x >> 4, z >> 4); int o = ((x & 15) + 1) * K + (z & 15) + 1; return c.bioHaut != null && c.haut[o] > c.h[o] + 4 && y > (forme.equals("cathedrale") ? c.haut[o] - 6 : (c.h[o] + c.haut[o]) / 2) ? c.bioHaut[o] : c.bio[o]; }
    /** Biome d'un point, sans calculer le relief (pour le jeu). */
    public int biome(int x, int z) { if (forme.equals("bulles")) { Carreau c = carreau(x >> 4, z >> 4); return c.bio[((x & 15) + 1) * K + (z & 15) + 1]; } return poids(x + .5, z + .5, new double[16]); }

    /* ==================================================== hauteurs */
    /** Hauteur brute : relief de chaque biome présent, mêlé par son poids ; puis rivière et fissures. */
    private double brut(double x, double z, Travail t) {
        double h = mele(x, z, t), sn = t.eau[0] >= 0 ? 0 : sentier(x, z); t.fente = 0;
        if (sn > 0) h = mel(h, chemin(x, z), sn);   // la sente : un relief adouci, d'autant plus que la pente est forte ; elle se marche d'un bout à l'autre
        t.sente = sn;
        if (riv != null) { double e = riv.d("ech", 260), l = riv.d("larg", .035), v = Math.abs(fbm(x + 22 * fbm(x, z, 70, 2, g + 31), z + 22 * fbm(x, z, 70, 2, g + 32), e, 2, g + 30)), f = mer - riv.d("prof", 4), V = riv.d("vallee", 5); if (v < l * (1 + V)) { double k = (v - l) / (l * V), a = h; h = v < l ? Math.min(h, f + 1.5 * fbm(x, z, 14, 2, g + 33) + (mer - f) * lisse((v / l - .72) / .28)) : Math.min(h, mel(mer + 1, Math.max(h, mer + 1), lisse(k) * (.35 + .65 * k))); if (sn > .3 && h < mer) h = Math.max(h, mel(h, Math.min(a, mer), lisse((sn - .3) / .35))); } }   // un gué là où la sente coupe la rivière
        Biome b = biomes.get(t.bio); if (b.fEch > 0 && sn < .6) { double v = b.fDroit ? traces(x, z, b) : Math.min(Math.abs(fbm(x + 5 * fbm(x, z, 17, 2, g + 35), z + 5 * fbm(x, z, 17, 2, g + 36), b.fEch, 2, g + 34 + b.n)), 1.5 * Math.abs(fbm(x, z, b.fEch * .55, 2, g + 37 + b.n))) / b.fLarg; if (v < 1) { t.fente = (1 - v) * Math.min(1, (t.w[t.bio] - .4) * 3); if (t.fente > 0) h -= b.fProf * Math.min(1, t.fente * 2.2); else t.fente = 0; } }
        return h;
    }
    /* Le relief adouci des sentes : hauteurs relevées tous les huit blocs, floutées trois fois, gardées par dalles de 256 blocs. */
    private static final int PAS = 8, DN = 32; private static final double[] FLOU = {1., 2.2, 4.6, 9.};
    private final ConcurrentHashMap<Long, float[]>[] dalles = nappes();
    @SuppressWarnings("unchecked") private static ConcurrentHashMap<Long, float[]>[] nappes() { ConcurrentHashMap<Long, float[]>[] r = new ConcurrentHashMap[FLOU.length + 1]; for (int i = 0; i < r.length; i++) r[i] = new ConcurrentHashMap<>(); return r; }
    private float[] dalle(int n, int a, int b) {
        long k = cle(a, b); float[] d = dalles[n].get(k); if (d != null) return d; d = new float[DN * DN];
        if (n == 0) { Travail u = T2.get(); for (int i = 0; i < DN; i++) for (int q = 0; q < DN; q++) d[i * DN + q] = (float) mele((a * DN + i) * PAS, (b * DN + q) * PAS, u); }
        else {
            double s = FLOU[n - 1]; int R = (int) Math.ceil(s * 2.4), L = DN + 2 * R; double[] w = new double[2 * R + 1]; double t = 0; for (int i = -R; i <= R; i++) t += w[i + R] = Math.exp(-i * i / (2 * s * s)); double[] m = new double[L * DN];
            for (int i = 0; i < L; i++) { int I = i - R, ta = Math.floorDiv(I, DN), ia = Math.floorMod(I, DN); float[] q0 = dalle(0, a + ta, b - 1), q1 = dalle(0, a + ta, b), q2 = dalle(0, a + ta, b + 1); for (int q = 0; q < DN; q++) { double v = 0; for (int c = -R; c <= R; c++) { int z = q + c; float[] f = z < 0 ? q0 : z >= DN ? q2 : q1; v += w[c + R] * f[ia * DN + (z + DN) % DN]; } m[i * DN + q] = v / t; } }
            for (int i = 0; i < DN; i++) for (int q = 0; q < DN; q++) { double v = 0; for (int c = -R; c <= R; c++) v += w[c + R] * m[(i + R + c) * DN + q]; d[i * DN + q] = (float) (v / t); }
        }
        if (dalles[n].size() > 500) dalles[n].clear(); dalles[n].put(k, d); return d;
    }
    private double nappe(int n, double x, double z) { x /= PAS; z /= PAS; int i = (int) Math.floor(x), k = (int) Math.floor(z); double u = x - i, v = z - k; return mel(mel(noeud(n, i, k), noeud(n, i, k + 1), v), mel(noeud(n, i + 1, k), noeud(n, i + 1, k + 1), v), u); }
    private double noeud(int n, int i, int k) { return dalle(n, Math.floorDiv(i, DN), Math.floorDiv(k, DN))[Math.floorMod(i, DN) * DN + Math.floorMod(k, DN)]; }
    private double raideur(int n, double x, double z) { double a = nappe(n, x + 6, z) - nappe(n, x - 6, z), b = nappe(n, x, z + 6) - nappe(n, x, z - 6); return Math.sqrt(a * a + b * b) / 12; }
    private double chemin(double x, double z) { double h = nappe(1, x, z); for (int n = 1; n < FLOU.length; n++) { double k = lisse((raideur(n, x, z) - .30) / .30); if (k <= 0) break; h = mel(h, nappe(n + 1, x, z), k); } return h; }
    /** Relief des biomes présents, mêlés par leur poids. */
    private double mele(double x, double z, Travail t) {
        t.bio = poids(x, z, t.w); double h = 0, eau = -1; t.eau[0] = -1;
        for (int i = 0; i < biomes.size(); i++) if (t.w[i] > .004) { t.eau[0] = -1; h += t.w[i] * biomes.get(i).relief.hauteur(x, z, t.r, t.eau); if (i == t.bio && t.w[i] > .93) eau = t.eau[0]; }
        t.eau[0] = eau; return h;
    }
    /** Le réseau de sentes, passages d'animaux qui relient tout : 1 au milieu, 0 dehors. En terrain rude, un second réseau, plus serré, passe les falaises. */
    double sentier(double x, double z) {
        if (snEch <= 0) return 0; double a = piste(x, z, snEch, snLarg, 41); if (a >= 1) return a; double b = piste(x, z, snEch * .52, snLarg * 1.7, 51); if (b <= a) return a;
        double r = lisse((Math.max(raideur(2, x, z), 1.35 * raideur(3, x, z)) - .17) / .15); return Math.max(a, lisse(b * r * 1.15));
    }
    private double piste(double x, double z, double e, double l, int k) { double v = Math.abs(fbm(x + 18 * fbm(x, z, 60, 2, g + k), z + 18 * fbm(x, z, 60, 2, g + k + 1), e, 2, g + k + 2)) / l; return v >= 1 ? 0 : lisse((1 - v) * 1.9); }
    /** Une forme posée là barrerait-elle une sente ? */
    private boolean surSentier(int x, int z, double r) {
        if (snEch <= 0) return false; if (sentier(x + .5, z + .5) > .15) return true; if (r > 1.5) for (int i = 0; i < 6; i++) if (sentier(x + .5 + r * .75 * Math.cos(i * 1.047), z + .5 + r * .75 * Math.sin(i * 1.047)) > .5) return true; return false;
    }

    /** Tracés à angle droit, comme un circuit : des segments de grille, présents ou non. 0 au milieu du trait, 1 au bord. */
    private double traces(double x, double z, Biome b) {
        double m = 9; for (int n = 0; n < 2; n++) { double e = b.fEch * (n == 0 ? 1 : .42), l = b.fLarg * (n == 0 ? 1 : .6); for (int a = 0; a < 2; a++) { double u = a == 0 ? x : z, v = a == 0 ? z : x; int i = (int) Math.floor(u / e + .5), k = (int) Math.floor(v / (e * 1.6) + blanc(i, a, n, g + 38)); if (blanc(i, k, a + 2 * n, g + 39) < .46) m = Math.min(m, Math.abs(u - i * e) / l); } } return m; }

    /** Tout ce qu'il faut savoir du sol d'un tronçon, avec une case de marge : bits de matière, hauteurs, pente, biome. */
    private final class Carreau {
        final short[] h = new short[K * K], haut = new short[K * K], eau = new short[K * K]; final float[] pn = new float[K * K]; final byte[] bio = new byte[K * K], fente = new byte[K * K], sen = new byte[K * K]; final long[] plein = new long[K * K * 6]; final byte[] bioHaut; int ymin = H, ymax = 1;
        double[][] bulles; 
        Carreau(int cx, int cz) {
            Travail t = T.get(); double[] f = new double[N * N]; byte[] b0 = new byte[N * N]; float[] fe = new float[N * N], sn = new float[N * N]; short[] e0 = new short[N * N]; int X = cx * 16 - M, Z = cz * 16 - M; bioHaut = forme.equals("iles") || forme.equals("etages") || forme.equals("cathedrale") ? new byte[K * K] : null;
            List<Pose> li = lieux.isEmpty() ? List.of() : autour(lieux, cx * 16 + 8, cz * 16 + 8, 30, true);
            for (int i = 0; i < N; i++) for (int k = 0; k < N; k++) { int q = i * N + k; double x = X + i + .5, z = Z + k + .5, v = brut(x, z, t); f[q] = v; b0[q] = (byte) t.bio; fe[q] = (float) t.fente; sn[q] = (float) t.sente; e0[q] = (short) Math.round(t.eau[0]); for (Pose p : li) { double d = Math.hypot(x - p.x, z - p.z) + 2.5 * fbm(x, z, 11, 2, g + 40), r = p.r * .8, w = lisse(1 - (d - r) / (r * .45 + 6)); if (w > 0) { f[q] = mel(f[q], p.y - 1 + .01, w); if (w > .5) { fe[q] = 0; e0[q] = -1; b0[q] = (byte) p.gr.biome; } } } }
            if (forme.equals("bulles")) bulles(cx, cz, f, b0, X, Z);
            for (int i = 0; i < K; i++) for (int k = 0; k < K; k++) {
                int q = (i + M - 1) * N + k + M - 1, o = i * K + k; double dx = 0, dz = 0; for (int s = -1; s <= 1; s++) { double w = s == 0 ? .5 : .25; dx += w * (f[q + N + s] - f[q - N + s]); dz += w * (f[q + 1 + s * N] - f[q - 1 + s * N]); } double p = Math.sqrt(dx * dx + dz * dz) * .5; pn[o] = (float) p; bio[o] = b0[q]; fente[o] = (byte) (fe[q] * 100); sen[o] = (byte) (sn[q] * 100); eau[o] = e0[q];
                int x = X + M - 1 + i, z = Z + M - 1 + k; Biome b = biomes.get(b0[q]); double j = .65 * (blanc(x, 0, z, g + 5) - .5) + .6 * (blanc(x >> 1, 1, (z + (x >> 1)) >> 1, g + 6) - .5); int y = (int) borne(Math.round(f[q] + (e0[q] >= 0 ? 0 : b.colonnes * Math.min(p, 4) * 1.7 * j * (1 - sn[q]))), 2, H - 12); h[o] = (short) y; haut[o] = (short) y;
                remplir(o, 0, y); if (b.corniche > 0 && p > .8 && sn[q] < .25) for (int v = Math.max(3, y - 9); v <= y + 9; v++) { boolean s = v <= y + corn[v] * b.corniche * Math.min(p, 4); if (s && v > y) bit(o, v, true); else if (!s && v <= y) bit(o, v, false); }
            }
            if (!forme.isEmpty()) volume(cx, cz);
            for (int i = 0; i < K * K; i++) { ymin = Math.min(ymin, h[i]); ymax = Math.max(ymax, haut[i] + 10); } if (!forme.isEmpty() && !forme.equals("bulles")) { ymin = Math.min(ymin, 8); ymax = H - 8; }
        }
        void bit(int o, int y, boolean v) { if (v) plein[o * 6 + (y >> 6)] |= 1L << (y & 63); else plein[o * 6 + (y >> 6)] &= ~(1L << (y & 63)); }
        boolean plein(int o, int y) { return y < 0 || y < H && (plein[o * 6 + (y >> 6)] >>> (y & 63) & 1) != 0; }
        void remplir(int o, int a, int b) { for (int y = Math.max(0, a); y <= b && y < H; ) { if ((y & 63) == 0 && y + 63 <= b) { plein[o * 6 + (y >> 6)] = -1L; y += 64; } else bit(o, y++, true); } }

        /** Formes qu'une carte de hauteurs ne sait pas dire : îles, plafond, alvéoles, trous dans les lames de roche. */
        private void volume(int cx, int cz) {
            Travail t = T.get(); double[] r = t.r;
            for (int i = 0; i < K; i++) for (int k = 0; k < K; k++) {
                int o = i * K + k, x = cx * 16 - 1 + i, z = cz * 16 - 1 + k;
                switch (forme) {
                    case "iles", "etages" -> {   // îles volantes : dessus habité, racines de roche
                        if (forme.equals("iles")) haut[o] = -1; double E = vol.d("ech", 84), y0 = vol.d("y0", 100), y1 = vol.d("y1", 170), pf = vol.d("prof", .85), part = vol.d("part", .8), grp = vol.d("grappe", 0), grs = vol.d("grappeS", 0), pet = vol.d("petites", 0); int n = vol.i("couches", 2);
                        for (int c = 0; c < n; c++) { int G = g + 300 + 31 * c, I = (int) Math.floor(x / E), L = (int) Math.floor(z / E); for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                            int A = I + a, B = L + b; if (blanc(A, 0, B, G) > part || grp > 0 && fbm((A + .5) * E, (B + .5) * E, grp, 2, g + 299) < grs) continue; double qx = (A + .5 + (blanc(A, 1, B, G) - .5) * .6) * E, qz = (B + .5 + (blanc(A, 2, B, G) - .5) * .6) * E, R = E * (.26 + .30 * blanc(A, 3, B, G)) * (blanc(A, 5, B, G) < pet ? .34 : 1), d = Math.hypot(x + .5 - qx, z + .5 - qz); if (d > R * 1.4) continue;
                            double u = 1 - d / (R * (1 + .42 * fbm(x, z, R * .9, 3, G + 5))); if (u <= 0) continue; double cy = y0 + (y1 - y0) * (c + .15 + .7 * blanc(A, 4, B, G)) / n, m = vol.d("relief", 9); double top = cy + 2.5 * Math.sqrt(u) + m * lisse(u * 2.2) * (.35 + fbm(x, z, 38, 3, G + 6)), bas = cy - R * pf * Math.pow(u, 1.2) * (.38 + .95 * lisse(.5 + .5 * crete(x, z, R * .42, 3, G + 7))) - 1.5 - Math.min(1, u * 3) * R * .16 * (1 + fbm(x, z, 7, 3, G + 8) * 1.6);
                            int yt = (int) Math.round(top), yb = (int) Math.round(bas); remplir(o, Math.max(yb, 4), yt); if (yt > haut[o]) { haut[o] = (short) yt; bioHaut[o] = (byte) dessus(qx, qz, c, t.w); pn[o] = forme.equals("iles") ? (float) (u < .10 ? 3 : .4 + 1.2 * Math.abs(fbm(x, z, 20, 2, G))) : pn[o]; } } }
                        if (vol.d("ponts", forme.equals("iles") ? .85 : 0) > 0) ponts(o, x, z, t);
                    }
                    case "cathedrale" -> {   // une voûte de glace sur un monde clos, des piliers en sablier, des fentes de jour
                        double c = vol.d("plafond", 150) + 11 * fbm(x, z, 70, 3, g + 310) - 5 * lisse(crete(x, z, 40, 2, g + 311)), e = vol.d("ep", 20) + 6 * fbm(x, z, 90, 2, g + 312), f = Math.abs(fbm(x + 9 * fbm(x, z, 30, 2, g + 313), z, 120, 2, g + 314)); int sol = h[o]; double hm = (sol + c) / 2, dh = (c - sol) / 2;
                        cellule(x + 6 * fbm(x, z, 24, 2, g + 315), z + 6 * fbm(x, z, 24, 2, g + 316), vol.d("piliers", 74), .7, g + 317, r); if (r[4] < .8) { double R = 3 + 6 * r[4], q = r[0]; for (int y = sol; y < c; y++) { double s = (y - hm) / dh; if (q < R * (1 + 1.9 * s * s * Math.abs(s) + .16 * fbm(x, y * 1.4, z, 9, 2, g + 318) * 2)) bit(o, y, true); } }
                        if (f > vol.d("jour", .022) || r[0] < 14) remplir(o, (int) Math.round(c), (int) Math.round(c + e)); haut[o] = (short) (f > vol.d("jour", .022) ? Math.round(c + e) : -1); bioHaut[o] = (byte) (nSol < biomes.size() ? nSol : bio[o]);
                    }
                    case "creux" -> {   // rayons de ruche : planchers, parois hexagonales percées, puits de jour
                        int top = h[o]; double E = vol.d("ech", 26), et = vol.d("etage", 22); for (int y = 6; y < top - vol.i("toit", 7); y++) bit(o, y, false);
                        for (int y = 6; y < top - vol.i("toit", 7); ) {
                            int n = (int) Math.floor((y + 3 * fbm(x, z, 60, 2, g + 320)) / et); double b = n * et - 3 * fbm(x, z, 60, 2, g + 320); cellule(x + 2 * fbm(x, z, 14, 2, g + 321) + n * 13.7, z + 2 * fbm(x, z, 14, 2, g + 322) + n * 7.3, E, .42, g + 323, r); double puits = r[4], w = 1.5 + 1.1 * Math.pow(Math.abs((y - b) / et - .5) * 2, 3) * 2; boolean porte = blanc((int) Math.round((r[2] + r[3]) * 3 + r[1]), n, 0, g + 324) < .5;
                            for (; y < top - vol.i("toit", 7) && Math.floor((y + 3 * fbm(x, z, 60, 2, g + 320)) / et) == n; y++) { double v = (y - b) / et; boolean plancher = v < .14 && puits < .84, mur = r[5] < w * (1 + 1.4 * Math.pow(Math.abs(v - .5) * 2, 4)) && !(fbm(x, y, z, 17, 2, g + 325) > .02 && v > .14 && v < .72); if (plancher || mur) bit(o, y, true); }
                        }
                        cellule(x + n2(x, z), z, E, .42, g + 326, r); if (r[4] > .93 && r[0] < E * .3) for (int y = top - vol.i("toit", 7) - 1; y <= top + 4; y++) bit(o, y, false);
                    }
                    case "arches" -> {   // des trous ronds au pied des lames : il reste l'arche
                        double e = vol.d("ech", 38); cellule(x, z, e, .8, g + 330, r); double R = e * (.20 + .13 * r[4]), q = r[0] / R; int s = h[o]; if (q < 1) { double b = vol.d("base", 92) - 2, c = b + R * 1.5 * Math.sqrt(1 - q * q) * (1 + .2 * fbm(x, z, 8, 2, g + 331)); if (s > c + 2) for (int y = (int) b; y < c; y++) bit(o, y, false); }
                    }
                    default -> {}
                }
            }
        }
        /** Des ponts de roche d'une île à l'autre : c'est par eux qu'on se déplace. Jamais plus raide qu'un escalier. */
        private void ponts(int o, int x, int z, Travail t) {
            double E = vol.d("ech", 84), part = vol.d("ponts", .85); int n = vol.i("couches", 2), I = (int) Math.floor(x / E), L = (int) Math.floor(z / E);
            for (int c = 0; c < n; c++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                double[] p = ile(I + a, L + b, c); if (p == null) continue;
                for (int k = 0; k < 4; k++) {
                    int c2 = k < 3 ? c : c + 1; if (c2 >= n || blanc(I + a, 40 + k, L + b, g + 300 + 31 * c) > part) continue; double[] q = ile(I + a + (k == 0 || k == 2 ? 1 : 0), L + b + (k == 1 || k == 2 ? 1 : 0), c2); if (q == null) continue;
                    double dx = q[0] - p[0], dz = q[1] - p[1], len = Math.hypot(dx, dz), vide = len - (p[3] + q[3]) * .8; if (len < 12 || vide > Math.max(46, E * .56) || Math.abs(q[2] - p[2]) > .8 * Math.max(6, len - (p[3] + q[3]) * .45)) continue;
                    double u = ((x + .5 - p[0]) * dx + (z + .5 - p[1]) * dz) / (len * len); if (u < 0 || u > 1) continue; double lat = ((x + .5 - p[0]) * dz - (z + .5 - p[1]) * dx) / len + 7 * Math.sin(Math.PI * u) * fbm(u * len, k * 9.1 + p[0] * .01, 26, 2, g + 345), w = 1.9 + 1.1 * fbm(x, z, 11, 2, g + 346) + 4.5 * Math.pow(Math.abs(2 * u - 1), 4); if (Math.abs(lat) > w) continue;
                    double m0 = p[3] * .45 / len, m1 = 1 - q[3] * .45 / len, v = borne((u - m0) / Math.max(.05, m1 - m0), 0, 1); int top = (int) Math.round(mel(p[2], q[2], v) + 1.4 - 3 * Math.sin(Math.PI * v) * Math.min(1, vide / 20)); if (top <= haut[o]) continue;
                    double ep = 2.2 + 2.6 * (1 - Math.abs(lat) / w) + 4 * Math.pow(Math.abs(2 * u - 1), 6) + 1.6 * fbm(x, z, 5, 2, g + 347); if (haut[o] >= top - ep - 1 && u > .02 && u < .98 && haut[o] >= top - 1) continue; remplir(o, Math.max(4, (int) Math.round(top - ep)), top); haut[o] = (short) top; bioHaut[o] = (byte) dessus(u < .5 ? p[0] : q[0], u < .5 ? p[1] : q[1], c, t.w); if (forme.equals("iles")) pn[o] = .3f;
                }
            }
        }
        /** Île d'une case, telle que « volume » la taille : {x, z, hauteur, rayon} ou null. */
        private double[] ile(int A, int B, int c) {
            double E = vol.d("ech", 84), y0 = vol.d("y0", 100), y1 = vol.d("y1", 170), grp = vol.d("grappe", 0); int G = g + 300 + 31 * c;
            if (blanc(A, 0, B, G) > vol.d("part", .8) || grp > 0 && fbm((A + .5) * E, (B + .5) * E, grp, 2, g + 299) < vol.d("grappeS", 0)) return null;
            return new double[]{(A + .5 + (blanc(A, 1, B, G) - .5) * .6) * E, (B + .5 + (blanc(A, 2, B, G) - .5) * .6) * E, y0 + (y1 - y0) * (c + .15 + .7 * blanc(A, 4, B, G)) / vol.i("couches", 2), E * (.26 + .30 * blanc(A, 3, B, G)) * (blanc(A, 5, B, G) < vol.d("petites", 0) ? .34 : 1)};
        }
        private double n2(int x, int z) { return 3 * fbm(x, z, 20, 2, g + 327); }

        /** Bulles posées sur un désert sans air : sol de jardin dedans, coquille de verre autour. */
        private void bulles(int cx, int cz, double[] f, byte[] b0, int X, int Z) {
            List<double[]> l = new ArrayList<>(); double E = vol.d("ech", 92); int I = (int) Math.floor((cx * 16 + 8) / E), L = (int) Math.floor((cz * 16 + 8) / E);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { double[] q = bulle(I + a, L + b); if (q != null && Math.hypot(q[0] - cx * 16 - 8, q[2] - cz * 16 - 8) < q[3] * GONFLE + 16) l.add(q); }
            bulles = l.toArray(new double[0][]);
            for (int i = 0; i < N; i++) for (int k = 0; k < N; k++) for (double[] q : bulles) { double x = X + i + .5, z = Z + k + .5, d = Math.hypot(x - q[0], z - q[2]), R = q[3]; if (d > R * 1.5) continue; double s = q[1] - R * .28 + 3 * fbm(x, z, 22, 3, g + 341) * lisse((R * .9 - d) / 8), e = loin(q, x, q[1] - R * .28 + .5, z) - R; int c = i * N + k; if (e < 1) { f[c] = e > -2 ? q[1] - R * .28 : s; b0[c] = (byte) q[4]; } else f[c] = mel(q[1] - R * .28 - 1, f[c], lisse((e - 1) / (R * .25))); }
        }
    }
    /** Une bulle n'est jamais ronde : elle s'affaisse d'un côté, se gonfle de l'autre. Distance au centre, ramenée au rayon de la bulle ; la coque est à q[3]. */
    private static final double GONFLE = 1.24;
    private double loin(double[] q, double x, double y, double z) {
        double a = x - q[0], b = y - q[1], c = z - q[2], d = Math.sqrt(a * a + b * b + c * c); if (d < 1e-6) return 0; double k = 1.5 / d, o = q[0] * .013 + q[2] * .029; return d / Math.min(GONFLE, 1 + .30 * perlin(a * k + o, b * k + 3.1, c * k - o, g + 352) + .10 * perlin(a * k * 2.6 - o, b * k * 2.6, c * k * 2.6 + 5.3, g + 353) - .10 * b / d);
    }
    /** Bulle d'une case : {x, y, z, rayon, biome du dedans} ou null. */
    double[] bulle(int i, int k) { double[] r = bulles.computeIfAbsent(cle(i, k), c -> { double[] q = souffler(i, k); return q == null ? SANS : q; }); return r == SANS ? null : r; }
    private static final double[] SANS = {};
    private final java.util.concurrent.ConcurrentHashMap<Long, double[]> bulles = new java.util.concurrent.ConcurrentHashMap<>();
    private double[] souffler(int i, int k) {
        double E = vol.d("ech", 92); if (blanc(i, 0, k, g + 340) > vol.d("part", .72)) return null; double R = vol.d("r0", 15) + vol.d("r1", 17) * blanc(i, 3, k, g + 340), x = (i + .5 + (blanc(i, 1, k, g + 340) - .5) * .42) * E, z = (k + .5 + (blanc(i, 2, k, g + 340) - .5) * .42) * E;
        Travail t = new Travail(); double y = 0; int n = 0; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { double v = 0; poids(x + a * R * .8, z + b * R * .8, t.w); for (int q = 0; q < biomes.size(); q++) if (t.w[q] > .004) v += t.w[q] * biomes.get(q).relief.hauteur(x + a * R * .8, z + b * R * .8, t.r, t.eau); y += v; n++; }
        int d0 = vol.i("dedans", 1), nb = biomes.size() - d0; return new double[]{x, Math.round(y / n) + R * .28 + 1, z, R, d0 + Math.min(nb - 1, (int) (blanc(i, 4, k, g + 340) * nb))};
    }
    /** Clé de la bulle d'air qui contient ce point ; 0 hors de toute bulle. */
    public long bulleDe(double x, double y, double z) {
        if (!forme.equals("bulles")) return 0; double E = vol.d("ech", 92); int I = (int) Math.floor(x / E), L = (int) Math.floor(z / E);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { double[] q = bulle(I + a, L + b); if (q != null && loin(q, x, y, z) < q[3]) return cle(I + a, L + b) * 2 + 1; }
        return 0;
    }
    public boolean dansBulle(double x, double y, double z) { return bulleDe(x, y, z) != 0; }
    /** Distance à la coque la plus proche ; 999 si aucune bulle alentour. */
    public double versBulle(double x, double y, double z) {
        if (!forme.equals("bulles")) return 999; double E = vol.d("ech", 92), m = 999; int I = (int) Math.floor(x / E), L = (int) Math.floor(z / E);
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) { double[] q = bulle(I + a, L + b); if (q != null) m = Math.min(m, loin(q, x, y, z) - q[3]); }
        return m;
    }

    private static long cle(int a, int b) { return (long) a << 32 | b & 0xFFFFFFFFL; }
    private Carreau carreau(int cx, int cz) { long k = cle(cx, cz); Carreau c = carreaux.get(k); if (c == null) { if (carreaux.size() > 1400) carreaux.clear(); c = new Carreau(cx, cz); carreaux.put(k, c); } return c; }

    /** Rend la mémoire quand plus personne n'explore cette planète. */
    public void oublier() { carreaux.clear(); poses.clear(); bulles.clear(); for (var d : dalles) d.clear(); }
    /** Nom de la forme générale : îles, étages, voûte, alvéoles, arches, bulles ; vide pour un relief simple. */
    public String forme() { return forme; }
    /** Hauteur du sol (dernier bloc plein du terrain, sans les arbres). etage 0 : là où l'on marche ; 1 : au-dessus (îles, dessus de la voûte). −1 : le vide. */
    public int sol(int x, int z, int etage) { Carreau c = carreau(x >> 4, z >> 4); int o = ((x & 15) + 1) * K + (z & 15) + 1; return forme.equals("iles") ? c.haut[o] : etage == 1 ? c.haut[o] : c.h[o]; }
    public int sol(int x, int z) { return sol(x, z, 0); }
    public double pente(int x, int z) { return carreau(x >> 4, z >> 4).pn[((x & 15) + 1) * K + (z & 15) + 1]; }
    private int bioDe(int x, int z, int etage) { Carreau c = carreau(x >> 4, z >> 4); int o = ((x & 15) + 1) * K + (z & 15) + 1; return c.bioHaut != null && (forme.equals("iles") || etage == 1) ? c.bioHaut[o] : c.bio[o]; }

    /* ==================================================== grandes formes */
    private Pose pose(Groupe q, int i, int k) {
        long c = (long) q.k << 52 ^ (long) (i & 0x3FFFFFF) << 26 ^ k & 0x3FFFFFF; Pose p = poses.get(c); if (p == null) { if (poses.size() > 200_000) poses.clear(); p = choisir(q, i, k); poses.put(c, p); } return p == RIEN ? null : p;
    }
    /** Le peuplement qui domine ici : une espèce, à toutes les tailles, par nappes d'une centaine de blocs. */
    private int peuplement(Biome b, double x, double z) { int r = 0; double m = -9; for (int s = 0; s < b.peuples; s++) { double v = fbm(x + 9 * fbm(x, z, 22, 2, g + 820), z + 9 * fbm(x, z, 22, 2, g + 821), b.peupleE, 2, g + 830 + 40 * b.n + s); if (v > m) { m = v; r = s; } } return r; }
    /** Ce que vaut un emplacement pour un géant. */
    private double note(Groupe q, int x, int z, Travail w) {
        double h = brut(x + .5, z + .5, w); if (w.bio != q.biome) return -1000; if (w.sente > .15) return -950; if (h < mer + 1 && !q.eau) return -999; double m = 0, mn = 1e9, mx = -1e9; for (int u = 0; u < 6; u++) { double v = brut(x + 26 * Math.cos(u * 1.0472), z + 26 * Math.sin(u * 1.0472), w); m += v / 6; mn = Math.min(mn, v); mx = Math.max(mx, v); }
        return switch (q.site) { case "haut" -> (h - m) * 1.6 + h * .3; case "bas" -> (m - h) * 1.2 - h * .4 - Math.abs(mx - mn) * .2; case "bord" -> Math.min(60, h - mn) - 1.6 * Math.abs(mx - h); default -> -(mx - mn) + h * .04; };
    }
    private Pose choisir(Groupe q, int i, int k) {
        int G = g + 5000 + 97 * q.k; int x = (int) Math.floor((i + .08 + .84 * blanc(i, 1, k, G)) * q.cote), z = (int) Math.floor((k + .08 + .84 * blanc(i, 2, k, G)) * q.cote), v = (int) (blanc(i, 3, k, G) * q.a.length) % q.a.length, t = q.fixe ? 0 : (int) (blanc(i, 4, k, G) * 4) & 3; boolean m = !q.fixe && blanc(i, 5, k, G) < .5; Actif a = q.a[v]; int R = Math.max((int) (a.dy * .045) + 1, a.dy < a.rayon * 1.3 ? (int) ((a.rayon - 1) * .4) : 1), nc = teintes.size() + 1, c = nc == 1 ? 0 : blanc(i, 7, k, G) < .42 ? 0 : 1 + (int) (blanc(i, 8, k, G) * (nc - 1)) % (nc - 1);
        if (!q.site.isEmpty() && q.etage == 0 && !q.plafond && !q.interieur) {   // un géant ne pousse pas n'importe où : crête, bord de falaise, fond de vallée ou replat
            Travail w = new Travail(); double best = -1e9; int bx = x, bz = z; for (int u = 0; u < 9; u++) { int X = (int) Math.floor((i + .10 + .80 * blanc(i, 20 + 2 * u, k, G)) * q.cote), Z = (int) Math.floor((k + .10 + .80 * blanc(i, 21 + 2 * u, k, G)) * q.cote); double n = note(q, X, Z, w); if (n > best) { best = n; bx = X; bz = Z; } } if (best < -900) return RIEN; x = bx; z = bz;
        }
        if (q.peuple >= 0 && peuplement(biomes.get(q.biome), x, z) != q.peuple && blanc(i, 9, k, G) > biomes.get(q.biome).melange) return RIEN;
        if (fbm(x, z, q.ech, 2, g + 7000 + (q.hm >= 13 ? 0 : 31 * q.k)) < q.seuil + (q.hm >= 45 ? .08 : 0)) return RIEN;
        int y;
        if (q.terrasse) {
            Travail w = new Travail(); double s = 0, mn = 1e9, mx = -1e9; for (int u = 0; u < 9; u++) { double h = brut(x + (u % 3 - 1) * a.rayon * .7, z + (u / 3 - 1) * a.rayon * .7, w); if (u == 4 && w.bio != q.biome) return RIEN; s += h; mn = Math.min(mn, h); mx = Math.max(mx, h); } if (mx - mn > q.pente * 12 || s / 9 < mer + 2) return RIEN; y = (int) Math.round(s / 9) + 1;
        } else {
            if (bioDe(x, z, q.etage) != q.biome) return RIEN;
            if (!q.plafond && !q.interieur && !q.flotte && q.etage == 0 && surSentier(x, z, a.dy >= 13 && a.dy > a.rayon ? a.dy * .07 + 1.5 : a.rayon)) return RIEN;
            if (q.flotte) { for (int u = 0; u < 9; u++) if (sol(x + (u % 3 - 1) * a.rayon * 2 / 3, z + (u / 3 - 1) * a.rayon * 2 / 3) > mer - 2) return RIEN; for (Groupe o : groupes) { if (o == q) break; if (o.flotte && heurte(o, x, z, a.rayon, 1.02)) return RIEN; } return new Pose(q, v, x, mer + 1 + q.dy, z, t, m, a.rayon, c); }
            int s = q.interieur ? creux(x, z, blanc(i, 6, k, G), q.plafond, q.hm) : q.plafond ? plafond(x, z) : sol(x, z, q.etage); if (q.interieur) return s < 0 ? RIEN : new Pose(q, v, x, (q.plafond ? s : s + 1) + q.dy, z, t, m, a.rayon, c);
            if (s < 0 || !q.plafond && pente(x, z) > q.pente || !q.eau && !q.plafond && s < mer || q.eau && s > mer - Math.max(3, q.libre)) return RIEN;
            if (!q.plafond) { int[] b = new int[9]; int n = 0; for (int u = -1; u <= 1; u++) for (int w = -1; w <= 1; w++) { int e = sol(x + u * R, z + w * R, q.etage); if (e < 0 || !q.eau && e < mer - 1) return RIEN; b[n++] = e; } Arrays.sort(b); if (b[8] - b[0] > 3 + q.pente * R * 3) return RIEN; s = b[2]; Carreau cc = carreau(x >> 4, z >> 4); int o = ((x & 15) + 1) * K + (z & 15) + 1; if (cc.eau[o] >= 0 || cc.fente[o] > 0 && q.hm > 4) return RIEN; if (cc.bulles != null) { boolean ok = q.biome < vol.i("dedans", 1); for (double[] e : cc.bulles) { double d = Math.hypot(x - e[0], z - e[2]); if (q.biome >= vol.i("dedans", 1)) { if (d + a.rayon * .75 < e[3] * .95 && s + a.dy + a.oy < e[1] + Math.sqrt(Math.max(0, e[3] * e[3] - (d + a.rayon * .5) * (d + a.rayon * .5))) - 1) ok = true; } else if (d < e[3] + a.rayon) ok = false; } if (!ok) return RIEN; } }
            y = s + 1; if (q.plafond) y = s;
        }
        for (Groupe o : lieux) if (o != q && !(q.terrasse && o.k >= q.k) && heurte(o, x, z, q.grand || q.terrasse ? a.rayon : 1, 1)) return RIEN;
        if (!q.terrasse) for (Groupe o : groupes) { if (o == q) break; if (!o.grand || o.plafond != q.plafond || o.etage != q.etage) continue; if (heurte(o, x, z, q.grand ? a.rayon : (int) (a.dy * .07 + 1.5), q.grand ? Math.min(q.serre, o.serre) : 0)) return RIEN; }
        return new Pose(q, v, x, y + q.dy, z, t, m, a.rayon, c);
    }
    /** La plus imposante des grandes formes autour d'un point : {x, sommet, z, hauteur}, ou null. C'est vers elle qu'on se tourne en arrivant. */
    public int[] geant(int x, int z, int portee) {
        int[] r = null; double best = 0; for (Groupe q : groupes) { if (q.hm < 55 || q.plafond || q.interieur || q.eau) continue; for (int i = (int) Math.floor((x - portee) / q.cote); i <= Math.floor((x + portee) / q.cote); i++) for (int k = (int) Math.floor((z - portee) / q.cote); k <= Math.floor((z + portee) / q.cote); k++) { Pose p = pose(q, i, k); if (p == null) continue; double d = Math.hypot(p.x - x, p.z - z); if (d > portee || d < p.r * .6 + 14) continue; Actif a = q.a[p.v]; double n = a.dy * (q.site.isEmpty() ? .7 : 1.) * (1.15 - d / (portee * 1.3)); if (n > best) { best = n; r = new int[]{p.x, p.y + a.oy + a.dy, p.z, a.dy}; } } } return r;
    }
    /** Une forme déjà retenue de ce groupe est-elle trop près ? part 0 : on ne regarde que son tronc. */
    private boolean heurte(Groupe o, int x, int z, int r, double part) {
        int D = (int) ((part > 0 ? (o.rayon + r) * part : o.hm * .07 + 1.5 + r)) + 1; for (int i = (int) Math.floor((x - D) / o.cote); i <= Math.floor((x + D) / o.cote); i++) for (int k = (int) Math.floor((z - D) / o.cote); k <= Math.floor((z + D) / o.cote); k++) { Pose p = pose(o, i, k); if (p == null) continue; double d = Math.hypot(p.x - x, p.z - z); if (d < (part > 0 ? (p.r + r) * part : o.a[p.v].dy * .07 + 1.5 + r)) return true; } return false;
    }
    private List<Pose> autour(List<Groupe> l, int x, int z, int marge, boolean lieu) {
        List<Pose> r = new ArrayList<>(); for (Groupe q : l) { int D = q.rayon + 8 + marge; for (int i = (int) Math.floor((x - D) / q.cote); i <= Math.floor((x + D) / q.cote); i++) for (int k = (int) Math.floor((z - D) / q.cote); k <= Math.floor((z + D) / q.cote); k++) { Pose p = pose(q, i, k); if (p != null && Math.abs(p.x - x) <= p.r + 8 + marge && Math.abs(p.z - z) <= p.r + 8 + marge) r.add(p); } } return r;
    }
    private int plafond(int x, int z) { Carreau c = carreau(x >> 4, z >> 4); int o = ((x & 15) + 1) * K + (z & 15) + 1; int y = c.h[o] + 6; for (int i = 0; i < 6; i++) if (c.plein(o, c.h[o] + 1 + i)) return -1; while (y < H - 2 && !c.plein(o, y)) y++; return y >= H - 2 ? -1 : y; }

    /** Sol ou plafond d'une salle, dans une planète creuse : on part d'une hauteur tirée au sort. */
    private int creux(int x, int z, double u, boolean haut, int hm) { Carreau c = carreau(x >> 4, z >> 4); int o = ((x & 15) + 1) * K + (z & 15) + 1, y = 10 + (int) (u * (c.h[o] - 26)); while (y < c.h[o] - 10 && c.plein(o, y)) y++; if (c.plein(o, y)) return -1; int a = y, b = y; while (a > 2 && !c.plein(o, a)) a--; while (b < H - 2 && !c.plein(o, b)) b++; if (b - a < Math.min(hm + 2, 14) || b > c.h[o]) return -1; return haut ? b : a; }

    /* ==================================================== un tronçon */
    /** Remplit out (indices de palette, rangés y·256 + z·16 + x) ; renvoie la plus haute couche écrite. */
    public int tranche(int cx, int cz, short[] out) {
        Arrays.fill(out, (short) 0); Carreau c = carreau(cx, cz); int X = cx * 16, Z = cz * 16, top = Math.max(c.ymax, mer); boolean v3 = !forme.isEmpty() && !forme.equals("bulles");
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int o = (x + 1) * K + z + 1, col = z * 16 + x, wx = X + x, wz = Z + z; int hv = Math.min(Math.min(c.h[o - 1], c.h[o + 1]), Math.min(c.h[o - K], c.h[o + K])), bas = v3 ? 1 : Math.max(1, Math.min(c.h[o], hv) - 10), prof = 0; Biome bg = biomes.get(c.bio[o]); double lim = -1;
            for (int y = 1; y < bas; y++) out[y << 8 | col] = (short) bg.coeur;
            out[col] = (short) socle; int yt = Math.min(H - 2, v3 ? c.ymax : Math.max(c.h[o] + 10, bas));
            for (int y = yt; y >= bas; y--) {
                if (!c.plein(o, y)) { prof = 0; if (y <= mer || c.eau[o] >= 0 && y <= c.eau[o]) out[y << 8 | col] = (short) fluide; continue; }
                prof++; boolean ile = c.bioHaut != null && y > c.h[o] + 1 && (forme.equals("cathedrale") ? c.haut[o] >= 0 && y > c.haut[o] - 6 : forme.equals("etages") || c.haut[o] >= 0); Biome b = ile ? biomes.get(c.bioHaut[o]) : bg; boolean nu = !c.plein(o, y + 1) || !c.plein(o, y - 1) || !c.plein(o - 1, y) || !c.plein(o + 1, y) || !c.plein(o - K, y) || !c.plein(o + K, y);
                if (lim < 0) lim = b.pente * (1 + .6 * fbm(wx, wz, 11, 2, g + 9) + .10 * (blanc(wx, 0, wz, g + 10) - .5)); int e;
                double p = ile && !forme.equals("iles") ? .5 : c.pn[o];
                if (prof == 1 && (p < lim || v3 && y < c.haut[o] - 3 && !ile)) {
                    if (b.croute > 0 && p < 1 && c.plein(o - 1, y - 2) && c.plein(o + 1, y - 2) && c.plein(o - K, y - 2) && c.plein(o + K, y - 2) && fbm(wx, wz, 34, 2, g + 12) < .16) { out[y << 8 | col] = (short) b.croute; for (int i = 1; i <= b.croutEp; i++) { boolean clos = c.plein(o - 1, y - i) && c.plein(o + 1, y - i) && c.plein(o - K, y - i) && c.plein(o + K, y - i); out[y - i << 8 | col] = (short) (clos ? b.crouteB : b.coeur); } y -= b.croutEp; prof += b.croutEp; continue; }
                    if (c.fente[o] > 45) e = b.fenteB;
                    else if (y < mer && b.fond.length > 0 || c.eau[o] >= 0 && y < c.eau[o] && b.fond.length > 0) e = tache(b.fond, wx, 0, wz, b.tacheD, g + 300 + b.n * 20);
                    else if (mer > 0 && b.rive.length > 0 && y <= mer + 1 + 1.5 * fbm(wx, wz, 14, 2, g + 13)) e = tache(b.rive, wx, 0, wz, b.tacheD, g + 301 + b.n * 20);
                    else if (c.sen[o] > 58 && !ile && b.sente.length > 0) e = tache(b.sente, wx, 0, wz, 4, g + 304 + b.n * 20);
                    else if (b.cime.length > 0 && y > b.cimeY + 11 * fbm(wx, wz, 46, 2, g + 18)) e = tache(b.cime, wx, 0, wz, b.tacheD, g + 305 + b.n * 20);
                    else { e = tache(b.dessus, wx, 0, wz, b.tacheD, g + 302 + b.n * 20); for (int i = 0; i < b.grD.length; i++) if (blanc(wx, y, wz, g + 80 + i) < b.prD[i]) e = b.grD[i]; }
                    if (b.couche > 0) { for (int i = 1; i < b.coucheEp && c.plein(o, y - i); i++) out[y - i << 8 | col] = (short) b.couche; out[y << 8 | col] = (short) e; y -= b.coucheEp - 1; prof += b.coucheEp - 1; continue; }
                } else if (nu || prof <= 1) {
                    if (c.fente[o] > 30 && prof < 3 && c.fente[o] > 45) e = b.fenteB;
                    else if (b.plafond.length > 0 && !c.plein(o, y - 1)) e = tache(b.plafond, wx, 0, wz, b.tacheD, g + 303 + b.n * 20);
                    else if (b.strates.length > 0 && blanc(wx, y, wz, g + 14) < b.strPart + .5 * fbm(wx, y * .4, wz, 16, 2, g + 15)) e = b.strates[(y + (int) Math.round(b.strOnd * fbm(wx, wz, b.strEch, 3, g + 16)) + 256) & 511];
                    else e = tache(b.falaise, wx, y / b.etire, wz, b.tache, g + 100 + b.n * 20);
                    for (int i = 0; i < b.grF.length; i++) if (blanc(wx, y, wz, g + 60 + i) < b.prF[i]) e = b.grF[i];
                } else e = prof <= b.epSous && b.sous.length > 0 && p < lim ? b.sous[(int) (blanc(wx, y, wz, g + 17) * b.sous.length)] : b.coeur;
                out[y << 8 | col] = (short) e;
            }
            for (int y = yt + 1; y <= mer; y++) out[y << 8 | col] = (short) fluide;
        }
        filons(c, X, Z, out); if (c.bulles != null) coques(c, X, Z, out);
        int[] hautMax = {top}; List<Pose> l = autour(lieux, X + 8, Z + 8, 0, true); l.addAll(autour(groupes, X + 8, Z + 8, 0, false));
        for (Pose p : l) { boolean eau = p.gr.eau; Actif a = p.gr.a[p.v]; a.poser(p.x, p.y, p.z, p.t, p.m, p.gr.pal[p.v][p.t + (p.m ? 4 : 0) + 8 * p.c], X, Z, (x, y, z, e) -> { if (y < 2 || y >= H) return; int i = y << 8 | (z & 15) << 4 | x & 15; if (auSol(e)) { i = pied(out, i, eau); if (i < 0) return; } if (out[i] == 0 || eau && out[i] == fluide) { out[i] = (short) e; if (y > hautMax[0]) hautMax[0] = y; } }); }
        for (Pose p : l) if (p.gr.grand && !p.gr.plafond && !p.gr.flotte && !p.gr.interieur) p.gr.a[p.v].pieds(p.x, p.y, p.z, p.t, p.m, p.gr.pal[p.v][p.t + (p.m ? 4 : 0) + 8 * p.c], X, Z, (x, y, z, e) -> {   // les pieds d'un géant descendent jusqu'au sol, même dans une pente ; jamais dans le vide
            int i = (z & 15) << 4 | x & 15, bas = y - 1; if (auSol(e) || frele(e) && !etats.get(e).contains(":liane_")) return; while (bas > 2 && bas > y - 56 && (out[bas << 8 | i] == 0 || out[bas << 8 | i] == fluide)) bas--; if (bas <= 2 || bas <= y - 56) return; for (int v = y - 1; v > bas; v--) out[v << 8 | i] = (short) e; });
        top = Math.min(H - 1, hautMax[0]); semis(c, X, Z, out); decor(c, X, Z, out, top); return top;
    }

    private final Map<Integer, Boolean> pieds = new ConcurrentHashMap<>();
    /** Herbe, fleur, galet : ce qui repose sur le sol et doit le suivre quand la forme est posée dans une pente. */
    private boolean auSol(int e) { return pieds.computeIfAbsent(e, q -> { String s = etats.get(q); if (!s.startsWith("rebirth:")) return false; s = s.substring(8); for (String k : AU_SOL) if (s.startsWith(k)) return true; return false; }); }
    private static final String[] AU_SOL = {"herbe_", "fougerette_", "haute_", "galets_", "litiere_", "fleurettes_", "bolets_", "etoiles_", "rocaille_"};
    /** La case libre la plus proche au-dessus d'un appui, dans la même colonne ; −1 s'il n'y en a pas. */
    private int pied(short[] o, int i, boolean eau) {
        for (int k = 0; k < 9; k++) { int d = k == 0 ? 0 : (k & 1) == 1 ? -(k + 1) / 2 : k / 2, j = i + (d << 8); if (j < 512 || j >= H << 8) continue; int v = o[j], b = o[j - 256]; if ((v == 0 || eau && v == fluide) && b != 0 && b != fluide && !auSol(b) && !frele(b)) return j; } return -1;
    }
    private final Map<Integer, Boolean> freles = new ConcurrentHashMap<>();
    private boolean frele(int e) { return freles.computeIfAbsent(e, q -> { String s = etats.get(q); for (String k : new String[]{"ramille_", "branche_", "houppe_", "bulbe_", "penne_", "filament_", "liane_", "lampion_", "corolle_", "chapeau_", "pane", "[facing"}) if (s.contains(k)) return true; return false; }); }

    /** La plus forte de plusieurs nappes de bruit : de grandes taches franches, jamais un mélange bloc par bloc. */
    private int tache(int[] b, double x, double y, double z, double ech, int G) {
        if (b.length == 1) return b[0]; ech *= 1.35; double m = -9; int r = b[0]; for (int i = 0; i < b.length; i++) { double v = (y == 0 ? .8 * fbm(x, z, ech, 2, G + 11 * i) : fbm(x, y, z, ech, 2, G + 11 * i)) + .035 * (blanc((int) x, (int) (y * 7), (int) z, G + i) - .5); if (v > m) { m = v; r = b[i]; } } return r;
    }

    private void filons(Carreau c, int X, int Z, short[] out) {
        for (Biome b : biomes) for (int n = 0; n < b.filons.size(); n++) {
            Filon f = b.filons.get(n); int G = g + 9000 + b.n * 50 + n * 7, R = (int) Math.ceil(f.r * 1.5) + 1;
            for (int i = Math.floorDiv(X - R, f.e); i <= Math.floorDiv(X + 15 + R, f.e); i++) for (int k = Math.floorDiv(Z - R, f.e); k <= Math.floorDiv(Z + 15 + R, f.e); k++) for (int j = f.y0 / f.e; j <= Math.min(f.y1, c.ymax + 8) / f.e; j++) {
                if (blanc(i, j, k, G) > f.p) continue; double qx = (i + blanc(i, j + 99, k, G)) * f.e, qy = (j + blanc(i, j + 199, k, G)) * f.e, qz = (k + blanc(i, j + 299, k, G)) * f.e, r = f.r * (.6 + .8 * blanc(i, j + 399, k, G)); if (qy < f.y0 || qy > f.y1 || biomes.size() > 1 && poids(qx, qz, T.get().w) != b.n) continue;
                for (int x = Math.max(X, (int) (qx - r - 1)); x <= Math.min(X + 15, (int) (qx + r + 1)); x++) for (int z = Math.max(Z, (int) (qz - r - 1)); z <= Math.min(Z + 15, (int) (qz + r + 1)); z++) for (int y = Math.max(2, (int) (qy - r - 1)); y <= Math.min(H - 2, (int) (qy + r + 1)); y++) {
                    double d = Math.sqrt((x - qx) * (x - qx) + 1.4 * (y - qy) * (y - qy) + (z - qz) * (z - qz)) + 1.1 * (blanc(x, y, z, G + 1) - .5) * Math.min(2, r * .7); if (d > r) continue; int q = y << 8 | (z & 15) << 4 | x & 15; if (out[q] != 0 && out[q] != fluide && out[q] != b.croute && out[q] != b.crouteB && c.plein(((x & 15) + 1) * K + (z & 15) + 1, y)) out[q] = (short) f.b;
                }
            }
        }
    }
    private void coques(Carreau c, int X, int Z, short[] out) {
        for (double[] q : c.bulles) {
            double R = q[3], M = R * GONFLE + 1;
            for (int x = Math.max(X, (int) (q[0] - M)); x <= Math.min(X + 15, (int) (q[0] + M)); x++) for (int z = Math.max(Z, (int) (q[2] - M)); z <= Math.min(Z + 15, (int) (q[2] + M)); z++) for (int y = Math.max(2, (int) (q[1] - M)); y <= Math.min(H - 2, (int) (q[1] + M)); y++) {
                int i = y << 8 | (z & 15) << 4 | x & 15; if (out[i] != 0) continue; double u = x + .5, v = y + .5, w = z + .5, d = loin(q, u, v, w); if (d > R || d < R - 2.4) continue;
                if (loin(q, u + 1, v, w) <= R && loin(q, u - 1, v, w) <= R && loin(q, u, v + 1, w) <= R && loin(q, u, v - 1, w) <= R && loin(q, u, v, w + 1) <= R && loin(q, u, v, w - 1) <= R) continue;   // une seule épaisseur, sans trou
                double t = .5 + .5 * Math.sin(4.2 * (y - q[1]) / R + 2.4 * fbm(x, y, z, R * .8, 2, g + 350) + q[4]); out[i] = (short) coque[(int) (t * .999 * coque.length)];
            }
        }
    }

    private boolean air(short[] o, int x, int y, int z) { return y < H && o[y << 8 | z << 4 | x] == 0; }
    private void semis(Carreau c, int X, int Z, short[] out) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int o = (x + 1) * K + z + 1; for (int et = 0; et < 2; et++) {
                int y = et == 0 ? forme.equals("iles") ? c.haut[o] : c.h[o] : c.haut[o]; if (et == 1 && (forme.equals("iles") || c.haut[o] == c.h[o]) || y < 2 || y > H - 8) continue; while (c.plein(o, y + 1) && y < H - 8) y++; while (y > 2 && !c.plein(o, y)) y--;
                int bi = c.bioHaut != null && (et == 1 || forme.equals("iles")) ? c.bioHaut[o] : c.bio[o], s = out[y << 8 | z << 4 | x], wx = X + x, wz = Z + z; Biome b = biomes.get(bi); boolean eau = out[y + 1 << 8 | z << 4 | x] == fluide; if (!eau && !air(out, x, y + 1, z)) continue; if (!eau && out[y << 8 | z << 4 | x] == fluide) continue;
                if (b.cime.length > 0 && !eau) { boolean nu = false; for (int k : b.cime) if (k == s) nu = true; if (nu) continue; }   // rien ne pousse sur les cimes
                for (int n = 0; n < b.semis.size(); n++) {
                    Semis q = b.semis.get(n); if (q.eau != eau || q.etage >= 0 && q.etage != et) continue; if (q.sols.length > 0) { boolean ok = false; for (int k : q.sols) if (k == s) ok = true; if (!ok) continue; }
                    double d = fbm(wx, wz, q.ech, 2, g + 420 + n + 40 * b.n); if (d < q.seuil || blanc(wx, n, wz, g + 400) > q.part * borne(1 + 2.2 * d, 0, 3) * (et == 0 && c.sen[o] > 50 ? .12 : 1)) continue; boolean ok = true; for (int k = 0; k < q.pile.length; k++) { int v = out[y + 1 + k << 8 | z << 4 | x]; if (v != 0 && !(eau && v == fluide)) ok = false; } if (!ok) continue;
                    for (int k = 0; k < q.pile.length; k++) out[y + 1 + k << 8 | z << 4 | x] = (short) q.pile[k]; break;
                }
            }
        }
    }

    /** Ce qui pend, ce qui tombe, ce qui pousse sur les parois : on lit le tronçon fini. */
    private void decor(Carreau c, int X, int Z, short[] out, int top) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int o = (x + 1) * K + z + 1, wx = X + x, wz = Z + z, col = z << 4 | x; Biome b = biomes.get(c.bio[o]);
            boolean ile = forme.equals("etages") && c.haut[o] > c.h[o] + 8; int seuil = ile ? Math.min((c.h[o] + c.haut[o]) / 2, c.haut[o] - 6) : 0;   // sous une île, les lianes de l'île ; plus bas, celles du sol
            for (int et = 0; et < (ile ? 2 : 1); et++) { Biome bl = et == 1 ? biomes.get(c.bioHaut[o]) : b; int y1 = ile && et == 0 ? seuil : top, y0 = et == 1 ? seuil : Math.max(c.h[o] + 4, 6);
            for (int n = 0; n < bl.lianes.size(); n++) { Liane l = bl.lianes.get(n); if (blanc(wx, 50 + n + 20 * et, wz, g + 430) > l.n / 1e4 * 3) continue; for (int y = y1; y > y0; y--) { int e = out[y << 8 | col]; if (e == 0 || e == fluide || out[y - 1 << 8 | col] != 0 || out[y - 2 << 8 | col] != 0 || !porteur(e, l)) continue; int L = 1 + (int) (l.l * Math.pow(blanc(wx, y, wz, g + 431), 1.4)), k = 1; while (k <= L && y - k > 2 && out[y - k << 8 | col] == 0) k++; k--; if (k > 1 && out[y - k - 1 << 8 | col] != 0) k--; for (int i = 1; i <= k; i++) out[y - i << 8 | col] = (short) (i == k ? l.bout : i == 1 ? l.tete : l.mid); y -= k; if (blanc(wx, y, wz, g + 432) < .5) break; } } }
            if (forme.equals("etages") && vol.d("cascades", 0) > 0) cascade(c, x, z, wx, wz, o, out);
            if (b.chN > 0 && b.chute.length > 0 && x > 0 && z > 0 && x < 15 && z < 15) chute(c, b, x, z, wx, wz, o, out);
            if (b.cristaux.isEmpty() || c.sen[o] > 55 && !forme.equals("creux")) continue; int y0 = Math.max(3, forme.isEmpty() || forme.equals("bulles") ? Math.min(c.ymin, c.h[o]) - 8 : 3), y1 = Math.min(H - 4, c.ymax + 2);
            for (int y = y0; y <= y1; y++) {
                int e = out[y << 8 | col]; if (e != 0 && e != fluide || c.plein(o, y)) continue; boolean s = c.plein(o, y - 1), h = c.plein(o, y + 1), w = c.plein(o - 1, y) || c.plein(o + 1, y) || c.plein(o - K, y) || c.plein(o + K, y); if (!s && !h && !w) continue;
                for (int n = 0; n < b.cristaux.size(); n++) {
                    Cristal q = b.cristaux.get(n); if ((e == fluide) != q.eau) continue; double r = blanc(wx, y, wz, g + 440 + n); if (r > q.part * 4) continue; double d = fbm(wx, y, wz, q.ech, 2, g + 450 + n + 30 * b.n); if (d < q.seuil || r > q.part * (1 + 3 * lisse((d - q.seuil) * 4))) continue;
                    int f = -1, k0 = (int) (blanc(wx, y + 7, wz, g + 441) * 4); if (s && q.sol) f = 0; else if (h && q.haut) f = 1; else if (q.mur) for (int k = 0; k < 4 && f < 0; k++) { int v = 2 + (k0 + k) % 4; int[] D = DIR[v]; if (c.plein(o - D[0] * K - D[2], y)) f = v; } if (f < 0) continue;
                    out[y << 8 | col] = (short) q.b[(int) (blanc(wx, y + 9, wz, g + 442) * q.b.length) % q.b.length][f]; break;
                }
            }
        }
    }
    private final Map<Integer, Boolean> durs = new ConcurrentHashMap<>();
    /** Une liane tient sous la pierre, le bois ou les feuilles, pas sous une plante, une vitre fine ou une autre liane. */
    private boolean porteur(int e, Liane l) { return e != l.mid && e != l.bout && durs.computeIfAbsent(e, q -> { String s = etats.get(q); int a = s.indexOf(':'), b = s.indexOf('['); s = s.substring(a + 1, b < 0 ? s.length() : b); for (String k : new String[]{"pane", "fence", "chain", "vine", "roots", "sprouts", "grass", "fern", "bush", "coral_fan", "candle", "carpet", "lichen", "cluster", "bud", "fungus", "liane", "cristal", "bars", "rod", "slab", "stairs", "wall", "lantern", "torch", "pointed", "petals", "skull", "sapling", "chute", "voile"}) if (s.contains(k)) return false; return !etats.get(q).equals("minecraft:water") && !etats.get(q).equals("minecraft:lava"); }); }

    /** Cascade d'île : elle part du bord d'un plateau suspendu et tombe jusqu'au sol, ou se perd en bruine. */
    private void cascade(Carreau c, int x, int z, int wx, int wz, int o, short[] out) {
        if (c.haut[o] > c.h[o] + 4) return; int cx = Math.floorDiv(wx, 34), cz = Math.floorDiv(wz, 34); if (blanc(cx, 61, cz, g + 462) > vol.d("cascades", .3)) return;
        for (int d = 2; d < 6; d++) { int q = o + DIR[d][0] * K + DIR[d][2]; int up = c.haut[q]; if (up < c.h[q] + 14 || fbm(wx, wz, 11, 2, g + 463) < .10) continue; Biome b = biomes.get(c.bioHaut[q]); if (b.chute.length == 0) return;
            int bas = Math.max(c.h[o], up - 96); for (int y = up; y > bas; y--) { int i = y << 8 | z << 4 | x; if (out[i] != 0) return; out[i] = (short) (y == bas + 1 ? b.chute[b.chute.length - 1] : b.chute[0]); } return; }
    }
    /** Chute depuis un rebord : eau, lumière ou sable, jusqu'au sol. */
    private void chute(Carreau c, Biome b, int x, int z, int wx, int wz, int o, short[] out) {
        int cx = Math.floorDiv(wx, 24), cz = Math.floorDiv(wz, 24); if (blanc(cx, 60, cz, g + 460) > b.chN * .0576) return; int h = c.h[o]; for (int d = 2; d < 6; d++) { int q = o + DIR[d][0] * K + DIR[d][2]; int up = c.h[q]; if (up - h < b.chMin || c.pn[o] < 1.2) continue; double n = fbm(wx, wz, 5, 2, g + 461); if (n < .12) return; for (int y = up; y > h; y--) { int i = y << 8 | z << 4 | x; if (out[i] != 0) return; out[i] = (short) (y == h + 1 ? b.chute[b.chute.length - 1] : b.chute[0]); } return; }
    }
}
