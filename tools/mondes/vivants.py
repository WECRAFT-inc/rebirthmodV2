"""Formes vivantes, de l'arbre au tapis de fleurs : ce qui remplit les sous-bois. Même langage que formes.py ; chaque graine change la silhouette, pas
seulement le détail. Les petites (moins de dix blocs) sont faites pour être posées par dizaines, sans jamais barrer le passage."""
import numpy as np
from buildkit.assets import famille, _dir, _racines, _ramifier, _ecorce, _feuillage, _chapeau, _fronde, _PROFILS, fils, TAU
from buildkit.toile import Toile
from formes import base_, gam, haut_
from fin import brin, poser, ramille, penne_, filament_, teinte
Y = np.array([0, 1., 0])
def tacher(c, e, s, gr=5): return c.bruit(e, gr) > s
def mini(T, p, r, h, profil="plat", rng=None, incl=.12):
    """Petit chapeau de champignon."""
    _chapeau(T, np.asarray(p, float), r, h, _PROFILS[profil], tuple(rng.uniform(-incl, incl, 2)), rng, .55, .05)
def spirale(n, R, rng, g=0.): k = np.arange(n); return [_dir(2.399963 * i + g) * R * np.sqrt((i + .15) / n) * rng.uniform(.85, 1.15) for i in k]
def _folioles(F, p, d, l, n, e, t=(.2, 1)):
    """Feuilles longues le long d'une tige : deux rangs, plus courtes vers le bout."""
    w = np.cross(d, Y); w /= np.linalg.norm(w) + 1e-9
    for i in range(n):
        q = (i + 1) / n; k = p + d * l * q
        for s in (-1, 1): F.trait([k, k + w * s * e * (1.1 - .7 * q) + d * e * .3 - Y * e * .22], [.62, .5], t=(q * t[1], t[1]), n=3)

# ---------------------------------------------------------------- arbres
@famille(.60, 8, 10)
def arbre_tresse(b, H, th, rng, g, brins=None, plateaux=1.):
    """Tronc fait de brins qui s'enroulent, racines en arches sous lesquelles on passe, couronne en plateaux d'où pendent des fils de lumière."""
    n = brins or int(rng.integers(3, 6)); T, F, N, C = Toile(b), Toile(b), Toile(b), Toile(b); R = H * .040 + .9; a0 = rng.uniform(0, TAU); sens = rng.choice([-1, 1]); tors = rng.uniform(1.6, 2.6) * sens; pen = _dir(rng.uniform(0, TAU)) * H * rng.uniform(.03, .11); ht = H * rng.uniform(.52, .62); s = np.linspace(0, 1, 15)
    axe = lambda q: pen * (q ** 1.5) + Y * (q * ht); br = []
    for i in range(n):
        a = a0 + TAU * i / n + s * tors; e = R * (1.75 * (1 - s) ** 3 + 1.0 + .7 * s ** 4); P = np.array([axe(q) + _dir(k) * m for q, k, m in zip(s, a, e)]); br.append(P); r = R * rng.uniform(.78, 1.1); T.trait(P, [r * 1.25, r * .95, r * .8, r * .72], t=(.1, .6), n=44, k=R * .35)
        N.trait(P + np.array([_dir(k + .9) * R * .72 for k in a]), [.62, .55], t=(0, 1), n=60)
        for j in range(2 if i % 2 == 0 else 1):   # racine en arche
            u = _dir(a[0] + j * .7 + rng.uniform(-.2, .2)); l = H * rng.uniform(.15, .27) + R; h = max(3.4, H * rng.uniform(.07, .13)); p0 = P[2]; w = np.cross(u, Y) * l * rng.uniform(-.22, .22); T.trait([p0, p0 * .4 + u * l * .42 + Y * h * 1.15, u * l * .80 + w + Y * h * .62, u * l + w * 1.3 - Y * 3], [r * .85, r * .62, r * .48, r * .4 + .2], t=(.3, .05), k=R * .3, n=16)
    m = int(rng.integers(5, 9) * plateaux); bouts = []
    for i in range(m):
        P = br[i % n]; q = .60 + .40 * (i + 1) / m; p = P[int(q * 14)]; u = _dir(a0 + 2.399963 * i, rng.uniform(.18, .55)); u = u / np.linalg.norm(u); bouts += _ramifier(T, p, u, H * rng.uniform(.17, .27) * (1.15 - .35 * q), R * .62, 1 if H < 26 else 2, rng, .32, .72)
    for c, f, l in bouts: F.houppe(c + f * 1.2 + Y, H * rng.uniform(.062, .098) + 1.5, rng.uniform(.34, .5), rng, 8)
    F.houppe(axe(1.) + Y * H * .24, H * .12 + 1.5, .42, rng, 9); T.trait([axe(1.) - Y, axe(1.) + Y * H * .23], [R * .8, .8], t=(.5, .7))
    for i in range(int(3 + H * .10)):   # consoles de champignons le long du tronc
        q = rng.uniform(.06, .62); P = br[int(rng.integers(n))]; p = P[int(q * 14)]; o = p - axe(q); o[1] = 0; o /= np.linalg.norm(o) + 1e-6; mini(C, p + o * R * 1.05, H * .022 + 1.1, H * .010 + 1., "plat", rng)
    _ecorce(T, b, th, g, H, mousse=.5); N.D[N.D > .1] = 9; N.D = np.where(T.D < .55, N.D, 9); N.peindre(gam(th, "seve", "veine"), lambda c: c.t, graine=g) if H >= 18 else None
    C.peindre(th["chapeau"], lambda c: .2 + .7 * c.t, mode="vide", graine=g, lueurs=[(th["lueur"], .5, lambda c: c.t < .12)]); _feuillage(F, th, g, lueur=.010)
    gu = th.get("guirlande")
    if gu:   # fils de lumière en festons entre les branches, et le long du fût
        for i in range(int(3 + H * .09)):
            c = bouts[int(rng.integers(len(bouts)))][0]; w = [q for q, _, _ in bouts if np.linalg.norm((q - c) * (1, 0, 1)) > H * .16]   # en feston, d'une branche à une autre
            if w: e = min(w, key=lambda q: np.linalg.norm(q - c)); z = H * rng.uniform(.10, .20); brin(b, [c - Y * 2, (c * 3 + e) / 4 - Y * z * .8, (c + e) / 2 - Y * z, (c + e * 3) / 4 - Y * z * .8, e - Y * 2], gu[i % len(gu)])
        for i in range(n): brin(b, [axe(q) + _dir(a0 + TAU * i / n + q * tors + 1.) * R * (1.9 + 1.6 * (1 - q) ** 3) for q in np.linspace(0, .92, 12)], gu[i % len(gu)])
    fils(b, int(H * 1.6), H * .20, th["fil"], th.get("bout"), rng, th["feuille"], y_min=max(5, H * .30), serre=.6)

