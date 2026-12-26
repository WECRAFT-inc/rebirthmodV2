"""Les géants : de vraies constructions, bloc par bloc, qui se voient de loin et donnent son échelle à un monde. Un géant répond à trois questions :
ce qu'il est, pourquoi il est là, comment on s'en approche (on passe dessous, on y entre ou on y monte). Voir aussi scenes.py, qui les place."""
import numpy as np
from buildkit.assets import famille, _dir, _prisme, _bloc_taille, _racines, _branche, _ramifier, _ecorce, _feuillage, _chapeau, _PROFILS, fils, TAU
from buildkit.bruit import blanc, fbm
from buildkit.toile import Toile
from formes import base_, gam
from roches import peau, spirale, grappes
from fin import brin, poser
Y = np.array([0, 1., 0])
def plan(v): v = np.array(v, float); v[1] = 0; return v / (np.linalg.norm(v) + 1e-9)
def creuser(T, C): T.D = np.maximum(T.D, -C.D)
def eboulis(b, th, rng, g, H, n, r0, r1, t0=.5, t1=1.):
    """Blocs tombés autour, de toutes les tailles : du tabouret à la maison."""
    G_ = Toile(b)
    for i in range(n): s = t0 + (t1 - t0) * rng.random() ** 2.6; _bloc_taille(G_, _dir(rng.uniform(0, TAU)) * rng.uniform(r0, r1) + Y * s * .25, s, rng, faces=9, haut=rng.uniform(.6, 1.1))
    G_.deformer(.4, 4, g + 9, 2, True); peau(G_, th, g + 9, H, .55)
def jeunes(b, th, rng, g, lieux, h0, h1):
    """Jeunes conifères ou touffes posés sur un replat : ils donnent la taille de ce qui les porte."""
    if th.get("semer", .34) < .2: return   # monde sans vie
    T, F = Toile(b), Toile(b)
    for p in lieux:
        h = rng.uniform(h0, h1); T.trait([p - Y, p + Y * h * .9], [.6 + h * .02, .5], t=(0, 1)); n = max(2, int(h / 2.1))
        for k in range(n): q = (k + .8) / n; r = h * .30 * (1.12 - q) + .5; F.masses(p + Y * h * (.22 + .78 * q) + rng.uniform(-.25, .25, 3), (r, h * .10 + .35, r))
    T.peindre(th["bois"], lambda c: .3 + .3 * c.t, mode="vide", graine=g); F.effilocher(.7, g + 4); F.peindre(th["feuille"], lambda c: .30 + .35 * c.ny + .25 * c.t, grain=.7, mode="vide", graine=g)
def replats(b, rng, n, y0, y1, libre=5):
    """Cases d'où l'on voit le ciel, prises au hasard sur ce qui est déjà bâti."""
    a = b.a != 0; h = np.logical_and.reduce([~np.roll(a, -k, 1) for k in range(1, libre + 1)]) & a; i = np.argwhere(h); y = i[:, 1] + b.o[1]; i = i[(y >= y0) & (y <= y1)]
    return [] if not len(i) else [k + np.asarray(b.o) + Y for k in i[rng.choice(len(i), min(n, len(i)), replace=False)]]
def ruban(b, pts, large, blocs, nervure=None, pli=.35, cote=None):
    """Une lame souple : une ligne, une largeur qui varie, un pli en gouttière. blocs : de la base à la pointe."""
    from buildkit.toile import courbe
    p = np.asarray(pts, float); L = np.linalg.norm(np.diff(p, axis=0), axis=1).sum(); n = int(L * 2.6) + 4; c = courbe(p, n); ids = np.array([b.id(q) for q in blocs]); nv = b.id(nervure) if nervure else None; dim = np.array(b.a.shape); w0 = None
    for k in range(n):
        t = k / (n - 1); d = c[min(k + 1, n - 1)] - c[max(k - 1, 0)]; w = cote if cote is not None else np.cross(d, Y); w = w / (np.linalg.norm(w) + 1e-6); w = w if w0 is None or w @ w0 > 0 else -w; w0 = w; up = np.cross(w, d); up /= np.linalg.norm(up) + 1e-6; l = large(t)
        for s in np.arange(-l, l + .01, .45):
            v = np.round(c[k] + w * s + up * abs(s) * pli).astype(int) - b.o
            if (v >= 0).all() and (v < dim).all(): b.a[tuple(v)] = nv if nv is not None and abs(s) < .5 else ids[min(len(ids) - 1, int((t + .10 * ((int(v[0]) * 73 + int(v[1]) * 179 + int(v[2]) * 283) % 97 / 97 - .5)) * len(ids)))]
    return c

# ================================================================ arbres, champignons, herbes
@famille(.33, 9, 8, tenue="bloc", haut=1.06)
def sapin_geant(b, H, th, rng, g):
    """Conifère de vieille forêt : fût large et nu à la base, étages de branches qui retombent puis se relèvent, bouquets d'aiguilles séparés par du vide."""
    T, F, V = Toile(b), Toile(b), Toile(b); r = H * .030 + .75; pen = _dir(rng.uniform(0, TAU)) * H * rng.uniform(0, .045); axe = lambda y: pen * (np.clip(y / H, 0, 1) ** 1.6) + Y * y
    T.trait([axe(-8), axe(0), axe(H * .3), axe(H * .65), axe(H * .99)], [r * 1.35, r * 1.2, r * .92, r * .60, .5], t=(0, 1), k=.6)
    for i in range(int(rng.integers(6, 9))): u = _dir(2.399963 * i + g); l = r * rng.uniform(2.2, 4.2); T.trait([Y * r * rng.uniform(2.6, 4.4) + u * r * .5, u * l * .5 + Y * r * .9, u * l * .85 + Y * .3, u * l * 1.15 - Y * 6], [r * .5, r * .42, r * .30 + .3, .6], t=(.1, 0), k=r * .35)
    y = H * rng.uniform(.17, .24); a = rng.uniform(0, TAU); trou = rng.uniform(0, TAU)
    for i in range(int(4 + H * .10)): q = axe(rng.uniform(H * .06, y)); u = _dir(rng.uniform(0, TAU), rng.uniform(-.25, .1)); T.trait([q, q + u * (r + rng.uniform(1.5, 2 + H * .035))], [max(.55, r * .16), .5], t=(.3, .3))   # chicots morts
    while y < H * .97:
        t = (y - H * .2) / (H * .8); L = H * .25 * np.clip(1.02 - t, .03, 1) ** .92 * (.66 + .34 * min(1, t * 6 + .3)) * rng.uniform(.80, 1.12) + 1.1; n = int(np.clip(L * .40, 3, 8))
        for i in range(n):
            a += TAU / n * rng.uniform(.75, 1.25); l = L * rng.uniform(.62, 1.15) * (1 - .34 * (np.cos(a - trou) > .75))
            if rng.random() < .16 and H > 30: continue
            u = _dir(a); w = np.cross(u, Y); p = axe(y + rng.uniform(-.4, .4)); f = lambda s: p + u * l * s + Y * l * (-.10 * s - .46 * s ** 2 + .24 * s ** 4)
            if l > 3: T.trait([f(0), f(.5), f(1.)], [max(r * .24 * (1 - t), .6), .55, .5], t=(.5, .9))
            m = max(2, int(l / 1.7))
            for k in range(m):
                s = .30 + .72 * (k + .5) / m; q = f(s); z = (.80 + l * .115) * (1.12 - .55 * abs(s - .62)) * rng.uniform(.8, 1.2); F.masses(q, (z, z * .34 + .25, z))
                if l > 5:
                    for e in (-1, 1): F.masses(q + w * e * z * 1.15 - Y * z * .42, (z * .66, z * .30 + .2, z * .66))
                    if k % 2: F.masses(q - Y * z * .85, (z * .46, z * .62, z * .46))
        y += max(2.2, H * .036 * (1.25 - .7 * t) + .9) * rng.uniform(.8, 1.25)
    F.masses(axe(H * .985), (1., 2.4, 1.)); F.masses(axe(H * .95), (1.5, 1.4, 1.5))
    if H >= 48: u = _dir(g * 1.7); V.masses(u * r * .9 + Y * r * .8, (r * .72, r * 1.25, r * .72)); V.masses(Y * r * .7, (r * .66, r * 1.0, r * .66)); creuser(T, V)
    _ecorce(T, b, th, g, H, mousse=.45); F.effilocher(.7, g + 6); F.peindre(th["feuille"], lambda c: .20 + .30 * c.ny + .26 * np.clip(np.hypot(c.x - pen[0] * (c.y / H) ** 1.6, c.z - pen[2] * (c.y / H) ** 1.6) / (H * .2), 0, 1) + .16 * c.y / H + .20 * c.bruit(8, 2), grain=.8, mode="vide", graine=g)
    if H >= 48: poser(b, Y * 1., th["lueur"])
    fils(b, int(H * .5), H * .07, th["fil"], th.get("bout"), rng, th["feuille"], y_min=int(H * .12), serre=.5)

