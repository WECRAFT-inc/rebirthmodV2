"""Armes à feu (modèles d'objet Java, canon vers le nord, centrées en x = 8). python3 guns.py [--write]"""
import sys as _s, os as _o; _s.path.insert(0, _o.path.join(_o.path.dirname(_o.path.abspath(__file__)), '..')); from zfight import fix_elements as _nozfight
import sys, os, json
from PIL import Image
SKILL = "/root/.claude/skills/synced/7a325ac5-f4a7-4fc9-b400-990d6dbaa051_5f1e9307-5b06-4983-be06-3f7cf67d4dab/modelisation-3d-minecraft/scripts"
sys.path.insert(0, SKILL)
from mcmodel import Model, Mat, RAMPS, ramp
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")

GM = Mat(RAMPS["gunmetal"], "metal", name="carcasse")
DK = Mat(RAMPS["dark_metal"], "metal", seams=False, name="sombre")
ST = Mat(RAMPS["steel_cool"], "metal", seams=False, name="acier")
RUB = Mat(RAMPS["rubber"], "rubber", name="grip")
POLY = Mat(ramp("#2b2f33"), "plastic", name="polymere")
WHITE = Mat(RAMPS["white_plastic"], "plastic", name="blanc")
TAN = Mat(ramp("#9c8462"), "painted", under=RAMPS["gunmetal"], wear=0.3, name="sable")
OLIVE = Mat(RAMPS["olive_drab"], "painted", under=RAMPS["gunmetal"], wear=0.3, name="olive")
ORANGE = Mat(RAMPS["orange_paint"], "painted", under=RAMPS["gunmetal"], wear=0.2, seams=False, name="orange")
BLUE = Mat(RAMPS["blue_paint"], "painted", under=RAMPS["gunmetal"], wear=0.2, seams=False, name="bleu")
CYAN = Mat(RAMPS["cyan_glow"], "emissive", name="cellule")
RED = Mat(RAMPS["red_paint"], "plastic", name="rouge")
GLASS = Mat(RAMPS["glass_cyan"], "glass", alpha=255, name="verre")

def rail(g, z0, z1, y, x0=7.25, x1=8.75, name="rail"):
    r = g.cube(name, (x0, y, z0), (x1, y + 0.5, z1), DK)
    r.decal("up", "pixels", rect=(0, 0, 0, 0), rows=["k." * 20], palette={"k": RAMPS["gunmetal"][4]})
    return r

def grip(g, z, y0, y1, w=2.2, angle=22.5, mat=RUB):
    c = g.cube("poignee", (8 - w / 2, y0, z), (8 + w / 2, y1, z + 2.6), mat, rotation=(angle, 0, 0), origin=(8, y1, z + 1.3))
    c.decal(["east", "west"], "pixels", rect=(0, 0, 0, 0), rows=[".k" * 3] * 8, palette={"k": RAMPS["rubber"][1]})
    return c

def trigger(g, z, y):
    g.cube("pontet", (7.6, y - 1.6, z - 0.5), (8.4, y - 1.2, z + 2), DK)
    g.cube("detente", (7.8, y - 1.2, z + 0.3), (8.2, y, z + 0.7), ST)

def p9():
    m = Model("p9", fmt="java_block", seed=21, ppu=3, ao=0.45); g = m.group("p9")
    s = g.cube("culasse", (6.95, 8.6, -0.35), (9.05, 11.2, 9.2), ST)
    s.decal(["east", "west"], "pixels", rect=(5, 1, 4, 2), rows=["k.k.k", "k.k.k"], palette={"k": RAMPS["steel_cool"][1]})
    s.decal("east", "text", text="P9", rect=(1, 0, 0, 0), color=RAMPS["gunmetal"][1])
    g.cube("carcasse", (7.05, 7.0, 0.2), (8.95, 8.6, 9.0), POLY)
    g.cube("rail_acc", (7.2, 6.5, 0.4), (8.8, 7.0, 3.5), POLY)
    g.cube("bouche", (7.6, 9.3, -0.6), (8.4, 10.1, -0.35), DK)
    g.cube("guidon", (7.7, 11.2, 0.4), (8.3, 11.7, 1.0), DK)
    g.cube("hausse", (7.3, 11.2, 7.8), (8.7, 11.8, 8.6), DK)
    g.cube("glow_point_av", (7.85, 11.5, 0.45), (8.15, 11.7, 0.55), CYAN, faces=("south",))
    g.cube("chien", (7.6, 9.5, 9.2), (8.4, 10.6, 9.7), DK)
    trigger(g, 3.4, 7.0)
    grip(g, 6.0, 1.2, 7.4, 2.0, 22.5, POLY)
    g.cube("accent", (6.9, 9.0, 4.0), (9.1, 9.3, 8.6), ORANGE)
    return m, "p9"

