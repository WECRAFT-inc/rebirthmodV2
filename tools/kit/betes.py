"""Formes de vie des trente mondes. Un corps par famille, des membres animés, et pour chaque espèce ce qui la rend unique.
python3 tools/kit/betes.py : écrit giant/bete_*.rbm, textures/giant/bete.png et un aperçu dans /tmp/kit/betes.png.
Avant vers +z, sol à y = 0, seize pixels par bloc. Chaque groupe dit son rôle au rendu : speed = rôle, bob = amplitude, pulse = phase.
Rôles : 1 patte, 2 aile, 3 tête, 4 queue, 5 respiration, 6 mâchoire, 7 roulade, 8 tentacule."""
import os, sys
from kit import *
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "mondes"))
from donnees import F
JAMBE, AILE, TETE, QUEUE, SOUFFLE, GUEULE, ROULE, TENT = range(1, 9)
def teinte(c, l=1., s=1., dh=0.):
    r = [int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)]; import colorsys; H, L, S = colorsys.rgb_to_hls(*r); return "#%02x%02x%02x" % tuple(int(round(max(0, min(1, v)) * 255)) for v in colorsys.hls_to_rgb((H + dh) % 1, max(.05, min(.95, L * l)), max(0, min(1, S * s))))
def jaune(c): import colorsys; return .07 < colorsys.rgb_to_hls(*[int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)])[0] < .2
def palette(c):
    """b corps, d dos, v ventre, n nuit (yeux, griffes), a accent, o corne."""
    PX.add("b", c); PX.add("d", teinte(c, .62, 1.05, .015)); PX.add("v", teinte(c, 1.32, .75)); PX.add("n", "#1b1c24"); PX.add("a", teinte(c, 1.05, 1.6, -.05 if jaune(c) else .06)); PX.add("o", "#cfc3ab")
    PX.M.update(b=("b", "worn", ("d", .16)), d=("d", "worn", ("b", .14)), v=("v", "worn", ("b", .12)), n=("n", "worn", ("d", .10)), a=("a", "worn", ("b", .16)), o=("o", "worn", ("v", .10)))
class B(Model):
    def g(s, role, p, amp=0, ph=0, axis="x"): return s.group("", p, axis, role, amp, ph)
    def oeil(s, x, y, z, r=.8, c="amber", q=(1, -1)):
        for k in q: s.c(k * x, y, z, r * .7, r, r, "led_" + c, glow=True)
def patte(m, x, y, z, L, ep, mat="b", pied="d", amp=30, ph=0, genou=0., large=1.25):
    """Patte à deux segments ; genou : avancée du genou en pixels."""
    with m.g(JAMBE, (x, y, z), amp, ph):
        g = genou; m.box((x - ep / 2, y - L * .52, z - ep / 2), (x + ep / 2, y + ep * .5, z + ep / 2), mat) if not g else m.sweep([(x, y + ep * .3, z), (x, y - L * .45, z + g), (x, y - L * .92, z - g * .15)], ep * .5, mat, 4)
        if not g: m.box((x - ep * .4, y - L * .92, z - ep * .4), (x + ep * .4, y - L * .5, z + ep * .4), pied)
        m.box((x - ep * .5 * large, y - L, z - ep * .5 * large), (x + ep * .5 * large, y - L * .88, z + ep * .8 * large), pied)

