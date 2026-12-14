"""Icônes d'inventaire des toiles (écussons, bannières, oriflammes) : la vraie image, réduite dans un cadre 32×32.

python3 tools/models/display_icons.py  → textures/item/display/<id>.png + models/item/display/<id>.json
+ overrides des modèles rebirth:item/hanging_display et minecraft:item/painting (propriétés rebirth:design / rebirth:painting).
"""
import json, os, re
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main")
A = os.path.join(ROOT, "resources", "assets")
src = open(os.path.join(ROOT, "java", "fr", "wecraft", "rebirth", "display", "HangingDesigns.java")).read()
designs = re.findall(r'new Design\("([^"]+)", "[^"]+", (\d+), (\d+), "([^"]+)"\)', src)
os.makedirs(f"{A}/rebirth/textures/item/display", exist_ok=True)
os.makedirs(f"{A}/rebirth/models/item/display", exist_ok=True)
for i, (did, w, h, tex) in enumerate(designs):
    im = Image.open(f"{A}/rebirth/{tex}").convert("RGBA")
    S = 32
    box = 28
    sc = min(box / im.width, box / im.height)
    tw, th = max(1, round(im.width * sc)), max(1, round(im.height * sc))
    small = im.resize((tw, th), Image.LANCZOS)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    x0, y0 = (S - tw) // 2, (S - th) // 2
    # cadre sombre d'un pixel autour de l'image (la toile se lit sur tous les fonds)
    frame = Image.new("RGBA", (tw + 2, th + 2), (20, 26, 32, 255))
    out.alpha_composite(frame, (x0 - 1, y0 - 1))
    bg = Image.new("RGBA", (tw, th), (32, 40, 48, 255))
    bg.alpha_composite(small)
    out.alpha_composite(bg, (x0, y0))
    out.save(f"{A}/rebirth/textures/item/display/{did}.png")
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"rebirth:item/display/{did}"}},
              open(f"{A}/rebirth/models/item/display/{did}.json", "w"))

# toile suspendue : index du dessin + 1 (0 = icône générique)
hd = f"{A}/rebirth/models/item/hanging_display.json"
m = json.load(open(hd))
m["overrides"] = [{"predicate": {"rebirth:design": i + 1}, "model": f"rebirth:item/display/{d[0]}"} for i, d in enumerate(designs)]
json.dump(m, open(hd, "w"), indent=1)
# tableaux : même index (les variantes portent l'identifiant du dessin)
os.makedirs(f"{A}/minecraft/models/item", exist_ok=True)
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/painting"},
           "overrides": [{"predicate": {"rebirth:design": i + 1}, "model": f"rebirth:item/display/{d[0]}"} for i, d in enumerate(designs)]},
          open(f"{A}/minecraft/models/item/painting.json", "w"), indent=1)
print(len(designs), "icônes")