def vigile():
    m = Model("vigile", fmt="java_block", seed=22, ppu=3, ao=0.45); g = m.group("v")
    r = g.cube("carcasse", (7.0, 8.5, 1.0), (9.0, 11.6, 12.5), WHITE)
    r.decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("garde_main", (7.1, 8.4, -2.0), (8.9, 11.0, 1.0), POLY).decal(["east", "west"], "vent", rect=(0, 1, 0, -1), dir="v", step=1)
    g.cube("canon", (7.6, 9.4, -2.6), (8.4, 10.2, -2.0), DK)
    g.cube("bande", (6.95, 10.5, 2.0), (9.05, 11.0, 10.0), BLUE)
    rail(g, 1.0, 12.0, 11.6)
    g.cube("viseur", (7.2, 12.1, 5.0), (8.8, 13.6, 8.6), DK)
    g.cube("glow_reticule", (7.6, 12.6, 4.95), (8.4, 13.2, 5.0), Mat(RAMPS["red_glow"], "emissive"), faces=("north",))
    g.cube("chargeur", (7.3, 3.2, 3.0), (8.7, 8.5, 5.0), POLY, rotation=(-22.5, 0, 0), origin=(8, 8.5, 4))
    trigger(g, 6.4, 8.5)
    grip(g, 8.6, 3.6, 8.6, 2.0, 22.5)
    g.cube("crosse_tige_h", (7.5, 10.4, 12.5), (8.5, 11.0, 17.3), ST)
    g.cube("crosse_tige_b", (7.5, 8.6, 12.5), (8.5, 9.2, 17.3), ST)
    g.cube("crosse_talon", (7.2, 7.8, 17.0), (8.8, 11.8, 17.8), RUB)
    g.cube("levier", (6.6, 10.4, 9.0), (7.0, 10.8, 10.4), DK)
    return m, "vigile"

def ar7():
    m = Model("ar7", fmt="java_block", seed=23, ppu=3, ao=0.45); g = m.group("ar7")
    up = g.cube("boitier", (6.95, 9.4, 3.0), (9.05, 12.0, 13.0), TAN)
    up.decal(["east", "west"], "pixels", rect=(3, 1, 5, 1), rows=["kkkkk"], palette={"k": RAMPS["gunmetal"][1]})
    lo = g.cube("carcasse", (7.05, 7.8, 4.5), (8.95, 9.4, 12.5), GM)
    g.cube("garde_main", (6.9, 8.6, -6.5), (9.1, 11.8, 3.0), TAN).decal(["east", "west", "down"], "vent", rect=(1, 1, -1, -1), dir="h", step=2)
    g.cube("canon", (7.6, 9.8, -12.0), (8.4, 10.6, -6.5), ST)
    g.cube("cache_flamme", (7.4, 9.6, -13.8), (8.6, 10.8, -12.0), DK).decal("north", "fill", rect=(1, 1, 0, 0), color=(10, 10, 12))
    g.cube("bloc_gaz", (7.5, 10.6, -8.0), (8.5, 11.4, -6.6), DK)
    rail(g, -6.0, 13.0, 12.0)
    g.cube("viseur", (7.1, 12.5, 4.0), (8.9, 14.2, 8.4), DK)
    g.cube("verre_av", (7.4, 12.9, 3.95), (8.6, 13.9, 4.0), GLASS, faces=("north",))
    g.cube("glow_point", (7.85, 13.3, 4.4), (8.15, 13.6, 4.5), Mat(RAMPS["red_glow"], "emissive"), faces=("south",))
    g.cube("chargeur", (7.3, 2.4, 6.0), (8.7, 7.8, 8.0), POLY, rotation=(-22.5, 0, 0), origin=(8, 7.8, 7))
    g.cube("chargeur_bas", (7.25, 2.2, 7.6), (8.75, 3.0, 9.6), DK, rotation=(-22.5, 0, 0), origin=(8, 7.8, 7))
    trigger(g, 9.2, 7.8)
    grip(g, 11.2, 2.8, 8.0, 2.0, 22.5)
    st = g.cube("crosse", (7.1, 7.0, 13.0), (8.9, 11.4, 22.4), TAN)
    st.decal(["east", "west"], "pixels", rect=(2, 1, 4, 2), rows=["kkkk", "...."], palette={"k": RAMPS["gunmetal"][1]})
    g.cube("crosse_talon", (7.0, 6.6, 22.4), (9.0, 11.8, 24.2), RUB)
    g.cube("tube", (7.4, 10.6, 13.0), (8.6, 11.6, 16.0), GM)
    g.cube("levier", (9.05, 10.2, 10.0), (9.5, 10.8, 11.6), DK)
    g.cube("bande_acc", (6.85, 9.0, -5.0), (9.15, 9.4, 1.0), ORANGE)
    return m, "ar7"

