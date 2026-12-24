"""Combinaisons portées (EVA, E.T, hazmat), jetpack et lampe : pièces posées membre par membre, un texel par pixel de peau.
python3 tools/kit/armures.py : écrit giant/armure_*.rbm, textures/giant/armure.png et un aperçu dans /tmp/kit/armures.png.
Repère de chaque membre : pivot à l'origine, y vers le haut, visage vers +z ; +x = côté gauche du joueur."""
import sys
from kit import *
G8 = ("head", "body", "rarm", "larm", "rleg", "lleg", "rboot", "lboot")      # ordre lu par SuitGear
OFF = dict(head=(0, 24, 0), body=(0, 24, 0), rarm=(-5, 22, 0), larm=(5, 22, 0), rleg=(-1.9, 12, 0), lleg=(1.9, 12, 0), rboot=(-1.9, 12, 0), lboot=(1.9, 12, 0))
def pix(name, rows, pal):
    """Petite image écrite à la main."""
    im = Image.new("RGBA", (len(rows[0]), len(rows))); [im.putpixel((x, y), h(pal[c])) for y, r in enumerate(rows) for x, c in enumerate(r)]; AT.put(name, im)
pix("v_eva", ["aabbbbbcca", "abbccddcba", "bbcddddcbb", "bccdeedccb", "bcceffdcba", "abbcddccba", "aabbccbbaa"], dict(a="#3a2413", b="#7c4a1e", c="#b8772c", d="#e2a640", e="#ffd97a", f="#fff6d0"))
pix("v_haz", ["aaabbbbaaa", "aabbccbbaa", "abbccccbda", "abbbccbbea", "aabbbbbbda", "aaabbbbaaa"], dict(a="#15171d", b="#20242d", c="#2d3440", d="#5e7c8c", e="#cfeef6"))
pix("v_dome", ["aabbbbbbbbaa", "abbccccccbba", "bbccddddccbb", "bccdeeeddcbb", "bccdeffeedcb", "bbcddeefedcb", "bbccddeeddcb", "abbccdddccba", "aabbbccccbaa"], dict(a="#4a2d14", b="#8a5420", c="#c48030", d="#e8a93e", e="#ffd36c", f="#fffbe2"))
pix("v_dome_c", ["abbcca", "bbccdb", "bccdeb", "bccddb", "bbccdb", "abbcba"], dict(a="#3a2413", b="#6e431c", c="#a5692a", d="#cf9238", e="#f4c564"))
pix("et", ["aaaa.aaaaa", "a......a..", "aaa....a..", "a......a..", "aaaa...a.."], {".": "#555866", "a": "#ffd36c"})
pix("scr_a", ["abbbbbba", "bccbbdbb", "bcbbdbdb", "bbbbbbbb", "bdddddbb", "abbbbbba"], dict(a="#0a1a22", b="#0f2b36", c="#5fe6ff", d="#c4fbff"))
pix("scr_b", ["abbbba", "bcdcdb", "bdcbbb", "bbbcdb", "abbbba"], dict(a="#0c1410", b="#12301f", c="#5dff96", d="#d6ffe2"))
pix("biom", ["aaa..aaa", "aaa..aaa", ".aa..aa.", "...aa...", "...aa...", "..aaaa..", "..aaaa.."], {".": "#d9b84a", "a": "#22242b"})
def insigne(k, n):
    """Insigne de grade : n barrettes, étoiles ou chevrons, en gris clair (teinté en jeu)."""
    pat = dict(bar=["ab", "ab", "ab", "ab", "ab"], star=[".a.", "aba", "aaa", ".b.", "b.b"], chevron=["...", ".a.", "aba", "b.b", "..."])[k]; w = len(pat[0]); rows = [".".join([r] * n).center(15, ".") for r in pat]
    im = Image.new("RGBA", (15, 5)); [im.putpixel((x, y), h({"a": "#ffffff", "b": "#b8b8b8"}[c])) for y, r in enumerate(rows) for x, c in enumerate(r) if c != "."]; AT.put(f"rk_{k}_{n}", im)
KINDS = ("bar", "star", "chevron"); [insigne(k_, n_) for k_ in KINDS for n_ in range(1, 5)]

def cote(m, g):
    """Repère du membre droit, ou son miroir. Bras un rien plus épais que le buste, jambe gauche un rien plus fine que la
    droite : deux pièces voisines ne se retrouvent jamais dans le même plan."""
    return m._X(m, np.diag((-1. if g[0] == "l" else 1., 1., 1.025 if "arm" in g else .972 if g[0] == "l" else 1.)), np.zeros(3))