# ================================================================ familles
def cloporte(m, id):
    n = 7; long = dict(salamandre_de_croute=1.15, tique_doree=.7).get(id, 1.); lar = dict(tique_doree=.9, salamandre_de_croute=.8, crabe_diamant=1.15).get(id, 1.)
    for i in range(n):
        t = i / (n - 1); z = (9 - 18 * t) * long; w = (4.6 + 2.6 * math.sin(math.pi * (.18 + .7 * t))) * lar; hh = 2.2 + 3.2 * math.sin(math.pi * (.15 + .7 * t))
        with m.at(0, 2.2, z, rx=(t - .5) * 26):
            m.cbox((-w, 0, -1.9), (w, hh, 1.7), "d" if i % 2 else "b", 1.5); m.box((-w - .8, -.4, -1.5), (-w + 1.4, 1.4, 1.2), "d"); m.box((w - 1.4, -.4, -1.5), (w + .8, 1.4, 1.2), "d"); m.box((-w * .5, hh - .2, -1.4), (w * .5, hh + .6, 1.2), "a" if i in (2, 4) else "d")
    m.box((-4 * lar, 1.4, -8 * long), (4 * lar, 3, 8 * long), "v")
    for i in range(6):
        for q in (-1, 1): z = (7 - i * 2.9) * long; ph = (i % 2) * .5 + (0 if q > 0 else .25); 
        for q in (-1, 1):
            with m.g(JAMBE, (q * 4 * lar, 2.4, (7 - i * 2.9) * long), 26, (i % 2) * .5 + (0 if q > 0 else .5), "y"): m.sweep([(q * 4 * lar, 2.4, (7 - i * 2.9) * long), (q * 7.4 * lar, 2.6, (7 - i * 3.2) * long), (q * 8.8 * lar, 0, (7 - i * 3.5) * long)], .55, "o", 4)
    with m.g(TETE, (0, 3, 9 * long), 1):
        m.cbox((-3.2, 1.6, 9 * long), (3.2, 5, 12.4 * long), "b", 1); m.box((-2.6, 1, 11.6 * long), (2.6, 2.4, 13 * long), "o"); m.oeil(2.4, 4, 12.3 * long, 1.1, "amber" if id != "crabe_diamant" else "cyan")
        for q in (-1, 1): m.sweep([(q * 1.6, 4.6, 12 * long), (q * 3, 7, 14.4 * long), (q * 5.4, 6.6, 17 * long)], .32, "o", 4)
    if id == "cloporte_de_tourbe":
        for x, z, h_ in ((-2, 2, 4), (2.6, -2, 5.4), (0, -5, 3), (3, 4, 2.6)): m.c(x, 7 + h_ / 2, z, 1, h_, 1, "o"); m.lathe([(2.4, 6.8 + h_), (2.2, 7.8 + h_), (.9, 8.8 + h_)], "a", 8, ("v", "a")) if 0 else None; 
        for x, z, h_ in ((-2, 2, 4), (2.6, -2, 5.4), (0, -5, 3), (3, 4, 2.6)):
            with m.at(x, 6.6 + h_, z): m.lathe([(2.3, 0), (2.1, 1), (.9, 1.9)], "a", 8, ("v", "a"))
    if id == "salamandre_de_croute":
        with m.g(QUEUE, (0, 3, -9 * long), 16, 0, "y"): [m.cbox((-2.6 + i * .5, 1.8, -13 * long - i * 3.6), (2.6 - i * .5, 5 - i * .6, -9.4 * long - i * 3.6), "b" if i % 2 else "d", 1) for i in range(4)]
        for i in range(6): m.box((-.7, 6.6 + (i % 2) * .5, 7 - i * 3), (.7, 7.9, 8.4 - i * 3), "led_orange", glow=True)
    if id == "tique_doree":
        with m.g(SOUFFLE, (0, 5, -4), .05): m.ball(0, 6, -4, 5.4, "a"); m.c(0, 10.6, -4, 4, 1, 4, "v")
    if id == "scarabee_dynamo":
        for q in (-1, 1):
            with m.at(q * .4, 7.2, -1, rz=q * -12): m.cbox((0 if q > 0 else -5, -.4, -8), (5 if q > 0 else 0, 2.2, 7), "a", 1.6)
        for i in range(4): m.torus(0, 8.6, 4 - i * 3, 2.6, .5, "copper", axis="z"); m.c(0, 11.2, 4 - i * 3, 1.2, .8, 1, "led_amber", glow=True)
        m.sweep([(0, 5, 12), (0, 8.6, 15), (0, 12, 14.4)], .9, "o", 4); [m.c(q * 1.2, 12.6, 14.4, .8, 2, .8, "led_white", glow=True) for q in (-1, 1)]
    if id == "crabe_diamant":
        for x, z, h_, rx, rz in ((0, 0, 9, -8, 4), (-3, 2, 6, 10, 22), (3, -2, 7, -16, -20), (-2, -5, 5, -26, 12), (3, 4, 4.6, 22, -18)):
            with m.at(x, 6, z, rx=rx, rz=rz): m.lathe([(1.5, 0), (1.7, h_ * .6), (.3, h_)], "led_cyan", 6, (None, "led_white"), 1, .92)
        for q in (-1, 1):
            with m.g(GUEULE, (q * 5, 3, 9), 14 * q, 0, "y"): m.sweep([(q * 5, 3, 8), (q * 9, 3.6, 12), (q * 7.4, 3.6, 16)], 1.1, "b", 4); m.cbox((q * 7.4 - 2, 1.8, 15), (q * 7.4 + 2, 5.4, 20), "d", 1); m.box((q * 7.4 - .6 * q - .7, 2.6, 20), (q * 7.4 - .6 * q + .7, 4.4, 22.6), "o")

