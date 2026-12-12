"""Icônes des kits et portes de sas (16×16) — python3 airlock_items.py [--write]"""
import sys, os
from PIL import Image, ImageDraw
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "rebirth", "textures", "item")
Y, K, G1, G2, G3, W, C = (232, 178, 40), (30, 32, 38), (70, 78, 92), (112, 122, 138), (160, 170, 186), (230, 236, 244), (90, 230, 240)

def crate(letter_px):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((1, 3, 14, 14), fill=G2, outline=K)
    d.rectangle((2, 4, 13, 5), fill=G3)
    for x in range(2, 14):  # bande de danger
        d.point((x, 13), fill=Y if (x // 2) % 2 == 0 else K)
    d.rectangle((1, 1, 14, 3), fill=G1, outline=K)
    for (x, y) in letter_px: d.point((x, y), fill=C)
    d.point((12, 2), fill=(90, 255, 120))
    return im

# lettres 3×5 placées en (6..8, 7..11)
L = {"H": ["X.X", "X.X", "XXX", "X.X", "X.X"], "D": ["XX.", "X.X", "X.X", "X.X", "XX."], "V": ["X.X", "X.X", "X.X", "X.X", ".X."]}
def letter(ch, ox=6, oy=7):
    return [(ox + i, oy + j) for j, row in enumerate(L[ch]) for i, c in enumerate(row) if c == "X"]

def gate(kind):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if kind in ("lateral", "ramp"):
        d.rectangle((1, 1, 14, 14), fill=G1, outline=K)
        if kind == "lateral":
            d.rectangle((3, 3, 7, 12), fill=G3, outline=K); d.rectangle((8, 3, 12, 12), fill=G3, outline=K)
            d.line((4, 7, 6, 7), fill=Y); d.line((9, 7, 11, 7), fill=Y)
            d.point((2, 7), fill=W); d.point((13, 7), fill=W)
        else:
            d.polygon([(3, 12), (12, 12), (14, 15), (1, 15)], fill=G3, outline=K)
            d.rectangle((3, 3, 12, 11), fill=(20, 24, 30))
            for x in range(3, 13): d.point((x, 12), fill=Y if (x // 2) % 2 else K)
    else:
        d.rectangle((1, 5, 14, 10), fill=G1, outline=K)
        d.rectangle((3, 6, 7, 9), fill=G3); d.rectangle((8, 6, 12, 9), fill=G3)
        up = kind == "up"
        tip = 1 if up else 14
        base = 4 if up else 11
        d.polygon([(8, tip), (5, base), (10, base)] if up else [(7, tip), (5, base), (10, base)], fill=Y)
        for x in range(2, 14): d.point((x, 10 if up else 5), fill=Y if (x // 2) % 2 else K)
    return im

def build():
    return {"airlock_kit_human": crate(letter("H")), "airlock_kit_drone": crate(letter("D")), "airlock_kit_ship": crate(letter("V")),
            "airlock_gate_lateral": gate("lateral"), "airlock_gate_ramp": gate("ramp"), "airlock_gate_lift_up": gate("up"), "airlock_gate_lift_down": gate("down")}

if __name__ == "__main__":
    T = build()
    if "--write" in sys.argv:
        for k, v in T.items(): v.save(os.path.join(OUT, k + ".png"))
    sheet = Image.new("RGBA", (16 * 8 * len(T), 128), (40, 44, 52, 255))
    for i, v in enumerate(T.values()): sheet.paste(v.resize((128, 128), Image.NEAREST), (i * 128, 0), v.resize((128, 128), Image.NEAREST))
    sheet.save("/tmp/airlock_items.png")