@famille(.62, 6, 8)
def arbre_etage(b, H, th, rng, g, etages=None, plat=.30):
    """Arbre en terrasses : des nappes de feuillage étroites posées sur des branches nues. Droit, penché ou fourchu selon la graine."""
    T, F = Toile(b), Toile(b); r = max(H * .042, 1.); f = g % 3; d = _dir(rng.uniform(0, TAU)); P = [[(0, -4, 0), d * H * .03 + Y * H * .3, -d * H * .03 + Y * H * .62, d * H * .02 + Y * H * .93], [(0, -4, 0), d * H * .05 + Y * H * .22, d * H * .20 + Y * H * .55, d * H * .23 + Y * H * .90], [(0, -4, 0), d * H * .02 + Y * H * .22, d * H * .10 + Y * H * .52, d * H * .17 + Y * H * .92]][f]
    axes = [T.trait(P, [r * 1.5, r * 1.05, r * .75, r * .4], t=(0, .6), k=.8)]; _racines(T, r, int(rng.integers(5, 8)), rng, 3.6)
    if f == 2: axes.append(T.trait([P[1], P[1] - d * H * .12 + Y * H * .20, -d * H * .17 + Y * H * .60], [r * .85, r * .7, r * .4], t=(.2, .6), k=.8))
    a = rng.uniform(0, TAU)
    for x, ax in enumerate(axes):
        n = etages or int(rng.integers(5, 8)) - 2 * x
        for i in range(n):
            q = .34 + .66 * (i + .5) / n; p = ax[int(q * (len(ax) - 1))]; a += 2.399963 + rng.uniform(-.25, .25); l = H * rng.uniform(.15, .27) * (1.25 - .72 * q) * (.8 if x else 1); u = _dir(a); e = p + u * l + Y * l * rng.uniform(.10, .30); T.trait([p, p + u * l * .5 - Y * l * .04, e], [r * .5, r * .36, .7], t=(.4, .8), k=.5)
            for k in range(3): v = p + u * l * (.55 + .28 * k) + np.cross(u, Y) * l * rng.uniform(-.36, .36) + Y * (l * .22 + .8); T.trait([p + u * l * (.4 + .2 * k), v], [.65, .55], t=(.6, .9), n=4); F.houppe(v, l * rng.uniform(.34, .46) + 1.1, plat, rng, 7)
        F.houppe(ax[-1] + Y * 1.2, H * .075 + 1.4, plat + .16, rng, 8)
    _ecorce(T, b, th, g, H); _feuillage(F, th, g, 1.2, .007); fils(b, int(H * .5), H * .14, th["fil"], th.get("bout"), rng, th["feuille"], y_min=max(5, H * .3), serre=.8)

@famille(.66, 4, 6, tenue="fin")
def jeune_arbre(b, H, th, rng, g):
    """Arbrisseau : six ports différents, un à trois troncs d'un bloc, branches en ramilles, jamais deux fois la même tête."""
    F = Toile(b); f = g % 6; n = int(rng.integers(1, 4)) if f not in (2, 5) else 1; a0 = rng.uniform(0, TAU); bo, ra = th["bois"], gam(th, "ramille", "bois"); br, tetes = [], []
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.55, .85)); u = _dir(a0 + TAU * i / n); o = u * H * .12 * (i > 0); d = o + u * h * rng.uniform(.08, .26) * (n > 1) + Y * h * .70; tr = [o * .5 - Y * 2, o + _dir(a0 + 2) * h * .07 + Y * h * .34, d]; br.append((tr, bo[1 + i % 3], 0))
        if f == 0:
            for k in range(5): c = d + _dir(2.4 * k + a0) * h * rng.uniform(.14, .24) + Y * h * rng.uniform(-.10, .20); br.append(([d - Y * h * .12, c], ra[0], 1)); tetes.append((c, h * .11 + .9, .8, 6))
        elif f == 1:
            tetes.append((d + Y * h * .10, h * .13 + 1., .7, 6))
            for k in range(8): v = _dir(TAU * k / 8 + a0); l = h * rng.uniform(.20, .36); e = d + v * l - Y * h * rng.uniform(.0, .22); br.append(([d, d + v * l * .55 + Y * h * .14, e], ra[0], 1)); tetes.append((e, h * .05 + .7, .7, 3))
        elif f == 2:
            for k in range(8): q = (k + 1) / 8; c = Y * h * (.24 + .76 * q) + _dir(2.4 * k + a0) * h * .11 * (1.2 - q); br.append(([Y * h * (.18 + .7 * q), c], ra[0], 1)); tetes.append((c, h * .10 * (1.3 - .8 * q) + .75, .6, 4))
        elif f == 3:
            for k in range(6): c = d + _dir(TAU * k / 6 + a0) * h * rng.uniform(.20, .32) + Y * h * rng.uniform(.06, .16); br.append(([d - Y * h * .20, (d + c) / 2 - Y * h * .04, c], ra[0], 1)); tetes.append((c, h * .10 + .8, .38, 5))
            tetes.append((d + Y * h * .2, h * .13 + .8, .38, 6))
        elif f == 4:
            for k in range(7): v = _dir(TAU * k / 7 + a0); l = h * rng.uniform(.26, .42); arete(b, [d, d + v * l * .5 + Y * h * .16, d + v * l - Y * h * .04], penne_(th["feuille"][1 + k % 2]), h * .10)
        else:
            for k in range(3):
                y = h * (.36 + .28 * k); r = h * (.26 - .05 * k)
                for j in range(4): c = Y * y + _dir(TAU * j / 4 + a0 + k) * r; br.append(([Y * (y - 1), c], ra[0], 1)); tetes.append((c, h * .07 + .75, .34, 4))
            tetes.append((Y * h * .96, h * .08 + .8, .6, 4))
    for c, r, p, l in tetes: F.houppe(c, r, p, rng, l)
    F.deformer(.6, 3, g); F.effilocher(.9, g + 1); F.peindre(th["feuille"], lambda c: .36 + .30 * c.ny + .28 * (c.t - .5) + .22 * c.bruit(5, 2), grain=.6, graine=g, lueurs=[(gam(th, "fleurs", "petale")[-1], .22, lambda c: (c.ny > 0) & (c.bruit(2.6, 5) > .26)), (th["lueur"], .006, None)])
    for p, m, k in br: brin(b, p, m, remplace=k == 0, gros=.6)
    if f in (0, 1, 3): fils(b, int(H * .8), H * .28, th["fil"], th.get("bout"), rng, th["feuille"], y_min=2)

