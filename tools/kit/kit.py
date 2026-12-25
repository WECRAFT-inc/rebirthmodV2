"""Atelier de modèles Rebirth : matières peintes, volumes (caissons chanfreinés, dômes, tores, durites), occlusion cuite.
Unité : 1/16 de bloc. Façade vers +z (sud), sol à y = 0. Style Minecraft : volumes en caissons et en octogones, tuyaux carrés,
et une image peinte texel par texel pour chaque face (voir pixels.py). Densité : 2 texels par unité (1 pour les pièces portées).
Un modèle s'exporte en .rbm (machines dessinées par GiantRenderer) ou en .obj (blocs et objets, chargeur NeoForge)."""
import ctypes, json, math, os, random, struct, zlib
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import pixels as PX
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "rebirth")
FONT, FONT2 = os.path.join(ROOT, "font", "chakra-petch-bold.ttf"), os.path.join(ROOT, "font", "chakra-petch-semibold.ttf")
if not os.path.exists(FONT2): FONT2 = FONT
SO = "/tmp/mesh.so"
if not os.path.exists(SO) or os.path.getmtime(SO) < os.path.getmtime(os.path.join(HERE, "mesh.c")):
    os.system(f"gcc -O3 -march=native -fopenmp -shared -fPIC {HERE}/mesh.c -o {SO} -lm")
LIB = ctypes.CDLL(SO); FP = ctypes.POINTER(ctypes.c_float)
R = random.Random(42)

# ================================================================ couleurs
def h(c): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,) if isinstance(c, str) else tuple(c[:3]) + (255,)
def k(c, f):
    """Éclaircit vers le chaud, assombrit vers le bleu (rampe à teinte glissante)."""
    c = h(c); s = f - 1
    return tuple(max(0, min(255, int(v * f + (s * 26 * w if s > 0 else -s * 16 * w2)))) for v, w, w2 in zip(c[:3], (1, .8, .3), (0, .25, 1))) + (255,)
def mix(a, b, t): a, b = h(a), h(b); return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)
PAL = dict(white="#dfe4e8", pearl="#c3cbd2", steel="#87909a", iron="#59616b", char="#2e343c", dark="#1b1f25", black="#101317",
           amber="#e9a21f", orange="#e2701c", red="#c43433", rasp="#c81e5b", violet="#7a3fc4", blue="#2f66c9", navy="#22345a", cyan="#22a9c8",
           teal="#1f8f8a", green="#3f9b4c", lime="#8fbf2f", copper="#b9693a", gold="#d3a441", olive="#5d6b3c", sand="#b9a37c", bone="#cfc6b2")
GLOW = dict(cyan="#7df0ff", blue="#6fb2ff", green="#73ffa8", red="#ff6350", amber="#ffc65a", violet="#d096ff", white="#fdf6e0", magenta="#ff7ae0", lime="#c8ff5a", orange="#ff9a4a")

# ================================================================ atlas
class Atlas:
    """Images des faces, rangées par étagères de hauteurs voisines ; deux faces identiques partagent la même case."""
    def __init__(s, size=2048): s.reset(size); s.raw, s.gen, s.cells = {}, {}, {}
    def reset(s, size, high=None): s.size, s.high, s.seen, s.shelf, s.top, s.used = size, high or size, {}, [], 0, 0; s.px = np.zeros((s.high, size, 4), np.uint8); s.px[..., 3] = 255
    @property
    def im(s): return Image.fromarray(s.px)
    @property
    def cur(s): return f"{s.top}/{s.high} de haut, {s.used / s.size / max(1, s.top):.0%} rempli"
    def put(s, name, img): s.raw[name] = np.asarray(img.convert("RGBA")); s.cells[name] = (0, 0, img.width, img.height); return name
    def make(s, name, fn, ratio=(64, 64)): s.gen[name] = fn; s.cells[name] = (0, 0) + tuple(ratio); return name
    def place(s, a):
        """Range une image (H × W × 4) ; rend son coin et sa taille."""
        H, W = a.shape[:2]; key = (H, W, a.tobytes())
        if key in s.seen: return s.seen[key]
        h_, w_ = H + 2, W + 2; best = None
        for q in s.shelf:
            if q[1] >= h_ and q[1] <= max(h_ + 1, h_ * 1.15) and q[2] + w_ <= s.size and (best is None or q[1] < best[1]): best = q
        if best is None: best = [s.top, h_, 0]; assert s.top + h_ <= s.high, "atlas plein"; s.shelf.append(best); s.top += h_
        y, x = best[0], best[2]; best[2] += w_; s.used += h_ * w_; s.px[y:y + h_, x:x + w_] = np.pad(a, ((1, 1), (1, 1), (0, 0)), "edge"); s.seen[key] = (x + 1, y + 1, W, H); return s.seen[key]
AT = Atlas()

def txt(d, s, xy, size, fill, anchor="mm", font=FONT): d.text(xy, s, font=ImageFont.truetype(font, size), fill=h(fill), anchor=anchor)

# ================================================================ décalques
def label(name, text, bg="char", fg="#e9eef2", size=20, w=None, hh=None, stripe=None):
    """Étiquette : écrite au pixel, à la taille de la face qui la porte."""
    f = ImageFont.truetype(FONT, size); return AT.make(name, lambda W, H: PX.textplate(W, H, text, fg, bg, stripe), (w or int(f.getlength(text)) + 16, hh or size + 8, PX.pixtext(text).shape[1] + 2, PX.pixtext(text).shape[0] + 1))
