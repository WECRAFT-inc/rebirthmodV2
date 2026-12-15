"""Icônes et assets des fenêtres (une par taille de porte) : cadre, vitre bleutée, reflet, rideau à moitié baissé.
python3 window_icons.py"""
import json, os
from PIL import Image, ImageDraw
from icons import DOORS, ROOT

ITEMS = os.path.join(ROOT, "textures", "item")

def icon(w, h):
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    s = 28 / max(w, h)
    W, H = max(6, round(w * s)), max(6, round(h * s))
    x0, y0 = (32 - W) // 2, (32 - H) // 2
    x1, y1 = x0 + W - 1, y0 + H - 1
    round_ = w == h and w <= 3
    if round_:
        d.ellipse([x0, y0, x1, y1], fill=(18, 20, 26, 255))
        d.ellipse([x0 + 1, y0 + 1, x1 - 1, y1 - 1], fill=(150, 158, 170, 255))
        d.ellipse([x0 + 3, y0 + 3, x1 - 3, y1 - 3], fill=(96, 170, 205, 255))
        d.line([x0 + 6, y1 - 8, x1 - 8, y0 + 6], fill=(200, 235, 250, 255), width=1)
        return im
    d.rectangle([x0, y0, x1, y1], fill=(18, 20, 26, 255))
    d.rectangle([x0 + 1, y0 + 1, x1 - 1, y1 - 1], fill=(150, 158, 170, 255))
    gx0, gy0, gx1, gy1 = x0 + 2, y0 + 2, x1 - 2, y1 - 2
    d.rectangle([gx0, gy0, gx1, gy1], fill=(92, 165, 200, 255))
    for k in range(0, gx1 - gx0, 5):  # reflets diagonaux
        d.line([gx0 + k, gy1, min(gx1, gx0 + k + (gy1 - gy0)), max(gy0, gy1 - (gx1 - gx0 - k))], fill=(150, 210, 235, 255))
    # caisson + rideau au tiers
    d.rectangle([gx0, gy0, gx1, gy0 + 1], fill=(70, 74, 82, 255))
    cut = gy0 + 2 + (gy1 - gy0) // 3
    for y in range(gy0 + 2, cut, 2):
        d.line([gx0, y, gx1, y], fill=(120, 126, 136, 255))
        d.line([gx0, y + 1, gx1, y + 1], fill=(88, 92, 100, 255))
    if w >= 3:
        for i in range(1, w):
            x = x0 + round(i * (x1 - x0) / w)
            d.line([x, gy0, x, gy1], fill=(150, 158, 170, 255))
    return im

if __name__ == "__main__":
    for w, h in DOORS:
        n = f"window_{w}x{h}"
        icon(w, h).save(os.path.join(ITEMS, n + ".png"))
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"rebirth:item/{n}"}},
                  open(os.path.join(ROOT, "models", "item", n + ".json"), "w"), indent=2)
    json.dump({"variants": {f"axis={a}": {"model": "rebirth:block/window"} for a in "xyz"}}, open(os.path.join(ROOT, "blockstates", "window.json"), "w"), indent=2)
    json.dump({"textures": {"particle": "rebirth:block/door_glass"}, "elements": []}, open(os.path.join(ROOT, "models", "block", "window.json"), "w"), indent=2)
    print("ok")