@famille(.70, 10, 10, tenue="bloc", haut=1.24)
def arbre_monde(b, H, th, rng, g):
    """L'arbre d'où part le reste : des racines en arcs-boutants sous lesquelles passe une rivière, un fût torsadé creux, des étages de couronnes comme
    des îles. Des consoles de champignons font le tour du tronc en montant : c'est l'escalier."""
    T, F, V, C, N = (Toile(b) for _ in range(5)); R = H * .062 + 1; x, y, z = T.xyz(); ht = H * .54; pen = _dir(rng.uniform(0, TAU)) * H * rng.uniform(.02, .06); t = np.clip(y / ht, 0, 1); cx, cz = pen[0] * t ** 1.5, pen[2] * t ** 1.5; a = np.arctan2(z - cz, x - cx); s_ = rng.choice([-1, 1]); n = int(rng.integers(5, 8))
    ray = R * (1.05 - .38 * t + 1.15 * np.exp(-np.clip(y, 0, 1e3) / (H * .055)) + .16 * t ** 6) * (1 + .17 * np.cos(n * (a + s_ * t * 2.4) + g) + .06 * np.cos(2 * n * a + t * 9)); T.D[:] = np.maximum(np.hypot(x - cx, z - cz) - ray, np.maximum(y - ht, -8 - y)); T.T[:] = t * .6
    axe = lambda q: pen * (max(q, 0) ** 1.5) + Y * q * ht
    for i in range(n):   # arcs-boutants : on passe dessous
        u = _dir(TAU * i / n + rng.uniform(-.22, .22) + g); l = H * rng.uniform(.34, .56); h = H * rng.uniform(.13, .22); w = np.cross(u, Y) * l * rng.uniform(-.25, .25); r = R * rng.uniform(.34, .48); P = [axe(.30) + u * R * .5, u * l * .28 + Y * h * 1.15, u * l * .60 + w * .6 + Y * h * .85, u * l * .86 + w + Y * h * .22, u * l + w * 1.2 - Y * 8]; T.trait(P, [r * 1.35, r, r * .78, r * .7, r * .55], t=(.3, .05), k=R * .35, n=34)
        for k in range(2): v = _dir(TAU * i / n + g + (k - .5) * 1.1); p = P[2] * (.75 + .2 * k); T.trait([p, p + v * l * .16 + Y * h * .1, p + v * l * .30 - Y * p[1] * .7, p + v * l * .34 - Y * (p[1] + 8)], [r * .6, r * .5, r * .42, r * .34], t=(.2, .05), k=1.)
    bouts = []
    for i in range(int(rng.integers(8, 12))):   # maîtresses branches, puis les couronnes
        q = .62 + .40 * (i + 1) / 12; u = _dir(2.399963 * i + g, rng.uniform(.10, .42)); l = H * rng.uniform(.19, .31) * (1.2 - .45 * (i / 12)); bouts += _ramifier(T, axe(min(q, 1.)), u / np.linalg.norm(u), l, R * .46, 2, rng, .30, .70)
    bouts += _ramifier(T, axe(1.), np.array([.1, 1., 0]) / 1.005, H * .16, R * .6, 2, rng, .4, .75)
    for c, f, l in bouts: F.houppe(c + f + Y, H * rng.uniform(.055, .088) + 1.2, rng.uniform(.34, .48), rng, 9)
    V.trait([axe(-.02), axe(.35), axe(.72)], [R * .72, R * .52, R * .40]); u = _dir(g * 2.1); V.masses(u * R * 1.5 + Y * H * .045, (R * .9, H * .075, R * .9))
    for q in (.30, .46, .60): v = _dir(g + q * 23); V.masses(axe(q) + v * R * .8, (R * .5, R * .75, R * .5))   # le cœur est creux, percé de fenêtres
    creuser(T, V); m = int(ht * .97); E_ = Toile(b)
    for k in range(1, m):   # l'escalier de consoles : un bloc de montée par marche, et de la place au-dessus de la tête
        q = k / ht; an = g + s_ * k * (2.5 / (R * 1.35)); e = R * (1.05 - .38 * q + 1.15 * np.exp(-k / (H * .055))) + .6; p = axe(q) + _dir(an) * (e + .9); C.masses(p, (1.9, .62, 1.9)); E_.masses(p + Y * 2.4, (1.75, 1.9, 1.75))
    creuser(T, E_); creuser(F, E_)
    N.trait([axe(q) + _dir(g + 1. + q * 5) * R * .45 for q in np.linspace(0, .62, 9)], [.7, .6], t=(0, 1), n=60)
    _ecorce(T, b, th, g, H, mousse=.6); N.peindre(gam(th, "seve", "lueur") if isinstance(gam(th, "seve", "lueur"), list) else [th["lueur"]], lambda c: c.t, mode="vide", graine=g); C.peindre(th["chapeau"], lambda c: .35 + .5 * c.t, graine=g); _feuillage(F, th, g, lueur=.006); lib = E_.D <= 0; b.a[lib & (C.D > 0)] = 0
    gu = th.get("guirlande") or th["filaments"]
    for i in range(int(5 + H * .08)):
        c = bouts[int(rng.integers(len(bouts)))][0]; w = [q for q, _, _ in bouts if np.linalg.norm((q - c) * (1, 0, 1)) > H * .18]
        if w: e = min(w, key=lambda q: np.linalg.norm(q - c)); zz = H * rng.uniform(.10, .18); brin(b, [c - Y * 2, (c * 3 + e) / 4 - Y * zz * .8, (c + e) / 2 - Y * zz, (c + e * 3) / 4 - Y * zz * .8, e - Y * 2], gu[i % len(gu)])
    fils(b, int(H * 2.2), H * .22, th["fil"], th.get("bout"), rng, th["feuille"], y_min=int(H * .28), serre=.6); eboulis(b, th, rng, g, H, 14, R * 2.4, H * .55, .8, H * .035)