def et(m, g):
    B = m.box
    if g == "head":
        B((-5, -.6, -5), (5, 9.4, 3), "suit"); B((-5.4, 6.6, 2.4), (5.4, 9.8, 5.8), "suit"); [B((min(q * 3.6, q * 5.4), -.8, 2.4), (max(q * 3.6, q * 5.4), 6.6, 5.6), "suit") for q in (-1, 1)]
        B((-3.6, 1.2, 3), (3.6, 6.7, 4.8), "under", front=dict(south="v_eva")); B((-3.7, -.8, 2.8), (3.7, 1.5, 5.3), "under"); B((-3.6, -1, 2.8), (3.6, 1.4, 6), "slate"); B((-1.6, -1.4, 5.6), (1.6, .9, 7), "under"); B((-1, -.9, 7), (1, .4, 7.4), "cop")
        for q in (-1, 1):
            with m.at(q * 2.7, .1, 6.2, ry=q * 24): B((-1, -.9, -.6), (1, .8, .9), "coal")
        B((-1.4, 9.4, -5.6), (1.4, 10.4, 5.2), "tint"); B((-5.6, 9.2, -1.8), (5.6, 10, 1.2), "under"); B((-1.8, 8.4, 5.6), (1.8, 10.2, 6.3), "slate"); B((-1, 8.8, 6.3), (1, 9.6, 6.5), "led_cyan", glow=True)
        for q in (-1, 1):
            a = lambda x: q * x
            B((a(5), 1.8, -2.8), (a(6.6), 7, 2), "under"); B((a(6.6), 2.6, -2), (a(7.4), 6.2, 1.2), "suit"); B((a(5.2), 4.2, 2), (a(6.6), 6, 3.4), "slate"); B((a(5.4), 4.5, 3.4), (a(6.4), 5.7, 3.6), "led_white", glow=True); B((a(4.8), -.9, -4.4), (a(5.8), 1.6, 3.4), "cop")
        B((6, 6.8, -1.6), (6.9, 12.4, -.7), "under"); B((5.9, 12.4, -1.7), (7, 13.5, -.6), "led_red", glow=True)
        B((-3.4, .6, -6.6), (3.4, 6.2, -5), "slate"); B((-2.4, 1.6, -7), (2.4, 5.2, -6.6), "ribs_d"); B((-4.6, 6.8, -5.8), (4.6, 8.2, -5), "cop")
    elif g == "body":
        B((-4.75, -11.6, -2.75), (4.75, .15, 2.75), "under"); B((-4.95, -5.8, 1.8), (4.95, -.4, 3.7), "suit"); B((-4.6, -9.8, 1.8), (4.6, -5.8, 3.2), "denim"); B((-4.9, -7, 2.4), (4.9, -6.2, 3.6), "ash")
        B((-5.05, -11.6, -3), (5.05, -9.8, 3.3), "coal"); B((-1.5, -11.9, 3.1), (1.5, -9.6, 4), "cop"); B((-.7, -11.2, 4), (.7, -10.2, 4.2), "gold")
        B((-2.9, -5.2, 3.6), (2.9, -1.3, 5.3), "slate"); m.face(((-2.4, -4.2, 5.36), (.9, -4.2, 5.36), (.9, -1.8, 5.36), (-2.4, -1.8, 5.36)), "scr_a", 1); B((1.4, -2.7, 5.3), (2.4, -1.8, 5.7), "led_amber", glow=True); B((1.4, -4.2, 5.3), (2.4, -3.2, 5.7), "red")
        for q in (-1, 1):
            a = lambda x: q * x
            B((a(2.4), -.6, -3.4), (a(4.4), 1, 4), "tint"); B((a(4.4), -9.6, -2.2), (a(5.1), -1.4, 2.2), "slate")
            with m.at(a(3.4), .4, 3.4, rz=q * 18, rx=-16): B((-2.4, -1.2, -.6), (2.4, 1.4, .8), "cop")                       # col relevé
            with m.at(a(3), .2, -3, rz=q * 14, rx=14): B((-2.6, -1, -.8), (2.6, 1.6, .6), "slate")
            m.hose([(a(2.6), -4.6, 4.6), (a(4.6), -6.6, 4.4), (a(5.6), -5.6, 1), (a(4.4), -3.6, -3.4)], .75, "rubber", collar="cop")
        with m.at(5.2, -11, .2, rz=9): B((-.4, -3, -1.8), (1.9, .9, 1.8), "cop"); B((-.2, -.2, -2), (2.1, 1.2, 2), "tint"); B((1.7, -.6, -.6), (2.3, .3, .6), "gold")
        with m.at(-5.2, -11, .2, rz=-9): B((-1.9, -2.6, -1.8), (.4, .9, 1.8), "slate"); B((-2.1, -.2, -2), (.2, 1.2, 2), "suit"); B((-2.3, -2, -1), (-1.8, -1, 1), "led_green", glow=True)
        with m.at(0, -11.4, 3.2, rx=-6): B((-2, -2.6, -.4), (2, .2, .5), "cop"); B((-2.2, -3, -.3), (2.2, -2.4, .7), "coal")
        # sac de survie
        B((-4.4, -10, -7.4), (4.4, .4, -2.7), "suit"); B((-3.6, .4, -6.8), (3.6, 1.6, -3.2), "slate"); B((-4.9, -8.6, -6.8), (4.9, -7.2, -3), "coal"); B((-4.9, -2.6, -6.8), (4.9, -1.4, -3), "tint")
        for q in (-1, 1): m.cbox((q * 3 - 1.5, -9.4, -9.4), (q * 3 + 1.5, -1.4, -7), "slate", .5); B((q * 3 - 1.7, -7.8, -9.6), (q * 3 + 1.7, -6.8, -6.9), "cop"); B((q * 3 - 1.7, -3.6, -9.6), (q * 3 + 1.7, -2.6, -6.9), "cop"); B((q * 3 - .8, -1.4, -8.8), (q * 3 + .8, -.4, -7.6), "coal")
        m.face(((2.3, -1.25, -7.46), (-2.3, -1.25, -7.46), (-2.3, .3, -7.46), (2.3, .3, -7.46)), "et", stretch=True)
        B((-1.3, -8.4, -8.2), (1.3, -2.2, -7.2), "under"); [B((-.7, -3.6 - i * 1.4, -8.5), (.7, -2.8 - i * 1.4, -8.2), "led_" + c, glow=True) for i, c in enumerate(("green", "green", "amber", "red"))]
    elif g in ("rarm", "larm"):
        with cote(m, g):
            B((-3.55, -9.6, -2.55), (1.45, 1.9, 2.55), "under")
            with m.at(-1.4, 1.6, 0, rz=8): B((-2.7, -2.2, -3.2), (2.6, 1.3, 3.2), "suit"); B((-3.1, -.6, -2.2), (2, 1.7, 2.2), "suit_c"); B((-3.2, -2.9, -2.9), (1.8, -1.9, 2.9), "cop")
            B((-4, -7.4, -2), (-3.4, -1.4, 2), "suit_c"); B((-3.7, -3.4, -2.8), (1.6, -2.4, 2.8), "tint")
            B((-3.9, -8.4, -2.9), (1.7, -5, 2.9), "slate"); B((-3.2, -8, 2.7), (1, -5.4, 3.5), "suit"); B((-4.1, -5.6, -3), (1.8, -4.8, 3), "coal"); B((-4, -9.2, -3), (1.8, -8.3, 3), "cop")
            B((-3.6, -10.9, -2.7), (1.6, -9.2, 2.7), "coal"); B((-3.3, -10.6, 2.6), (1.2, -9.4, 3.1), "slate"); B((-3.9, -10.5, -1.8), (-3.5, -9.4, 1.8), "suit")
        if g == "larm": m.face(((-.9, -7.7, 3.56), (3, -7.7, 3.56), (3, -5.7, 3.56), (-.9, -5.7, 3.56)), "scr_b", 1)
    elif g in ("rleg", "lleg"):
        with cote(m, g):
            B((-2.55, -9.4, -2.55), (2.45, -.1, 2.55), "under"); B((-2.5, -4.4, 2.2), (2.3, -.9, 3.2), "suit"); B((-3.1, -4.6, -2), (-2.5, -1.2, 2), "slate"); B((-2.75, -5.4, -2.75), (2.5, -4.4, 2.75), "tint")
            with m.at(-.1, -6.6, 2.8, rx=-8): B((-2.6, -1.5, -.6), (2.5, 1.5, 1), "suit"); B((-2, -.9, 1), (1.9, .8, 1.4), "suit_c"); B((-2.7, -1.9, -.5), (2.6, -1.3, 1.1), "cop")
            B((-2.75, -8.9, -2.75), (2.5, -8, 2.75), "ash"); B((-3, -7.8, -1.6), (-2.5, -5.4, 1.6), "coal"); B((-2.2, -4, -3.1), (2.1, -1, -2.5), "suit_c")
    else:
        with cote(m, g):
            B((-2.8, -12.1, -2.8), (2.5, -9, 2.8), "coal"); B((-2.5, -12.1, 2.6), (2.3, -10.3, 4.4), "slate"); B((-2.6, -10.5, 2.4), (2.4, -9.7, 3.5), "suit"); B((-3, -9.8, -3), (2.7, -8.9, 3.1), "slate")
            with m.at(-2.8, -9.9, 0, rz=10): B((-.8, -1.6, -1.9), (.3, 1.4, 1.9), "suit")
            B((-2.2, -11.6, -3.6), (2, -9.4, -2.7), "suit_c"); B((-3, -12.35, -3.4), (2.7, -11.7, 4.6), "black"); B((-3.05, -11.1, -1), (2.75, -10.5, 1.2), "tint"); B((-1.4, -11.4, 4.4), (1.2, -10.7, 4.65), "led_cyan", glow=True)

