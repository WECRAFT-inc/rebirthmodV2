"""Formes de pierre, de glace, de sel et de métal. Rien de taillé, rien d'aligné : tout vient d'une érosion, d'une coulée ou d'une cristallisation.
Peinture en grandes plages (la strate, puis l'ombre, puis la mousse sur les dessus), presque sans grain : la forme reste nette de près."""
import numpy as np
from buildkit.assets import famille, _dir, _prisme, _bloc_taille, _PROFILS, fils, TAU
from buildkit.bruit import blanc, fbm
from buildkit.toile import Toile
from formes import base_, gam, haut_
from fin import brin, poser
Y = np.array([0, 1., 0])
def spirale(n, R, rng, g=0.): return [_dir(2.399963 * i + g) * R * np.sqrt((i + .15) / n) * rng.uniform(.85, 1.15) for i in range(n)]
def peau(T, th, g, H, mousse=.5, gamme=None, strate=0., pas=2.6, lueurs=()):
    """La pierre : grandes plages, lits si strate > 0, puis la mousse en nappes franches sur ce qui regarde le ciel."""
    m = th["mousse"]; T.peindre(gamme or th["roche"], lambda c: (1 - strate) * (.44 + .40 * c.bruit(10, 1, 2.)) + strate * (((np.floor((c.y + 1.8 * c.bruit(16)) / pas) * .3819) % 1) * .92) + .16 * c.ny + .07 * c.bruit(3, 2), grain=.32, graine=g,
        lueurs=[*lueurs, *((m[i % len(m)], .94, lambda c, i=i: (c.ny > .42) & (c.bruit(6.5, 20) > .30 - .55 * mousse) & (np.floor(c.bruit(4, 31) * 4 + 8) % len(m) == i)) for i in range(len(m)) if mousse > 0)])