@famille(.60, 7, 6, tenue="sol", haut=.40)
def tronc_abattu(b, H, th, rng, g):
    """Un géant couché : H est sa longueur. Le fût est creux et ouvert, on le traverse ; au bout, la galette de racines arrachée reste debout. Une seconde
    forêt pousse dessus."""
    T, V, C, S = (Toile(b) for _ in range(4)); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); R = H * .070 + 1.2; L = H * .5; k = rng.uniform(-.10, .10) * H; ax = lambda s: u * L * s + w * k * (1 - s * s) + Y * (R * .62 + R * .35 * np.clip(-s, 0, 1) + .03 * H * np.sin(s * 3 + g))
    T.trait([ax(s) for s in np.linspace(-1, .98, 9)], [R * 1.25, R * 1.06, R, R * .92, R * .84, R * .78], t=(0, 1), n=60)
    for i in range(int(8 + H * .10)):   # galette de racines
        q = _dir(TAU * i / 9 + rng.uniform(-.3, .3)); v = w * q[0] + Y * q[2]; l = R * rng.uniform(1.5, 2.9); p = ax(-1.) - u * R * .2; T.trait([p, p + v * l * .55 - u * R * rng.uniform(.0, .5), p + v * l - u * R * rng.uniform(-.2, 1.1) + w * rng.uniform(-1, 1) * R * .4], [R * .42, R * .26, .6], t=(.1, 0), k=1.)
    S.masses(ax(-1.) - u * R * .1, (R * 1.15, R * 1.35, R * 1.15)); S.deformer(1.2, 4, g + 3)
    for i in range(int(rng.integers(3, 7))): s = rng.uniform(-.4, .8); v = _dir(rng.uniform(0, TAU)); d = w * v[0] + Y * abs(v[2]) + u * .5; p = ax(s); T.trait([p, p + d * R * rng.uniform(1.6, 3.4)], [R * .26, max(.6, R * .14)], t=(.3, .5), k=.8)   # moignons de branches
    V.trait([ax(s) for s in np.linspace(-.80, 1.1, 8)], [R * .55, R * .74, R * .72, R * .62], n=60)
    for i in range(int(2 + H * .025)): s = rng.uniform(-.6, .75); V.masses(ax(s) + (Y * .8 + w * rng.choice([-1, 1]) * rng.uniform(.0, .7)) * R, (R * rng.uniform(.5, .9), R * .8, R * rng.uniform(.45, .7)))   # trous de lumière
    creuser(T, V); fx, fy, fz = T.xyz(); s = ((fx * u[0] + fz * u[2]) / L); T.D = np.maximum(T.D, (s - .93 - .10 * fbm(fx * .9, fy * .9, fz * .9, 3.4, 2, g)) * L * .8)   # cassure en échardes
    _ecorce(T, b, th, g, H, mousse=.92); S.peindre([*th["mousse"][:1], *th["bois"][:2]], lambda c: .8 - .5 * c.t + .2 * c.bruit(3), mode="vide", graine=g)
    for i in range(int(4 + H * .12)): s = rng.uniform(-.8, .9); e = rng.choice([-1, 1]); p = ax(s) + w * e * R * (.95 - .2 * s) + Y * rng.uniform(-.3, .5) * R; C.masses(p, (1.1 + H * .012, .55, 1.1 + H * .012))
    C.peindre(th["chapeau"], lambda c: .3 + .6 * c.t, mode="vide", graine=g); L_ = replats(b, rng, int(3 + H * .07), R * 1.2, R * 2.1); jeunes(b, th, rng, g, L_, 4, 5 + H * .07)
    fils(b, int(H * .8), R * .9, th["fil"], th.get("bout"), rng, y_min=2, serre=.4)

@famille(1.05, 7, 8, tenue="sol", haut=1.2)
def souche_geante(b, H, th, rng, g):
    """Ce qui reste d'un arbre plus grand que tous les autres : un cirque de bois aux bords déchirés, des racines comme des collines, une clairière dedans."""
    T, V, C = Toile(b), Toile(b), Toile(b); R = H * .62; x, y, z = T.xyz(); a = np.arctan2(z, x); q = np.hypot(x, z); n = int(rng.integers(7, 11)); bord = H * (.62 + .22 * np.sin(3 * a + g) + .16 * np.sin(7 * a + 2 * g) + .20 * fbm(np.cos(a) * 9, 0 * a, np.sin(a) * 9, 3, 2, g)); br = _dir(g * 1.3); an = np.arctan2(br[2], br[0]); da = np.abs((a - an + np.pi) % TAU - np.pi); bord = np.where(da < .34, np.minimum(bord, 1.5 + 9 * np.clip(da - .20, 0, 1) * H * .12), bord)
    ray = R * (.92 + .55 * np.exp(-np.clip(y, 0, 1e3) / (H * .16))) * (1 + .13 * np.cos(n * a + g)); T.D[:] = np.maximum(np.maximum(q - ray, y - bord), -6 - y); T.T[:] = np.clip(y / H, 0, 1) * .8
    for i in range(n): u = _dir(TAU * i / n - g / n + rng.uniform(-.1, .1)); l = R * rng.uniform(.55, .95); T.trait([u * R * .85 + Y * H * .34, u * (R + l * .4) + Y * H * .15, u * (R + l) - Y * 5], [H * .15, H * .11, H * .06], t=(.15, 0), k=1.5)
    V.D[:] = np.maximum(q - R * (.74 + .06 * np.sin(5 * a + g)), 1.4 + .9 * fbm(x, 0 * y, z, 7, 2, g) - y); creuser(T, V); _ecorce(T, b, th, g, H, mousse=.75)
    m = b.masque(*[e for e in b.etats if e not in ("air",)]); i = np.argwhere(m & (q < R * .72) & (y > 0) & (y < 4)); mo = th["mousse"]
    for k in i: b.a[tuple(k)] = b.id(mo[int(blanc(*(int(v) for v in k), 3) * len(mo)) % len(mo)])
    L_ = [p for p in replats(b, rng, 60, 0, 5, 8) if np.hypot(p[0], p[2]) < R * .62][: int(3 + H * .12)]; jeunes(b, th, rng, g, L_, H * .14, H * .42)
    for i in range(int(6 + H * .3)): v = _dir(rng.uniform(0, TAU)); C.masses(v * R * rng.choice([.80, 1.04]) + Y * rng.uniform(.1, .5) * H, (1.2 + H * .02, .55, 1.2 + H * .02))
    C.peindre(th["chapeau"], lambda c: .3 + .6 * c.t, mode="vide", graine=g, lueurs=[(th["lueur"], .5, lambda c: c.t < .15)]); fils(b, int(H * 2), H * .25, th["fil"], th.get("bout"), rng, y_min=3, serre=.4)

@famille(.50, 7, 8, tenue="bloc", haut=1.12)
def brins_geants(b, H, th, rng, g):
    """Une touffe d'herbe à l'échelle d'une forêt : des lames en gouttière, larges comme des portes, qui ploient ; des épis lourds au-dessus."""
    n = int(rng.integers(15, 22)); ve = th.get("charnu") or th["feuille"]; ve = [q for q in ve if "vif" not in q]; ep = th.get("epi") or th["petale"]; K, S = Toile(b), Toile(b); w0 = H * .021 + .7
    for i in range(n):
        h = H * (1. if i == 0 else rng.uniform(.42, .92)); u = _dir(2.399963 * i + g); o = u * H * .052 * np.sqrt(i); c = rng.uniform(.10, .46) * (i > 0) + .06; p = [o - Y * 6, o + Y * h * .30 + u * h * c * .10, o + Y * h * .66 + u * h * c * .42, o + Y * h * (.97 - c * .42) + u * h * c * 1.05]
        if c > .30: p.append(o + Y * h * (.80 - c * .75) + u * h * c * 1.55)
        w = w0 * rng.uniform(.75, 1.2) * (h / H) ** .5; epi = i % 5 == 0 and h > H * .5
        if epi:   # hampe et épi
            s = S.trait(p[:4], [w0 * .75, w0 * .55, w0 * .42, .6], t=(0, 1)); q, d = s[-1], u * .55 + Y * .15
            for k in range(int(6 + H * .16)): t = k / (6 + H * .16); e = q - (s[-1] - s[-6]) * (1 - t) * 1.2 + d * H * .13 * t ** 1.3 - Y * H * .10 * t ** 2; v = _dir(k * 2.4) * (1.1 + H * .016) * (1 - .55 * t); K.masses(e + v, (.75 + H * .010, 1.2 + H * .018, .75 + H * .010))
        else: ruban(b, p, lambda t, w=w: w * (1.05 - .35 * t) * min(1, (1.02 - t) * 4) + .1, ve[: max(3, len(ve))], None, .30)
        if rng.random() < .5: v = _dir(rng.uniform(0, TAU)); q = o + Y * h * .16; ruban(b, [q, q + v * h * .12 + Y * h * .10, q + v * h * .26 + Y * h * .02, q + v * h * .33 - Y * h * .10], lambda t, w=w: w * .75 * min(1, (1.03 - t) * 3), ve)
    S.peindre(ve, lambda c: .15 + .7 * c.t, mode="remplacer", graine=g); K.peindre(ep, lambda c: .25 + .55 * c.t + .2 * c.bruit(4), mode="remplacer", graine=g); P = Toile(b); P.masses((0, -1, 0), (H * .26 + 1, 2.4, H * .26 + 1)); P.deformer(.8, 4, g); P.peindre(th["mousse"], lambda c: c.bruit(4) + .5, mode="vide", graine=g)