def eva(m, g):
    """Scaphandre de sortie : casque-bulle à visière dorée, torse rigide, soufflets annelés aux articulations, gros sac de survie."""
    B, C = m.box, m.cbox
    if g == "head":
        # bulle en trois épaisseurs, collerette d'étanchéité
        C((-5.8, -.4, -5.6), (5.8, 10.2, 4), "blanc", 1.9, axis="z"); C((-5, .2, -6.6), (5, 9.6, -5), "blanc_c", 1.7, axis="z"); C((-6.2, .6, 1.4), (6.2, 10.6, 4.6), "blanc", 2.2, axis="z")
        C((-6.3, -2.1, -5.4), (6.3, -.7, 5.6), "slate", 1.6); C((-5.9, -.9, -5), (5.9, .1, 5.2), "cop", 1.4)
        # visière bombée : face, joues, front et menton
        z = 6.9; x0, x1, y0, y1 = -3.5, 3.5, 2.1, 7.5
        m.face(((x0, y0, z), (x1, y0, z), (x1, y1, z), (x0, y1, z)), "v_dome")
        for q in (-1, 1):
            P = ((q * 3.5, y0, z), (q * 5.4, y0 - .1, 4.6), (q * 5.4, y1 + .1, 4.6), (q * 3.5, y1, z)); m.face(P if q > 0 else (P[1], P[0], P[3], P[2]), "v_dome_c")
        m.face(((x0, y1, z), (x1, y1, z), (5.4, 9.3, 4.6), (-5.4, 9.3, 4.6)), "v_dome_c"); m.face(((-5.4, .4, 4.6), (5.4, .4, 4.6), (x1, y0, z), (x0, y0, z)), "v_dome_c")
        for q in (-1, 1): P = ((q * 5.4, .4, 4.6), (q * 5.4, y0 - .1, 4.6), (q * 3.5, y0, z)); m.face((P[0], P[1], P[2], P[2]) if q > 0 else (P[1], P[0], P[2], P[2]), "v_dome_c"); P = ((q * 5.4, y1 + .1, 4.6), (q * 5.4, 9.3, 4.6), (q * 3.5, y1, z)); m.face((P[0], P[1], P[2], P[2]) if q > 0 else (P[1], P[0], P[2], P[2]), "v_dome_c")
        B((-5.6, 9.1, 4.2), (5.6, 10.4, 6.2), "blanc"); B((-4.4, 9.4, 6.1), (4.4, 10.2, 7), "slate"); B((-5.6, -.5, 4.2), (5.6, .7, 5.6), "blanc"); B((-1.8, -.7, 5.4), (1.8, .5, 6.4), "slate")
        B((-1.1, 10, -5), (1.1, 11.1, 3.8), "tint")
        for q in (-1, 1):                                                                                                   # projecteurs et volets latéraux
            a = lambda x: q * x
            B((a(5.6), 2, -3), (a(6.7), 7.6, 1.2), "slate"); m.cyl(q * 6.9, 4.8, -.9, 2, .7, "blanc", axis="x", n=8); m.cyl(q * 7.3, 4.8, -.9, 1.1, .4, "cop", axis="x", n=8)
            C((a(4.4), 9.6, 1.2), (a(7.6), 12, 4.6), "coal", .5, axis="z"); B((a(4.9), 10, 4.6), (a(7.1), 11.6, 4.9), "led_white", glow=True)
        B((-3.4, 1.6, -7.3), (3.4, 7, -6.4), "slate"); B((-2.6, 2.4, -7.6), (2.6, 6.2, -7.2), "ribs_d")
    elif g == "body":
        B((-4.75, -11.8, -2.75), (4.75, .15, 2.75), "under"); C((-5.3, -7.6, -3.2), (5.3, .5, 4.1), "blanc", 1.1); C((-5.7, -1.8, -3), (5.7, .9, 4.4), "blanc", 1.2); C((-4.4, .3, -3.6), (4.4, 1.7, 4), "slate", 1.2)
        # taille : trois anneaux de soufflet, ceinture
        for i, y in enumerate((-8.5, -9.4, -10.3)): C((-4.9 + .12 * i, y, -3), (4.9 - .12 * i, y + .75, 3.3), "blanc_c" if i % 2 else "blanc", .9)
        C((-5.2, -12, -3.1), (5.2, -10.4, 3.6), "slate", .8); B((-1.7, -12.2, 3.4), (1.7, -10.2, 4.3), "cop"); B((-.8, -11.6, 4.3), (.8, -10.8, 4.5), "gold")
        # module de commande de poitrine
        C((-3.7, -6.6, 3.9), (3.7, -1.5, 6.1), "slate", .5, axis="z"); m.face(((-3.1, -4, 6.16), (.5, -4, 6.16), (.5, -2, 6.16), (-3.1, -2, 6.16)), "scr_a", 1); m.cyl(1.9, -3, 6.3, .95, .6, "cop", axis="z", n=8); m.cyl(1.9, -3, 6.7, .5, .3, "suit", axis="z", n=6)
        [B((-3 + i * 1.15, -5.9, 6), (-2.2 + i * 1.15, -4.9, 6.4), c, glow=c[:3] == "led") for i, c in enumerate(("red", "led_amber", "suit", "led_green", "led_cyan", "suit"))]; B((-3.9, -7.2, 3.8), (3.9, -6.5, 5.4), "cop")
        for q in (-1, 1):
            a = lambda x: q * x
            B((a(3.9), -6.8, 3.6), (a(5.1), .4, 4.5), "tint"); B((a(5.2), -7.2, -2.4), (a(5.8), -2.2, 2.6), "slate")
            m.hose([(a(3.1), -5.4, 5.6), (a(5.2), -7.4, 5.2), (a(6.4), -5.8, 1), (a(5.6), -3.4, -3.6)], .95, "rubber", collar="cop"); m.hose([(a(2.2), -2, 5.8), (a(3), .6, 6), (a(4.6), 1.2, 3), (a(4.4), .6, -3.2)], .6, "hose_o" if q > 0 else "hose_s", collar="slate")
        for q in (-1, 1):
            with m.at(q * 5.3, -11.2, .2, rz=q * 9): B((min(0, q * 2.1), -3, -1.8), (max(0, q * 2.1), .7, 1.8), "blanc_c"); B((min(-q * .2, q * 2.3), -.4, -2), (max(-q * .2, q * 2.3), 1, 2), "slate"); B((min(q * 1.9, q * 2.5), -1.9, -.7), (max(q * 1.9, q * 2.5), -.9, .7), "cop")
        # sac de survie : coque, radiateurs, bouteilles, antenne
        C((-5.6, -11, -9.4), (5.6, 2, -3), "blanc", 1.2); C((-4.6, 1.6, -8.4), (4.6, 3.4, -3.8), "slate", .9); C((-5.9, -9.4, -8.6), (5.9, -7.8, -3), "tint", 1.1); B((-4.2, -6.4, -10), (4.2, .8, -9.2), "slate")
        for q in (-1, 1): B((q * 2.1 - 1.7, -5.8, -10.4), (q * 2.1 + 1.7, -1.6, -9.9), "ribs_w"); m.cyl(q * 3, -9.6, -8.9, 1.25, 4.4, "suit", axis="y", n=8); B((q * 3 - 1.4, -9.9, -10.3), (q * 3 + 1.4, -9.1, -7.6), "cop"); B((min(q * 5.4, q * 6.2), -5.8, -7.6), (max(q * 5.4, q * 6.2), -.6, -4.4), "coal")
        B((-3.6, -.9, -10.5), (3.6, .3, -9.9), "coal"); [B((-2.9 + i * 1.25, -.65, -10.7), (-2.2 + i * 1.25, .05, -10.4), "led_" + c, glow=True) for i, c in enumerate(("green", "green", "cyan", "amber", "red"))]
        B((4, 3.2, -5.4), (4.7, 7.6, -4.7), "slate"); B((3.8, 7.6, -5.6), (4.9, 8.6, -4.5), "led_red", glow=True); B((-4.9, 3.2, -6), (-3.5, 4.6, -4.4), "coal"); B((-4.6, 4.6, -5.6), (-3.8, 5.6, -4.8), "led_cyan", glow=True)
    elif g in ("rarm", "larm"):
        with cote(m, g):
            B((-3.4, -9.6, -2.4), (1.3, 1.8, 2.4), "under")
            with m.at(-1.2, .8, 0, rz=6): C((-3.4, -2.6, -3.5), (2.7, 2, 3.5), "blanc", 1.1); C((-3.6, -3.3, -3.2), (2.4, -2.4, 3.2), "cop", .9)
            for i, y in enumerate((-3.7, -4.6)): C((-3.7, y - .3, -2.9), (1.55, y + .55, 2.9), "blanc" if i else "blanc_c", .8)
            C((-3.9, -8.9, -3.1), (1.7, -5, 3.1), "blanc", .9); C((-4.05, -7, -3.25), (1.8, -6.1, 3.25), "tint", .9); B((-3.2, -8.5, 3), (1, -5.4, 3.7), "slate"); C((-4.1, -9.7, -3.3), (1.9, -8.7, 3.3), "slate", .9)
            C((-3.9, -11.4, -3), (1.8, -9.5, 3), "suit", .7); B((-3.6, -11.6, .4), (1.5, -10.2, 3.5), "suit"); B((-3.7, -11.9, -2.6), (1.6, -11.2, 2.6), "rust")
        if g == "larm": m.face(((-.8, -8.1, 3.76), (3, -8.1, 3.76), (3, -5.9, 3.76), (-.8, -5.9, 3.76)), "scr_b", 1)
    elif g in ("rleg", "lleg"):
        with cote(m, g):
            B((-2.5, -9.4, -2.5), (2.4, -.1, 2.5), "under"); C((-2.95, -4, -3), (2.5, -.2, 3), "blanc", .7); C((-3.05, -2.9, -3.1), (2.55, -2, 3.1), "tint", .7)
            for i, y in enumerate((-4.9, -5.8)): C((-2.85, y - .3, -2.85), (2.5, y + .55, 2.85), "blanc_c" if i else "blanc", .7)
            C((-3, -9.4, -3), (2.5, -6.2, 3), "blanc", .7)
            with m.at(-.1, -5.6, 2.9, rx=-6): C((-2.3, -1.6, -.7), (2.1, 1.3, 1.1), "slate", .4, axis="z"); B((-1.5, -.9, 1.1), (1.3, .7, 1.4), "cop")
            B((-3.4, -4, -1.8), (-2.8, -.9, 1.8), "slate"); C((-3.05, -8.6, -3.1), (2.55, -7.9, 3.1), "cop", .7)
    else:
        with cote(m, g):
            C((-3.2, -12, -3.2), (2.6, -8.6, 3.2), "blanc", .7); C((-3.4, -9.6, -3.4), (2.75, -8.6, 3.4), "slate", .8); C((-3, -12, 1.4), (2.5, -9.9, 5), "blanc", .7); B((-2.4, -10.4, 1.8), (2, -9.5, 3.9), "slate")
            C((-3.4, -12.4, -3.6), (2.75, -11.5, 5.3), "coal", .7); B((-2.6, -11.4, -3.8), (2.1, -9.9, -3), "slate"); B((-3.3, -11, -1.2), (2.7, -10.3, 1.4), "tint"); B((-1.6, -11.3, 4.9), (1.2, -10.5, 5.2), "cop")