def raie(m, id):
    k = dict(cerf_volant=.92, baleine_plate=1.1).get(id, 1.); mw = "b"; ep = 1.1
    m.cbox((-3.4 * k, 0, -9), (3.4 * k, 3.6, 9), "b", 1.6); m.box((-2.6, 3.4, -7), (2.6, 4.6, 6), "d"); m.box((-2.8, -.5, -7), (2.8, .4, 7), "v"); m.box((-1, 4.4, -8), (1, 5.4, 4), "a")
    for q in (-1, 1):
        with m.g(AILE, (q * 3.2 * k, 1.6, 0), 22 * q, 0, "z"):
            pts = dict(faucheur_de_nuages=((3, 9, -7), (7, 8.6, -8), (11, 6, -9), (15, 1, -11), (19, -6, -13)), cerf_volant=((3, 9, -7), (7, 7, -5), (11, 3, -3), (13, .6, -1)), voilier_d_acide=((3, 8, -9), (7, 9, -9), (11, 10, -7), (14, 9, -3))).get(id, ((3, 9, -8), (7, 8, -7), (11, 5.4, -6), (15, 1, -6), (17, -3, -6)))
            for (x0, a0, b0), (x1, a1, b1) in zip(pts, pts[1:]):
                y0, y1 = 1.9 - (x0 - 3) * .05, 1.9 - (x1 - 3) * .05; e0, e1 = ep * (1 - x0 / 24), ep * (1 - x1 / 24); P = lambda x, y, z: (q * x * k, y, z)
                up = (P(x0, y0 + e0, a0), P(x1, y1 + e1, a1), P(x1, y1 + e1, b1), P(x0, y0 + e0, b0)); dn = (P(x0, y0 - e0, a0), P(x1, y1 - e1, a1), P(x1, y1 - e1, b1), P(x0, y0 - e0, b0)); f = (lambda s_: s_) if q > 0 else (lambda s_: s_[::-1])
                m.face(f(up), "d" if x0 < 7 else mw); m.face(f(dn[::-1]), "v"); m.face(f((dn[0], dn[1], up[1], up[0])), "a" if id == "faucheur_de_nuages" else "d"); m.face(f((dn[2], dn[3], up[3], up[2])), "d")
            x, a, b = pts[-1]; m.box((q * x * k - .5, 1, b), (q * x * k + .5, 2, a), "d"); [m.box((q * (5 + 3 * i) * k - .5, 2.2, -6 + i), (q * (5 + 3 * i) * k + .5, 3.1, 7 - i * 2), "d") for i in range(3)]
    with m.g(TETE, (0, 2, 8), .5):
        m.cbox((-2.8, .2, 8), (2.8, 3.4, 12), "b", 1); m.box((-2.2, -.2, 9), (2.2, .6, 12.6), "v"); m.oeil(2.6, 2.4, 11, 1, "white" if id != "voilier_d_acide" else "lime")
        for q in (-1, 1): m.box((q * 2.2 - .6, .8, 11.6), (q * 2.2 + .6, 2, 15), "d")
    n = 7 if id == "cerf_volant" else 5
    with m.g(QUEUE, (0, 2, -9), 14, 0, "y"):
        m.sweep([(0, 2, -8.6)] + [(0, 2 + .2 * i, -10 - i * (4.4 if id == "cerf_volant" else 3.2)) for i in range(n)], lambda t: .9, "d", 4)
        zf = -10 - (n - 1) * (4.4 if id == "cerf_volant" else 3.2); m.box((-2.4, 2.2, zf - 2.4), (2.4, 3, zf + .6), "a")
        if id == "cerf_volant": [m.box((-1.8 + (i % 2), 1.6 + .2 * i, -13 - i * 4.4), (1.8 - (i % 2), 2.6 + .2 * i, -11.6 - i * 4.4), "a" if i % 2 else "v") for i in range(6)]
    if id == "voilier_d_acide": 
        for i, (z, h_) in enumerate(((4, 7), (0, 10), (-4, 8), (-7.4, 5))): m.box((-.4, 4, z - 1.6), (.4, 4 + h_, z + 1), "a" if i % 2 else "v"); m.c(0, 4 + h_, z, 1.2, .8, 1.2, "led_lime", glow=True)
    if id == "baleine_plate":
        for i in range(5): m.box((-2.6 + i * 1.3 - .3, -1, -4), (-2.6 + i * 1.3 + .3, -.2, 8), "d")
        for x, z in ((1.6, 3), (-1.4, -1), (.8, -5)): m.c(x, 5, z, 1.4, 1, 1.4, "o"); m.c(x, 5.6, z, .7, .5, .7, "n")
        for q in (-1, 1): [m.c(q * 3.5, 2.2, 5 - i * 3, .5, .8, .8, "led_cyan", glow=True) for i in range(4)]
    if id == "raie_des_neiges": [m.box((-.5, 5.2, z - .8), (.5, 6.4 + (i % 2), z + .8), "led_white", glow=True) for i, z in enumerate((3, 0, -3, -6))]

