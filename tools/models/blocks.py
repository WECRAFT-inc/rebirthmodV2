"""Refonte des modèles de blocs du mod (Java, 16 px/bloc, avant = nord).
python3 blocks.py [noms…] [--write] [--sheet out.png]
Chaque modèle a son atlas peint dans textures/block/gen/<nom>.png ; les écrans d'origine
(icônes de face avant) sont repris tels quels au centre de la façade."""
import sys as _s, os as _o; _s.path.insert(0, _o.path.join(_o.path.dirname(_o.path.abspath(__file__)), '..')); from zfight import fix_elements as _nozfight
import sys, os, json
import numpy as np
from PIL import Image
SKILL = "/root/.claude/skills/synced/7a325ac5-f4a7-4fc9-b400-990d6dbaa051_5f1e9307-5b06-4983-be06-3f7cf67d4dab/modelisation-3d-minecraft/scripts"
sys.path.insert(0, SKILL)
from mcmodel import Model, Mat, RAMPS, ramp  # noqa

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")
MODELS = os.path.join(ROOT, "models", "block")
GEN = os.path.join(ROOT, "textures", "block", "gen")

# ---------------------------------------------------------------- matériaux communs
STEEL = Mat(RAMPS["steel_cool"], "painted", wear=0.12, under=RAMPS["dark_metal"], name="acier")
STEEL_W = Mat(RAMPS["white_plastic"], "plastic", name="blanc")
DARK = Mat(RAMPS["gunmetal"], "metal", name="sombre")
DARKER = Mat(RAMPS["dark_metal"], "metal", seams=False, name="noir")
RUBBER = Mat(RAMPS["rubber"], "rubber", name="caoutchouc")
BRASS = Mat(RAMPS["brass"], "metal", seams=False, name="laiton")
COPPER = Mat(RAMPS["copper"], "metal", seams=False, name="cuivre")
GLASS = Mat(RAMPS["glass_cyan"], "glass", alpha=255, name="verre")
HAZ = dict(a=RAMPS["hazard_yellow"], b=RAMPS["dark_metal"], period=6, worn=True)

def accent_mat(name):
    return Mat(RAMPS[name], "painted", wear=0.15, under=RAMPS["dark_metal"], name="accent_" + name)

def fix_angle(e):
    """Java n'accepte que ±22.5/45 : une rotation de 67.5 devient -22.5 sur un pavé tourné d'un quart de tour."""
    r = e.get("rotation")
    if not r or abs(r["angle"]) <= 45: return
    sg = 1 if r["angle"] > 0 else -1
    r["angle"] -= 90 * sg
    a = "xyz".index(r["axis"]); i, k = [t for t in range(3) if t != a]
    o = r["origin"]
    c = [(e["from"][t] + e["to"][t]) / 2 for t in range(3)]
    h = [(e["to"][t] - e["from"][t]) / 2 for t in range(3)]
    # quart de tour du centre autour de l'origine, demi-tailles échangées
    ci, ck = c[i] - o[i], c[k] - o[k]
    c[i], c[k] = o[i] - sg * ck, o[k] + sg * ci
    h[i], h[k] = h[k], h[i]
    e["from"] = [round(c[t] - h[t], 4) for t in range(3)]
    e["to"] = [round(c[t] + h[t], 4) for t in range(3)]
    cyc = {"y": ["north", "east", "south", "west"], "x": ["north", "up", "south", "down"], "z": ["up", "east", "down", "west"]}[r["axis"]]
    f = e["faces"]; nf = {}
    for n, d in f.items():
        nf[cyc[(cyc.index(n) + 1) % 4] if n in cyc else n] = d
    e["faces"] = nf

class Spec:
    def __init__(self, name):
        self.name = name
        self.m = Model(name, fmt="java_block", seed=abs(hash(name)) % 1000, ao=0.5)
        self.g = self.m.group("bloc")
        self.extra = []        # éléments ajoutés à la main (icône d'origine…)
        self.textures = {}
        self.glow = set()      # noms de cubes lumineux
        self.particle = None
        self.post = None

    def icon(self, tex, frm, to, uv=(0, 0, 16, 16), face="north", glow=False):
        """Plaque portant une texture d'origine (écran, pictogramme)."""
        key = "i%d" % len(self.textures)
        self.textures[key] = tex
        e = {"from": list(frm), "to": list(to), "faces": {face: {"uv": list(uv), "texture": "#" + key}}}
        if glow: e["neoforge_data"] = {"block_light": 12, "sky_light": 15}
        self.extra.append(e)
        return e

    def json(self):
        j = self.m.to_java_json("rebirth:block/gen/" + self.name)
        for e, c in zip(j["elements"], self.m.cubes):
            if c.name in self.glow or c.name.startswith("glow"):
                e["neoforge_data"] = {"block_light": 12, "sky_light": 15}
            e.pop("name", None)
        for e in j["elements"]:
            fix_angle(e)
        j["elements"] += self.extra
        j["textures"].update({k: v for k, v in self.textures.items()})
        j["textures"]["particle"] = self.particle or j["textures"]["0"]
        j.pop("credit", None)
        j["credit"] = "Rebirth — tools/models/blocks.py"
        j = {"parent": "minecraft:block/block", **j}
        if any(c.mat.kind in ("glass", "liquid") or (c.mat.alpha < 255 and c.mat.kind != "emissive") or "holo" in c.name for c in self.m.cubes):
            j["render_type"] = "minecraft:translucent"   # vitres teintées et hologrammes : vraiment transparents
        if self.post: j = self.post(j)
        return j