def hazmat(m, g):
    B = m.box
    if g == "head":
        B((-5.2, -.8, -5.4), (5.2, 9.6, 4), "tan"); B((-4.6, 9.6, -4.4), (4.6, 10.3, 3.2), "tan"); B((-1.2, 10, -5), (1.2, 10.8, 3.8), "tan_d"); B((-5.5, 7.6, 1.6), (5.5, 9.9, 4.8), "tan")
        for q in (-1, 1):                                                                                                   # plis de cagoule superposés
            a = lambda x: q * x
            B((a(5), 4.4, -4.6), (a(6), 7.4, 2.4), "tan"); B((a(5), 1, -5), (a(6.4), 4.2, 2.8), "tan"); B((a(5), -1.6, -4.4), (a(5.9), .8, 3.4), "tan_d"); B((a(3.9), .8, 3.4), (a(5.6), 7.6, 4.9), "tan_d"); B((a(6), 5, -2.2), (a(6.6), 6.6, -.2), "coal")
            with m.at(a(3), .6, 5.4, ry=q * 30): m.cbox((-1.5, -1.7, -.8), (1.5, 1.5, 1.9), "coal", .5); B((-1.1, -1.3, 1.9), (1.1, 1.1, 2.4), "ribs_d")
        B((-5, -3.2, -6.2), (5, 2.4, -5.2), "tan_d"); B((-4.2, 2.6, -6.4), (4.2, 5.6, -5.3), "tan"); B((-1.6, 1, -6.8), (1.6, 5, -6.2), "coal")
        B((-4.2, 1.4, 3.6), (4.2, 7.8, 5.3), "coal"); B((-4.1, -.9, 3), (4.1, 1.6, 5.1), "tan_d"); m.face(((-3.5, 2.2, 5.36), (3.5, 2.2, 5.36), (3.5, 7, 5.36), (-3.5, 7, 5.36)), "v_haz"); B((-4.3, 7, 5), (4.3, 7.9, 6), "slate")
        B((-1.9, -1.4, 4.8), (1.9, 2.4, 7), "slate"); B((-1.2, -1, 7), (1.2, 1.4, 7.7), "coal"); B((-.7, -.5, 7.7), (.7, .8, 7.9), "black"); B((-2.2, 1.9, 5), (2.2, 2.8, 6.6), "suit")
    elif g == "body":
        B((-4.75, -11.6, -2.75), (4.75, .2, 2.75), "tan_d"); B((-5, -8.8, 1.6), (5, -.2, 3.4), "tan"); B((-5, -8.8, -3.3), (5, -.2, -1.6), "tan"); B((-.8, -9, 3.2), (.8, .2, 3.9), "coal")
        for q in (-1, 1):
            a = lambda x: q * x
            with m.at(a(3.2), .2, 2.6, rz=q * 12, rx=-12): B((-2.5, -1.2, -.8), (2.5, 1, 1), "tan")
            B((a(2.2), -8.8, -3.7), (a(3.8), .7, 3.8), "coal"); B((a(4.6), -9, -2.4), (a(5.3), -2, 2.4), "tan_d"); B((a(2), -3, 3.7), (a(4), -1.9, 4.3), "suit")
        B((-4.6, -6.6, 3.3), (-1, -3.6, 4), "ash", front=dict(south="biom")); B((1.2, -6.8, 3.4), (4.4, -4, 4.7), "coal"); B((1.6, -5.4, 4.7), (3, -4.5, 4.9), "led_green", glow=True); B((3.3, -5.4, 4.7), (4, -4.5, 4.9), "led_amber", glow=True)
        B((-5.1, -10.6, -3.4), (5.1, -9, 3.7), "coal"); B((-1.4, -10.9, 3.5), (1.4, -8.8, 4.4), "slate"); B((-5.2, -8.8, -3.5), (5.2, -7.9, 3.7), "tint"); B((-4.9, -12.6, -3), (4.9, -10.6, 3.1), "tan")
        with m.at(5, -10.6, 0, rz=10): B((-.3, -3.2, -1.7), (1.8, .4, 1.7), "tan_d"); B((-.4, -1, -1.9), (2, .7, 1.9), "coal")
        with m.at(-5, -10.6, 0, rz=-10): B((-1.8, -3, -1.7), (.3, .4, 1.7), "coal"); B((-2, -.8, -1.9), (.4, .6, 1.9), "slate")
        # bouteille d'air et détendeur
        B((-3.4, -9, -4.6), (3.4, -.4, -3.2), "coal"); m.cbox((-2.4, -8.8, -8.2), (2.4, .4, -4.2), "rust", 1.3); [B((-2.7, y, -8.5), (2.7, y + 1, -4.2), "slate") for y in (-7.4, -2.4)]; B((-1.2, .4, -7.2), (1.2, 1.6, -5.2), "suit"); B((-2.2, 1, -6.8), (2.2, 1.8, -5.8), "coal")
        m.hose([(1.6, 1.2, -6), (4, 2.4, -4.6), (5.8, .4, -1), (4.4, -2.6, 3.6)], .75, "rubber", collar="slate")
    elif g in ("rarm", "larm"):
        with cote(m, g):
            B((-3.55, -9.6, -2.55), (1.45, 2, 2.55), "tan_d")
            with m.at(-1.2, 1.4, 0, rz=6): B((-2.9, -2.6, -3.1), (2.6, 1.3, 3.1), "tan"); B((-3.3, -1.4, -2.4), (2, .6, 2.4), "tan")
            B((-3.9, -4, -2.9), (1.7, -1.4, 2.9), "tan"); B((-4, -4.6, -3), (1.8, -3.9, 3), "tint"); B((-4, -6.6, -2), (-3.4, -1.6, 2), "tan")
            B((-3.8, -8.8, -2.8), (1.6, -4.6, 2.8), "coal"); B((-3.95, -6.4, -2.95), (1.75, -5.6, 2.95), "rust"); B((-3.3, -8.4, 2.6), (1.1, -5.2, 3.3), "slate"); B((-4, -9.3, -3), (1.8, -8.5, 3), "slate"); B((-3.5, -10.8, -2.6), (1.5, -9.2, 2.6), "ash"); B((-3.2, -10.5, 2.4), (1.2, -9.4, 3), "ash")
    elif g in ("rleg", "lleg"):
        with cote(m, g):
            B((-2.75, -5.2, -2.75), (2.5, -.1, 2.75), "tan"); B((-2.55, -9.4, -2.55), (2.45, -5, 2.55), "tan_d"); B((-3, -4.6, -2), (-2.6, -1, 2), "tan_d"); B((-2.3, -4, 2.6), (.6, -1.6, 3.3), "tan"); B((-2.9, -5.9, -2.9), (2.6, -4.9, 2.9), "ash")
            with m.at(-.1, -6.9, 2.7, rx=-6): B((-2.4, -1.3, -.6), (2.3, 1.2, .9), "tan"); B((-1.8, -.7, .9), (1.7, .6, 1.3), "ash")
            B((-2.9, -8.9, -2.9), (2.6, -8.2, 2.9), "tint")
    else:
        with cote(m, g):
            B((-2.8, -12.1, -2.8), (2.5, -7.8, 2.8), "coal"); B((-3.1, -8.6, -3.1), (2.7, -7.6, 3.1), "slate"); B((-3, -10.4, -3), (2.65, -9.4, 3), "slate"); B((-2.5, -12.1, 2.6), (2.3, -10.4, 4.3), "coal"); B((-2.3, -9.6, 2.6), (2.1, -8.2, 3.6), "suit_c")
            with m.at(-2.8, -9, 0, rz=12): B((-.7, -1.4, -1.9), (.3, 1.2, 1.9), "slate")
            B((-2, -11.4, -3.5), (1.9, -8.6, -2.7), "slate"); B((-3, -12.35, -3.2), (2.7, -11.7, 4.5), "black")

