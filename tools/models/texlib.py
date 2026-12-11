"""Petites textures de bloc peintes avec mcmodel (une face 16×16 extraite d'un cube)."""
import sys, os
import numpy as np
from PIL import Image
SKILL = "/root/.claude/skills/synced/7a325ac5-f4a7-4fc9-b400-990d6dbaa051_5f1e9307-5b06-4983-be06-3f7cf67d4dab/modelisation-3d-minecraft/scripts"
sys.path.insert(0, SKILL)
from mcmodel import Model, Mat, RAMPS, ramp  # noqa

TEX = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "rebirth", "textures", "block")

def face_tex(mat, decals=(), size=(16, 16), seed=3, paint=None):
    """Peint une face nord de size[0]×size[1] texels ; decals = [(kind, params)] ; paint(canvas) pour finir à la main."""
    m = Model("t", fmt="java_block", seed=seed, ao=0.0)
    c = m.group("g").cube("c", (0, 0, 0), (size[0], size[1], 1), mat, faces=("north",))
    for kind, kw in decals:
        c.decal("north", kind, **kw)
    m.bake()
    x1, y1, x2, y2 = [int(round(v)) for v in c.uv["north"]]
    if paint:
        cv = m.face_canvas(c, "north"); paint(cv); m.bake() if False else None
        x1, y1, x2, y2 = [int(round(v)) for v in c.uv["north"]]
    img = Image.fromarray(m.atlas[y1:y2, x1:x2].copy())
    return img

def save(img, name):
    img.save(os.path.join(TEX, name + ".png"))
    return img

def preview(imgs, path, scale=8, tile=2):
    """Planche : chaque texture répétée tile×tile, agrandie."""
    w = sum(i.size[0] * tile * scale + 8 for i in imgs)
    h = max(i.size[1] * tile * scale for i in imgs)
    out = Image.new("RGB", (w, h), (30, 32, 38))
    x = 0
    for i in imgs:
        t = Image.new("RGBA", (i.size[0] * tile, i.size[1] * tile))
        for a in range(tile):
            for b in range(tile): t.paste(i, (a * i.size[0], b * i.size[1]))
        t = t.resize((t.size[0] * scale, t.size[1] * scale), Image.NEAREST)
        out.paste(t, (x, 0), t); x += t.size[0] + 8
    out.save(path)
