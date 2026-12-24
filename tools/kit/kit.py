"""Atelier de modèles Rebirth : matières peintes, volumes (caissons chanfreinés, dômes, tores, durites), occlusion cuite.
Unité : 1/16 de bloc. Façade vers +z (sud), sol à y = 0. Densité : 2 texels par unité (32 par bloc).
Un modèle s'exporte en .rbm (machines dessinées par GiantRenderer) ou en .obj (blocs et objets, chargeur NeoForge)."""
import ctypes, json, math, os, random, struct
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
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
    def __init__(s, size=1024):
        s.size, s.im, s.cells, s.cur = size, Image.new("RGBA", (size, size), (30, 33, 38, 255)), {}, [0, 0, 0]
    def put(s, name, img, pad=2):
        w, hh = img.size; W, H = w + 2 * pad, hh + 2 * pad
        if s.cur[0] + W > s.size: s.cur = [0, s.cur[1] + s.cur[2], 0]
        assert s.cur[1] + H <= s.size, "atlas plein : " + name
        x, y = s.cur[0], s.cur[1]
        big = Image.new("RGBA", (W, H))                       # bords étirés : pas de bavure entre cases
        for ox, oy, bx in ((0, pad, (0, 0, 1, hh)), (W - pad, pad, (w - 1, 0, w, hh)), (pad, 0, (0, 0, w, 1)), (pad, H - pad, (0, hh - 1, w, hh))):
            st = img.crop(bx).resize((pad, hh) if bx[2] - bx[0] == 1 and bx[3] - bx[1] == hh else (w, pad)); big.paste(st, (ox, oy))
        for ox, oy, p in ((0, 0, (0, 0)), (W - pad, 0, (w - 1, 0)), (0, H - pad, (0, hh - 1)), (W - pad, H - pad, (w - 1, hh - 1))): big.paste(img.getpixel(p), (ox, oy, ox + pad, oy + pad))
        big.paste(img, (pad, pad)); s.im.paste(big, (x, y))
        s.cells[name] = (x + pad, y + pad, w, hh); s.cur[0] += W; s.cur[2] = max(s.cur[2], H)
        return name
AT = Atlas()

def txt(d, s, xy, size, fill, anchor="mm", font=FONT): d.text(xy, s, font=ImageFont.truetype(font, size), fill=h(fill), anchor=anchor)