def tortue(m, id):
    H = 8; g = id == "gardien_de_stele"; sc = id == "tortue_de_scorie"
    for x, z, ph in ((5.6, 5.4, 0), (-5.6, 5.4, .5), (5.6, -5.4, .5), (-5.6, -5.4, 0)): patte(m, x, 5.6, z, 5.6, 4, "n" if g else "b", "n" if g else "d", 24, ph)
    if g:
        PX.add("mono", "#34343f"); PX.M["mono"] = ("mono", "plate", 2); m.cbox((-7, 4, -8), (7, 7, 8), "mono", 1); m.cbox((-6, 7, -7), (6, 13, 6.6), "mono", 1); m.cbox((-4, 13, -5), (4, 15.4, 4), "mono", 1)
        for q in (-1, 1): m.box((q * 6.05 - .1, 8.4, -4), (q * 6.05 + .1, 9.2, 4), "led_amber", glow=True); m.box((q * 6.05 - .1, 9.2, -4), (q * 6.05 + .1, 11.4, -3.2), "led_amber", glow=True); m.box((q * 6.05 - .1, 10, 0), (q * 6.05 + .1, 11.8, .8), "led_amber", glow=True)
        with m.g(TETE, (0, 9, 7), 1): m.cbox((-3.6, 6, 7), (3.6, 11, 12), "mono", 1); m.box((-2.4, 8.4, 12), (2.4, 9.4, 12.2), "led_amber", glow=True); m.box((-3, 5, 7.6), (3, 6, 11.4), "n")
        return
    m.cbox((-6.4, 4, -8), (6.4, 6.4, 8), "v", 1.5)
    lay = ((8, 9.2, 6, 3), (7.2, 8.2, 9, 3), (5.4, 6.2, 12, 2.4), (3, 3.8, 14.2, 1.6)) if not sc else ((9.4, 10.6, 6.4, 2.2), (7.6, 8.8, 8.6, 5), (8.8, 9.8, 13.4, 2.4), (6, 6.8, 15.8, 3), (3, 3.6, 18.6, 1.8))
    for i, (w, d, y, t) in enumerate(lay): m.cbox((-w, y, -d), (w, y + t, d), "d" if i % 2 else "b", 2)
    if sc:
        for q in (-1, 1): [m.box((q * 7.7 - .1, 9 + j, -6 + 3.4 * j), (q * 7.7 + .1, 13, -5 + 3.4 * j), "led_orange", glow=True) for j in range(4)]
    else:
        for x, y, z, s_ in ((4, 13.6, 3, 2.4), (-4.6, 12, -3, 3), (1, 15.6, -1, 2), (-2.4, 13.6, 5, 1.8), (6.6, 9.6, -4, 2.6), (-7, 9.4, 3, 2.2)): m.c(x, y, z, s_, s_, s_, "d")
        for x, z in ((2, 2), (-3, -5), (5, -3)): [m.box((x + j * .9 - .3, 14 - abs(x) * .3, z - .3), (x + j * .9 + .3, 16.4 - abs(x) * .3 + j * .6, z + .3), "a") for j in range(3)]
    with m.g(TETE, (0, 7, 8), 1):
        m.cbox((-2.6, 5, 8), (2.6, 9.4, 13.4), "b", 1); m.box((-2.9, 8.6, 9.4), (2.9, 10, 13.8), "d"); m.box((-2, 4.4, 9), (2, 5.4, 13.6), "v"); 
        if sc: m.oeil(2.7, 7.6, 12.4, 1)
        else: m.box((-1.2, 6.4, 13.4), (1.2, 7.2, 13.6), "n")
    with m.g(QUEUE, (0, 6, -8), 12, 0, "y"): m.box((-1.2, 5, -12), (1.2, 7, -8), "b"); m.box((-.7, 5.2, -14.4), (.7, 6.4, -12), "d")

def coureur(m, id):
    li, sa = id == "lievre_de_sel", id == "sauteur_de_maree"; y = 9 if not li else 6.4
    for q, ph in ((1, 0), (-1, .5)): patte(m, q * 2.6, y, -1, y, 2.2 if not sa else 3, "b", "o", 44, ph, genou=-2.6 if not li else 2.4, large=1.3)
    if li: [patte(m, q * 2, y - .4, 5, y - .4, 1.7, "b", "v", 44, ph) for q, ph in ((1, .5), (-1, 0))]
    m.cbox((-3.6, y - 1, -5.4), (3.6, y + 5, 5), "b", 1.6); m.box((-2.8, y + 4.6, -5), (2.8, y + 6, 3), "d"); m.box((-2.6, y - 1.6, -4), (2.6, y - .6, 4), "v")
    if not li:
        for q in (-1, 1):
            with m.g(AILE, (q * 3.6, y + 3.6, 2), 6 * q, .2, "z"): m.box((q * 3.6 - .5, y - .4, -3), (q * 3.6 + .8 * q + .3, y + 4, 2.4), "d"); m.box((q * 3.8 - .4, y - 1.2, -5), (q * 3.8 + .4, y + 1.4, -2), "a")
    with m.g(TETE, (0, y + 4, 4.4), 1):
        if li:
            m.cbox((-2.5, y + 3, 4), (2.5, y + 7.4, 9), "b", 1); m.box((-1.4, y + 3.4, 9), (1.4, y + 5.2, 10.4), "v"); m.oeil(2.5, y + 5.8, 7.6, 1.2, "red")
            for q in (-1, 1):
                with m.at(q * 1.4, y + 7, 5.4, rx=-24, rz=-q * 10): m.box((-.9, 0, -.5), (.9, 8.6, .5), "b"); m.box((-.5, 1, .4), (.5, 7.4, .7), "v")
        else:
            m.sweep([(0, y + 3.4, 3.6), (0, y + 7, 6), (0, y + 10.4, 6)], 1.5, "b", 4); m.cbox((-2.3, y + 9.6, 3.6), (2.3, y + 13.4, 9), "b", 1); m.box((-1.1, y + 9.9, 9), (1.1, y + 11.6, 13), "o"); m.oeil(2.3, y + 12, 7.4, 1.2, "white" if not sa else "magenta")
            for i in range(4):
                with m.at(0, y + 13, 7 - i * 1.6, rx=-18 - i * 16): m.box((-.4, 0, -.6), (.4, 4 - i * .4, .6), "a" if i % 2 else "d")
    with m.g(QUEUE, (0, y + 4, -5), 14, 0, "y"):
        if sa: m.sweep([(0, y + 4, -5), (0, y + 6, -9), (0, y + 10, -11)], .8, "b", 4); m.ball(0, y + 11.6, -11, 2.4, "a"); m.c(0, y + 14, -11, 1, .8, 1, "led_magenta", glow=True)
        elif li: m.ball(0, y + 3.4, -6.4, 1.9, "v"); [m.c(x, y + 6.4, z, .8, 2.2, .8, "led_white", glow=True) for x, z in ((0, -2), (1.4, 1), (-1.4, 1.6))]
        else:
            for i in range(3):
                with m.at((i - 1) * 1.6, y + 4, -5, rx=28 - abs(i - 1) * 6, ry=(i - 1) * 14): m.box((-.9, -.4, -8), (.9, .4, 0), "a" if i == 1 else "d")

