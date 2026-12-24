"""Points relais (Meridian Locker, Meridian Relay) et drone : modèles en boîtes (GiantRenderer) et leur atlas peint.
Repère : façade vers +z, 16 px par bloc. Usage : python3 tools/models/parcel.py [aperçu.png]"""
import json, math, os, random, sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")
SIZE, U = 512, 32.0            # atlas 512 px, 32 px par unité d'UV
AT = Image.new("RGBA", (SIZE, SIZE), (30, 33, 38, 255))
R = random.Random(7)
FONT = os.path.join(ROOT, "font", "chakra-petch-bold.ttf")
CELLS, cur = {}, [0, 0, 0]

def h(c): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)
def k(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)
def mix(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)

def put(name, img):
    """Range une image dans l'atlas (rangées) et retient ses UV."""
    w, hh = img.size
    if cur[0] + w > SIZE: cur[0] = 0; cur[1] += cur[2]; cur[2] = 0
    assert cur[1] + hh <= SIZE, "atlas plein : " + name
    AT.paste(img, (cur[0], cur[1]))
    CELLS[name] = [cur[0] / U, cur[1] / U, (cur[0] + w) / U, (cur[1] + hh) / U]
    cur[0] += w; cur[2] = max(cur[2], hh)

def paint(w, hh, base, grain=.035, worn=.0, grad=.10, bevel=True):
    """Tôle peinte : dégradé vertical, grain fin, arêtes claires et sombres, usure sur les bords."""
    b = h(base) if isinstance(base, str) else base
    im = Image.new("RGBA", (w, hh)); p = im.load()
    streak = [R.uniform(-.02, .02) for _ in range(w)]
    for y in range(hh):
        for x in range(w):
            f = 1 + grad * (.5 - y / max(1, hh - 1)) + R.uniform(-grain, grain) + streak[x]
            c = k(b, f)
            if bevel:
                if y == 0 or x == 0: c = k(b, 1.28)
                if y == hh - 1 or x == w - 1: c = k(b, .62)
            if worn and min(x, y, w - 1 - x, hh - 1 - y) < 2 and R.random() < worn: c = mix(c, (150, 156, 162), .7)
            p[x, y] = c
    return im

def txt(d, s, xy, size, fill, anchor="mm"):
    d.text(xy, s, font=ImageFont.truetype(FONT, size), fill=fill, anchor=anchor)

# ---------------------------------------------------------------- pictogrammes maison
def arrow(d, x, y, s, c, w):
    """Trajectoire de livraison : point de départ, course tendue, pointe franche vers le haut à droite."""
    pts = [(x + s * t, y - s * .72 * math.sin(t * math.pi * .42)) for t in [i / 24 for i in range(25)]]
    d.line(pts, fill=c, width=w, joint="curve")
    d.ellipse([x - w * 1.1, y - w * 1.1, x + w * 1.1, y + w * 1.1], fill=c)
    ex, ey = pts[-1]; a = math.atan2(pts[-1][1] - pts[-3][1], pts[-1][0] - pts[-3][0]); L = s * .30
    d.polygon([(ex + math.cos(a) * L * .55, ey + math.sin(a) * L * .55)] + [(ex + math.cos(a + g) * L, ey + math.sin(a + g) * L) for g in (2.35, -2.35)], fill=c)

def parcel(d, cx, cy, s, c, w):
    a = [(cx, cy - s), (cx + s * .9, cy - s * .5), (cx + s * .9, cy + s * .5), (cx, cy + s), (cx - s * .9, cy + s * .5), (cx - s * .9, cy - s * .5)]
    d.line(a + [a[0], a[1]], fill=c, width=w, joint="curve")
    d.line([a[5], (cx, cy), a[1]], fill=c, width=w, joint="curve"); d.line([(cx, cy), a[3]], fill=c, width=w)
    d.line([(cx - s * .45, cy - s * .75), (cx + s * .45, cy - s * .25), (cx + s * .45, cy + s * .2)], fill=c, width=max(1, w - 1), joint="curve")

def winged(d, cx, cy, s, c, w):
    """Colis porté par deux rotors : signe de Meridian Relay."""
    parcel(d, cx, cy + s * .25, s * .62, c, w)
    for q in (-1, 1):
        d.line([(cx + q * s * .5, cy - s * .15), (cx + q * s * .95, cy - s * .55)], fill=c, width=w)
        d.line([(cx + q * s * .5, cy - s * .72), (cx + q * s * 1.4, cy - s * .72)], fill=c, width=w)
        d.line([(cx + q * s * .95, cy - s * .55), (cx + q * s * .95, cy - s * .72)], fill=c, width=w)