@famille(.50, 8, 8, tenue="bloc", haut=1.12)
def mat_voile(b, H, th, rng, g):
    """Plante-navire : des flotteurs pleins de gaz, un mât, des feuilles tendues comme des voiles. C'est elle que le vent pousse, et le pays avec."""
    T, B_, N = Toile(b), Toile(b), Toile(b); r = H * .020 + .8; pen = _dir(g) * H * .04; m = lambda q: pen * q ** 2 + Y * q * H; T.trait([m(0) - Y * 7, m(.3), m(.7), m(1.)], [r * 1.6, r * 1.15, r * .8, .55], t=(0, 1)); vl = th.get("charnu") or th["feuille"]
    for i in range(6): u = _dir(TAU * i / 6 + g); d = H * rng.uniform(.13, .21); T.trait([m(.10), u * d * .6 + Y * H * .055, u * d + Y * .5], [r * .8, r * .55, r * .5], t=(.1, 0), k=1.); q = H * rng.uniform(.055, .085) + 1; B_.masses(u * d - Y * q * .15, (q, q * .85, q)); N.masses(u * d - Y * q * .1, q * .5)
    a0 = rng.uniform(0, TAU); nv = 3 + (H > 50) + (H > 75)
    for i in range(nv):   # voiles : un triangle cintré, bordé d'une nervure
        q0 = .20 + .62 * i / nv; h = H * rng.uniform(.24, .33) * (1.15 - .35 * i / nv); u = _dir(a0 + (i % 2) * np.pi + rng.uniform(-.25, .25)); w = np.cross(u, Y); l = h * rng.uniform(.95, 1.25); A, D, E = m(min(.98, q0 + h / H)), m(q0), m(q0) + u * l - Y * h * .10
        for s in np.linspace(0, 1, int(h * 2.2)):
            P, L = A * (1 - s) + D * s, A * (1 - s) + E * s
            for v in np.linspace(0, 1, int(l * 2.2)): p = P * (1 - v) + L * v + w * np.sin(np.pi * v) * np.sin(np.pi * min(1, s * 1.1)) * l * .16; k = np.round(p).astype(int) - b.o; e = min(len(vl) - 1, int((.15 + .7 * v + .10 * np.sin(s * 40)) * len(vl))); (k >= 0).all() and (k < np.array(b.a.shape)).all() and b.a.__setitem__(tuple(k), b.id(vl[e]))
        T.trait([A, (A + E) / 2 + w * l * .05, E], [.7, .7, .6], t=(.4, .9)); T.trait([D, (D + E) / 2 + w * l * .20 - Y, E], [.8, .7, .6], t=(.4, .9)); brin(b, [E, (E + m(.12)) / 2 - Y * H * .03, m(.10) + u * 2], th["ramille"][0])
    T.deformer(.4, 3, g, etire=4); T.peindre(th["bois"], lambda c: .3 + .5 * c.t + .2 * c.bruit(3, 1, 4.), graine=g); B_.peindre(th["verre"], lambda c: .2 + .7 * c.t, mode="vide", graine=g, creux=1.3); N.peindre([th["lueur"]], mode="vide", graine=g); fils(b, int(H * .7), H * .10, th["fil"], th.get("bout"), rng, y_min=3)

# ================================================================ ce qui flotte, et pourquoi
def _vessies(b, th, rng, g, cs, ancres, r):
    """Des outres pleines de gaz : peau translucide, nervures, lumière dedans. Leurs racines descendent s'agripper aux ancres."""
    B_, N, V = Toile(b), Toile(b), Toile(b)
    for i, (c, R) in enumerate(cs):
        B_.masses(c, (R, R * 1.12, R)); N.masses(c - Y * R * .15, R * .42); n = 7
        for k in range(n):
            f = _dir(TAU * k / n + g + i); P = [c + f * R * np.sin(p) * 1.02 + Y * R * 1.14 * np.cos(p) for p in np.linspace(.12, 2.75, 9)]; e = min(ancres, key=lambda q: np.linalg.norm(q - P[-1]) + rng.uniform(0, R)) if len(ancres) else c - Y * R * 3; V.trait([*P, (P[-1] * 2 + e) / 3 + rng.normal(size=3) * R * .08, (P[-1] + 2 * e) / 3 + rng.normal(size=3) * R * .08, e], [.55, .75, .8, r * .6, r * .8, r * .8, r * .7], t=(0, 1), n=60)
    B_.peindre(th["verre"], lambda c: .10 + .75 * c.t + .15 * c.bruit(6), mode="vide", graine=g, creux=1.35); N.peindre(th.get("coeur") or [th["lueur"]], lambda c: .5 + .5 * c.bruit(3), mode="vide", graine=g); V.peindre(th["bois"], lambda c: .25 + .5 * c.t + .2 * c.bruit(4), graine=g)
@famille(.46, 5, 8, tenue="bloc", haut=1.10)
def porteuse(b, H, th, rng, g):
    """Une algue de l'air : ses outres d'hydrogène montent, ses racines n'ont pas lâché la roche où elle a germé. Elle l'a emportée. Une amarre la retient
    au sol ; on y grimpe."""
    I, V = Toile(b), Toile(b); R = H * rng.uniform(.17, .22); y0 = H * rng.uniform(.40, .48); x, y, z = I.xyz(); q = np.hypot(x, z) / R + .22 * fbm(x, 0 * y, z, R * .8, 2, g); dessus = y0 + 1.6 * fbm(x, 0 * y, z, 9, 2, g + 1); fond = y0 - R * 1.35 * np.clip(1 - q, 0, 1) ** .72 * (1 + .55 * fbm(x, 0 * y, z, R * .38, 3, g + 2)) - 1; I.D[:] = np.maximum(np.maximum(y - dessus, fond - y), (q - 1) * R * .5); I.T[:] = np.clip((y - fond) / (dessus - fond + 1e-3), 0, 1)
    peau(I, th, g, H, 1., gam(th, "strates", "roche"), .35, 3.); a0 = rng.uniform(0, TAU); an = [_dir(a0 + k * .7) * R * rng.uniform(.62, .98) + Y * (y0 - R * rng.uniform(.05, .35)) for k in range(9)]; an += [_dir(a0 + k * 1.1 + .3) * R * .3 + Y * (y0 - R * 1.0) for k in range(5)]
    ac = a0 + .9; u, w = _dir(ac), _dir(ac + 1.57); pl = b.a != 0; o = np.asarray(b.o); bord = next((r for r in np.arange(R * 1.5, 2, -.5) if any(pl[tuple(np.round(u * r + Y * yy - o).astype(int))] for yy in range(int(y0) - 3, int(y0) + 3))), R)   # l'acces : une encoche au bord, une racine en arceau, une liane jusqu'au sol
    en, lo = Toile(b), np.round(u * (bord + 1.6)).astype(int); en.masses(u * (bord - .6) + Y * (y0 + .6), (3., 3.4, 3.)); b.a[en.D <= 0] = 0; [V.trait([u * (bord - 4) + w * e * 4.4 + Y * (y0 - 2), u * (bord - .5) + w * e * 3.4 + Y * (y0 + 2.6), lo + Y * (y0 + 4.2)], [1.2, 1.05, .95], t=(.6, .8), n=18) for e in (-1, 1)]; acces = lo
    n = int(rng.integers(3, 6)); cs = []
    for k in range(n): r = H * rng.uniform(.085, .13) * (1.25 if k == 0 else 1); d = 0 if k == 0 else R * rng.uniform(.75, 1.15); cs.append((_dir(a0 + 2.1 * k) * d + Y * (H * .97 - r * 1.15 - (0 if k == 0 else H * rng.uniform(.05, .16))), r))
    _vessies(b, th, rng, g, cs, an, H * .012 + .7); V.trait([Y * (y0 - R * 1.1), _dir(a0) * R * .3 + Y * y0 * .45, _dir(a0 + 2) * R * .15 + Y * y0 * .15, -Y * 5], [1.6, 1.1, 1.2, 2.2], t=(.8, 0), n=40)   # l'amarre
    for k in range(5): f = _dir(a0 + k * 1.26); V.trait([Y * 4, f * H * .05 + Y * 2, f * H * .10 - Y * 5], [1.1, .9, .8], t=(0, 0))
    V.peindre(th["bois"], lambda c: .2 + .4 * c.t + .2 * c.bruit(3), mode="vide", graine=g); L_ = [p for p in replats(b, rng, 40, y0 - 3, y0 + 4, 7) if np.hypot(p[0], p[2]) < R * .8][: int(3 + H * .05)]; jeunes(b, th, rng, g, L_, H * .06, H * .15); fils(b, int(H * 1.6), H * .20, th["fil"], th.get("bout"), rng, y_min=int(y0 * .45), serre=.3)
    li = b.id((th["fil"][0] if isinstance(th["fil"], (list, tuple)) else th["fil"])) if th.get("fil") else 0; X, Z_ = acces[0] - b.o[0], acces[2] - b.o[2]; col = np.nonzero(b.a[X, int(y0) + 1 - b.o[1]:, Z_])[0]
    if li and len(col):
        for yy in range(-b.o[1], int(y0) + 1 - b.o[1] + int(col[0])): b.a[X, yy, Z_] = li