@famille(1.05, 5, 6)
def souche(b, H, th, rng, g):
    """Souche brisée : un fût creux au bord déchiqueté, champignons à l'intérieur et sur le flanc, un rejet qui repart."""
    T, I, F, C = Toile(b), Toile(b), Toile(b), Toile(b); R = H * rng.uniform(.30, .42) + .8; x, y, z = T.xyz(); a, q = np.arctan2(z, x), np.hypot(x, z); ph = rng.uniform(0, TAU, 3); bord = H * (.62 + .22 * np.sin(a + ph[0]) + .12 * np.sin(3 * a + ph[1]) + .07 * np.sin(7 * a + ph[2])); ray = R * (1 + .10 * np.sin(5 * a + ph[1]) + .55 * np.exp(-np.clip(y, 0, 99) / (H * .22)))
    T.D[:] = np.where(y > -4, np.maximum(np.maximum(q - ray, (R - 1.5) * (y > 1) - q), (y - bord) * .8), 9); T.T[:] = np.clip(y / H, 0, 1); _racines(T, R * .8, int(rng.integers(5, 8)), rng, 2.4)
    for i in range(int(rng.integers(4, 8))): u = _dir(rng.uniform(0, TAU)); h = H * rng.uniform(.15, .6); mini(C, u * R * 1.15 + Y * h, H * .10 + rng.uniform(.8, 1.5), 1.1, "plat", rng)
    for i in range(3): p = _dir(2.1 * i + g) * R * .35; h = H * rng.uniform(.12, .3) + 1; T.trait([p, p + Y * h], [.6, .5], t=(.8, 1)); mini(C, p + Y * h, 1.4 + H * .06, 1.2, "cloche", rng)
    u = _dir(rng.uniform(0, TAU)); brin(b, [u * R + Y * H * .25, u * R * 1.5 + Y * H * .55, u * R * 1.6 + Y * H * .9], gam(th, 'ramille', 'bois')[0]); F.houppe(u * R * 1.6 + Y * H * .92, H * .15 + 1., .7, rng, 6)
    _ecorce(T, b, th, g, H, mousse=.9); C.peindre(th["chapeau"], lambda c: .15 + .75 * c.t, mode="vide", graine=g, lueurs=[(th["lueur"], .6, lambda c: c.t < .1)]); _feuillage(F, th, g, lueur=0.)

@famille(1.15, 3, 6)
def tronc_creux(b, H, th, rng, g):
    """Fût couché et vidé par le temps, assez large pour qu'on le traverse : bouts déchirés, brèches, mousse dessus, consoles de champignons."""
    R = max(3.4, H * .26); L_ = H * 1.02; a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + np.pi / 2); T, C, F = Toile(b), Toile(b), Toile(b); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; yc = R - 1.6; q = q - R * .35 * np.sin(s / L_ * 2.2 + g); an = np.arctan2(y - yc, q); d = np.hypot(q, (y - yc) * 1.02); ph = rng.uniform(0, TAU, 4)
    ray = R * (1 + .07 * np.sin(4 * an + ph[0]) + .05 * np.sin(s * .5 + ph[1])); bo = L_ * (.86 + .10 * np.sin(2 * an + ph[2]) + .06 * np.sin(5 * an + ph[3])); br = np.minimum(np.hypot(s - L_ * .32, (an - 1.9) * R) - R * .75, np.hypot(s + L_ * .30, (an - 1.0) * R) - R * .62)
    T.D[:] = np.maximum(np.maximum(d - ray, ray - 1.45 - d), np.maximum(np.abs(s) - bo, -br)); T.T[:] = np.clip((y - yc) / R * .5 + .5, 0, 1); T.D[y < -2] = 9
    for i in range(3): k = rng.uniform(-.7, .7) * L_; v = w * rng.choice([-1, 1]) * R * rng.uniform(.3, .9) + Y * (yc + R * .7) + u * k; T.trait([v, v + (v - u * k - Y * yc) / R * H * rng.uniform(.10, .28)], [R * .26, .7], t=(.5, .7))
    for i in range(int(6 + H * .3)): k, s_ = rng.uniform(-.8, .8) * L_, rng.choice([-1, 1]); e = rng.uniform(-.2, .9); mini(C, u * k + w * (s_ * np.cos(e) * R * 1.02 + R * .35 * np.sin(k / L_ * 2.2 + g)) + Y * (yc + np.sin(e) * R), rng.uniform(1.2, 1.7 + H * .05), 1.1, "plat", rng)
    _ecorce(T, b, th, g, H, mousse=1.4); C.peindre(th["chapeau"], lambda c: .15 + .75 * c.t, mode="vide", graine=g, lueurs=[(th["lueur"], .4, lambda c: c.t < .1)]); fils(b, int(H), R * .8, th["fil"], th.get("bout"), rng, y_min=2)

@famille(1.25, 5, 6, tenue="sol")
def racines_arquees(b, H, th, rng, g):
    """Racines géantes qui sortent, s'arquent et replongent : on passe dessous. Mousse sur le dos, fils au ventre."""
    T, F = Toile(b), Toile(b); n = int(rng.integers(3, 6)); a0 = rng.uniform(0, TAU)
    for i in range(n):
        h = H * (1 if i == 0 else rng.uniform(.45, .85)); a = a0 + rng.uniform(-.5, .5) + (1.3 if i % 2 else 0); u, w = _dir(a), _dir(a + 1.57); l = h * rng.uniform(.75, 1.15) + 3; o = w * H * rng.uniform(-.5, .5) + u * H * rng.uniform(-.3, .3); r = h * .075 + .75; k = rng.uniform(-.25, .25) * l
        q = T.trait([o - u * l - Y * 4, o - u * l * .72 + Y * h * .52 + w * k, o + Y * h * .96 + w * k * .3, o + u * l * .66 + Y * h * .55 - w * k, o + u * l * .95 - Y * 4], [r * 1.35, r, r * .8, r * .78, r * .9], t=(.1, .7), n=26, k=.8)
        for j in range(2): p = q[int(rng.uniform(.25, .75) * 25)]; v = p + w * rng.choice([-1, 1]) * h * rng.uniform(.25, .5); T.trait([p, (p + v) / 2 + Y * h * .10, v * (1, 0, 1) - Y * 3], [r * .6, r * .5, r * .5], t=(.4, .2), k=.5)
        for j in range(3): p = q[int(rng.uniform(.3, .7) * 25)]; F.houppe(p + Y * (r + .5), rng.uniform(1.2, 1.6 + H * .05), .6, rng, 5)
    _ecorce(T, b, th, g, H, mousse=1.2); _feuillage(F, th, g, lueur=.02); fils(b, int(H * 2.2), H * .5, th["fil"], th.get("bout"), rng, y_min=2)

@famille(1.0, 4, 6)
def liane_rideau(b, H, th, rng, g):
    """Deux tiges grêles qui se rejoignent, et le rideau de lianes fleuries qu'elles portent."""
    T, F = Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); l = H * rng.uniform(.55, .85); bo = th["bois"]; q = []
    for s in (-1, 1): P_ = [u * s * l - Y * 3, u * s * l * .95 + Y * H * .50 + w * s * H * .10, u * s * l * .45 + Y * H * .86, u * s * .5 + Y * H * .95]; brin(b, P_, bo[2 if s > 0 else 1]); from_ = np.array(P_); q += [from_[1] * (1 - t) + from_[2] * t for t in (.4, .8)] + [from_[2] * (1 - t) + from_[3] * t for t in (.3, .8)]
    for p in q: F.houppe(p + Y * .8 + w * rng.uniform(-1, 1), rng.uniform(1.2, 1.5 + H * .08), .5, rng, 6)
    F.deformer(.7, 3.5, g); F.effilocher(.9, g); fl = gam(th, "fleurs", "petale"); F.peindre(th["feuille"], lambda c: .36 + .3 * c.ny + .3 * (c.t - .5) + .25 * c.bruit(4, 2), grain=.5, mode="vide", graine=g, lueurs=[(fl[i % len(fl)], .5, lambda c, i=i: c.bruit(3, 4 + i) > .26) for i in range(2)]); fils(b, int(H * 5), H * .7, th["fil"], th.get("bout"), rng, y_min=2, ecart=1)