def screen(name, title, accent, w=96, hh=64, kind="graph", big=None, lines=()):
    """Écran : titre, grande valeur, jauge hexagonale, barres ou courbe. Fond bleu nuit, contenu lumineux."""
    a = h(GLOW.get(accent, accent)); im = Image.new("RGBA", (w, hh), h("#07121a")); d = ImageDraw.Draw(im); rr = random.Random(name)
    for y in range(0, hh, 3): d.line([(0, y), (w, y)], fill=h("#0b1a24"))
    d.rectangle([0, 0, w, 12], fill=k(a, .55)); d.line([(0, 12), (w, 12)], fill=a); L_ = lambda z: ImageFont.truetype(FONT, z).getlength(title)
    tz = 10
    while tz > 7 and L_(tz) > w - 9: tz -= 1
    txt(d, title, (5, 7), tz, "#ffffff", "lm")
    for q in range(3 if L_(tz) < w - 28 else 0): d.rectangle([w - 7 - q * 6, 4, w - 4 - q * 6, 8], fill=a if q else h("#ffffff"))
    if kind == "graph":
        pts = [(4 + i * (w - 8) / 20, hh - 9 - (hh - 30) * (.5 + .4 * math.sin(i * .7 + len(name)) * rr.uniform(.5, 1))) for i in range(21)]
        d.polygon(pts + [(w - 4, hh - 5), (4, hh - 5)], fill=k(a, .28)); d.line(pts, fill=a, width=2); d.line([(4, hh - 5), (w - 4, hh - 5)], fill=k(a, .6))
        if big: txt(d, big, (w - 5, 22), 14, "#ffffff", "rm")
    elif kind == "bars":
        n = max(5, (w - 8) // 9)
        for i in range(n):
            v = rr.uniform(.25, 1); x = 5 + i * (w - 10) / n
            for q in range(int((hh - 24) / 4)): d.rectangle([x, hh - 7 - q * 4, x + (w - 10) / n - 3, hh - 5 - q * 4], fill=a if q < v * (hh - 24) / 4 else h("#12303c"))
    elif kind == "hex":
        cx, cy, r = hh * .5 - 1, 12 + (hh - 12) / 2, (hh - 22) / 2
        P = [(cx + r * math.cos(math.radians(60 * i - 90)), cy + r * math.sin(math.radians(60 * i - 90))) for i in range(7)]
        d.line(P, fill=k(a, .4), width=4); d.line(P[:5], fill=a, width=4); d.ellipse([cx - r * .35, cy - r * .35, cx + r * .35, cy + r * .35], fill=a)
        sz = 17
        while sz > 8 and ImageFont.truetype(FONT, sz).getlength(big or "93%") > w - hh - 4: sz -= 1
        if w - hh > 14: txt(d, big or "93%", (hh, 24), sz, "#ffffff", "lm")
        for i, t in enumerate(lines[:3]): txt(d, t, (hh, 37 + i * 10), 9 if ImageFont.truetype(FONT, 9).getlength(t) < w - hh - 2 else 7, mix(a, "#ffffff", .35), "lm")
    elif kind == "text":
        for i in range(int((hh - 18) / 7)): L = rr.uniform(.3, .9); d.rectangle([5, 18 + i * 7, 5 + (w - 14) * L, 20 + i * 7], fill=mix(a, "#ffffff", .2) if i % 3 else a)
        if big: txt(d, big, (w - 5, hh - 9), 13, "#ffffff", "rm")
    elif kind == "map":
        for r in (10, 18, 26): d.ellipse([w / 2 - r * 1.5, hh / 2 + 5 - r * .8, w / 2 + r * 1.5, hh / 2 + 5 + r * .8], outline=k(a, .55))
        d.line([(w / 2, 14), (w / 2, hh)], fill=k(a, .4)); d.line([(0, hh / 2 + 5), (w, hh / 2 + 5)], fill=k(a, .4))
        for _ in range(7): x, y = rr.randrange(8, w - 8), rr.randrange(18, hh - 6); d.rectangle([x, y, x + 2, y + 2], fill=h("#ffffff") if rr.random() < .4 else a)
    d.rectangle([0, 0, w - 1, hh - 1], outline=h("#1d2a33")); return AT.put(name, im)
def dial(name, accent, size=32): return AT.make(name, lambda W, H: PX.dial(W, H, accent), (32, 32, 11))
def fan(name, blades=9, base="char", hub="amber", size=64): return AT.make(name, lambda W, H: PX.fan(W, H, blades, base, hub), (64, 64, 24))
def buttons(name, cols=8, rows=3, seed=1, cell=8, base="char", colored=.35): return AT.make(name, lambda W, H: PX.keys(W, H, seed, colored, base), (cols * cell, rows * cell, cols * 3))
fan("fan"); fan("fan_c", 7, hub="cyan"); fan("fan_w", 11, "white", "blue"); dial("dial", "red")
buttons("keys", 8, 3, 5, colored=.6); buttons("keys2", 6, 4, 9, colored=.6); buttons("keyboard", 14, 4, 2, 6, colored=.22)

# ================================================================ maillage
CORN = {"south": lambda a, b: ((a[0], a[1], b[2]), (b[0], a[1], b[2]), (b[0], b[1], b[2]), (a[0], b[1], b[2])), "north": lambda a, b: ((b[0], a[1], a[2]), (a[0], a[1], a[2]), (a[0], b[1], a[2]), (b[0], b[1], a[2])),
        "east": lambda a, b: ((b[0], a[1], b[2]), (b[0], a[1], a[2]), (b[0], b[1], a[2]), (b[0], b[1], b[2])), "west": lambda a, b: ((a[0], a[1], a[2]), (a[0], a[1], b[2]), (a[0], b[1], b[2]), (a[0], b[1], a[2])),
        "up": lambda a, b: ((a[0], b[1], b[2]), (b[0], b[1], b[2]), (b[0], b[1], a[2]), (a[0], b[1], a[2])), "down": lambda a, b: ((a[0], a[1], a[2]), (b[0], a[1], a[2]), (b[0], a[1], b[2]), (a[0], a[1], b[2]))}
def rotm(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg)); i = "xyz".index(axis)
    return np.array([[[1, 0, 0], [0, c, -s], [0, s, c]], [[c, 0, s], [0, 1, 0], [-s, 0, c]], [[c, -s, 0], [s, c, 0], [0, 0, 1]]][i], float)