@famille(.62, 6, 8, tenue="bloc", haut=1.10)
def flotteur(b, H, th, rng, g):
    """La même algue, vue du dos de son île : ses racines enserrent le sol, ses outres tirent vers le haut. C'est elle qui porte."""
    T = Toile(b); n = int(rng.integers(3, 6)); a0 = rng.uniform(0, TAU); an = []
    for k in range(9): u = _dir(a0 + k * .7); l = H * rng.uniform(.28, .52); w = np.cross(u, Y) * l * rng.uniform(-.3, .3); T.trait([Y * H * .08, u * l * .4 + Y * H * .05, u * l * .75 + w + Y * 1.0, u * l + w * 1.4 - Y * 5], [H * .035 + .6, H * .026 + .6, H * .02 + .6, .8], t=(.2, 0), k=1.); an.append(u * l * rng.uniform(.2, .6) + Y * H * .04)
    T.masses((0, H * .03, 0), (H * .13, H * .08, H * .13)); T.deformer(.6, 3.5, g); T.peindre(th["bois"], lambda c: .35 + .3 * c.ny + .3 * c.bruit(4), graine=g, lueurs=[(th["mousse"][0], .7, lambda c: (c.ny > .4) & (c.bruit(5, 4) > 0))]); cs = [(_dir(a0 + 2.2 * k) * H * (.0 if k == 0 else rng.uniform(.20, .32)) + Y * H * ((.97 if k == 0 else rng.uniform(.62, .86)) - .17), H * (.165 if k == 0 else rng.uniform(.09, .13))) for k in range(n)]; _vessies(b, th, rng, g, cs, an, H * .014 + .6); fils(b, int(H * 1.2), H * .16, th["fil"], th.get("bout"), rng, y_min=4)

# ================================================================ roche, glace, feu
@famille(.80, 10, 8, tenue="sol", haut=1.12)
def bastion(b, H, th, rng, g):
    """Un massif : des piliers accolés de hauteurs inégales, des vires où pousse une forêt, des fissures, une cheminée par où l'on passe, et au pied un
    chaos de blocs de toutes les tailles."""
    T, V = Toile(b), Toile(b); x, y, z = T.xyz(); T.D[:] = 99; n = int(rng.integers(6, 10)); a0 = rng.uniform(0, TAU); et = th.get("strates") or th["roche"]
    for i in range(n):
        q = 0 if i == 0 else rng.uniform(.18, .52); c = _dir(a0 + 2.399963 * i) * H * q; h = H * (1. if i == 0 else rng.uniform(.34, .88) * (1.05 - q * .7)); r = H * rng.uniform(.13, .22) * (1.25 if i == 0 else 1); an = rng.uniform(0, TAU); u, w = np.cos(an), np.sin(an); X, Z_ = (x - c[0]) * u + (z - c[2]) * w, -(x - c[0]) * w + (z - c[2]) * u; k = rng.uniform(.75, 1.3); m = rng.uniform(2.6, 4.2)
        d = (np.abs(X / k) ** m + np.abs(Z_ * k) ** m) ** (1 / m); e = y / h * rng.uniform(3.2, 5.5) + rng.uniform(0, 1); f = e - np.floor(e); prof = 1.34 - .52 * np.clip(y / h, 0, 1) ** .8 - .085 * np.floor(e) / 4 + .13 * f ** 5 + .30 * np.exp(-np.clip(y, 0, 1e3) / (H * .07)); T.D = np.minimum(T.D, np.maximum(d - r * prof, y - h * (1 + .05 * np.sin(X * .35 + i)) - .12 * X * rng.choice([-1, 1])))
    fis = np.abs(fbm(x, y * .16, z, H * .26 + 3, 2, g + 5)); T.D = np.maximum(T.D, np.where(fis < .055, (.055 - fis) * 26, -9)); T.deformer(1.5, 6.5, g, 3, True, 2.4); T.deformer(.6, 2.6, g + 1, 1); p = _dir(a0 + 1.2)
    if H > 26: V.trait([-p * H * .7 + Y * 2, Y * 3.5 + _dir(a0 + 3) * H * .06, p * H * .7 + Y * 2], [3.4, 2.6, 3.4], n=30); V.trait([Y * 3, Y * H * .42 + _dir(a0) * H * .05], [2.4, 1.2]); creuser(T, V)   # la traversée
    ga = list(et) if len(et) > 3 else list(th["roche"]); T.peindre(ga, lambda c: .30 * c.bruit(H * .16 + 5, 1, 2.6) + .5 + .16 * c.ny + .10 * c.bruit(3.4, 2, 3.), grain=.55, graine=g, lueurs=[(th["mousse"][k % len(th["mousse"])], .93, lambda c, k=k: (c.ny > .45) & (c.bruit(6, 20 + k) > -.05)) for k in range(min(3, len(th["mousse"])))])
    if th.get("semer", .3) > .2 or "arbres" in th: jeunes(b, th, rng, g, replats(b, rng, int(4 + H * .16), H * .10, H * .98, 7), 3 + H * .03, 6 + H * .11); fils(b, int(H * 1.6), H * .16, th["fil"], th.get("bout"), rng, y_min=4, serre=.5)
    eboulis(b, th, rng, g, H, int(10 + H * .35), H * .42, H * .76, .6, 1.6 + H * .075)

@famille(.98, 9, 8, tenue="sol", haut=1.1)
def abri(b, H, th, rng, g):
    """Une grotte de lumière : une coque de roche, une bouche haute comme une cathédrale, un puits de jour, des racines et des cristaux au plafond."""
    T, V, S = Toile(b), Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); T.masses(-u * H * .10 + Y * H * .08, (H * .84, H * .80, H * .70)); T.masses([-u * H * .34 + w * H * .34 + Y * H * .30, -u * H * .16 - w * H * .42 + Y * H * .18, u * H * .25 + w * H * .50 + Y * H * .05], H * np.array([[.44], [.40], [.34]]), 4.); T.deformer(H * .11, H * .34, g, 3); T.D = np.maximum(T.D, (T.xyz()[1] - H * (.80 + .16 * fbm(T.xyz()[0], 0 * T.xyz()[1], T.xyz()[2], H * .5, 2, g + 5))) * .8); T.deformer(1.8, 6, g + 1, 3, True, 1.8)
    V.masses(u * H * .10 + Y * H * .14, (H * .60, H * .54, H * .54)); V.masses(u * H * .62 + Y * H * .10, (H * .42, H * .46, H * .36)); V.trait([-u * H * .22 + Y * H * .4, -u * H * .26 + Y * H * 1.1], [H * .10, H * .13]); V.D = np.maximum(V.D, 1. - T.xyz()[1] + 1.2 * fbm(T.xyz()[0], 0 * T.xyz()[1], T.xyz()[2], 9, 2, g)); V.deformer(1.2, 6, g + 2); creuser(T, V); vd = V.D
    peau(T, th, g, H, .9, gam(th, "strates", "roche"), .4, 3.4); hang = [p for p in np.argwhere((b.a != 0) & (np.roll(b.a, 1, 1) == 0) & (np.roll(b.a, 4, 1) == 0))]; rng.shuffle(hang)
    for k in hang[: int(8 + H * .5)]:
        p = k + np.asarray(b.o)
        if p[1] > H * .25: l = H * rng.uniform(.04, .16); S.trait([p + Y, p - Y * l], [H * .018 + .5, .45], t=(1, 0))
    S.peindre(th["roche"], lambda c: .3 + .4 * c.t, graine=g); grappes(b, th, rng, .012); fils(b, int(H * 3), H * .25, th["fil"], th.get("bout"), rng, y_min=4, serre=.3); jeunes(b, th, rng, g, replats(b, rng, int(5 + H * .1), H * .3, H * 1.1, 6), 4, 5 + H * .12); eboulis(b, th, rng, g, H, int(8 + H * .2), H * .6, H * .92, .6, 1.2 + H * .05)