def meduse(m, id):
    gaz, lar = id == "nageuse_de_gaz", id == "larve_celeste"; c = dict(nageuse_de_gaz="blue", larve_celeste="orange").get(id, "cyan"); R = 7.4 if not lar else 5
    if lar:
        for i in range(6):
            r = 4.8 * math.sin(math.pi * (.2 + .7 * i / 6)) + .8
            with m.g(QUEUE, (0, 20 - i * 3, 0), 5 + i, i * .08, "x"): m.lathe([(r * .8, 18.6 - i * 3), (r, 19.8 - i * 3), (r * .8, 21.2 - i * 3)], "a" if i % 2 else "b", 8, ("b", "b")); [m.c(q * r, 20 - i * 3, 0, .7, .9, .9, "led_orange", glow=True) for q in (-1, 1)]
        m.oeil(1.6, 21, 4, 1, "white")
    else:
        with m.g(SOUFFLE, (0, 12, 0), .10):
            for a_, y0, R_, mt, al, gl in ((1, 11, R, "b", .55, 0), (.72, 11.4, R * .72, "led_" + c, .5, 1)): m.lathe([(R_ * .86, y0), (R_, y0 + 2), (R_ * .94, y0 + 4.4 * a_), (R_ * .66, y0 + 7 * a_), (R_ * .26, y0 + 8.4 * a_)], mt, 8, (mt, mt), gl, al)
            for i in range(8): a = i * math.pi / 4; m.c(math.cos(a) * R * .95, 11.2, math.sin(a) * R * .95, 1.4, 1.8, 1.4, "a")
            if gaz: [m.ball(x, y, z, r, "led_white", glow=1, alpha=.5) for x, y, z, r in ((2, 15, 1, 1.7), (-2.4, 14, -2, 1.3), (0, 16.4, -1, 1.1))]
    n = 8 if not lar else 5
    for i in range(n):
        a = i * 2 * math.pi / n; r = R * .62 if not lar else 1.6; x, z = math.cos(a) * r, math.sin(a) * r; y0 = 11 if not lar else 4.6; L = 9 + 3 * (i % 2)
        with m.g(TENT, (x, y0, z), 14, i / n): 
            for j in range(4): m.c(x * (1 + j * .05), y0 - (j + .5) * L / 4, z * (1 + j * .05), 1.1 - j * .18, L / 4 + .1, 1.1 - j * .18, "v" if j < 2 else "led_" + c, glow=j >= 2)

def echassier(m, id):
    he, bal, jar = id == "heron_bleu", id == "bal_masque", id == "jardinier"; y = 19
    for i in range(3):
        a = i * 2 * math.pi / 3 + math.pi / 2; x, z = math.cos(a) * 2.6, math.sin(a) * 2.6
        with m.g(JAMBE, (x, y, z), 20, i / 3): m.sweep([(x, y + .6, z), (x * 2.4, y - 7, z * 2.4), (x * 2.1, .8, z * 2.1)], .62, "o" if he else "d", 4); m.c(x * 2.4, y - 7, z * 2.4, 1.9, 1.9, 1.9, "b"); m.c(x * 2.1, .5, z * 2.1 + .5, 2.2, 1, 3, "d")
    m.cbox((-3.8, y - 1, -4.2), (3.8, y + 5, 4.2), "b", 1.8); m.box((-3, y + 4.6, -3.4), (3, y + 6, 3.4), "d"); m.box((-2.8, y - 1.6, -3), (2.8, y - .6, 3), "v")
    with m.g(TETE, (0, y + 5, 2), 1):
        if he:
            m.sweep([(0, y + 4, 2.6), (0, y + 8, 6), (0, y + 12, 4.6), (0, y + 15, 5.4)], 1.1, "b", 4); m.cbox((-1.9, y + 14, 3.6), (1.9, y + 17.2, 8.2), "b", 1); m.box((-.7, y + 14.6, 8.2), (.7, y + 15.8, 17), "o"); m.oeil(1.9, y + 16, 7, 1, "lime")
            with m.at(0, y + 17, 4, rx=-58): m.box((-.5, 0, -.4), (.5, 5.6, .4), "a")
        elif bal:
            m.sweep([(0, y + 4, 1), (0, y + 9, 1.6)], 1, "d", 4); m.cbox((-3.2, y + 8, 1), (3.2, y + 15, 3), "ash", 1); m.box((-2.6, y + 8.6, 3), (2.6, y + 14.4, 3.7), "ash"); [m.box((q * 1.4 - .7, y + 11.4, 3.7), (q * 1.4 + .7, y + 12.6, 3.9), "n") for q in (-1, 1)]; m.box((-1, y + 9.4, 3.7), (1, y + 9.9, 3.9), "n"); [m.sweep([(q * 2.6, y + 14.6, 2), (q * 4.8, y + 18, 1), (q * 4, y + 21, 1.6)], .5, "o", 4) for q in (-1, 1)]
        else:
            m.cbox((-2.6, y + 5, 1), (2.6, y + 9.4, 6), "b", 1); m.oeil(2.6, y + 7.6, 4.6, 1.1, "lime"); m.box((-1.2, y + 5.4, 6), (1.2, y + 6.6, 8.4), "o")
            with m.at(0, y + 9, 3): m.lathe([(6.6, 0), (6, 1.4), (3.4, 3), (.8, 4.4)], "a", 8, ("d", "a"))
    if bal:
        for i in range(6): a = i * math.pi / 3; 
        for i in range(6):
            a = i * math.pi / 3; x, z = math.cos(a) * 3.8, math.sin(a) * 3.8
            with m.g(TENT, (x, y, z), 9, i / 6): m.c(x, y - 4, z, 2.2, 8, .5 if abs(math.sin(a)) > .5 else 2.2, "v"); m.c(x, y - 8.6, z, 1.6, 1.4, .5 if abs(math.sin(a)) > .5 else 1.6, "d")
    if jar: m.cbox((-3, y + 1, -8), (3, y + 6, -4), "o", 1); [m.c(x, y + 7, -6 + z, 1.6, 2.4, 1.6, "led_magenta" if i == 1 else "a", glow=i == 1) for i, (x, z) in enumerate(((-1.8, 0), (0, .8), (1.8, -.6)))]
    if he: 
        for q in (-1, 1): m.box((q * 3.8 - .4, y, -6.4), (q * 3.8 + .4, y + 4.4, 3.6), "a")
        with m.g(QUEUE, (0, y + 3, -4), 8, 0, "y"): m.box((-1.8, y + 2, -9.4), (1.8, y + 3.2, -4), "d")