class Model:
    def __init__(s, name): s.name, s.q, s.M, s.O, s.grp, s.groups, s.tint = name, [], np.eye(3), np.zeros(3), 0, [dict(name="", pivot=(0, 0, 0), axis="y", speed=0, bob=0)], (1, 1, 1)
    # ---- repère courant
    class _X:
        def __init__(s, m, M, O): s.m, s.M, s.O = m, M, O
        def __enter__(s): s.sv = (s.m.M, s.m.O); s.m.O = s.m.M @ s.O + s.m.O; s.m.M = s.m.M @ s.M
        def __exit__(s, *a): s.m.M, s.m.O = s.sv
    def at(s, x=0, y=0, z=0, **r):
        """with m.at(x, y, z, ry=45, rx=10): … — rotations appliquées dans l'ordre donné, la première étant la plus proche de l'objet."""
        M = np.eye(3)
        for a, v in r.items(): M = rotm(a[1], v) @ M
        return s._X(s, M, np.array((x, y, z), float))
    def flip(s): return s._X(s, np.diag((-1., 1., 1.)), np.zeros(3))
    class _G:
        def __init__(s, m, i): s.m, s.i = m, i
        def __enter__(s): s.o = s.m.grp; s.m.grp = s.i
        def __exit__(s, *a): s.m.grp = s.o
    def group(s, name, pivot=(0, 0, 0), axis="y", speed=1, bob=0, pulse=0, dir=None):
        """Partie animée. pivot : dans le repère courant ; speed : tours relatifs ; bob : amplitude du flottement ; pulse : respiration de l'échelle."""
        p = s.M @ np.array(pivot, float) + s.O
        s.groups.append(dict(name=name, pivot=tuple(p), axis=axis, speed=speed, bob=bob, pulse=pulse, parent=s.grp, dir=None if dir is None else tuple(s.M @ np.array(dir, float)))); return s._G(s, len(s.groups) - 1)
    # ---- primitives
    def add(s, P, mat, glow=0, alpha=1, stretch=False, tint=None, deco=False):
        """Enregistre un contour plan (sens direct vu de l'extérieur, premier côté = bas de l'image)."""
        P = [s.M @ np.array(p, float) + s.O for p in P]; P = [p for i, p in enumerate(P) if np.linalg.norm(p - P[i - 1]) > 1e-4]
        if len(P) < 3: return
        flip = np.linalg.det(s.M) < 0
        if flip: P = [P[1], P[0]] + P[:1:-1]
        n = sum((np.cross(P[i] - P[0], P[i + 1] - P[0]) for i in range(1, len(P) - 1)), np.zeros(3)); L = np.linalg.norm(n)
        if L > 1e-6: s.q.append([P, mat, n / L, glow, alpha, s.grp, stretch, tint or s.tint, flip and stretch])
    def face(s, P, mat, glow=0, alpha=1, stretch=False, turn=False, tint=None, u0=None, v0=None): s.add(P, mat, glow, alpha, stretch or mat in AT.gen or mat in AT.raw, tint)
    def box(s, a, b, mat, faces=None, front=None, glow=False, alpha=1, turn=(), tint=None, skip=()):
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]
        for f in faces or CORN:
            if f in skip: continue
            d = front and front.get(f); s.face(CORN[f](a, b), d or mat, 1 if glow else 0, alpha, bool(d), False, tint)
    def c(s, x, y, z, w, hh, d, mat, **kw): s.box((x - w / 2, y - hh / 2, z - d / 2), (x + w / 2, y + hh / 2, z + d / 2), mat, **kw)
    def poly(s, P0, P1, mat, caps=(None, None), glow=0, alpha=1, closed=True, capfront=None, turn=False, v0=None):
        """Prisme entre deux contours (listes de points 3D, sens direct vu du dessus de P1)."""
        n = len(P0)
        for i in range(n if closed else n - 1): j = (i + 1) % n; s.face((P0[i], P0[j], P1[j], P1[i]), mat, glow, alpha)
        if caps[1]: s.cap(P1, caps[1], glow, alpha)
        if caps[0]: s.cap(P0[::-1], caps[0], glow, alpha)
    def cap(s, P, mat, glow=0, alpha=1):
        """Contour plat : une seule image. Un décalque (ventilateur, cadran) y est posé droit, centré."""
        P = [np.array(p, float) for p in P]
        if mat in AT.gen or mat in AT.raw or mat in ("port", "flange"):
            c = sum(P) / len(P); n = sum((np.cross(P[i] - c, P[(i + 1) % len(P)] - c) for i in range(len(P))), np.zeros(3)); n /= np.linalg.norm(n) or 1
            up = np.array((0, 1, 0.)) if abs(n[1]) < .7 else np.array((0, 0, -1.)); u = np.cross(up, n); u /= np.linalg.norm(u); v = np.cross(n, u); k0 = min(range(len(P)), key=lambda i: np.dot(P[i] + P[(i + 1) % len(P)] - 2 * c, v)); P = P[k0:] + P[:k0]
        elif len(P) > 4:                                                          # pan coupé : premier côté horizontal, l'image reste droite
            n = np.cross(P[1] - P[0], P[2] - P[0]); up = np.array((0, 1, 0.)) if abs(n[1]) < .7 * np.linalg.norm(n) else np.array((0, 0, -1.)); c = sum(P) / len(P); k0 = min(range(len(P)), key=lambda i: round(np.dot(P[i] + P[(i + 1) % len(P)] - 2 * c, up), 3)); P = P[k0:] + P[:k0]
        s.add(P, mat, glow, alpha, mat in AT.gen or mat in AT.raw)
    def ring_pts(s, r, y, n, ph=.5, sx=1, sz=1): return [(math.sin(2 * math.pi * (i + ph) / n) * r * sx, y, math.cos(2 * math.pi * (i + ph) / n) * r * sz) for i in range(n)]
    @staticmethod
    def sides(n, r):
        """Nombre de côtés à la Minecraft : carré pour les petites pièces, octogone pour les corps, plus seulement pour les très grands."""
        if n <= 6: return n
        return 4 if r < 1.4 else 8 if r < 22 else 12 if r < 36 else 16
    def lathe(s, prof, mats, n=12, cap=(None, None), glow=0, alpha=1, ph=.5, sx=1, sz=1, turn=False):
        """Solide de révolution autour de y : prof = [(rayon, y)…] de bas en haut. Les ressauts plus fins qu'un texel sont fondus."""
        if len(prof) < 2: return
        R_ = max(p[0] for p in prof); n = s.sides(n, R_); mats = [mats] * (len(prof) - 1) if isinstance(mats, str) else list(mats); P, Mt = [prof[0]], []
        for i in range(1, len(prof)):
            a, b = P[-1], prof[i]
            if abs(a[0] - b[0]) < .55 and abs(a[1] - b[1]) < .55 and len(prof) > 2:
                if i == len(prof) - 1 and len(P) > 1: P[-1] = (P[-1][0], b[1])
                continue
            P.append(b); Mt.append(mats[i - 1])
        if len(P) < 2: P, Mt = [prof[0], prof[-1]], [mats[0]]
        if n > 4: Mt = ["glass_c" if q == "glass" else q for q in Mt]
        r = [s.ring_pts(max(a, 1e-3) / math.cos(math.pi / n), y, n, ph if n > 4 else .5, sx, sz) for a, y in P]
        for i in range(len(r) - 1): s.poly(r[i], r[i + 1], Mt[i], glow=glow, alpha=alpha)
        if cap[0]: s.cap(r[0][::-1], cap[0], glow, alpha)
        if cap[1]: s.cap(r[-1], cap[1], glow, alpha)
    AX = {"y": {}, "x": dict(rz=-90), "z": dict(rx=90)}
    def cyl(s, x, y, z, r, L, mat, axis="y", n=12, cap=None, r2=None, glow=0, alpha=1, caps=None, turn=False):
        """Cylindre centré en (x, y, z) ; axis donne le sens du bout « haut »."""
        with s.at(x, y, z, **s.AX[axis]): s.lathe([(max(r, .3), -L / 2), (max(r, .3) if r2 is None else r2, L / 2)], mat, n, caps or (cap or mat, cap or mat), glow, alpha)
    def tube(s, x, y, z, ro, ri, L, mat, axis="y", n=16, inner=None, **kw):
        with s.at(x, y, z, **s.AX[axis]):
            n = s.sides(n, ro); a = [s.ring_pts(r / math.cos(math.pi / n), y, n) for r, y in ((ro, -L / 2), (ro, L / 2), (ri, L / 2), (ri, -L / 2))]
            for i, m2 in ((0, mat), (1, mat), (2, inner or mat), (3, mat)): s.poly(a[i], a[(i + 1) % 4], m2, **kw)
    def dome(s, x, y, z, r, mat, axis="y", n=12, steps=4, squash=1, cap=None, up=True, glow=0, alpha=1):
        """Coupole à pans : paroi droite, épaule, petit plateau."""
        with s.at(x, y, z, **s.AX[axis]):
            with s.at(rx=0 if up else 180):
                q = r * squash
                if r < 1.7: s.lathe([(r * .92, 0), (r * .92, q * .85)], mat, 8, (None, cap or mat), glow, alpha)
                elif r < 4: s.lathe([(r, 0), (r, q * .42), (r * .62, q * .92)], mat, 8, (None, cap or mat), glow, alpha)
                else: s.lathe([(r, 0), (r * .97, q * .36), (r * .72, q * .74), (r * .34, q * .96)], mat, 8, (None, cap or mat), glow, alpha)
    def ball(s, x, y, z, r, mat, n=12, steps=6, glow=0, alpha=1):
        with s.at(x, y, z):
            if r < 1.7: s.c(0, 0, 0, r * 1.7, r * 1.7, r * 1.7, mat, glow=bool(glow), alpha=alpha)
            else: s.lathe([(r * .55, -r * .95), (r, -r * .45), (r, r * .45), (r * .55, r * .95)], mat, 8, (mat, mat), glow, alpha)
    def torus(s, x, y, z, Rr, r, mat, axis="y", n=24, m=8, glow=0, alpha=1, a0=0, a1=360, turn=False):
        """Couronne à pans, section carrée (octogonale pour les très grosses)."""
        with s.at(x, y, z, **s.AX[axis]):
            full = a1 - a0 >= 360; n = 4 if Rr < 1.3 else 8 if Rr < 12 else 12 if Rr < 22 else 16; K = n if full else max(1, round(n * (a1 - a0) / 360)); m = 8 if r >= 4 else 4; r = max(r, .3); k_ = 1.27 if m == 4 else 1.04; f = 1 / math.cos(math.radians((a1 - a0) / K / 2)); ph = .5 if full else 0
            def ring(i):
                t = math.radians(a0 + (a1 - a0) * (i + ph) / K); out = []
                for j in range(m): a = 2 * math.pi * (j + .5) / m; R1 = (Rr + r * k_ * math.cos(a)) * f; out.append((R1 * math.sin(t), r * k_ * math.sin(a), R1 * math.cos(t)))
                return out
            rs = [ring(i) for i in range(K + 1)]
            for i in range(K):
                for j in range(m): q = (j + 1) % m; s.face((rs[i][j], rs[i + 1][j], rs[i + 1][q], rs[i][q]), mat, glow, alpha)
            if not full: s.cap(rs[0], mat, glow, alpha); s.cap(rs[-1][::-1], mat, glow, alpha)
    def cbox(s, a, b, mat, q=1., top=None, bot=None, axis="y", glow=0, alpha=1, front=None, cap=None):
        """Caisson. Petit chanfrein (q < 1,3) : arêtes vives, la peinture fait la lumière ; grand : pans coupés francs.
        top / bot d'au moins 0,8 : une marche en retrait au lieu d'un biseau."""
        a, b = [min(u, v) for u, v in zip(a, b)], [max(u, v) for u, v in zip(a, b)]; i = "xyz".index(axis); d = [v - u for u, v in zip(a, b)]; o = [j for j in range(3) if j != i]
        t0, t1 = (bot or 0), (top or 0); t0, t1 = [min(t, d[i] * .4) if t >= .8 and min(d[o[0]], d[o[1]]) > 5 else 0 for t in (t0, t1)]
        def part(A, B, Q):
            if Q < 1.3 or min(d[o[0]], d[o[1]]) < Q * 2 + 1.5: s.box(A, B, mat, glow=bool(glow), alpha=alpha); return
            c = [(u + v) / 2 for u, v in zip(A, B)]; e = [(v - u) / 2 for u, v in zip(A, B)]; w, L, g = {"y": (e[0], e[1], e[2]), "x": (e[1], e[0], e[2]), "z": (e[0], e[2], e[1])}[axis]; Q = round(Q * 2) / 2
            with s.at(*c, **s.AX[axis]):
                rg = lambda y: [(-w + Q, y, g), (w - Q, y, g), (w, y, g - Q), (w, y, -g + Q), (w - Q, y, -g), (-w + Q, y, -g), (-w, y, -g + Q), (-w, y, g - Q)]
                s.poly(rg(-L), rg(L), mat, (cap or mat, cap or mat), glow, alpha)
        A, B = list(a), list(b); A[i] += t0; B[i] -= t1; part(A, B, q)
        for t, lo in ((t0, 1), (t1, 0)):
            if t:
                A, B = list(a), list(b); ins = min(1.5, max(1, t))
                if lo: B[i] = a[i] + t
                else: A[i] = b[i] - t
                for j in o: A[j] += ins; B[j] -= ins
                part(A, B, q - .5 if q >= 1.8 else q)
        for f, dec in (front or {}).items():      # décalque posé un cheveu devant la face
            i = {"south": 2, "north": 2, "east": 0, "west": 0, "up": 1, "down": 1}[f]; sg = 1 if f in ("south", "east", "up") else -1; A, B = list(a), list(b)
            for j in range(3):
                if j == i: A[j] = B[j] = (b[j] + .06 if sg > 0 else a[j] - .06)
                else: k_ = min(q, 1) + .3 if j != 1 else .5; A[j] += k_; B[j] -= k_
            s.face(CORN[f](A, B), dec[0] if isinstance(dec, tuple) else dec, 1 if isinstance(dec, tuple) else 0, stretch=True)
    def path(s, pts, step=1.):
        """Courbe lisse (Catmull-Rom) échantillonnée à pas constant."""
        P = [np.array(p, float) for p in pts]; P = [2 * P[0] - P[1]] + P + [2 * P[-1] - P[-2]]; out = []
        for i in range(1, len(P) - 2):
            for t in np.linspace(0, 1, 24, endpoint=False): out.append(.5 * ((2 * P[i]) + (P[i + 1] - P[i - 1]) * t + (2 * P[i - 1] - 5 * P[i] + 4 * P[i + 1] - P[i + 2]) * t * t + (3 * P[i] - P[i - 1] - 3 * P[i + 1] + P[i + 2]) * t ** 3))
        out.append(P[-2]); acc, res = 0, [out[0]]
        for a, b in zip(out, out[1:]):
            acc += np.linalg.norm(b - a)
            if acc >= step: res.append(b); acc = 0
        if np.linalg.norm(res[-1] - out[-1]) > step * .3: res.append(out[-1])
        return res
    def sweep(s, pts, rad, mat, m=8, caps=True, glow=0, alpha=1, turn=True):
        """Tuyau à section carrée suivant une suite de points (octogonale au-delà de 3) ; les points trop serrés sont sautés."""
        P = [np.array(p, float) for p in pts]; r0 = rad(0) if callable(rad) else rad; gap = max(1.5, r0 * 1.6); Q = [P[0]]
        for p in P[1:-1]:
            if np.linalg.norm(p - Q[-1]) >= gap and np.linalg.norm(p - P[-1]) >= gap * .6: Q.append(p)
        P = Q + [P[-1]]; ring_ = np.linalg.norm(P[0] - P[-1]) < 1e-3; m = 8 if r0 >= 1.45 and m >= 8 else 4; r = max(r0, .38) * (1.27 if m == 4 else 1.05); K = len(P); T = [P[min(i + 1, K - 1)] - P[max(i - 1, 0)] for i in range(K)]; T = [t / (np.linalg.norm(t) or 1) for t in T]
        if ring_: t = P[1] - P[-2]; T[0] = T[-1] = t / np.linalg.norm(t); caps = False
        u = np.cross(T[0], (0, 1, 0)); u = np.cross(T[0], (1, 0, 0)) if np.linalg.norm(u) < .1 else u; u /= np.linalg.norm(u); rs = []
        for i in range(K):
            u = u - np.dot(u, T[i]) * T[i]; u /= np.linalg.norm(u) or 1; v = np.cross(T[i], u); rs.append([P[i] + r * (math.cos(2 * math.pi * (j + .5) / m) * u + math.sin(2 * math.pi * (j + .5) / m) * v) for j in range(m)])
        for i in range(K - 1):
            for j in range(m): q = (j + 1) % m; s.face((rs[i][j], rs[i][q], rs[i + 1][q], rs[i + 1][j]), mat, glow, alpha)
        if caps: s.cap(rs[0][::-1], mat, glow, alpha); s.cap(rs[-1], mat, glow, alpha)
    def hose(s, pts, r=1.2, mat="rubber", step=.85, m=8, collar="steel"):
        """Durite : âme sombre, bagues épaisses régulières, colliers aux bouts."""
        r = max(r, .7); P = s.path(pts, max(1.6, r * .95)); m = 8 if r >= 2 else 4; s.sweep(P, r * .74, "dark" if mat != "rubber" else "black", m, caps=False)
        T = [P[min(i + 1, len(P) - 1)] - P[max(i - 1, 0)] for i in range(len(P))]; T = [t / np.linalg.norm(t) for t in T]; u = np.cross(T[0], (0, 1, 0)); u = np.cross(T[0], (1, 0, 0)) if np.linalg.norm(u) < .3 else u
        for a, b, ta, tb in zip(P, P[1:], T, T[1:]):                             # bagues : même orientation d'un bout à l'autre
            t = ta + tb; t = t / np.linalg.norm(t); u = u - np.dot(u, t) * t; u /= np.linalg.norm(u); v = np.cross(t, u); L = np.linalg.norm(b - a); c = (a + b) / 2; R1 = r * (1.27 if m == 4 else 1.05)
            rs = [[c + t * L * o + R1 * (math.cos(2 * math.pi * (j + .5) / m) * u + math.sin(2 * math.pi * (j + .5) / m) * v) for j in range(m)] for o in (-.36, .36)]
            for j in range(m): q = (j + 1) % m; s.face((rs[0][j], rs[0][q], rs[1][q], rs[1][j]), mat)
            s.cap(rs[0][::-1], mat); s.cap(rs[1], mat)
        if collar:
            for a, b in ((P[0], P[1]), (P[-1], P[-2])): d = (b - a) / np.linalg.norm(b - a); s.sweep([a - d * .2, a + d * 1.4], r * 1.25, collar, m)
    def cable(s, pts, r=.35, mat="red", step=1.6, m=5): s.sweep(s.path(pts, max(2.2, step)), max(r, .4), mat, 4, caps=False)
    def pipe(s, pts, r=1.5, mat="steel", bend=2.2, m=8, flanges=True):
        """Tuyauterie rigide à coudes arrondis et brides boulonnées."""
        P = [np.array(p, float) for p in pts]; out = [P[0]]
        for i in range(1, len(P) - 1):
            a, b, c = P[i - 1], P[i], P[i + 1]; u, v = (a - b) / np.linalg.norm(a - b), (c - b) / np.linalg.norm(c - b); bb = min(bend, np.linalg.norm(a - b) * .5, np.linalg.norm(c - b) * .5); p0, p1 = b + u * bb, b + v * bb
            out += [(1 - t) ** 2 * p0 + 2 * t * (1 - t) * b + t * t * p1 for t in (0, .5, 1)]
        out.append(P[-1]); s.sweep(out, r, mat, m)
        if flanges:
            for a, b in ((P[0], P[1]), (P[-1], P[-2])): d = (b - a) / np.linalg.norm(b - a); s.sweep([a, a + d * .9], r * 1.45, "iron", m)
    def bolts(s, x, y, z, r, n, axis="y", size=.55, mat="steel", ph=0):
        with s.at(x, y, z, **s.AX[axis]):
            n = min(n, 8); size = max(size, .9)
            for i in range(n): t = 2 * math.pi * (i + ph) / n; s.c(math.sin(t) * r, size * .3, math.cos(t) * r, size, size * .6, size, mat, skip=("down",))
    def led(s, x, y, z, c="cyan", w=.7, hh=.7, d=.25): s.c(x, y, z, w, hh, d, "led_" + c, glow=True)
    def radial(s, n, fn, ph=0):
        for i in range(n):
            with s.at(ry=360 * (i + ph) / n): fn(i)
    def mirror(s, fn):
        fn()
        with s.flip(): fn()
    # ---- cuisson : chaque face est peinte, texel par texel, avec son ombre
    D = 2
    def bake(s, radius=9, floor=0, strength=1.):
        s.unstick(); F = s.q; n = len(F); occ = []
        for P, mat, nn, g, al, gr, st, tint, fl in F:
            for i in range(1, len(P) - 1, 2): q = [P[0], P[i], P[i + 1], P[min(i + 2, len(P) - 1)]]; o = np.zeros(37, np.float32); o[:12] = np.concatenate(q); o[20:23] = nn; o[35] = g; o[36] = .5 if mat.startswith("x_") else al; occ.append((o, len(occ)))
        own = []; [own.extend([k_] * len(range(1, len(f[0]) - 1, 2))) for k_, f in enumerate(F)]; O = np.array([o for o, _ in occ], np.float32); own = np.array(own, np.int32)
        pts, nrm, who, info = [], [], [], []; tot = 0
        for k_, (P, mat, nn, g, al, gr, st, tint, fl) in enumerate(F):
            u = P[1] - P[0]; u = u / np.linalg.norm(u); v = np.cross(nn, u); A = np.array([[np.dot(p - P[0], u), np.dot(p - P[0], v)] for p in P]); lo, hi = A.min(0), A.max(0); L = np.maximum(hi - lo, 1e-4); W, H = max(1, int(round(L[0] * s.D))), max(1, int(round(L[1] * s.D)))
            gx, gy = np.meshgrid((np.arange(W) + .5) / W * L[0] + lo[0], (np.arange(H - 1, -1, -1) + .5) / H * L[1] + lo[1]); X = P[0] + gx[..., None] * u + gy[..., None] * v; mask = np.ones((H, W), bool)
            if len(P) != 4 or st is False and abs(np.dot(P[2] - P[1], u)) + abs(np.dot(P[3] - P[0], u)) > .05:
                for i in range(len(P)): e = A[(i + 1) % len(P)] - A[i]; mask &= (e[0] * (gy - A[i][1]) - e[1] * (gx - A[i][0])) / (np.linalg.norm(e) or 1) > -.35
            info.append((A, lo, L, W, H, mask, tot, u, v)); pts.append(X.reshape(-1, 3)); nrm.append(np.repeat(nn[None], W * H, 0)); who.append(np.full(W * H, k_, np.int32)); tot += W * H
        X, Nn, who = np.concatenate(pts).astype(np.float32), np.concatenate(nrm).astype(np.float32), np.concatenate(who); X = np.ascontiguousarray(X); out = np.zeros(tot, np.float32); IP = ctypes.POINTER(ctypes.c_int)
        LIB.ao_pts(O.ctypes.data_as(FP), len(O), own.ctypes.data_as(IP), X.ctypes.data_as(FP), Nn.ctypes.data_as(FP), who.ctypes.data_as(IP), tot, ctypes.c_float(radius), ctypes.c_float(floor), out.ctypes.data_as(FP))
        rows, gs = [], []; S, SH = AT.size, AT.high; s.texels = tot
        for k_, (P, mat, nn, g, al, gr, st, tint, fl) in enumerate(F):
            A, lo, L, W, H, mask, o0, u, v = info[k_]; ao = out[o0:o0 + W * H].reshape(H, W)
            if al > .99 and not g and ao.max() < .015: continue                  # face entièrement enfouie
            lit = np.clip((ao - .10) / .72, 0, 1) ** .8; lit = 1 - (1 - lit) * strength; cen = sum(P) / len(P); key = zlib.crc32(np.round(cen * 2).astype(int).tobytes()) % 5; up = 1 if nn[1] > .7 else -1 if nn[1] < -.7 else 0
            if mat in AT.raw and (st or AT.raw[mat].shape[0] < 60):
                im = AT.raw[mat]
            elif mat in AT.raw:                                                  # matière dessinée à la main : pavée au texel, ombrée
                r_ = AT.raw[mat]; yy, xx = np.mgrid[0:H, 0:W]; im = r_[yy % r_.shape[0], xx % r_.shape[1]].copy(); q = np.round((.45 + .55 * lit) * 8) / 8; im[..., :3] = np.clip(im[..., :3] * q[..., None] * np.array((1, 1, 1.03)), 0, 255)
            elif mat in AT.gen:
                f = 1; need = AT.cells[mat][4] if len(AT.cells[mat]) > 4 else 0
                tall = need and need < 200 and AT.cells[mat][5] if len(AT.cells[mat]) > 5 else 0
                while need and (W * f < need or H * f < tall) and f < 12: f += 1
                if len(AT.cells[mat]) > 5:                                       # texte : le plus petit raffinement qui remplit bien la plaque
                    fill = lambda q: min((W * q - 2) // (need - 2), (H * q - 1) // (tall - 1)) / q; best = max(fill(q) for q in range(f, f + 4)); f = next(q for q in range(f, f + 4) if fill(q) >= best * .86)
                im = AT.gen[mat](W * f, H * f)
                if not g: q = np.round((.5 + .5 * lit) * 7) / 7; im = im.copy(); q = np.repeat(np.repeat(q, f, 0), f, 1); im[..., :3] = np.clip(im[..., :3] * q[..., None], 0, 255)
            else:
                ng = s.edges(A, lo, L, W, H) if (len(P) != 4 or not mask.all()) and min(W, H) >= 4 else None
                im = s.peintre(mat, W, H, P[0], nn, u, v, lo, L, lit, s.groups[gr]["name"].split(":")[-1] if gr < len(s.groups) else "", s.D) if getattr(s, "peintre", None) and not mat.startswith(("led_", "plasma_", "glass")) and mat != "lamp" and (mat[0] == "~" or not getattr(s, "articule", False)) else PX.paint(mat, W, H, key, lit if not g else np.ones((H, W)), mask, up, None, getattr(s, "tone", 0), ng)
            if al < .99 and not mat.startswith(("glass", "~")): im = im.copy(); im[..., 3] = (im[..., 3] * al).astype(np.uint8) if mat.startswith("x_") else int(al * 255)
            if fl: im = im[:, ::-1]
            x, y, w, hh = AT.place(np.ascontiguousarray(im)); uv = [((x + min(w - .02, max(.02, (a[0] - lo[0]) / L[0] * w))) / S, (y + min(hh - .02, max(.02, (1 - (a[1] - lo[1]) / L[1]) * hh))) / SH) for a in A]
            for i in range(1, len(P) - 1, 2):
                ix = [0, i, i + 1, min(i + 2, len(P) - 1)]; r_ = np.zeros(37, np.float32); r_[:12] = np.concatenate([P[j] for j in ix]); r_[12:20] = np.array([uv[j] for j in ix]).ravel(); r_[20:23] = nn; r_[23:35] = np.tile(tint, 4) * (-1 if mat == "tint" or mat.startswith("rk_") else 1); r_[35] = g; r_[36] = .98 if al < .99 else 1; rows.append(r_); gs.append(gr)
        s.a, s.g = np.array(rows, np.float32), np.array(gs); return s
    def unstick(s, eps=.045):
        """Deux faces du même plan qui se recouvrent scintilleraient : la plus petite est avancée d'un cheveu."""
        B = {}
        for i, f in enumerate(s.q):
            n = f[2]; d = float(np.dot(f[0][0], n)); f.append(0)
            for o in (0, 1): B.setdefault((round(n[0], 1) + 0., round(n[1], 1) + 0., round(n[2], 1) + 0., f[5], int(math.floor(d * 4 + o * .5)) * 2 + o), []).append((i, d))
        area = [float(np.linalg.norm(sum((np.cross(f[0][i] - f[0][0], f[0][i + 1] - f[0][0]) for i in range(1, len(f[0]) - 1)), np.zeros(3)))) / 2 for f in s.q]; done = set(); s.stuck = 0
        def proj(f, u, v): return np.array([(np.dot(p, u), np.dot(p, v)) for p in f[0]])
        def over(a, b):
            """Séparation des contours convexes (avec une marge : un bord commun ne compte pas)."""
            for P, Q in ((a, b), (b, a)):
                for i in range(len(P)):
                    e = P[(i + 1) % len(P)] - P[i]; m = np.array((e[1], -e[0])); l = np.linalg.norm(m)
                    if l < 1e-6: continue
                    m = m / l; x, y = P @ m, Q @ m
                    if min(x.max(), y.max()) - max(x.min(), y.min()) < .06: return False
            return True
        for L in B.values():
            if len(L) < 2: continue
            for a in range(len(L)):
                for b in range(a + 1, len(L)):
                    i, j = L[a][0], L[b][0]
                    if (i, j) in done or abs(L[a][1] - L[b][1]) > .03: continue
                    f, g = s.q[i], s.q[j]
                    if np.dot(f[2], g[2]) < .9995: continue
                    done.add((i, j)); n = f[2]; u = np.cross(n, (0, 1, 0)) if abs(n[1]) < .9 else np.cross(n, (1, 0, 0)); u /= np.linalg.norm(u); v = np.cross(n, u)
                    if over(proj(f, u, v), proj(g, u, v)):
                        s.stuck += 1; lo_, hi_ = (i, j) if area[i] < area[j] - .01 or abs(area[i] - area[j]) <= .01 and i > j else (j, i); s.q[lo_][9] = max(s.q[lo_][9], min(3, s.q[hi_][9] + 1))
        for f in s.q:
            if f[9]: f[0] = [p + f[2] * eps * f[9] for p in f[0]]
            f.pop()
    def edges(s, A, lo, L, W, H):
        """Pour chaque texel : distance au bord le plus proche, et éclairage de ce bord."""
        X, Y = np.meshgrid((np.arange(W) + .5) / W * L[0] + lo[0], (np.arange(H - 1, -1, -1) + .5) / H * L[1] + lo[1]); D_ = np.full((H, W), 1e9); S_ = np.zeros((H, W)); n = len(A)
        for i in range(n):
            e = A[(i + 1) % n] - A[i]; l = np.linalg.norm(e)
            if l < .15: continue
            d = (e[0] * (Y - A[i][1]) - e[1] * (X - A[i][0])) / l * s.D; k_ = d < D_ - .01; D_[k_] = d[k_]; S_[k_] = -e[0] / l - e[1] / l * .5
        return np.maximum(D_, 0), S_
    def bounds(s): p = s.a[:, :12].reshape(-1, 3); return p.min(0), p.max(0)
    def rbm(s):
        """Fichier binaire : groupes puis quadrilatères (positions au 1/64, UV sur 16 bits, normale, couleurs)."""
        v3 = any(g.get("dir") for g in s.groups)          # RBM3 : le flottement suit une direction propre au groupe
        v4 = getattr(s, "articule", False)                # RBM4 : chaque groupe suit son parent (mâchoire et tête, genou et cuisse)
        out = [b"RBM4" if v4 else b"RBM3" if v3 else b"RBM2", struct.pack("<HI", len(s.groups), len(s.a))]
        for g in s.groups: out.append(struct.pack("<3fBfff", *g["pivot"], "xyz".index(g["axis"]), g["speed"], g.get("bob", 0), g.get("pulse", 0)) + (struct.pack("<3f", *(g.get("dir") or (0, 1, 0))) if v3 and not v4 else b"") + (struct.pack("<B", g.get("parent", 0)) if v4 else b""))
        for q, g in zip(s.a, s.g):
            fl = (1 if q[35] > 0 else 0) | (2 if q[36] < .99 else 0) | (4 if q[23] < 0 else 0)
            out.append(struct.pack("<BBB3b", int(g), fl, int(round(q[36] * 255)), *[int(round(v * 127)) for v in q[20:23]]))
            for m in range(4): out.append(struct.pack("<3h2H3B", *[int(round(v * 64)) for v in q[m * 3:m * 3 + 3]], *[int(min(65535, max(0, round(v * 65535)))) for v in q[12 + m * 2:14 + m * 2]], *[int(min(255, max(0, round(abs(v) * 255)))) for v in q[23 + m * 3:26 + m * 3]]))
        import gzip
        with open(os.path.join(ROOT, "giant", s.name + ".rbm"), "wb") as f: f.write(gzip.compress(b"".join(out), 9, mtime=0))
        old = os.path.join(ROOT, "giant", s.name + ".json")
        if os.path.exists(old): os.remove(old)
        return len(s.a)
    def render(s, yaw=35, pitch=22, size=700, tex=None, persp=3.2, entity=1, bg=(52, 57, 66), a=None, bounds=None, glow=True):
        a = s.a if a is None else a; p = a[:, :12].reshape(-1, 3); lo, hi = bounds or (p.min(0), p.max(0)); c = ((lo + hi) / 2).astype(np.float32); rad = np.linalg.norm(hi - lo) / 2
        y, q = math.radians(yaw), math.radians(pitch); f = -np.array([math.sin(y) * math.cos(q), math.sin(q), math.cos(y) * math.cos(q)]); r = np.cross(f, (0, 1, 0)); r /= np.linalg.norm(r); u = np.cross(r, f)
        P = p - c; w = max((P @ r).max() - (P @ r).min(), (P @ u).max() - (P @ u).min()); K = 2; W = size * K
        t = np.asarray(tex or AT.im, np.float32); im = np.zeros((W, W, 3), np.float32); im[:] = bg; z = np.full((W, W), 1e9, np.float32); fl = lambda v: np.asarray(v, np.float32).ctypes.data_as(FP)
        t2 = t.copy(); t2[..., 3] /= 255; t2 = np.ascontiguousarray(t2); cc = a.copy(); tn = cc[:, 23] < 0; cc[tn, 23:35] = np.tile(getattr(s, 'accent', (.35, .75, .85)), 4)
        R_, U_, F_, C_ = [np.asarray(v, np.float32) for v in (r, u, f, c)]
        LIB.raster(cc.ctypes.data_as(FP), len(cc), t2.ctypes.data_as(FP), t2.shape[1], t2.shape[0], R_.ctypes.data_as(FP), U_.ctypes.data_as(FP), F_.ctypes.data_as(FP), C_.ctypes.data_as(FP), ctypes.c_float(W * .92 / w), ctypes.c_float(persp * rad if persp else 0), W, W, im.ctypes.data_as(FP), z.ctypes.data_as(FP), entity)
        return Image.fromarray(np.clip(im, 0, 255).astype("uint8")).resize((size, size), Image.BOX)

def save_atlas():
    AT.im.save(os.path.join(ROOT, "textures", "giant", "kit.png"), optimize=False)
def tile(views, out, cols=2):
    s = views[0].width; W = Image.new("RGB", (s * cols, s * ((len(views) + cols - 1) // cols)))
    for i, v in enumerate(views): W.paste(v, (i % cols * s, i // cols * s))
    W.save(out)
def flat(m, name, view=(24, 212), n=64):
    """Icône plate (64 px, contour sombre) rendue depuis le modèle."""
    r1, r2 = [np.asarray(m.render(view[1] - 180, view[0], 512, persp=40, entity=0, bg=c)).astype(float) for c in ((255, 0, 255), (0, 255, 0))]; al = np.clip(1 - abs(r1 - r2).mean(2) / 255, 0, 1)[..., None]
    ic = icon(np.concatenate([np.clip((r1 - (1 - al) * (255, 0, 255)) / np.maximum(al, .02), 0, 255), al * 255], 2), n); ic.save(os.path.join(ROOT, "textures", "item", name + ".png"))
def icon(im, n):
    ys, xs = np.where(im[..., 3] > 90); im = Image.fromarray(im.astype("uint8"), "RGBA").crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    q = np.asarray(im).astype(float); pm = Image.fromarray(np.concatenate([q[..., :3] * (q[..., 3:] / 255), q[..., 3:]], 2).astype("uint8")); f = (n - 4) / max(im.size); w, hh = max(1, round(im.width * f)), max(1, round(im.height * f)); q = np.asarray(pm.resize((w, hh), Image.BOX)).astype(float); q[..., :3] = np.clip(q[..., :3] / np.maximum(q[..., 3:] / 255, .01), 0, 255); q[..., 3] = (q[..., 3] > 110) * 255
    sm = Image.fromarray(q.astype("uint8")); out = Image.new("RGBA", (n, n)); mk = sm.split()[3]; ink = Image.new("RGBA", sm.size, (16, 19, 24, 255)); x0, y0 = (n - w) // 2, (n - hh) // 2
    for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)): out.paste(ink, (x0 + ox, y0 + oy), mk)
    out.paste(sm, (x0, y0), mk); return out