@famille(1.12, 6, 8, tenue="sol", haut=1.15)
def volcan(b, H, th, rng, g):
    """Un cône à l'échelle du promeneur : coulées en cordes, cratère où la lave respire, bouche latérale."""
    T, V, L = Toile(b), Toile(b), Toile(b); x, y, z = T.xyz(); a = np.arctan2(z, x); q = np.hypot(x, z); R = H * 1.02; rc = H * .20; pr = H * np.clip((R - q) / (R - rc), 0, 1) ** 1.55 * (1 + .07 * np.sin(5 * a + g) + .05 * np.sin(11 * a)) + 1.6 * fbm(x, 0 * y, z, 9, 3, g) + H * .06 * np.abs(np.sin(9 * a + 3 * fbm(x, 0 * y, z, 20, 2, g))) * np.clip(1 - q / R, 0, 1); cr = np.where(q < rc * 1.05, H * (.70 + .30 * (q / rc) ** 2.5), 1e3); br = _dir(g * 1.9); an = np.arctan2(br[2], br[0]); da = np.abs((a - an + np.pi) % TAU - np.pi); cr = np.where((da < .30) & (q < rc * 1.9), np.minimum(cr, H * .74), cr); h = np.minimum(pr, cr); T.D[:] = np.maximum(y - h, -5 - y); T.T[:] = np.clip(y / H, 0, 1); T.deformer(.9, 5, g, 2, True)
    peau(T, th, g, H, .15, gam(th, "strates", "roche"), .25, 4.); f = th.get("feu") or ["minecraft:magma_block", "minecraft:magma_block", "minecraft:shroomlight"]; lave = th.get("lave", "minecraft:lava"); idx = b.id(lave); c = (q < rc * .95) & (y <= H * .725) & (y > H * .5) & (b.a == 0); b.a[c] = idx
    for k in range(3):
        t0 = an if k == 0 else an + rng.uniform(.9, 5.4); s = np.linspace(rc * (1.0 if k == 0 else 1.5), R * rng.uniform(.8, 1.0), 60); ang = t0 + .22 * np.sin(s * .10 + k) * np.linspace(.2, 1, 60)
        for r_, t in zip(s, ang):
            for d in np.arange(-1.6 - .02 * r_, 1.7 + .02 * r_, .6):
                X, Z_ = int(round(r_ * np.cos(t) - d * np.sin(t))) - b.o[0], int(round(r_ * np.sin(t) + d * np.cos(t))) - b.o[2]
                if 0 <= X < b.a.shape[0] and 0 <= Z_ < b.a.shape[2]:
                    j = np.nonzero(b.a[X, :, Z_])[0]
                    if len(j) and b.a[X, j[-1], Z_] != idx: b.a[X, j[-1], Z_] = b.id(f[int(blanc(X, k, Z_, g) * len(f)) % len(f)]) if abs(d) < 1.3 + .012 * r_ else b.id(th["roche"][0])
    eboulis(b, th, rng, g, H, int(6 + H * .15), H * .55, H * 1.02, .6, 1.4 + H * .03)

@famille(1.20, 6, 8, tenue="sol", haut=1.15)
def vasques_geantes(b, H, th, rng, g):
    """Une montagne d'eau : la source a bâti sa propre colline, vasque après vasque, chacune pleine à ras bord."""
    x, z = np.meshgrid(np.arange(b.a.shape[0]) + b.o[0], np.arange(b.a.shape[2]) + b.o[2], indexing="ij"); x, z = x.astype(float), z.astype(float); a = np.arctan2(z, x); q = np.hypot(x, z); n0 = lambda e, k: fbm(x, 0 * x, z, e, 2, g + k); R = H * 1.12 * (1 + .14 * np.sin(3 * a + g) + .5 * n0(H * .5, 1) * .3); h = H * np.clip(1 - q / R, 0, 1) ** .92 * (1 + .25 * n0(H * .45, 2)); s = max(2.6, H / 8.5); e = h / s + .30 * n0(7, 3) + .20 * np.abs(np.sin(a * 9 + 2 * n0(12, 4))); f = np.floor(e); r = e - f; bord = (r < .20) & (h > 1); eau = (r >= .30) & (f >= 1) & (h > 1.2); sol = np.round(f * s + np.where(bord, .6, 0)).astype(int); sol[h <= .4] = -9; oy = -b.o[1]; ro = [b.id(k) for k in gam(th, "strates", "roche")]; cl = [b.id(k) for k in th["roche"][-3:]]; wa = b.id(th.get("eau", "minecraft:water")); fo = b.id(th.get("lit") or th["mousse"][0])
    for i in range(b.a.shape[0]):
        for k in range(b.a.shape[2]):
            y1 = sol[i, k]
            if y1 < -5: continue
            v = [sol[i + d, k + c] for d, c in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= i + d < sol.shape[0] and 0 <= k + c < sol.shape[1]]; ok = eau[i, k] and min(v) >= y1 - 0
            col = np.arange(-5, y1 + 1); m = np.clip(((col - y1) * .22 + len(cl) - .6 + .9 * blanc(i, 2, k, g)).astype(int), 0, len(cl) - 1); b.a[i, oy - 5:oy + y1 + 1, k] = np.array(cl)[m]; b.a[i, oy + y1, k] = cl[int(blanc(i, 1, k, g) * len(cl)) % len(cl)]
            if ok: b.a[i, oy + y1, k] = wa; b.a[i, oy + y1 - 1, k] = wa if r[i, k] > .5 else fo; b.a[i, oy + y1 - 2, k] = fo
    fils(b, int(H * 1.2), 4, th["fil"], th.get("bout"), rng, y_min=3)

@famille(1.05, 8, 8, tenue="sol", haut=1.12)
def mur_de_glace(b, H, th, rng, g):
    """Le front d'un glacier : une falaise bleue fendue de haut en bas, des grottes à son pied, des tours qui s'en détachent et vont tomber."""
    T, V, S = Toile(b), Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; L = H * .98; bo = 3.5 * np.sin(s * .13 + g) + 6 * fbm(s, 0 * y, 0 * z, H * .4 + 4, 2, g); h = H * (.90 + .16 * fbm(s, 0 * y, q, H * .35 + 3, 2, g + 1)) * np.clip(1.25 - np.abs(s / L) ** 3.2, 0, 1) * np.clip(1.12 + (q - H * .20) / (H * -.9), 0, 1.06); T.D[:] = np.maximum(np.maximum(-q - H * .10 + bo * .5 - (y / H) * H * .05, y - h), np.maximum(np.abs(s) - L, np.maximum(q - H * .72, -6 - y))); T.T[:] = np.clip(y / H, 0, 1)
    fi = np.abs(fbm(s, y * .10, q * .35, 11, 2, g + 3)); T.D = np.maximum(T.D, np.where((fi < .06) & (q < H * .25), (.06 - fi) * 30, -9))
    for i in range(4): p = u * L * rng.uniform(-.7, .7) - w * H * .10; r = H * rng.uniform(.08, .16); V.masses(p + Y * r * .5, (r, r * 1.2, r * 2.2))
    creuser(T, V)
    for i in range(int(rng.integers(3, 6))): p = u * L * rng.uniform(-.8, .8) - w * H * rng.uniform(.24, .55); hh = H * rng.uniform(.3, .85); d = -w * rng.uniform(.02, .20) + u * rng.uniform(-.15, .15); S.trait([p - Y * 5, p + d * hh * .5 + Y * hh * .5, p + d * hh + Y * hh], [H * .085, H * .07, H * .035], t=(0, 1))
    T.deformer(1.3, 5.5, g, 3, True, 2.8); S.deformer(1.4, 5, g + 4, 3, True, 2.); ne = th["mousse"][0]; pn = lambda c: .16 + .52 * c.t + .26 * c.bruit(9, 1, 3.) + .12 * c.ny
    for K in (T, S): K.peindre(gam(th, "strates", "roche"), pn, grain=.5, graine=g, lueurs=[(ne, .97, lambda c: c.ny > .5)])
    eboulis(b, th, rng, g, H, int(12 + H * .3), H * .35, H * .98, .6, 1.4 + H * .06)

