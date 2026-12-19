"""Icônes des fenêtres (une par modèle du catalogue WindowKind), rendues de face avec le même tracé que le jeu.
python3 window_icons.py"""
import json, os, math, re
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "rebirth")
SRC = os.path.join(HERE, "..", "..", "src", "main", "java", "fr", "wecraft", "rebirth", "window", "WindowKind.java")

def kinds():
    s = open(SRC).read()
    for m in re.finditer(r'\b[A-Z0-9_]+\("([a-z0-9_]+)", "([^"]+)", Shape\.(\w+), (\d+), (\d+), Deco\.(\w+)\)', s):
        yield m.group(1), m.group(2), m.group(3), int(m.group(4)), int(m.group(5)), m.group(6)

def inside(shape, x, y, a, b):
    ax, ay = abs(x), abs(y)
    def rounded(r):
        if ax > a or ay > b: return False
        cx, cy = a - r, b - r
        return ax <= cx or ay <= cy or (ax - cx) ** 2 + (ay - cy) ** 2 <= r * r
    if shape == "RECT": return ax <= a and ay <= b
    if shape == "ROUNDED": return rounded(min(a, b) * 0.38)
    if shape == "PILL": return rounded(min(a, b))
    if shape == "ROUND": return x * x / (a * a) + y * y / (b * b) <= 1
    if shape == "HEX": return ax <= a * 0.9 and ay <= b - ax * (b * 0.5) / (a * 0.9)
    if shape == "OCTA": return ax <= a and ay <= b and ax / a + ay / b <= 1.55
    if shape == "DIAMOND": return ax / a + ay / b <= 1
    if shape == "ARCH": return x * x + (y - (b - a)) ** 2 <= a * a if y > b - a else (ax <= a and y >= -b)

def icon(shape, w, h, deco):
    W, H = w * 16, h * 16
    m = 3 if (w == 1 and h == 1) else max(3, min(7, round(min(W, H) * 0.1)))
    if shape == "PILL" and min(w, h) == 1: m = 3
    a, b = (W - 2 * m) / 2, (H - 2 * m) / 2
    img = np.zeros((H, W, 4), np.uint8)
    op = np.zeros((H, W), bool)
    for v in range(H):
        for u in range(W):
            op[v, u] = inside(shape, u + .5 - W / 2, (H - 1 - v) + .5 - H / 2, a, b)
    from scipy import ndimage
    d = ndimage.distance_transform_cdt(op, metric="chessboard")
    frame = (190, 196, 204, 255)
    for v in range(H):
        for u in range(W):
            if not op[v, u]:
                edge = u < 2 or v < 2 or u >= W - 2 or v >= H - 2
                img[v, u] = (150, 156, 166, 255) if edge else frame
            elif d[v, u] <= 2: img[v, u] = (120, 126, 136, 255) if d[v, u] == 1 else (96, 102, 112, 255)
            else:
                img[v, u] = (150, 205, 232, 255)
                # reflet diagonal
                if (u - (H - v)) % 9 in (0, 1): img[v, u] = (205, 235, 248, 255)
    # recadrage dans 32x32 en gardant les proportions
    im = Image.fromarray(img)
    s = 30 / max(W, H)
    im = im.resize((max(4, round(W * s)), max(4, round(H * s))), Image.LANCZOS)
    out = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    out.paste(im, ((32 - im.width) // 2, (32 - im.height) // 2))
    # contour sombre
    a_ = np.array(out)
    al = a_[..., 3] > 40
    edge = ndimage.binary_dilation(al) & ~al
    a_[edge] = (24, 28, 34, 255)
    return Image.fromarray(a_)

if __name__ == "__main__":
    lang = {}
    for kid, label, shape, w, h, deco in kinds():
        n = f"window_{kid}"
        icon(shape, w, h, deco).save(os.path.join(ROOT, "textures", "item", n + ".png"))
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"rebirth:item/{n}"}},
                  open(os.path.join(ROOT, "models", "item", n + ".json"), "w"), indent=2)
        lang[f"item.rebirth.{n}"] = f"{label} ({w}×{h})"
    for f in ("fr_fr", "en_us"):
        p = os.path.join(ROOT, "lang", f + ".json")
        dct = json.load(open(p))
        for k in [k for k in dct if re.match(r"item\.rebirth\.window_\d+x\d+", k)]: dct.pop(k)
        dct.update(lang)
        json.dump(dct, open(p, "w"), indent=2, ensure_ascii=False)
    print(len(lang), "icônes")