def jetpack(m, dz=0):
    """Deux propulseurs carénés sur une plaque ; dz : recul derrière le sac de survie."""
    B = m.box
    with m.at(0, 0, dz):
        B((-3.8, -9, -4), (3.8, -.4, -2.8), "under"); B((-1.5, -8, -5.6), (1.5, -1, -3.8), "suit_c"); m.face(((1, -3.8, -5.66), (-1, -3.8, -5.66), (-1, -1.8, -5.66), (1, -1.8, -5.66)), "scr_a", 1); B((-.9, -7, -5.9), (.9, -4.6, -5.5), "ribs_d")
        for q in (-1, 1):
            m.cbox((q * 3.2 - 1.7, -8.4, -7.4), (q * 3.2 + 1.7, 0, -3.6), "suit", .6); B((q * 3.2 - 1.3, 0, -6.8), (q * 3.2 + 1.3, 1.4, -4.2), "cop"); B((q * 3.2 - 1.9, -2.8, -7.6), (q * 3.2 + 1.9, -1.6, -3.5), "tint"); B((q * 3.2 - 1.9, -7.6, -7.6), (q * 3.2 + 1.9, -6.8, -3.5), "slate")
            B((q * 3.2 - 1.2, -9.8, -6.7), (q * 3.2 + 1.2, -8.4, -4.3), "coal"); B((q * 3.2 - 1.6, -11.2, -7.1), (q * 3.2 + 1.6, -9.8, -3.9), "cop"); B((q * 3.2 - 1, -11.35, -6.5), (q * 3.2 + 1, -11.1, -4.5), "led_orange", glow=True); B((min(q * 4.9, q * 6), -5.6, -6), (max(q * 4.9, q * 6), -3.6, -4.6), "slate")
