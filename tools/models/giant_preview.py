"""Aperçu des modèles géants (format BoxModel) avec jrender."""
import sys, os, json, math
from PIL import Image
from jrender import render
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")

def to_j(gm, maxsplit=6):
    els = []
    for e in gm["elements"]:
        a, b = e["from"], e["to"]
        t = e.get("tile", 0)
        n = [1, 1, 1]
        if t:
            n = [max(1, min(maxsplit, round((b[i] - a[i]) / t))) for i in range(3)]
        for ix in range(n[0]):
            for iy in range(n[1]):
                for iz in range(n[2]):
                    f = [a[0] + (b[0] - a[0]) * ix / n[0], a[1] + (b[1] - a[1]) * iy / n[1], a[2] + (b[2] - a[2]) * iz / n[2]]
                    to = [a[0] + (b[0] - a[0]) * (ix + 1) / n[0], a[1] + (b[1] - a[1]) * (iy + 1) / n[1], a[2] + (b[2] - a[2]) * (iz + 1) / n[2]]
                    faces = {k: {"uv": v, "texture": "#a"} for k, v in e["faces"].items()}
                    el = {"from": f, "to": to, "faces": faces}
                    if "rot" in e: el["rotation"] = {"axis": e["rot"]["axis"], "angle": e["rot"]["angle"], "origin": e["rot"]["origin"]}
                    if e.get("glow"): el["light"] = 1
                    els.append(el)
    return {"textures": {"a": "rebirth:giant"}, "elements": els}

def sheet(names, out, size=420, atlas=None, yaw=215):
    at = Image.open(atlas or os.path.join(ROOT, "textures", "giant", "atlas.png")).convert("RGBA")
    cols = 4; rows = (len(names) + cols - 1) // cols
    img = Image.new("RGB", (size * cols, size * rows), (40, 43, 52))
    for i, n in enumerate(names):
        gm = json.load(open(os.path.join(ROOT, "giant", n + ".json"))) if isinstance(n, str) else n[1]
        j = to_j(gm)
        im = render(j, {"rebirth:giant": at}, yaw, 25, size)
        img.paste(im, ((i % cols) * size, (i // cols) * size))
    img.save(out)

if __name__ == "__main__":
    names = sorted(f[:-5] for f in os.listdir(os.path.join(ROOT, "giant")))
    sheet(names, sys.argv[1])
    print(names)
