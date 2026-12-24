#!/usr/bin/env python3
"""Uniforme de l'ordinateur de bord : tunique nacrée, cœur lumineux et circuits cyan. Textures à 8 px par pixel d'armure."""
import math, os, random
from PIL import Image, ImageDraw
R = os.path.join(os.path.dirname(__file__), "../../src/main/resources")
HD = os.path.join(R, "assets/rebirth/textures/uniform")
LO = os.path.join(R, "resourcepacks/uniformes_basiques/assets/rebirth/textures/uniform")
S = 8
rnd = random.Random(11)
WHITE, PEARL, GREY, DARK, INK = (232, 239, 245), (205, 217, 228), (150, 168, 184), (38, 48, 62), (20, 27, 37)
CY, CY2, ICE = (64, 220, 255), (24, 140, 190), (214, 250, 255)

def cloth(im, x0, y0, x1, y1, top, bot, twill=True):
    """Tissu : dégradé vertical, sergé fin, ombre aux bords."""
    px = im.load(); w, h = x1 - x0, y1 - y0
    for y in range(h):
        for x in range(w):
            k = y / max(1, h - 1)
            c = [a + (b - a) * k for a, b in zip(top, bot)]
            m = 1.0
            if twill and (x + y) % 4 == 0: m *= 0.972
            if (x * 3 + y * 7) % 11 == 0: m *= 1.012
            e = min(x, w - 1 - x)
            if e < 3: m *= 0.90 + 0.03 * e
            m *= 1 + rnd.uniform(-0.01, 0.01)
            px[x0 + x, y0 + y] = tuple(max(0, min(255, int(v * m))) for v in c) + (255,)

def glow(im, pts, w=1, core=ICE, halo=CY):
    """Ligne lumineuse : halo large, cœur clair."""
    d = ImageDraw.Draw(im)
    d.line(pts, fill=CY2 + (255,), width=w + 4); d.line(pts, fill=halo + (255,), width=w + 2); d.line(pts, fill=core + (255,), width=w)

def layer1():
    im = Image.new("RGBA", (512, 256)); d = ImageDraw.Draw(im)
    # torse : dessus, puis côté droit, face, côté gauche, dos
    cloth(im, 20*S, 16*S, 36*S, 20*S, PEARL, WHITE)
    for a, b in ((16, 20), (20, 28), (28, 32), (32, 40)): cloth(im, a*S, 20*S, b*S, 32*S, WHITE, PEARL)
    fx, fy = 20*S, 20*S
    # empiècement sombre en V et col montant
    d.polygon([(fx+14, fy), (fx+50, fy), (fx+38, fy+34), (fx+26, fy+34)], fill=DARK+(255,))
    d.polygon([(fx+18, fy), (fx+46, fy), (fx+36, fy+30), (fx+28, fy+30)], fill=INK+(255,))
    d.line([(fx+14, fy), (fx+26, fy+34)], fill=GREY+(255,), width=2); d.line([(fx+50, fy), (fx+38, fy+34)], fill=GREY+(255,), width=2)
    # coutures
    for x in (fx+6, fx+57): d.line([(x, fy+6), (x, fy+82)], fill=GREY+(255,)); d.line([(x+1, fy+6), (x+1, fy+82)], fill=(246, 250, 253, 255))
    # cœur : anneaux concentriques
    cx, cy = fx+32, fy+42
    for r, c in ((13, GREY), (12, DARK), (10, CY2), (9, INK), (7, CY2), (6, CY), (4, ICE), (2, (255, 255, 255))): d.ellipse([cx-r, cy-r, cx+r-1, cy+r-1], fill=c+(255,))
    for k in range(8):
        a = math.pi * k / 4 + math.pi / 8; d.point([(cx + 11*math.cos(a), cy + 11*math.sin(a))], fill=ICE+(255,))
    # circuits symétriques partant du cœur
    for s in (-1, 1):
        glow(im, [(cx+s*13, cy), (cx+s*20, cy), (cx+s*24, cy-6), (cx+s*24, fy+10)])
        glow(im, [(cx+s*9, cy+9), (cx+s*15, cy+16), (cx+s*15, fy+80)])
        d.rectangle([cx+s*24-2, fy+7, cx+s*24+1, fy+10], fill=ICE+(255,))
    d.line([(cx, cy+14), (cx, fy+83)], fill=GREY+(255,))
    # flancs et dos
    for sx in (16*S, 28*S):
        d.rectangle([sx+10, fy, sx+21, fy+95], fill=DARK+(255,)); glow(im, [(sx+15, fy+8), (sx+15, fy+80)])
    bx = 32*S
    d.polygon([(bx+12, fy), (bx+52, fy), (bx+44, fy+20), (bx+20, fy+20)], fill=DARK+(255,))
    glow(im, [(bx+32, fy+4), (bx+32, fy+78)], 2)
    for k in range(5):
        y = fy+26+k*11
        d.rectangle([bx+24, y, bx+39, y+6], fill=DARK+(255,), outline=GREY+(255,)); d.rectangle([bx+30, y+2, bx+33, y+4], fill=CY+(255,))
    # ceinture
    d.rectangle([16*S, fy+84, 40*S-1, fy+91], fill=INK+(255,)); d.line([(16*S, fy+84), (40*S-1, fy+84)], fill=GREY+(255,))
    d.rectangle([cx-6, fy+83, cx+5, fy+92], fill=PEARL+(255,), outline=GREY+(255,)); d.rectangle([cx-3, fy+86, cx+2, fy+89], fill=CY+(255,))
    d.line([(16*S, 32*S-1), (40*S-1, 32*S-1)], fill=GREY+(255,))
    # manche : dessus d'épaule, quatre faces
    cloth(im, 44*S, 16*S, 52*S, 20*S, PEARL, WHITE)
    for a in (40, 44, 48, 52): cloth(im, a*S, 20*S, (a+4)*S, 32*S, WHITE, PEARL)
    ax = 40*S
    d.rectangle([ax, fy+64, ax+127, fy+70], fill=DARK+(255,)); glow(im, [(ax, fy+67), (ax+127, fy+67)])
    d.rectangle([ax, fy+84, ax+127, fy+95], fill=INK+(255,)); d.line([(ax, fy+84), (ax+127, fy+84)], fill=GREY+(255,))
    for a in (44, 52): glow(im, [(a*S+16, fy+6), (a*S+16, fy+58)])
    # bottes : tige claire, semelle sombre
    for a in (0, 4, 8, 12): cloth(im, a*S, 26*S-6, (a+4)*S, 32*S, DARK, INK, False)
    d.line([(0, 26*S-6), (16*S-1, 26*S-6)], fill=PEARL+(255,), width=2); glow(im, [(0, 27*S+2), (16*S-1, 27*S+2)])
    d.rectangle([0, 31*S+2, 16*S-1, 32*S-1], fill=(10, 14, 20, 255))
    cloth(im, 8*S, 16*S, 12*S, 20*S, INK, INK, False)
    return im