@famille(.62, 4, 7)
def polypores(b, H, th, rng, g):
    """Fût mort couvert de consoles : de grands disques en escalier, cernes nets, dessous qui luit. On y monte."""
    T, C = Toile(b), Toile(b); d = _dir(rng.uniform(0, TAU)) * H * rng.uniform(.05, .20); r = H * .055 + 1.; ax = T.trait([(0, -4, 0), d * .3 + Y * H * .35, d * .8 + Y * H * .7, d + Y * H * .97], [r * 1.6, r * 1.1, r * .9, r * .5], t=(0, .7), k=.6); _racines(T, r, 5, rng, 3.); a = rng.uniform(0, TAU); n = int(6 + H * .45)
    for i in range(n): q = .05 + .86 * i / n; a += 1.05 + rng.uniform(-.2, .3); p = ax[int(q * (len(ax) - 1))]; R = (H * .15 + 1.4) * (1.15 - .65 * q) * rng.uniform(.75, 1.15); mini(C, p + _dir(a) * (r + R * .45), R, R * .30 + .5, "plat", rng, .08)
    _ecorce(T, b, th, g, H, mousse=.7); C.peindre(th["chapeau"], lambda c: np.where(c.t > .12, .15 + .75 * c.t + .16 * np.sin(c.t * 16), 0), grain=.3, mode="vide", graine=g, lueurs=[(th["lamelle"][0], 1., lambda c: (c.ny < -.2) & (c.t < .5)), (th["lueur"], .16, lambda c: c.ny < -.3)])

# ---------------------------------------------------------------- herbes et fleurs
@famille(.95, 2, 5, tenue="fin")
def touffe(b, H, th, rng, g, n=None):
    """Grandes graminées : des lames d'un trait, arquées chacune à sa façon, des épis plus hauts, l'herbe serrée au pied."""
    n = n or int(11 + H * 1.1); a0 = rng.uniform(0, TAU); vent = _dir(rng.uniform(0, TAU)) * H * rng.uniform(0, .22); ti = gam(th, "tiges", "ramille", "bois"); ep = gam(th, "epi", "fleurs", "petale"); pe = [penne_(q) for q in ti]
    for i in range(n):
        a = a0 + 2.399963 * i; q = np.sqrt((i + .5) / n); h = H * rng.uniform(.40, .90) * (1.05 - .35 * q); o = _dir(a) * H * .20 * q; l = h * rng.uniform(.25, .75) * (.35 + q); brin(b, [o - Y, o + _dir(a) * l * .18 + Y * h * .62, o + _dir(a) * l * .62 + vent * .6 + Y * h * .95, o + _dir(a) * l + vent + Y * h * rng.uniform(.55, .92)], (pe if i % 4 else ti)[i % len(ti)], gros=.45)
    for i in range(int(rng.integers(2, 6))):
        a = rng.uniform(0, TAU); h = H * rng.uniform(.80, 1.); p = _dir(a) * H * .16 + vent * .7 + Y * h; brin(b, [_dir(a) * H * .05 - Y, _dir(a) * H * .10 + Y * h * .5, p], pe[0], gros=.5)
        for k in range(2): poser(b, np.round(p) + Y * (k + 1), f"rebirth:houppe_{teinte(ep[-1 - i % 2])}[taille={2 - k},vers=b]")
    for i in range(int(8 + H * 2)): p = _dir(rng.uniform(0, TAU)) * H * .55 * np.sqrt(rng.random()); poser(b, np.round(p), gam(th, "herbes", "herbe")[i % len(gam(th, "herbes", "herbe"))])

@famille(.95, 3, 6, tenue="fin")
def rosette(b, H, th, rng, g):
    """Rosette charnue : des feuilles épaisses en étages, et une fois sur deux une hampe couverte de corolles."""
    F = Toile(b); m = int(rng.integers(2, 4)); a0 = rng.uniform(0, TAU); ouv = rng.uniform(.75, 1.15); hampe = g % 2 == 0; L_ = H * (.80 if hampe else 1.); co = gam(th, "corolles", "petale"); ti = [penne_(q) for q in gam(th, "charnu", "feuille")[1:4]]; P_ = []
    for k in range(m):
        n = int(rng.integers(7, 10) + H * .45) - 2 * k
        for i in range(n):
            u = _dir(a0 + TAU * (i + .5 * k) / n + rng.uniform(-.1, .1)); l = L_ * (1 - .16 * k) * rng.uniform(.85, 1.08); e = (.30 + .42 * k) / ouv; s = np.linspace(0, 1, 6); pts = [u * l * (.12 + .86 * q * np.cos(e * q)) + Y * (l * (np.sin(e * (.5 + q)) * q * 1.05) + .2) for q in s]; P_.append(pts)
            if H > 7: F.trait(pts[:3], [H * .02 + .7, H * .02 + .62, .55], t=(0, .7), n=max(6, int(l)))
    F.D[:, :int(-b.o[1]) - 1] = 9; F.peindre(gam(th, "charnu", "feuille"), lambda c: .12 + .62 * c.t + .18 * c.ny, grain=.25, graine=g)
    for i, p in enumerate(P_): brin(b, p, ti[i % len(ti)], gros=.75)
    if hampe:
        p = [(0, 0, 0), _dir(a0) * H * .05 + Y * H * .6, _dir(a0) * H * .02 + Y * H * .95]; brin(b, p, ti[-1], gros=.8); poser(b, np.round(p[-1]) + Y, co[0])
        for i in range(int(H * 1.1)): q = .45 + .5 * i / (H * 1.1); poser(b, np.round(_dir(a0) * H * .05 * (1 - abs(q - .6)) + Y * H * q) + np.round(_dir(2.4 * i)), co[i % len(co)])
@famille(1.7, 2, 5, tenue="fin")
def coussins(b, H, th, rng, g):
    """Coussins de mousse et de petites fleurs, serrés les uns contre les autres."""
    n = int(rng.integers(5, 11)); tons = [gam(th, "mousse"), th["feuille"], gam(th, "mousse"), th["petale"]]
    for i, p in enumerate(spirale(n, H * 1.35, rng, g)):
        F = Toile(b); r = H * rng.uniform(.30, .62) + .5; h = min(H, r * rng.uniform(.9, 1.4)); F.masses(p - Y * .2, (r, h, r)); F.deformer(.45, 3, g + i); F.D[:, :int(-b.o[1]) - 1] = 9; t = tons[i % 4 if rng.random() < .8 else 0]; F.peindre(t, lambda c: .30 + .45 * c.ny + .25 * c.bruit(4, 2), grain=.6, mode="vide", graine=g + i, lueurs=[(th["petale"][-1 - i % 2], .10, lambda c: c.ny > .4), (th["lueur"], .025, lambda c: c.ny > .4)])

