"""La route du Meridian III : vingt-quatre systèmes et les couloirs sans Rethium qui les relient.
Alpha du Centaure est tout près du Soleil, mais une mer de Rethium ferme le passage : il faut en faire le tour, en neuf sauts.
Trois voies se croisent ; celle du milieu passe par l'exotite (le carburant), celles des bords par l'eau, les vivres, les métaux.
Les distances de la carte sont des distances de saut, le long des couloirs ; la distance réelle au Soleil reste dans la fiche."""
import bisect, math, random
ETAPES = [["sol"], ["gliese_581", "luyten", "ross_128"], ["wolf_1061", "teegarden", "gliese_667"], ["gj_1214", "tau_ceti", "hd_188753"], ["k2_18", "lhs_1140", "kepler_62"],
          ["gliese_1061", "trappist_1", "kepler_186"], ["cancri_55", "kepler_1649", "kepler_22"], ["wasp_12", "kepler_442"], ["kepler_452", "toi_700"], ["alpha_centauri"]]
SAUTS = {"maxLy": 32, "fuelPerLy": 0.12, "baseSeconds": 300, "secondsPerLy": 40, "maxSeconds": 3600}
ARRIVEE = "alpha_centauri"
A, B, DEBUT, FIN, GRAINE = 47., 25., 207, 171, 1792
DECAL = {1: [0], 2: [-6.5, 7.5], 3: [-9.5, .3, 9.5]}

def couloirs():
    """De chaque système, au moins deux départs possibles ; les couloirs ne se croisent pas."""
    e = ETAPES; r = [("sol", q) for q in e[1]]; pas = {"A": ((0, 0), (0, 1), (1, 1), (1, 2), (2, 2)), "B": ((0, 0), (1, 0), (1, 1), (2, 1), (2, 2))}
    for i, k in zip(range(1, 6), "ABABA"): r += [(e[i][a], e[i + 1][b]) for a, b in pas[k]]
    r += [(e[6][a], e[7][b]) for a, b in ((0, 0), (1, 0), (1, 1), (2, 1))] + [(e[7][a], e[8][b]) for a, b in ((0, 0), (0, 1), (1, 1))] + [(q, ARRIVEE) for q in e[8]]
    # changer de voie sans avancer
    return r + [("ross_128", "luyten"), ("wolf_1061", "teegarden"), ("hd_188753", "tau_ceti"), ("k2_18", "lhs_1140"), ("kepler_186", "trappist_1"), ("kepler_442", "wasp_12")]

def places(graine=GRAINE):
    n = 7200; p = [(A * math.cos(2 * math.pi * i / n), B * math.sin(2 * math.pi * i / n)) for i in range(n + 1)]; s = [0]
    for i in range(n): s.append(s[-1] + math.dist(p[i], p[i + 1]))
    def point(d, o):
        i = min(n - 1, bisect.bisect_left(s, d % s[-1])); t = 2 * math.pi * i / n; u, v = math.cos(t) / A, math.sin(t) / B; k = math.hypot(u, v); return p[i][0] + u / k * o, p[i][1] + v / k * o
    d0, d1 = s[int(n * DEBUT / 360)], s[int(n * FIN / 360)] + s[-1]; r = random.Random(graine); out = {}
    for i, l in enumerate(ETAPES):
        for j, q in enumerate(l):
            bord = i in (0, len(ETAPES) - 1); x, y = point(d0 + (d1 - d0) * i / (len(ETAPES) - 1) + (0 if bord else r.uniform(-3.4, 3.4)), DECAL[len(l)][j] + (0 if bord else r.uniform(-1.6, 1.6))); out[q] = (round(x, 1), round(y, 1))
    return out

if __name__ == "__main__":
    def croise(a, b, c, d):
        o = lambda p, q, r: (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0]); return o(a, b, c) * o(a, b, d) < 0 and o(c, d, a) * o(c, d, b) < 0
    E = couloirs(); best = None
    for g in range(6000):
        P = places(g); L = [math.dist(P[a], P[b]) for a, b in E]; K = list(P)
        m = min(math.dist(P[a], P[b]) for i, a in enumerate(K) for b in K[i + 1:]); x = sum(croise(P[a], P[b], P[c], P[d]) for i, (a, b) in enumerate(E) for c, d in E[i + 1:] if len({a, b, c, d}) == 4)
        note = max(0, max(L) - 28) * 2 + max(0, 9 - m) * 3 + x * 1.2 + max(0, 11 - min(L))
        if best is None or note < best[0]: best = (note, g, m, max(L), min(L), x)
    print(best)
