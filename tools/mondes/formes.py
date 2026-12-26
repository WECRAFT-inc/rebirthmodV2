"""Familles de formes propres au mod, en plus des quarante-huit de Build-skill. Une famille : (build, hauteur, thème, hasard, graine).
Celles qui finissent par « _bas » pendent d'un plafond : elles descendent sous leur point de pose."""
import numpy as np
from buildkit.assets import (famille, _dir, _racines, _branche, _ramifier, _ecorce, _feuillage, _peindre_roche, _prisme, _bloc_taille, _champignon, _chapeau, _fronde, _PROFILS, fils, TAU)
from buildkit.bruit import blanc, fbm
from buildkit.toile import Toile
haut_ = np.array([0, 1., 0])
def base_(n):
    """Repère quelconque autour d'une direction."""
    n = np.asarray(n, float) / np.linalg.norm(n); u = np.cross(n, (.31, .2, .93)); u /= np.linalg.norm(u); return n, u, np.cross(n, u)
def mare(T, r, h, rng, k=2.): T.masses((0, -h * .4, 0), (r, h, r)); T.deformer(1.4, 5, int(rng.integers(999)))
def nuance(c, a=.45, t=.5, n=.18, e=5, b=.25): return a + t * (c.t - .5) + n * c.ny + b * c.bruit(e, 2)
def gam(th, *k):
    for q in k:
        if q in th: return th[q]
    return th["roche"]

# ---------------------------------------------------------------- vivant
@famille(.62, 5, 8)
def crosse(b, H, th, rng, g, n=3, tours=1.45):
    """Crosses de fougère géantes : des tiges qui s'enroulent sur elles-mêmes, folioles dehors, lumière au cœur de la spirale."""
    T, F, C = Toile(b), Toile(b), Toile(b); a0 = rng.uniform(0, TAU)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.38, .74)); u = _dir(a0 + 2.4 * i); o = _dir(a0 + 2.4 * i + 2.) * H * .06 * (i > 0); r = max(h * .036, .9); R = h * rng.uniform(.19, .25); c = o + u * R * .95 + (0, h - R, 0); s = np.linspace(0, 1, 26); ph = np.pi - s * tours * TAU; ra = R * (1 - s) ** .8 + R * .10
        sp = c + np.outer(np.cos(ph) * ra, u) + np.outer(np.sin(ph) * ra, haut_); pts = np.vstack([[o - (0, 3, 0), o - u * R * .25 + (0, h * .32, 0)], sp]); q = T.trait(pts, [r * 1.7, r * 1.1, r, r * .9, r * .7, r * .5, .55], t=(0, 1), n=60, k=.4)
        w = np.cross(u, haut_)
        for k in range(10, 52, 2):
            e = q[k] - c; e /= np.linalg.norm(e) + 1e-6; l = h * .075 * (1 - k / 64) + .8
            for z in (-1, 1): F.trait([q[k], q[k] + e * l * .7 + w * z * l, q[k] + e * l * 1.1 + w * z * l * 1.5 - (0, l * .3, 0)], [.7, .6, .5], t=(.3, 1), n=4)
        C.masses(sp[-1], max(r * .9, 1.05))
    T.peindre(th["tige"] if "tige" in th else th["feuille"], lambda c: .12 + .6 * c.t + .2 * c.ny + .2 * c.bruit(4), graine=g); F.peindre(th["feuille"], lambda c: .3 + .6 * c.t + .15 * c.ny, mode="vide", graine=g); C.peindre([th["lueur"]], graine=g)

@famille(.52, 5, 8)
def arbre_meduse(b, H, th, rng, g, cloches=3):
    """Arbre-méduse : une tige nue, une cloche translucide éclairée du dedans, des filaments qui pendent."""
    for i in range(cloches):
        T, V, N = Toile(b), Toile(b), Toile(b); h = H * (1 if i == 0 else rng.uniform(.4, .72)); d = _dir(2.4 * i + g) * H * rng.uniform(.16, .26) * (i > 0); r = max(h * .028, .8); R = h * rng.uniform(.19, .24) + 1; hc = R * 1.05; y1 = h - hc * .8
        s = T.trait([d * .25 - (0, 4, 0), d * .7 + (0, h * .3, 0), d * .9 + (0, h * .62, 0), d + (0, y1 + hc * .3, 0)], [r * 1.9, r * 1.1, r * .8, r], t=(0, 1), k=.6)
        c = np.array([d[0], y1, d[2]]); _chapeau(V, c, R, hc, _PROFILS["bulbe"], (rng.uniform(-.1, .1), rng.uniform(-.1, .1)), rng, .55, .06); N.masses(c + (0, hc * .28, 0), (R * .42, hc * .26, R * .42)); N.masses([c + _dir(k * 1.25) * R * .34 + (0, hc * .18, 0) for k in range(5)], R * .15 + .4)
        V.peindre(th["verre"], lambda k: .05 + .85 * k.t + .15 * k.bruit(4), grain=.5, graine=g); N.peindre(th["coeur"], lambda k: .5 + .5 * k.bruit(3), mode="remplacer", graine=g); T.peindre(th["pied"], lambda k: .2 + .6 * k.t + .25 * k.bruit(4, 1, 4.), mode="vide", graine=g)
        n = int(6 + R * 1.6)
        for k in range(n):
            e = _dir(TAU * k / n + rng.uniform(-.2, .2)); p = np.round(c + e * R * rng.uniform(.62, .96)).astype(int); y = p[1]
            while y > 2 and b.lire(p[0], y, p[2]) != "air": y -= 1
            l = int(h * rng.uniform(.14, .42)); f = th["fil"][k % len(th["fil"])]
            for q in range(l):
                if y - q < 2 or b.lire(p[0], y - q, p[2]) != "air": break
                b.poser(p[0], y - q, p[2], f if q < l - 1 else (th.get("bout") or th["lueur"]) if k % 2 == 0 else f)

@famille(.5, 4, 8, tenue="libre")
def dentelle(b, H, th, rng, g):
    """Champignon à voilette : sous un petit chapeau, une jupe de dentelle ajourée qui tombe jusqu'au sol."""
    T, C, J = Toile(b), Toile(b), Toile(b); r = max(H * .055, 1.1); d = _dir(rng.uniform(0, TAU)) * H * .05; R = H * .15 + 1; T.trait([(0, -3, 0), d * .4 + (0, H * .5, 0), d + (0, H * .86, 0)], [r * 1.5, r, r * 1.1], k=.5); c = d + (0, H * .82, 0)
    _chapeau(C, c, R, H * .2, _PROFILS["cloche"], (0, 0), rng, .5, .05); x, y, z = J.xyz(); a, q = np.arctan2(z - d[2], x - d[0]), np.hypot(x - d[0], z - d[2]); t = np.clip((c[1] - y) / (H * .72), 0, 1); ray = R * .85 + H * .24 * t ** 1.25 * (1 + .10 * np.sin(a * 5 + g)); n = max(9, int(H * .55)); trou = np.sin(a * n / 2 + t * 8) * np.sin(a * n / 2 - t * 8 + 1.) < -.10 + .06 * t
    J.D[:] = np.where((y < c[1] + 1) & (y > H * .10 + 1.5 * np.sin(a * 7)) & ~trou, np.abs(q - ray) - .75, 9); J.T[:] = t
    T.peindre(th["pied"], lambda k: .3 + .5 * k.t + .25 * k.bruit(4), graine=g); C.peindre(th["chapeau"], lambda k: .3 + .4 * k.ny + .3 * k.bruit(4), graine=g); J.peindre(gam(th, "voile", "lamelle"), lambda k: .1 + .85 * k.t + .15 * k.bruit(4), mode="vide", graine=g, lueurs=[(th["lueur"], .02, lambda k: k.t > .8)])

@famille(.58, 5, 8)
def nepenthes(b, H, th, rng, g, n=4):
    """Urnes carnivores suspendues à une hampe : ventre tacheté, péristome strié, couvercle levé, suc lumineux au fond."""
    T, F = Toile(b), Toile(b); r = max(H * .035, .9); a0 = rng.uniform(0, TAU); axe = T.trait([(0, -4, 0), _dir(a0) * H * .06 + (0, H * .35, 0), -_dir(a0) * H * .05 + (0, H * .7, 0), _dir(a0) * H * .06 + (0, H * .96, 0)], [r * 1.8, r * 1.2, r, .6], t=(0, .7), k=.8); _racines(T, r, 5, rng, 3.); U = []
    for i in range(n):
        p = axe[int((.42 + .56 * i / max(n - 1, 1)) * (len(axe) - 1))]; u = _dir(a0 + 2.4 * i); l = H * rng.uniform(.17, .28); h = H * rng.uniform(.20, .30) * (1 - .12 * i); e = p + u * l + (0, l * .10, 0); _fronde(F, p, a0 + 2.4 * i, l * .8, l * .16, l * .10, l * .22); T.trait([p + u * l * .7, e + (0, l * .10, 0), e + u * h * .12 - (0, h * .25, 0)], [.7, .6, .7], t=(.5, .8)); U.append((e + u * h * .12 - (0, h * .25, 0), u, h))
    _ecorce(T, b, th, g, H); F.peindre(th["feuille"], lambda c: .3 + .5 * c.t + .2 * c.ny, mode="vide", graine=g)
    for c, u, h in U:
        V, I, B_ = Toile(b), Toile(b), Toile(b); s = np.linspace(0, 1, 9); R = h * np.interp(s, [0, .25, .6, .85, 1], [.10, .24, .25, .17, .23]) + .5; pts = [c - (0, h * q, 0) + u * h * .16 * np.sin(q * 2.4) for q in 1 - s]
        for p, q, ra, rb, t in zip(pts[:-1], pts[1:], R[:-1], R[1:], s): V.trait([p, q], [ra, rb], t=(t, t + .12), n=2); I.trait([p + (0, .8, 0), q + (0, 1.2, 0)], [ra - 1.1, rb - 1.1], n=2)
        V.D = np.maximum(V.D, -I.D); V.peindre(gam(th, "urne", "chapeau"), lambda k: .1 + .55 * k.t + .5 * (k.bruit(3, 4) > .12) - .1 * k.ny, grain=.6, graine=g); haut = pts[-1]; B_.trait([haut + _dir(q) * (R[-1] + .3) for q in np.linspace(0, TAU, 14)], [.75], n=26); B_.peindre(th["pointe"], graine=g); I.D[I.xyz()[1] > pts[3][1]] = 9; I.peindre([th["lueur"]], graine=g, mode="vide")
        K = Toile(b); K.masses(haut - u * R[-1] * .5 + (0, h * .20, 0), (R[-1] * 1.25, .8, R[-1] * 1.25)); K.peindre(gam(th, "urne", "chapeau"), lambda k: .75 + .2 * k.bruit(3), mode="vide", graine=g); T2 = Toile(b); T2.trait([haut - u * R[-1], haut - u * R[-1] * 1.05 + (0, h * .2, 0)], [.7]); T2.peindre(gam(th, "urne", "chapeau")[2:3], mode="vide", graine=g)