def poisson(m, id):
    du, la, gl = id == "nageur_des_dunes", id == "lanterne_des_fonds", id == "glisseur_vert"; w = 1.7 if gl else 1.
    m.cbox((-3.4 * w, 1, -5), (3.4 * w, 7.4 if not gl else 5.4, 6), "b", 1.8); m.box((-2.6 * w, .4, -4), (2.6 * w, 1.4, 5), "v"); m.box((-2.4, 7 if not gl else 5, -5), (2.4, 8.4 if not gl else 6, 5), "d")
    with m.g(TETE, (0, 4, 6), .4):
        m.cbox((-3 * w, 1.6, 6), (3 * w, 7 if not gl else 5, 11), "b", 1.4); m.oeil(3 * w, 5 if not gl else 4, 9, 1.3, "cyan" if la else "amber" if du else "lime")
        if la:
            with m.g(GUEULE, (0, 2.4, 6.6), 16, 0, "x"): m.box((-3, .2, 6.6), (3, 1.8, 12.4), "d"); [m.box((x - .3, 1.6, 11.8), (x + .3, 3.6, 12.3), "o") for x in (-2.4, -1.2, 0, 1.2, 2.4)]
            [m.box((x - .3, 2, 11), (x + .3, 3.8, 11.5), "o") for x in (-1.8, -.6, .6, 1.8)]; m.sweep([(0, 7, 8), (0, 12, 10), (0, 12, 15)], .4, "d", 4); m.ball(0, 11, 15.4, 1.6, "led_cyan", glow=1)
        else: m.box((-2.6 * w, 1.2, 10.6), (2.6 * w, 2.4, 11.6), "o")
    with m.g(QUEUE, (0, 4, -5), 20, 0, "y"):
        m.cbox((-2.4, 2, -10), (2.4, 6.4 if not gl else 4.8, -5), "b", 1); m.box((-1.4, 2.6, -14), (1.4, 5.4 if not gl else 4.2, -10), "d")
        m.box((-.4, -1 if not gl else 2.6, -18), (.4, 10 if not gl else 3.8, -13.6), "a") if not gl else m.box((-5, 3, -18), (5, 3.8, -13.6), "a")
    for q in (-1, 1):
        with m.g(AILE, (q * 3.4 * w, 3, 2), 18 * q, .2, "z"): L = 9 if gl else 5; m.box((q * 3.4 * w, 2.6, -2.4), (q * (3.4 * w + L), 3.4, 3), "a"); m.box((q * (3.4 * w + L * .5), 2.4, -4), (q * (3.4 * w + L), 3.2, 1), "d")
    if du:
        with m.at(0, 8, 0, rx=-18): m.box((-.7, 0, -4), (.7, 9, 3), "a"); m.box((-.5, 7, -7), (.5, 11, -1), "d")
        for i in range(4): m.cbox((-3.7, 3, -4 + i * 2.7), (3.7, 7.9, -2.2 + i * 2.7), "d", 1)
    else: m.box((-.4, 6 if gl else 8, -4), (.4, 8 if gl else 11, 2), "a")