def grappes(b, th, rng, part=.2, haut=None):
    """Grappes de cristal modélisées sur les faces libres de la roche."""
    import fin; cr = th.get("cristaux_fins") or th.get("lampions") or [th["lueur"]]; a = b.a; plein = np.isin(a, [i for i, e in enumerate(b.etats) if e not in ("air", "minecraft:air") and "glass" not in e and "verre" not in e and "cristal" not in e and "[" not in e]); vide = a == 0
    for f, (ax, s) in {"up": (1, 1), "north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1)}.items():
        v = np.roll(plein, s, ax) & vide; i = np.argwhere(v); i = i[(i[:, 1] + b.o[1] >= 0) & (i[:, 1] > 0)]
        for k in i[rng.random(len(i)) < (part if f == "up" else part * .5)]:
            if a[tuple(k)] == 0: a[tuple(k)] = b.id("rebirth:cristal_" + fin.teinte(cr[int(rng.integers(len(cr)))]) + f"[facing={f}]")
def couper(T, b, y=0): T.D[:, :max(0, int(y - b.o[1]))] = 9

# ---------------------------------------------------------------- blocs, bancs, tours
@famille(1.35, 5, 6, tenue="sol")
def chaos(b, H, th, rng, g):
    """Éboulis de gros blocs : ils s'appuient les uns sur les autres et laissent des passages. Mousse dessus, gravats au pied."""
    T, F = Toile(b), Toile(b); n = int(rng.integers(5, 10)); a0 = rng.uniform(0, TAU)
    for i in range(n): q = 0 if i == 0 else H * rng.uniform(.45, 1.05); s = H * (.44 if i == 0 else rng.uniform(.18, .36)) + .5; _bloc_taille(T, _dir(a0 + 2.399963 * i) * q + Y * s * rng.uniform(.30, .75), s, rng, haut=rng.uniform(.75, 1.25))
    if H > 8: p = _dir(a0 + 1.) * H * .45; _bloc_taille(T, p + Y * H * .72, H * .26, rng, haut=.6)
    for i in range(int(8 + H * .6)): s = rng.uniform(.5, .8 + H * .045); _bloc_taille(F, _dir(rng.uniform(0, TAU)) * H * rng.uniform(.6, 1.25) + Y * s * .3, s, rng, faces=8)
    T.deformer(.55, 5, g, 2, True, 1.4); peau(T, th, g, H, .7); peau(F, th, g + 3, H, .35)

@famille(1.75, 5, 6, tenue="sol")
def barre(b, H, th, rng, g):
    """Banc rocheux en lits : une marche après l'autre d'un côté, un surplomb de l'autre. On y monte à pied."""
    T, G_ = Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; L_ = H * rng.uniform(1.15, 1.5); k = rng.uniform(.10, .3); q = q + L_ * k * (s / L_) ** 2 * rng.choice([-1, 1]); n = max(3, int(H / rng.uniform(1.9, 2.8))); T.D[:] = 9
    for i in range(n):
        y0, y1 = H * i / n, H * (i + 1) / n; r = 1 - .62 * i / n; av, ar = H * (.34 - .02 * i + .16 * ((i * 7 + g) % 3) / 2), H * (1.15 * r - .15); c = (ar - av) / 2; e = (ar + av) / 2; l = L_ * (.98 - .12 * i / n) * (1 + .06 * np.sin(i * 2.3 + g)); m = np.sqrt((s / l) ** 2 + ((q - c) / e) ** 2) + .12 * fbm(x, y * .3, z, H * .5 + 3, 2, g + i); d = np.maximum((m - 1) * min(l, e), np.maximum((y0 - (5 if i == 0 else .6)) - y, y - y1 + .35 * fbm(x, 0, z, 6, 2, g))); T.D = np.minimum(T.D, d)
    T.deformer(.5, 3.5, g, 2, True, .5); peau(T, th, g, H, .75, gam(th, "strates", "roche"), .72, H / n)
    for i in range(int(6 + H * .5)): r = rng.uniform(.5, .9 + H * .05); _bloc_taille(G_, u * rng.uniform(-1, 1) * L_ - w * H * rng.uniform(.45, 1.) + Y * r * .3, r, rng, faces=8)
    peau(G_, th, g + 5, H, .3); fils(b, int(H * 2.5), H * .45, th["fil"], th.get("bout"), rng, y_min=2)

@famille(.46, 6, 8, tenue="sol")
def tour_moussue(b, H, th, rng, g):
    """Piton de calcaire : corniches étagées couvertes de végétation, parois en creux, lianes qui tombent de chaque replat."""
    T, F = Toile(b), Toile(b); d = _dir(rng.uniform(0, TAU)) * H * rng.uniform(.02, .12); R = H * rng.uniform(.13, .18) + 1.5; x, y, z = T.xyz(); t = np.clip(y / H, 0, 1); cx, cz = d[0] * t ** 1.4, d[2] * t ** 1.4; a = np.arctan2(z - cz, x - cx); q = np.hypot(x - cx, z - cz); n = int(3 + H / 9); e = t * n; f = e - np.floor(e); ph = rng.uniform(0, TAU, 4)
    ray = R * (1.35 - .85 * t ** 1.3 + .5 * np.exp(-np.clip(y, 0, 999) / (H * .08))) * (1 + .16 * np.sin(2 * a + ph[0]) + .10 * np.sin(3 * a + ph[1] + t * 5)) * (1 + .16 * f ** 3 * np.sin(a + np.floor(e) * 2.1 + ph[2])); T.D[:] = np.maximum(q - ray, y - H * (.97 + .03 * np.sin(2 * a + ph[3]))); T.T[:] = t; T.deformer(1.3, 5, g, 3, True, 2.6); peau(T, th, g, H, .85, gam(th, "strates", "roche"), .35, 3.2)
    haut_de = (b.a != 0) & (np.roll(b.a, -1, 1) == 0) & (np.roll(b.a, -2, 1) == 0); i = np.argwhere(haut_de); i = i[(i[:, 1] + b.o[1]) > H * .15]
    if len(i):
        for k in i[rng.choice(len(i), min(len(i), int(5 + H * .28)), replace=False)]: p = k + b.o; F.houppe(p + Y * 1.2, rng.uniform(1.1, 1.5 + H * .035), .7, rng, 5)
        F.deformer(.8, 3, g); F.effilocher(.9, g); F.peindre(th["feuille"], lambda c: .34 + .32 * c.ny + .28 * c.bruit(5, 2), grain=.8, mode="vide", graine=g, lueurs=[(th["petale"][-2], .06, lambda c: c.bruit(3, 4) > .1)])
    fils(b, int(H * 1.8), H * .22, th["fil"], th.get("bout"), rng, y_min=4, serre=.5)

@famille(.92, 6, 8, tenue="sol")
def arche_rocheuse(b, H, th, rng, g):
    """Arche creusée par le vent : une pile épaisse, une pile mince, un tablier inégal et ses lits. Cinq blocs de passage au moins."""
    T, G_, F = Toile(b), Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); l = H * rng.uniform(.50, .66) + 2; r = H * .115 + 1.1; k = rng.uniform(-.18, .18) * H; m = rng.uniform(-.25, .25)
    T.trait([-u * l * 1.05 - Y * 5, -u * l * .92 + Y * H * .42 + w * k * .4, -u * l * .42 + Y * H * .86 + w * k, u * l * (.1 + m * .3) + Y * H * (.93 + .05 * m), u * l * .62 + Y * H * .68 - w * k * .5, u * l * .95 + Y * H * .30 - w * k, u * l * 1.08 - Y * 5], [r * 2.1, r * 1.55, r * 1.15, r * .85, r * .9, r * .95, r * 1.6], t=(0, 1), n=40, k=1.)
    for s, e in ((-1, 1.5), (1, 1.1)): T.masses(u * s * l * 1.02 - Y * 1.5 + w * (k * .2), (r * 2.1 * e, H * .13 * e + 2, r * 1.8 * e), 1.5)
    T.deformer(1.2, 4.5, g, 3, True, .7); peau(T, th, g, H, .7, gam(th, "strates", "roche"), .6, 2.6)
    for i in range(int(6 + H * .3)): s = rng.uniform(.6, 1. + H * .04); p = u * rng.choice([-1, 1]) * l * rng.uniform(.85, 1.35) + w * H * rng.uniform(-.28, .28); _bloc_taille(G_, p + Y * s * .3, s, rng, faces=8)
    peau(G_, th, g + 2, H, .4); fils(b, int(H * 1.6), H * .28, th["fil"], th.get("bout"), rng, y_min=6, serre=.5)