@famille(.72, 4, 8)
def dionee(b, H, th, rng, g, n=3):
    """Pièges à charnière géants : deux lobes ouverts bordés de cils, rouges dedans, au bout de pétioles rampants."""
    a0 = rng.uniform(0, TAU)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.5, .8)); u = _dir(a0 + TAU * i / n); w = np.cross(u, haut_); o = u * H * .10; c = o + u * H * .26 + (0, h * .38, 0); R = h * .34; P = Toile(b); P.trait([o * .2 - (0, 2, 0), o + u * H * .08 + (0, h * .10, 0), c - u * R * .3 - (0, 1, 0), c + u * R * .9], [max(h * .06, 1.2), h * .05 + .5, h * .04 + .5, .8], t=(0, .6), k=.5); P.peindre(th["feuille"], lambda k: .25 + .4 * k.t + .25 * k.ny, graine=g)
        for s in (-1, 1):
            L, D = Toile(b), Toile(b); m = c + u * R * .35; ouv = rng.uniform(.65, .95); nn = np.array(w * s * np.cos(ouv) + haut_ * np.sin(ouv)); nn /= np.linalg.norm(nn); nor = np.cross(nn, u); x, y, z = L.xyz(); px, py, pz = x - m[0], y - m[1], z - m[2]; e1 = px * u[0] + pz * u[2]; e2 = px * nn[0] + py * nn[1] + pz * nn[2]; e3 = px * nor[0] + py * nor[1] + pz * nor[2]; q = np.hypot(e1 / 1.25, e2 - R * .62) / (R * .80)
            f = e3 - s * R * .34 * (1 - q ** 2) * -1; L.D[:] = np.where((q < 1) & (e2 > -.5), np.abs(f) - 1.05, 9); L.T[:] = q; ded = np.sign(f) * s
            L.peindre(gam(th, "gueule", "chapeau"), lambda k: .15 + .75 * (1 - k.t) + .2 * k.bruit(3), graine=g); 
            for k in range(13):
                an = np.pi * (.04 + .92 * k / 12); p = m + u * np.cos(an) * R + nn * (R * .62 + np.sin(an) * R * .80); D.trait([p, p + (nn * .8 + u * np.cos(an) * .4 + w * -s * .15) * h * .16], [.75, .5], t=(0, 1), n=4)
            D.peindre(th["os"], lambda k: .3 + .7 * k.t, mode="vide", graine=g)

@famille(.66, 6, 8)
def mangrove(b, H, th, rng, g):
    """Arbre sur échasses : une voûte de racines arquées, un tronc court, une couronne plate."""
    T, F = Toile(b), Toile(b); r = max(H * .045, 1.1); y0 = H * .42; a0 = rng.uniform(0, TAU)
    for i in range(11): a = a0 + 2.4 * i; u = _dir(a); l = H * rng.uniform(.22, .44); T.trait([(0, y0 * rng.uniform(.75, 1.05), 0), u * l * .55 + (0, y0 * rng.uniform(.72, .92), 0), u * l * .92 + (0, y0 * .4, 0), u * l * 1.05 - (0, 4, 0)], [r * .85, r * .62, r * .55, r * .6], t=(.3, 0), k=.8)
    bouts = []; axe = T.trait([(0, y0 * .8, 0), _dir(a0) * H * .04 + (0, H * .66, 0)], [r * 1.25, r * .8], t=(.2, .5), k=1)
    for i in range(6): bouts += _ramifier(T, axe[-1], _dir(a0 + TAU * i / 6, .5), H * rng.uniform(.15, .23), r * .6, 1, rng, .3, .8)
    for c, f, l in bouts: F.houppe(c + (0, 1, 0), H * rng.uniform(.07, .10) + 1.1, .45, rng, 7)
    _ecorce(T, b, th, g, H); _feuillage(F, th, g, lueur=.008); fils(b, int(H * 1.2), H * .22, th["fil"], th.get("bout"), rng, th["feuille"], y_min=H * .3, serre=.6)

@famille(.62, 5, 8)
def arbre_panneaux(b, H, th, rng, g, n=8):
    """Arbre d'un monde où le soleil ne bouge pas : ses feuilles sont de grands panneaux noirs, tous tournés vers le même horizon."""
    T, F = Toile(b), Toile(b); r = max(H * .045, 1.1); axe = T.trait([(0, -4, 0), (-H * .05, H * .3, 0), (-H * .02, H * .62, 0), (H * .04, H * .95, 0)], [r * 1.6, r * 1.1, r * .9, .7], t=(0, .6), k=.8); _racines(T, r, 7, rng, 3.4); nor = np.array([.80, .60, 0])
    for i in range(n):
        p = axe[int((.34 + .64 * i / (n - 1)) * (len(axe) - 1))]; s = 1 if i % 2 else -1; l = H * rng.uniform(.13, .27) * (1.15 - .5 * i / n); c = p + np.array([H * rng.uniform(.02, .10), H * .06, s * l]); T.trait([p, (p + c) / 2 + (0, H * .03, 0), c], [r * .6, r * .45, .6], t=(.5, .8)); R = H * rng.uniform(.10, .155) + 1
        x, y, z = F.xyz(); q = np.stack([x - c[0], y - c[1], z - c[2]], -1); e = q @ nor; f1 = q @ np.array([-.6, .8, 0]); f2 = q[..., 2]; m = np.hypot(f1 / 1.0, f2 / 1.35) / R; d = np.where(m < 1, np.abs(e + .12 * R * m * m * 2) - .8, 9); k = d < F.D; F.D[k] = d[k]; F.T[k] = m[k]
    _ecorce(T, b, th, g, H); F.peindre(th["feuille"], lambda k: .05 + .75 * k.t ** 3 + .15 * k.bruit(4), grain=.5, mode="vide", graine=g, lueurs=[(th["lueur"], .10, lambda k: k.t > .93)])

@famille(.75, 3, 8)
def nenuphar(b, H, th, rng, g, fleur=True):
    """Feuille flottante géante à bord relevé, avec son lotus ; la hauteur est celle de la fleur. y = 0 est l'eau."""
    F, P, C = Toile(b), Toile(b), Toile(b); R = H * .68; x, y, z = F.xyz(); a, q = np.arctan2(z, x), np.hypot(x, z) / R; enc = np.abs(((a - .6 + np.pi) % TAU) - np.pi) < .16 * np.clip(q, 0, 1); h = np.where(q > .9, 1.6, 0); F.D[:] = np.where((q < 1 + .02 * np.sin(a * 9)) & ~enc & (y >= -1) & (y <= h), -1, 9); F.T[:] = q; ner = np.abs(np.sin(a * 6)) < .10
    F.peindre(th["feuille"], lambda c: .42 + .4 * (c.t > .88) + .22 * c.bruit(7) + .25 * (np.abs(np.sin(np.arctan2(c.z, c.x) * 6)) < .12), graine=g)
    if fleur:
        o = np.array([R * .15, 0, -R * .1]) 
        for k, (m, inc, l) in enumerate(((8, .35, 1.), (7, .8, .92), (5, 1.6, .8))):
            for i in range(m): u = _dir(TAU * (i + .5 * k) / m); L_ = H * .62 * l; P.trait([o + (0, 1, 0), o + u * L_ * .45 / (.7 + inc * .5) + (0, L_ * .35 * inc + 1, 0), o + u * L_ * .75 / (.7 + inc * .6) + (0, L_ * .78 * min(inc, 1.2) + 1, 0)], [.9, H * .075 + .7, .55], t=(0, 1))
        C.masses(o + (0, H * .22, 0), (H * .09 + .5, H * .12 + .5, H * .09 + .5)); P.peindre(th["petale"], lambda c: .1 + .85 * c.t + .15 * c.ny, graine=g); C.peindre([th["lueur"]], mode="vide", graine=g)