# ---------------------------------------------------------------- matières (tuiles de 32 px = 1 bloc)
OR, RA, WH, CH, ST = "#f2851d", "#c81e5b", "#eceff1", "#2b3138", "#8b949c"
put("orange", paint(32, 32, OR)); put("rasp", paint(32, 32, RA)); put("white", paint(32, 32, WH, .02)); put("char", paint(32, 32, CH, .05)); put("steel", paint(32, 32, ST, .05))
put("black", paint(32, 32, "#15181c", .06)); put("rubber", paint(32, 32, "#1d2024", .08, bevel=False))
im = paint(32, 32, "#3b424a", .04, bevel=False); d = ImageDraw.Draw(im)
for y in range(2, 32, 5): d.line([(0, y), (31, y)], fill=h("#20252a")); d.line([(0, y + 1), (31, y + 1)], fill=h("#59626b"))
put("ribs", im)
im = paint(32, 32, "#c39a63", .05); d = ImageDraw.Draw(im); d.rectangle([13, 0, 18, 31], fill=h("#dcc08d")); d.line([(13, 0), (13, 31)], fill=h("#a98248")); d.rectangle([3, 20, 11, 28], fill=h("#f1f1ea"))
for y in (22, 24, 26): d.line([(4, y), (9 - (y % 4), y)], fill=h("#5b5b55"))
put("carton", im)
im = paint(32, 32, "#a87f4c", .05); d = ImageDraw.Draw(im); d.rectangle([0, 13, 31, 17], fill=h("#d08a35")); d.polygon([(22, 5), (25, 9), (19, 9)], fill=h("#5d4324")); d.line([(22, 9), (22, 11)], fill=h("#5d4324"))
put("carton2", im)
im = Image.new("RGBA", (32, 32), h("#fff1c4")); d = ImageDraw.Draw(im)
for y in range(32): d.line([(0, y), (31, y)], fill=k(h("#fff1c4"), 1 - .16 * abs(y - 15.5) / 15.5))
put("lamp", im)
for n, c in (("cyan", "#7af2ff"), ("green", "#5cf59a"), ("red", "#ff5a4d"), ("amber", "#ffc04a")): put("led_" + n, Image.new("RGBA", (8, 8), h(c)))

# ---------------------------------------------------------------- façades
def door(color, num, wpx, hpx, tag=None):
    im = paint(wpx, hpx, color, .025, .10); d = ImageDraw.Draw(im); b = h(color)
    d.rectangle([3, 3, wpx - 4, hpx - 4], outline=k(b, .86)); d.line([(4, hpx - 3), (wpx - 3, hpx - 3)], fill=k(b, 1.14))
    cy = hpx // 2
    d.rectangle([wpx - 11, cy - 4, wpx - 6, cy + 4], fill=h("#1c2025")); d.line([(wpx - 11, cy + 5), (wpx - 6, cy + 5)], fill=k(b, 1.3)); d.rectangle([wpx - 10, cy - 1, wpx - 7, cy], fill=h("#aab2b8"))
    txt(d, str(num), (6, 7), 9, h("#ffffff") if color != WH else h("#39424a"), "lm")
    if tag == "vent":
        for x in range(8, wpx - 14, 4): d.line([(x, hpx - 9), (x, hpx - 6)], fill=k(b, .6))
    if tag == "logo": arrow(d, 7, cy + 11, 12, h("#ffffff"), 2)
    if tag == "sign": winged(d, 11, cy + 4, 6, h(RA), 1)
    return im

SX = 8                                 # 8 px d'atlas par unité pour les enseignes (texte net)
def sign_locker():
    im = Image.new("RGBA", (46 * SX, 8 * SX), h("#1d232a")); d = ImageDraw.Draw(im)
    for y in range(im.height): d.line([(0, y), (im.width, y)], fill=mix(h("#262e37"), h("#171c22"), y / im.height))
    d.rectangle([0, im.height - 5, im.width, im.height], fill=h(OR))
    txt(d, "MERIDIAN", (14, 27), 32, h("#ffffff"), "lm"); w = ImageFont.truetype(FONT, 32).getlength("MERIDIAN ")
    txt(d, "LOCKER", (14 + w, 27), 32, h(OR), "lm")
    arrow(d, 318, 44, 30, h(OR), 5)
    return im