@famille(1.0, 2, 6, tenue="fin")
def bouquet_fleurs(b, H, th, rng, g):
    """Une touffe de fleurs hautes sur tiges fines : pompon, étoile, clochettes, épi ou coupe, deux sortes au plus par touffe."""
    f = g % 5; n = int(rng.integers(5, 10)); ti = gam(th, "tiges", "ramille", "bois"); pe = gam(th, "fleurs", "petale"); pv = th["petale"]; la = gam(th, "lampions", "lueur")
    for i, o in enumerate(spirale(n, H * .62, rng, g)):
        h = max(2, H * rng.uniform(.40, .90)); d = _dir(rng.uniform(0, TAU)) * h * .18; p = np.round(o + d + Y * h); brin(b, [o * .7 - Y, o + Y * h * .5, p], ti[i % len(ti)]); k = f if i % 3 else (f + 2) % 5; c = pe[(i + g) % len(pe)]; gros = h > 5
        co = gam(th, "corolles", "fleurs", "petale"); co = co[(i + g) % len(co)]
        if k == 0: poser(b, p + Y, co)
        elif k == 1:
            poser(b, p + Y, c); poser(b, p + Y * 2, co)
        elif k == 2:
            u = _dir(rng.uniform(0, TAU)); q = np.round(p + u * max(1.2, h * .22)); brin(b, [p, p + Y * .6 + u * .6, q + Y * .4], ti[0]); poser(b, q - Y, la[-1]); poser(b, p + Y, co)
        elif k == 3:   # épi : des corolles autour de la tige
            for j in range(2 + int(h)): poser(b, p - Y * (j * .8) + _dir(2.4 * j + i), co)
            poser(b, p + Y, co)
        else:
            for j in range(3): u = _dir(TAU * j / 3 + i); q = np.round(p + u * 1.6 + Y); brin(b, [p, q], ti[0]); poser(b, q + Y, co)
        for q in range(2): u = _dir(rng.uniform(0, TAU)); brin(b, [o + Y * h * .25, o + u * h * .16 + Y * h * .42, o + u * h * .30 + Y * h * .30], ti[-1])
    for i in range(int(6 + H * 2)): poser(b, np.round(_dir(rng.uniform(0, TAU)) * H * .8 * np.sqrt(rng.random())), gam(th, "herbes", "herbe")[i % len(gam(th, "herbes", "herbe"))])

@famille(1.0, 3, 6, tenue="fin")
def lampes(b, H, th, rng, g):
    """Tiges en crosse qui portent des lampions ; les plus grandes finissent par une ampoule de verre dont la lumière est dedans."""
    V, C = Toile(b), Toile(b); n = int(rng.integers(3, 8)); ti = gam(th, "tiges", "ramille", "bois"); la = gam(th, "lampions", "lueur")
    for i, o in enumerate(spirale(n, H * .55, rng, g)):
        h = max(3, H * (1 if i == 0 else rng.uniform(.45, .9))); u = _dir(np.arctan2(o[2], o[0]) + rng.uniform(-.5, .5)); l = h * rng.uniform(.22, .42); e = np.round(o + u * l + Y * h * .84); m = ti[i % len(ti)]; brin(b, [o - Y, o + Y * h * .55, o + u * l * .35 + Y * h * .98, e], m)
        if h > 9: r = h * .06 + .9; c = e - Y * (r + .8); V.masses(c, (r, r * 1.3, r)); C.masses(c, max(r * .55, .6))
        else: poser(b, e - Y, la[i % len(la)])
        for k in range(1 + int(h > 5)): v = _dir(rng.uniform(0, TAU)); q = np.round(o + v * h * .30 + Y * h * rng.uniform(.45, .7)); brin(b, [o + Y * h * .4, o + v * h * .18 + Y * h * .72, q], m); poser(b, q - Y, la[(i + k + 1) % len(la)])
        for q in range(3): v = _dir(TAU * q / 3 + i); brin(b, [o, o + v * h * .14 + Y * h * .18, o + v * h * .26 + Y * h * .10], ti[-1])
    V.peindre(th["verre"], lambda c: .4 + .4 * c.ny, grain=.4, mode="vide", graine=g); C.peindre(th["coeur"], lambda c: .5, graine=g)
    for i in range(int(4 + H)): poser(b, np.round(_dir(rng.uniform(0, TAU)) * H * .7 * np.sqrt(rng.random())), gam(th, "herbes", "herbe")[i % len(gam(th, "herbes", "herbe"))])

@famille(.80, 3, 6, tenue="fin")
def panaches(b, H, th, rng, g):
    """Tubes annelés d'où sortent de grandes plumes : chaque barbe est un trait, plus clair au bout."""
    T, C = Toile(b), Toile(b); n = int(rng.integers(3, 7)); pl = gam(th, "plumes", "tiges", "bois"); fi = gam(th, "filaments", "lueur"); A = []
    for i, o in enumerate(spirale(n, H * .40, rng, g)):
        h = H * (.62 if i == 0 else rng.uniform(.25, .5)); d = o * .35 + _dir(rng.uniform(0, TAU)) * h * .08; r = h * .05 + .7; p = o + d + Y * h; T.trait([o - Y * 2, o + d * .3 + Y * h * .5, p], [r * .85, r * .9, r * 1.25], t=(0, 1), n=12); m = int(7 + H * .5); l = H * .20 + h * .20
        for j in range(m): v = _dir(TAU * j / m + i); k = rng.uniform(.8, 1.15) * l; A.append(([p + v * r * .7, p + v * k * .42 + Y * k * .75, p + v * k * .95 + Y * k * .70, p + v * k * 1.25 + Y * k * rng.uniform(.05, .35)], j))
        C.masses(p + Y * .8, max(r * .8, .8))
    T.peindre(gam(th, "pied"), lambda c: .35 + .30 * np.sin(c.y * 1.7) + .25 * c.t, grain=.2, graine=g); C.peindre([th["lueur"]], mode="vide", graine=g)
    for P_, j in A: e = brin(b, P_, pl[j % len(pl)].replace("ramille_", "penne_"), gros=.75); e is not None and j % 2 == 0 and poser(b, e - Y, fi[j % len(fi)])