# ---------------------------------------------------------------- chair
@famille(.75, 5, 8)
def tentacules(b, H, th, rng, g, n=6):
    """Un bouquet de bras souples qui sortent du sol et s'enroulent, ventouses claires d'un côté."""
    T, V = Toile(b), Toile(b); a0 = rng.uniform(0, TAU)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.45, .9)); u = _dir(a0 + 2.4 * i); w = _dir(a0 + 2.4 * i + 1.57); o = u * H * .11 * np.sqrt(i); r = h * .062 + .8; k = rng.choice([-1, 1]); p = [o - (0, 4, 0), o + u * h * .06 + (0, h * .3, 0), o + u * h * .22 + w * h * .10 * k + (0, h * .62, 0), o + u * h * .12 + w * h * .20 * k + (0, h * .88, 0), o - u * h * .06 + w * h * .10 * k + (0, h * .98, 0), o + w * h * .02 * k + (0, h * .82, 0), o + u * h * .05 + (0, h * .80, 0)]
        q = T.trait(p, [r * 1.5, r * 1.1, r * .85, r * .65, r * .5, r * .4, .6], t=(0, 1), n=40, k=.6)
        for j in range(3, 36, 2): d = q[j + 1] - q[j - 1]; d /= np.linalg.norm(d) + 1e-6; s = np.cross(d, w); V.masses(q[j] + s * r * (1.15 - .8 * j / 40), max(r * .30 * (1 - j / 55), .62))
    T.deformer(.5, 3, g); T.peindre(gam(th, "chair", "corail"), lambda c: .12 + .55 * c.t + .15 * c.ny + .3 * c.bruit(4), graine=g); V.peindre(th["os"], lambda c: .4 + .5 * c.ny, mode="remplacer", graine=g, lueurs=[(th["lueur"], .10, None)])
@famille(.72, 6, 6)
def oeil(b, H, th, rng, g):
    """Un œil à demi sorti de la chair, qui luit : blanc veiné, iris en rayons, pupille fendue, paupières plissées."""
    R = H * .52; c = np.array([0, H * .38, 0]); a = rng.uniform(0, TAU); d = _dir(a, .55); T, P = Toile(b), Toile(b); x, y, z = T.xyz(); q = np.stack([x - c[0], y - c[1], z - c[2]], -1); n = np.linalg.norm(q, axis=-1) + 1e-6; T.D[:] = n - R; an = np.arccos(np.clip(q @ d / n, -1, 1)); _, u, w = base_(d); ph = np.arctan2(q @ w, q @ u); T.T[:] = an
    v = 9 * fbm(np.cos(ph) * 3, an * 1.2, np.sin(ph) * 3, 1.1, 2, g); sang = np.abs(np.sin(ph * 6 + v)) < .16
    m = T.D <= 0; o = np.nonzero(m & (T.D > -1.6)); l = T.lo; A, Ph, S = an[o], ph[o], sang[o]; fente = (np.abs(np.sin(Ph)) * np.sin(A) * R < R * .09) & (A < .36); os, iris = th["os"], gam(th, "iris", "pointe")
    bl = np.where(fente, "minecraft:black_concrete", np.where(A < .62, np.array(iris, object)[np.clip((np.abs(np.sin(Ph * 11)) * len(iris) * .6 + (.62 - A) * len(iris)).astype(int), 0, len(iris) - 1)], np.where(A < .70, os[0], np.where(S & (A > .8), (gam(th, "chair", "corail") * 5)[4], os[-2])))); ids = {k: b.id(k) for k in set(bl.tolist())}; b.a[tuple(k + lo - bo for k, lo, bo in zip(o, l, b.o))] = [ids[k] for k in bl]
    x, y, z = P.xyz(); 
    for s in (1.22, 1.5): P.trait([c + (_dir(a + t, 0) * np.cos(e) + haut_ * np.sin(e)) * R * (.98 + (s - 1.22) * .5) for t, e in ((-1.35, .1), (-.9, .75 + s * .2), (0, 1.0 + s * .22), (.9, .75 + s * .2), (1.35, .1))], [H * .03, H * .09 + .8, H * .10 + .8, H * .09 + .8, H * .03], n=26, k=1); P.trait([c + (_dir(a + t, 0) * np.cos(e) + haut_ * np.sin(e)) * R * 1.02 for t, e in ((-1.4, 0), (-.8, -.45), (0, -.62), (.8, -.45), (1.4, 0))], [H * .05, H * .10 + .6, H * .11 + .6, H * .10 + .6, H * .05], n=22, k=1)
    P.masses((0, -1, 0), (R * 1.35, H * .20, R * 1.35)); P.deformer(1., 4, g, 2, True); vis = (n < R * 1.02) & (an < .78); P.D[vis] = 9; P.peindre(gam(th, "chair", "corail"), lambda k: .35 + .25 * k.ny + .4 * k.bruit(5), mode="vide", graine=g)
@famille(.62, 5, 6)
def poche(b, H, th, rng, g, n=4):
    """Glandes géantes : des poches translucides pleines de lumière, tenues par des veines."""
    for i in range(n):
        h = H * (.78 if i == 0 else rng.uniform(.3, .55)); d = _dir(2.4 * i + g) * H * .36 * (i > 0) * rng.uniform(.8, 1.2); c = d + (0, h * .48, 0); V, N, T = Toile(b), Toile(b), Toile(b); V.masses(c, (h * .42, h * .52, h * .42)); V.deformer(.8, 6, g + i); N.masses(c - (0, h * .06, 0), (h * .22, h * .26, h * .22)); V.peindre(th["verre"], lambda k: .1 + .8 * k.t, graine=g); N.peindre(th["coeur"], graine=g)
        for k in range(7): u = _dir(TAU * k / 7 + rng.uniform(-.2, .2)); T.trait([d * .9 + u * h * .5 - (0, 3, 0), c + u * h * .45 - (0, h * .15, 0), c + u * h * .33 + (0, h * .36, 0), c + (0, h * .54, 0)], [h * .05 + .6, h * .035 + .5, .7, .8], t=(0, 1))
        T.peindre(gam(th, "chair", "corail"), lambda k: .25 + .5 * k.t + .2 * k.bruit(3), graine=g)
@famille(.75, 7, 8)
def cage(b, H, th, rng, g, n=8):
    """Une cage thoracique dressée, assez grande pour qu'on y marche : vertèbres, côtes arquées, quelques-unes brisées."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.5708); L_ = H * 1.15; ep = T.trait([u * (s - .5) * L_ + (0, H * (.90 + .10 * np.sin(np.pi * s)), 0) for s in np.linspace(0, 1, 7)], [H * .05 + .5], t=(.5, .7), n=n * 5)
    for i in range(n):
        s = (i + .5) / n; p = u * (s - .5) * L_ + (0, H * (.90 + .10 * np.sin(np.pi * s)), 0); T.masses(p, (H * .06 + .6, H * .055 + .6, H * .06 + .6)); T.trait([p, p + (0, H * .10, 0) - u * H * .03], [H * .035 + .5, .6], t=(.6, 1)); e = .62 + .38 * np.sin(np.pi * (.12 + .8 * s))
        for z in (-1, 1): k = 1 if rng.random() < .82 else rng.uniform(.45, .7); q = np.array([p + (0, 0, 0), p + w * z * H * .34 * e + (0, -H * .10, 0), p + w * z * H * .47 * e + (0, -H * .42, 0), p + w * z * H * .33 * e + (0, -H * .80, 0), p + w * z * H * .12 * e + (0, -H * 1.02, 0)]); q = q[:5 if k == 1 else 3]; T.trait(q, [H * .040 + .6, H * .036 + .6, H * .034 + .5, H * .026 + .5, .6], t=(.6, 1 if k == 1 else .3), k=.5)
    T.deformer(.5, 4, g); T.peindre(th["os"], lambda c: .30 + .30 * c.ny + .35 * c.bruit(6) + .2 * c.t, graine=g, lueurs=[(th["mousse"][0], .10, lambda c: (c.ny > .4) & (c.bruit(5, 7) > .05))])
@famille(.62, 6, 8)
def coquille(b, H, th, rng, g):
    """Grande coquille enroulée, à demi enfouie : cloisons rayées, bouche nacrée."""
    T, I = Toile(b), Toile(b); a = rng.uniform(0, TAU); u = _dir(a); w = _dir(a + 1.5708); s = np.linspace(0, 1, 70); ph = -s * 2.35 * TAU + .5; ra = H * .50 * np.exp(-(1 - s) * 2.6); c = np.array([0, H * .46, 0]); P = c + np.outer(np.cos(ph) * ra * .62, u) + np.outer(np.sin(ph) * ra * .62, haut_) + np.outer((1 - s) * H * .05, w); r = np.maximum(ra * .46, .7)
    for k in range(len(s) - 1): T.trait([P[k], P[k + 1]], [r[k], r[k + 1]], t=(s[k], s[k + 1]), n=2, k=.3)
    I.trait([P[-9], P[-1], P[-1] + (P[-1] - P[-4]) * .8], [r[-9] * .5, r[-1] * .86, r[-1]], n=8); T.D = np.maximum(T.D, -I.D); T.peindre(gam(th, "coque", "os"), lambda k: .45 + .42 * np.sign(np.sin(k.t * 74)) * (.4 + .6 * k.t) + .2 * k.bruit(6), grain=.4, graine=g); m = (np.abs(I.D) < 1.6) & (T.D <= 0); T.D[~m] = 9; T.peindre(gam(th, "nacre", "lamelle"), lambda k: .5 + .6 * k.bruit(4), graine=g)

# ---------------------------------------------------------------- minéral
@famille(.62, 6, 8, tenue="sol")
def feuillets(b, H, th, rng, g, pas=None):
    """Livre de mica : de grandes lames minces, presque dressées, ouvertes en éventail ; chacune déborde de la suivante."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.5708); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; n = 5 + int(H / 9); pas = pas or 3.1 + H * .035
    for i in range(n):
        c = (i - (n - 1) / 2) * pas; inc = .10 + .34 * i / n; h = H * rng.uniform(.52, 1.) * (1 - .30 * abs(i - n * .45) / n); L_ = H * rng.uniform(.30, .46); dec = rng.uniform(-.12, .12) * H; co = rng.uniform(-.35, .35); e = np.abs(q - c - inc * y) / np.hypot(1, inc); bord = np.maximum(np.abs(s - dec) - L_ * (1 - .30 * np.clip(y / h, 0, 1) ** 3) - 1.2 * fbm(s, y, 0 * s + i * 9, 9, 2, g), y - h - co * (s - dec) - 1.6 * fbm(s, 0, 0 * s + i * 9, 7, 2, g + 1)); d = np.where(y > -6, np.maximum(e - (.62 + H * .008), bord), 9); k = d < T.D; T.D[k] = d[k]; T.T[k] = np.clip(1 + bord[k] / 6, 0, 1)
    T.peindre(gam(th, "feuillet", "roche"), lambda c: .22 + .50 * c.t ** 2 + .30 * c.bruit(11, 1, .5) + .10 * c.ny, grain=.45, graine=g, lueurs=[(th["veine"][0], .010, lambda c: c.t < .3)])