def lampe(m):
    m.box((-7, 4.6, -.4), (-5.6, 7.4, 3.4), "under"); m.box((-7.2, 4.4, 2.6), (-5.4, 7.6, 3.9), "cop"); m.box((-6.9, 4.8, 3.9), (-5.7, 7.2, 4.2), "led_white", glow=True)
def rang(m, suit, i, g):
    """Bande de grade n° i autour d'un membre."""
    B, e = m.box, suit == "et"
    if suit == "eva":
        C = m.cbox
        if g == "head": C((-5.95, 8.6 - i * .85, -5.75), (5.95, 9.05 - i * .85, 1.2), "tint", 1.95)
        elif g == "body": B((-4.35, -7.2 - i * .85, -10.1), (4.35, -6.8 - i * .85, -9), "tint")
        else:
            with cote(m, g):
                if "arm" in g: C((-4.05, -5.5 - i * .32, -3.25), (1.85, -5.3 - i * .32, 3.25), "tint", .9)
                else: C((-3.1, -1 - i * .42, -3.15), (2.6, -.75 - i * .42, 3.15), "tint", .7)
        return
    if g == "head": B((-5.15, 7.4 - i * .8, -5.15), (5.15, 7.85 - i * .8, 2.2), "tint") if e else B((-5.35, 8.8 - i * .6, -5.55), (5.35, 9.15 - i * .6, 1.5), "tint")
    elif g == "body": B((-4.95, -4.2 - i * .9, -6.9), (4.95, -3.7 - i * .9, -3), "tint") if e else B((-2.55, -3.6 - i * .9, -8.35), (2.55, -3.1 - i * .9, -4.2), "tint")
    else:
        with cote(m, g):
            if "arm" in g: B((-4.02, -6.2 - i * .55, -3.02), (1.82, -5.9 - i * .55, 3.02), "tint") if e else B((-4.02, -1.9 - i * .5, -3.02), (1.82, -1.6 - i * .5, 3.02), "tint")
            else: B((-2.7, -1.4 - i * .7, -2.7), (2.6, -1 - i * .7, 2.7), "tint") if e else B((-2.9, -1.2 - i * .7, -2.9), (2.65, -.8 - i * .7, 2.9), "tint")