@famille(.70, 3, 7, tenue="fin")
def cierges(b, H, th, rng, g):
    """Colonnes charnues à côtes, bras qui remontent, une corolle au sommet de chacune."""
    n = int(rng.integers(2, 6)); T = Toile(b); x, y, z = T.xyz(); tops = []; co = gam(th, "corolles", "petale")
    def colonne(o, h, r, y0=-3.):
        a, q = np.arctan2(z - o[2], x - o[0]), np.hypot(x - o[0], z - o[2]); t = np.clip((y - y0) / max(h - y0, 1), 0, 1); ray = r * (1 + .13 * np.cos(7 * a)) * np.where(t > .86, np.sqrt(np.clip(1 - ((t - .86) / .16) ** 2, .05, 1)), .88 + .12 * np.sin(t * 9)); D = np.where((y > y0) & (y < h), q - ray, 9); m = D < T.D; T.D[m] = D[m]; T.T[m] = (.35 + .35 * np.cos(7 * a) + .25 * t)[m]; tops.append((o, h))
    for i, o in enumerate(spirale(n, H * .38, rng, g)):
        o = np.round(o); h = H * (.92 if i == 0 else rng.uniform(.3, .75)); r = h * .055 + .55; colonne(o, h, r)
        if h > 6:
            for j in range(int(rng.integers(1, 3))): u = _dir(rng.uniform(0, TAU)); e = np.round(o + u * (r * 2.2 + 1.2)); k = h * rng.uniform(.3, .5); T.trait([o + Y * k, e + Y * k], [r * .6, r * .6], t=(.5, .5), n=5); colonne(e, min(h * .95, k + h * rng.uniform(.2, .4)), max(r * .68, .55), k - r * .5)
    T.peindre(gam(th, "charnu", "feuille"), lambda c: .1 + .7 * c.t + .1 * c.ny, grain=.2, graine=g); a = b.a
    for i, (o, h) in enumerate(tops):
        p = np.array([o[0], np.floor(h), o[2]])
        for k in range(4):
            q = (p + Y * (k - 1) - b.o).astype(int)
            if a[tuple(q)] == 0: poser(b, p + Y * (k - 1), co[i % len(co)]); break
@famille(1.5, 2, 5, tenue="fin")
def boules(b, H, th, rng, g):
    """Coussinets sphériques à côtes, posés en famille, un bouton vif au sommet des plus gros."""
    T, tops = Toile(b), []; x, y, z = T.xyz(); n = int(rng.integers(5, 11))
    for i, o in enumerate(spirale(n, H * 1.15, rng, g)):
        r = H * (.50 if i == 0 else rng.uniform(.17, .40)) + .35; c = o + Y * r * .72; a = np.arctan2(z - c[2], x - c[0]); d = np.sqrt((x - c[0]) ** 2 + ((y - c[1]) * 1.08) ** 2 + (z - c[2]) ** 2); k = int(6 + r * 1.5); D = d - r * (1 + .07 * np.cos(k * a)); m = D < T.D; T.D[m] = D[m]; T.T[m] = (.42 + .34 * np.cos(k * a) + .26 * np.clip((y - c[1]) / r, -1, 1))[m]
        if r > 1.2: tops.append(c + Y * r)
    T.D[y < -1] = 9; T.peindre(gam(th, "charnu", "feuille"), lambda c: c.t, grain=.2, graine=g); co = gam(th, "corolles", "petale"); he = gam(th, "herbes", "herbe")
    for i, p in enumerate(tops):
        for k in range(-2, 3):
            q = np.round(p) + Y * k
            if b.lire(*(int(v) for v in q)) == "air": poser(b, q, co[i % len(co)]); break
    for i in range(int(4 + H * 2)): poser(b, np.round(_dir(rng.uniform(0, TAU)) * H * 1.35 * np.sqrt(rng.random())), he[i % len(he)])

@famille(1.25, 3, 6, tenue="fin")
def buisson_fleuri(b, H, th, rng, g):
    """Arbuste ajouré : on voit ses branches, ses bouquets de feuilles et ses fleurs par grappes."""
    F = Toile(b); n = int(rng.integers(5, 10)); a0 = rng.uniform(0, TAU); br = []; ra = gam(th, "ramille", "bois")
    for i in range(n):
        u = _dir(a0 + 2.399963 * i); l = H * rng.uniform(.35, 1.); h = H * rng.uniform(.42, .92); p = u * l + Y * h; br.append([(0, -1, 0), u * l * .35 + Y * h * .5, p]); F.houppe(p, H * rng.uniform(.10, .20) + .75, .75, rng, 5)
        if rng.random() < .6: q = u * l * .55 + _dir(a0 + i) * H * .24 + Y * h * .55; br.append([u * l * .3 + Y * h * .42, q]); F.houppe(q, H * .10 + .7, .7, rng, 4)
    F.deformer(.6, 3, g); F.effilocher(.8, g + 1); F.D[:, :int(-b.o[1])] = 9; fl = gam(th, "fleurs", "petale")
    F.peindre(th["feuille"], lambda c: .34 + .32 * c.ny + .28 * (c.t - .5) + .22 * c.bruit(5, 2), grain=.5, mode="vide", graine=g, lueurs=[(fl[i % len(fl)], .62, lambda c, i=i: (c.ny > -.1) & (c.bruit(2.6, 5 + i) > .28)) for i in range(2)])
    for i, p in enumerate(br): brin(b, p, ra[i % len(ra)], gros=.55)

def arete(b, pts, bloc, larg):
    """Fronde en trait : une nervure, et des folioles perpendiculaires, une case sur deux, qui raccourcissent vers les deux bouts."""
    from buildkit.toile import courbe
    p = np.asarray(pts, float); L = np.linalg.norm(np.diff(p, axis=0), axis=1).sum(); c = courbe(p, max(6, int(L))); brin(b, p, bloc); d = (p[-1] - p[0]) * (1, 0, 1); w = np.cross(d / (np.linalg.norm(d) + 1e-6), Y)
    if "penne_" in bloc:   # vraie fronde : les folioles sont dans la matière ; les grandes portent des pennes qui retombent
        brin(b, p, bloc, gros=.72, remplace=True)
        for i in range(2, len(c) - 1, 2):
            e = larg * np.sin(np.pi * min(1., .16 + .84 * i / len(c)))
            if e < 1.8: continue
            u = c[i + 1] - c[i - 1]; u /= np.linalg.norm(u) + 1e-6
            for s in (-1, 1): v = w * s + u * .55; brin(b, [c[i], c[i] + v * e * .55 + Y * e * .06, c[i] + v * e - Y * e * .34], bloc, gros=.45)
        return
    for i in range(1, len(c)):
        e = larg * np.sin(np.pi * min(1., .20 + .78 * i / len(c))); u = c[min(i + 1, len(c) - 1)] - c[i - 1]; u /= np.linalg.norm(u) + 1e-6; s = 1 if i % 2 else -1
        if e >= .8: brin(b, [c[i], c[i] + (w * s + u * .55) * e - Y * e * .15], bloc)
@famille(1.45, 2, 6, tenue="fin")
def nid_de_fougeres(b, H, th, rng, g):
    """Fougère au ras du sol : six à dix frondes de tailles mêlées, trois crosses encore fermées, des petites tout autour."""
    n = int(rng.integers(6, 11)); a0 = rng.uniform(0, TAU); ti = [penne_(q) for q in th["feuille"][1:4]]; he = gam(th, "herbes", "herbe")
    for i in range(n): k = rng.uniform(.6, 1.05); u = _dir(a0 + TAU * i / n + rng.uniform(-.2, .2)); arete(b, [(0, -1, 0), u * H * .35 * k + Y * H * .72 * k, u * H * .85 * k + Y * H * .80 * k, u * H * 1.2 * k + Y * H * .42 * k], ti[i % len(ti)], H * .26)
    for i in range(3): u = _dir(a0 + 2.1 * i); h = H * rng.uniform(.6, 1.); c = u * h * .22 + Y * h * .82; brin(b, [u * .3 - Y, u * h * .10 + Y * h * .5] + [c + (u * -np.cos(q * 5.2) + Y * np.sin(q * 5.2)) * h * .20 * (1 - .75 * q) for q in np.linspace(0, 1, 7)], ti[-1])
    for i in range(int(6 + H * 2)): poser(b, np.round(_dir(rng.uniform(0, TAU)) * H * 1.1 * np.sqrt(rng.random())), he[i % len(he)])