@famille(.62, 7, 8)
def geode(b, H, th, rng, g):
    """Géode ouverte : une coque de roche brisée, tapissée de cristaux qui luisent vers le centre."""
    R = H * .52; c = np.array([0, H * .40, 0]); T, I = Toile(b), Toile(b); T.masses(c, (R, R * .92, R)); T.deformer(H * .05 + .6, H * .16 + 3, g, 3, True); a = rng.uniform(0, TAU); n = _dir(a, rng.uniform(.5, .9)); n /= np.linalg.norm(n); x, y, z = T.xyz(); q = np.stack([x - c[0], y - c[1], z - c[2]], -1); coupe = q @ n - R * (.30 + .10 * fbm(x, y, z, H * .3 + 2, 2, g + 1)); r = np.linalg.norm(q, axis=-1); T.D = np.maximum(T.D, np.minimum(coupe, 9)); cr = r - R * .74; T.D = np.maximum(T.D, -cr); _peindre_roche(T, th, g, H, .6); I.D[:] = np.maximum(np.maximum(T.D, r - R * .84), -cr); I.peindre(th["coeur"], lambda k: .5 + .7 * k.bruit(3), grain=1.2, graine=g)
    k = 0
    while k < int(16 + H * .9):
        d = rng.normal(size=3); d /= np.linalg.norm(d)
        if d @ n > .30: k += 1; continue
        l = R * rng.uniform(.20, .52); _prisme(b, th, c + d * R * .80, -d + rng.normal(size=3) * .16, l, l * .15 + .7, int(rng.integers(4, 7)), rng, g + k); k += 1
@famille(.55, 8, 8)
def monocristal(b, H, th, rng, g, n=3):
    """Un cristal unique, haut comme un immeuble, planté de biais, et ses éclats autour."""
    a = rng.uniform(0, TAU); 
    for i in range(n): l = H * (1.02 if i == 0 else rng.uniform(.34, .62)); _prisme(b, th, _dir(a + 2.4 * i) * H * .13 * (i > 0) - (0, 6, 0), _dir(a + 2.4 * i) * (.24 if i == 0 else rng.uniform(.3, .75)) + haut_, l + 6, l * .088 + 1.1, 6 if i == 0 else 5, rng, g + i)
    for i in range(9): l = H * rng.uniform(.07, .2) + 1; _prisme(b, th, _dir(2.4 * i) * H * rng.uniform(.14, .32) - (0, 2, 0), _dir(2.4 * i) * rng.uniform(.3, 1.) + haut_, l + 2, l * .12 + .8, 5, rng, g + 20 + i)
    T = Toile(b); T.masses((0, -2, 0), (H * .22 + 2, 3.4, H * .22 + 2)); T.deformer(1.8, 5, g); T.peindre(th["roche"], lambda c: .4 + .35 * c.ny + .4 * c.bruit(4), mode="vide", graine=g)
@famille(.62, 4, 6)
def rose_de_sel(b, H, th, rng, g, n=15):
    """Rose des sables : des lames rondes qui se traversent, chacune claire sur la tranche."""
    T = Toile(b); x, y, z = T.xyz()
    for i in range(n):
        m = rng.normal(size=3) * (1, .55, 1); m /= np.linalg.norm(m); R = H * rng.uniform(.30, .56); c = _dir(2.4 * i) * H * .20 * np.sqrt(i / n) + (0, H * rng.uniform(.18, .46), 0); q = np.stack([x - c[0], y - c[1], z - c[2]], -1); e = np.abs(q @ m); r = np.sqrt(np.maximum((q ** 2).sum(-1) - e * e, 0)); d = np.maximum(e - (.75 + .012 * H), r - R); k = d < T.D; T.D[k] = d[k]; T.T[k] = np.clip(1 - (R - r)[k] / (R * .5), 0, 1)
    T.D[y < -3] = 9; T.peindre(gam(th, "lame", "os"), lambda c: .15 + .7 * c.t + .18 * c.ny + .15 * c.bruit(5), grain=.6, graine=g)
@famille(.62, 6, 6)
def lames(b, H, th, rng, g, n=6):
    """Miroirs dressés : de grandes plaques minces, droites ou penchées, prises dans leur gangue."""
    a0 = rng.uniform(0, TAU)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.35, .8)); a = a0 + rng.uniform(-.5, .5) + (1.57 if i % 3 == 2 else 0); u, w = _dir(a), _dir(a + 1.5708); o = _dir(2.4 * i + g) * H * .20 * np.sqrt(i); inc = rng.uniform(-.28, .28); T = Toile(b); x, y, z = T.xyz(); s = (x - o[0]) * u[0] + (z - o[2]) * u[2]; q = (x - o[0]) * w[0] + (z - o[2]) * w[2] - inc * y; L_ = h * rng.uniform(.13, .2) + 1.2; co = rng.uniform(-.7, .7)
        T.D[:] = np.where(y > -5, np.maximum(np.maximum(np.abs(q) - (.85 + h * .008), np.abs(s) - L_), y - h - co * s), 9); T.T[:] = np.clip(y / h, 0, 1); bord = np.abs(s) > L_ - 1.2; T.peindre(gam(th, "miroir", "verre"), lambda c: .25 + .5 * c.t + .25 * np.sin((c.y + c.x + c.z) * .55) + .1 * c.bruit(5), grain=.4, graine=g)
    T = Toile(b); T.masses([_dir(2.4 * i + g) * H * .20 * np.sqrt(i) - (0, 1, 0) for i in range(n)], [(H * .09 + 1.6, 2.2 + H * .02, H * .09 + 1.6)] * n); T.deformer(1.2, 4, g); T.peindre(th["roche"], lambda c: .5 + .3 * c.ny + .4 * c.bruit(4), mode="vide", graine=g)