def traqueur(m, id):
    ec = id == "ecouteur"; y = 11
    for x, z, ph in ((3.6, 5, 0), (-3.6, 5, .5), (3.6, -5, .5), (-3.6, -5, 0)): patte(m, x, y, z, y, 1.8, "b", "n", 36, ph, genou=2.6 if z > 0 else -2.8, large=1.3)
    m.cbox((-3.4, y - 1.4, -7), (3.4, y + 3.6, 6.4), "b", 1.6); m.box((-2.4, y + 3.2, -6.6), (2.4, y + 5, 5), "d"); m.box((-2.4, y - 2.2, -5), (2.4, y - 1, 4), "v")
    for i in range(5): m.box((-.6, y + 4.6, 4 - i * 2.4), (.6, y + 7 - i * .4, 5 - i * 2.4), "n" if not ec else "o"); 
    if not ec: [m.c(q * 3.5, y + 1.6, 4 - i * 2.8, .5, .9, .9, "led_blue", glow=True) for i in range(4) for q in (-1, 1)]
    with m.g(TETE, (0, y + 2.4, 6), 1):
        m.cbox((-2.6, y - .6, 6), (2.6, y + 4.4, 12), "b", 1); m.box((-1.9, y + .4, 12), (1.9, y + 3, 15), "d")
        with m.g(GUEULE, (0, y + .4, 8), 18, 0, "x"): m.box((-1.8, y - 1.6, 8), (1.8, y - .2, 14.6), "n"); [m.box((x - .25, y - .4, 14), (x + .25, y + .8, 14.5), "o") for x in (-1.4, -.5, .5, 1.4)]
        if ec:
            for q in (-1, 1):
                with m.at(q * 2.2, y + 4, 8, rz=-q * 34, rx=-8): m.box((-2.2, 0, -.6), (2.2, 10, .5), "b"); m.box((-1.5, 1, .4), (1.5, 8.6, .8), "v"); m.box((-1.2, 10, -.5), (1.2, 11.6, .4), "d")
        else:
            for q in (-1, 1):
                with m.at(q * 1.8, y + 4, 8, rz=-q * 20, rx=-34): m.box((-.7, 0, -.5), (.7, 4.6, .5), "n")
    with m.g(QUEUE, (0, y + 2, -7), 18, 0, "y"): m.sweep([(0, y + 2, -6.6), (0, y + 4, -11), (0, y + 2, -16), (0, y + 4, -20)], .8, "d", 4); m.c(0, y + 4.4, -20, 1.4, 1.4, 2, "led_blue" if not ec else "o", glow=not ec)

def brouteur(m, id):
    ma = id == "mastodonte"; y = 10
    zs = ((8, 0), (0, .5), (-8, 0)) if ma else ((6.4, 0), (-6.4, .5))
    for z, ph in zs:
        for q in (-1, 1): patte(m, q * 5.4, y, z, y, 4.4 if ma else 3.4, "b", "d", 24, (ph + (0 if q > 0 else .5)) % 1, large=1.15)
    m.cbox((-7, y - 2, -11 if ma else -9), (7, y + 7, 10 if ma else 8.6), "b", 2.6); m.cbox((-5.6, y + 6.4, -8), (5.6, y + 10, 8.4), "d", 2); m.box((-5.4, y - 3, -8), (5.4, y - 1.6, 7), "v")
    if ma: m.cbox((-4, y + 9.6, 0), (4, y + 13, 7.6), "d", 1.6); [m.c(x, y + 10.6 + k, z, 1.8, 1.6, 1.8, "a") for x, z, k in ((2, -4, 0), (-2.6, -2, 0), (0, 4, 2.8), (3, 3, 2.4), (-1, -7, -.4))]; [m.box((-6 + i * 2.4, y - 5.4, -7 + (i % 2) * 3), (-4.4 + i * 2.4, y - 1.8, 6), "d") for i in range(5)]
    else: [m.box((-7.2, y - 1 + i * 2.2, -8 + i), (7.2, y + .2 + i * 2.2, 7.6 - i), "d") for i in range(3)]
    zf = 10 if ma else 8.4
    with m.g(TETE, (0, y + 4, zf), 1):
        m.cbox((-4, y - 1, zf), (4, y + 6.4, zf + 7), "b", 1.6); m.box((-4.4, y + 5.4, zf + 1), (4.4, y + 7.6, zf + 6), "d"); m.box((-3, y - 2.6, zf + 5), (3, y + 2.4, zf + 10), "v"); m.oeil(4.1, y + 4, zf + 4.6, 1.2); [m.c(q * 1.4, y + .8, zf + 10, .9, .9, .4, "n") for q in (-1, 1)]
        if ma: [m.sweep([(q * 3.6, y - .4, zf + 6), (q * 6.6, y - 2.4, zf + 11), (q * 5.4, y + 2, zf + 15)], 1, "o", 4) for q in (-1, 1)]
        else:
            for q in (-1, 1): m.sweep([(q * 3, y + 7, zf + 3), (q * 7, y + 10, zf), (q * 9.6, y + 6, zf - 2), (q * 8.6, y + 1.4, zf + 2), (q * 6.6, y + 2, zf + 6)], 1.3, "iron", 4); m.c(q * 6.6, y + 2.2, zf + 7, 1, 1, 1, "led_blue", glow=True)
        for q in (-1, 1): m.box((q * 4 - .4, y + 3, zf + .4), (q * 7, y + 4.4, zf + 2.6), "d")
    with m.g(QUEUE, (0, y + 6, -11 if ma else -9), 14, 0, "y"): z0 = -11 if ma else -9; m.box((-.9, y, z0 - 1.6), (.9, y + 6, z0), "b"); m.box((-1.4, y - 3, z0 - 2), (1.4, y + .4, z0 + .2), "a")