@famille(1.25, 3, 6, tenue="fin")
def champignons_touffe(b, H, th, rng, g):
    """Une troupe de champignons : pieds fins et courbes, chapeaux d'une case ; dès huit blocs, les plus grands ont un vrai chapeau en voxels."""
    T, C = Toile(b), Toile(b); n = int(rng.integers(6, 14)); f = ("plat", "cloche", "cone", "bulbe")[g % 4]; f = f if f in _PROFILS else "cloche"; ch = gam(th, "chapeaux", "chapeau"); pi = "rebirth:ramille_ivoire"; fe = [teinte(q) for q in th["feuille"][1:]]; he = gam(th, "herbes", "herbe")
    for i, o in enumerate(spirale(n, H * .85, rng, g)):
        h = max(1.5, H * (.88 if i == 0 else rng.uniform(.18, .74))); d = o * .15 + _dir(rng.uniform(0, TAU)) * h * .16; p = np.round(o + d + Y * h)
        if h > 7: R = h * rng.uniform(.22, .34) + .7; T.trait([o - Y, o + Y * h * .5, o + d + Y * h], [R * .22 + .35, R * .14 + .4, R * .18 + .4], t=(0, 1), n=int(h * 1.4) + 4); mini(C, o + d + Y * h * .9, R, h * (.18 if f == "plat" else .34) + .5, f, rng, .2)
        else:
            brin(b, [o - Y, o + Y * h * .5 + d * .2, p], pi, gros=.75, droit=True); poser(b, p + Y, ch[i % len(ch)])
            if h > 4 and rng.random() < .6: u = _dir(rng.uniform(0, TAU)); q = np.round(o + d * .5 + u * 1.6 + Y * h * .62); brin(b, [o + Y * h * .35, q], pi, droit=True); poser(b, q + Y, ch[(i + 1) % len(ch)])
        for k in range(int(rng.integers(1, 4))): poser(b, np.round(o + _dir(2.1 * k + i)), f"rebirth:houppe_{fe[(i + k) % len(fe)]}[taille={int(rng.integers(1, 4))},vers=b]")
    T.peindre(th["pied"], lambda c: .25 + .6 * c.t, grain=.3, mode="vide", graine=g); C.peindre(th["chapeau"], lambda c: .12 + .55 * c.t + .25 * c.ny + .1 * c.bruit(3), grain=.3, mode="vide", graine=g, lueurs=[(th["taches"][0], .10, lambda c: c.ny > .4), (th["lueur"], .55, lambda c: c.t < .12)])
    for i in range(int(4 + H * 2)): poser(b, np.round(_dir(rng.uniform(0, TAU)) * H * 1.1 * np.sqrt(rng.random())), he[i % len(he)])
# ---------------------------------------------------------------- coraux, chair
@famille(1.0, 3, 6, tenue="fin")
def anemone(b, H, th, rng, g):
    """Une colonne trapue, et des dizaines de bras fins aux bouts lumineux qui penchent tous un peu du même côté."""
    T = Toile(b); r = H * .18 + .8; h = H * .40; c = Y * h; T.trait([(0, -3, 0), (0, h * .5, 0), (0, h, 0)], [r * 1.25, r * .85, r * 1.15], t=(0, 1), k=.6); n = int(12 + H * 2.4); v = _dir(rng.uniform(0, TAU)) * H * rng.uniform(.05, .28); pl = gam(th, "plumes", "tiges", "bois"); fi = gam(th, "filaments", "lueur")
    T.peindre(gam(th, "chair", "corail"), lambda k: .2 + .4 * k.t + .25 * np.sin(np.arctan2(k.z, k.x) * 9) + .1 * k.bruit(4), grain=.3, graine=g)
    for i in range(n):
        q = np.sqrt((i + .5) / n); u = _dir(2.399963 * i); o = c + u * r * 1.05 * q; l = H * rng.uniform(.34, .62); e = brin(b, [o, o + u * l * .35 * q + Y * l * .55, o + u * l * (.35 + .7 * q) + v + Y * l * (1.05 - .75 * q)], pl[i % len(pl)], gros=.7); i % 3 == 0 and poser(b, e + Y, fi[i % len(fi)])

@famille(.80, 3, 6)
def eponge(b, H, th, rng, g):
    """Éponges-tonneaux : parois percées d'alvéoles, bouche évasée, intérieur éclairé."""
    n = int(rng.integers(2, 6))
    for i, o in enumerate(spirale(n, H * .48, rng, g)):
        T, N = Toile(b), Toile(b); h = H * (.95 if i == 0 else rng.uniform(.3, .7)); x, y, z = T.xyz(); t = np.clip(y / h, 0, 1); a = np.arctan2(z - o[2], x - o[0]); q = np.hypot(x - o[0], z - o[2]); R = h * .27 + .8; ray = R * (.62 + .38 * np.sin(np.pi * (.12 + .72 * t)) + .30 * t ** 3) * (1 + .06 * np.sin(6 * a + i)); trou = (np.sin(a * int(5 + R) + np.floor(y / 2.2) * 1.6) * np.sin(y * 1.43) > .50) & (t > .12) & (t < .86)
        T.D[:] = np.where((y > -3) & (y < h * (.95 + .05 * np.sin(3 * a))) & ~trou, np.maximum(q - ray, (ray - 1.35 - q) * (y > 1.5)), 9); T.T[:] = t; N.masses(o + Y * h * .30, (R * .42, h * .16, R * .42)); T.peindre(gam(th, "chair", "corail"), lambda c: .1 + .7 * c.t + .2 * c.ny + .15 * c.bruit(4), grain=.35, graine=g + i); N.peindre([th["lueur"]], mode="vide", graine=g)
