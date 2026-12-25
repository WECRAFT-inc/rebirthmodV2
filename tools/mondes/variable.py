"""Formes bâties avec des blocs de taille variable (tailles.py) : elles passent du plein au fin sans marche, du bloc entier au grain de quatre pixels."""
import numpy as np
from buildkit.assets import famille, _dir, _feuillage, fils, TAU
from buildkit.toile import Toile
from formes import gam
from vivants import spirale
import fin
from fin import brin, poser, penne_
Y = np.array([0, 1., 0])
def _t(l, *a): return [fin.teinte(q, *a) for q in l]
def houppe(b, p, t, n, v="b"): poser(b, np.round(p), f"rebirth:houppe_{t}[taille={int(np.clip(n, 1, 4))},vers={v}]")
def bulbe(b, p, t, n, v="rien"): poser(b, np.round(p), f"rebirth:bulbe_{t}[taille={int(np.clip(n, 1, 4))},vers={v}]")
def pierre(b, p, t, n): poser(b, np.round(p), f"rebirth:rocaille_{t}[taille={int(np.clip(n, 1, 4))}]")
def _vif(th): return [q.split("_")[-1] for q in th.get("filaments", ()) if "filament_" in q] or [fin.teinte(th["lueur"], fin.VIFS)]

@famille(.82, 4, 6, tenue="fin")
def arbre_grappes(b, H, th, rng, g):
    """Arbre à grappes : un tronc mince qui hésite, des bras en éventail, au bout de chacun des fruits de toutes tailles et trois feuilles."""
    V, C = Toile(b), Toile(b); ra = gam(th, "ramille", "bois"); fr = _t(gam(th, "petale")[1:], fin.FLEURS); fr = [fr[g % len(fr)]] * 3 + [_vif(th)[0]]; fe = _t(th["feuille"][1:]); a0 = rng.uniform(0, TAU); n = int(rng.integers(5, 9)); T_ = _dir(a0) * H * .10 + Y * H * rng.uniform(.50, .62)
    brin(b, [-Y * 2, _dir(a0 + 2) * H * .06 + Y * H * .28, T_], ra[0], gros=1.)
    for i in range(n):
        u = _dir(a0 + 2.399963 * i); q = (i + .5) / n; d = T_ * (.55 + .45 * q); l = H * rng.uniform(.24, .42) * (1.15 - .5 * q); e = d + u * l + Y * H * (.10 + .30 * q); brin(b, [d, d + u * l * .55 + Y * H * .16 * (.4 + q), e], ra[i % len(ra)], gros=.7)
        if H > 11 and i % 3 == 0: r = H * .045 + .6; c = e - Y * (r + .6); V.masses(c, (r, r * 1.1, r)); C.masses(c, max(.6, r * .5))
        else: bulbe(b, e - Y, fr[i % 4], 4, "h")
        for k in range(int(rng.integers(3, 7))):   # du plus gros au plus petit en s'éloignant du bras
            s = np.round(e + _dir(TAU * k / 5 + i) * (1 + (k > 3)) - Y * rng.integers(0, 3)); bulbe(b, s, fr[(i + k) % 4], 4 - (k + 1) // 2, "h" if k % 2 else "rien")
        for k in range(4): houppe(b, e + Y * (k == 0) + (_dir(TAU * k / 3 + i) if k else 0) + Y * .4, fe[(i + k) % len(fe)], rng.integers(2, 5), "b")
    V.peindre(th["verre"] if g % 2 else gam(th, "charnu", "feuille"), lambda c: .3 + .5 * c.ny, grain=.4, mode="vide", graine=g); C.peindre(th["coeur"], lambda c: .5, graine=g)

@famille(.95, 3, 6, tenue="fin")
def buisson_houppes(b, H, th, rng, g):
    """Buisson en boule : un cœur de feuillage, puis des houppes de plus en plus petites jusqu'au bord ; quelques baies."""
    fe = _t(th["feuille"][1:]); fe = [fe[g % len(fe)]] * 3 + [fe[(g + 1) % len(fe)]]; ba = _t(gam(th, "petale")[1:], fin.FLEURS)[g % 2]; T = Toile(b); lobes = [(np.zeros(3), H * .52)] + [(o, H * rng.uniform(.26, .42)) for o in spirale(int(rng.integers(2, 6)), H * .62, rng, g)]
    for o, r in lobes: T.masses(o + Y * r * .75, (r * .72, r * .72, r * .72))
    T.deformer(.5, 2.4, g); T.D[:, :int(-b.o[1])] = 9; T.peindre(th["feuille"], lambda c: .3 + .45 * c.ny + .2 * c.bruit(3, 2), grain=.5, mode="vide", graine=g)
    for o, r in lobes:
        for i in range(int(14 + r * r * 5)):
            z = 1 - 1.55 * (i + .5) / (14 + r * r * 5); a = 2.399963 * i; w = np.sqrt(max(0, 1 - z * z)); q = rng.uniform(.82, 1.28); p = o + Y * r * .75 + np.array([np.cos(a) * w, z, np.sin(a) * w]) * r * q
            if p[1] < 0: continue
            n = np.clip(5.6 - 4. * (q - .8) / .48 + rng.uniform(-.6, .6), 1, 4); (bulbe(b, p, ba, rng.integers(1, 3)) if rng.random() < .07 else houppe(b, p, fe[i % 4], round(n), "rien" if q < 1.1 else "b" if z > .3 else ("o" if np.cos(a) > .7 else "e" if np.cos(a) < -.7 else "n" if np.sin(a) > 0 else "s")))

@famille(1.9, 2, 5, tenue="fin")
def eboulis(b, H, th, rng, g):
    """Éboulis : deux ou trois blocs entiers, et autour d'eux des pierres de plus en plus petites, jusqu'au gravier. On le traverse à pied."""
    ro = _t(th["roche"][1:]); ro = [ro[g % len(ro)]] * 3 + [ro[(g + 2) % len(ro)]]; T = Toile(b)
    for i, o in enumerate(spirale(int(rng.integers(1, 4)), H * .8, rng, g)): r = H * (.42 if i == 0 else rng.uniform(.18, .30)) + .3; T.masses(o + Y * r * .2, (r * rng.uniform(.9, 1.3), r * .8, r * rng.uniform(.9, 1.3)))
    T.deformer(.3, 2.5, g); T.D[:, :int(-b.o[1]) - 1] = 9; T.peindre(th["roche"], lambda c: .45 + .25 * c.ny + .15 * c.bruit(3, 2), grain=.25, graine=g, lueurs=[(th["mousse"][1], .6, lambda c: (c.ny > .5) & (c.bruit(4, 2) > .1))])
    for i in range(int(16 + H * 11)): q = np.sqrt(rng.random()); p = _dir(rng.uniform(0, TAU)) * H * 1.75 * q; pierre(b, p, ro[i % 4], round(4.4 - 3.2 * q + rng.uniform(-.9, .9)))

@famille(.78, 4, 6, tenue="fin")
def ombelle(b, H, th, rng, g):
    """Ombelle : une hampe, des rayons en baleines de parapluie, un plateau de feuillage dont le bord s'effiloche en houppes puis en grains."""
    ra = gam(th, "ramille", "bois"); fe = _t(th["feuille"][1:]); vi = _vif(th); m = 1 if H < 9 else int(rng.integers(1, 4))
    for i in range(m):
        o = _dir(2.1 * i + g) * H * .26 * (i > 0); h = H * (1 if i == 0 else rng.uniform(.45, .75)); R = h * rng.uniform(.30, .44) + 1; s = o + _dir(g + i) * h * .06 + Y * h * .78; brin(b, [o - Y * 2, o + _dir(g + i + 2) * h * .05 + Y * h * .4, s], ra[i % len(ra)], gros=1.); n = int(6 + h * .4); T = Toile(b); T.masses(s + Y * h * .10, (R * .72, .75, R * .72)); T.peindre(th["feuille"], lambda c: .4 + .4 * c.ny, grain=.6, mode="vide", graine=g + i)
        for k in range(n): u = _dir(TAU * k / n + i); brin(b, [s - Y * h * .04, s + u * R * .5 + Y * h * .08, s + u * R * .95 + Y * h * .06], ra[k % len(ra)]); k % 2 == 0 and bulbe(b, s + u * R * .95 + Y * (h * .06 - 1), vi[0], rng.integers(1, 4), "h")
        for k in range(int(R * R * 2.2)): a = 2.399963 * k; q = .62 + .5 * np.sqrt(rng.random()); houppe(b, s + _dir(a) * R * q + Y * (h * .10 + rng.integers(0, 2) - .8 * (q > .95)), fe[k % len(fe)], round(4.6 - 3.4 * (q - .6) / .5), "b" if q < .9 else "rien")

@famille(1.5, 2, 5, tenue="fin")
def couvee(b, H, th, rng, g):
    """Couvée : des bulbes serrés, de la bille au tonneau, dans un nid de folioles."""
    fr = _t(gam(th, "corail", "petale")[1:]); fr = [fr[g % len(fr)]] * 3 + [_vif(th)[0]]; fe = _t(gam(th, "charnu", "feuille")[1:]); n = int(rng.integers(4, 9)); T, C = Toile(b), Toile(b)
    for i, o in enumerate(spirale(n, H * .95, rng, g)):
        r = H * (.36 if i == 0 else rng.uniform(.12, .26)) + .3
        if r > 1.05: T.masses(o + Y * r * .7, (r, r * 1.12, r)); C.masses(o + Y * r * .7, r * .5)
        else: bulbe(b, o, fr[i % 4], 4)
        for k in range(int(4 + r * 5)): u = _dir(2.4 * k + i); q = r + rng.uniform(.4, 1.4); p = o + u * q; (bulbe(b, p, fr[(i + k) % 4], 4 - int(q - r > .8) - rng.integers(0, 2), "rien") if k % 3 else houppe(b, p, fe[k % len(fe)], rng.integers(1, 4)))
    T.D[:, :int(-b.o[1]) - 1] = 9; T.peindre(gam(th, "corail"), lambda c: .25 + .5 * c.ny + .2 * c.bruit(3, 2), grain=.3, graine=g, lueurs=[(th["lueur"], .10, lambda c: c.ny > .6)]); C.peindre([th["lueur"]], mode="vide", graine=g)
    for i in range(int(8 + H * 5)): p = _dir(rng.uniform(0, TAU)) * H * 1.5 * np.sqrt(rng.random()); (bulbe(b, p, fr[i % 4], 1 + (i % 5 == 0), "b") if i % 3 == 0 else houppe(b, p, fe[i % len(fe)], rng.integers(1, 3)))

@famille(.42, 4, 6, tenue="fin")
def quenouille(b, H, th, rng, g):
    """Quenouilles : des fuseaux de feuillage serré, larges au milieu, qui finissent en houppes de plus en plus fines."""
    ra = gam(th, "tiges", "ramille", "bois"); fe = _t(th["feuille"][1:]); fl = _t(gam(th, "petale")[1:], fin.FLEURS)
    for i, o in enumerate(spirale(int(rng.integers(1, 5)), H * .30, rng, g)):
        h = H * (1 if i == 0 else rng.uniform(.4, .8)); d = _dir(rng.uniform(0, TAU)) * h * .08; R = h * .085 + .5; brin(b, [o - Y * 2, o + d * .4 + Y * h * .5, o + d + Y * h * .96], ra[i % len(ra)], gros=1.); T = Toile(b)
        T.trait([o + Y * h * .28, o + d * .5 + Y * h * .55, o + d * .9 + Y * h * .84], [R * .55, R, R * .4], t=(0, 1), n=int(h)); T.peindre(th["feuille"], lambda c: .3 + .4 * c.t + .2 * c.ny, grain=.6, mode="vide", graine=g + i)
        for k in range(int(h * 3.4)):
            q = (k + .5) / (h * 3.4); w = np.sin(np.pi * min(1, .10 + .92 * q)) ** .8; c = o + d * q + Y * h * (.20 + .84 * q); u = _dir(2.399963 * k); s = "o" if u[0] > .7 else "e" if u[0] < -.7 else "n" if u[2] > 0 else "s"; p = c + u * (R * w + .75)
            bulbe(b, p, fl[i % len(fl)], rng.integers(1, 3), s) if k % 9 == 4 else houppe(b, p, fe[(k // 5) % len(fe)], round(1.2 + 2.9 * w + rng.uniform(-.6, .6)), s)
        houppe(b, o + d + Y * h * 1.02, fe[0], 2); houppe(b, o + d + Y * (h * 1.02 + 1), fe[1 % len(fe)], 1)