@famille(1.1, 9, 8, tenue="libre")
def grand_arc(b, H, th, rng, g, larg=.085, part=None):
    """Morceau d'anneau planétaire tombé debout : un arc immense, en couches, rompu, avec ses débris restés en l'air."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.5708); R = H * .98; x, y, z = T.xyz(); s = x * u[0] + z * u[2]; q = x * w[0] + z * w[2] + .10 * (y - H * .5); r = np.hypot(s, y); an = np.arctan2(y, s); deb = rng.uniform(.0, .2); fin = np.pi * rng.uniform(.62, 1.); e = H * larg; k = e * (1 + .35 * fbm(an * 7, 0, 0 * an, 1.1, 2, g))
    cr = np.floor((an + .06 * fbm(x, y, z, H * .12, 2, g + 3)) * 9); trou = np.array([rng.random() < .15 for _ in range(60)])[np.clip(cr.astype(int), 0, 59)]; d = np.maximum(np.abs(r - R + e) - k * .62, np.abs(q) - k * 1.7); d = np.where((an < deb) | (an > fin) | (y < -8), 9, d); d = np.where(trou, d + 2.2 + 1.6 * blanc(cr, 1, 0, g), d); T.D[:] = d; T.T[:] = np.clip((r - R + e + k * .62) / (1.24 * k), 0, 1); T.deformer(1.3, 5, g, 3, True)
    for i in range(int(26 + H * .3)): t = rng.uniform(deb, min(fin + .5, np.pi)); p = u * np.cos(t) * R * rng.uniform(.93, 1.04) + (0, np.sin(t) * R * rng.uniform(.93, 1.04), 0) + w * rng.normal() * e * 2.4; T.masses(p, rng.uniform(.9, 1.2 + H * .022, 3))
    T.D[:, :][y < -9] = 9; T.peindre(gam(th, "anneau", "roche"), lambda c: .5 + .42 * np.sin(c.t * 15 + 2 * c.bruit(12)) * (c.t > 0) + .2 * c.bruit(4) + .10 * c.ny, grain=.6, graine=g, lueurs=[(th["veine"][0], .012, None)])
@famille(.62, 6, 8, tenue="sol")
def cheminees(b, H, th, rng, g, n=4):
    """Cheminées de fées : des fûts rayés que protège chacun son chapeau de roche dure."""
    T, C = Toile(b), Toile(b)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.35, .82)); p = _dir(2.4 * i + g) * H * .24 * np.sqrt(i) ; r = h * .075 + 1.1; d = _dir(rng.uniform(0, TAU)) * h * .05; T.trait([p - (0, 5, 0), p + (0, h * .2, 0), p + d * .5 + (0, h * .55, 0), p + d + (0, h * .84, 0), p + d + (0, h * .90, 0)], [r * 2.1, r * 1.35, r, r * .55, r * .8], t=(0, 1), k=1); C.masses(p + d + (0, h * .92, 0), (r * 1.75, h * .06 + 1, r * 1.6)); C.masses(p + d * 1.2 + (0, h * .97, 0), (r * 1.1, h * .05 + .7, r * 1.1))
    T.deformer(.9, 3.2, g, 2, True, .5); C.deformer(.9, 4, g); s = gam(th, "strates", "roche"); T.peindre(s, lambda c: ((np.floor((c.y + 1.6 * c.bruit(14)) / 2.3) * .3819) % 1) * .9 + .1 * c.bruit(3), grain=.3, graine=g); C.peindre(gam(th, "chapiteau", "roche"), lambda c: .25 + .4 * c.ny + .3 * c.bruit(4), graine=g)
@famille(.55, 6, 8)
def tourbillon(b, H, th, rng, g, brins=3):
    """Tornade pétrifiée : des rubans de roche qui s'enroulent et s'ouvrent vers le haut."""
    T = Toile(b); s = np.linspace(0, 1, 60)
    for i in range(brins):
        a = TAU * i / brins + s * TAU * (1.7 + .25 * i); r = H * (.05 + .36 * s ** 1.6) * (1 + .12 * np.sin(s * 11 + i)); P = np.stack([np.cos(a) * r, -5 + s * (H + 3), np.sin(a) * r], -1); e = H * (.050 + .018 * np.sin(s * 9 + i * 2)) + .7
        for k in range(len(s) - 1): T.trait([P[k], P[k + 1]], [e[k], e[k + 1]], t=(s[k], s[k + 1]), n=2, k=.6); 
        for k in range(8, 59, 5): T.trait([P[k], P[k] * (1.12, 1, 1.12) + (0, H * .035, 0)], [e[k] * .8, .55], t=(s[k], s[k]))
    T.trait([(0, -5, 0), (0, H * .42, 0)], [H * .07 + 1, .7], t=(0, .3), k=1); T.deformer(.8, 3, g, 2, True, 2.); T.peindre(gam(th, "strates", "roche"), lambda c: .5 + .4 * np.sin(c.y * .55 + 4 * c.bruit(12)) + .18 * c.ny + .1 * c.bruit(3), grain=.6, graine=g, lueurs=[(th["veine"][0], .01, None)])
@famille(.62, 6, 8, tenue="libre")
def larmes(b, H, th, rng, g, n=5):
    """La pierre tirée vers le ciel : des coulures qui montent, s'étranglent, et leurs gouttes déjà détachées au-dessus."""
    T = Toile(b)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.35, .85)); p = _dir(2.4 * i + g) * H * .24 * np.sqrt(i); r = h * .07 + 1.; d = _dir(rng.uniform(0, TAU)) * h * .05; T.trait([p - (0, 5, 0), p + (0, h * .14, 0), p + d * .4 + (0, h * .38, 0), p + d + (0, h * .60, 0)], [r * 2.6, r * 1.25, r * .62, .6], t=(0, .7), k=1.2); y = h * .66
        for k in range(int(rng.integers(2, 5))): q = r * rng.uniform(.45, .95) * (1 - .16 * k); y += q * 1.7; T.masses(p + d * (1 + .3 * k) + (0, y, 0), (q, q * 1.75, q)); y += q * 1.9 + h * .02
    T.deformer(.5, 3.5, g, 2, False, 2.); T.peindre(gam(th, "etire", "roche"), lambda c: .10 + .95 * np.clip(c.y / H, 0, 1) + .16 * c.ny + .22 * c.bruit(4, 1, 4.), grain=.7, graine=g, lueurs=[(th["veine"][0], .05, lambda c: c.y > H * .55)])
@famille(.62, 6, 6)
def oursin(b, H, th, rng, g, n=2):
    """Ferrofluide figé : un dôme noir hérissé de pointes, chacune dans le sens du champ."""
    T = Toile(b)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.3, .5)); c = _dir(g + 2.4 * i) * H * .55 * (i > 0) + (0, h * .30, 0); R = h * .32; T.masses(c, (R, R * .95, R)); m = int(46 + h * 1.5)
        for k in range(m): y = 1 - 1.62 * (k + .5) / m; a = 2.399963 * k; d = np.array([np.cos(a) * np.sqrt(max(0, 1 - y * y)), y, np.sin(a) * np.sqrt(max(0, 1 - y * y))]); l = h * (.24 + .14 * max(y, 0)) * rng.uniform(.8, 1.1); T.trait([c + d * R * .72, c + d * R + d * l * .35 + (0, l * .06, 0), c + d * (R + l) + (0, l * .18, 0)], [h * .058 + .6, h * .030 + .5, .5], t=(0, 1), n=7)
        T.masses((c[0], -1, c[2]), (R * 1.8, 2.6, R * 1.8))
    T.peindre(gam(th, "ferro", "roche"), lambda c: .02 + .72 * c.t ** 1.4 + .20 * np.clip(c.ny, 0, 1) + .10 * c.bruit(4), grain=.4, graine=g)