@famille(.85, 5, 6, tenue="bloc")
def table_de_pierre(b, H, th, rng, g):
    """Rocher-champignon : un pied rongé, un chapeau de roche dure trop large pour lui."""
    T, C = Toile(b), Toile(b); d = _dir(rng.uniform(0, TAU)) * H * .10; r = H * .15 + .9; T.trait([(0, -4, 0), d * .2 + Y * H * .22, d * .8 + Y * H * .5, d + Y * H * .72], [r * 1.9, r * 1.05, r * .72, r * 1.05], t=(0, 1), k=.8); c = d + Y * H * .78; R = H * rng.uniform(.36, .55)
    for i in range(3): _bloc_taille(C, c + _dir(2.4 * i + g) * R * .30 + Y * H * .03 * i, R * rng.uniform(.62, .82), rng, haut=.42)
    T.deformer(.8, 3.5, g, 2, True, .5); C.deformer(.6, 4.5, g, 2, True, .7); peau(T, th, g, H, 0, gam(th, "strates", "roche"), .8, 1.9); peau(C, th, g + 1, H, .8)

@famille(.85, 4, 6)
def tafoni(b, H, th, rng, g):
    """Bloc rongé de cavités rondes, grandes et petites, jusqu'à la dentelle ; l'intérieur est plus sombre."""
    T, I = Toile(b), Toile(b); _bloc_taille(T, (0, H * .42, 0), H * .52, rng, haut=1.05); _bloc_taille(T, _dir(g * 1.3) * H * .42 + Y * H * .22, H * .34, rng); T.deformer(.6, 5, g, 2)
    for i in range(int(18 + H * 1.8)): u = _dir(rng.uniform(0, TAU), rng.uniform(-.1, .8)); r = H * rng.uniform(.05, .15) + .45; I.masses(u / np.linalg.norm(u) * H * rng.uniform(.38, .56) + Y * H * .40, (r, r * .85, r))
    ci = I.D.copy(); T.D = np.maximum(T.D, -I.D); m = th["mousse"]; g_ = gam(th, "strates", "roche"); T.peindre(g_, lambda c: np.where(ci[c.x - T.lo[0], c.y - T.lo[1], c.z - T.lo[2]] < .35, .10 + .12 * c.bruit(4), .42 + .35 * c.bruit(9, 1, 2.) + .2 * c.ny), grain=.3, graine=g, lueurs=[(m[0], .9, lambda c: (c.ny > .5) & (c.bruit(6, 20) > .0))])

@famille(1.45, 5, 6)
def yardang(b, H, th, rng, g):
    """Coque de roche sculptée par un vent qui ne change jamais : proue haute, dos qui file, cannelures dans le sens du souffle."""
    T = Toile(b); a = gam(th, "vent") * TAU if "vent" in th else rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); x, y, z = T.xyz()
    for i in range(int(rng.integers(1, 4))):
        h = H * (1 if i == 0 else rng.uniform(.35, .65)); L_ = h * rng.uniform(1.1, 1.4); o = w * h * rng.uniform(.6, 1.) * rng.choice([-1, 1]) * (i > 0) + u * H * rng.uniform(-.4, .4) * (i > 0); s, q = (x - o[0]) * u[0] + (z - o[2]) * u[2], (x - o[0]) * w[0] + (z - o[2]) * w[2]; t = np.clip((s + L_) / (2 * L_), 0, 1); dos = h * np.where(t < .22, np.sqrt(np.clip(1 - ((.22 - t) / .22) ** 2, 0, 1)), 1 - .86 * (np.clip(t - .22, 0, 1) / .78) ** 1.35); la = h * .30 * np.sin(np.pi * np.clip(t * .92 + .06, 0, 1)) ** .7 * (1.25 - .55 * np.clip(y / h, 0, 1) - .25 * np.exp(-((y / h - .22) / .10) ** 2)) + .5
        T.D = np.minimum(T.D, np.maximum(np.maximum(np.abs(q) - la, (y - dos) * .8), np.abs(s) - L_))
    T.D += .55 * fbm((x * u[0] + z * u[2]) * .22, y * 1.1, (x * w[0] + z * w[2]), 3.4, 2, g); peau(T, th, g, H, .15, gam(th, "strates", "roche"), .85, 1.8)

@famille(2.0, 2, 5, tenue="fin")
def galets(b, H, th, rng, g):
    """Galets et cailloux, du poing à la table ; un sur trois porte un lichen."""
    import fin; n = int(rng.integers(4, 9)); ga = ["rebirth:galets_" + fin.teinte(q) for q in th["roche"][1::2]]
    for i in range(int(8 + H * 4)): fin.poser(b, np.round(_dir(rng.uniform(0, TAU)) * H * 1.8 * np.sqrt(rng.random())), ga[i % len(ga)])
    for i, o in enumerate(spirale(n, H * 1.5, rng, g)):
        T = Toile(b); r = H * (.55 if i == 0 else rng.uniform(.18, .42)) + .25; T.masses(o + Y * r * .25, (r * rng.uniform(.85, 1.35), r * .72, r * rng.uniform(.85, 1.35))); T.deformer(.25, 2.5, g + i); couper(T, b, -1); k = rng.uniform(-.2, .2); T.peindre(th["roche"], lambda c: .5 + k + .22 * c.ny, grain=.2, graine=g + i, lueurs=[(th["mousse"][i % len(th["mousse"])], .9, lambda c: (c.ny > .5) & (i % 3 == 0))])