@famille(.95, 6, 8, tenue="bloc", haut=1.1)
def cumulus(b, H, th, rng, g):
    """Un nuage qui a pris : des tours de vapeur figées, base plate, têtes bourgeonnantes. On marche dessus parce que l'air, dessous, est plus lourd que lui."""
    T = Toile(b); n = int(rng.integers(5, 9)); a0 = rng.uniform(0, TAU)
    for i in range(n):
        c = _dir(a0 + 2.4 * i) * H * (0 if i == 0 else rng.uniform(.25, .55)); h = H * (1. if i == 0 else rng.uniform(.28, .72)); r = H * rng.uniform(.17, .24) * (1.25 if i == 0 else 1); m = max(3, int(h / r * 1.7))
        for k in range(m): q = k / (m - 1); s = r * (1.05 - .38 * q) * rng.uniform(.85, 1.15); T.masses(c + _dir(rng.uniform(0, TAU)) * r * .35 + Y * (s * .5 + q * (h - s * 1.2)), (s, s * .85, s), 1.5); [T.masses(c + _dir(a0 + k + j * 1.05, rng.uniform(-.2, .5)) * s * .95 + Y * (s * .5 + q * (h - s * 1.2)), s * rng.uniform(.35, .55), 1.) for j in range(6)]
    T.D = np.maximum(T.D, -3 - T.xyz()[1]); T.deformer(1.3, 6, g, 2); bl = th.get("nuage") or [q for q in th["roche"]]; T.peindre(bl, lambda c: .30 + .42 * c.ny + .28 * c.y / H + .14 * c.bruit(9), grain=.35, graine=g, lueurs=[(th["lueur"], .015, lambda c: c.ny < -.3)]); fils(b, int(H * .8), H * .12, th["fil"], th.get("bout"), rng, y_min=3)

# ================================================================ cristal, métal, ambre
@famille(.80, 7, 8, tenue="sol", haut=1.15)
def nef_de_cristal(b, H, th, rng, g):
    """Deux rangs de prismes qui ont poussé l'un vers l'autre et se touchent là-haut : une nef, un sol qui luit, des éclats le long des murs."""
    a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); n = int(rng.integers(5, 8)); T = Toile(b); T.masses((0, -2, 0), (H * .62, 4.5, H * .62)); T.deformer(1.4, 6, g, 2, True); peau(T, th, g, H, .25)
    for i in range(n):
        s = (i / (n - 1) - .5) * H * 1.05; h = H * (1.08 - .42 * abs(i / (n - 1) - .5) * 2) * rng.uniform(.86, 1.08)
        for e in (-1, 1): o = u * (s + rng.uniform(-.04, .04) * H) + w * e * H * rng.uniform(.27, .34) - Y * 4; d = Y * 1. - w * e * rng.uniform(.27, .40) + u * rng.uniform(-.10, .10); d /= np.linalg.norm(d); _prisme(b, th, o, d, h * rng.uniform(.9, 1.06), H * rng.uniform(.050, .075) + .8, int(rng.integers(5, 7)), rng, g + 2 * i + (e > 0))
        for k in range(3): e = rng.choice([-1, 1]); o = u * (s + rng.uniform(-.1, .1) * H) + w * e * H * rng.uniform(.34, .55) - Y * 2; d = Y + w * e * rng.uniform(.1, .9) + u * rng.uniform(-.5, .5); d /= np.linalg.norm(d); _prisme(b, th, o, d, H * rng.uniform(.10, .34), H * .022 + .7, 5, rng, g + 40 + 3 * i + k)
    grappes(b, th, rng, .05); eboulis(b, th, rng, g, H, int(8 + H * .12), H * .55, H * .78, .5, 1 + H * .03)

@famille(1.15, 6, 8, tenue="fin", haut=1.1)
def limaille(b, H, th, rng, g):
    """Une pierre d'aimant et ce qu'elle attire : la limaille a dessiné ses lignes de champ, boucle sur boucle, et s'est soudée."""
    T, F = Toile(b), Toile(b); _bloc_taille(T, Y * H * .10, H * .20, rng, haut=1.1); _bloc_taille(T, Y * H * .34, H * .17, rng, haut=1.5); _bloc_taille(T, _dir(g) * H * .16 + Y * H * .05, H * .13, rng); T.deformer(.8, 4.5, g, 2, True); peau(T, th, g, H, 0); me = gam(th, "metal", "roche"); n = 9
    for i in range(n):
        u = _dir(TAU * i / n + g + rng.uniform(-.1, .1)); w = np.cross(u, Y)
        for m, k in enumerate((1., .66, .40)[: 3 - (i % 2)]):
            t = np.linspace(.22, 2.75, 40); L = H * .86 * k * rng.uniform(.94, 1.06); r = np.sin(t) ** 2; P = np.array([u * L * q * np.sin(s) + Y * (H * (.40 - .06 * (1 - k)) + L * 1.52 * q * np.cos(s)) for q, s in zip(r, t)]); P = P[P[:, 1] > -5]; c = F.trait(P, [H * .020 + .6, H * .015 + .6, H * .013 + .55, H * .018 + .6], t=(0, 1), n=70)
            for j in range(3, len(c) - 3, 2):   # chaque grain se dresse le long de la ligne
                d = c[j + 1] - c[j - 1]; d /= np.linalg.norm(d); v = w * np.cos(j * 2.4) + np.cross(d, w) * np.sin(j * 2.4); l = (1.2 + H * .030) * (.6 + .4 * np.sin(j * .9 + m)); F.trait([c[j], c[j] + (v + d * .5) * l], [.62, .45], t=(.5, .9), n=4)
    F.D = np.where(F.xyz()[1] < -4, 9, F.D); F.peindre(me, lambda c: .2 + .5 * c.t + .25 * c.bruit(4), mode="vide", graine=g)

@famille(.86, 6, 8, tenue="bloc", haut=1.15)
def prisonnier(b, H, th, rng, g):
    """Un bloc d'ambre et ce qui s'y est posé un soir : une bête à six pattes, ailes ouvertes, qui n'a pas eu le temps de comprendre."""
    T, C, A = Toile(b), Toile(b), Toile(b); T.masses((0, H * .40, 0), (H * .66, H * .56, H * .52)); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); T.masses([u * H * .32 + Y * H * .30, -u * H * .36 + Y * H * .22], (H * .36, H * .34, H * .34), 3.); T.deformer(2.2, H * .4, g, 2); T.peindre(th["verre"], lambda c: .12 + .72 * c.t + .16 * c.bruit(9), grain=.5, graine=g, creux=1.6)
    k = H * .92; o = Y * H * .42; inc = u * .92 + Y * .30; inc /= np.linalg.norm(inc); v = np.cross(w, inc); C.trait([o - inc * k * .36, o - inc * k * .18, o - inc * k * .04], [k * .05, k * .10, k * .065], t=(0, .4)); C.masses(o + inc * k * .05, (k * .085, k * .08, k * .085)); C.masses(o + inc * k * .18, (k * .062, k * .058, k * .062)); [C.masses(o + inc * k * .205 + w * e * k * .05, k * .026) for e in (-1, 1)]; C.trait([o + inc * k * .22 + w * k * .02, o + inc * k * .30 + w * k * .10 + v * k * .04, o + inc * k * .34 + w * k * .18], [.6, .5]); C.trait([o + inc * k * .22 - w * k * .02, o + inc * k * .30 - w * k * .10 + v * k * .04, o + inc * k * .34 - w * k * .18], [.6, .5])
    for e in (-1, 1):
        for j, f in enumerate((.42, .0, -.40)): p = o + inc * k * (.07 - .05 * j); q = p + w * e * k * .15 + inc * f * k * .18 + v * k * .10; C.trait([p, q, q + w * e * k * .10 + inc * f * k * .12 - v * k * .24], [k * .017 + .4, k * .014 + .4, .5])
        for j, f in enumerate((.35, -.25)):
            for s in np.linspace(0, 1, int(k * .5)): l = k * .062 * np.sin(np.pi * min(1, s * .92 + .06)) + .4; p = o + inc * k * (.05 - .06 * j) + v * k * (.07 + .05 * s) + (w * e + inc * f) * k * .36 * s; A.masses(p, (max(.5, l * abs(inc[0]) + .45), .5, max(.5, l * abs(inc[2]) + .45)))
    A.D = np.where(T.D < -1.2, A.D, 9); C.D = np.where(T.D < -1.2, C.D, 9); A.peindre(th["verre"][-2:], lambda c: .6 + 0 * c.t, graine=g); C.peindre(th.get("prisonnier") or ["black_concrete", "blackstone", "black_terracotta"], lambda c: .5 + .4 * c.ny, graine=g); R = Toile(b); R.masses((0, -2, 0), (H * .7, 4, H * .6)); R.deformer(1.4, 5, g); peau(R, th, g, H, .4)