# ---------------------------------------------------------------- matières (64 × 64 = 2 blocs)
N = 64
def sheet(base, grain=.030, grad=.07, blotch=.05, edge=(1.34, .58), brushed=False):
    """Tôle : nuages doux, grain par amas, coulures, arête claire en haut et à gauche, sombre en bas et à droite."""
    b = h(base); rng = np.random.RandomState(R.randrange(1 << 30))
    lo = Image.fromarray((rng.rand(9, 9) * 255).astype("uint8")).resize((N, N), Image.BICUBIC); lo = np.asarray(lo, float) / 255 - .5
    g = rng.rand(N, N) - .5; g2 = np.repeat(np.repeat(rng.rand(N // 2, N // 2) - .5, 2, 0), 2, 1)
    st = np.tile((rng.rand(1, N) - .5), (N, 1)) if not brushed else np.tile((rng.rand(N, 1) - .5), (1, N))
    y = np.linspace(.5, -.5, N)[:, None]
    f = 1 + grad * y + blotch * lo * 2 + grain * (g * .8 + g2 * 1.2) + (.05 if brushed else .022) * st
    im = Image.new("RGBA", (N, N)); px = im.load()
    for j in range(N):
        for i in range(N):
            v = f[j, i]
            if edge:
                if j == 0 or i == 0: v *= edge[0]
                elif j == 1 or i == 1: v *= 1 + (edge[0] - 1) * .28
                if j == N - 1 or i == N - 1: v *= edge[1]
                elif j == N - 2 or i == N - 2: v *= 1 - (1 - edge[1]) * .35
            px[i, j] = k(b, v)
    return im
def rivet(d, x, y, b): d.point((x, y), fill=k(b, 1.5)); d.point((x + 1, y), fill=k(b, 1.05)); d.point((x, y + 1), fill=k(b, .85)); d.point((x + 1, y + 1), fill=k(b, .5))
def seam(d, a, b, base):
    d.line([a, b], fill=k(base, .56)); o = (1, 0) if a[0] == b[0] else (0, 1); d.line([(a[0] + o[0], a[1] + o[1]), (b[0] + o[0], b[1] + o[1])], fill=k(base, 1.24))
def wear(im, base, amt, under="#a9b0b6"):
    """Éclats sur les arêtes, jamais au milieu."""
    px = im.load()
    for _ in range(int(amt * 60)):
        e = R.randrange(4); p = R.randrange(3, N - 6); L = R.randrange(1, 5); q = R.choice((0, 1, 1, 2))
        for t in range(L):
            x, y = ((p + t, q), (p + t, N - 1 - q), (q, p + t), (N - 1 - q, p + t))[e]
            if x < N and y < N: px[x, y] = mix(px[x, y], under, .62)
    return im
def panelled(base, seed, vents=True, accent=None):
    """Tôle découpée : grands panneaux inégaux, vis, trappe, ouïes."""
    rr = random.Random(seed); im = sheet(base); d = ImageDraw.Draw(im)
    xs, ys = [0, rr.choice((22, 26, 38, 42)), 64], [0, rr.choice((20, 28, 36, 44)), 64]
    seam(d, (xs[1], 2), (xs[1], 61), base); yy = ys[1]; seam(d, (2, yy), (xs[1] - 1, yy), base); y2 = rr.choice((16, 24, 40, 48)); seam(d, (xs[1] + 2, y2), (61, y2), base)
    for x, y in ((4, 4), (xs[1] - 5, 4), (4, yy - 5), (xs[1] - 5, yy - 5), (xs[1] + 5, 4), (58, 4), (xs[1] + 5, 58), (58, 58), (4, 58), (xs[1] - 5, 58)): rivet(d, x, y, base)
    if vents:
        w = xs[1] - 14; x0 = 7
        for q in range(3): y = yy + 8 + q * 4; d.line([(x0, y), (x0 + w, y)], fill=k(base, .42)); d.line([(x0, y + 1), (x0 + w, y + 1)], fill=k(base, 1.22))
        a = (xs[1] + 8, y2 + 8, 56, min(56, y2 + 24))
        if a[3] - a[1] > 7: d.rectangle(a, outline=k(base, .55)); d.rectangle([a[0] + 1, a[1] + 1, a[2] + 1, a[3] + 1], outline=k(base, 1.2)); d.rectangle([a[2] - 5, (a[1] + a[3]) // 2 - 1, a[2] - 3, (a[1] + a[3]) // 2 + 1], fill=k(base, .5))
    if accent: d.rectangle([2, yy + 2, xs[1] - 1, yy + 4], fill=h(accent))
    return wear(im, base, .3)
for n, c in PAL.items(): AT.put(n, wear(sheet(c), c, .35 if n not in ("dark", "black", "char", "iron", "steel") else .15))
for i, n in enumerate(("white", "pearl", "steel", "iron", "char", "dark")): AT.put(n + "_p", panelled(PAL[n], 100 + i))
def louvre(base, step=8):
    im = sheet(base, edge=None); d = ImageDraw.Draw(im)
    for y in range(0, N, step): d.rectangle([0, y, N, y + step // 2 - 1], fill=k(base, .38)); d.line([(0, y + step // 2), (N, y + step // 2)], fill=k(base, 1.45)); d.line([(0, y + step - 1), (N, y + step - 1)], fill=k(base, .72))
    return im
AT.put("ribs", louvre(PAL["iron"])); AT.put("fins", louvre(PAL["steel"], 4)); AT.put("ribs_d", louvre(PAL["char"])); AT.put("ribs_w", louvre(PAL["white"]))
im = sheet(PAL["dark"], edge=None); d = ImageDraw.Draw(im)
for y in range(0, N, 4):
    for x in range((y // 4 % 2) * 2, N, 4): d.point([(x, y), (x + 1, y), (x, y + 1), (x + 1, y + 1)], fill=k(PAL["iron"], .95)); d.point((x, y), fill=k(PAL["steel"], 1.1))
AT.put("mesh", im)
im = sheet(PAL["iron"], edge=None, brushed=True); d = ImageDraw.Draw(im)
for y in range(0, N, 8):
    for x in range((y // 8 % 2) * 8, N, 16): d.line([(x + 1, y + 5), (x + 5, y + 1)], fill=k(PAL["steel"], 1.25)); d.line([(x + 2, y + 6), (x + 6, y + 2)], fill=k(PAL["char"], .8))
AT.put("tread", im)
def wound(c, step=4):
    im = Image.new("RGBA", (N, N)); d = ImageDraw.Draw(im)
    for y in range(N): f = (1.35, 1.12, .85, .5)[y % step] if step == 4 else 1; d.line([(0, y), (N, y)], fill=k(c, f * (1 + .04 * math.sin(y * 1.7))))
    for x in range(0, N, 16): d.line([(x, 0), (x, N)], fill=k(c, .55))
    return im
AT.put("coil", wound(PAL["copper"])); AT.put("coil_v", wound(PAL["violet"])); AT.put("coil_b", wound(PAL["blue"]))
im = Image.new("RGBA", (N, N)); d = ImageDraw.Draw(im)
for q in range(-N, 2 * N, 32): d.polygon([(q, N), (q + N, 0), (q + N + 16, 0), (q + 16, N)], fill=h("#e8b524"))
a = np.asarray(im).copy(); mk = a[..., 3] == 0; a[mk] = h("#1d2024"); hz = Image.fromarray(a); s_ = sheet("#808080", edge=(1.2, .6)); hz = Image.fromarray(np.clip(np.asarray(hz, float) * (np.asarray(s_, float) / 128), 0, 255).astype("uint8")); hz.putalpha(255); AT.put("hazard", hz)
def foil(c):
    im = sheet(c, edge=None); d = ImageDraw.Draw(im); rr = random.Random(3)
    for _ in range(46):
        x, y = rr.randrange(N), rr.randrange(N); p = [(x, y), (x + rr.randrange(-14, 14), y + rr.randrange(5, 14)), (x + rr.randrange(4, 16), y + rr.randrange(-6, 10))]; d.polygon(p, fill=k(c, rr.choice((.72, .88, 1.15, 1.35, 1.6))))
    for q in (0, 32): d.line([(q, 0), (q, N)], fill=k(c, .5)); d.line([(0, q), (N, q)], fill=k(c, .5))
    return im
AT.put("foil", foil(PAL["gold"])); AT.put("foil_s", foil("#aeb6bd"))
im = sheet("#22262b", .05, edge=None); d = ImageDraw.Draw(im)
for y in range(0, N, 4): d.line([(0, y), (N, y)], fill=k("#22262b", .6)); d.line([(0, y + 1), (N, y + 1)], fill=k("#22262b", 1.5))
AT.put("rubber", im); AT.put("hose", im); AT.put("hose_o", louvre(PAL["orange"], 4)); AT.put("hose_y", louvre(PAL["amber"], 4)); AT.put("hose_s", louvre("#9aa2aa", 4))
im = sheet("#cfe6ea", .02, edge=(1.2, .8)); d = ImageDraw.Draw(im)
for q in (10, 14, 40): d.line([(q, 60), (q + 26, 4)], fill=(255, 255, 255, 255), width=2 if q == 14 else 1)
AT.put("glass", im)
def soup(c, seed):
    rng = np.random.RandomState(seed); a = np.zeros((N, N))
    for s_, w in ((5, .5), (9, .3), (17, .2)): a += w * np.asarray(Image.fromarray((rng.rand(s_, s_) * 255).astype("uint8")).resize((N, N), Image.BICUBIC), float) / 255
    a = (a - a.min()) / (a.max() - a.min()); a = np.round(a * 6) / 6; im = Image.new("RGBA", (N, N)); px = im.load()
    for j in range(N):
        for i in range(N):
            v = a[j, i]; px[i, j] = mix(tuple(int(q ** 1.6 / 255 ** .6 * .62) for q in h(c)[:3]), c, v * 1.7) if v < .6 else mix(c, "#ffffff", (v - .6) * 2.1)
    return im
for n in ("cyan", "violet", "green", "orange", "blue", "magenta"): AT.put("plasma_" + n, soup(GLOW[n], len(n) * 7))
for n, c in GLOW.items(): AT.put("led_" + n, Image.new("RGBA", (8, 8), h(c)))
im = Image.new("RGBA", (N, 16)); d = ImageDraw.Draw(im)
for y in range(16): d.line([(0, y), (N, y)], fill=mix("#fff3cf", "#ffffff", 1 - abs(y - 7.5) / 7.5))
AT.put("lamp", im.resize((N, N)))

# ---------------------------------------------------------------- décalques
def label(name, text, bg="char", fg="#e9eef2", size=20, w=None, hh=None, stripe=None):
    f = ImageFont.truetype(FONT, size); w = w or int(f.getlength(text)) + 16; hh = hh or size + 8
    im = Image.new("RGBA", (w, hh), h(PAL.get(bg, bg))); d = ImageDraw.Draw(im)
    if stripe: d.rectangle([0, 0, 5, hh], fill=h(PAL.get(stripe, stripe)))
    txt(d, text, (w // 2 + (3 if stripe else 0), hh // 2), size, fg); return AT.put(name, im)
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
def dial(name, accent, size=32):
    im = Image.new("RGBA", (size, size), h(PAL["char"])); d = ImageDraw.Draw(im); a = h(GLOW.get(accent, accent)); c = size / 2 - .5
    d.ellipse([1, 1, size - 2, size - 2], fill=h("#e8ecee"), outline=h("#6d757d"), width=2)
    for i in range(-4, 5): t = math.radians(i * 28 - 90); d.line([(c + math.cos(t) * size * .33, c + math.sin(t) * size * .33), (c + math.cos(t) * size * .41, c + math.sin(t) * size * .41)], fill=h("#c43433" if i > 2 else "#30363c"))
    t = math.radians(20 - 90); d.line([(c, c), (c + math.cos(t) * size * .32, c + math.sin(t) * size * .32)], fill=h("#d2402f"), width=2); d.ellipse([c - 2, c - 2, c + 2, c + 2], fill=h("#30363c")); return AT.put(name, im)
def fan(name, blades=9, base="char", hub="amber", size=64):
    im = Image.new("RGBA", (size, size), h(PAL[base])); d = ImageDraw.Draw(im); c = size / 2 - .5
    d.ellipse([1, 1, size - 2, size - 2], fill=h("#0c0f12"), outline=k(PAL["steel"], 1.1), width=2)
    for i in range(blades):
        t = 2 * math.pi * i / blades; P = [(c + math.cos(t + o) * r, c + math.sin(t + o) * r) for o, r in ((0, size * .13), (.12, size * .43), (.46, size * .44), (.42, size * .13))]
        d.polygon(P, fill=k(PAL["steel"], .78)); d.line([P[0], P[1]], fill=k(PAL["steel"], 1.35))
    d.ellipse([c - size * .14, c - size * .14, c + size * .14, c + size * .14], fill=h(PAL[hub]), outline=h("#15181c")); d.ellipse([c - 2, c - 2, c + 1, c + 1], fill=k(PAL[hub], 1.5)); return AT.put(name, im)
def buttons(name, cols=8, rows=3, seed=1, cell=8, base="char"):
    rr = random.Random(seed); im = Image.new("RGBA", (cols * cell, rows * cell), h(PAL[base])); d = ImageDraw.Draw(im)
    for y in range(rows):
        for x in range(cols):
            c = rr.choice(["#4b545e"] * 5 + ["#e8ecef"] * 2 + [GLOW["cyan"], GLOW["amber"], GLOW["red"], GLOW["green"]]); a = (x * cell + 1, y * cell + 1, x * cell + cell - 3, y * cell + cell - 3)
            d.rectangle([a[0], a[1] + 1, a[2] + 1, a[3] + 1], fill=h("#0d1013")); d.rectangle(a, fill=h(c)); d.line([(a[0], a[1]), (a[2], a[1])], fill=k(c, 1.3))
    return AT.put(name, im)
fan("fan"); fan("fan_c", 7, hub="cyan"); fan("fan_w", 11, "white", "blue"); dial("dial", "red")
buttons("keys", 8, 3, 5); buttons("keys2", 6, 4, 9); buttons("keyboard", 14, 4, 2, 6)
im = Image.new("RGBA", (64, 64), h(PAL["char"])); d = ImageDraw.Draw(im); d.ellipse([1, 1, 62, 62], fill=h("#0b0d10"), outline=k(PAL["steel"], 1.2), width=3); d.ellipse([10, 10, 53, 53], outline=h(PAL["iron"]), width=2)
for q in range(8): t = q * math.pi / 4; d.ellipse([31 + 27 * math.cos(t) - 2, 31 + 27 * math.sin(t) - 2, 32 + 27 * math.cos(t) + 1, 32 + 27 * math.sin(t) + 1], fill=k(PAL["steel"], 1.3))
AT.put("port", im)
im = sheet(PAL["steel"], edge=None).resize((64, 64)); d = ImageDraw.Draw(im); d.ellipse([0, 0, 63, 63], outline=k(PAL["steel"], .5), width=2); d.ellipse([18, 18, 45, 45], fill=k(PAL["iron"], .9), outline=k(PAL["steel"], 1.4), width=2)
for q in range(12): t = q * math.pi / 6; x, y = 31.5 + 24 * math.cos(t), 31.5 + 24 * math.sin(t); d.ellipse([x - 2.5, y - 2.5, x + 2.5, y + 2.5], fill=k(PAL["char"], 1)); d.point((x - 1, y - 1), fill=k(PAL["steel"], 1.5))
AT.put("flange", im)

# ================================================================ maillage
CORN = {"south": lambda a, b: ((a[0], a[1], b[2]), (b[0], a[1], b[2]), (b[0], b[1], b[2]), (a[0], b[1], b[2])), "north": lambda a, b: ((b[0], a[1], a[2]), (a[0], a[1], a[2]), (a[0], b[1], a[2]), (b[0], b[1], a[2])),
        "east": lambda a, b: ((b[0], a[1], b[2]), (b[0], a[1], a[2]), (b[0], b[1], a[2]), (b[0], b[1], b[2])), "west": lambda a, b: ((a[0], a[1], a[2]), (a[0], a[1], b[2]), (a[0], b[1], b[2]), (a[0], b[1], a[2])),
        "up": lambda a, b: ((a[0], b[1], b[2]), (b[0], b[1], b[2]), (b[0], b[1], a[2]), (a[0], b[1], a[2])), "down": lambda a, b: ((a[0], a[1], a[2]), (b[0], a[1], a[2]), (b[0], a[1], b[2]), (a[0], a[1], b[2]))}
def rotm(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg)); i = "xyz".index(axis)
    return np.array([[[1, 0, 0], [0, c, -s], [0, s, c]], [[c, 0, s], [0, 1, 0], [-s, 0, c]], [[c, -s, 0], [s, c, 0], [0, 0, 1]]][i], float)
def segs(L, size):
    """Découpe d'une longueur L (texels) : les bords de la face tombent sur les bords de la matière, le milieu se répète."""
    if L < 5: return [(0, 1, 8, 8 + L)]
    if L <= size: return [(0, .5, 0, L / 2), (.5, 1, size - L / 2, size)]
    out, e = [(0, 32 / L, 0, 32)], 32; mid = L - 64
    if mid > 0:
        n = max(1, round(mid / 48)); st = mid / n
        for i in range(n): out.append(((e + i * st) / L, (e + (i + 1) * st) / L, 8, 8 + min(st, 52)))
    out.append(((L - 32) / L, 1, size - 32, size)); return out

def segs_p(L, size, rr):
    """Tôle découpée : fin liseré de bord, puis un morceau d'un seul tenant pris au hasard (les trappes ne sont jamais coupées en deux)."""
    if L < 14: return segs(L, size)
    if L > size: return segs(L, size)
    o = rr.randrange(2, max(3, int(size - 2 - (L - 4)))); return [(0, 2 / L, 0, 2), (2 / L, 1 - 2 / L, o, o + L - 4), (1 - 2 / L, 1, size - 2, size)]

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
    def group(s, name, pivot=(0, 0, 0), axis="y", speed=1, bob=0, pulse=0):
        """Partie animée. pivot : dans le repère courant ; speed : tours relatifs ; bob : amplitude du flottement ; pulse : respiration de l'échelle."""
        p = s.M @ np.array(pivot, float) + s.O
        s.groups.append(dict(name=name, pivot=tuple(p), axis=axis, speed=speed, bob=bob, pulse=pulse)); return s._G(s, len(s.groups) - 1)
    # ---- primitives
    def quad(s, P, uv, glow=0, alpha=1, tint=None):
        P = [s.M @ np.array(p, float) + s.O for p in P]
        if np.linalg.det(s.M) < 0: P, uv = [P[1], P[0], P[3], P[2]], [uv[1], uv[0], uv[3], uv[2]]
        n = np.cross(P[1] - P[0], P[2] - P[0]); L = np.linalg.norm(n)
        if L < 1e-9: n = np.cross(P[2] - P[0], P[3] - P[0]); L = np.linalg.norm(n)
        if L < 1e-9: return
        s.q.append((P, uv, n / L, tint or s.tint, glow, alpha, s.grp))
    def face(s, P, mat, glow=0, alpha=1, stretch=False, turn=False, tint=None, u0=None, v0=None):
        """P : bas-gauche, bas-droite, haut-droite, haut-gauche (vu de l'extérieur)."""
        P = [np.array(p, float) for p in P]; x, y, w, hh = AT.cells[mat]; S = AT.size
        if w < N or hh < N or mat.startswith(("plasma", "lamp")): stretch = stretch or w < 16 or hh != N or w != N
        lu = max(np.linalg.norm(P[1] - P[0]), np.linalg.norm(P[2] - P[3])) * 2; lv = max(np.linalg.norm(P[3] - P[0]), np.linalg.norm(P[2] - P[1])) * 2
        def run(L, o, size=N):
            """Morceau continu de matière, décalé de o, sans bord ; découpé seulement si la face est plus longue que la matière."""
            n = max(1, math.ceil(L / (size - 12))); st = L / n; q = 6 + (o % max(1, size - 12 - st + 1e-3)); return [(i / n, (i + 1) / n, q, q + st) for i in range(n)]
        if (u0 is not None or v0 is not None) and not stretch: U = run(lu, u0) if u0 is not None else segs(lu, N); V = run(lv, v0) if v0 is not None else segs(lv, N)
        elif stretch: U, V = [(0, 1, 0, w)], [(0, 1, 0, hh)]
        elif turn: U, V = segs(lu, N), segs(lv, N)
        elif mat.endswith('_p'): U, V = segs_p(lu, N, R), segs_p(lv, N, R)
        else: U, V = segs(lu, N), segs(lv, N)
        pt = lambda a, b: (P[0] * (1 - a) + P[1] * a) * (1 - b) + (P[3] * (1 - a) + P[2] * a) * b
        for a0, a1, u0, u1 in U:
            for b0, b1, v0, v1 in V:
                q = [pt(a0, b0), pt(a1, b0), pt(a1, b1), pt(a0, b1)]
                # v du haut vers le bas : le haut de la face prend le haut de la matière
                uv = [(u0, hh - v0), (u1, hh - v0), (u1, hh - v1), (u0, hh - v1)]
                if turn: uv = [(N - 1e-3 - b, a) for a, b in uv] if not stretch else uv
                s.quad(q, [((x + a) / S, (y + b) / S) for a, b in uv], glow, alpha, tint)
    def box(s, a, b, mat, faces=None, front=None, glow=False, alpha=1, turn=(), tint=None, skip=()):
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]
        for f in faces or CORN:
            if f in skip: continue
            d = front and front.get(f); s.face(CORN[f](a, b), d or mat, 1 if glow else 0, alpha, bool(d), f in turn or turn == "all", tint)
    def c(s, x, y, z, w, hh, d, mat, **kw): s.box((x - w / 2, y - hh / 2, z - d / 2), (x + w / 2, y + hh / 2, z + d / 2), mat, **kw)
    def poly(s, P0, P1, mat, caps=(None, None), glow=0, alpha=1, closed=True, capfront=None, turn=False, v0=None):
        """Prisme entre deux contours (listes de points 3D, sens direct vu du dessus de P1)."""
        n, cum = len(P0), 0
        for i in range(n if closed else n - 1):
            j = (i + 1) % n; s.face((P0[i], P0[j], P1[j], P1[i]), mat, glow, alpha, turn=turn, u0=cum if n >= 10 else None, v0=v0)
            cum += max(np.linalg.norm(np.subtract(P0[j], P0[i])), np.linalg.norm(np.subtract(P1[j], P1[i]))) * 2
        for P, cap, up in ((P1, caps[1], 1), (P0, caps[0], 0)):
            if cap: s.cap(P if up else P[::-1], cap, glow, alpha)
    def cap(s, P, mat, glow=0, alpha=1):
        """Contour plat rempli : décalque centré, ou matière plaquée."""
        P = [np.array(p, float) for p in P]; c = sum(P) / len(P); n = np.zeros(3)
        for i in range(len(P)): n += np.cross(P[i] - c, P[(i + 1) % len(P)] - c)
        n /= np.linalg.norm(n) or 1; up = np.array((0, 1, 0.)) if abs(n[1]) < .7 else np.array((0, 0, -1.)); u = np.cross(up, n); u /= np.linalg.norm(u); v = np.cross(n, u)
        x, y, w, hh = AT.cells[mat]; S = AT.size; r = max(np.linalg.norm(p - c) for p in P); big = mat in ("port", "flange", "dial") or mat.startswith(("fan", "led", "top_")) or r * 2 > 30
        def uv(p): a, b = np.dot(p - c, u), np.dot(p - c, v); q = r if big else 16; return ((x + w * min(.999, max(.001, .5 + a / q / 2))) / S, (y + hh * min(.999, max(.001, .5 - b / q / 2))) / S)
        i, m = 0, len(P)
        while i < m:
            a, b, d = P[i], P[(i + 1) % m], P[(i + 2) % m] if i + 1 < m or m % 2 == 0 else P[(i + 1) % m]
            s.quad((c, a, b, d), [uv(c), uv(a), uv(b), uv(d)], glow, alpha); i += 2
    def ring_pts(s, r, y, n, ph=.5, sx=1, sz=1): return [(math.sin(2 * math.pi * (i + ph) / n) * r * sx, y, math.cos(2 * math.pi * (i + ph) / n) * r * sz) for i in range(n)]
    def lathe(s, prof, mats, n=12, cap=(None, None), glow=0, alpha=1, ph=.5, sx=1, sz=1, turn=False):
        """Solide de révolution autour de y : prof = [(rayon, y)…] de bas en haut."""
        r = [s.ring_pts(max(a, 1e-3) / math.cos(math.pi / n), y, n, ph, sx, sz) for a, y in prof]
        cum = 0
        for i in range(len(r) - 1):
            L = math.hypot(prof[i + 1][0] - prof[i][0], prof[i + 1][1] - prof[i][1]) * 2; curved = isinstance(mats, str) and len(prof) > 3
            s.poly(r[i], r[i + 1], mats if isinstance(mats, str) else mats[i], glow=glow, alpha=alpha, turn=turn, v0=1000 - cum - L if curved else None); cum += L
        if cap[0]: s.cap(r[0][::-1], cap[0], glow, alpha)
        if cap[1]: s.cap(r[-1], cap[1], glow, alpha)
    AX = {"y": {}, "x": dict(rz=-90), "z": dict(rx=90)}
    def cyl(s, x, y, z, r, L, mat, axis="y", n=12, cap=None, r2=None, glow=0, alpha=1, caps=None, turn=False):
        """Cylindre centré en (x, y, z) ; axis donne le sens du bout « haut »."""
        with s.at(x, y, z, **s.AX[axis]): s.lathe([(r, -L / 2), (r if r2 is None else r2, L / 2)], mat, n, caps or (cap or mat, cap or mat), glow, alpha, turn=turn)
    def tube(s, x, y, z, ro, ri, L, mat, axis="y", n=16, inner=None, **kw):
        with s.at(x, y, z, **s.AX[axis]):
            a = [s.ring_pts(r / math.cos(math.pi / n), y, n) for r, y in ((ro, -L / 2), (ro, L / 2), (ri, L / 2), (ri, -L / 2))]
            for i, m2 in ((0, mat), (1, mat), (2, inner or mat), (3, mat)): s.poly(a[i], a[(i + 1) % 4], m2, **kw)
    def dome(s, x, y, z, r, mat, axis="y", n=12, steps=4, squash=1, cap=None, up=True, glow=0, alpha=1):
        with s.at(x, y, z, **s.AX[axis]):
            with s.at(rx=0 if up else 180): s.lathe([(r * math.cos(t), r * squash * math.sin(t)) for t in [math.pi / 2 * i / steps * (.93 if cap else 1) for i in range(steps + 1)]], mat, n, (None, cap), glow, alpha)
    def ball(s, x, y, z, r, mat, n=12, steps=6, glow=0, alpha=1):
        with s.at(x, y, z): s.lathe([(r * math.cos(t), r * math.sin(t)) for t in [math.pi * i / steps - math.pi / 2 for i in range(steps + 1)]], mat, n, glow=glow, alpha=alpha)
    def torus(s, x, y, z, Rr, r, mat, axis="y", n=24, m=8, glow=0, alpha=1, a0=0, a1=360, turn=False):
        with s.at(x, y, z, **s.AX[axis]):
            full = a1 - a0 >= 360; K = n if full else max(2, int(n * (a1 - a0) / 360))
            def ring(i):
                t = math.radians(a0 + (a1 - a0) * i / K); return [((Rr + r * math.cos(2 * math.pi * (j + .5) / m)) * math.sin(t), r * math.sin(2 * math.pi * (j + .5) / m), (Rr + r * math.cos(2 * math.pi * (j + .5) / m)) * math.cos(t)) for j in range(m)]
            rs = [ring(i) for i in range(K + 1)]
            for i in range(K):
                for j in range(m): q = (j + 1) % m; s.face((rs[i][j], rs[i + 1][j], rs[i + 1][q], rs[i][q]), mat, glow, alpha, turn=turn, u0=i * 2 * Rr * 2 * math.pi * (a1 - a0) / 360 / K, v0=j * 4 * math.pi * r / m)
            if not full: s.cap(rs[0], mat); s.cap(rs[-1][::-1], mat)
    def cbox(s, a, b, mat, q=1., top=None, bot=None, axis="y", glow=0, alpha=1, front=None, cap=None):
        """Caisson aux arêtes abattues. q : chanfrein des quatre arêtes le long de l'axe ; top / bot : chanfrein des bouts."""
        a, b = [min(u, v) for u, v in zip(a, b)], [max(u, v) for u, v in zip(a, b)]; c = [(u + v) / 2 for u, v in zip(a, b)]; d = [(v - u) / 2 for u, v in zip(a, b)]
        ext = {"y": (d[0], d[1], d[2]), "x": (d[1], d[0], d[2]), "z": (d[0], d[2], d[1])}[axis]
        with s.at(*c, **s.AX[axis]):
            w, L, e = ext; q = min(q, w * .95, e * .95)
            def ring(ins, y): W, E, Q = w - ins, e - ins, max(.01, q - ins * .4); return [(-W + Q, y, E), (W - Q, y, E), (W, y, E - Q), (W, y, -E + Q), (W - Q, y, -E), (-W + Q, y, -E), (-W, y, -E + Q), (-W, y, E - Q)]
            t, bo = top or 0, bot or 0; rs = ([ring(bo, -L)] if bo else []) + [ring(0, -L + bo), ring(0, L - t)] + ([ring(t, L)] if t else [])
            for i in range(len(rs) - 1): s.poly(rs[i], rs[i + 1], mat, glow=glow, alpha=alpha)
            s.cap2(rs[-1], cap or mat, glow, alpha); s.cap2(rs[0][::-1], cap or mat, glow, alpha)
        for f, dec in (front or {}).items():      # décalque posé un cheveu devant la face
            i = {"south": 2, "north": 2, "east": 0, "west": 0, "up": 1, "down": 1}[f]; sg = 1 if f in ("south", "east", "up") else -1
            A, B = list(a), list(b); m = [q + .3 if j != 1 else (bo if False else .5) for j in range(3)]
            for j in range(3):
                if j == i: A[j] = B[j] = (b[j] + .06 if sg > 0 else a[j] - .06)
                else: A[j] += m[j]; B[j] -= m[j]
            s.face(CORN[f](A, B), dec[0] if isinstance(dec, tuple) else dec, 1 if isinstance(dec, tuple) else 0, stretch=True)
    def cap2(s, P, mat, glow=0, alpha=1):
        """Couvercle d'un caisson chanfreiné (8 points) : trois bandes, matière à l'échelle."""
        s.face((P[0], P[1], P[4], P[5]), mat, glow, alpha); s.face((P[1], P[2], P[3], P[4]), mat, glow, alpha); s.face((P[7], P[0], P[5], P[6]), mat, glow, alpha)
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
        """Tuyau suivant une suite de points ; rad : nombre ou fonction de l'indice."""
        P = [np.array(p, float) for p in pts]; K = len(P); T = [P[min(i + 1, K - 1)] - P[max(i - 1, 0)] for i in range(K)]; T = [t / (np.linalg.norm(t) or 1) for t in T]
        u = np.cross(T[0], (0, 1, 0)); u = np.cross(T[0], (1, 0, 0)) if np.linalg.norm(u) < .1 else u; u /= np.linalg.norm(u); rs = []
        for i in range(K):
            u = u - np.dot(u, T[i]) * T[i]; u /= np.linalg.norm(u) or 1; v = np.cross(T[i], u); r = rad(i) if callable(rad) else rad
            rs.append([P[i] + r * (math.cos(2 * math.pi * (j + .5) / m) * u + math.sin(2 * math.pi * (j + .5) / m) * v) for j in range(m)])
        for i in range(K - 1):
            for j in range(m): q = (j + 1) % m; s.face((rs[i][j], rs[i][q], rs[i + 1][q], rs[i + 1][j]), mat, glow, alpha, u0=j * 5 if m > 4 else None, v0=i * 3 if m > 4 else None)
        if caps: s.cap(rs[0][::-1], mat, glow, alpha); s.cap(rs[-1], mat, glow, alpha)
    def hose(s, pts, r=1.2, mat="rubber", step=.85, m=8, collar="steel"):
        """Durite annelée, avec colliers aux bouts."""
        P = s.path(pts, step); s.sweep(P, lambda i: r if i % 2 else r * .80, mat, m)
        if collar:
            for a, b in ((P[0], P[1]), (P[-1], P[-2])): d = (b - a) / np.linalg.norm(b - a); s.sweep([a - d * .2, a + d * 1.3], r * 1.22, collar, m)
    def cable(s, pts, r=.35, mat="red", step=1.6, m=5): s.sweep(s.path(pts, step), r, mat, m, caps=False)
    def pipe(s, pts, r=1.5, mat="steel", bend=2.2, m=10, flanges=True):
        """Tuyauterie rigide à coudes arrondis et brides boulonnées."""
        P = [np.array(p, float) for p in pts]; out = [P[0]]
        for i in range(1, len(P) - 1):
            a, b, c = P[i - 1], P[i], P[i + 1]; u, v = (a - b) / np.linalg.norm(a - b), (c - b) / np.linalg.norm(c - b); bb = min(bend, np.linalg.norm(a - b) * .5, np.linalg.norm(c - b) * .5); p0, p1 = b + u * bb, b + v * bb
            out += [(1 - t) ** 2 * p0 + 2 * t * (1 - t) * b + t * t * p1 for t in (0, .25, .5, .75, 1)]
        out.append(P[-1]); s.sweep(out, r, mat, m)
        if flanges:
            for a, b in ((P[0], P[1]), (P[-1], P[-2])): d = (b - a) / np.linalg.norm(b - a); s.sweep([a, a + d * .9], r * 1.45, "iron", m)
    def bolts(s, x, y, z, r, n, axis="y", size=.55, mat="steel", ph=0):
        with s.at(x, y, z, **s.AX[axis]):
            for i in range(n): t = 2 * math.pi * (i + ph) / n; s.c(math.sin(t) * r, size * .3, math.cos(t) * r, size, size * .6, size, mat, skip=("down",))
    def led(s, x, y, z, c="cyan", w=.7, hh=.7, d=.25): s.c(x, y, z, w, hh, d, "led_" + c, glow=True)
    def radial(s, n, fn, ph=0):
        for i in range(n):
            with s.at(ry=360 * (i + ph) / n): fn(i)
    def mirror(s, fn):
        fn()
        with s.flip(): fn()
    # ---- cuisson et sorties
    def arrays(s):
        a = np.zeros((len(s.q), 37), np.float32)
        for i, (P, uv, n, t, g, al, gr) in enumerate(s.q):
            a[i, :12] = np.concatenate(P); a[i, 12:20] = np.array(uv, float).ravel(); a[i, 20:23] = n; a[i, 23:35] = np.tile(t, 4); a[i, 35] = g; a[i, 36] = al
        return a
    def bake(s, radius=9, floor=0, strength=.78):
        a = s.arrays(); o = np.zeros(len(a) * 4, np.float32); LIB.ao(a.ctypes.data_as(FP), len(a), ctypes.c_float(radius), ctypes.c_float(floor), o.ctypes.data_as(FP)); o = o.reshape(-1, 4)
        keep = (o.max(1) > .015) | (a[:, 35] > 0) | (a[:, 36] < .99)         # faces entièrement enfouies : retirées
        lit = np.clip((o - .12) / .78, 0, 1) ** .85
        for j, tn in enumerate((1.0, .97, .90)):                              # ombre légèrement bleutée
            f = 1 - strength * (1 - lit) * tn; f[(a[:, 35] > 0) | (a[:, 36] < .99)] = 1
            for m in range(4): a[:, 23 + m * 3 + j] *= f[:, m]
        s.g = np.array([q[6] for q in s.q])[keep]; s.a = a[keep]; return s
    def bounds(s): p = s.a[:, :12].reshape(-1, 3); return p.min(0), p.max(0)
    def rbm(s):
        """Fichier binaire : groupes puis quadrilatères (positions au 1/64, UV sur 16 bits, normale, couleurs)."""
        out = [b"RBM2", struct.pack("<HI", len(s.groups), len(s.a))]
        for g in s.groups: out.append(struct.pack("<3fBfff", *g["pivot"], "xyz".index(g["axis"]), g["speed"], g.get("bob", 0), g.get("pulse", 0)))
        for q, g in zip(s.a, s.g):
            fl = (1 if q[35] > 0 else 0) | (2 if q[36] < .99 else 0)
            out.append(struct.pack("<BBB3b", int(g), fl, int(round(q[36] * 255)), *[int(round(v * 127)) for v in q[20:23]]))
            for m in range(4): out.append(struct.pack("<3h2H3B", *[int(round(v * 64)) for v in q[m * 3:m * 3 + 3]], *[int(min(65535, max(0, round(v * 65535)))) for v in q[12 + m * 2:14 + m * 2]], *[int(min(255, max(0, round(v * 255)))) for v in q[23 + m * 3:26 + m * 3]]))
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
        t2 = t.copy(); t2[..., 3] /= 255; t2 = np.ascontiguousarray(t2); cc = a.copy(); R_, U_, F_, C_ = [np.asarray(v, np.float32) for v in (r, u, f, c)]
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