@famille(1.05, 6, 6, tenue="sol")
def dalles_inclinees(b, H, th, rng, g):
    """Couches redressées par un vieux choc : des plaques parallèles, brisées à des hauteurs différentes, éboulis entre elles."""
    T, G_ = Toile(b), Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); inc = rng.uniform(.45, .85); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; n = int(rng.integers(3, 7)); pas = H * .26 + 1.6
    for i in range(n):
        h = H * rng.uniform(.5, 1.) * (1 - .10 * abs(i - n / 2)); L_ = H * rng.uniform(.38, .72); e = H * .045 + .75; dc = rng.uniform(-.2, .2) * H; f = q - (i - (n - 1) / 2) * pas - y * inc + 1.2 * fbm(s, y, i * 9, 9, 2, g); bo = h * (1 - .35 * (np.abs(s - dc) / L_) ** 2) + 1.6 * fbm(s, 0, i * 31, 4, 2, g + 1); T.D = np.minimum(T.D, np.maximum(np.maximum(np.abs(f) / np.hypot(1, inc) - e, np.abs(s - dc) - L_ * (1 - .25 * np.clip(y / h, 0, 1))), np.maximum(y - bo, -6 - y)))
    peau(T, th, g, H, .55, gam(th, "strates", "roche"), .25, 3.)
    for i in range(int(10 + H * .6)): r = rng.uniform(.5, .8 + H * .05); _bloc_taille(G_, u * rng.uniform(-.8, .8) * H + w * rng.uniform(-.9, .9) * H + Y * r * .2, r, rng, faces=7)
    peau(G_, th, g + 4, H, .3)

# ---------------------------------------------------------------- cristaux, métal
@famille(1.35, 3, 6, tenue="fin")
def druse(b, H, th, rng, g):
    """Lit de cristaux : une croûte de roche, quelques grands prismes au centre, et des grappes sur toutes les faces libres."""
    T = Toile(b); T.masses((0, -H * .10, 0), (H * 1.0, H * .24 + .6, H * 1.0)); T.masses(_dir(g) * H * .5, (H * .45, H * .20 + .5, H * .45)); T.deformer(.8, 4, g, 2, True); peau(T, th, g, H, .2); n = int(rng.integers(4, 8)); s = rng.uniform(.35, .9)
    for i in range(n): q = np.sqrt((i + .2) / n); u = _dir(2.399963 * i + g); l = H * (1.10 - .55 * q) * rng.uniform(.75, 1.1) + 1; _prisme(b, th, u * H * .62 * q, u * (s * q + rng.uniform(0, .2)) + Y, l, l * .085 + .62, int(rng.integers(4, 7)), rng, g + i)
    grappes(b, th, rng, .30)
@famille(.60, 5, 7)
def dendrite(b, H, th, rng, g, plat=None):
    """Métal natif : une croissance en arête de poisson, chaque branche en porte d'autres à angle constant. Rien n'a tordu ce fil, il a poussé."""
    T, L_ = Toile(b), []; n = int(rng.integers(2, 6)); a0 = rng.uniform(0, TAU); an = rng.uniform(.85, 1.15)
    def pousse(p, d, l, r, k, w):
        e = p + d * l
        if r > .85: T.trait([p, (p + e) / 2 + rng.normal(size=3) * l * .025, e], [r, r * .8, max(r * .5, .5)], t=(k / 3, min(1, (k + 1.4) / 3)), n=max(4, int(l)))
        else: L_.append((p, e, k))
        if k >= 3 or l < 2.2: return
        m = int(3 + l / (3.2 + H * .03))
        for i in range(m):
            q = (i + .8) / m; f = p + d * l * q
            for s in (-1, 1):
                v = d * np.cos(an) + w * s * np.sin(an); pousse(f, v / np.linalg.norm(v), l * (.52 - .30 * q) * rng.uniform(.8, 1.15), max(r * .58, .52), k + 1 if l < 9 else k + 1, np.cross(v, np.cross(d, w)) if k else np.cross(d, w))
    for i in range(n): u = _dir(a0 + TAU * i / n); d = u * (rng.uniform(.15, .75) if i else rng.uniform(0, .2)) + Y; d /= np.linalg.norm(d); h = H * (1 if i == 0 else rng.uniform(.45, .8)); pousse(u * H * .05 * (i > 0) - Y * 3, d, h + 3, h * .030 + .75, 0, np.cross(d, _dir(a0 + 1.9 * i)) / (np.linalg.norm(np.cross(d, _dir(a0 + 1.9 * i))) + 1e-9))
    T.masses((0, -1, 0), (H * .16 + 1, 2.4, H * .16 + 1)); T.peindre(gam(th, "metal", "roche"), lambda c: .10 + .72 * c.t + .14 * c.ny + .1 * c.bruit(4), grain=.35, graine=g); ra, fi = gam(th, "metal_fin", "ramille", "roche"), gam(th, "filaments", "lueur")
    for i, (p, e, k) in enumerate(L_): q = brin(b, [p, e], ra[(k + i) % len(ra)]); k >= 2 and i % 7 == 0 and q is not None and poser(b, q + Y, fi[i % len(fi)])