def layer2():
    im = Image.new("RGBA", (512, 256)); d = ImageDraw.Draw(im)
    cloth(im, 4*S, 16*S, 12*S, 20*S, DARK, DARK)
    for a in (0, 4, 8, 12): cloth(im, a*S, 20*S, (a+4)*S, 32*S, (46, 58, 74), DARK)
    d.rectangle([12, 20*S, 19, 32*S-1], fill=PEARL+(255,)); glow(im, [(15, 20*S+4), (15, 32*S-4)])
    d.line([(6*S, 20*S), (6*S, 32*S-1)], fill=INK+(255,)); d.line([(14*S, 20*S), (14*S, 32*S-1)], fill=INK+(255,))
    for a in (16, 20, 28, 32): cloth(im, a*S, 28*S, (a+(8 if a in (20, 32) else 4))*S, 32*S, DARK, DARK)
    return im

def cool(src):
    """Combinaisons : l'or des officiers devient cyan, les tons chauds deviennent nacrés."""
    im = src.convert("RGBA"); px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if not a: continue
            l = (r*3 + g*6 + b) / 10
            if r > b + 45 and g > b + 25:   # or
                k = l / 200; px[x, y] = (int(64*k), min(255, int(220*k)), min(255, int(255*k)), a)
            elif r >= b: px[x, y] = (int(l*0.94), int(l*0.99), min(255, int(l*1.05)), a)
    return im

def parts():
    im = cool(Image.open(os.path.join(HD, "parts/officier.png"))); d = ImageDraw.Draw(im); px = im.load()
    # pattes d'épaule nacrées à liseré cyan
    for ox in (0, 20*S):
        for y in range(24*S, 30*S):
            for x in range(ox, ox + 20*S):
                r, g, b, a = px[x, y]
                if a and max(r, g, b) < 90: px[x, y] = tuple(int(v * (0.92 + 0.08*((x+y) % 4 != 0))) for v in WHITE) + (a,)
    return im

def patch(ref):
    w, h = ref.size; k = 4; im = Image.new("RGBA", (w*k, h*k)); d = ImageDraw.Draw(im); c = (w*k)/2; m = h*k/2; r = min(w, h)*k/2 - 1
    d.ellipse([c-r, m-r, c+r, m+r], fill=PEARL+(255,)); d.ellipse([c-r*.9, m-r*.9, c+r*.9, m+r*.9], fill=(14, 24, 40, 255))
    for q, wd in ((.74, .07), (.48, .06)): d.ellipse([c-r*q, m-r*q, c+r*q, m+r*q], outline=CY+(255,), width=int(r*wd*2))
    d.ellipse([c-r*.22, m-r*.22, c+r*.22, m+r*.22], fill=ICE+(255,))
    for a in range(4):
        t = math.pi/4 + a*math.pi/2; d.line([(c+r*.5*math.cos(t), m+r*.5*math.sin(t)), (c+r*.86*math.cos(t), m+r*.86*math.sin(t))], fill=CY+(255,), width=int(r*.1))
    return im.resize((w, h), Image.LANCZOS)

if __name__ == "__main__":
    out = {"ia_bord_1": layer1(), "ia_bord_2": layer2(), "parts/ia_bord": parts()}
    for s in ("eva", "hazmat"):
        for n in ("_1", "_2"): out[f"{s}_ia_bord{n}"] = cool(Image.open(f"{HD}/{s}_officier{n}.png"))
        out[f"parts/{s}_ia_bord"] = cool(Image.open(f"{HD}/parts/{s}_officier.png"))
    ref = Image.open(f"{HD}/patch/commandement.png"); out["patch/ia"] = patch(ref)
    for n, im in out.items():
        im.save(f"{HD}/{n}.png")
        src = f"{LO}/{n.replace('ia_bord', 'officier').replace('patch/ia', 'patch/commandement')}.png"
        if os.path.exists(src): q = Image.open(src).size; im.resize(q, Image.BOX if q != im.size else 0).save(f"{LO}/{n}.png")