def breacher():
    m = Model("breacher", fmt="java_block", seed=24, ppu=3, ao=0.45); g = m.group("b")
    g.cube("boitier", (6.95, 8.4, 3.0), (9.05, 11.4, 12.0), GM).decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    g.cube("canon", (7.4, 10.0, -13.0), (8.6, 11.2, 3.0), ST)
    g.cube("tube_mag", (7.5, 8.4, -9.0), (8.5, 9.6, 3.0), DK)
    pump = g.cube("pompe", (6.9, 8.0, -7.0), (9.1, 10.0, -1.0), OLIVE)
    pump.decal(["east", "west", "down"], "pixels", rect=(0, 0, 0, 0), rows=[".k" * 4] * 3, palette={"k": RAMPS["olive_drab"][1]})
    g.cube("collier", (7.3, 8.3, -12.4), (8.7, 11.4, -11.4), DK)
    g.cube("guidon", (7.8, 11.2, -12.6), (8.2, 11.8, -12.0), Mat(RAMPS["orange_paint"], "painted"))
    for i in range(4):  # cartouches de rechange sur le flanc
        g.cube(f"cartouche_{i}", (9.05, 8.8 + 0, 4.0 + i * 1.6), (9.9, 10.2, 5.2 + i * 1.6), RED, texkey="cart")
    g.cube("porte_cart", (9.0, 8.6, 3.6), (9.4, 10.4, 10.4), DK)
    trigger(g, 8.0, 8.4)
    grip(g, 10.0, 3.6, 8.2, 2.0, 22.5)
    st = g.cube("crosse", (7.1, 6.0, 12.0), (8.9, 10.6, 21.4), OLIVE)
    st.decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("crosse_talon", (7.0, 5.6, 21.4), (9.0, 11.0, 22.8), RUB)
    return m, "breacher"

def horizon():
    m = Model("horizon", fmt="java_block", seed=25, ppu=3, ao=0.45); g = m.group("h")
    g.cube("boitier", (6.95, 9.0, 4.0), (9.05, 11.4, 15.0), GM).decal(["east", "west"], "pixels", rect=(2, 1, 6, 1), rows=["k.k.k."], palette={"k": RAMPS["gunmetal"][1]})
    g.cube("fut", (7.0, 7.8, -6.0), (9.0, 10.4, 4.0), OLIVE).decal(["east", "west"], "vent", rect=(1, 1, -1, -1), dir="h", step=2)
    g.cube("canon", (7.65, 9.6, -14.4), (8.35, 10.3, -6.0), ST)
    g.cube("frein", (7.4, 9.35, -16.0), (8.6, 10.55, -14.4), DK).decal(["east", "west"], "vent", rect=(0, 0, 0, 0), dir="h", step=1)
    rail(g, 3.0, 14.0, 11.4)
    # lunette ×4
    g.cylinder("lunette", (8, 13.4, 9.0), 1.1, 9.0, DK, axis="z", segments=2)
    g.cube("objectif", (6.85, 12.2, 3.2), (9.15, 14.6, 4.8), DK)
    g.cube("verre_obj", (7.2, 12.6, 3.15), (8.8, 14.2, 3.2), GLASS, faces=("north",))
    g.cube("oculaire", (7.0, 12.4, 13.0), (9.0, 14.4, 14.6), DK)
    g.cube("tourelle", (7.6, 14.4, 8.2), (8.4, 15.2, 9.6), ST); g.cube("tourelle_d", (9.0, 13.0, 8.2), (11.0, 13.8, 9.6), ST)
    for z in (6.0, 11.6): g.cube(f"collier_{z}", (7.2, 11.9, z), (8.8, 12.6, z + 1.0), GM, texkey="collier")
    g.cube("verrou", (9.05, 10.4, 12.0), (10.4, 10.9, 12.6), ST); g.cube("verrou_boule", (10.2, 10.1, 11.9), (10.9, 10.9, 12.8), DK)
    g.cube("chargeur", (7.3, 6.8, 9.0), (8.7, 9.0, 11.4), POLY)
    trigger(g, 12.0, 9.0)
    grip(g, 14.0, 4.6, 9.0, 2.0, 22.5, OLIVE)
    st = g.cube("crosse", (7.1, 6.6, 15.0), (8.9, 11.2, 28.8), OLIVE)
    st.decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("joue", (7.2, 11.2, 17.0), (8.8, 12.0, 23.0), RUB)
    g.cube("crosse_talon", (7.0, 6.2, 28.8), (9.0, 11.6, 30.4), RUB)
    g.cube("bipied_g", (6.8, 3.8, -5.2), (7.2, 7.8, -4.6), DK, rotation=(22.5, 0, 0), origin=(7, 7.8, -4.9))
    g.cube("bipied_d", (8.8, 3.8, -5.2), (9.2, 7.8, -4.6), DK, rotation=(22.5, 0, 0), origin=(9, 7.8, -4.9))
    return m, "horizon"

