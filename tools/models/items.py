"""Objets en 3D (modèles d'objet Java) : enrouleur SAFELINE. python3 items.py [--write]"""
import sys as _s, os as _o; _s.path.insert(0, _o.path.join(_o.path.dirname(_o.path.abspath(__file__)), '..')); from zfight import fix_elements as _nozfight
import sys, os, json
from PIL import Image
from guns import Model, Mat, RAMPS, ramp, ROOT, DK, ST, RUB

def safeline():
    m = Model("safeline", fmt="java_block", seed=31, ppu=3, ao=0.45); g = m.group("s")
    Y = Mat(RAMPS["hazard_yellow"], "painted", under=RAMPS["dark_metal"], wear=0.3, name="jaune")
    CAB = Mat(RAMPS["dark_metal"], "metal", seams=False, name="cable")
    # flasques
    for x0 in (4.0, 11.0):
        g.cylinder(f"flasque_{x0}", (x0 + 0.5, 8.0, 9.0), 5.0, 1.0, Y, axis="x", segments=2)
    # tambour et câble enroulé (rayures jaunes et noires)
    CABY = Mat(RAMPS["hazard_yellow"], "painted", seams=False, name="cable_j")
    g.cylinder("cable", (8.0, 8.0, 9.0), 3.8, 6.0, CAB, axis="x", segments=2)
    for k, x in enumerate((5.4, 7.0, 8.6, 10.2)):
        g.cylinder(f"spire_{k}", (x, 8.0, 9.0), 4.0, 0.7, CABY, axis="x", segments=2)
    g.cube("moyeu_g", (3.4, 7.0, 8.0), (4.0, 9.0, 10.0), ST); g.cube("moyeu_d", (12.0, 7.0, 8.0), (12.6, 9.0, 10.0), ST)
    # poignée
    g.cube("poignee", (6.0, 13.0, 8.0), (10.0, 14.5, 10.0), RUB)
    g.cube("montant_g", (5.0, 12.0, 8.5), (6.0, 14.5, 9.5), DK); g.cube("montant_d", (10.0, 12.0, 8.5), (11.0, 14.5, 9.5), DK)
    # sortie de câble et mousqueton
    g.cube("guide", (7.0, 6.5, 2.5), (9.0, 8.5, 4.0), DK)
    g.cube("brin", (7.6, 7.1, 1.0), (8.4, 7.9, 2.5), Y)
    g.cube("mousqueton_h", (7.2, 8.4, -1.6), (8.8, 9.0, 1.0), ST)
    g.cube("mousqueton_b", (7.2, 6.0, -1.6), (8.8, 6.6, 1.0), ST)
    g.cube("mousqueton_av", (7.2, 6.0, -2.2), (8.8, 9.0, -1.6), ST)
    g.cube("glow_voyant", (11.95, 10.5, 11.0), (12.05, 11.5, 12.0), Mat(RAMPS["green_glow"], "emissive"), faces=("east",))
    disp = {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.4, 0.4, 0.4]},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]}}
    return m, "safeline", disp

ITEMS = [safeline]

if __name__ == "__main__":
    from jrender import render
    write = "--write" in sys.argv
    W = Image.new("RGB", (800, 400), (40, 43, 52))
    for i, fn in enumerate(ITEMS):
        m, name, disp = fn()
        j = m.to_java_json("rebirth:item/gen/" + name)
        for e in j["elements"]: e.pop("name", None)
        j["textures"]["particle"] = j["textures"]["0"]; j["display"] = disp
        m.bake(); atlas = Image.fromarray(m.atlas)
        if write:
            os.makedirs(os.path.join(ROOT, "textures", "item", "gen"), exist_ok=True)
            if j.get("elements"): _nozfight(j["elements"])
            json.dump(j, open(os.path.join(ROOT, "models", "item", name + ".json"), "w"), indent=1)
            atlas.save(os.path.join(ROOT, "textures", "item", "gen", name + ".png"))
        tex = {"rebirth:item/gen/" + name: atlas.convert("RGBA")}
        W.paste(render(j, tex, 215, 25, 400), (0, 0)); W.paste(render(j, tex, 35, 25, 400), (400, 0))
        print(name, len(j["elements"]), atlas.size)
    W.save("/tmp/work/items.png")