@famille(.85, 6, 8, tenue="sol")
def cubes(b, H, th, rng, g):
    """Cubes de pyrite nés les uns dans les autres : chacun a sa propre orientation, faces striées, arêtes vives, dans leur gangue."""
    T = Toile(b); x, y, z = T.xyz(); n = int(rng.integers(5, 11)); T.D[:] = 9; F_ = np.zeros_like(T.D)
    for i in range(n):
        s = H * (.34 if i == 0 else rng.uniform(.09, .25)) + .8; c = (Y * s * .9 if i == 0 else _dir(2.399963 * i + g) * H * rng.uniform(.22, .52) + Y * s * rng.uniform(.2, 1.3)); q = rng.normal(size=4); q /= np.linalg.norm(q); q = q * (.30, .16, .34, .16) + np.array([.86, 0, 0, 0]); q /= np.linalg.norm(q); A, B_, C_, D_ = q
        M = np.array([[1 - 2 * (C_ * C_ + D_ * D_), 2 * (B_ * C_ - D_ * A), 2 * (B_ * D_ + C_ * A)], [2 * (B_ * C_ + D_ * A), 1 - 2 * (B_ * B_ + D_ * D_), 2 * (C_ * D_ - B_ * A)], [2 * (B_ * D_ - C_ * A), 2 * (C_ * D_ + B_ * A), 1 - 2 * (B_ * B_ + C_ * C_)]]); e = [np.abs((x - c[0]) * M[0, k] + (y - c[1]) * M[1, k] + (z - c[2]) * M[2, k]) for k in range(3)]; d = np.max(e, 0) - s; m = d < T.D; T.D[m] = d[m]; f = np.argmax(e, 0); strie = np.choose((f + 1) % 3, e); T.T[m] = (.30 + .20 * f + .16 * (np.floor(strie / 1.6) % 2) + .30 * ((np.sort(np.array(e), 0)[1] - s) > -1.1))[m]
    G_ = Toile(b); G_.masses((0, -1.5, 0), (H * .62, H * .12 + 1.6, H * .62)); G_.deformer(1.2, 4, g, 2, True); peau(G_, th, g, H, .6); T.peindre(gam(th, "pyrite", "metal", "roche"), lambda c: c.t, grain=.15, graine=g, lueurs=[(th["veine"][0], .012, None)])

@famille(.55, 5, 7)
def vrilles(b, H, th, rng, g, n=None):
    """Tiges qui montent en hélice serrée puis s'ouvrent, effilées comme une corne ; une épine à chaque tour."""
    T, C = Toile(b), Toile(b); n = n or int(rng.integers(2, 6)); s = np.linspace(0, 1, 46)
    for i, o in enumerate(spirale(n, H * .30, rng, g)):
        h = H * (1 if i == 0 else rng.uniform(.4, .8)); a = rng.uniform(0, TAU) + s * TAU * rng.uniform(1.4, 2.4) * rng.choice([-1, 1]); r = h * (.05 + .11 * s ** .7 * (1 - .55 * s)); d = _dir(rng.uniform(0, TAU)) * h * rng.uniform(.05, .22); P = np.array([o + _dir(k) * m + d * q * q + Y * (q * (h + 3) - 3) for k, m, q in zip(a, r, s)]); e = h * .040 * (1 - .75 * s) + .60
        for k in range(45): T.trait([P[k], P[k + 1]], [e[k], e[k + 1]], t=(s[k], s[k + 1]), n=2, k=.3)
        for k in range(6, 44, 5): v = P[k] - (o + d * s[k] ** 2 + Y * P[k][1]); v /= np.linalg.norm(v) + 1e-6; T.trait([P[k], P[k] + v * h * .05 + Y * h * .04], [e[k] * .8, .5], t=(s[k], 1), n=4)
        C.masses(P[-1], .72)
    T.peindre(gam(th, "metal", "bois"), lambda c: .08 + .78 * c.t + .16 * c.ny + .1 * c.bruit(3), grain=.3, graine=g); C.peindre([th["lueur"]], graine=g)

@famille(.85, 4, 6)
def epines(b, H, th, rng, g):
    """Gerbe d'épines courbes, larges au pied, toutes jaillies du même point."""
    T = Toile(b); n = int(rng.integers(6, 13)); T.masses((0, -.5, 0), (H * .20 + 1, H * .10 + 1.2, H * .20 + 1))
    for i in range(n): u = _dir(2.399963 * i + g); q = np.sqrt(i / n); h = H * rng.uniform(.6, 1.) * (1.02 - .38 * q); T.trait([u * H * .05 - Y * 2, u * h * .22 * q + Y * h * .42, u * h * (.42 * q + .05) + Y * h * .76, u * h * (.42 * q + .12) + np.cross(u, Y) * h * .08 + Y * h], [H * .045 + .7, H * .032 + .6, H * .02 + .52, .5], t=(0, 1), n=max(8, int(h)), k=.5)
    T.peindre(gam(th, "metal", "roche"), lambda c: .06 + .82 * c.t ** 1.3 + .14 * c.ny, grain=.3, graine=g, lueurs=[(th["veine"][0], .4, lambda c: c.t > .96)])