@famille(.62, 6, 6, tenue="libre")
def fulgurite(b, H, th, rng, g):
    """L'éclair vitrifié : une ramure de verre au cœur blanc, telle que la foudre l'a laissée."""
    T, N = Toile(b), Toile(b); P = [(np.array([0., -4, 0]), np.array([0, 1., 0]), H * .46, max(H * .045, 1.1), 0)]
    while P:
        p, d, l, r, n = P.pop(); pts = [p]; k = max(3, int(l / 3.2)); e = d
        for _ in range(k): e = e * .55 + d * .45 + rng.normal(size=3) * .42; e /= np.linalg.norm(e); e[1] = max(e[1], -.12); pts.append(pts[-1] + e * l / k)
        for q in range(k): T.trait([pts[q], pts[q + 1]], [r * (1 - .35 * q / k), r * (1 - .35 * (q + 1) / k)], t=(min(1, .2 * n + .2 * q / k), min(1, .2 * n + .2 * (q + 1) / k)), n=2); N.trait([pts[q], pts[q + 1]], [r * .30 + .15, r * .28 + .12], n=2)
        if n < 4:
            for _ in range(int(rng.integers(2, 4)) if n < 3 else 1): f = d * 1.1 + rng.normal(size=3) * .62; f[1] = abs(f[1]) * .7 + .42; P.append((pts[int(rng.integers(k // 2, k + 1))], f / np.linalg.norm(f), l * rng.uniform(.60, .82), max(r * .70, .82), n + 1))
    T.peindre(th["verre"], lambda c: .1 + .8 * c.t + .2 * c.bruit(3), grain=.5, graine=g); N.D[N.D > -.05] = 9; N.peindre(th["coeur"], graine=g)
@famille(.72, 4, 8, tenue="libre")
def ecume(b, H, th, rng, g, n=20):
    """Un amas de bulles : des coquilles de verre de toutes tailles, posées au sol et collées les unes aux autres."""
    T, V = Toile(b), Toile(b); c, r = [np.array([0, H * .40, 0])], [H * .42]
    for i in range(n):
        q = H * rng.uniform(.06, .24) + .9; a = 2.4 * i + g; k = 0 if rng.random() < .6 else int(rng.integers(len(c))); e = rng.uniform(-.45, .75); u = _dir(a) * np.cos(e) + haut_ * np.sin(e); p = c[k] + u * (r[k] + q * .72); p[1] = max(p[1], q * .55); c.append(p); r.append(q)
    for p, q in zip(c, r): T.masses(p, q)
    for p, q in zip(c, r):
        if q > 2.2: V.masses(p, q - 1.15)
    T.D = np.maximum(T.D, -V.D); T.peindre(th["verre"], lambda k: .5 + .42 * np.sin(k.y / H * 5 + 3 * k.bruit(H * .3 + 3)) + .1 * k.bruit(3), grain=.4, graine=g, lueurs=[(th["lueur"], .012, None)])
@famille(.72, 5, 8, tenue="libre")
def pierres_flottantes(b, H, th, rng, g, n=7):
    """Des blocs qui ne touchent plus terre, mousse dessus, racines et cristaux dessous."""
    T = Toile(b)
    for i in range(n):
        y = H * (.18 + .80 * i / n) + rng.uniform(-1, 1); s = H * rng.uniform(.055, .105) * (1.25 - .5 * i / n) + .8; c = _dir(2.4 * i + g) * H * rng.uniform(.16, .46) + (0, y, 0); _bloc_taille(T, c, s, rng, haut=.9); T.trait([c, c - (0, s * 2.1, 0) + _dir(i) * s * .3], [s * .55, .5], k=.6)
    _bloc_taille(T, (0, 0, 0), H * .13 + 1, rng); T.deformer(.6, 4, g, 2, True); _peindre_roche(T, th, g, H, 1.); fils(b, int(H * .7), H * .16, th["fil"], th.get("bout") or th["lueur"], rng, y_min=H * .15)

# ---------------------------------------------------------------- glace, verre, résine
@famille(.62, 4, 8)
def geyser_fige(b, H, th, rng, g, n=13):
    """Un geyser pris par le gel : des gerbes de glace qui retombent, plus minces vers le bout."""
    T = Toile(b); T.trait([(0, -4, 0), (0, H * .45, 0), (0, H * .97, 0)], [H * .10 + 1, H * .055 + .8, .7], t=(0, .8), k=1)
    for i in range(n):
        u = _dir(2.4 * i + g); h = H * rng.uniform(.45, 1.); l = H * rng.uniform(.16, .46); q = T.trait([(0, H * .08, 0), u * l * .30 + (0, h * .82, 0), u * l * .62 + (0, h, 0), u * l * .92 + (0, h * .74, 0), u * l * 1.05 + (0, h * rng.uniform(.18, .5), 0)], [H * .045 + .7, H * .032 + .6, H * .024 + .6, .8, .55], t=(.1, 1), k=.6, n=30)
        for k in range(12, 29, 3): T.trait([q[k], q[k] - (0, H * rng.uniform(.05, .14), 0)], [.75, .5], t=(k / 30, 1))
    T.masses((0, 0, 0), (H * .2 + 1, 2.4, H * .2 + 1)); T.peindre(gam(th, "glace", "verre"), lambda c: .05 + .85 * c.t + .15 * c.ny + .15 * c.bruit(4), grain=.6, graine=g, lueurs=[(th["coeur"][0], .02, None)])
@famille(.72, 4, 8)
def plume_de_glace(b, H, th, rng, g, n=5):
    """Des palmes de givre dressées en bouquet : une nervure et ses barbes serrées, dentelées au bord."""
    F = Toile(b)
    for i in range(n):
        l = H * (1.02 if i == 0 else rng.uniform(.5, .88)); u, w = _dir(g + 2.4 * i), _dir(g + 2.4 * i + 1.5708); o = u * H * .03; q = F.trait([o - (0, 2, 0), o + u * l * .10 + (0, l * .45, 0), o + u * l * .26 + (0, l * .82, 0), o + u * l * .50 + (0, l, 0)], [1.1, .95, .8, .6], t=(0, 1), n=int(l * 1.1) + 6)
        for k in range(3, len(q) - 1):
            s = k / len(q); e = l * .25 * np.sin(np.pi * min(.10 + s * .95, 1)) ** .8 * (1 if k % 3 else .74) + .6; d = q[k + 1] - q[k - 1]; d /= np.linalg.norm(d)
            for z in (-1, 1): F.trait([q[k], q[k] + w * z * e + d * e * .55], [.72, .56], t=(s, 1), n=3)
    F.peindre(gam(th, "glace", "verre"), lambda c: .08 + .85 * c.t + .15 * c.ny, grain=.5, graine=g, lueurs=[(th["coeur"][0], .03, lambda c: c.t > .85)])
@famille(.72, 5, 8)
def vague(b, H, th, rng, g):
    """Un rouleau figé au moment où il casse : dos lisse, crête mince, ventre creux, gouttes au bout."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.5708); L_ = H * .62
    P = np.array([(-1.05, -.12), (-.62, .30), (-.25, .72), (.06, .96), (.36, .98), (.54, .80), (.50, .62)]); E = [.12, .095, .075, .06, .045, .032, .02]
    for s in np.arange(-L_, L_ + .1, 1.15):
        k = np.sqrt(max(0, 1 - (s / L_) ** 2)); h = H * (.30 + .70 * k) * (1 + .06 * np.sin(s * .5 + g)); av = H * .13 * np.sin(s / L_ * 2.1 + g)
        if k < .08: continue
        T.trait([u * (p[0] * h * .72 + av) + w * s + (0, p[1] * h, 0) for p in P], [e * h + .75 for e in E], t=(0, 1), n=16)
        if rng.random() < .35: q = u * (.52 * h * .72 + av) + w * s + (0, .60 * h, 0); T.trait([q, q - (0, h * rng.uniform(.05, .2), 0)], [.8, .5], t=(1, 1))
    T.D[T.xyz()[1] < -4] = 9; T.peindre(gam(th, "vague", "verre"), lambda c: .02 + .92 * c.t + .16 * np.sin(c.t * 26) * .5 + .16 * c.bruit(8), grain=.4, graine=g, lueurs=[(th["coeur"][0], .06, lambda c: c.t > .9)])
@famille(.62, 6, 8, tenue="libre")
def goutte(b, H, th, rng, g, n=2):
    """Un arbre mort pris dans la résine : la goutte est pleine, on le voit au travers."""
    T, r = Toile(b), max(H * .05, 1.1); axe = T.trait([(0, -4, 0), _dir(g) * H * .07 + (0, H * .3, 0), -_dir(g) * H * .04 + (0, H * .56, 0)], [r * 1.5, r, r * .7], k=1); _racines(T, r, 6, rng, 3.2)
    for i in range(6): _ramifier(T, axe[-1 - (i % 3) * 2], _dir(2.4 * i, rng.uniform(.4, 1.1)), H * rng.uniform(.13, .2), r * .55, 1, rng, .4, .8)
    _ecorce(T, b, th, g, H, mousse=.05); V = Toile(b); x, y, z = V.xyz()
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.34, .5)); c = _dir(2.4 * i + g) * H * .42 * (i > 0); t = np.clip(y / h, 0, 1); ray = h * .36 * np.interp(t, [0, .12, .36, .62, .85, 1], [.92, 1.02, 1., .72, .30, 0]) * (1 + .07 * fbm(x, y, z, H * .25 + 2, 2, g)); d = np.maximum(np.hypot(x - c[0], z - c[2]) - ray, np.maximum(y - h, -3 - y)); k = d < V.D; V.D[k] = d[k]; V.T[k] = t[k]
    V.peindre(th["verre"], lambda k: .12 + .72 * k.t + .32 * k.bruit(9), grain=.4, mode="vide", graine=g, creux=1.35); V.peindre([th["coeur"][0]], mode="vide", graine=g, seuil=-3) if False else None; P = Toile(b); P.masses([rng.normal(size=3) * (H * .12, H * .14, H * .12) + (0, H * .3, 0) for _ in range(int(5 + H * .25))], .62); P.D[V.D > -2.5] = 9; P.peindre([th["coeur"][0]], mode="vide", graine=g)
@famille(.55, 5, 8)
def coulee(b, H, th, rng, g, n=4):
    """Des piliers de résine qui ont coulé d'eux-mêmes : bourrelets, larmes suspendues, flaque au pied."""
    T, V = Toile(b), Toile(b)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.4, .8)); p = _dir(2.4 * i + g) * H * .22 * np.sqrt(i); r = h * .075 + 1.; V.trait([p - (0, 3, 0), p + (0, h * .4, 0), p + (0, h * .97, 0)], [r * 1.7, r, r * .8], t=(0, 1), k=1)
        for k in range(9): a = rng.uniform(0, TAU); y = h * rng.uniform(.35, .98); l = h * rng.uniform(.12, .42); e = p + _dir(a) * r * 1.05 + (0, y, 0); V.trait([e, e + _dir(a) * r * .35 - (0, l * .5, 0), e + _dir(a) * r * .3 - (0, l, 0)], [r * .5, r * .38, r * .52 + .2], t=(y / h, max(0, (y - l) / h)), k=.8)
        V.masses((p[0], 0, p[2]), (r * 3., 1.6, r * 3.))
    V.peindre(th["verre"], lambda k: .1 + .75 * k.t + .3 * k.bruit(5, 1, 2.), grain=.5, graine=g, lueurs=[(th["coeur"][0], .010, lambda k: k.d < -1.2)])
@famille(1.05, 0, 8, tenue="libre")
def voile(b, H, th, rng, g, plis=1.):
    """Rideau d'aurore : une lame de lumière mince et plissée, frangée, qui flotte au-dessus du sol."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.5708); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; L_ = H * .95; e = H * .13 * np.sin(s / H * 5.2 * plis + g) + H * .06 * np.sin(s / H * 13 * plis + 2 * g); bas = H * (.10 + .10 * fbm(s, 0, 0 * s, H * .14, 2, g) + .16 * np.abs(s / L_) ** 3); ht = H * (.98 - .30 * np.abs(s / L_) ** 2 - .16 * (.5 + .5 * fbm(s, 5, 0 * s, H * .10, 3, g + 1)))
    pente = np.hypot(1, H * .13 * 5.2 * plis / H * np.cos(s / H * 5.2 * plis + g) + H * .06 * 13 * plis / H * np.cos(s / H * 13 * plis + 2 * g)); T.D[:] = np.where((np.abs(s) < L_) & (y > bas) & (y < ht) & ~((blanc(np.round(s), 3, 0, g) < .16) & (y > ht - H * .22)), np.abs(q - e) / pente - .62, 9); T.T[:] = np.clip((y - bas) / (ht - bas), 0, 1); T.peindre(gam(th, "voile", "verre"), lambda c: .02 + .96 * c.t ** .8 + .12 * c.bruit(6), grain=.4, graine=g)

# ---------------------------------------------------------------- fabriqué, ou qui y ressemble
@famille(.5, 6, 8)
def bobine(b, H, th, rng, g):
    """Bobine naturelle : un noyau de métal, un fil qui l'entoure, une tête ronde qui crépite."""
    T, N, C = Toile(b), Toile(b), Toile(b); r = H * .055 + .9; T.trait([(0, -5, 0), (0, H * .86, 0)], [r * 1.5, r * .8], k=1); T.masses((0, H * .06, 0), (H * .17 + 1, H * .06 + 1, H * .17 + 1)); s = np.linspace(0, 1, 150); t = 7 + H * .05; P = np.stack([np.cos(s * TAU * t) * (H * .135 * (1 - .35 * s) + 1), H * .13 + s * H * .62, np.sin(s * TAU * t) * (H * .135 * (1 - .35 * s) + 1)], -1); N.trait(P, [H * .012 + .62], n=int(140 + H * 3), t=(0, 1)); C.masses((0, H * .90, 0), (H * .13 + .8, H * .095 + .8, H * .13 + .8))
    for i in range(5): u = _dir(TAU * i / 5 + g); T.trait([u * H * .1, u * H * .28 + (0, H * .03, 0), u * H * .36 - (0, 3, 0)], [r * .8, r * .55, .7], k=.8)
    _peindre_roche(T, th, g, H, 0.); N.peindre(gam(th, "fil_metal", "veine"), lambda c: .4 + .5 * c.ny + .2 * c.bruit(5), graine=g); C.peindre(gam(th, "tete", "coeur"), lambda c: .3 + .5 * c.ny + .3 * c.bruit(3), graine=g, lueurs=[(th["lueur"], .10, None)])
@famille(.62, 6, 8, tenue="libre")
def armillaire(b, H, th, rng, g, n=4):
    """Des anneaux gradués les uns dans les autres, penchés chacun à sa façon, autour d'un cristal qui ne bouge plus."""
    c = np.array([0, H * .52, 0]); L_ = Toile(b)
    for i in range(n):
        T = Toile(b); R = H * (.46 - .10 * i); m, u, w = base_(np.array([np.sin(1.9 * i + g), .7, np.cos(2.7 * i + g)])); s = np.linspace(0, TAU, 90); T.trait([c + R * (np.cos(q) * u + np.sin(q) * w) for q in s], [H * .016 + .7], n=150); T.peindre(th["roche"], lambda k: .45 + .3 * k.ny + .3 * k.bruit(5), graine=g)
        for k in range(24): q = TAU * k / 24; p = c + (R + H * .012 + .6) * (np.cos(q) * u + np.sin(q) * w); L_.masses(p, .62 if k % 6 else 1.1)
    L_.peindre([th["lueur"]], graine=g); _prisme(b, th, c - (0, H * .11, 0), (.1, 1, .05), H * .22, H * .035 + 1, 6, rng, g); T = Toile(b); T.trait([(0, -5, 0), (0, H * .08, 0)], [H * .09 + 1.5, H * .05 + 1], k=1); T.deformer(.9, 4, g, 2, True); T.peindre(th["roche"], lambda k: .4 + .4 * k.ny + .3 * k.bruit(4), mode="vide", graine=g)
@famille(.55, 7, 8)
def cadran(b, H, th, rng, g):
    """Cadran de pierre planté dans le sol : douze marques qui luisent, deux aiguilles, un morceau manquant."""
    T, M, C = Toile(b), Toile(b), Toile(b); a = rng.uniform(0, TAU); n, u, w = base_(_dir(a) + haut_ * rng.uniform(.10, .5)); w = np.cross(n, _dir(a + 1.5708)); u = _dir(a + 1.5708); w = np.cross(u, n); w *= np.sign(w[1]); R = H * .52; c = np.array([0, H * .46, 0]); x, y, z = T.xyz(); q = np.stack([x - c[0], y - c[1], z - c[2]], -1); e, s, t = q @ n, q @ u, q @ w; r = np.hypot(s, t); an = np.arctan2(t, s); ph = rng.uniform(.4, 2.6); manque = (np.abs(((an - ph + np.pi) % TAU) - np.pi) < .32) & (r > R * (.55 + .12 * np.sin(an * 9))); ep = 1.3 + H * .012; rel = np.where(r > R * .88, 1.2, 0) + np.where(np.abs(r - R * .60) < .8, .9, 0)
    T.D[:] = np.where((r < R) & ~manque & (y > -7), np.abs(e) - ep - rel, 9); T.T[:] = r / R; T.peindre(th["roche"], lambda k: .42 + .25 * (k.t > .88) + .35 * k.bruit(7) + .12 * k.ny, graine=g)
    for k in range(12): p = c + (np.cos(TAU * k / 12) * u + np.sin(TAU * k / 12) * w) * R * .76; M.trait([p - (np.cos(TAU * k / 12) * u + np.sin(TAU * k / 12) * w) * R * (.10 if k % 3 else .16) * .5, p + (np.cos(TAU * k / 12) * u + np.sin(TAU * k / 12) * w) * R * .06], [ep + .9], n=8)
    lim = np.abs(e) < ep + 1.6; M.D = np.where(lim & (T.D < 1.5), np.maximum(M.D * 1.4, -9), 9); M.peindre([th["lueur"]], graine=g); f = c + n * (ep + 1.4)
    for l, q2, r2 in ((.52, .9, .9), (.34, 2.6, 1.2)): d = np.cos(q2) * u + np.sin(q2) * w; C.trait([f - d * R * .10, f + d * R * l], [r2, .7]); C.trait([f - 2 * n * (ep + 1.4) - d * R * .1, f - 2 * n * (ep + 1.4) + d * R * l], [r2, .7])
    C.masses(f, 1.6); C.peindre(gam(th, "aiguille", "os"), graine=g)
@famille(.45, 6, 8)
def sablier(b, H, th, rng, g):
    """Sablier colossal : deux ampoules de verre, un filet de sable qui ne finit pas de tomber, des montants de pierre."""
    V, S_, T = Toile(b), Toile(b), Toile(b); x, y, z = V.xyz(); t = np.clip((y - H * .10) / (H * .80), 0, 1); R = H * .27; pr = R * np.interp(t, [0, .10, .30, .44, .5, .56, .70, .90, 1], [.62, .92, 1, .42, .10, .42, 1, .92, .62]) + .8; q = np.hypot(x, z); V.D[:] = np.where((y > H * .09) & (y < H * .91), np.maximum(q - pr, -(q - pr + 1.5)), 9); V.T[:] = t; S_.D[:] = np.where(((y > H * .09) & (y < H * (.30 - .10 * q / R)) & (q < pr - 1)) | ((y > H * .52) & (y < H * (.72 - .06 * (1 - q / R))) & (q < pr - 1)) | ((q < 1.1) & (y > H * .2) & (y < H * .56)), -1, 9)
    S_.peindre(gam(th, "sable", "pointe"), lambda k: .5 + .5 * k.bruit(3), graine=g); V.peindre(th["verre"], lambda k: .1 + .8 * k.t, mode="vide", graine=g)
    for y0 in (0, H * .95): T.masses([(0, y0, 0)], [(R * 1.35, H * .055 + 1, R * 1.35)])
    for i in range(5): u = _dir(TAU * i / 5 + g) * R * 1.22; T.trait([u, u * 1.04 + (0, H * .5, 0), u + (0, H * .95, 0)], [H * .02 + .9, H * .014 + .7, H * .02 + .9]); T.masses(u * 1.04 + (0, H * .5, 0), H * .03 + .9)
    T.trait([(0, -6, 0), (0, 0, 0)], [R * 1.5, R * 1.2]); T.deformer(.5, 3, g, 2, True); T.peindre(th["roche"], lambda k: .45 + .3 * k.ny + .35 * k.bruit(5), mode="vide", graine=g)
@famille(.55, 4, 6)
def timbale(b, H, th, rng, g):
    """Tambour naturel : une peau tendue sur un cadre d'os, haubans de tendon, contrefort tout autour. La peau lance qui s'y pose."""
    T, P, O = Toile(b), Toile(b), Toile(b); R = H * .92; x, y, z = T.xyz(); q = np.hypot(x, z); t = np.clip(y / H, 0, 1); T.D[:] = np.where(y < H * .90, np.abs(q - R * (.78 + .20 * t ** 2 + .16 * (1 - t) ** 3)) - 1.6, 9); T.deformer(.7, 4, g, 2, True); P.D[:] = np.where(np.round(y) == round(H * .88), q - R * .96, 9); P.T[:] = q / R; O.trait([_dir(k) * R + (0, H * .92, 0) for k in np.linspace(0, TAU, 40)], [1.25], n=120)
    n = max(8, int(R * .8))
    for i in range(n): u = _dir(TAU * i / n); O.trait([u * R * 1.0 + (0, H * .92, 0), u * R * 1.16 + (0, H * .45, 0), u * R * 1.22 - (0, 3, 0)], [.9, .75, 1.], n=14); O.masses(u * R * 1.03 + (0, H, 0), .95)
    T.peindre(gam(th, "caisse", "roche"), lambda k: .35 + .35 * np.sin(np.arctan2(k.z, k.x) * n) * .5 + .3 * k.bruit(5) + .2 * k.t, graine=g); P.peindre(gam(th, "peau", "veine"), graine=g, mode="remplacer"); O.peindre(th["os"], lambda k: .5 + .3 * k.ny + .3 * k.bruit(4), graine=g)
@famille(.6, 6, 8, tenue="sol")
def monolithes(b, H, th, rng, g, n=7):
    """Un cercle de dalles gravées, l'une couchée, et au milieu celle qui répond."""
    for i in range(n + 1):
        centre = i == n; h = H * (1 if centre else rng.uniform(.42, .68)); a = TAU * i / n + g; o = np.zeros(3) if centre else _dir(a) * H * .46; u = _dir(a + 1.5708) if not centre else _dir(g); w = np.cross(u, haut_); couche = i == 2; L_, e = h * (.17 if centre else .22) + .8, h * .07 + .9; T = Toile(b); x, y, z = T.xyz(); s, q, v = (x - o[0]) * u[0] + (z - o[2]) * u[2], (x - o[0]) * w[0] + (z - o[2]) * w[2], y
        if couche: q, v = y - e * .7, (x - o[0]) * w[0] + (z - o[2]) * w[2] + h * .5
        T.D[:] = np.maximum(np.maximum(np.abs(s) - L_ * (1 - .12 * np.clip(v / h, 0, 1)), np.abs(q) - e), np.maximum(v - h, -6 - v)); T.T[:] = np.clip(v / h, 0, 1); T.peindre(gam(th, "dalle", "roche"), lambda k: .40 + .32 * k.bruit(6) + .2 * k.ny + .12 * (k.t > .92), graine=g)
        gl = (np.abs(np.abs(q) - e + .5) < .55) & (((np.abs(np.abs(s) - L_ * .52) < .5) & (v > h * .16) & (v < h * .82)) | ((np.round(v) % max(4, int(h * .16)) == 0) & (np.abs(s) < L_ * .55) & (v > h * .16) & (v < h * .82)) | (np.hypot(s, v - h * .72) < 1.3)) & (T.D <= .2)
        if not couche or True: k = np.nonzero(gl); 
        if len(k[0]): p = tuple(q2 + lo - bo for q2, lo, bo in zip(k, T.lo, b.o)); ok = b.a[p] != 0; b.a[tuple(q2[ok] for q2 in p)] = b.id(th["lueur"])
@famille(.8, 5, 8, tenue="sol")
def colonie(b, H, th, rng, g):
    """Ce qui reste de la colonie : un dôme éventré, deux modules, un mât d'antenne plié, des panneaux couchés, du sable jusqu'à la porte."""
    P = lambda *a: b.poser(*a); R = H * .72; blanc_, gris, noir, orange = "white_concrete", "light_gray_concrete", "gray_concrete", "orange_concrete"; T = Toile(b); x, y, z = T.xyz(); q = np.sqrt(x * x + (y * 1.12) ** 2 + z * z); a = np.arctan2(z, x); e = np.arcsin(np.clip(y * 1.12 / np.maximum(q, 1), -1, 1)); nerv = (np.abs(np.sin(a * 5)) < .16) | (np.abs(np.sin(e * 5.2)) < .18); trou = (fbm(x, y, z, H * .5, 2, g) > .02) & (y > H * .15) | (a > .4) & (a < 1.25) & (y > 3 + 2 * np.sin(a * 9))
    m = (np.abs(q - R) < .9) & (y >= -1) & ~trou
    for (i, j, k), nv in zip(np.argwhere(m), nerv[m]): p = np.array([i, j, k]) + T.lo; P(*p, blanc_ if nv or p[1] < 1 else "white_stained_glass")
    for i in range(3):
        u = _dir(2.1 * i + g + 2.); c = u * R * 1.35; L_ = H * .34; w = _dir(2.1 * i + g + 2. + 1.57)
        for s in np.arange(-L_, L_ + .5, .5):
            for t in np.linspace(0, np.pi, 26):
                r = H * .17 + 1; p = c + w * s + u * np.cos(t) * r + (0, np.sin(t) * r, 0)
                if fbm(p[0], p[1], p[2], 6, 2, g + i) < .24: P(*np.round(p), orange if abs(abs(s) - L_ * .7) < .4 else gris if abs(s) > L_ - .6 else blanc_)
    M = Toile(b); f = np.array([-R * .9, 0, R * .7]); M.trait([f - (0, 3, 0), f + (0, H * .55, 0), f + (H * .10, H * .72, 0), f + (H * .30, H * .62, 0)], [.8, .65, .6, .55]); M.peindre([noir], graine=g)
    for i in range(7):
        c = np.array([R * rng.uniform(-1.4, 1.4), .5, -R * rng.uniform(.9, 1.5)]); u = _dir(rng.uniform(0, TAU)); w = np.cross(u, haut_)
        for s in np.arange(-3.4, 3.5, .5):
            for t in np.arange(-1.6, 1.7, .5): P(*np.round(c + u * s + w * t + (0, .28 * (s + 3.4) * (i % 3 == 0), 0)), "blue_terracotta" if (round(s) + round(t)) % 3 else noir)
    D = Toile(b); D.masses((R * .2, -3.2, R * .3), (R * 1.3, 5.4, R * 1.2)); D.masses((-R * .9, -2.2, -R * .4), (R * .8, 4.2, R * .7)); D.deformer(1.2, 6, g); D.peindre(gam(th, "sable", "roche"), lambda k: .5 + .3 * k.bruit(6), mode="vide", graine=g)

# ---------------------------------------------------------------- ce qui pend d'un plafond (y = 0 : le plafond)
@famille(.42, 62, 6, haut=.05)
def stalactites_bas(b, H, th, rng, g, n=16):
    """Un lustre de glace : des aiguilles de toutes longueurs, serrées au milieu."""
    T = Toile(b)
    for i in range(n): p = _dir(2.4 * i) * H * .085 * np.sqrt(i); l = H * (1 if i == 0 else rng.uniform(.2, .85) * (1 - .5 * i / n)); r = l * .065 + .9; T.trait([p + (0, 3, 0), p - (0, l * .4, 0), p - (0, l, 0)], [r * 1.5, r * .75, .55], t=(0, 1), k=.8)
    T.masses((0, 1, 0), (H * .3 + 2, 2.6, H * .3 + 2)); T.deformer(.5, 3, g, 2, False, 3.); T.peindre(gam(th, "glace", "verre"), lambda c: .05 + .85 * c.t + .2 * c.bruit(4, 1, 4.), grain=.6, graine=g, lueurs=[(th["coeur"][0], .03, lambda c: c.t > .5)])
@famille(.5, 62, 8, haut=.05)
def lustre_bas(b, H, th, rng, g, n=11):
    """Grappe de cristaux la tête en bas."""
    for i in range(n): l = H * (1 if i == 0 else rng.uniform(.3, .75)); q = 0 if i == 0 else rng.uniform(.2, .8); _prisme(b, th, _dir(2.4 * i) * H * .10 * q + (0, 3, 0), _dir(2.4 * i) * q * .8 - haut_, l + 3, l * .085 + 1., 6, rng, g + i)
    T = Toile(b); T.masses((0, 1.5, 0), (H * .22 + 2, 2.8, H * .22 + 2)); T.deformer(1.2, 4, g); T.peindre(th["roche"], lambda c: .4 + .3 * c.bruit(4), mode="vide", graine=g)
@famille(.55, 62, 6, haut=.05)
def rayons_bas(b, H, th, rng, g, n=5):
    """Rayons de ruche pendus : des lames parallèles alvéolées, miel au bord."""
    a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.5708)
    for i in range(n):
        T = Toile(b); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2] - (i - (n - 1) / 2) * (H * .10 + 3.2); L_ = H * rng.uniform(.30, .46); h = H * rng.uniform(.55, 1.) * np.sqrt(np.clip(1 - (s / L_) ** 2, 0, 1)) * (1 + .1 * np.sin(s * .8 + i)); al = np.maximum(np.abs(((s + (np.floor(y / 3) % 2) * 1.5) % 3) - 1.5), np.abs((y % 3) - 1.5)) < .62; T.D[:] = np.where((np.abs(s) < L_) & (y > -h) & (y < 2), np.abs(q) - np.where(al, .55, 1.55), 9); T.T[:] = np.clip(-y / H, 0, 1); T.peindre(gam(th, "cire", "os"), lambda c: .25 + .5 * c.t + .3 * c.bruit(5), graine=g, lueurs=[(th["coeur"][0], .22, lambda c: (c.bruit(6, 4) > .05) & (c.t > .25))])
@famille(.45, 62, 6, haut=.05)
def racines_bas(b, H, th, rng, g, n=9):
    """Racines qui ont percé le plafond et cherchent le sol."""
    T, F = Toile(b), Toile(b); bouts = []
    for i in range(n): p = _dir(2.4 * i) * H * .10 * np.sqrt(i); l = H * rng.uniform(.5, 1.); d = _dir(rng.uniform(0, TAU)) * H * .12; q = T.trait([p + (0, 3, 0), p + d * .4 - (0, l * .35, 0), p - d * .3 - (0, l * .7, 0), p + d * .5 - (0, l, 0)], [H * .035 + 1, H * .024 + .8, H * .016 + .6, .55], t=(0, 1), k=.6); bouts.append(q[-1])
    T.masses((0, 1, 0), (H * .24 + 2, 2.4, H * .24 + 2)); T.deformer(.6, 3, g, etire=4.); T.peindre(th["bois"], lambda c: .3 + .4 * c.t + .3 * c.bruit(3, 1, 5.), graine=g); fils(b, int(H * .9), H * .3, th["fil"], th.get("bout") or th["lueur"], rng, y_min=-H, serre=.4)