@famille(.85, 4, 6, tenue="fin")
def gorgone(b, H, th, rng, g):
    """Éventail de dentelle : une ramure plate qui se divise jusqu'à faire filet ; le pied est plein, le reste n'est que traits."""
    pl = gam(th, "plumes", "tiges", "bois")
    for i in range(int(rng.integers(1, 4))):
        T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); h = H * (1 if i == 0 else rng.uniform(.45, .75)); o = _dir(2.4 * i + g) * H * .32 * (i > 0); P = [(o - Y * 3, np.array([0., 1.]), h * .30, max(h * .045, .8), 0)]; L_ = []
        while P:
            p, d, l, r, k = P.pop(); e = p + (u * d[0] + Y * d[1]) * l + w * rng.uniform(-.06, .06) * l; m = (p + e) / 2 + u * rng.uniform(-.10, .10) * l
            if k < 2 and h > 7: T.trait([p, m, e], [r, r * .85, r * .72], t=(k / 6, (k + 1) / 6), n=max(4, int(l)))
            else: L_.append(([p, m, e], k))
            if k < 5 and l > 1.2:
                for s in ((-.52, .46) if k < 4 else (-.3, .35)): t = np.arctan2(d[0], d[1]) + s * rng.uniform(.75, 1.3); P.append((e, np.array([np.sin(t), np.cos(t)]), l * rng.uniform(.70, .88), max(r * .72, .5), k + 1))
        T.peindre(th["corail"], lambda c: .10 + .85 * c.t + .1 * c.bruit(4), grain=.3, mode="vide", graine=g + i)
        for p, k in L_: e = brin(b, p, pl[(k + i) % len(pl)].replace("ramille_", "penne_" if k >= 3 else "ramille_"), gros=.4 if k >= 3 else .8); k >= 5 and e is not None and poser(b, e + Y, gam(th, "filaments", "lueur")[i % len(gam(th, "filaments", "lueur"))])

@famille(1.5, 3, 5)
def polypes(b, H, th, rng, g):
    """Dômes de corail-cerveau : sillons en méandres, crêtes claires, fond qui luit par endroits."""
    T = Toile(b); n = int(rng.integers(2, 6))
    for i, o in enumerate(spirale(n, H * .95, rng, g)): r = H * (.72 if i == 0 else rng.uniform(.3, .55)) + .5; T.masses(o, (r, min(H, r * 1.05), r))
    T.deformer(.35, 5, g); T.D[:, :int(-b.o[1]) - 1] = 9
    def v(c): m = np.abs(c.bruit(max(3.2, H * .55), 3)); return np.where(m < .10, .05, .45 + .35 * np.clip(m * 2.4, 0, 1) + .15 * c.ny)
    T.peindre(th["corail"], v, grain=.25, graine=g, lueurs=[(th["lueur"], .10, lambda c: np.abs(c.bruit(max(3.2, H * .55), 3)) < .06)])
@famille(1.1, 3, 6, tenue="fin")
def villosites(b, H, th, rng, g):
    """Un tapis de doigts souples, serrés, humides, qui ondulent tous dans le même sens ; un sur deux s'allume au bout."""
    T = Toile(b); n = int(rng.integers(16, 30)); v = _dir(rng.uniform(0, TAU)) * H * rng.uniform(.15, .4); pl = gam(th, "plumes", "tiges", "bois"); fi = gam(th, "filaments", "lueur")
    for i, o in enumerate(spirale(n, H * .95, rng, g)):
        h = H * rng.uniform(.4, .95) * (1.1 - .4 * i / n); p = [o - Y * 2, o + Y * h * .5 + v * .15, o + v + Y * h]
        if h > 5 and i % 3 == 0: r = H * .035 + .55; T.trait(p, [r * 1.2, r, r * 1.1], t=(0, 1), n=8)
        else: e = brin(b, p, fi[i % len(fi)] if i % 3 == 1 else pl[i % len(pl)], gros=.7); i % 2 == 0 and poser(b, e + Y, fi[i % len(fi)])
    T.peindre(gam(th, "chair", "corail"), lambda c: .1 + .75 * c.t + .15 * c.ny, grain=.3, mode="vide", graine=g)
@famille(1.4, 3, 6, tenue="sol")
def os_epars(b, H, th, rng, g):
    """Restes à demi enfouis : une échine qui affleure, trois ou quatre côtes, un os long."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); L_ = H * 1.2; n = int(rng.integers(6, 11))
    for i in range(n):
        s = (i / (n - 1) - .5) * 2; p = u * s * L_ + w * np.sin(s * 2 + g) * H * .2 + Y * H * (.26 - .22 * s * s); T.masses(p, (H * .10 + .5, H * .09 + .5, H * .10 + .5)); T.trait([p, p + Y * H * .2], [H * .05 + .5, .5], t=(.7, 1), n=4)
        if i % 2 and rng.random() < .85:
            for z in (-1, 1): h = H * rng.uniform(.55, .95) * (1 - .5 * s * s); T.trait([p, p + w * z * H * .45 + Y * h * .55, p + w * z * H * .60 - Y * H * .05, p + w * z * H * .45 - Y * H * .45], [H * .04 + .6, H * .045 + .55, .6, .5], t=(.5, 1), n=12)
    q = w * H * .9 + u * H * .4; e = q + _dir(a + rng.uniform(.4, 1.2)) * H * .8 + Y * H * .2; T.trait([q, e], [H * .045 + .55] * 2, t=(.3, .6), n=6); T.masses([q, e], [(H * .09 + .5,) * 3] * 2)
    T.deformer(.3, 3, g); T.peindre(th["os"], lambda c: .28 + .34 * c.ny + .3 * c.bruit(5) + .1 * c.t, grain=.4, graine=g, lueurs=[(th["mousse"][0], .5, lambda c: (c.ny > .4) & (c.bruit(4, 7) > .18))])
@famille(.80, 5, 7, tenue="bloc")
def membrane_tendue(b, H, th, rng, g):
    """Des côtes qui jaillissent d'un même pied, et entre elles une peau tendue, inégale, percée, qui pend. La peau lance qui s'y pose."""
    T, P = Toile(b), Toile(b); n = int(rng.integers(4, 8)); a0 = rng.uniform(0, TAU); arc = TAU if rng.random() < .5 else rng.uniform(2.6, 4.6); C = []
    for i in range(n):
        a = a0 + arc * i / (n if arc == TAU else n - 1) + rng.uniform(-.12, .12); u = _dir(a); h = H * rng.uniform(.62, 1.); l = H * rng.uniform(.46, .72); q = T.trait([u * H * .05 - Y * 4, u * l * .22 + Y * h * .42, u * l * .60 + Y * h * .82, u * l * 1.02 + Y * h * rng.uniform(.86, 1.02)], [H * .055 + .9, H * .04 + .7, H * .028 + .6, .55], t=(0, 1), n=24, k=.8); C.append(q)
        for k in (9, 14, 19): T.masses(q[k], H * .04 + .75)
    for i in range(n if arc == TAU else n - 1):
        A, B_ = C[i], C[(i + 1) % n]; sag = H * rng.uniform(.06, .16)
        for k in range(8, 23):
            p, q = A[k], B_[k]; m = (p + q) / 2 - Y * sag * (k - 6) / 16 - (p + q) * (1, 0, 1) * .04
            if rng.random() < .93: P.trait([p, m, q], [.62, .62, .62], t=(k / 23, k / 23), n=max(6, int(np.linalg.norm(p - q) * 1.4)))
    T.peindre(th["os"], lambda c: .22 + .5 * c.t + .2 * c.ny + .15 * c.bruit(4), grain=.3, graine=g); P.peindre(gam(th, "peau", "feuille"), lambda c: .15 + .7 * c.t + .2 * c.bruit(6), grain=.3, mode="vide", graine=g); fils(b, int(H * .8), H * .3, th["fil"], th.get("bout"), rng, y_min=3)