def globule(m, id):
    an = id == "anticorps"
    with m.g(ROULE, (0, 6.4, 0), 1 if an else 0):
        m.ball(0, 6.4, 0, 5.4, "b"); m.torus(0, 6.4, 0, 5.4, .7, "a" if an else "d"); 
        if an:
            for a_, e_ in [(i * 45, 0) for i in range(8)] + [(i * 90 + 45, 50) for i in range(4)] + [(i * 90 + 45, -50) for i in range(4)] + [(0, 90), (0, -90)]:
                with m.at(0, 6.4, 0, rx=90 - e_, ry=a_): m.lathe([(1.1, 4.8), (.7, 7), (.2, 9)], "o", 6, (None, "o")); m.c(0, 9.2, 0, .7, .7, .7, "led_red", glow=True)
            m.box((-1.6, 6, 5.2), (1.6, 7.6, 5.8), "n"); 
        else:
            for y_, s_ in ((12, 1), (.9, -1)): m.cyl(0, y_, 0, 4.6, .9, "o"); m.cyl(0, y_ + .3 * s_, 0, 3, .8, "a")
            m.oeil(2, 7.4, 5.3, 1.3, "white")
    if not an: [patte(m, q * 4.6, 4.6, z, 4.6, 1.3, "d", "o", 30, 0) for q in (-1, 1) for z in (-2.6, 2.6)]

def guepe(m, id):
    pa = id == "papillon_d_hier"; y = 5
    m.cbox((-2.6, y, -3), (2.6, y + 4.4, 3), "b", 1.4); 
    with m.g(QUEUE, (0, y + 2, -3), 7, 0, "x"):
        for i in range(4): r = (2.8, 3.1, 2.6, 1.5)[i] * (.5 if pa else 1); m.cbox((-r, y + 2 - r, -6 - i * 2.8), (r, y + 2 + r * .9, -3.2 - i * 2.8), "n" if i % 2 and not pa else "a" if not pa else "d", 1)
        if not pa: m.box((-.3, y + 1.6, -17), (.3, y + 2.2, -14), "o")
    with m.g(TETE, (0, y + 2.4, 3), 1):
        m.cbox((-2.4, y + .4, 3), (2.4, y + 4.4, 6.6), "b" if pa else "n", 1); m.oeil(2.2, y + 3, 5.6, 1.7, "violet" if pa else "amber"); [m.sweep([(q * 1, y + 4.2, 5.6), (q * 2, y + 7, 7.4), (q * 3.4, y + 7.4, 9.4)], .3, "o", 4) for q in (-1, 1)]
        if not pa: [m.box((q * 1 - .5, y - .6, 6), (q * 1 + .5, y + 1, 7.6), "o") for q in (-1, 1)]
    for q in (-1, 1):
        for k_, (z, L, d) in enumerate(((1.4, 13 if not pa else 12, 4 if not pa else 9), (-2, 9 if not pa else 9, 3.4 if not pa else 7))):
            with m.g(AILE, (q * 2, y + 4.2, z), 46 * q if not pa else 58 * q, k_ * .08, "z"):
                mt = "led_white" if not pa else "led_violet"; m.box((q * 2, y + 4.1, z - d * .5), (q * (2 + L), y + 4.4, z + d * .5), mt, glow=True, alpha=.45 if not pa else .8); m.box((q * 2, y + 4, z + d * .5 - .5), (q * (2 + L), y + 4.6, z + d * .5 + .1), "d")
                if pa: m.box((q * (4 + L * .4), y + 4.4, z - d * .2), (q * (4 + L * .7), y + 4.6, z + d * .2), "led_white", glow=True)
    for i in range(3):
        for q in (-1, 1):
            with m.g(JAMBE, (q * 2, y + .4, 1.8 - i * 1.8), 10, i / 3): m.sweep([(q * 2, y + .4, 1.8 - i * 1.8), (q * 4, y - 1, 1.4 - i * 2), (q * 3.4, y - 3.6, .8 - i * 2.2)], .35, "n", 4)
FAM = dict(cloporte=cloporte, raie=raie, tortue=tortue, coureur=coureur, meduse=meduse, echassier=echassier, poisson=poisson, traqueur=traqueur, brouteur=brouteur, globule=globule, guepe=guepe)
if __name__ == "__main__":
    only = set(sys.argv[1].split(",")) if len(sys.argv) > 1 else None
    AT.reset(1024); os.makedirs("/tmp/kit", exist_ok=True); V = []; noms = []; M_ = []
    for f in F:
        if only and f["id"] not in only: continue
        PX.M.update(b=0, d=0) if 0 else None; palette(f["teinte"]); m = B("bete_" + f["id"]); m.D = 1; m.accent = (.8, .8, .8)
        FAM[f["corps"]](m, f["id"]); m.bake(5, -99 if f["corps"] in ("raie", "meduse", "poisson", "guepe") else 0, .8); n = m.rbm(); lo, hi = m.bounds(); print(f["id"], n, "faces", len(m.groups), "groupes", [round(float(v), 1) for v in hi - lo]); M_.append(m); noms.append(f["id"])
    if not only: AT.im.save(os.path.join(ROOT, "textures", "giant", "bete.png"))
    print("atlas", AT.cur)
    im = [m.render(38, 16, 520) for m in M_]; tile(im, "/tmp/kit/betes.png", 7)