# ---------------------------------------------------------------- feu
@famille(.80, 4, 6)
def hornito(b, H, th, rng, g):
    """Petit cône de projections : lambeaux de lave empilés, gueule incandescente, deux coulées qui refroidissent."""
    T, I, V = Toile(b), Toile(b), Toile(b); x, y, z = T.xyz(); a, q = np.arctan2(z, x), np.hypot(x, z); t = np.clip(y / H, 0, 1); ph = rng.uniform(0, TAU, 2); ray = H * (.62 - .46 * t ** .62) * (1 + .12 * np.sin(3 * a + ph[0])); T.D[:] = np.where(y > -4, np.maximum(q - ray, y - H * (.90 + .10 * np.sin(2 * a + ph[1]))), 9)
    for i in range(int(16 + H * 2)): e = rng.uniform(0, 1) ** .8; k = rng.uniform(0, TAU); T.masses(_dir(k) * H * (.62 - .46 * e ** .62) + Y * H * e, (H * .06 + .8, H * .03 + .6, H * .06 + .8), .4)
    T.deformer(.6, 3, g, 2); I.trait([(0, H * .25, 0), (0, H * 1.1, 0)], [H * .10 + .6, H * .14 + .7], n=6); T.D = np.maximum(T.D, -I.D)
    for i in range(2): k = rng.uniform(0, TAU); V.trait([_dir(k + .25 * np.sin(6 * e)) * (H * (.60 - .46 * (1 - e) ** .62) + .3) + Y * H * .92 * (1 - e) for e in np.linspace(0, .97, 9)], [.62, .8, H * .03 + .8], t=(0, 1), n=22)
    peau(T, th, g, H, 0); V.D = np.where(T.D < 1.1, V.D, 9); V.peindre(["minecraft:shroomlight", "minecraft:magma_block", "minecraft:magma_block", th["roche"][1]], lambda c: c.t, grain=.5, graine=g); I.masses((0, H * .30, 0), (H * .12 + .7, 1.2, H * .12 + .7)); L_ = Toile(b); L_.masses((0, H * .34, 0), (H * .12 + .8, .9, H * .12 + .8)); L_.peindre(["minecraft:shroomlight", "minecraft:magma_block"], lambda c: c.bruit(2) + .3, mode="vide", graine=g)
@famille(1.8, 2, 5)
def lave_cordee(b, H, th, rng, g):
    """Lave en cordes : des bourrelets concentriques poussés les uns contre les autres, une fente rouge au milieu."""
    T = Toile(b); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57)
    for j, o in enumerate(spirale(int(rng.integers(2, 5)), H * .9, rng, g)):
        for i in range(5): R = H * (.35 + .24 * i); T.trait([o + (u * np.cos(e) + w * np.sin(e) * .8) * R + Y * H * (.52 - .10 * i) * (.6 + .4 * np.cos(e * .7)) for e in np.linspace(-1.5, 1.5, 9)], [.6, H * .10 + .62, .6], t=(i / 5, i / 5 + .1), n=22)
        T.masses(o - Y * .4, (H * .95, H * .34, H * .95))
    couper(T, b, -1); T.peindre(th["roche"], lambda c: .10 + .42 * c.t + .34 * np.clip(c.ny, 0, 1), grain=.25, graine=g, lueurs=[(th["veine"][0], .8, lambda c: np.abs(c.bruit(5, 8)) < .035)])

# ---------------------------------------------------------------- eau qui dépose, glace
@famille(.80, 4, 6, tenue="sol")
def stalagmites(b, H, th, rng, g):
    """Cierges de calcite : empilements d'assiettes, épaulements, socle de coulures."""
    T = Toile(b); n = int(rng.integers(4, 11))
    for i, o in enumerate(spirale(n, H * .55, rng, g)):
        h = H * (1 if i == 0 else rng.uniform(.2, .75)); r = h * .085 + .75; m = max(6, int(h * .9)); T.trait([o - Y * 3 + Y * (h + 3) * k for k in np.linspace(0, 1, m)], [r * (1.6 - 1.1 * k) * (1.18 if j % 2 else .86) for j, k in enumerate(np.linspace(0, 1, m))], t=(0, 1), n=m * 2, k=.3); T.masses(o - Y, (r * 2.4, r * .9 + .5, r * 2.4), .8)
    T.deformer(.3, 3, g, 2, False, 3.); T.peindre(gam(th, "calcite", "os"), lambda c: .16 + .55 * c.t + .2 * c.ny + .12 * np.sin(c.y * 2.1), grain=.25, graine=g, lueurs=[(th["veine"][0], .03, lambda c: c.t < .25)])
@famille(3.2, 4, 6)
def gours(b, H, th, rng, g, eau="water"):
    """Vasques de calcite en escalier : un mince rebord dentelé, l'eau claire à ras, la suivante un bloc plus bas."""
    n = max(3, int(H)); a = rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); T, E = Toile(b), []; x, y, z = T.xyz()
    for i in range(n):
        h = n - 1 - i
        for j in range(1 if i == 0 else int(rng.integers(2, 4))):
            o = u * (i * 4.6 - n * 2.1) + w * ((j - .8) * 5.6 * (i > 0) + rng.uniform(-1, 1)); R = rng.uniform(2.7, 4.1); ph = rng.uniform(0, TAU); an = np.arctan2(z - o[2], x - o[0]); q = np.hypot(x - o[0], z - o[2]) - R * (1 + .10 * np.sin(5 * an + ph) + .06 * np.sin(9 * an)); so = (q < 0) & (y <= h) & (y > -4); T.D[so] = -1.; T.T[so] = np.clip(-q[so] / 2, 0, 1); E.append((q, h))
    T.peindre(gam(th, "calcite", "os"), lambda c: .92 - .5 * c.t + .12 * c.bruit(4), grain=.25, graine=g); vue = b.a[tuple(slice(l - o, k - o + 1) for l, k, o in zip(T.lo, T.hi, b.o))]
    for q, h in E: m = (q < -1.15) & (y == h) & (np.roll(vue, -1, 1) == 0) & (vue != 0); vue[m] = b.id("minecraft:" + eau) if eau else 0