def badge(m, suit, k, n):
    x0, y0, z = (-5.05, -1.05, 4.5) if suit == "eva" else (-4.5, -9.4, 3.22) if suit == "et" else (-4.9, -10.45, 3.72)
    m.box((x0, y0, z - .3), (x0 + 3.4, y0 + 1.7, z + .15), "under"); m.face(((x0 + .2, y0 + .3, z + .2), (x0 + 3.2, y0 + .3, z + .2), (x0 + 3.2, y0 + 1.4, z + .2), (x0 + .2, y0 + 1.4, z + .2)), f"rk_{k}_{n}", stretch=True)

def build(suit, fn):
    m = Model("armure_" + suit); m.D = 1; m.groups = []
    def grp(name, f): m.grp = len(m.groups); m.groups.append(dict(name=name, pivot=(0, 0, 0), axis="y", speed=0, bob=0)); f()
    for g in G8: grp(g, lambda: fn(m, g))
    for i in range(4):
        for g in G8[:6]: grp("r:" + g, lambda: rang(m, suit, i, g))
    for k in KINDS:
        for n in range(1, 5): grp("b:body", lambda: badge(m, suit, k, n))
    return m
def bake_parts(m):
    """Chaque membre est cuit à part : l'ombre d'un bras ne se dépose pas sur le buste."""
    Q, A, S = m.q, [], []
    for i in range(len(m.groups)): m.q = [f for f in Q if f[5] == i]; m.bake(4, -99, .75) if m.q else None; A += [m.a] if m.q else []; S += [m.g] if m.q else []
    m.q = Q; m.a, m.g = np.concatenate(A), np.concatenate(S); return m