# ================================================================ chair, os, corail
@famille(.80, 9, 8, tenue="sol", haut=1.15)
def machoire(b, H, th, rng, g):
    """Une mâchoire qui affleure : un arc de gencive, des dents plus hautes que des maisons, un chemin entre deux d'entre elles."""
    G_, D, S = Toile(b), Toile(b), Toile(b); a0 = rng.uniform(0, TAU); R = H * .58; ch = th.get("mousse"); arc = np.linspace(-1.85, 1.85, 15); r = H * .13 + 1; pt = lambda t, k=1.: _dir(a0 + t) * R * (1 + .22 * np.cos(t)) * k; G_.trait([pt(t) + Y * r * .15 for t in arc], [r * .8, r * 1.1, r * 1.15, r * 1.1, r * .8], t=(0, 1), n=60); G_.trait([pt(t, .70) - Y * r * .1 for t in arc], [r * .8, r, r * .8], t=(0, 1), n=50, k=2.)
    for rang, k, n in ((0, 1., 11), (1, .72, 9)):
        for i in range(n):
            t = -1.70 + 3.4 * i / (n - 1) + rng.uniform(-.04, .04); u = _dir(a0 + t); h = H * (.92 if rang == 0 else .42) * (.62 + .38 * np.cos(t * .9)) * rng.uniform(.82, 1.1) * (1.25 if rang == 0 and i in (3, 7) else 1); p = pt(t, k) + Y * r * .5; casse = rng.random() < .16; D.trait([p - Y * r * .8, p + Y * h * .40 + u * h * .05, p + Y * h * .75 - u * h * .06, p + Y * h - u * h * .24][: 3 if casse else 4], [h * .115 + .7, h * .105 + .6, h * .066 + .5, .5][: 3 if casse else 4], t=(0, 1), k=.6); S.masses(p + Y * r * .15, (h * .15 + 1, r * .42, h * .15 + 1))
    G_.deformer(1., 5, g); S.deformer(.8, 4, g); D.deformer(.35, 3, g, etire=4); G_.peindre(gam(th, "corail", "mousse"), lambda c: .3 + .4 * c.ny + .3 * c.bruit(6), graine=g); S.peindre(gam(th, "corail", "mousse"), lambda c: .5 + .3 * c.ny + .2 * c.bruit(4), graine=g); D.peindre(gam(th, "os", "roche"), lambda c: .25 + .65 * c.t + .12 * c.bruit(4, 1, 4.), grain=.4, graine=g); fils(b, int(H * .8), H * .10, th["fil"], th.get("bout"), rng, y_min=4)

@famille(1.45, 8, 8, tenue="sol", haut=1.15)
def echine(b, H, th, rng, g):
    """Une colonne vertébrale qui sort de terre et y replonge : des vertèbres hautes comme des tours, leurs apophyses en voiles, les côtes à demi enfouies."""
    T, C = Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); L = H * 1.35; n = int(rng.integers(9, 13)); k = rng.uniform(-.25, .25) * H; P = [u * L * s + w * k * np.sin(s * 2.4) + Y * (H * .34 * (1 - s * s) - H * .06) for s in np.linspace(-1, 1, n)]
    for i, p in enumerate(P):
        s = 1 - .62 * abs(2 * i / (n - 1) - 1); d = P[min(i + 1, n - 1)] - P[max(i - 1, 0)]; d /= np.linalg.norm(d); f = np.cross(plan(d), Y); r = H * .085 * s + .8; T.trait([p - d * r * .75, p + d * r * .75], [r * 1.05, r * .92, r * 1.05]); T.trait([p + Y * r * .5, p + Y * (r + H * .24 * s) - d * H * .03, p + Y * (r + H * .52 * s) - d * H * .11 * s], [r * .55, r * .40, .6], t=(.3, 1), k=1.)
        for e in (-1, 1):
            T.trait([p + f * e * r * .6, p + f * e * r * 2.1 + Y * r * .5], [r * .45, .7], t=(.3, .7), k=.8)
            if rng.random() < .82: h = H * .55 * s; q = p + f * e * r; C.trait([q, q + f * e * h * .62 + Y * h * .12, q + f * e * h * .92 - Y * h * .42, q + f * e * h * rng.uniform(.5, .8) - Y * (p[1] + 6)][: 4 if rng.random() < .75 else 3], [r * .42, r * .36, r * .30, .7], t=(.2, .9), n=26)
    for K in (T, C): K.deformer(.7, 4, g, 2); K.peindre(gam(th, "os", "roche"), lambda c: .40 + .30 * c.ny + .26 * c.bruit(7, 1, 2.), grain=.45, graine=g, lueurs=[(th["mousse"][0], .6, lambda c: (c.ny > .5) & (c.bruit(5, 7) > .12) & (c.y < H * .4))])
    fils(b, int(H * .9), H * .12, th["fil"], th.get("bout"), rng, y_min=4)

@famille(.66, 6, 8, tenue="bloc", haut=1.12)
def corail_table(b, H, th, rng, g):
    """Corail en tables : des plateaux qui se cherchent la lumière les uns au-dessus des autres, minces au bord, nervurés dessous."""
    T, P_, N = Toile(b), Toile(b), Toile(b); r = H * .045 + .8; n = int(4 + H / 16); a0 = rng.uniform(0, TAU); T.trait([-Y * 5, Y * H * .4 + _dir(a0) * H * .05, Y * H * .92 + _dir(a0 + 2) * H * .06], [r * 2.2, r * 1.3, r * .9], t=(0, .6), k=1.); x, y, z = T.xyz()
    for i in range(n):
        q = (i + 1) / n; u = _dir(a0 + 2.399963 * i); d = H * .24 * (1 - .8 * (i == n - 1)) * rng.uniform(.7, 1.1); c = u * d + Y * H * (.22 + .74 * q); R = H * rng.uniform(.20, .32) * (1.1 - .2 * q); T.trait([Y * c[1] * .72, c * (.6, .84, .6), c - Y], [r * 1., r * .8, r * 1.5], t=(.3, .7), k=1.); a = np.arctan2(z - c[2], x - c[0]); e = np.hypot(x - c[0], z - c[2]); Ri = R * (1 + .13 * np.sin(5 * a + i) + .08 * np.sin(11 * a + 2 * i)); h = c[1] + .10 * R * (e / R) ** 2; D = np.maximum(np.maximum(y - h - .8, h - y - .9 - 1.6 * np.clip(1 - e / R, 0, 1) - .8 * (np.abs(np.sin(a * 9)) > .72)), e - Ri); m = D < P_.D; P_.D[m] = D[m]; P_.T[m] = np.clip(e / Ri, 0, 1)[m]
        for k in range(int(R * 1.6)): v = _dir(rng.uniform(0, TAU)) * R * np.sqrt(rng.random()) * .9; p = c + v + Y * (1.2 + .10 * R * (np.linalg.norm(v) / R) ** 2); N.trait([p, p + Y * rng.uniform(1., 1.6 + H * .03)], [.62, .5], t=(0, 1), n=4)
    co = gam(th, "corail", "chapeau"); T.deformer(.6, 4, g); T.peindre(co, lambda c: .1 + .4 * c.t + .2 * c.bruit(4), graine=g); P_.peindre(co, lambda c: .30 + .55 * c.t + .12 * c.ny, grain=.4, mode="vide", graine=g); po = gam(th, "pointe", "petale"); N.peindre([*th["petale"][-3:], *(po if isinstance(po, list) else [po])[:1]], lambda c: .95 * c.t, grain=.3, mode="vide", graine=g)