# ---------------------------------------------------------------- gabarits
def chassis(s, body=STEEL, accent="orange_paint", port_in=True, port_up=False, vents=True, top_grill=True):
    """Machine pleine (16³) : socle sombre étagé, montants d'angle, corps en retrait, chapeau, ports."""
    g = s.g
    A = accent_mat(accent)
    socle = g.cube("socle", (0, 0, 0), (16, 2, 16), DARKER)
    socle.decal("north", "hazard", rect=(0, 0, 16, 2), **HAZ)
    g.cube("plinthe", (0.5, 2, 0.5), (15.5, 2.5, 15.5), DARK, faces=("north", "south", "east", "west", "up"))
    corps = g.cube("corps", (1, 2.5, 1), (15, 13.5, 15), body)
    if vents:
        corps.decal(["east", "west"], "vent", rect=(3, 2, -3, 5), dir="h", step=2)
        corps.decal(["east", "west"], "panel", rect=(2, 1, -2, -1), inset=True, screws=True)
    for i, (x, z) in enumerate(((0, 0), (14, 0), (0, 14), (14, 14))):
        p = g.cube(f"montant_{i}", (x, 2, z), (x + 2, 14, z + 2), DARK, texkey="montant")
    chap = g.cube("chapeau", (0, 13.5, 0), (16, 16, 16), DARK)
    if top_grill and not port_up:
        chap.decal("up", "grill", rect=(4, 4, 8, 8))
    g.cube("filet", (1, 13.2, 0.6), (15, 13.6, 1), A, faces=("north",))
    g.cube("glow_ligne", (2, 12.6, 0.7), (14, 12.9, 1), Mat(RAMPS["cyan_glow"], "emissive"), faces=("north",), shade=False)
    if port_in:
        b = g.cube("port_entree", (4, 4, 15), (12, 12, 16), DARKER, faces=("south",))
        b.decal("south", "panel", rect=(0, 0, 8, 8), inset=True, screws=True)
        g.cube("bague_entree", (5, 5, 15.5), (11, 11, 16.25), Mat(RAMPS["blue_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]), faces=("south", "east", "west", "up", "down"))
        g.cube("trou_entree", (6, 6, 16.25), (10, 10, 16.3), Mat(RAMPS["rubber"], "flat"), faces=("south",))
    if port_up:
        g.cube("bague_sortie", (4.5, 16, 4.5), (11.5, 16.5, 11.5), Mat(RAMPS["orange_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]))
        g.cube("trou_sortie", (5.5, 16.5, 5.5), (10.5, 16.55, 10.5), Mat(RAMPS["rubber"], "flat"), faces=("up",))
    return g

def facade(s, icon_tex, uv=(2, 2, 14, 14), glow=False):
    """Façade avant : cadre sombre en saillie, écran/pictogramme d'origine, voyants."""
    g = s.g
    g.cube("cadre_h", (2, 12, 0.2), (14, 13, 1), DARKER, faces=("north", "down", "up"))
    g.cube("cadre_b", (2, 3, 0.2), (14, 4, 1), DARKER, faces=("north", "up", "down"))
    g.cube("cadre_g", (2, 4, 0.2), (3, 12, 1), DARKER, faces=("north", "east", "west"))
    g.cube("cadre_d", (13, 4, 0.2), (14, 12, 1), DARKER, faces=("north", "east", "west"))
    s.icon(icon_tex, (3, 4, 0.6), (13, 12, 0.6), uv=uv, glow=glow)
    l = g.cube("voyants", (3, 2.6, 0.5), (8, 3, 1), DARKER, faces=("north",))
    l.decal("north", "lights", rect=(0, 0, 5, 1), colors=[RAMPS["green_glow"], RAMPS["amber_glow"], RAMPS["red_glow"]], step=2)
    g.cube("poignee_g", (0.5, 6, -0.3), (1.5, 10, 0.5), RUBBER)
    g.cube("poignee_d", (14.5, 6, -0.3), (15.5, 10, 0.5), RUBBER)

# ---------------------------------------------------------------- recettes
RECIPES = {}
def recipe(*names):
    def deco(fn):
        for n in names: RECIPES[n] = fn
        return fn
    return deco

def machine(name, front, accent, port_in=True, port_up=False, body=STEEL, glow=False):
    s = Spec(name)
    chassis(s, body=body, accent=accent, port_in=port_in, port_up=port_up)
    facade(s, "rebirth:block/" + front, glow=glow)
    s.particle = "rebirth:block/machine_side"
    return s

@recipe("compressor")
def _(n): return machine(n, "compressor_front", "orange_paint", port_up=True)
@recipe("condenser")
def _(n): return machine(n, "condenser_front", "blue_paint")
@recipe("bottler")
def _(n): return machine(n, "bottler_front", "teal_paint")
@recipe("lifepack_compressor")
def _(n): return machine(n, "lifepack_compressor_front", "green_paint")
@recipe("ergol_catalyst")
def _(n): return machine(n, "ergol_catalyst_front", "red_paint", port_in=False)


T = "rebirth:block/"
GLOWM = lambda r: Mat(RAMPS[r], "emissive")

def side_module(s, kind, A=None):
    """Module collé sur le flanc est (dépasse d'au plus 1 px)."""
    g = s.g
    if kind == "pipes":
        for i, y in enumerate((5, 9)):
            g.cube(f"tuyau_{i}", (15.2, y, 2), (16.6, y + 1.4, 14), COPPER, texkey="tuyau")
            g.cube(f"collier_{i}a", (15, y - 0.3, 4), (16.8, y + 1.7, 5), DARK, texkey="collier")
            g.cube(f"collier_{i}b", (15, y - 0.3, 11), (16.8, y + 1.7, 12), DARK, texkey="collier")
    elif kind == "tank":
        g.cylinder("reservoir", (15.5, 8, 8), 2.6, 8, A or COPPER, axis="y", segments=4)
        g.cube("cerclage", (14.6, 10.5, 5.2), (16.4, 11.2, 10.8), DARK)
    elif kind == "gauge":
        c = g.cube("manometre", (15, 7, 5), (16.4, 11, 9), DARK)
        c.decal("east", "gauge", rect=(0, 0, 4, 4))

def machine(name, front, accent, port_in=True, port_up=False, body=STEEL, glow=False, side=None, top_icon=None):
    s = Spec(name)
    chassis(s, body=body, accent=accent, port_in=port_in, port_up=port_up, top_grill=top_icon is None)
    facade(s, T + front, glow=glow)
    if side: side_module(s, side, accent_mat(accent))
    if top_icon: s.icon(T + top_icon, (3, 16.01, 3), (13, 16.01, 13), uv=(3, 3, 13, 13), face="up")
    s.particle = T + "machine_side"
    return s

@recipe("compressor")
def _(n): return machine(n, "compressor_front", "orange_paint", port_up=True, side="pipes")
@recipe("condenser")
def _(n): return machine(n, "condenser_front", "blue_paint", side="tank")
@recipe("bottler")
def _(n): return machine(n, "bottler_front", "teal_paint", side="gauge")
@recipe("lifepack_compressor")
def _(n): return machine(n, "lifepack_compressor_front", "green_paint", side="pipes")
@recipe("ergol_catalyst")
def _(n): return machine(n, "ergol_catalyst_front", "red_paint", port_in=False, side="tank")
@recipe("centrifuge")
def _(n): return machine(n, "centrifuge_front", "hazard_yellow", port_in=False, top_icon="centrifuge_top", side="gauge")

@recipe("depressurizer_off", "depressurizer_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    g.cube("socle", (0, 0, 0), (16, 2, 16), DARKER).decal("sides", "hazard", rect=(0, 0, 16, 2), **HAZ)
    g.cube("chapeau", (0, 14, 0), (16, 16, 16), DARK).decal("up", "grill", rect=(3, 3, 10, 10))
    for i, (x, z) in enumerate(((0, 0), (14, 0), (0, 14), (14, 14))):
        g.cube(f"montant_{i}", (x, 2, z), (x + 2, 14, z + 2), DARK, texkey="montant")
    core = g.cube("glow_coeur" if on else "coeur", (3, 3, 3), (13, 13, 13), GLOWM("red_glow") if on else DARKER)
    for f, (a, b) in {"north": ((2, 2, 1), (14, 14, 2)), "south": ((2, 2, 14), (14, 14, 15)), "west": ((1, 2, 2), (2, 14, 14)), "east": ((14, 2, 2), (15, 14, 14))}.items():
        gr = g.cube("grille_" + f, a, b, DARK, texkey="grille")
        gr.decal(f, "grill", rect=(1, 1, -1, -1))
    s.particle = T + "depressurizer_" + ("on" if on else "off")
    return s

def lab(n, front, on, size=((1, 0, 2), (15, 12, 14)), lid=True):
    s = Spec(n); g = s.g
    (x0, y0, z0), (x1, y1, z1) = size
    W = STEEL_W; TEAL = Mat(RAMPS["teal_paint"], "plastic", name="teal")
    g.cube("pied", (x0 + 0.5, y0, z0 + 0.5), (x1 - 0.5, y0 + 1.5, z1 - 0.5), DARKER)
    body = g.cube("corps", (x0, y0 + 1.5, z0 + 1), (x1, y1 - 2, z1), W)
    body.decal(["east", "west"], "vent", rect=(2, 2, -2, 3), dir="h", step=2)
    g.cube("liseré", (x0 - 0.01, y0 + 2.5, z0 + 0.9), (x1 + 0.01, y0 + 3.2, z1 + 0.01), TEAL, faces=("north", "east", "west", "south"))
    g.cube("pupitre", (x0 + 0.5, y1 - 2, z0 + 1), (x1 - 0.5, y1 - 1.2, z1 - 0.5), W)
    cap = g.cube("capot", (x0 + 1, y1 - 1.2, z0 + 3), (x1 - 1, y1, z1 - 1), W)
    cap.decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    # écran incliné d'origine
    h = y1 - 2 - (y0 + 2.5)
    g.cube("cadre_ecran", (x0 + 1.5, y0 + 3.5, z0 + 0.4), (x1 - 1.5, y1 - 2.3, z0 + 1), DARKER, faces=("north", "east", "west", "up", "down"))
    s.icon(T + front, (x0 + 2.2, y0 + 4, z0 + 0.35), (x1 - 2.2, y1 - 2.8, z0 + 0.35), uv=(2, 2, 14, 12), glow=on)
    l = g.cube("glow_voyant" if on else "voyant", (x1 - 3, y1 - 1.9, z0 + 0.6), (x1 - 2, y1 - 1.4, z0 + 1), GLOWM("green_glow") if on else DARKER, faces=("north",))
    s.particle = T + "lab_side"
    return s

@recipe("blood_analyzer", "blood_analyzer_on")
def _(n):
    on = n.endswith("_on")
    s = lab(n, "blood_analyzer_front" + ("_on" if on else ""), on)
    g = s.g
    for i, x in enumerate((4, 7, 10)):  # tubes à essai dans le portoir
        g.cube(f"tube_{i}", (x, 12, 10.5), (x + 1.4, 14.5, 11.9), Mat(RAMPS["red_paint"], "plastic"), texkey="tube")
    g.cube("portoir", (3, 12, 10), (12.5, 12.8, 12.5), DARK)
    return s

@recipe("pharma_synthesizer", "pharma_synthesizer_on")
def _(n):
    on = n.endswith("_on")
    s = lab(n, "pharma_synthesizer_front" + ("_on" if on else ""), on, size=((0, 0, 0), (16, 14, 16)))
    g = s.g
    g.cylinder("cuve", (8, 15, 10), 3, 2.5, Mat(RAMPS["glass_cyan"], "glass", alpha=255), axis="y", segments=4)
    g.cube("bec", (7.3, 14, 4), (8.7, 15.3, 7), DARK)
    return s

@recipe("morgue")
def _(n):
    s = Spec(n); g = s.g
    g.cube("socle", (0, 0, 0), (16, 1.5, 16), DARKER)
    g.cube("caisson", (0.5, 1.5, 1), (15.5, 15, 16), Mat(RAMPS["chrome"], "metal", name="inox"))
    g.cube("chapeau", (0, 15, 0.5), (16, 16, 16), DARK)
    for i, y in enumerate((2, 8.5)):
        d = g.cube(f"porte_{i}", (1, y, 0.3), (15, y + 6, 1), Mat(RAMPS["chrome"], "metal", seams=False), texkey="porte")
        d.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
        g.cube(f"poignee_{i}", (5, y + 2.6, -0.6), (11, y + 3.4, 0.3), DARK, texkey="poignee")
        t = g.cube(f"etiquette_{i}", (11.5, y + 4.2, 0.1), (14, y + 5.4, 0.3), STEEL_W, faces=("north",), texkey="etiq")
    g.cube("glow_bandeau", (2, 14.7, 0.6), (14, 15, 1), GLOWM("cyan_glow"), faces=("north",), shade=False)
    s.particle = T + "morgue_side"
    return s

def wall_box(s, x0, y0, x1, y1, depth=3, mat=DARK, frame=DARKER):
    """Boîtier mural (adossé au sud) : platine, coque à chanfrein, vis."""
    g = s.g
    g.cube("platine", (x0 - 0.5, y0 - 0.5, 15.5), (x1 + 0.5, y1 + 0.5, 16), frame).decal("north", "screws", rect=(0, 0, -0, -0))
    g.cube("coque", (x0, y0, 16 - depth), (x1, y1, 15.5), mat)
    g.cube("chanfrein", (x0 + 0.5, y0 + 0.5, 16 - depth - 0.5), (x1 - 0.5, y1 - 0.5, 16 - depth), mat, faces=("north", "east", "west", "up", "down"))
    return 16 - depth - 0.5

@recipe("power_panel_0", "power_panel_1", "power_panel_2", "deck_meter_0", "deck_meter_1", "deck_meter_2")
def _(n):
    s = Spec(n); g = s.g
    z = wall_box(s, 2, 1, 14, 15, depth=2.5)
    s.icon(T + n, (2.8, 1.8, z - 0.05), (13.2, 14.2, z - 0.05), uv=(1, 1, 15, 15), glow=True)
    g.cube("charniere_h", (1.4, 12, 13), (2, 14, 15.5), DARKER, texkey="ch")
    g.cube("charniere_b", (1.4, 2, 13), (2, 4, 15.5), DARKER, texkey="ch")
    g.cube("cable", (7, -0.01, 14), (9, 1.5, 15.5), RUBBER)
    s.particle = T + "power_panel_side"
    return s

@recipe("airlock_panel")
def _(n):
    s = Spec(n); g = s.g
    z = wall_box(s, 3, 2, 13, 14, depth=1.6)
    s.icon(T + "airlock_panel_idle", (3.6, 2.6, z - 0.05), (12.4, 13.4, z - 0.05), uv=(3.5, 2.5, 12.5, 13.5), glow=True)
    g.cube("visiere", (2.6, 13.6, 13.4), (13.4, 14.3, 15.5), Mat(RAMPS["orange_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]))
    s.particle = T + "airlock_panel_idle"
    return s

@recipe("card_reader_managed", "card_reader_unlinked")
def _(n):
    s = Spec(n); g = s.g
    z = wall_box(s, 5, 3, 11, 13, depth=1.4)
    s.icon(T + n, (5.5, 3.5, z - 0.05), (10.5, 12.5, z - 0.05), uv=(5.5, 3.5, 10.5, 12.5), glow=True)
    g.cube("fente", (5.6, 8, z - 0.7), (10.4, 8.6, z), DARKER)
    s.particle = T + n
    return s

@recipe("light_switch_off", "light_switch_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    z = wall_box(s, 5, 4, 11, 12, depth=1.2, mat=STEEL_W, frame=Mat(RAMPS["ivory"], "plastic"))
    g.cube("bascule", (6.5, 7 if on else 5.5, z - 1.4), (9.5, 10.5 if on else 9, z), DARK)
    g.cube("glow_temoin" if on else "temoin", (7.5, 11, z - 0.3), (8.5, 11.5, z), GLOWM("green_glow") if on else Mat(RAMPS["red_paint"], "plastic"), faces=("north",))
    s.particle = T + "light_switch_plate"
    return s

@recipe("fire_detector", "fire_detector_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    g.cube("socle", (4.5, 4.5, 15), (11.5, 11.5, 16), STEEL_W)
    g.cube("socle2", (5, 5, 14.5), (11, 11, 15), Mat(RAMPS["ivory"], "plastic"))
    d = g.cube("dome", (5.8, 5.8, 13.6), (10.2, 10.2, 14.5), STEEL_W)
    d.decal("north", "grill", rect=(1, 1, 3, 3))
    g.cube("glow_led" if on else "led", (9, 9, 13.3), (9.8, 9.8, 13.6), GLOWM("red_glow") if on else Mat(RAMPS["red_paint"], "plastic"))
    s.particle = T + "fire_detector_side"
    return s

@recipe("fire_suppressor", "fire_suppressor_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    RED = Mat(RAMPS["red_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"])
    g.cube("platine", (4, 4, 15.3), (12, 12, 16), RED).decal("north", "screws", rect=(0, 0, 8, 8))
    g.cube("corps", (6, 6, 12.9), (10, 10, 15.3), Mat(RAMPS["chrome"], "metal"))
    g.cube("corps2", (6.5, 5.5, 13.2), (9.5, 10.5, 15.3), Mat(RAMPS["chrome"], "metal"))
    g.cube("deflecteur", (5, 5, 12.4), (11, 11, 12.9), RED)
    for i, (x, y) in enumerate(((7.4, 10.6), (7.4, 4.6), (4.6, 7.4), (10.6, 7.4))):
        g.cube(f"buse_{i}", (x, y, 12.1), (x + 1.2, y + 1.2, 12.4), GLOWM("cyan_glow") if on else DARK, texkey="buse")
    s.particle = T + "fire_suppressor_side"
    return s

@recipe("speaker")
def _(n):
    s = Spec(n); g = s.g
    z = wall_box(s, 3, 3, 13, 13, depth=3.6)
    g.cube("membrane", (4.5, 5, z - 0.4), (11.5, 12, z), RUBBER)
    g.cube("membrane2", (5.5, 6, z - 0.8), (10.5, 11, z - 0.4), RUBBER)
    g.cube("ogive", (7, 7, z - 1), (9, 9, z - 0.4), DARK)
    g.cube("grille_bas", (4, 3.6, z - 0.3), (12, 4.6, z), DARKER).decal("north", "vent", rect=(0, 0, 8, 1), dir="v", step=2)
    s.particle = T + "speaker_front"
    return s

@recipe("microphone")
def _(n):
    s = Spec(n); g = s.g
    z = wall_box(s, 5, 4, 11, 8, depth=1.5)
    g.cube("bras", (7.4, 7, 12.5), (8.6, 8, 14.5), DARK)
    g.cube("col", (7.4, 7.5, 11.5), (8.6, 11, 12.5), DARK)
    m = g.cube("capsule", (6.5, 10, 10.5), (9.5, 12.5, 13), RUBBER)
    m.decal("north", "grill", rect=(0, 0, 3, 3))
    g.cube("glow_temoin", (7.6, 5, z - 0.3), (8.4, 5.6, z), GLOWM("red_glow"), faces=("north",))
    s.particle = T + "microphone_front"
    return s

@recipe("ship_light")
def _(n):
    s = Spec(n); g = s.g
    g.cube("cadre", (1, 1, 15), (15, 15, 16), DARK)
    g.cube("rebord", (1.5, 1.5, 14.4), (14.5, 14.5, 15), STEEL)
    g.cube("glow_diffuseur", (2.5, 2.5, 14.1), (13.5, 13.5, 14.4), GLOWM("amber_glow") if False else Mat(ramp("#f4f1e4"), "emissive", hot=True), shade=False)
    for i in range(3):
        g.cube(f"lame_{i}", (2.5, 4.6 + i * 3.4, 13.8), (13.5, 5.2 + i * 3.4, 14.1), STEEL, texkey="lame")
    s.particle = T + "ship_light_frame"
    return s

def radiator(n, hot, on):
    s = Spec(n); g = s.g
    body = STEEL_W
    acc = Mat(RAMPS["orange_paint" if hot else "blue_paint"], "painted", wear=0.1, under=RAMPS["steel_cool"])
    g.cube("dos", (1, 1, 15), (15, 13, 16), DARK)
    for i in range(6):
        x = 1.5 + i * 2.25
        g.cube(f"ailette_{i}", (x, 1.5, 11.5), (x + 1.6, 12.5, 15), body, texkey="ailette")
        if on: g.cube(f"glow_ailette_{i}", (x + 0.4, 2.5, 11.4), (x + 1.2, 11.5, 11.5), GLOWM("amber_glow" if hot else "cyan_glow"), faces=("north",), texkey="gl", shade=False)
    g.cube("collecteur_h", (1, 12.5, 11), (15, 13.5, 15.5), acc)
    g.cube("collecteur_b", (1, 0.5, 11), (15, 1.5, 15.5), acc)
    for i, x in enumerate((2, 13)):
        g.cube(f"pied_{i}", (x, 0, 12), (x + 1, 0.5, 15), DARKER)
    g.cube("vanne", (13.6, 13.5, 12.5), (14.8, 14.8, 13.7), Mat(RAMPS["red_paint"], "plastic"))
    s.particle = T + ("heater_side" if hot else "cooler_side")
    return s

@recipe("heater", "heater_on")
def _(n): return radiator(n, True, n.endswith("_on"))
@recipe("cooler", "cooler_on")
def _(n): return radiator(n, False, n.endswith("_on"))

@recipe("fe_converter")
def _(n):
    s = Spec(n); g = s.g
    g.cube("dos", (1, 0, 14), (15, 16, 16), DARKER)
    b = g.cube("armoire", (1.5, 1, 7.5), (14.5, 15, 14), Mat(RAMPS["hazard_yellow"], "painted", wear=0.3, under=RAMPS["dark_metal"]))
    b.decal(["east", "west"], "vent", rect=(1, 2, -1, 4), dir="h", step=2)
    b.decal("north", "hazard", rect=(0, 0, 13, 1.5), **HAZ)
    g.cube("cadre", (3, 4, 7), (13, 13, 7.5), DARKER, faces=("north",))
    s.icon(T + "fe_converter_front", (3.5, 4.5, 6.95), (12.5, 12.5, 6.95), uv=(3, 3, 13, 13), glow=True)
    for i, x in enumerate((3, 6.5, 10)):
        g.cube(f"cable_{i}", (x, 15, 9), (x + 2, 16, 13), RUBBER, texkey="cable")
    g.cube("sectionneur", (12.6, 2, 6.5), (13.6, 3.5, 7.5), Mat(RAMPS["red_paint"], "plastic"))
    s.particle = T + "fe_converter_side"
    return s

def tank(n, side, top, shell, glow_ramp, glow_on=True):
    s = Spec(n); g = s.g
    g.cube("socle", (1.5, 0, 1.5), (14.5, 2, 14.5), DARKER).decal("sides", "hazard", rect=(0, 0, 13, 2), **HAZ)
    g.cylinder("fut", (8, 9, 8), 5.6, 13, shell, axis="y", segments=4)
    for i, y in enumerate((3, 14)):
        g.cylinder(f"frette_{i}", (8, y + 0.6, 8), 6.1, 1.2, DARK, axis="y", segments=4)
    for i, (x, z) in enumerate(((2.3, 2.3), (12.2, 2.3), (2.3, 12.2), (12.2, 12.2))):
        g.cube(f"montant_{i}", (x, 2, z), (x + 1.5, 15.5, z + 1.5), DARK, texkey="montant")
    g.cube("fenetre_cadre", (5.5, 5, 1.8), (10.5, 13, 2.4), DARKER, faces=("north", "east", "west", "up", "down"))
    s.icon(T + side, (6, 5.5, 1.75), (10, 12.5, 1.75), uv=(6, 3, 10, 13), glow=glow_on)
    g.cube("couvercle", (4, 15.5, 4), (12, 16.5, 12), DARK)
    s.icon(T + top, (4.5, 16.51, 4.5), (11.5, 16.51, 11.5), uv=(4.5, 4.5, 11.5, 11.5), face="up")
    g.cube("vanne", (7, 16.5, 7), (9, 17, 9), Mat(RAMPS["red_paint"], "plastic"))
    s.particle = T + side
    return s

@recipe("antimatter_tank")
def _(n): return tank(n, "antimatter_tank_side", "antimatter_tank_top", Mat(RAMPS["gunmetal"], "metal"), "purple_glow")
@recipe("cryo_tank")
def _(n): return tank(n, "cryo_tank_side", "cryo_tank_top", STEEL_W, "cyan_glow")
@recipe("gas_tank_closed", "gas_tank_open")
def _(n): return tank(n, "gas_tank_side", "gas_tank_top_" + ("open" if n.endswith("open") else "closed"), STEEL, "cyan_glow", glow_on=False)

@recipe("comlink")
def _(n):
    s = Spec(n); g = s.g
    g.cube("socle", (3, 0, 3), (13, 1.5, 13), DARKER)
    b = g.cube("boitier", (4, 1.5, 4), (12, 7, 12), DARK)
    b.decal("north", "lights", rect=(1, 1, 6, 1), colors=[RAMPS["green_glow"], RAMPS["cyan_glow"]], step=2)
    b.decal(["east", "west"], "vent", rect=(1, 2, -1, 2), dir="h", step=2)
    g.cube("mat", (7.4, 7, 7.4), (8.6, 14, 8.6), Mat(RAMPS["chrome"], "metal"))
    g.cube("parabole", (5, 9.5, 5), (11, 10, 11), STEEL_W)
    g.cube("cornet", (7, 10, 7), (9, 11.5, 9), DARK)
    g.cube("glow_balise", (7.5, 14, 7.5), (8.5, 15, 8.5), GLOWM("red_glow"))
    s.particle = T + "comlink"
    return s

@recipe("screen_relay")
def _(n):
    s = Spec(n); g = s.g
    g.cube("pieds", (3.5, 0, 4.5), (12.5, 1, 12.5), RUBBER)
    b = g.cube("boitier", (3, 1, 4), (13, 5, 13), DARK)
    b.decal("north", "lights", rect=(1, 1, 8, 1), colors=[RAMPS["green_glow"], RAMPS["green_glow"], RAMPS["amber_glow"]], step=2)
    b.decal("up", "vent", rect=(1, 1, 8, 7), dir="h", step=2)
    for i, x in enumerate((4, 11)):
        g.cube(f"antenne_{i}", (x, 5, 11), (x + 1, 12.5, 12), RUBBER, texkey="ant")
    s.particle = T + "screen_relay"
    return s

@recipe("meridian_computer")
def _(n):
    s = Spec(n); g = s.g
    g.cube("socle", (1, 0, 1), (15, 1, 15), DARKER)
    b = g.cube("tour", (2, 1, 5), (14, 14, 15), Mat(RAMPS["gunmetal"], "metal"))
    b.decal(["east", "west"], "vent", rect=(1, 2, -1, 6), dir="h", step=2)
    g.cube("bezel", (2.5, 4, 3.5), (13.5, 13.5, 5), DARKER)
    s.icon(T + "meridian_computer_front", (3.3, 4.8, 3.45), (12.7, 12.8, 3.45), uv=(2, 2, 14, 12), glow=True)
    k = g.cube("clavier", (3, 1, 1.5), (13, 2, 5), DARK)
    k.decal("up", "pixels", rect=(1, 1, 8, 2), rows=["k.k.k.k.", ".k.k.k.k"], palette={"k": RAMPS["steel_cool"][4]})
    g.cube("glow_bandeau", (3, 2.8, 3.5), (13, 3.2, 4.9), GLOWM("cyan_glow"), faces=("north",), shade=False)
    s.particle = T + "meridian_computer_side"
    return s

@recipe("toolkit")
def _(n):
    s = Spec(n); g = s.g
    R = Mat(RAMPS["red_paint"], "painted", wear=0.3, under=RAMPS["dark_metal"])
    c = g.cube("caisse", (3, 0, 5), (13, 5, 11), R)
    c.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("couvercle", (2.8, 5, 4.8), (13.2, 6.2, 11.2), R)
    g.cube("charniere", (3, 4.6, 10.9), (13, 5.4, 11.4), DARK)
    for i, x in enumerate((3.4, 11.6)):
        g.cube(f"loquet_{i}", (x, 3.5, 4.6), (x + 1, 5.6, 5), Mat(RAMPS["chrome"], "metal"), texkey="loq")
    g.cube("poignee_g", (5.5, 6.2, 7.5), (6.3, 8, 8.5), DARK)
    g.cube("poignee_d", (9.7, 6.2, 7.5), (10.5, 8, 8.5), DARK)
    g.cube("poignee", (5.5, 7.4, 7.5), (10.5, 8.2, 8.5), RUBBER)
    s.particle = T + "toolkit"
    return s

@recipe("camera")
def _(n):
    s = Spec(n); g = s.g
    g.cube("platine", (6, 6, 15.4), (10, 10, 16), DARK)
    g.cube("rotule", (7.2, 7.2, 13.5), (8.8, 8.8, 15.4), DARKER)
    b = g.cube("boitier", (5, 6, 6), (11, 10.5, 14), STEEL_W)
    b.decal(["east", "west"], "stripe", rect=(0, 1, 0, 1), ramp=RAMPS["blue_paint"])
    g.cube("visiere", (4.6, 10.5, 4.5), (11.4, 11.2, 13), STEEL_W)
    g.cube("bague", (5.8, 6.6, 5.2), (10.2, 10, 6), DARKER)
    g.cube("glow_objectif", (6.8, 7.4, 5), (9.2, 9.6, 5.2), GLOWM("cyan_glow"), faces=("north",))
    g.cube("glow_rec", (9.8, 9.6, 5.8), (10.4, 10.1, 6), GLOWM("red_glow"), faces=("north",))
    s.particle = T + "camera_body"
    return s

@recipe("safeline_anchor")
def _(n):
    s = Spec(n); g = s.g
    Y = Mat(RAMPS["hazard_yellow"], "painted", wear=0.35, under=RAMPS["dark_metal"])
    g.cube("platine", (3.5, 0, 3.5), (12.5, 1, 12.5), DARK).decal("up", "screws", rect=(0, 0, 9, 9))
    g.cube("pied_g", (5, 1, 7), (6.5, 4, 9), Y); g.cube("pied_d", (9.5, 1, 7), (11, 4, 9), Y)
    g.cube("arceau", (5, 4, 7), (11, 5.2, 9), Y)
    g.cube("anneau", (7.2, 5.2, 7.5), (8.8, 6.4, 8.5), Mat(RAMPS["chrome"], "metal"))
    s.particle = T + "safeline_anchor"
    return s



def to_vertical(j):
    """Tourne un modèle « avant au nord » pour qu'il regarde vers le haut (modèles *_vertical)."""
    ren = {"north": "up", "up": "south", "south": "down", "down": "north", "east": "east", "west": "west"}
    for e in j["elements"]:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        e["from"], e["to"] = [x0, 16 - z1, y0], [x1, 16 - z0, y1]
        if "rotation" in e:
            r = e["rotation"]; ox, oy, oz = r["origin"]; r["origin"] = [ox, 16 - oz, oy]
            if r["axis"] != "x": r["axis"] = {"y": "z", "z": "y"}[r["axis"]]; r["angle"] = -r["angle"] if r["axis"] == "y" else r["angle"]
        f2 = {}
        for f, d in e["faces"].items():
            d = dict(d)
            if f in ("east", "west"): d["rotation"] = 90 if f == "east" else 270
            f2[ren[f]] = d
        e["faces"] = f2
    return j

def vent(n, front, closed, grille=False):
    s = Spec(n); g = s.g
    side = Mat(RAMPS["steel_cool"], "metal", name="coque")
    # coque pleine avec une niche à l'avant
    g.cube("fond", (0, 0, 3), (16, 16, 16), side, faces=("south", "east", "west", "up", "down"))
    g.cube("cadre_h", (0, 13, 0), (16, 16, 3), DARK, faces=("north", "east", "west", "up", "down")).decal("north", "screws", rect=(0, 0, 16, 3))
    g.cube("cadre_b", (0, 0, 0), (16, 3, 3), DARK, faces=("north", "east", "west", "up", "down")).decal("north", "screws", rect=(0, 0, 16, 3))
    g.cube("cadre_g", (0, 3, 0), (3, 13, 3), DARK, faces=("north", "east", "west"))
    g.cube("cadre_d", (13, 3, 0), (16, 13, 3), DARK, faces=("north", "east", "west"))
    g.cube("niche", (3, 3, 2.9), (13, 13, 3), DARKER, faces=("north",))
    if grille:
        g.cube("grille", (3, 3, 1.6), (13, 13, 2), Mat(RAMPS["gunmetal"], "metal"), faces=("north", "south")).decal("north", "grill", rect=(0, 0, 10, 10))
        if closed:
            g.cube("volet", (3, 3, 0.8), (13, 13, 1.4), Mat(RAMPS["red_paint"], "painted", wear=0.3, under=RAMPS["dark_metal"])).decal("north", "hazard", rect=(0, 0, 10, 2), **HAZ)
    elif closed:
        g.cube("volet", (3, 3, 1.6), (13, 13, 2.4), Mat(RAMPS["steel_warm"], "metal")).decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    else:
        for i in range(4):
            y = 4 + i * 2.5
            g.cube(f"lame_{i}", (3, y, 1), (13, y + 0.6, 2.8), Mat(RAMPS["gunmetal"], "metal", seams=False), rotation=(-22.5, 0, 0), origin=(8, y + 0.3, 1.9), texkey="lame")
    s.particle = T + "vent_side"
    return s

@recipe("vent", "vent_closed", "vent_vertical", "vent_vertical_closed")
def _(n):
    s = vent(n, "vent_front", n.endswith("closed"))
    if "vertical" in n: s.post = to_vertical
    return s

@recipe("transfer_grille", "transfer_grille_closed", "transfer_grille_vertical", "transfer_grille_vertical_closed")
def _(n):
    s = vent(n, "transfer_grille_front", n.endswith("closed"), grille=True)
    if "vertical" in n: s.post = to_vertical
    return s

@recipe("hull_patch")
def _(n):
    s = Spec(n); g = s.g
    H = Mat(RAMPS["steel_warm"], "painted", wear=0.4, under=RAMPS["rust"])
    c = g.cube("bloc", (0, 0, 0), (16, 16, 16), H)
    c.decal("all", "panel", rect=(1, 1, -1, -1), inset=False, screws=True)
    c.decal("all", "cracks", n=2)
    for f, (a, b) in {"north": ((5, 5, -0.5), (11, 11, 0)), "south": ((5, 5, 16), (11, 11, 16.5)), "east": ((16, 5, 5), (16.5, 11, 11)),
                      "west": ((-0.5, 5, 5), (0, 11, 11)), "up": ((5, 16, 5), (11, 16.5, 11)), "down": ((5, -0.5, 5), (11, 0, 11))}.items():
        p = g.cube("rustine_" + f, a, b, Mat(RAMPS["orange_paint"], "painted", wear=0.5, under=RAMPS["dark_metal"]), texkey="rustine")
        p.decal("all", "screws", rect=(0, 0, 6, 6))
    s.particle = T + "hull_patch"
    return s

@recipe("biowaste")
def _(n):
    s = Spec(n); g = s.g
    G = Mat(RAMPS["olive_drab"], "painted", wear=0.35, under=RAMPS["dark_metal"])
    g.cube("socle", (1, 0, 1), (15, 1, 15), DARKER)
    b = g.cube("cuve", (1.5, 1, 1.5), (14.5, 13, 14.5), G)
    b.decal("sides", "hazard", rect=(0, 9, 13, 2), **HAZ)
    for i, y in enumerate((3, 9)):
        g.cube(f"cercle_{i}", (1.2, y, 1.2), (14.8, y + 1, 14.8), DARK, texkey="cercle")
    g.cube("couvercle", (1, 13, 1), (15, 14.5, 15), DARK)
    g.cube("trappe", (4, 14.5, 4), (12, 15, 12), G).decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    g.cube("poignee", (7, 15, 6), (9, 16, 10), RUBBER)
    s.particle = T + "biowaste"
    return s


@recipe("helm")
def _(n):
    """Poste de pilotage : socle, pupitre incliné à double écran, manette des gaz et volant de cap."""
    s = Spec(n); g = s.g
    g.cube("socle", (1, 0, 1), (15, 1.5, 15), DARKER).decal("north", "hazard", rect=(0, 0, 14, 1.5), **HAZ)
    b = g.cube("pied", (3, 1.5, 6), (13, 9, 14), DARK)
    b.decal(["east", "west"], "vent", rect=(2, 2, -2, 3), dir="h", step=2)
    top = g.cube("pupitre", (1.5, 9, 3), (14.5, 10.5, 15), STEEL, rotation=(-22.5, 0, 0), origin=(8, 9, 9))
    for i, (x0, x1) in enumerate(((2.5, 7.6), (8.4, 13.5))):
        c = g.cube(f"cadre_{i}", (x0, 10.5, 5.5), (x1, 10.9, 12.5), DARKER, faces=("up",), rotation=(-22.5, 0, 0), origin=(8, 9, 9), texkey="cadre")
        g.cube(f"glow_ecran_{i}", (x0 + 0.4, 10.9, 6), (x1 - 0.4, 11.0, 12), Mat(RAMPS["cyan_glow"], "emissive"), faces=("up",), rotation=(-22.5, 0, 0), origin=(8, 9, 9), texkey="ecran", shade=False)
    g.cube("rebord", (1.5, 9, 2.4), (14.5, 11.5, 3.2), DARK)
    # manette des gaz
    g.cube("glissiere", (11.5, 11.2, 3.4), (13.5, 11.8, 6.5), DARKER)
    g.cube("manette", (12, 11.8, 4.2), (13, 14, 5.2), Mat(RAMPS["red_paint"], "plastic"))
    # volant de cap
    g.cube("axe", (7.5, 11.3, 2.6), (8.5, 12.3, 4), DARK)
    g.cube("volant_h", (5, 13.4, 2.2), (11, 14.2, 3.0), RUBBER)
    g.cube("volant_b", (5, 10.6, 2.2), (11, 11.4, 3.0), RUBBER)
    g.cube("volant_g", (4.2, 10.6, 2.2), (5, 14.2, 3.0), RUBBER)
    g.cube("volant_d", (11, 10.6, 2.2), (11.8, 14.2, 3.0), RUBBER)
    g.cube("glow_voyant", (3, 11.5, 2.3), (4, 12.1, 2.5), GLOWM("green_glow"), faces=("north",))
    s.particle = T + "machine_side"
    return s

# ---------------------------------------------------------------- labo et sécurité (refonte 2)
@recipe("microscope", "microscope_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    W = STEEL_W
    g.cube("socle", (3, 0, 3), (13, 1.5, 13), W).decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("pied", (3.5, 0, 3.5), (12.5, 0.4, 12.5), RUBBER)
    g.cube("bras", (9, 1.5, 7), (11.5, 11, 10), W)
    g.cube("bras_dos", (9.5, 4, 10), (11, 10, 11), DARK)
    g.cube("molette_g", (8.2, 4, 7.6), (9, 5.6, 9.4), DARKER, texkey="molette")
    g.cube("molette_d", (11.5, 4, 7.6), (12.3, 5.6, 9.4), DARKER, texkey="molette")
    g.cube("platine", (4.5, 5.5, 5), (11, 6.3, 11), DARK).decal("up", "screws", rect=(1, 1, -1, -1))
    g.cube("lame", (6, 6.3, 6.5), (9, 6.5, 9.5), GLASS)
    g.cube("glow_lumiere" if on else "lumiere", (6.8, 1.5, 7.3), (8.2, 2.2, 8.7), GLOWM("cyan_glow") if on else DARKER)
    g.cube("revolver", (6, 8.2, 6.5), (9.5, 9.2, 10), DARK)
    for i, (x, z) in enumerate(((6.4, 6.8), (7.9, 6.8), (7.1, 8.4))):
        g.cube(f"objectif_{i}", (x, 6.9, z), (x + 1, 8.2, z + 1), Mat(RAMPS["chrome"], "metal", seams=False), texkey="objectif")
    g.cube("tube", (7, 9.2, 7.5), (9, 13, 9.5), W, rotation=(-22.5, 0, 0), origin=(8, 9.2, 8.5))
    g.cube("oculaire", (7.3, 12.8, 6.4), (8.7, 14.6, 7.8), DARKER, rotation=(-22.5, 0, 0), origin=(8, 9.2, 8.5))
    g.cube("glow_ecran" if on else "ecran", (4, 0.3, 2.85), (6.5, 1.2, 3), GLOWM("green_glow") if on else DARKER, faces=("north",))
    s.particle = T + "lab_side"
    return s

def gate(n, upper, alert):
    s = Spec(n); g = s.g
    PANEL = Mat(RAMPS["white_plastic"], "plastic", name="panneau")
    led = GLOWM("red_glow" if alert else "green_glow")
    for side, (x0, x1) in (("g", (0, 2.6)), ("d", (13.4, 16))):
        p = g.cube(f"colonne_{side}", (x0, 0, 4), (x1, 16, 12), PANEL, texkey="colonne")
        p.decal(["north", "south"], "stripe", rect=(0, 6, -1, 1), tone=3)
        ix = x1 if side == "g" else x0
        g.cube(f"face_{side}", (min(ix, ix + (0.3 if side == "g" else -0.3)), 0.5 if not upper else 0, 5), (max(ix, ix + (0.3 if side == "g" else -0.3)), 16, 11), DARKER, texkey="face")
        g.cube(f"glow_bande_{side}", (min(ix, ix + (0.35 if side == "g" else -0.35)), 2 if not upper else 0, 7.6), (max(ix, ix + (0.35 if side == "g" else -0.35)), 16 if upper else 16, 8.4), led, texkey="bande")
        if not upper:
            g.cube(f"pied_{side}", (x0 - (0.3 if side == "g" else 0), 0, 3.4), (x1 + (0.3 if side == "d" else 0), 1, 12.6), DARK, texkey="pied")
            g.cube(f"pied_haz_{side}", (x0, 1, 3.6), (x1, 1.6, 12.4), DARKER, texkey="pied_haz").decal(["north", "south"], "hazard", rect=(0, 0, -1, -1), **HAZ)
    if upper:
        top = g.cube("linteau", (0, 12.5, 3.5), (16, 16, 12.5), PANEL)
        top.decal(["north", "south"], "panel", rect=(1, 0, -1, -1), inset=True, screws=True)
        g.cube("dessous", (2.6, 12.2, 5), (13.4, 12.5, 11), DARKER)
        for z in (3.2, 12.5):
            g.cube(f"glow_voyant_{z}", (5, 14, z), (11, 15, z + 0.3), led, texkey="voyant")
        g.cube("capteur", (6, 11.6, 7), (10, 12.2, 9), DARK).decal("down", "grill", rect=(0, 0, -1, -1))
    s.particle = T + "security_gate_panel"
    return s

@recipe("security_gate_lower_idle", "security_gate_lower_alert", "security_gate_upper_idle", "security_gate_upper_alert")
def _(n):
    return gate(n, "upper" in n, n.endswith("alert"))

def autopsy(n, part, occupied):
    s = Spec(n); g = s.g
    INOX = Mat(RAMPS["chrome"], "metal", seams=False, name="inox")
    SHEET = Mat(RAMPS["white_plastic"], "fabric", name="drap") if "fabric" in dir() else Mat(RAMPS["ivory"], "plastic", name="drap")
    plateau = g.cube("plateau", (0, 12, 0), (16, 14, 16), INOX)
    plateau.decal("up", "grill", rect=(3, 3, -3, -3)) if part == "single" else None
    # rebords (gouttière) selon la partie
    g.cube("rebord_g", (0, 14, 0), (1, 15, 16), INOX, texkey="rebord")
    g.cube("rebord_d", (15, 14, 0), (16, 15, 16), INOX, texkey="rebord")
    if part in ("head", "single"): g.cube("rebord_n", (1, 14, 0), (15, 15, 1), INOX, texkey="rebord")
    if part in ("foot", "single"): g.cube("rebord_s", (1, 14, 15), (15, 15, 16), INOX, texkey="rebord")
    for i, x in enumerate((4, 11.5)):
        g.cube(f"rainure_{i}", (x, 13.95, 1), (x + 0.5, 14.05, 15), DARKER, faces=("up",), texkey="rainure")
    # colonne hydraulique et piétement
    g.cube("colonne", (6, 1, 5), (10, 12, 9), DARK)
    g.cube("verin", (6.6, 6, 5.6), (9.4, 12, 8.4), Mat(RAMPS["chrome"], "metal", seams=False), texkey="verin")
    g.cube("pietement", (3, 0, 2), (13, 1, 12), DARKER).decal("sides", "hazard", rect=(0, 0, -1, -1), **HAZ)
    if part == "head":
        g.cube("appui_tete", (5, 14, 2), (11, 14.8, 5), RUBBER)
        g.cube("traverse", (7, 4, 8), (9, 6, 16), DARK)
        g.cube("bras_lampe", (14.5, 15, 1), (15.5, 21, 2), DARK)
        g.cube("glow_lampe", (12, 20.4, 1), (15.5, 21.2, 4.5), GLOWM("cyan_glow"))
    elif part == "foot":
        g.cube("bonde", (7, 13.4, 13), (9, 14.2, 15), DARKER)
        g.cube("bec", (6.5, 8, 15.5), (9.5, 12, 17), DARK)
        g.cube("traverse", (7, 4, 0), (9, 6, 8), DARK)
        g.cube("plateau_outils", (12, 9, 2), (16.5, 9.6, 10), INOX)
        for i, z in enumerate((3, 5, 7)):
            g.cube(f"outil_{i}", (13, 9.6, z), (15.5, 9.9, z + 0.6), Mat(RAMPS["chrome"], "metal", seams=False), texkey="outil")
    if occupied:
        if part == "head":
            g.cube("drap_tete", (5, 14, 3), (11, 17.5, 8), SHEET, texkey="drap")
            g.cube("drap_buste", (3.5, 14, 8), (12.5, 16.8, 16), SHEET, texkey="drap")
        elif part == "foot":
            g.cube("drap_bassin", (4, 14, 0), (12, 16.5, 6), SHEET, texkey="drap")
            g.cube("drap_jambes", (4.5, 14, 6), (11.5, 16, 13), SHEET, texkey="drap")
            g.cube("drap_pieds", (5, 16, 10), (11, 17, 13), SHEET, texkey="drap")
    s.particle = T + "autopsy_steel"
    return s

@recipe("autopsy_table", "autopsy_table_head", "autopsy_table_foot", "autopsy_table_head_occupied", "autopsy_table_foot_occupied", "autopsy_table_occupied")
def _(n):
    part = "head" if "head" in n else "foot" if "foot" in n else "single"
    return autopsy(n, part, n.endswith("occupied"))

# ---------------------------------------------------------------- machines v3 (refaites de zéro)
WHITE3 = Mat(RAMPS["white_plastic"], "plastic", name="blanc3")

def machine3(name, label, accent, glow="cyan_glow", port_in=True, port_up=False, top=None, side=None):
    """Machine 1 bloc, silhouette étagée : socle à patins, caisson acier, étage supérieur blanc en retrait,
    pupitre incliné à écran peint, flanc ouest câblé, flanc est équipé, sommet propre à chaque machine."""
    s = Spec(name); g = s.g
    A = accent_mat(accent); G = GLOWM(glow)
    # socle et patins
    g.cube("socle", (0.5, 0, 0.5), (15.5, 1.5, 15.5), DARKER).decal("north", "hazard", rect=(0, 0, 15, 1.5), **HAZ)
    for i, (x, z) in enumerate(((0, 0), (13, 0), (0, 13), (13, 13))):
        g.cube(f"patin_{i}", (x, 0, z), (x + 3, 1, z + 3), RUBBER, texkey="patin")
    g.cube("plinthe", (1, 1.5, 1.5), (15, 2.5, 15.5), DARK)
    # caisson bas
    low = g.cube("caisson", (1.5, 2.5, 2), (14.5, 9, 15), STEEL)
    low.decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    low.decal("north", "vent", rect=(2, 0, -2, 2), dir="h", step=2)
    g.cube("glow_ligne_bas", (1.4, 8.6, 1.9), (14.6, 8.9, 2), G, faces=("north",), shade=False)
    # étage haut, en retrait de 1 px, blanc à bande d'accent
    up = g.cube("etage", (2, 9, 4), (14, 13.5, 15), WHITE3)
    up.decal(["east", "west"], "stripe", rect=(0, 1, 13, 1), ramp=RAMPS[accent])
    up.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("corniche", (1.5, 13.5, 3.5), (14.5, 14.5, 15.5), DARK)
    for i, x in enumerate((1.2, 13.8)):
        g.cube(f"montant_{i}", (x, 2.5, 13.5), (x + 1, 14.5, 15.5), DARK, texkey="montant3")
        g.cube(f"glow_montant_{i}", (x + .35, 4, 15.5), (x + .65, 13, 15.6), G, faces=("south",), shade=False, texkey="gm3")
    # pupitre incliné : écran peint avec le sigle de la machine, touches, voyants
    tilt = dict(rotation=(-22.5, 0, 0), origin=(8, 7, 3))
    g.cube("pupitre", (2, 6.6, 0.6), (14, 8, 4.2), DARK, **tilt)
    sc = g.cube("glow_ecran", (3, 8, 1.4), (10.5, 8.1, 3.8), G, faces=("up",), shade=False, **tilt)
    sc.decal("up", "screen", rect=(0, 0, 7, 2), glow_ramp=RAMPS[glow], content="bars", bezel=False)
    # enseigne lumineuse : sigle de la machine sur la face avant de l'étage
    g.cube("enseigne_cadre", (2.1, 8.6, 3.6), (13.9, 14.2, 4), DARKER, faces=("north", "east", "west", "up", "down"))
    en = g.cube("glow_enseigne", (2.5, 9, 3.55), (13.5, 14, 3.6), G, faces=("north",), shade=False)
    en.decal("north", "fill", rect=(0, 0, 11, 5), ramp=RAMPS["dark_metal"])
    en.decal("north", "text", rect=((11 - 4 * len(label) + 1) // 2, 0, 11, 5), text=label, color=RAMPS[glow][4], glow=True)
    k = g.cube("touches", (11, 8, 1.4), (13.2, 8.3, 3.8), DARKER, faces=("up", "north", "east", "west"), **tilt)
    k.decal("up", "lights", rect=(0, 0, 2, 2), colors=[RAMPS["green_glow"], RAMPS["amber_glow"]], step=1)
    g.cube("filet", (2, 6.3, 0.5), (14, 6.6, 1.3), A)
    # flanc ouest : gaine de câbles
    g.pipe("gaine", [(0.9, 3, 4), (0.9, 11, 4), (0.9, 11, 12)], 1.0, RUBBER)
    for i, z in enumerate((6, 10)):
        g.cube(f"attache_{i}", (0.4, 10.4, z), (1.6, 11.6, z + .8), DARK, texkey="attache")
    # flanc est
    if side == "gauge":
        c = g.cube("manometre", (14.5, 4, 5), (15.8, 8, 9), DARK); c.decal("east", "gauge", rect=(0, 0, 4, 4), ramp=RAMPS["amber_glow"])
        g.cube("vanne", (14.5, 4.5, 10.5), (16, 6.5, 12.5), A)
    elif side == "pipes":
        for i, y in enumerate((4, 6.5)):
            g.cube(f"tuyau_{i}", (14.6, y, 3), (15.9, y + 1.3, 14), COPPER, texkey="tuyau3")
            g.cube(f"collier_{i}", (14.4, y - .3, 7), (16.1, y + 1.6, 8), DARK, texkey="collier3")
    elif side == "tank":
        g.cylinder("bouteille", (15, 6, 8.5), 1.8, 6, A, axis="y", segments=4)
        g.cube("bouteille_tete", (14.5, 9, 8), (15.6, 9.8, 9), DARK)
    # ports d'origine (raccords des réseaux)
    if port_in:
        b = g.cube("port_entree", (4, 4, 15), (12, 12, 16), DARKER, faces=("south",))
        b.decal("south", "panel", rect=(0, 0, 8, 8), inset=True, screws=True)
        g.cube("bague_entree", (5, 5, 15.5), (11, 11, 16.25), Mat(RAMPS["blue_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]), faces=("south", "east", "west", "up", "down"))
        g.cube("trou_entree", (6, 6, 16.25), (10, 10, 16.3), Mat(RAMPS["rubber"], "flat"), faces=("south",))
    if port_up:
        g.cube("bague_sortie", (5, 14.5, 7), (11, 16, 13), Mat(RAMPS["orange_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]))
        g.cube("trou_sortie", (6, 16, 8), (10, 16.05, 12), Mat(RAMPS["rubber"], "flat"), faces=("up",))
    # sommet propre à chaque machine
    if top == "pistons":
        for i, x in enumerate((2.5, 11.5)):
            g.cylinder(f"piston_{i}", (x + 1, 15.5, 10), 1.4, 2, Mat(RAMPS["chrome"], "metal", seams=False), axis="y", segments=4)
            g.cube(f"piston_tete_{i}", (x, 16.5, 9), (x + 2, 17.2, 11), A, texkey="ptete")
        g.cube("glow_temoin", (7, 14.5, 4.2), (9, 15.2, 5), G)
    elif top == "fins":
        for i in range(6):
            g.cube(f"ailette_{i}", (3, 14.5, 5 + i * 1.7), (13, 16.5, 5.6 + i * 1.7), Mat(RAMPS["chrome"], "metal", seams=False), texkey="ailette")
        g.cube("glow_givre", (3.5, 14.5, 4.4), (12.5, 15, 4.6), G, faces=("north",), shade=False)
        g.cube("barre_ailettes", (2.5, 15, 4.5), (3, 16, 14.5), A); g.cube("barre_ailettes2", (13, 15, 4.5), (13.5, 16, 14.5), A)
    elif top == "bottles":
        for i, x in enumerate((3.2, 6.7, 10.2)):
            g.cylinder(f"bouteille_{i}", (x + 1.3, 15.6, 11.5), 1.3, 2.2, Mat(RAMPS[accent], "painted", wear=0.25, under=RAMPS["dark_metal"]), axis="y", segments=4)
            g.cube(f"robinet_{i}", (x + .9, 16.7, 11.1), (x + 1.7, 17.3, 11.9), Mat(RAMPS["brass"], "metal", seams=False), texkey="robinet")
        g.cube("bras", (4, 14.5, 6), (12, 15.3, 7), DARK); g.cube("buse", (7.5, 14.6, 5), (8.5, 15.6, 6.2), Mat(RAMPS["chrome"], "metal", seams=False))
        g.cube("glow_buse", (7.6, 14.5, 5.1), (8.4, 14.6, 5.9), G, faces=("down",))
    elif top == "reel":
        g.cylinder("enrouleur", (8, 15.6, 9.5), 3, 2, DARK, axis="x", segments=4)
        g.cylinder("tuyau_enroule", (8, 15.6, 9.5), 3.3, 1.6, Mat(RAMPS[accent], "rubber"), axis="x", segments=4)
        for i, x in enumerate((3.5, 12)):
            g.cube(f"flasque_{i}", (x, 14.5, 6.5), (x + .6, 17, 12.5), DARK, texkey="flasque")
        g.cube("glow_temoin", (2.5, 14.5, 5), (4, 15.1, 5.6), G)
    elif top == "vessel":
        g.cube("cuve_base", (3.5, 14.5, 5.5), (12.5, 15.5, 14.5), DARK)
        g.cube("cuve", (4.5, 15.5, 6.5), (11.5, 18.5, 13.5), A).decal(["north", "east", "west", "south"], "hazard", rect=(0, 2, 7, 1), **HAZ)
        g.cube("cuve_dome", (5.5, 18.5, 7.5), (10.5, 19.5, 12.5), DARK)
        g.cube("glow_hublot", (6.5, 16, 6.4), (9.5, 18, 6.5), GLOWM("amber_glow"), faces=("north",), shade=False)
        g.cube("soupape", (7.5, 19.5, 9.5), (8.5, 20.5, 10.5), Mat(RAMPS["brass"], "metal", seams=False))
    elif top == "rotor":
        g.cylinder("couvercle", (8, 15, 9.5), 5, 1, DARK, axis="y", segments=4)
        g.cube("hublot", (5, 15.5, 6.5), (11, 15.6, 12.5), GLASS, faces=("up",))
        g.cube("glow_rotor_a", (5.5, 15.4, 9.2), (10.5, 15.5, 9.8), GLOWM("amber_glow"), faces=("up",), shade=False)
        g.cube("glow_rotor_b", (7.7, 15.4, 7), (8.3, 15.5, 12), GLOWM("amber_glow"), faces=("up",), shade=False)
        g.cube("charniere", (7, 15.5, 14), (9, 16.3, 15), A)
    s.particle = T + "machine_side"
    return s

@recipe("compressor")
def _(n): return machine3(n, "O2", "orange_paint", port_up=True, top="pistons", side="pipes")
@recipe("condenser")
def _(n): return machine3(n, "H2O", "blue_paint", top="fins", side="tank")
@recipe("bottler")
def _(n): return machine3(n, "GAZ", "teal_paint", glow="green_glow", top="bottles", side="gauge")
@recipe("lifepack_compressor")
def _(n): return machine3(n, "LP", "green_paint", glow="green_glow", top="reel", side="pipes")
@recipe("ergol_catalyst")
def _(n): return machine3(n, "ERG", "red_paint", glow="amber_glow", port_in=False, top="vessel", side="tank")
@recipe("centrifuge")
def _(n): return machine3(n, "CTF", "hazard_yellow", glow="amber_glow", port_in=False, top="rotor", side="gauge")

# ---------------------------------------------------------------- cuves et radiateurs v3 (refaits de zéro)
def tank3(n, label, shell, accent, glow_ramp, glow_on=True, open_=None):
    """Cuve sous pression dans sa cage : jupe étagée, fût à frettes, calottes en paliers, tube de niveau lumineux,
    étiquette, volant de vanne et tuyauterie sur le dôme."""
    s = Spec(n); g = s.g
    A = accent_mat(accent)
    g.cube("socle", (0.5, 0, 0.5), (15.5, 1, 15.5), DARKER).decal("north", "hazard", rect=(0, 0, 15, 1), **HAZ)
    g.cylinder("jupe", (8, 2, 8), 6.4, 2, DARK, axis="y", segments=4)
    g.cylinder("fut", (8, 8.5, 8), 5.6, 11, shell, axis="y", segments=4)
    for i, y in enumerate((4.2, 8.5, 12.8)):
        g.cylinder(f"frette_{i}", (8, y, 8), 5.95, 0.8, A if i == 1 else DARK, axis="y", segments=4)
    g.cylinder("calotte_1", (8, 14.6, 8), 4.6, 1.2, shell, axis="y", segments=4)
    g.cylinder("calotte_2", (8, 15.6, 8), 3.2, 0.8, shell, axis="y", segments=4)
    # cage : quatre montants fins et traverses hautes et basses
    for i, (x, z) in enumerate(((1, 1), (14, 1), (1, 14), (14, 14))):
        g.cube(f"cage_{i}", (x, 1, z), (x + 1, 15, z + 1), DARKER, texkey="cage3")
    for i, (f, t) in enumerate((((1, 14.2, 1), (15, 15, 2)), ((1, 14.2, 14), (15, 15, 15)), ((1, 14.2, 2), (2, 15, 14)), ((14, 14.2, 2), (15, 15, 14)))):
        g.cube(f"traverse_{i}", f, t, DARK, texkey="trav_ns" if i < 2 else "trav_ew")
    # tube de niveau à l'avant (le fluide brille), étiquette au-dessus
    g.cube("tube_cadre", (6.8, 3.5, 2.1), (9.2, 12.5, 2.7), DARKER)
    lvl = 0.75 if glow_on else 0.0
    g.cube("tube_verre", (7.2, 4, 1.9), (8.8, 12, 2.1), GLASS, faces=("north",))
    if lvl > 0:
        g.cube("glow_niveau", (7.4, 4.2, 1.85), (8.6, 4.2 + 7.6 * lvl, 1.9), GLOWM(glow_ramp), faces=("north",), shade=False)
    et = g.cube("etiquette", (3.4, 9.2, 2.5), (6.4, 12.2, 2.7), Mat(RAMPS["white_plastic"], "plastic"), faces=("north",))
    et.decal("north", "text", rect=(0, 1, 3, 1), text=label[:1], color=RAMPS[accent][1])
    g.cube("glow_temoin", (10, 10.8, 2.4), (11, 11.8, 2.6), GLOWM("green_glow" if glow_on else "red_glow"), faces=("north",), shade=False)
    # dôme : bride, conduite coudée, volant
    g.cube("bride", (6.5, 16, 6.5), (9.5, 16.6, 9.5), DARK)
    g.pipe("conduite", [(8, 16.6, 8), (8, 17.6, 8), (8, 17.6, 12.5)], 1.0, COPPER)
    g.cube("volant_axe", (7.6, 17.6, 7.6), (8.4, 18.4, 8.4), DARK)
    wheel = Mat(RAMPS["red_paint" if open_ is not False else "green_paint"], "plastic")
    g.cube("volant_x", (6.2, 18.4, 7.6), (9.8, 18.9, 8.4), wheel, rotation=(0, 45 if open_ else 0, 0), origin=(8, 18.6, 8))
    g.cube("volant_z", (7.6, 18.4, 6.2), (8.4, 18.9, 9.8), wheel, rotation=(0, 45 if open_ else 0, 0), origin=(8, 18.6, 8))
    s.particle = T + "machine_side"
    return s

@recipe("antimatter_tank")
def _(n): return tank3(n, "M", Mat(RAMPS["gunmetal"], "metal"), "deep_purple", "purple_glow")
@recipe("cryo_tank")
def _(n): return tank3(n, "C", STEEL_W, "blue_paint", "cyan_glow")
@recipe("gas_tank_closed", "gas_tank_open")
def _(n): return tank3(n, "G", STEEL, "teal_paint", "cyan_glow", glow_on=n.endswith("open"), open_=n.endswith("open"))

def radiator3(n, hot, on):
    """Radiateur mural : caisson, lames inclinées, bandeau d'affichage, collecteurs et vannes colorées."""
    s = Spec(n); g = s.g
    acc = Mat(RAMPS["orange_paint" if hot else "blue_paint"], "painted", wear=0.1, under=RAMPS["steel_cool"])
    glow = "amber_glow" if hot else "cyan_glow"
    g.cube("dos", (0.5, 0.5, 15), (15.5, 15, 16), DARK).decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    g.cube("caisson_h", (1, 12, 11), (15, 14.5, 15), STEEL_W)
    g.cube("caisson_b", (1, 1, 11), (15, 3, 15), STEEL_W)
    for i, x in enumerate((1, 14)):
        g.cube(f"joue_{i}", (x, 3, 11), (x + 1, 12, 15), STEEL_W, texkey="joue_rad")
    # cœur chauffant/refroidissant visible derrière les lames
    core = g.cube("glow_coeur" if on else "coeur", (2, 3, 13.5), (14, 12, 14), GLOWM(glow) if on else DARKER, faces=("north",), shade=False)
    for i in range(5):
        y = 3.8 + i * 1.7
        g.cube(f"lame_{i}", (2, y, 11.8), (14, y + 0.4, 13.2), Mat(RAMPS["chrome"], "metal", seams=False), texkey="lame", rotation=(-22.5, 0, 0), origin=(8, y + .25, 12.5))
    bd = g.cube("bandeau", (3, 12.4, 10.8), (13, 14.1, 11), DARKER, faces=("north",))
    sc = g.cube("glow_affichage" if on else "affichage", (4, 12.7, 10.75), (9, 13.8, 10.8), GLOWM(glow) if on else DARKER, faces=("north",), shade=False)
    if on: sc.decal("north", "screen", rect=(0, 0, 5, 1), glow_ramp=RAMPS[glow], content="bars", bezel=False)
    g.cube("glow_voyant" if on else "voyant", (11, 12.9, 10.7), (12, 13.6, 10.8), GLOWM("green_glow") if on else DARKER, faces=("north",))
    g.cube("filet", (1, 11.8, 10.9), (15, 12.1, 11), acc, faces=("north",))
    # collecteurs et vannes
    for i, (x, col) in enumerate(((3, "red_paint"), (11.5, "blue_paint"))):
        g.cube(f"collecteur_{i}", (x, 0, 12), (x + 1.5, 1, 14), COPPER, texkey="coll")
        g.cube(f"vanne_{i}", (x - .2, 0.2, 11.2), (x + 1.7, 0.9, 12), Mat(RAMPS[col], "plastic"), texkey="vanne_" + col)
    s.particle = T + ("heater_side" if hot else "cooler_side")
    return s

@recipe("heater", "heater_on")
def _(n): return radiator3(n, True, n.endswith("_on"))
@recipe("cooler", "cooler_on")
def _(n): return radiator3(n, False, n.endswith("_on"))

# ---------------------------------------------------------------- dépressuriseur et convertisseur v3
@recipe("depressurizer_off", "depressurizer_on")
def _(n):
    """Dépressuriseur d'urgence : caisson trapu à cerclage danger, turbine visible sous grille, conduits d'évacuation."""
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    R = GLOWM("red_glow")
    g.cube("socle", (0, 0, 0), (16, 1.5, 16), DARKER).decal("sides", "hazard", rect=(0, 0, 16, 1.5), **HAZ)
    body = g.cube("caisson", (1, 1.5, 1), (15, 12, 15), STEEL)
    body.decal(["east", "west", "south"], "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    g.cube("cerclage", (0.6, 10.5, 0.6), (15.4, 12, 15.4), Mat(RAMPS["hazard_yellow"], "painted", wear=0.3, under=RAMPS["dark_metal"]))
    g.cube("chapeau", (1.5, 12, 1.5), (14.5, 13, 14.5), DARK)
    # turbine : couronne + pales en croix (tournées de 22,5°) sous la grille
    g.cylinder("couronne", (8, 13.2, 8), 5.6, 0.6, DARKER, axis="y", segments=4)
    g.cube("glow_fond" if on else "fond", (3, 13.45, 3), (13, 13.5, 13), R if on else DARKER, faces=("up",), shade=False)
    for i, a in enumerate((22.5, -22.5)):
        g.cube(f"pale_{i}", (2.8, 13.5, 7.4), (13.2, 13.9, 8.6), Mat(RAMPS["chrome"], "metal", seams=False), rotation=(0, a, 0), origin=(8, 13.7, 8))
    g.cube("moyeu", (7, 13.5, 7), (9, 14.4, 9), DARK)
    for i in range(5):
        g.cube(f"grille_{i}", (2.5, 14.4, 3.2 + i * 2.3), (13.5, 14.8, 3.7 + i * 2.3), DARK, texkey="grille_dep")
    # façade : bouche d'évacuation, voyant, poignée de purge
    g.cube("bouche_cadre", (3, 3, 0.4), (13, 9.5, 1), DARKER)
    for i in range(4):
        g.cube(f"volet_{i}", (3.5, 3.6 + i * 1.5, 0.2), (12.5, 4.3 + i * 1.5, 0.8), DARK, texkey="volet_dep", rotation=(22.5, 0, 0), origin=(8, 3.9 + i * 1.5, 0.5))
    g.cube("glow_coeur" if on else "coeur", (3.5, 3.3, 0.95), (12.5, 9.2, 1), R if on else DARKER, faces=("north",), shade=False)
    g.cube("glow_voyant" if on else "voyant", (13.4, 9, 0.6), (14.4, 10, 1), R if on else DARKER)
    g.cube("purge", (1.6, 4, 0.2), (2.6, 8, 1), Mat(RAMPS["red_paint"], "plastic"))
    for i, x in enumerate((0, 15)):
        g.cube(f"conduit_{i}", (x, 4, 5), (x + 1, 9, 11), DARK, texkey="conduit_dep").decal("east" if x else "west", "vent", rect=(0, 0, 6, 5), dir="h", step=2)
    s.particle = T + "depressurizer_" + ("on" if on else "off")
    return s

@recipe("fe_converter")
def _(n):
    """Convertisseur d'énergie : armoire électrique jaune, porte vitrée sur barres de cuivre, cadrans, écran FE, sectionneur."""
    s = Spec(n); g = s.g
    Y = Mat(RAMPS["hazard_yellow"], "painted", wear=0.25, under=RAMPS["dark_metal"])
    g.cube("dos", (1, 0, 14), (15, 16, 16), DARKER)
    g.cube("socle", (1, 0, 6.5), (15, 1, 14), DARKER).decal("north", "hazard", rect=(0, 0, 14, 1), **HAZ)
    b = g.cube("armoire", (1.5, 1, 7.5), (14.5, 15, 14), Y)
    b.decal(["east", "west"], "vent", rect=(1, 2, -1, 4), dir="h", step=2)
    g.cube("porte", (2, 1.5, 7), (10.5, 14.5, 7.5), Y).decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("fond_barres", (3, 6, 6.95), (9.5, 13.5, 7), DARKER, faces=("north",))
    g.cube("grille_porte", (3, 6, 6.8), (9.5, 6.5, 7), DARK); g.cube("grille_porte2", (3, 13, 6.8), (9.5, 13.5, 7), DARK)
    for i, x in enumerate((3.8, 5.8, 7.8)):
        g.cube(f"barre_{i}", (x, 6.5, 6.85), (x + 0.8, 13, 6.95), COPPER, faces=("north",), texkey="barre_cu")
    g.cube("poignee", (9.2, 3.5, 6.5), (9.9, 5.5, 7), RUBBER)
    sc = g.cube("glow_ecran", (11, 11, 7.45), (14, 14, 7.5), GLOWM("amber_glow"), faces=("north",), shade=False)
    sc.decal("north", "text", rect=(0, 1, 3, 1), text="FE", color=RAMPS["amber_glow"][4], glow=True)
    for i, y in enumerate((6.5, 2.5)):
        c = g.cube(f"cadran_{i}", (11, y, 7.1), (14, y + 3, 7.5), DARKER, texkey="cadran_fe")
        c.decal("north", "gauge", rect=(0, 0, 3, 3), ramp=RAMPS["amber_glow"])
    g.cube("sectionneur", (14.5, 9, 9), (15.5, 12, 10), DARK)
    g.cube("sectionneur_levier", (15.2, 11.5, 9.2), (16, 13.5, 9.8), Mat(RAMPS["red_paint"], "plastic"))
    for i, x in enumerate((3, 6.5, 10)):
        g.pipe(f"cable_{i}", [(x + 1, 15, 11), (x + 1, 16, 11), (x + 1, 16, 15)], 1.2, RUBBER)
    s.particle = T + "fe_converter_side"
    return s

# ---------------------------------------------------------------- lot 3 (refaits de zéro, 14/12)
INOX = Mat(RAMPS["chrome"], "metal", seams=False, name="inox3")

@recipe("morgue")
def _(n):
    """Casier mortuaire : deux portes épaisses à levier, glissières, groupe froid à ailettes givrées, afficheur de température."""
    s = Spec(n); g = s.g
    g.cube("socle", (0, 0, 0), (16, 1.2, 16), DARKER).decal("north", "hazard", rect=(0, 0, 16, 1.2), **HAZ)
    body = g.cube("caisson", (0.5, 1.2, 1.5), (15.5, 13, 16), INOX)
    body.decal(["east", "west"], "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    for i, y in enumerate((1.8, 7.4)):
        g.cube(f"cadre_{i}", (1, y, 1.1), (15, y + 5.2, 1.5), DARK, texkey="cadre_m")
        d = g.cube(f"porte_{i}", (1.6, y + .4, 0.4), (14.4, y + 4.8, 1.1), INOX, texkey="porte_m")
        d.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
        g.cube(f"charniere_{i}a", (0.9, y + .8, 0.5), (1.6, y + 1.8, 1.2), DARK, texkey="charn")
        g.cube(f"charniere_{i}b", (0.9, y + 3.4, 0.5), (1.6, y + 4.4, 1.2), DARK, texkey="charn")
        g.cube(f"levier_{i}", (11.5, y + 1.6, -0.6), (12.3, y + 3.6, 0.4), RUBBER, texkey="levier_m")
        g.cube(f"levier_axe_{i}", (11.3, y + 2.2, 0), (12.5, y + 3, 0.4), DARK, texkey="levier_axe")
        e = g.cube(f"etiquette_{i}", (3, y + 3, 0.3), (7, y + 4.2, 0.4), Mat(RAMPS["white_plastic"], "plastic"), faces=("north",), texkey="etiq_m")
        e.decal("north", "text", rect=(0, 0, 4, 1), text="N", color=RAMPS["steel_cool"][1])
    # groupe froid
    g.cube("groupe", (1, 13, 3), (15, 15, 15.5), DARK).decal("north", "vent", rect=(1, 0, -1, 2), dir="v", step=2)
    for i in range(6):
        g.cube(f"ailette_{i}", (2 + i * 2.2, 15, 5), (2.6 + i * 2.2, 16, 14), INOX, texkey="ail_m")
    g.cube("givre", (1.5, 15, 4.5), (14.5, 15.2, 14.5), Mat(RAMPS["white_plastic"], "plastic", name="givre"), faces=("up",))
    sc = g.cube("glow_temp", (4, 13.4, 2.9), (12, 14.6, 3), GLOWM("cyan_glow"), faces=("north",), shade=False)
    sc.decal("north", "screen", rect=(0, 0, 8, 1), glow_ramp=RAMPS["cyan_glow"], content="bars", bezel=False)
    g.cube("glow_bandeau", (1, 12.8, 1.4), (15, 13, 1.5), GLOWM("cyan_glow"), faces=("north",), shade=False)
    s.particle = T + "morgue_side"
    return s

@recipe("meridian_computer")
def _(n):
    """Terminal A.T.L.A.S. : baie de calcul à colonnes de voyants, moniteur incliné sur bras, pupitre-clavier."""
    s = Spec(n); g = s.g
    G = GLOWM("cyan_glow")
    g.cube("socle", (0.5, 0, 0.5), (15.5, 1, 15.5), DARKER)
    rack = g.cube("baie", (1.5, 1, 10), (14.5, 15, 15.5), Mat(RAMPS["gunmetal"], "metal"))
    rack.decal(["east", "west"], "vent", rect=(1, 2, -1, 6), dir="h", step=2)
    for i, x in enumerate((2.5, 5, 7.5, 10, 12.5)):
        c = g.cube(f"glow_lames_{i}", (x, 2, 9.9), (x + 1.5, 14, 10), G, faces=("north",), shade=False, texkey="lames")
        c.decal("north", "lights", rect=(0, 0, 2, 12), colors=[RAMPS["cyan_glow"], RAMPS["green_glow"], RAMPS["amber_glow"]], step=2)
    g.cube("chapeau", (1, 15, 9.5), (15, 16, 16), DARK)
    # pupitre et clavier
    g.cube("pupitre", (2, 1, 1.5), (14, 6, 9.5), DARK).decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    tilt = dict(rotation=(-22.5, 0, 0), origin=(8, 6, 5))
    g.cube("plateau", (1.5, 6, 1), (14.5, 7, 9.5), Mat(RAMPS["white_plastic"], "plastic"), **tilt)
    k = g.cube("clavier", (3, 7, 1.8), (13, 7.4, 5), DARKER, faces=("up", "north", "east", "west"), **tilt)
    k.decal("up", "pixels", rect=(0, 0, 10, 3), rows=["k.k.k.k.k.", ".k.k.k.k.k", "k.kkkkkk.k"], palette={"k": RAMPS["steel_cool"][4]})
    g.cube("glow_pave", (10, 7, 5.6), (13, 7.1, 8), G, faces=("up",), shade=False, **tilt)
    # moniteur sur bras
    g.cube("bras", (7.4, 7, 7.5), (8.6, 10, 8.7), DARK)
    mon = dict(rotation=(22.5, 0, 0), origin=(8, 12, 7))
    g.cube("moniteur", (2, 9, 6.2), (14, 15.4, 7.6), DARKER, **mon)
    sc = g.cube("glow_ecran", (2.7, 9.6, 6.1), (13.3, 14.8, 6.2), G, faces=("north",), shade=False, **mon)
    sc.decal("north", "screen", rect=(0, 0, 11, 5), glow_ramp=RAMPS["cyan_glow"], content="text", bezel=False)
    g.cube("glow_bandeau", (2, 5.6, 1.4), (14, 5.9, 1.5), G, faces=("north",), shade=False)
    s.particle = T + "meridian_computer_side"
    return s

@recipe("comlink")
def _(n):
    """Liaison com : trépied, boîtier-batterie à jauge, mât télescopique, parabole orientée, balise clignotante."""
    s = Spec(n); g = s.g
    for i, a in enumerate((0, 45, 90, 135)):
        g.cube(f"pied_{i}", (1.5, 0, 7.4), (14.5, 0.8, 8.6), DARKER, rotation=(0, 45 if i % 2 else 0, 0), origin=(8, .4, 8), texkey="pied_c") if i < 2 else None
    g.cube("pied_c", (7.4, 0, 1.5), (8.6, 0.8, 14.5), DARKER, rotation=(0, 45, 0), origin=(8, .4, 8))
    g.cube("pied_d", (7.4, 0, 1.5), (8.6, 0.8, 14.5), DARKER)
    b = g.cube("boitier", (4, 0.8, 4.5), (12, 6.5, 11.5), Mat(RAMPS["orange_paint"], "painted", wear=0.3, under=RAMPS["dark_metal"]))
    b.decal(["east", "west"], "vent", rect=(1, 1, -1, 2), dir="h", step=2)
    g.cube("glow_jauge", (5, 2, 4.4), (11, 3, 4.5), GLOWM("green_glow"), faces=("north",), shade=False).decal("north", "screen", rect=(0, 0, 6, 1), glow_ramp=RAMPS["green_glow"], content="bars", bezel=False)
    g.cube("poignee", (6, 6.5, 7.5), (10, 7.3, 8.5), RUBBER)
    g.cube("mat", (7.5, 6.5, 9.5), (8.5, 15, 10.5), INOX)
    g.cube("mat_bague", (7.2, 10, 9.2), (8.8, 10.8, 10.8), DARK)
    dish = dict(rotation=(-45, 0, 0), origin=(8, 12.5, 10))
    g.cube("parabole", (4.5, 12, 7.5), (11.5, 13, 12.5), Mat(RAMPS["white_plastic"], "plastic"), **dish)
    g.cube("parabole_bord", (4, 11.6, 7), (12, 12, 13), DARK, **dish)
    g.cube("cornet", (7.5, 13, 9.5), (8.5, 15, 10.5), DARK, **dish)
    g.cube("glow_balise", (7.4, 15, 9.4), (8.6, 16.2, 10.6), GLOWM("red_glow"))
    s.particle = T + "comlink"
    return s

@recipe("camera")
def _(n):
    """Caméra de surveillance : platine murale, bras à rotule, boîtier à visière, objectif à bagues, voyant d'enregistrement."""
    s = Spec(n); g = s.g
    g.cube("platine", (5.5, 5, 15.2), (10.5, 11, 16), DARK).decal("north", "screws", rect=(0, 0, 0, 0))
    g.cube("bras", (7.3, 8.6, 11.5), (8.7, 9.8, 15.2), INOX)
    g.cube("rotule", (6.8, 8.1, 10.5), (9.2, 10.3, 12), DARKER)
    tilt = dict(rotation=(22.5, 0, 0), origin=(8, 9, 9))
    b = g.cube("boitier", (5, 5.5, 4.5), (11, 9.5, 11), Mat(RAMPS["white_plastic"], "plastic"), **tilt)
    b.decal(["east", "west"], "stripe", rect=(0, 1, 0, 1), ramp=RAMPS["blue_paint"])
    g.cube("visiere", (4.6, 9.5, 3.5), (11.4, 10.2, 11.2), Mat(RAMPS["white_plastic"], "plastic"), **tilt)
    g.cube("bague_1", (5.6, 6, 3.8), (10.4, 9, 4.5), DARKER, **tilt)
    g.cube("bague_2", (6.3, 6.6, 3.2), (9.7, 8.4, 3.8), DARK, **tilt)
    g.cube("glow_objectif", (6.8, 7, 3.1), (9.2, 8, 3.2), GLOWM("cyan_glow"), faces=("north",), shade=False, **tilt)
    g.cube("glow_rec", (9.9, 8.6, 4.4), (10.5, 9.2, 4.5), GLOWM("red_glow"), faces=("north",), **tilt)
    g.cube("cable", (7.6, 5, 11), (8.4, 5.8, 15.2), RUBBER)
    s.particle = T + "camera_body"
    return s

def lab3(n, on, front, tall=False):
    """Appareil de laboratoire de paillasse : socle, coque blanche à pans, écran tactile incliné, bandeau d'état."""
    s = Spec(n); g = s.g
    W = Mat(RAMPS["white_plastic"], "plastic")
    G = GLOWM("cyan_glow")
    top = 13 if tall else 10
    g.cube("socle", (1, 0, 1), (15, 1, 15), DARKER)
    body = g.cube("coque", (1.5, 1, 3), (14.5, top, 15), W)
    body.decal(["east", "west"], "vent", rect=(1, 1, -1, 2), dir="h", step=2)
    g.cube("pan", (1.5, 1, 1.5), (14.5, 5, 3), W)
    g.cube("filet", (1.5, 5, 1.4), (14.5, 5.5, 3), Mat(RAMPS["teal_paint"], "painted", wear=0, under=RAMPS["dark_metal"]))
    tilt = dict(rotation=(-22.5, 0, 0), origin=(8, 5.5, 3))
    g.cube("ecran_cadre", (2.5, 5.5, 1.6), (9.5, 6.3, 5.5), DARKER, **tilt)
    sc = g.cube("glow_ecran" if on else "ecran", (3, 6.3, 2), (9, 6.35, 5.1), G if on else DARKER, faces=("up",), shade=False, **tilt)
    if on: sc.decal("up", "screen", rect=(0, 0, 6, 3), glow_ramp=RAMPS["cyan_glow"], content=front, bezel=False)
    g.cube("glow_etat" if on else "etat", (11, 3, 1.4), (13.5, 3.6, 1.5), GLOWM("green_glow") if on else DARKER, faces=("north",))
    return s, g, top

@recipe("blood_analyzer", "blood_analyzer_on")
def _(n):
    """Analyseur sanguin : couvercle de centrifugeuse à hublot, portoir de tubes, imprimante à ticket."""
    on = n.endswith("_on")
    s, g, top = lab3(n, on, "graph")
    g.cylinder("couvercle", (8, top + .5, 10), 4, 1, Mat(RAMPS["gunmetal"], "metal"), axis="y", segments=4)
    g.cube("hublot", (6, top + 1, 8), (10, top + 1.05, 12), GLASS, faces=("up",))
    if on: g.cube("glow_rotor", (6.5, top + .95, 9.7), (9.5, top + 1, 10.3), GLOWM("amber_glow"), faces=("up",), shade=False)
    g.cube("portoir", (10.5, 5, 1.6), (14, 6, 3), DARK)
    for i, x in enumerate((10.8, 11.9, 13)):
        g.cube(f"tube_{i}", (x, 6, 2), (x + .8, 8.5, 2.8), Mat(RAMPS["red_paint"], "plastic"), texkey="tube_s")
        g.cube(f"bouchon_{i}", (x, 8.5, 2), (x + .8, 9, 2.8), Mat(RAMPS["blue_paint"], "plastic"), texkey="bouchon_s")
    g.cube("fente", (3, top - 1.5, 2.9), (8, top - 1, 3), DARKER, faces=("north",))
    g.cube("ticket", (4, top - 1.5, 2.2), (7, top - 1.2, 3), Mat(RAMPS["white_plastic"], "flat"))
    s.particle = T + "lab_side"
    return s

@recipe("pharma_synthesizer", "pharma_synthesizer_on")
def _(n):
    """Synthétiseur pharmaceutique : rangée de fioles de réactifs, bras doseur, bac de sortie à gélules."""
    on = n.endswith("_on")
    s, g, top = lab3(n, on, "bars", tall=True)
    cols = ("red_glow", "green_glow", "amber_glow", "purple_glow")
    for i, x in enumerate((2.5, 5.5, 8.5, 11.5)):
        g.cube(f"fiole_{i}", (x, top + 1.8, 10.5), (x + 2, top + 3, 12.5), GLASS, texkey="fiole")
        g.cube(f"glow_liquide_{i}" if on else f"liquide_{i}", (x, top, 10.5), (x + 2, top + 1.8, 12.5), GLOWM(cols[i]) if on else Mat(RAMPS[("red_paint", "green_paint", "orange_paint", "deep_purple")[i]], "plastic"), texkey="liq" + str(i))
        g.cube(f"bouchon_{i}", (x + .4, top + 3, 11), (x + 1.6, top + 3.6, 12), DARK, texkey="bouch_f")
    g.cube("rail", (2, top, 7.5), (14, top + .8, 8.5), DARK)
    g.cube("doseur", (7, top - 2.5, 6.5), (9, top + .8, 9), INOX)
    g.cube("buse", (7.6, top - 3.5, 7.2), (8.4, top - 2.5, 8), DARKER)
    g.cube("bac", (5, 5, 0.8), (11, 6.5, 3), DARKER)
    for i, x in enumerate((5.6, 7.2, 8.8)):
        g.cube(f"gelule_{i}", (x, 6.5, 1.4), (x + 1, 7, 2.2), Mat(RAMPS["white_plastic"], "plastic"), texkey="gel")
    s.particle = T + "lab_side"
    return s

# ---------------------------------------------------------------- appareils muraux v3 (14/12)
def wall3(s, x0, y0, x1, y1, depth=2.5, mat=None, accent="blue_paint", conduit=True, hood=True):
    """Boîtier mural (adossé au sud) : platine à coins coupés et boulons, coque en deux épaisseurs, liseré d'accent,
    visière, gaine de câble qui plonge vers le bas."""
    g = s.g
    mat = mat or Mat(RAMPS["gunmetal"], "metal", name="coque_mur")
    g.cube("platine", (x0 - .5, y0 - .5, 15.5), (x1 + .5, y1 + .5, 16), DARKER)
    for i, (x, y) in enumerate(((x0 - .3, y0 - .3), (x1 - .5, y0 - .3), (x0 - .3, y1 - .5), (x1 - .5, y1 - .5))):
        g.cube(f"boulon_{i}", (x, y, 15.2), (x + .8, y + .8, 15.5), INOX, texkey="boulon_m")
    g.cube("coque", (x0 + .3, y0 + .3, 16 - depth), (x1 - .3, y1 - .3, 15.5), mat)
    g.cube("cadre_ecran", (x0 + .6, y0 + .6, 16 - depth - .4), (x1 - .6, y1 - .6, 16 - depth), DARK, faces=("north", "east", "west", "up", "down"))
    g.cube("liseret", (x0 + .3, y0 + .3, 16 - depth - .05), (x0 + .8, y1 - .3, 16 - depth), Mat(RAMPS[accent], "painted", wear=0.1, under=RAMPS["dark_metal"]), faces=("north",))
    if hood:
        g.cube("visiere", (x0, y1 - .3, 16 - depth - 1.2), (x1, y1 + .3, 15.5), mat)
    if conduit:
        cx = (x0 + x1) / 2
        g.cube("gaine", (cx - .9, -0.01, 14.2), (cx + .9, y0 + .3, 15.6), RUBBER)
        g.cube("presse_etoupe", (cx - 1.2, y0 - .3, 14), (cx + 1.2, y0 + .4, 15.6), DARK)
    return 16 - depth - 0.4

@recipe("power_panel_0", "power_panel_1", "power_panel_2", "deck_meter_0", "deck_meter_1", "deck_meter_2")
def _(n):
    s = Spec(n); g = s.g
    z = wall3(s, 2, 1.5, 14, 15, depth=2.5, accent="orange_paint" if n.startswith("power") else "blue_paint")
    s.icon(T + n, (3, 2.5, z - 0.05), (13, 13.5, z - 0.05), uv=(1.5, 1.5, 14.5, 14.5), glow=True)
    for i, y in enumerate((3, 6, 9)):
        g.cube(f"ailette_{i}", (14.2, y, 13.5), (14.8, y + 1.8, 15.5), DARK, texkey="ail_p")
    g.cube("sectionneur", (0.8, 6, 13.6), (2, 9, 15.5), DARK)
    g.cube("sectionneur_levier", (0.6, 8.5, 13.2), (1.4, 10.5, 14), Mat(RAMPS["red_paint"], "plastic"))
    s.particle = T + "power_panel_side"
    return s

@recipe("airlock_panel")
def _(n):
    s = Spec(n); g = s.g
    z = wall3(s, 3, 2, 13, 14, depth=1.8, accent="orange_paint")
    s.icon(T + "airlock_panel_idle", (3.8, 2.8, z - 0.05), (12.2, 13.2, z - 0.05), uv=(3.5, 2.5, 12.5, 13.5), glow=True)
    g.cube("bandes", (2.4, 1.2, 15), (13.6, 2, 15.6), DARKER).decal("north", "hazard", rect=(0, 0, 11, 1), **HAZ)
    g.cube("glow_gyro", (7, 14.3, 13.4), (9, 15.3, 14.6), GLOWM("amber_glow"))
    s.particle = T + "airlock_panel_idle"
    return s

@recipe("card_reader_managed", "card_reader_unlinked")
def _(n):
    s = Spec(n); g = s.g
    z = wall3(s, 5, 3, 11, 13, depth=1.6, conduit=False)
    s.icon(T + n, (5.7, 3.7, z - 0.05), (10.3, 12.3, z - 0.05), uv=(5.5, 3.5, 10.5, 12.5), glow=True)
    g.cube("fente", (5.6, 8, z - 1), (10.4, 8.8, z), DARKER)
    g.cube("guide", (5.4, 8.8, z - 1.2), (10.6, 9.2, z), INOX)
    s.particle = T + n
    return s

@recipe("speaker")
def _(n):
    s = Spec(n); g = s.g
    z = wall3(s, 3, 3, 13, 13, depth=3.6, hood=False)
    g.cube("membrane", (4.5, 4.5, z - 0.4), (11.5, 11.5, z), RUBBER)
    g.cube("membrane2", (5.5, 5.5, z - 0.8), (10.5, 10.5, z - 0.4), RUBBER)
    g.cube("ogive", (7, 7, z - 1.2), (9, 9, z - 0.8), INOX)
    for i in range(4):
        g.cube(f"grille_{i}", (4, 4.8 + i * 1.9, z - 1.4), (12, 5.2 + i * 1.9, z - 1.1), DARKER, texkey="grille_hp")
    s.particle = T + "speaker_front"
    return s

@recipe("microphone")
def _(n):
    s = Spec(n); g = s.g
    z = wall3(s, 5, 4, 11, 8, depth=1.5, hood=False)
    g.cube("bras", (7.4, 7, 12.5), (8.6, 8, 14.5), DARK)
    g.pipe("col", [(8, 7.5, 13), (8, 10, 13), (8, 10.5, 11.5)], 0.8, RUBBER)
    m = g.cube("capsule", (6.6, 10, 10), (9.4, 13, 12.2), DARKER)
    m.decal("north", "grill", rect=(0, 0, 3, 3))
    g.cube("bague", (6.4, 10.2, 11.5), (9.6, 10.8, 12.4), INOX)
    g.cube("glow_temoin", (7.6, 5, z - 0.3), (8.4, 5.6, z), GLOWM("red_glow"), faces=("north",))
    s.particle = T + "microphone_front"
    return s

@recipe("ship_light")
def _(n):
    s = Spec(n); g = s.g
    g.cube("cadre", (0.5, 0.5, 15), (15.5, 15.5, 16), DARKER)
    g.cube("rebord", (1, 1, 14.2), (15, 15, 15), Mat(RAMPS["gunmetal"], "metal"))
    for i, (x, y) in enumerate(((0.8, 0.8), (13.2, 0.8), (0.8, 13.2), (13.2, 13.2))):
        g.cube(f"coin_{i}", (x, y, 13.8), (x + 2, y + 2, 14.2), INOX, texkey="coin_l")
    g.cube("glow_diffuseur", (2, 2, 13.9), (14, 14, 14.2), Mat(ramp("#f4f1e4"), "emissive", hot=True), shade=False)
    for i in range(3):
        g.cube(f"lame_h_{i}", (2, 4.7 + i * 3.3, 13.6), (14, 5.1 + i * 3.3, 13.9), DARK, texkey="lame_l")
        g.cube(f"lame_v_{i}", (4.7 + i * 3.3, 2, 13.6), (5.1 + i * 3.3, 14, 13.9), DARK, texkey="lame_lv")
    s.particle = T + "ship_light_frame"
    return s

# ---------------------------------------------------------------- bouches, déchets, ancrage, incendie v3 (14/12)
def vent3(n, closed, grille=False):
    """Bouche dans un bloc de coque : cadre biseauté boulonné, gorge profonde avec hélice au fond, lames ou grille,
    volet de fermeture à bandes danger."""
    s = Spec(n); g = s.g
    side = Mat(RAMPS["steel_cool"], "metal", name="coque")
    g.cube("fond", (0, 0, 4), (16, 16, 16), side, faces=("south", "east", "west", "up", "down"))
    for nm, f, t in (("h", (0, 13, 0), (16, 16, 4)), ("b", (0, 0, 0), (16, 3, 4)), ("g", (0, 3, 0), (3, 13, 4)), ("d", (13, 3, 0), (16, 13, 4))):
        c = g.cube("cadre_" + nm, f, t, DARK, faces=("north", "east", "west", "up", "down"))
        if nm in "hb": c.decal("north", "screws", rect=(0, 0, 16, 3))
    for nm, f, t in (("h", (3, 12.3, 0.4), (13, 13, 4)), ("b", (3, 3, 0.4), (13, 3.7, 4)), ("g", (3, 3.7, 0.4), (3.7, 12.3, 4)), ("d", (12.3, 3.7, 0.4), (13, 12.3, 4))):
        g.cube("biseau_" + nm, f, t, Mat(RAMPS["gunmetal"], "metal"), faces=("north", "east", "west", "up", "down"), texkey="biseau_" + ("hb" if nm in "hb" else "gd"))
    g.cube("gorge", (3.7, 3.7, 3.9), (12.3, 12.3, 4), DARKER, faces=("north",))
    # hélice au fond
    g.cube("moyeu", (7.2, 7.2, 3.2), (8.8, 8.8, 3.9), INOX)
    for i, a in enumerate((22.5, -22.5)):
        g.cube(f"pale_{i}", (4.2, 7.4, 3.4), (11.8, 8.6, 3.7), DARK, rotation=(0, 0, a), origin=(8, 8, 3.5), texkey="pale_v")
    if grille:
        g.cube("grille", (3.7, 3.7, 1.6), (12.3, 12.3, 2), Mat(RAMPS["gunmetal"], "metal"), faces=("north", "south")).decal("north", "grill", rect=(0, 0, 9, 9))
        g.cube("barre", (3.7, 7.6, 1.2), (12.3, 8.4, 1.6), DARK)
    if closed:
        v = g.cube("volet", (3.4, 3.4, 0.6), (12.6, 12.6, 1.2), Mat(RAMPS["red_paint"] if grille else RAMPS["steel_warm"], "painted", wear=0.3, under=RAMPS["dark_metal"]))
        v.decal("north", "hazard", rect=(0, 0, 9, 1.5), **HAZ)
        g.cube("verrou", (7, 7, 0.2), (9, 9, 0.6), DARK)
    elif not grille:
        for i in range(5):
            y = 4.2 + i * 1.7
            g.cube(f"lame_{i}", (3.7, y, 1.2), (12.3, y + 0.5, 3), Mat(RAMPS["gunmetal"], "metal", seams=False), rotation=(-45, 0, 0), origin=(8, y + 0.25, 2.1), texkey="lame")
    s.particle = T + "vent_side"
    return s

@recipe("vent", "vent_closed", "vent_vertical", "vent_vertical_closed")
def _(n):
    s = vent3(n, n.endswith("closed"))
    if "vertical" in n: s.post = to_vertical
    return s

@recipe("transfer_grille", "transfer_grille_closed", "transfer_grille_vertical", "transfer_grille_vertical_closed")
def _(n):
    s = vent3(n, n.endswith("closed"), grille=True)
    if "vertical" in n: s.post = to_vertical
    return s

@recipe("biowaste")
def _(n):
    """Collecteur de déchets biologiques : cuve olive cerclée, pictogramme danger, couvercle à charnière, pédale."""
    s = Spec(n); g = s.g
    G = Mat(RAMPS["olive_drab"], "painted", wear=0.35, under=RAMPS["dark_metal"])
    g.cube("socle", (1, 0, 1), (15, 1, 15), DARKER)
    for i, (x, z) in enumerate(((1, 1), (13, 1), (1, 13), (13, 13))):
        g.cube(f"roue_{i}", (x, 0, z), (x + 2, 1.5, z + 2), RUBBER, texkey="roue")
    b = g.cube("cuve", (2, 1, 2), (14, 12.5, 14), G)
    b.decal("sides", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    for i, y in enumerate((3, 8.5)):
        g.cube(f"cercle_{i}", (1.7, y, 1.7), (14.3, y + 1, 14.3), DARK, texkey="cercle")
    sg = g.cube("panneau", (5, 4.5, 1.8), (11, 8, 2), Mat(RAMPS["hazard_yellow"], "painted", wear=0.1, under=RAMPS["dark_metal"]), faces=("north",))
    g.cube("picto", (7.5, 5, 1.7), (8.5, 7.5, 1.8), DARKER, faces=("north",)); g.cube("picto2", (6.5, 5, 1.7), (9.5, 5.5, 1.8), DARKER, faces=("north",))
    g.cube("couvercle", (1.5, 12.5, 1.5), (14.5, 14, 14.5), DARK)
    g.cube("trappe", (3, 14, 2.5), (13, 14.6, 12.5), G).decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    g.cube("charniere", (3, 13.6, 13), (13, 14.8, 14.2), INOX)
    g.cube("pedale", (6, 0.5, 0), (10, 1.3, 2), INOX)
    g.cube("tige", (7.6, 1.3, 1.4), (8.4, 12.5, 2), DARK)
    s.particle = T + "biowaste"
    return s

@recipe("safeline_anchor")
def _(n):
    """Point d'ancrage de ligne de vie : semelle boulonnée, chape jaune, manille chromée, plaque de charge."""
    s = Spec(n); g = s.g
    Y = Mat(RAMPS["hazard_yellow"], "painted", wear=0.35, under=RAMPS["dark_metal"])
    g.cube("semelle", (3, 0, 3), (13, 1, 13), DARK).decal("up", "screws", rect=(0, 0, 10, 10))
    g.cube("renfort", (4.5, 1, 5.5), (11.5, 2, 10.5), DARKER)
    g.cube("chape_g", (5, 2, 6.5), (6.5, 6, 9.5), Y); g.cube("chape_d", (9.5, 2, 6.5), (11, 6, 9.5), Y)
    g.cube("axe", (4.6, 4.6, 7.4), (11.4, 5.4, 8.6), INOX)
    for nm, f, t in (("b", (7, 3.6, 7.5), (9, 4.4, 8.5)), ("g", (6.6, 4.4, 7.5), (7.4, 7.6, 8.5)), ("d", (8.6, 4.4, 7.5), (9.4, 7.6, 8.5)), ("h", (7, 7.6, 7.5), (9, 8.4, 8.5))):
        g.cube("manille_" + nm, f, t, INOX, texkey="manille")
    p = g.cube("plaque", (4, 1, 3.5), (12, 1.3, 5), Mat(RAMPS["white_plastic"], "plastic"), faces=("up", "north"))
    p.decal("up", "text", rect=(0, 0, 8, 1), text="SWL", color=RAMPS["red_paint"][1])
    s.particle = T + "safeline_anchor"
    return s

@recipe("fire_detector", "fire_detector_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    W = Mat(RAMPS["white_plastic"], "plastic")
    g.cube("socle", (4, 4, 15.2), (12, 12, 16), W)
    g.cube("bague", (4.6, 4.6, 14.4), (11.4, 11.4, 15.2), DARK)
    for i in range(4):
        g.cube(f"fente_{i}", (5, 5.2 + i * 1.5, 13.9), (11, 5.9 + i * 1.5, 14.4), W, texkey="fente_d")
    g.cube("dome", (6, 6, 13.2), (10, 10, 13.9), W)
    g.cube("glow_led" if on else "led", (7.5, 7.5, 12.9), (8.5, 8.5, 13.2), GLOWM("red_glow") if on else Mat(RAMPS["red_paint"], "plastic"))
    s.particle = T + "fire_detector_side"
    return s

@recipe("fire_suppressor", "fire_suppressor_on")
def _(n):
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    RED = Mat(RAMPS["red_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"])
    g.cube("platine", (3.5, 3.5, 15.3), (12.5, 12.5, 16), RED).decal("north", "screws", rect=(0, 0, 9, 9))
    g.cube("corps", (6, 6, 12.6), (10, 10, 15.3), INOX)
    g.cube("ampoule", (7.2, 7.2, 11.8), (8.8, 8.8, 12.6), GLOWM("red_glow") if not on else GLOWM("cyan_glow"))
    g.cube("deflecteur", (4.5, 4.5, 11.3), (11.5, 11.5, 11.8), RED)
    for i, (x, y) in enumerate(((7.4, 11.5), (7.4, 3.5), (3.5, 7.4), (11.5, 7.4))):
        g.cube(f"buse_{i}", (x, y, 11), (x + 1.2, y + 1.2, 11.5), GLOWM("cyan_glow") if on else DARK, texkey="buse")
    s.particle = T + "fire_suppressor_side"
    return s

# ---------------------------------------------------------------- petits objets v3 (14/12)
@recipe("light_switch_off", "light_switch_on")
def _(n):
    """Interrupteur de coursive : plaque ivoire à vis, cache basculant, gros bouton à bascule, témoin."""
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    IV = Mat(RAMPS["ivory"], "plastic")
    g.cube("plaque", (4.5, 3.5, 15.4), (11.5, 12.5, 16), IV).decal("north", "screws", rect=(0, 0, 7, 9))
    g.cube("cadre", (5.2, 4.5, 14.6), (10.8, 11, 15.4), DARK)
    g.cube("puits", (5.8, 5.1, 14.5), (10.2, 10.4, 14.6), DARKER, faces=("north",))
    tilt = dict(rotation=(22.5 if on else -22.5, 0, 0), origin=(8, 7.75, 14.5))
    g.cube("bascule", (6.3, 5.6, 13.2), (9.7, 9.9, 14.6), Mat(RAMPS["white_plastic"], "plastic"), **tilt)
    g.cube("rainure", (6.6, 7.6, 13.1), (9.4, 7.9, 13.2), DARKER, faces=("north",), **tilt)
    g.cube("glow_temoin" if on else "temoin", (7.4, 11.3, 15.1), (8.6, 12, 15.4), GLOWM("green_glow") if on else Mat(RAMPS["red_paint"], "plastic"), faces=("north", "up"))
    s.particle = T + "light_switch_plate"
    return s

@recipe("screen_relay")
def _(n):
    """Relais d'écran : boîtier routeur à ailettes, rangée de voyants, deux antennes articulées, connecteurs arrière."""
    s = Spec(n); g = s.g
    g.cube("pieds", (3, 0, 4), (13, 0.8, 13), RUBBER)
    b = g.cube("boitier", (2.5, 0.8, 3.5), (13.5, 4.8, 13.5), Mat(RAMPS["gunmetal"], "metal"))
    b.decal(["east", "west"], "vent", rect=(1, 1, -1, 2), dir="h", step=2)
    g.cube("dessus", (3, 4.8, 4), (13, 5.3, 13), DARK).decal("up", "vent", rect=(1, 1, -1, -1), dir="h", step=2)
    l = g.cube("glow_voyants", (3.5, 2, 3.4), (12.5, 2.8, 3.5), GLOWM("green_glow"), faces=("north",), shade=False)
    l.decal("north", "lights", rect=(0, 0, 9, 1), colors=[RAMPS["green_glow"], RAMPS["green_glow"], RAMPS["amber_glow"]], step=2)
    for i, x in enumerate((3.5, 6, 8.5, 11)):
        g.cube(f"prise_{i}", (x, 1.5, 13.5), (x + 1.5, 3, 14), DARKER, texkey="prise")
    for i, (x, a) in enumerate(((3, 22.5), (12, -22.5))):
        g.cube(f"rotule_{i}", (x - .2, 5.3, 11), (x + 1.2, 6.3, 12.4), DARKER, texkey="rot_a")
        g.cube(f"antenne_{i}", (x + .1, 6.3, 11.3), (x + .9, 13, 12.1), RUBBER, rotation=(0, 0, a), origin=(x + .5, 6.3, 11.7), texkey="ant")
    s.particle = T + "screen_relay"
    return s

@recipe("toolkit")
def _(n):
    """Caisse à outils : coque rouge nervurée, coins renforcés, loquets chromés, poignée caoutchouc, outils qui dépassent."""
    s = Spec(n); g = s.g
    R = Mat(RAMPS["red_paint"], "painted", wear=0.3, under=RAMPS["dark_metal"])
    c = g.cube("caisse", (2.5, 0, 4.5), (13.5, 5, 11.5), R)
    c.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    for i, (x, z) in enumerate(((2.2, 4.2), (12.3, 4.2), (2.2, 10.3), (12.3, 10.3))):
        g.cube(f"coin_{i}", (x, 0, z), (x + 1.5, 5.4, z + 1.5), DARK, texkey="coin_t")
    g.cube("nervure", (2.4, 2.2, 4.4), (13.6, 2.8, 11.6), DARK)
    g.cube("couvercle", (2.3, 5, 4.3), (13.7, 6.2, 11.7), R)
    g.cube("charniere", (3, 4.6, 11.4), (13, 5.6, 12), DARK)
    for i, x in enumerate((3.6, 11.4)):
        g.cube(f"loquet_{i}", (x, 3.5, 4), (x + 1, 5.8, 4.4), INOX, texkey="loq")
    g.cube("poignee_g", (5.5, 6.2, 7.5), (6.3, 8, 8.5), DARK)
    g.cube("poignee_d", (9.7, 6.2, 7.5), (10.5, 8, 8.5), DARK)
    g.cube("poignee", (5.3, 7.6, 7.4), (10.7, 8.6, 8.6), RUBBER)
    g.cube("cle", (11.5, 5.5, 9.5), (12.3, 9, 10.3), INOX, rotation=(0, 0, -22.5), origin=(12, 5.5, 10))
    g.cube("cle_tete", (11, 8.6, 9.3), (12.8, 9.6, 10.5), INOX, rotation=(0, 0, -22.5), origin=(12, 5.5, 10))
    s.particle = T + "toolkit"
    return s

@recipe("hull_patch")
def _(n):
    """Rustine de coque : bloc de coque bosselé, plaque orange rivetée et soudée sur chaque face, cordon de soudure."""
    s = Spec(n); g = s.g
    H = Mat(RAMPS["steel_warm"], "painted", wear=0.45, under=RAMPS["rust"])
    c = g.cube("bloc", (0, 0, 0), (16, 16, 16), H)
    c.decal("all", "panel", rect=(1, 1, -1, -1), inset=False, screws=True)
    c.decal("all", "cracks", n=3)
    O = Mat(RAMPS["orange_paint"], "painted", wear=0.5, under=RAMPS["dark_metal"])
    W = Mat(RAMPS["gunmetal"], "metal", seams=False, name="soudure")
    for f, (a, b, sa, sb) in {"north": ((4, 4, -0.6), (12, 11, 0), (3.6, 3.6, -0.3), (12.4, 11.4, 0)),
                               "south": ((4, 5, 16), (12, 12, 16.6), (3.6, 4.6, 16), (12.4, 12.4, 16.3)),
                               "east": ((16, 4, 5), (16.6, 11, 12), (16, 3.6, 4.6), (16.3, 11.4, 12.4)),
                               "west": ((-0.6, 5, 4), (0, 12, 11), (-0.3, 4.6, 3.6), (0, 12.4, 11.4)),
                               "up": ((4, 16, 4), (11, 16.6, 12), (3.6, 16, 3.6), (11.4, 16.3, 12.4)),
                               "down": ((5, -0.6, 4), (12, 0, 12), (4.6, -0.3, 3.6), (12.4, 0, 12.4))}.items():
        g.cube("soudure_" + f, sa, sb, W, texkey="soudure")
        p = g.cube("rustine_" + f, a, b, O, texkey="rustine")
        p.decal("all", "screws", rect=(0, 0, 8, 8))
    s.particle = T + "hull_patch"
    return s

# ---------------------------------------------------------------- générateur de champ de force (14/12)
@recipe("force_field_generator", "force_field_generator_on")
def _(n):
    """Générateur de champ de force : socle octogonal à condensateurs, colonne à anneaux émetteurs étagés,
    cristal de focalisation dans une couronne de griffes ; tout s'allume en cyan quand le bouclier est tenu."""
    on = n.endswith("_on")
    s = Spec(n); g = s.g
    G = GLOWM("cyan_glow") if on else DARKER
    g.cylinder("socle", (8, 1, 8), 7.8, 2, DARKER, axis="y", segments=4)
    g.cube("socle_hazard", (0.5, 0.2, 0.5), (15.5, 0.8, 15.5), DARK).decal("sides", "hazard", rect=(0, 0, 15, 0.6), **HAZ)
    g.cylinder("plateau", (8, 2.5, 8), 6.5, 1, Mat(RAMPS["gunmetal"], "metal"), axis="y", segments=4)
    # condensateurs aux quatre coins
    for i, (x, z) in enumerate(((1, 1), (12, 1), (1, 12), (12, 12))):
        g.cube(f"condo_{i}", (x, 2, z), (x + 3, 8, z + 3), Mat(RAMPS["blue_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]), texkey="condo")
        g.cube(f"condo_tete_{i}", (x + .5, 8, z + .5), (x + 2.5, 8.8, z + 2.5), DARK, texkey="condo_t")
        g.cube(f"glow_condo_{i}" if on else f"condo_jauge_{i}", (x + .9, 3, z - .05 if z < 8 else z + 3), (x + 2.1, 7, z if z < 8 else z + 3.05), G, faces=("north",) if z < 8 else ("south",), texkey="cj" + str(i))
    # colonne et anneaux
    g.cylinder("colonne", (8, 8, 8), 2.2, 10, Mat(RAMPS["chrome"], "metal", seams=False), axis="y", segments=4)
    for i, y in enumerate((5.5, 8.5, 11.5)):
        rad = 4.6 - i * 0.7
        g.cylinder(f"anneau_{i}", (8, y, 8), rad, 1.1, DARK, axis="y", segments=4)
        g.cylinder(f"glow_anneau_{i}" if on else f"anneau_lum_{i}", (8, y + .75, 8), rad - .3, 0.3, G, axis="y", segments=4)
    # couronne de griffes et cristal
    for i, a in enumerate((0, 90, 180, 270)):
        g.cube(f"griffe_{i}", (7.4, 12.5, 3.6), (8.6, 16, 4.6), INOX, rotation=(22.5, 0, 0), origin=(8, 12.5, 8), texkey="griffe") if a == 0 else None
    g.cube("griffe_s", (7.4, 12.5, 11.4), (8.6, 16, 12.4), INOX, rotation=(-22.5, 0, 0), origin=(8, 12.5, 8))
    g.cube("griffe_o", (3.6, 12.5, 7.4), (4.6, 16, 8.6), INOX, rotation=(0, 0, -22.5), origin=(8, 12.5, 8))
    g.cube("griffe_e", (11.4, 12.5, 7.4), (12.4, 16, 8.6), INOX, rotation=(0, 0, 22.5), origin=(8, 12.5, 8))
    g.cube("glow_cristal" if on else "cristal", (6.6, 12.5, 6.6), (9.4, 16, 9.4), GLOWM("cyan_glow") if on else Mat(RAMPS["glass_cyan"], "glass", alpha=255), rotation=(0, 45, 0), origin=(8, 14, 8))
    # écran d'état
    sc = g.cube("glow_ecran" if on else "ecran", (5.5, 3, 1.4), (10.5, 5.5, 1.5), G, faces=("north",), shade=False)
    if on: sc.decal("north", "screen", rect=(0, 0, 5, 2), glow_ramp=RAMPS["cyan_glow"], content="bars", bezel=False)
    g.cube("ecran_cadre", (5, 2.6, 1.5), (11, 6, 2.5), DARK)
    s.particle = T + "machine_side"
    return s

def build(name):
    return RECIPES[name](name)

def write(s):
    os.makedirs(GEN, exist_ok=True)
    j = s.json()
    s.m.bake()
    Image.fromarray(s.m.atlas).save(os.path.join(GEN, s.name + ".png"))
    if j.get("elements"): _nozfight(j["elements"])
    with open(os.path.join(MODELS, s.name + ".json"), "w") as fh:
        json.dump(j, fh, indent=1)
    return j

def sheet(specs, path, size=300):
    from jrender import render
    cols = 6
    rows = (len(specs) + cols - 1) // cols
    out = Image.new("RGB", (size * cols, size * rows), (40, 43, 52))
    for i, s in enumerate(specs):
        j = s.json(); s.m.bake()
        tex = {"rebirth:block/gen/" + s.name: Image.fromarray(s.m.atlas).convert("RGBA")}
        for k, v in j["textures"].items():
            if v.startswith("rebirth:block/") and v not in tex:
                p = os.path.join(ROOT, "textures", "block", v.split("block/")[1] + ".png")
                if os.path.exists(p): tex[v] = Image.open(p).convert("RGBA")
        out.paste(render(j, tex, 35, 28, size), ((i % cols) * size, (i // cols) * size))
    out.save(path)

# =========================================================================== sécurité
def _safe(s, bio):
    """Coffre-fort : caisson d'acier sombre à arêtes renforcées, porte épaisse en relief, charnières massives, volant
    à trois branches, pavé (ou plaque de lecture de main) éclairé, pieds et plaque d'identification."""
    g = s.g
    BODY = Mat(RAMPS["gunmetal"], "metal", name="acier")
    g.cube("socle", (1, 0, 1), (15, 1, 15), DARKER)
    c = g.cube("caisson", (1.5, 1, 1.5), (14.5, 15, 14.5), BODY)
    c.decal(["east", "west", "up"], "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    for i, (x, z) in enumerate(((1.2, 1.2), (13.6, 1.2), (1.2, 13.6), (13.6, 13.6))):
        g.cube(f"arete_{i}", (x, 1, z), (x + 1.2, 15, z + 1.2), DARK, texkey="arete")
    d = g.cube("porte", (2.5, 2, 0.6), (13.5, 14, 1.5), Mat(RAMPS["steel_cool"], "metal"))
    d.decal("north", "panel", rect=(1, 1, -1, -1), inset=True, screws=True)
    for i, y in enumerate((3.5, 10.5)):
        g.cube(f"charniere_{i}", (12.8, y, 0.2), (14.2, y + 2, 1.6), DARKER, texkey="charniere")
    # volant
    g.cube("moyeu", (6.6, 6.6, 0), (8.4, 8.4, 0.6), Mat(RAMPS["chrome"], "metal"))
    for i, rot in enumerate((0, 45, -45)):
        g.cube(f"branche_{i}", (7.2, 4.4, 0.1), (7.8, 10.6, 0.5), Mat(RAMPS["chrome"], "metal"), texkey="branche", rotation=(0, 0, rot if rot else 0), origin=(7.5, 7.5, 0.3))
    g.cube("branche_h", (4.4, 7.2, 0.1), (10.6, 7.8, 0.5), Mat(RAMPS["chrome"], "metal"), texkey="branche")
    if bio:
        g.cube("plaque", (3.5, 9.5, 0.2), (6.5, 13, 0.6), DARKER)
        g.cube("glow_main", (3.9, 9.9, 0.1), (6.1, 12.6, 0.2), GLOWM("cyan_glow"), faces=("north",))
    else:
        k = g.cube("pave", (3.5, 9.5, 0.2), (6.5, 13, 0.6), DARKER)
        k.decal("north", "pixels", rect=(0, 0, 3, 3), rows=["k.k", ".k.", "k.k"], palette={"k": RAMPS["steel_cool"][4]})
        g.cube("glow_ecran", (3.9, 12.2, 0.1), (6.1, 12.8, 0.2), GLOWM("green_glow"), faces=("north",))
    g.cube("plaque_id", (8.5, 3, 0.4), (11.5, 4.4, 0.6), Mat(RAMPS["hazard_yellow"], "painted", wear=0.2, under=RAMPS["dark_metal"]))
    s.particle = "rebirth:block/machine_side"
    return s


@recipe("safe")
def _(n): return _safe(Spec(n), False)


@recipe("safe_biometric")
def _(n): return _safe(Spec(n), True)


@recipe("thermite_charge")
def _(n):
    """Charge de thermite collée (face nord = côté libre, dos contre la cible au sud) : brique grise ficelée,
    allumeur rouge et minuterie lumineuse."""
    s = Spec(n); g = s.g
    g.cube("brique", (4.5, 4.5, 13), (11.5, 11.5, 16), Mat(RAMPS["concrete"] if "concrete" in RAMPS else RAMPS["steel_cool"], "painted", wear=0.2, under=RAMPS["dark_metal"]))
    for i, y in enumerate((5.5, 9.5)):
        g.cube(f"sangle_{i}", (4.3, y, 12.8), (11.7, y + 1, 16), Mat(RAMPS["hazard_yellow"], "plastic"), texkey="sangle")
    g.cube("allumeur", (6.5, 6.5, 12), (9.5, 9.5, 13), Mat(RAMPS["red_paint"], "plastic"))
    g.cube("glow_minuterie", (7, 7.6, 11.9), (9, 8.4, 12), GLOWM("red_glow"), faces=("north",))
    s.particle = "rebirth:block/machine_side"
    return s


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    names = args or list(RECIPES)
    specs = [build(n) for n in names]
    if "--sheet" in sys.argv:
        sheet(specs, "/tmp/work/blocks_sheet.png", size=240)
    if "--write" in sys.argv:
        for s in specs: write(s)
        print("écrit :", ", ".join(s.name for s in specs))