@famille(1.4, 4, 5, tenue="sol")
def penitents(b, H, th, rng, g):
    """Un champ de lames de glace, toutes penchées vers le même soleil, dentelées, bleues dans l'ombre."""
    T = Toile(b); n = int(rng.integers(9, 18)); a = gam(th, "vent") * TAU if "vent" in th else rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); x, y, z = T.xyz()
    for i, o in enumerate(spirale(n, H * 1.15, rng, g)):
        h = H * rng.uniform(.35, 1.) * (1.1 - .45 * i / n); L_ = h * rng.uniform(.16, .30) + .5; s, q = (x - o[0]) * w[0] + (z - o[2]) * w[2], (x - o[0]) * u[0] + (z - o[2]) * u[2] - y * .22; t = np.clip(y / h, 0, 1); d = np.maximum(np.abs(q) - (h * .05 + .55) * (1 - t) - .30, np.abs(s) - L_ * (1 - t ** 1.6)); d = np.where((y > -3) & (y < h), d, 9); m = d < T.D; T.D[m] = d[m]; T.T[m] = t[m]
    T.D += .28 * fbm(x, y * 2, z, 2.6, 2, g); T.peindre(gam(th, "glace", "verre"), lambda c: .12 + .74 * c.t + .16 * c.ny, grain=.3, graine=g)
@famille(.80, 5, 7, tenue="sol")
def serac(b, H, th, rng, g):
    """Tours de glacier rompues : faces planes, crevasses bleues, neige sur les têtes."""
    T, V = Toile(b), Toile(b); n = int(rng.integers(2, 6))
    for i, o in enumerate(spirale(n, H * .42, rng, g)):
        h = H * (.95 if i == 0 else rng.uniform(.35, .75)); d = np.array(_dir(rng.uniform(0, TAU))) * rng.uniform(0, .22); m = max(2, int(h / 5))
        for k in range(m): q = k / m; _bloc_taille(T, o + d * h * q + Y * h * (q + .5 / m), h * .62 / m + h * .16 * (1 - .4 * q), rng, faces=9, haut=1.25)
    T.deformer(.45, 6, g, 2, False, 1.5); gl = gam(th, "glace", "verre"); T.peindre(gl, lambda c: .30 + .38 * c.bruit(9, 1, 1.6) + .28 * c.ny + .10 * np.clip(c.y / H, 0, 1), grain=.3, graine=g, lueurs=[(gam(th, "bleu", "glace", "verre")[0], .95, lambda c: np.abs(c.bruit(7, 4, 2.4)) < .055), (gam(th, "neige", "glace", "verre")[-1], .96, lambda c: c.ny > .55)])
@famille(1.9, 2, 5)
def congere(b, H, th, rng, g):
    """Congère : dos doux au vent, corniche qui surplombe, rides fines."""
    T = Toile(b); a = gam(th, "vent") * TAU if "vent" in th else rng.uniform(0, TAU); u, w = _dir(a), _dir(a + 1.57); x, y, z = T.xyz(); s, q = x * u[0] + z * u[2], x * w[0] + z * w[2]; L_ = H * 1.75; s = s + H * .8 * (q / L_) ** 2 - H * .2; t = (s + L_) / (L_ * 1.35); e = np.clip(1 - (q / L_) ** 2, 0, 1); dos = H * e * np.where(t < 1, np.clip(t, 0, 1) ** 1.5, 0) + .25 * np.sin(s * 2.1); sous = np.where(t > .86, H * e * (t - .86) / .14 * .62, -3); T.D[:] = np.where((t > 0) & (t < 1) & (y > -2) & (dos > .55), np.maximum(y - dos, sous - y), 9); T.T[:] = np.clip(y / H, 0, 1)
    T.peindre(gam(th, "neige", "dune", "os"), lambda c: .35 + .45 * c.t + .25 * c.ny, grain=.25, graine=g)

# ---------------------------------------------------------------- le temps arrêté
@famille(.92, 5, 8, tenue="libre")
def eclatement(b, H, th, rng, g):
    """Un rocher en train d'exploser, et qui n'a jamais fini : le cœur luit, les éclats restent en l'air, les plus petits les plus loin."""
    T, C = Toile(b), Toile(b); c = Y * H * .40; C.masses(c, H * .10 + .8); C.deformer(.5, 3, g)
    for i in range(int(26 + H * 1.6)):
        y = 1 - 1.75 * ((i * .618) % 1); a = 2.399963 * i; k = np.sqrt(max(0, 1 - y * y)); d = np.array([np.cos(a) * k, y, np.sin(a) * k]); q = (i / (26 + H * 1.6)) ** .7; p = c + d * H * (.20 + .36 * q) * rng.uniform(.92, 1.08); s = H * (.078 - .062 * q) * rng.uniform(.75, 1.2) + .42
        if p[1] < s * .4: p[1] = s * .4
        _bloc_taille(T, p, s, rng, faces=8)
    for i in range(6): s = H * rng.uniform(.08, .16) + .5; _bloc_taille(T, _dir(1.1 * i + g) * H * rng.uniform(.10, .34) + Y * s * .2, s, rng)
    peau(T, th, g, H, .3, lueurs=[(th["veine"][0], .55, lambda k: np.hypot(np.hypot(k.x, k.z), k.y - H * .40) < H * .24)]); C.peindre(th["coeur"], lambda k: .5 + .5 * k.bruit(2), graine=g)