def eclat():
    m = Model("eclat", fmt="java_block", seed=26, ppu=3, ao=0.45); g = m.group("e")
    b = g.cube("corps", (6.7, 8.2, -0.2), (9.3, 11.6, 8.8), WHITE)
    b.decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    for i in range(3):   # cellules d'énergie visibles sur les flancs
        g.cube(f"glow_cell_g{i}", (6.6, 9.1, 1.6 + i * 2.2), (6.7, 10.7, 3.0 + i * 2.2), CYAN, faces=("west",), texkey="cell")
        g.cube(f"glow_cell_d{i}", (9.3, 9.1, 1.6 + i * 2.2), (9.4, 10.7, 3.0 + i * 2.2), CYAN, faces=("east",), texkey="cell")
    g.cube("emetteur", (7.2, 8.7, -0.9), (8.8, 11.1, -0.2), DK)
    g.cube("glow_lentille", (7.5, 9.0, -0.95), (8.5, 10.8, -0.9), CYAN, faces=("north",))
    for k, z in enumerate((0.4, 1.6)): g.cube(f"bague_{k}", (6.6, 8.0, z), (9.4, 11.8, z + 0.5), DK, texkey="bague")
    g.cube("aileron", (7.7, 11.6, 1.0), (8.3, 12.45, 7.0), BLUE)
    g.cube("carcasse", (7.1, 7.0, 1.0), (8.9, 8.2, 8.4), POLY)
    trigger(g, 3.2, 7.0)
    grip(g, 5.6, 1.3, 7.4, 2.0, 22.5, POLY)
    g.cube("glow_jauge", (7.4, 1.6, 7.6), (8.6, 4.6, 7.7), CYAN, faces=("south",), rotation=(22.5, 0, 0), origin=(8, 7.4, 6.9))
    return m, "eclat"

GUNS = [p9, vigile, ar7, breacher, horizon, eclat]

def build(fn, write):
    m, name = fn()
    old = json.load(open(os.path.join(ROOT, "models", "item", name + ".json")))
    j = m.to_java_json("rebirth:item/gun/" + name)
    for e in j["elements"]: e.pop("name", None)
    j["textures"]["particle"] = j["textures"]["0"]
    j["display"] = old.get("display", {})
    j.pop("credit", None); j["credit"] = "Rebirth — tools/models/guns.py"
    m.bake()
    atlas = Image.fromarray(m.atlas)
    if write:
        if j.get("elements"): _nozfight(j["elements"])
        json.dump(j, open(os.path.join(ROOT, "models", "item", name + ".json"), "w"), indent=1)
        atlas.save(os.path.join(ROOT, "textures", "item", "gun", name + ".png"))
    return name, j, atlas

if __name__ == "__main__":
    from jrender import render
    write = "--write" in sys.argv
    W = Image.new("RGB", (1200, 800), (40, 43, 52))
    for i, fn in enumerate(GUNS):
        name, j, atlas = build(fn, write)
        print(name, len(j["elements"]), atlas.size)
        tex = {"rebirth:item/gun/" + name: atlas.convert("RGBA")}
        W.paste(render(j, tex, 70, 15, 400), ((i % 3) * 400, (i // 3) * 400))
    W.save("/tmp/work/guns_new.png")