def sign_relay():
    im = Image.new("RGBA", (46 * SX, 8 * SX), h(RA)); d = ImageDraw.Draw(im)
    for y in range(im.height): d.line([(0, y), (im.width, y)], fill=mix(h("#dc2f6c"), h("#a5154a"), y / im.height))
    d.rectangle([0, 0, 66, im.height], fill=h("#ffffff")); winged(d, 33, 33, 19, h(RA), 4)
    txt(d, "MERIDIAN", (82, 21), 27, h("#ffffff"), "lm"); txt(d, "RELAY", (82 + ImageFont.truetype(FONT, 27).getlength("MERIDIAN "), 21), 27, h("#ffd3e1"), "lm")
    txt(d, "POINT RELAIS COLIS", (82, 46), 17, h("#ffffff"), "lm")
    return im
put("sign_locker", sign_locker())
put("sign_relay", sign_relay())
def strip(s, bg, fg, w=368, hh=24, size=17):
    im = Image.new("RGBA", (w, hh), h(bg)); d = ImageDraw.Draw(im); txt(d, s, (w // 2, hh // 2), size, h(fg)); return im
put("strip_locker", strip("RETRAIT DE COLIS  ·  COMMANDES DU STORE", "#f2851d", "#1b1f24", size=15))

def screen(accent, title, bw=80, bh=96):
    im = Image.new("RGBA", (bw, bh), h("#0a1218")); d = ImageDraw.Draw(im)
    d.rectangle([0, 0, bw, 15], fill=h(accent)); txt(d, title, (bw // 2, 8), 11, h("#ffffff"))
    parcel(d, bw // 2, 42, 17, h("#eaf4f7"), 3)
    d.polygon([(bw // 2 - 6, 64), (bw // 2 + 6, 64), (bw // 2, 71)], fill=h(accent))
    txt(d, "APPROCHEZ", (bw // 2, 79), 9, h("#9fd9e4")); txt(d, "VOTRE PUCE", (bw // 2, 89), 9, h("#9fd9e4"))
    return im
put("scr_locker", screen(OR, "MES COLIS")); put("scr_relay", screen(RA, "MES COLIS"))
im = Image.new("RGBA", (48, 24), h("#12171c")); d = ImageDraw.Draw(im); d.rectangle([2, 2, 45, 21], outline=h("#3f4a54"))
for r in (4, 7, 10): d.arc([14 - r, 12 - r, 14 + r, 12 + r], -45, 45, fill=h("#7af2ff"), width=2)
d.rectangle([28, 7, 39, 17], outline=h("#7af2ff")); d.rectangle([31, 10, 36, 14], fill=h("#7af2ff")); put("reader", im)
im = paint(64, 48, "#20262c", .04); d = ImageDraw.Draw(im); d.rectangle([4, 14, 59, 41], fill=h("#0c0f12"), outline=h("#59636c")); txt(d, "DÉPÔT", (32, 8), 10, h("#ffffff"))
for x in range(6, 58, 6): d.line([(x, 38), (x + 3, 41)], fill=h("#f2c230"), width=2)
put("hatch", im)
# numéros et portes
DO = {}
def doors(kind, col, num, w, hh, tag):
    n = f"{kind}{num}"; put(n, door(col, num, w, hh, tag)); DO[n] = 1; return n
im = paint(96, 96, "#30373f", .04, bevel=False); d = ImageDraw.Draw(im)
d.ellipse([8, 8, 87, 87], outline=h("#f4f6f7"), width=4); d.ellipse([20, 20, 75, 75], outline=h("#ffc04a"), width=2); parcel(d, 48, 48, 18, h("#f4f6f7"), 4)
for a in range(0, 360, 45): d.line([(48 + 34 * math.cos(math.radians(a)), 48 + 34 * math.sin(math.radians(a))), (48 + 40 * math.cos(math.radians(a)), 48 + 40 * math.sin(math.radians(a)))], fill=h("#ffc04a"), width=3)
put("pad", im)
im = paint(64, 128, OR, .02, bevel=False); d = ImageDraw.Draw(im); arrow(d, 10, 78, 38, h("#ffffff"), 6); d.rectangle([0, 104, 64, 107], fill=h("#1d232a")); d.rectangle([0, 111, 64, 113], fill=h("#1d232a")); put("side_locker", im)
im = paint(64, 128, RA, .02, bevel=False); d = ImageDraw.Draw(im); winged(d, 32, 56, 19, h("#ffffff"), 4); d.rectangle([0, 104, 64, 113], fill=h("#ffffff")); put("side_relay", im)

im = Image.new("RGBA", (40, 22), h("#160606")); d = ImageDraw.Draw(im); txt(d, "SOS", (20, 11), 17, h("#ff5a4d")); put("sos", im)
# ================================================================ géométrie
class M:
    def __init__(s, name): s.name, s.el, s.groups = name, [], {}
    def box(s, a, b, c, faces=None, tile=16, glow=False, group=None, rot=None, front=None, color=None):
        """c : matière de toutes les faces (pavée) ; front : {face: image} posée une fois, étirée à la face."""
        names = faces or ["north", "south", "east", "west", "up", "down"]
        base = [n for n in names if not front or n not in front]
        def add(ns, cell, t):
            e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {n: [round(q, 4) for q in CELLS[cell]] for n in ns}}
            if t: e["tile"] = t
            if glow: e["glow"] = True
            if group: e["group"] = group
            if rot: e["rot"] = rot
            if color: e["color"] = color
            s.el.append(e)
        if base: add(base, c, 0 if c.startswith("led") else tile)
        for n, cell in (front or {}).items(): add([n], cell, 0)
    def c(s, x, y, z, w, hh, d, c, **kw): s.box([x - w / 2, y - hh / 2, z - d / 2], [x + w / 2, y + hh / 2, z + d / 2], c, **kw)
    def bev(s, a, b, c, q=1.0, **kw):
        """Boîte aux arêtes verticales abattues."""
        s.box([a[0] + q, a[1], a[2]], [b[0] - q, b[1], b[2]], c, **kw); s.box([a[0], a[1], a[2] + q], [b[0], b[1], b[2] - q], c, **kw)
    def cyl(s, x, y, z, r, L, c, axis="y", n=8, **kw):
        w = 2 * r * math.tan(math.pi / n)
        for i in range(n // 2):
            half = {"y": (w / 2, L / 2, r), "x": (L / 2, w / 2, r), "z": (w / 2, r, L / 2)}[axis]
            s.box([x - half[0], y - half[1], z - half[2]], [x + half[0], y + half[1], z + half[2]], c, rot={"axis": axis, "angle": i * 360 / n, "origin": [x, y, z]}, **kw)
    def save(s):
        o = {"texture": "rebirth:textures/giant/parcel.png", "elements": s.el, "groups": s.groups}
        json.dump(o, open(os.path.join(ROOT, "giant", s.name + ".json"), "w"), separators=(",", ":")); return o

def roof_pad(m, y, accent, x=0):
    """Aire de pose du drone sur le toit : plateau, bague, balises, mât."""
    m.bev([x - 9, y, -8], [x + 9, y + 1, 8], "char", 2)
    m.box([x - 7, y + 1, -7], [x + 7, y + 1.3, 7], "black", front={"up": "pad"})
    for a in (-1, 1):
        for b in (-1, 1): m.c(x + a * 7.6, y + 1.4, b * 6.6, 1.2, .8, 1.2, "steel"); m.c(x + a * 7.6, y + 1.95, b * 6.6, .8, .4, .8, "led_amber", glow=True)

def locker():
    m = M("meridian_locker")
    m.box([-23.5, 0, -7.5], [23.5, 2, 6], "rubber"); m.box([-24, 2, -8], [24, 3, 6.5], "char")
    m.box([-23.4, 3, -8], [23.4, 37, 4.6], "char", faces=["north", "up"])
    for q, f in ((-1, "west"), (1, "east")):              # flancs habillés
        x = 23.4 * q
        m.box([min(x, x + .6 * q), 3, -7.6], [max(x, x + .6 * q), 37, 5.2], "orange", front={f: "side_locker"})
        for z in (-7.8, 5.2): m.box([min(x, x + 1 * q) - (.2 if q < 0 else 0), 2.5, z - .2], [max(x, x + 1 * q) + (.2 if q > 0 else 0), 37.5, z + 1.2], "char")
    m.box([-23.4, 3, 4.6], [23.4, 37, 4.8], "black", faces=["south"])
    # cases : quatre colonnes autour de la borne, hauteurs mélangées
    cols = [(-22.6, 8.4), (-13.8, 8.4), (5.4, 8.4), (14.2, 8.4)]
    layout = [[12, 8, 5, 8], [5, 5, 8, 15], [8, 5, 12, 8], [15, 8, 5, 5]]
    num = 1
    for ci, (x, w) in enumerate(cols):
        y = 36.6
        for hh in layout[ci]:
            hh2 = hh * 33.4 / 33.0
            y -= hh2
            tag = "logo" if hh >= 12 else "vent" if hh == 8 else None
            n = doors("L", OR if (num % 5) else WH, num, int(w * 4), int((hh2 - .5) * 4), tag if num % 5 else None)
            m.box([x, y, 4.8], [x + w, y + hh2 - .5, 6.2], "orange" if num % 5 else "white", front={"south": n})
            m.box([x + w - 2.3, y + hh2 - 1.6, 6.2], [x + w - .8, y + hh2 - 1.1, 6.4], "led_green" if num % 3 else "led_red", glow=True)   # libre / occupée
            m.box([x + w - .35, y + .8, 5.0], [x + w + .1, y + 2.0, 6.5], "steel")                                                            # charnière
            num += 1
    for x in (-23.4, -14.2, 13.8 - 8.8, 13.8, 22.9): m.box([x - .1, 3, 4.8], [x + .4, 37, 6.0], "char")
    # borne centrale en avancée
    m.bev([-5, 3, 4.6], [5, 37, 7.2], "char", .8)
    m.box([-4.4, 19.6, 7.2], [4.4, 30.8, 7.7], "black"); m.box([-3.9, 20.2, 7.7], [3.9, 30.2, 7.85], "black", faces=["south"], glow=True, front={"south": "scr_locker"})
    m.box([-4.9, 30.9, 7.2], [4.9, 31.6, 8.4], "orange"); m.box([-4.2, 30.6, 7.5], [4.2, 30.9, 8.2], "lamp", glow=True)
    m.box([-3.4, 15.2, 7.2], [3.4, 18.6, 7.9], "black", front={"south": "reader"}, glow=True); m.box([-3.8, 14.6, 7.2], [3.8, 15.2, 8.3], "orange")
    m.box([-4, 5.2, 7.2], [4, 12.6, 7.7], "black", front={"south": "hatch"}); m.box([-2.6, 7.0, 7.7], [2.6, 7.6, 8.3], "steel")
    m.box([-4.6, 33, 7.2], [4.6, 36, 7.5], "ribs")
    m.box([-23.4, 3.2, 6.2], [-5, 3.7, 6.5], "led_amber", glow=True); m.box([5, 3.2, 6.2], [23.4, 3.7, 6.5], "led_amber", glow=True)
    # bandeau, enseigne, casquette éclairante
    m.box([-24, 37, -8], [24, 39.6, 6.6], "char", front={"south": "strip_locker"})
    m.bev([-24, 39.6, -7], [24, 47.8, 6], "char", .6)
    m.box([-23, 39.8, 6], [23, 47.6, 7.4], "black", front={"south": "sign_locker"}, glow=True)
    m.box([-24, 47.6, -8], [24, 48.4, 8.6], "orange"); m.box([-23, 47.3, 7.4], [23, 47.6, 8.3], "lamp", glow=True)
    m.box([-23.6, 39.4, 6.6], [23.6, 39.8, 7.9], "steel")
    for q in (-1, 1):
        m.box([q * 17 - 3, 48.4, -5], [q * 17 + 3, 49.6, 1], "ribs"); m.c(q * 21.5, 50.5, -5, .6, 4.2, .6, "steel"); m.c(q * 21.5, 52.8, -5, 1, .8, 1, "led_red", glow=True)
    roof_pad(m, 48.4, OR)
    return m.save()

def relay():
    m = M("meridian_relay")
    m.box([-23.5, 0, -7.5], [23.5, 2, 5.5], "rubber"); m.bev([-24, 2, -8], [24, 3.4, 6.4], "steel", .6)
    m.box([-23.4, 3.4, -8], [23.4, 38, -7], "white")
    for q, f in ((-1, "west"), (1, "east")):
        m.box([23 * q - .7, 3.4, -7.6], [23 * q + .7, 38, 5.8], "rasp", front={f: "side_relay"}); m.cyl(q * 23, 20.7, 5.8, 1, 34.6, "white")
    # à gauche : grande étagère ouverte pleine de colis ; à droite : casiers ; au milieu : borne
    m.box([-22.3, 3.4, -7], [-4.6, 38, -6.4], "char", faces=["south"])
    for y in (3.4, 12.0, 20.4, 28.8, 37.2):
        m.box([-22.3, y, -7], [-4.6, y + .8, 5.2], "white"); m.box([-22.3, y + .1, 5.2], [-4.6, y + .7, 5.6], "rasp")
        if y < 37: m.box([-22, y + 8.1 if y > 3.5 else y + 7.8, 3.6], [-5, y + 8.35 if y > 3.5 else y + 8.05, 4.4], "lamp", glow=True)
    rr = random.Random(11)
    for y in (4.2, 12.8, 21.2, 29.6):
        x = -21.8
        while x < -7.4:
            w = rr.uniform(3.2, 6.2); hh = rr.uniform(2.6, 6.6); dd = rr.uniform(5, 8.4); w = min(w, -5.2 - x)
            if w > 2: m.box([x, y, 4.2 - dd], [x + w, y + hh, 4.2 + rr.uniform(-.8, .5)], rr.choice(["carton", "carton2"]), tile=max(4, w), rot={"axis": "y", "angle": rr.uniform(-5, 5), "origin": [x + w / 2, y, 0]})
            if hh < 3.6 and w > 3: m.box([x + .4, y + hh, 0], [x + w - .5, y + hh + 2.4, 3.8], "carton2", tile=4)
            x += w + rr.uniform(.3, .9)
    m.box([-4.6, 3.4, -7], [23, 38, 4.4], "white", faces=["south", "west"])
    for x in (-4.6, 5.0): m.bev([x - .5, 3.4, 4.2], [x + .7, 38, 6], "rasp", .3)
    # casiers blancs à droite
    num = 1
    for x, rows in ((6.3, [8, 6, 6, 14]), (14.5, [6, 14, 8, 6])):
        y = 37.6
        for hh in rows:
            y -= hh
            n = doors("R", WH, num, 31, int((hh - .5) * 4), "sign" if hh >= 14 else None)
            m.box([x, y, 4.4], [x + 7.8, y + hh - .5, 5.6], "white", front={"south": n})
            m.box([x + 5.6, y + hh - 1.6, 5.6], [x + 7.1, y + hh - 1.2, 5.8], "led_green" if num % 4 else "led_red", glow=True)
            num += 1
    # borne
    m.bev([-3.8, 3.4, 4.2], [4.2, 38, 6.6], "white", .8)
    m.box([-3.5, 21, 6.6], [3.9, 31.2, 7.1], "black"); m.box([-3.1, 21.4, 7.1], [3.5, 30.8, 7.25], "black", faces=["south"], glow=True, front={"south": "scr_relay"})
    m.box([-2.9, 16.4, 6.6], [3.3, 19.6, 7.3], "black", front={"south": "reader"}, glow=True); m.box([-3.3, 15.8, 6.6], [3.7, 16.4, 7.8], "rasp")
    m.box([-3.2, 5.6, 6.6], [3.6, 12.8, 7.1], "black", front={"south": "hatch"}); m.box([-2, 7.3, 7.1], [2.4, 7.9, 7.7], "steel")
    # comptoir avancé devant l'étagère
    m.bev([-22.6, 11.6, 5.2], [-4.8, 12.9, 8], "rasp", .6); m.box([-22, 12.9, 5.4], [-5.4, 13.2, 7.8], "white")
    m.box([-20, 13.2, 5.8], [-15.6, 15.6, 7.6], "carton", tile=5); m.box([-9.5, 13.2, 6], [-7, 13.9, 7.4], "steel")
    # enseigne et auvent
    m.box([-24, 38, -8], [24, 39.4, 7], "white"); m.bev([-23.6, 39.4, -7], [23.6, 47.8, 6], "rasp", .6)
    m.box([-23, 39.6, 6], [23, 47.6, 7.6], "white", front={"south": "sign_relay"}, glow=True)
    m.bev([-24, 47.8, -8], [24, 49, 8.4], "white", 1); m.box([-23, 37.7, 5.8], [23, 38, 6.8], "lamp", glow=True)
    for i in range(12): m.box([-23.6 + i * 3.95, 37.1 - .0, 6.9], [-23.6 + i * 3.95 + 3.7, 39.2, 7.3], "rasp" if i % 2 else "white")   # lambrequin
    roof_pad(m, 49, RA); m.c(-20, 51.5, -5, .7, 5, .7, "steel"); m.c(-20, 54.2, -5, 1.1, .9, 1.1, "led_red", glow=True)
    m.box([13, 49, -5], [21, 50.4, 3], "ribs")
    return m.save()

def drone():
    """Drone de livraison : avant = +z ; origine au centre, patins à y 0. Emprise de 26 px environ."""
    m = M("drone"); G = "r%d"
    # fuselage étagé
    m.bev([-4.4, 5, -6], [4.4, 7.6, 6], "white", 1.2); m.bev([-3.6, 7.6, -4.8], [3.6, 8.8, 4.6], "white", 1.1); m.bev([-3.9, 4.2, -5], [3.9, 5, 5], "char", 1)
    m.box([-2.4, 8.8, -3.6], [2.4, 9.4, 1.6], "char"); m.box([-1.8, 9.4, -3], [1.8, 9.7, 1], "ribs")
    m.box([-4.7, 5.8, -3.4], [-4.4, 6.7, 3.4], "orange"); m.box([4.4, 5.8, -3.4], [4.7, 6.7, 3.4], "orange")
    m.box([-1.2, 8.8, 2], [1.2, 9.1, 4], "orange"); m.box([-3.4, 8.8, -4.4], [-2.8, 9.05, 3.8], "led_cyan", glow=True); m.box([2.8, 8.8, -4.4], [3.4, 9.05, 3.8], "led_cyan", glow=True)
    m.box([-3.2, 5.6, -6.6], [3.2, 7.2, -6], "ribs"); m.box([-3, 5.9, -6.8], [-1.6, 6.5, -6.6], "led_red", glow=True); m.box([1.6, 5.9, -6.8], [3, 6.5, -6.6], "led_red", glow=True)
    # nacelle caméra à l'avant
    m.box([-1.6, 5.2, 6], [1.6, 7.2, 6.8], "char"); m.cyl(0, 4.3, 7.2, 1.7, 2.6, "black", "x"); m.box([-1, 3.4, 8.4], [1, 5.2, 9.2], "char"); m.box([-.7, 3.7, 9.2], [.7, 4.9, 9.35], "led_cyan", glow=True)
    m.box([-2.1, 3.6, 6.7], [-1.4, 6, 7.7], "steel"); m.box([1.4, 3.6, 6.7], [2.1, 6, 7.7], "steel")
    m.box([-3.6, 6, 6], [-2.2, 6.9, 6.35], "lamp", glow=True); m.box([2.2, 6, 6], [3.6, 6.9, 6.35], "lamp", glow=True)
    # bras, moteurs, rotors carénés
    i = 0
    for sx in (-1, 1):
        for sz in (-1, 1):
            ax, az = sx * 9.6, sz * 8.4; ang = math.degrees(math.atan2(sx * 6, sz * 5))
            cx, cz = sx * 6.4, sz * 5.6
            m.c(cx, 6.6, cz, 1.7, 1.3, 9, "char", rot={"axis": "y", "angle": ang, "origin": [cx, 6.6, cz]}); m.c(cx, 7.35, cz, .8, .3, 7.4, "orange", rot={"axis": "y", "angle": ang, "origin": [cx, 7.35, cz]})
            m.cyl(ax, 7.4, az, 1.5, 3, "char"); m.cyl(ax, 9.1, az, 1.05, .5, "steel"); m.cyl(ax, 5.6, az, 1, .8, "orange")
            m.c(ax, 5.05, az, .9, .3, .9, "led_green" if sz > 0 else "led_red", glow=True)
            for a in range(10):                                              # carénage
                t = {"axis": "y", "angle": a * 36, "origin": [ax, 9, az]}
                m.box([ax - 1.75, 8.4, az + 4.75], [ax + 1.75, 9.7, az + 5.3], "white" if a % 5 else "orange", rot=t)
            for a in (0, 90): m.c(ax, 8.55, az, 9.8, .3, .5, "char", rot={"axis": "y", "angle": a + 45, "origin": [ax, 8.55, az]})
            g = G % i; m.groups[g] = {"pivot": [ax, 9.4, az], "axis": "y", "speed": 1 if (sx * sz) > 0 else -1}
            for a in (0, 120, 240):
                t = {"axis": "y", "angle": a, "origin": [ax, 9.4, az]}
                m.box([ax - .55, 9.35, az + .6], [ax + .55, 9.55, az + 4.4], "black", rot=t, group=g); m.box([ax - .5, 9.36, az + 3.5], [ax + .5, 9.56, az + 4.4], "orange", rot=t, group=g)
            m.cyl(ax, 9.6, az, .7, .7, "steel", group=g); i += 1
    # patins et pince à colis
    for q in (-1, 1):
        for z in (-3.6, 3.6): m.box([q * 3.7 - .35, 1, z - .4], [q * 3.7 + .35, 4.4, z + .4], "steel", rot={"axis": "z", "angle": q * 12, "origin": [q * 3.7, 4.4, z]})
        m.box([q * 4.45 - .5, .3, -5.6], [q * 4.45 + .5, 1.1, 5.6], "rubber"); m.box([q * 2.5 - .3, 2.6, -1.6], [q * 2.5 + .3, 4.2, 1.6], "orange")
    m.box([-2.8, 3.6, -2.2], [2.8, 4.2, 2.2], "ribs")
    m.c(-2.2, 11.2, -4, .3, 3.6, .3, "black"); m.c(-2.2, 13.1, -4, .6, .5, .6, "led_red", glow=True)
    return m.save()

def beacon():
    """Balise de détresse : trépied, mallette d'alimentation, mât télescopique, feu à éclats et antenne."""
    m = M("distress_beacon")
    for a in (30, 150, 270):
        t = {"axis": "y", "angle": a, "origin": [0, 0, 0]}
        m.box([-.7, 0, 5.4], [.7, .7, 7.6], "rubber", rot=t)
        for i, (z0, z1, y0, y1) in enumerate(((5.6, 7, .6, 3), (4.4, 5.9, 2.8, 5.4), (3.2, 4.7, 5.2, 7.8), (2, 3.5, 7.6, 10))): m.box([-.55, y0, z0], [.55, y1, z1], "steel" if i % 2 else "char", rot=t)
        m.box([-.3, 4.2, .8], [.3, 4.7, 4.8], "steel", rot=t)
    m.bev([-3.6, 8.4, -3.6], [3.6, 15.6, 3.6], "orange", 1); m.box([-3.9, 9.4, -3.9], [3.9, 10.2, 3.9], "char"); m.box([-3.9, 13.6, -3.9], [3.9, 14.4, 3.9], "char")
    for f, a, b in (("south", [-2.5, 10.5, 3.6], [2.5, 13.3, 4]), ("north", [-2.5, 10.5, -4], [2.5, 13.3, -3.6])): m.box(a, b, "black", front={f: "sos"}, glow=True)
    m.box([3.6, 10.8, -1.8], [4.1, 13, 1.8], "ribs"); m.box([-4.1, 10.8, -1.8], [-3.6, 13, 1.8], "ribs")
    m.bev([-2.6, 15.6, -2.6], [2.6, 17, 2.6], "char", .7)
    m.cyl(0, 20, 0, 1.1, 6, "steel"); m.cyl(0, 25, 0, .75, 4.4, "char"); m.cyl(0, 22.6, 0, 1.5, .8, "orange")
    m.cyl(0, 27.4, 0, 2.3, .9, "char"); m.cyl(0, 29.2, 0, 1.7, 2.8, "led_red", glow=True); m.cyl(0, 30.9, 0, 2.1, .7, "char")
    for a in (0, 90, 180, 270): m.box([-.2, 27.8, 1.8], [.2, 30.6, 2.2], "steel", rot={"axis": "y", "angle": a, "origin": [0, 0, 0]})
    m.box([1.8, 16.8, 1.4], [2.1, 26, 1.7], "black"); m.box([1.7, 25.8, 1.3], [2.2, 26.4, 1.8], "led_amber", glow=True)
    m.c(-3.4, 18.4, 0, .3, 5.4, .3, "steel", rot={"axis": "z", "angle": 20, "origin": [-2.4, 16, 0]}); m.c(-4.6, 21.4, 0, .5, 3.4, 3.4, "white", rot={"axis": "z", "angle": 20, "origin": [-4.6, 21.4, 0]})
    return m.save()

if __name__ == "__main__":
    L, Y, D, S = locker(), relay(), drone(), beacon()
    AT.save(os.path.join(ROOT, "textures", "giant", "parcel.png"))
    print({n: len(m["elements"]) for n, m in (("locker", L), ("relay", Y), ("drone", D))}, "atlas", cur)
    if len(sys.argv) > 1:
        sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
        from giant_preview import to_j
        from jrender import render
        im = Image.new("RGB", (1500, 1560), (40, 43, 52))
        for i, (m, y, p, s) in enumerate(((L, 0, 4, 750), (Y, 0, 4, 750), (L, 35, 18, 750), (Y, -35, 18, 750))):
            im.paste(render(to_j(m, 16), {"rebirth:giant": AT}, y + 180, p, s), ((i % 2) * 750, i // 2 * 780))
        im.save(sys.argv[1])
        im = Image.new("RGB", (1500, 750), (40, 43, 52))
        for i, (y, p, o) in enumerate(((35, 25, D), (205, 14, S))): im.paste(render(to_j(o), {"rebirth:giant": AT}, y, p, 750), (i * 750, 0))
        im.save(sys.argv[1].replace(".png", "_drone.png"))