def pose(m, ang=None, show=lambda i, n: ":" not in n):
    """Tableau de faces, membres à leur place (et pivotés), pour l'aperçu."""
    a = m.a.copy(); keep = np.zeros(len(a), bool)
    for i, g in enumerate(m.groups):
        n = g["name"].split(":")[-1]; k_ = m.g == i
        if not show(i, g["name"]): continue
        keep |= k_; M = rotm("x", (ang or {}).get(n, 0)); P = a[k_][:, :12].reshape(-1, 3) @ M.T + np.array(OFF[n]); a[k_, :12] = P.reshape(-1, 12); a[k_, 20:23] = a[k_][:, 20:23] @ M.T
    return a[keep]
def objet(m, suit, gs):
    """La même pièce, posée comme un objet (icône, main) et centrée à y = 8."""
    i0 = len(m.q); f = dict(eva=eva, et=et, hazmat=hazmat)[suit]
    leg = gs[0] in ("rleg", "rboot")
    for g in gs:
        x, y, z = OFF[g]
        with m.at(x * (1.75 if leg else 1), y, z):                              # jambes écartées : la paire se lit dans l'inventaire
            f(m, g)
            if g[1:] == "boot": m.box((-2.45, -9, -2.45), (2.2, -6.2, 2.45), "tan_d" if suit == "hazmat" else "under"); m.box((-2.7, -6.6, -2.7), (2.45, -5.7, 2.7), "tint")
    if gs[0] == "rleg": m.box((-6.1, 10.4, -2.9), (6.1, 12.6, 2.9), "coal"); m.box((-1.5, 10, 2.8), (1.5, 13, 3.7), "slate" if suit == "hazmat" else "cop"); m.box((-5.8, 8.8, -2.6), (5.8, 10.5, 2.6), "tan" if suit == "hazmat" else "suit")
    P = np.concatenate([np.array(q[0]) for q in m.q[i0:]]); lo, hi = P.min(0), P.max(0); d = np.array((0, 8, 0)) - (lo + hi) / 2
    for q in m.q[i0:]: q[0] = [p + d for p in q[0]]
if __name__ == "__main__":
    AT.reset(512); V = []; os.makedirs("/tmp/kit", exist_ok=True)
    for n, f in (("eva", eva), ("et", et), ("hazmat", hazmat)):
        m = bake_parts(build(n, f)); print(n, m.rbm(), "faces"); m.accent = (.25, .72, .80) if n != "hazmat" else (.75, .30, .28)
        w = dict(rarm=-24, larm=20, rleg=18, lleg=-18, rboot=18, lboot=-18)
        V += [m.render(28, 14, 900, a=pose(m)), m.render(-150, 16, 900, a=pose(m)), m.render(-30, 8, 900, a=pose(m, w, lambda i, q: i < 8 + 18 or i == 32 + (2 if n == 'hazmat' else 6)))]
    for n, f in (("jetpack", lambda m: jetpack(m)), ("lampe", lampe)): m = Model("armure_" + n); m.D = 1; f(m); m.bake(4, -99, .75); m.rbm(); V.append(m.render(-150 if n == "jetpack" else 30, 16, 900))
    AT.im.save(os.path.join(ROOT, "textures", "giant", "armure.png")); tile(V, "/tmp/kit/armures.png", 3); print("atlas", AT.cur)