@famille(1.0, 3, 7, tenue="libre")
def eclaboussure(b, H, th, rng, g):
    """La goutte vient de tomber : une couronne mince, des pointes, une perle au bout de chacune, et la colonne qui remonte au centre."""
    T, P = Toile(b), Toile(b); R = H * .46 + 1; n = int(rng.integers(9, 15)); x, y, z = T.xyz(); a, q = np.arctan2(z, x), np.hypot(x, z); bo = H * (.40 + .10 * np.cos(n * a)); ray = R * (.80 + .34 * np.clip(y / H, 0, 1)); T.D[:] = np.where((y > -2) & (y < bo), np.abs(q - ray) - .62, 9); T.T[:] = np.clip(y / H, 0, 1); T.masses((0, -.6, 0), (R * 1.3, 1.2, R * 1.3))
    for i in range(n): u = _dir(TAU * i / n); h = H * rng.uniform(.5, .74); T.trait([u * R * .92 + Y * H * .42, u * R * 1.16 + Y * h], [.75, .55], t=(.5, .8), n=6); e = H * rng.uniform(.06, .24); P.masses(u * (R * 1.16 + e * .4) + Y * (h + e), rng.uniform(.6, .8 + H * .03))
    T.trait([(0, 0, 0), (0, H * .55, 0)], [H * .07 + .7, .7], t=(.2, .9), n=8); P.masses([(0, H * .74, 0), (0, H * .95, 0)], [(H * .055 + .7,) * 3, (H * .03 + .6,) * 3]); T.peindre(gam(th, "fige", "verre"), lambda c: .1 + .8 * c.t + .12 * c.ny, grain=.3, graine=g); P.peindre(gam(th, "fige", "verre")[-3:] + [th["lueur"]], lambda c: .3 + .6 * c.bruit(2), graine=g)
@famille(1.15, 4, 6, tenue="sol")
def cernes(b, H, th, rng, g):
    """Souche pétrifiée, sciée net par une faille : tous ses anneaux, un par an, et la fente qui les traverse. Deux tranches ont glissé."""
    T = Toile(b); x, y, z = T.xyz(); ph = rng.uniform(0, TAU, 3)
    def tranche(o, R, h, inc, e0=-4.):
        a = np.arctan2(z - o[2], x - o[0]); q = np.hypot(x - o[0], z - o[2]); bo = 1 + .09 * np.sin(3 * a + ph[0]) + .05 * np.sin(8 * a + ph[1]); top = h + (x - o[0]) * inc[0] + (z - o[2]) * inc[1]; fe = (np.abs(((a - ph[2] + np.pi) % TAU) - np.pi) * q < .6) & (q > R * .12); d = np.where((y > o[1] + e0 + (x - o[0]) * inc[0] * (e0 > -3)) & ~fe, np.maximum(q - R * bo * (1 + .35 * np.exp(-np.clip(y - o[1], 0, 99) / (H * .25))), y - top), 9); m = d < T.D; T.D[m] = d[m]; T.T[m] = np.where(y > top - 1.6, .5 + .42 * np.sin(q / bo * (TAU / 2.6)), .15 + .12 * np.sin(a * 11))[m]
    R = H * rng.uniform(.62, .80); tranche((0, 0, 0), R, H * .72, (rng.uniform(-.12, .12), rng.uniform(-.12, .12)))
    for i in range(2): u = _dir(rng.uniform(0, TAU)); tranche(u * R * rng.uniform(1.15, 1.3), R * rng.uniform(.34, .5), H * rng.uniform(.22, .42), (u[0] * -.35, u[2] * -.35))
    T.peindre(gam(th, "cerne", "os"), lambda c: c.t, grain=.15, graine=g, lueurs=[(gam(th, "ecorce", "bois")[1], .95, lambda c: c.ny < .35), (th["veine"][0], .30, lambda c: (c.ny > .5) & (np.abs(c.t - .5) < .06))])
@famille(1.35, 5, 6, tenue="sol")
def pave_de_colonnes(b, H, th, rng, g):
    """Chaussée de prismes : un sol de colonnes coupées à des hauteurs voisines, une marche à la fois, jusqu'aux plus hautes."""
    T = Toile(b); x, y, z = T.xyz(); e = 2.6 + H * .10; R = H * 1.15; n = int(np.ceil(R / e)) + 1; best = np.full(x.shape, 1e9); hau = np.zeros(x.shape); ide = np.zeros(x.shape); d2 = best.copy(); f = _dir(rng.uniform(0, TAU)); k = 0
    for i in range(-n, n + 1):
        for j in range(-n, n + 1):
            p = np.array([(i + .5 * (j % 2)) * e + rng.uniform(-.25, .25) * e, 0, j * e * .87 + rng.uniform(-.25, .25) * e]); r = np.hypot(p[0], p[2]); k += 1
            if r > R: continue
            h = H * np.clip(1.05 - (np.hypot(p[0] - f[0] * R * .4, p[2] - f[2] * R * .4) / R) ** 1.3 * 1.05 + rng.uniform(-.09, .09), .02, 1.); q = np.hypot(x - p[0], z - p[2]); m = q < best; d2 = np.where(m, best, np.minimum(d2, q)); hau[m] = np.round(h); ide[m] = (k * .618) % 1; best = np.where(m, q, best)
    T.D[:] = np.where((y > -5) & (y <= hau) & (best < e * .95), -1, 9); joint = d2 - best; T.T[:] = np.where(y >= hau, .62 + .25 * ide, np.where(joint < .8, .12, .30 + .22 * ide)); m = th["mousse"]; T.peindre(gam(th, "colonne", "roche"), lambda c: c.t, grain=.15, graine=g, lueurs=[(m[0], .95, lambda c: (c.ny > .3) & (c.bruit(6, 20) > .18))])
