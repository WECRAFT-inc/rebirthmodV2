# -*- coding: utf-8 -*-
"""La déco du bord : écrit tout ce qu'il faut au jeu (modèles, textures, états, objets, recettes, butins, étiquettes, noms, data/rebirth/deco.json).
  python3 deco.py             tout
  python3 deco.py voir        planches /tmp/kit/deco_*.png seulement
"""
import json, os, sys, random, math, shutil
ICI = os.path.dirname(os.path.abspath(__file__)); KIT = os.path.join(ICI, "..", "kit"); sys.path[:0] = [KIT, ICI]
import numpy as np
from PIL import Image, ImageDraw
import plaques as Q, plaques2 as Q2
_arg, sys.argv = sys.argv, [sys.argv[0]]
src = open(os.path.join(KIT, "blocks.py")).read().split('if __name__ == "__main__":')[0].replace("import armures as AR", "")
src = src[:src.index('for f in ("blocks_lab.py"')]                                  # les outils du kit, sans les autres blocs
exec(compile(src, "blocks.py", "exec")); sys.argv = _arg
for f_ in ("meubles.py", "meubles2.py", "meubles3.py", "autres.py", "cameleons.py"): exec(compile(open(os.path.join(ICI, f_)).read(), f_, "exec"))
RES = os.path.join(ICI, "..", "..", "src", "main", "resources"); A = os.path.join(RES, "assets", "rebirth"); D = os.path.join(RES, "data", "rebirth")
def js(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), indent=1, ensure_ascii=False)
VOIR = "voir" in sys.argv; TOUS = []; PL = {}
YR = dict(north=0, east=90, south=180, west=270)
def var(mod, y=0, x=0): v = {"model": "rebirth:block/" + mod}; v.update({"y": y} if y else {}); v.update({"x": x} if x else {}); return v
def etat(id, v): js(os.path.join(A, "blockstates", id + ".json"), {"variants": v})
def objet(id, mod=None): js(os.path.join(A, "models", "item", id + ".json"), {"parent": "rebirth:block/" + (mod or id)})
def ajoute(id, nom, g, o, **k): TOUS.append(dict(id=id, nom=nom, g=g, o=o, **k))

# ---------------------------------------------------------------- plaques de 3 × 3
def plaque(id, nom, genre, f, lum=None):
    T = os.path.join(A, "textures", "block", "deco"); os.makedirs(T, exist_ok=True); F = {id: f() if genre == "vitre" else f().image()}
    if lum: F[id + "_l"] = lum(True)
    for k, im in F.items():
        for a in range(3):
            for b in range(3): Image.fromarray(im[(2 - b) * 32:(3 - b) * 32, a * 32:(a + 1) * 32]).save(os.path.join(T, f"{k}_{a}{b}.png"))
    t = lambda a, b, k=id: f"rebirth:block/deco/{k}_{a}{b}"; st = {}
    for x in range(3):
        for y in ((1,) if lum else range(3)):
            for z in range(3):
                n = f"deco/{id}_{x}{y}{z}"; faces = dict(north=(2 - x, y), south=(x, y), east=(2 - z, y), west=(z, y), up=(x, 2 - z), down=(x, z)); el = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"texture": "#" + d, "cullface": d} for d in faces}}]
                mo = {"parent": "minecraft:block/block", "textures": dict({d: t(*q) for d, q in faces.items()}, particle=t(1, 1)), "elements": el}
                if genre == "vitre": mo["render_type"] = "minecraft:translucent"
                if lum: mo["render_type"] = "minecraft:cutout"; mo["textures"].update({d + "_l": t(*faces[d], id + "_l") for d in faces}); el.append({"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}, "faces": {d: {"texture": f"#{d}_l", "cullface": d, "tintindex": 0} for d in faces}})
                js(os.path.join(A, "models", "block", n + ".json"), mo); st[f"px={x},pz={z}" if lum else f"px={x},py={y},pz={z}"] = var(n)
    etat(id, st); objet(id, f"deco/{id}_111")
def guide():
    """Plancher à ligne guide : la ligne suit la marche ; un jeu de textures par axe."""
    T = os.path.join(A, "textures", "block", "deco"); im = Q.sol_guide().image(); st = {}
    for ax, q in (("x", im), ("z", np.transpose(im, (1, 0, 2)))):
        for a in range(3):
            for b in range(3): Image.fromarray(q[(2 - b) * 32:(3 - b) * 32, a * 32:(a + 1) * 32]).save(os.path.join(T, f"plancher_bord_guide{ax}_{a}{b}.png"))
        for x in range(3):
            for z in range(3):
                n = f"deco/plancher_bord_guide_{ax}{x}{z}"; c = "rebirth:block/deco/plancher_bord_caillebotis_00"; js(os.path.join(A, "models", "block", n + ".json"), {"parent": "minecraft:block/block", "textures": {"up": f"rebirth:block/deco/plancher_bord_guide{ax}_{x}{2 - z}", "down": c, "side": "rebirth:block/deco/plancher_bord_soute_11", "particle": c}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"texture": "#" + (d if d in ("up", "down") else "side"), "cullface": d} for d in ("up", "down", "north", "south", "east", "west")}}]})
                for y in range(3): st[f"axis={ax},px={x},py={y},pz={z}"] = var(n)
    etat("plancher_bord_guide", st); objet("plancher_bord_guide", "deco/plancher_bord_guide_x11"); ajoute("plancher_bord_guide", "Plancher à ligne guide", "guide", "sol", h=3)
def plates():
    shutil.rmtree(os.path.join(A, "textures", "block", "deco"), ignore_errors=True); shutil.rmtree(os.path.join(A, "models", "block", "deco"), ignore_errors=True)
    for L_, g in ((Q.MURS, "mur"), (Q.SOLS, "sol"), (Q.PLAFONDS, "plafond")):
        for id, nom, f in L_: plaque(id, nom, g, f); ajoute(id, nom, g, g, h=3, **({"s": "tissu"} if "moquette" in id or id == "paroi_bord_capitonnee" else {"s": "caoutchouc"} if "caoutchouc" in id else {}))
    guide()
    plaque("verriere_bord", "Verrière de bord", "vitre", Q.verriere); ajoute("verriere_bord", "Verrière de bord", "vitre", "portes", h=3, s="verre")
    plaque("plafond_bord_lumineux", "Plafond lumineux", "lumineux", Q.lumineux, Q.lumineux); ajoute("plafond_bord_lumineux", "Plafond lumineux", "lumineux", "plafond", h=2, l=14)
    for id, nom, f, pan, l in Q2.LUMIERES: plaque(id, nom, "lumineux", f, f); ajoute(id, nom, "lumineux", {"MUR": "mur", "SOL": "sol"}.get(pan, "plafond"), h=2, l=l, pan=pan)
    # dalles et escaliers : une seule plaque par bloc, bord marqué
    for k, nom, f, ref in (("bord", "claire", Q.lisse, "paroi_bord_lisse"), ("sombre_bord", "sombre", Q.paroi_sombre, "paroi_bord_sombre"), ("plancher_bord", "de plancher", Q.P.plancher, "plancher_bord")):
        im = np.asarray(Image.fromarray(f().image()).crop((0, 0, 96, 96)).resize((32, 32), Image.BOX)).copy() if k != "plancher_bord" else f().image()[:48, :48][:32, :32].copy()
        for (a, b), v in (((0, None), 1.18), ((None, 0), 1.10), ((31, None), .62), ((None, 31), .70)):
            z = im[a, :, :3] if a is not None else im[:, b, :3]; z[:] = np.clip(z * v, 0, 255)
        T = f"dalle_{k}"; Image.fromarray(im).save(os.path.join(A, "textures", "block", "deco", T + ".png")); tx = {q: f"rebirth:block/deco/{T}" for q in ("bottom", "top", "side")}; B = os.path.join(A, "models", "block", "deco")
        for n, p in ((f"dalle_{k}", "slab"), (f"dalle_{k}_haut", "slab_top"), (f"escalier_{k}", "stairs"), (f"escalier_{k}_int", "inner_stairs"), (f"escalier_{k}_ext", "outer_stairs")): js(os.path.join(B, n + ".json"), {"parent": "minecraft:block/" + p, "textures": tx})
        js(os.path.join(B, f"dalle_{k}_double.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tx["side"]}}); etat(f"dalle_{k}", {"type=bottom": var(f"deco/dalle_{k}"), "type=top": var(f"deco/dalle_{k}_haut"), "type=double": var(f"deco/dalle_{k}_double")}); objet(f"dalle_{k}", f"deco/dalle_{k}"); objet(f"escalier_{k}", f"deco/escalier_{k}")
        S = {}
        for f_, r in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
            for half in ("bottom", "top"):
                for sh in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                    y = r + (0 if sh == "straight" else (-90 if "left" in sh else 0) if half == "bottom" else (0 if "left" in sh else 90)); v = var(f"deco/escalier_{k}" + ("_int" if "inner" in sh else "_ext" if "outer" in sh else ""), y % 360, 180 if half == "top" else 0)
                    if len(v) > 1: v["uvlock"] = True
                    S[f"facing={f_},half={half},shape={sh}"] = v
        etat(f"escalier_{k}", S); ajoute(f"dalle_{k}", f"Dalle {nom}", "dalle", "structure", h=3); ajoute(f"escalier_{k}", f"Escalier {'clair' if nom == 'claire' else nom}", "escalier", "structure", h=3)

# ---------------------------------------------------------------- modèles du kit
def boites(m, k):
    if "f" in k: return k["f"]
    lo, hi = m.bounds(); return [[round(float(max(-8, lo[0])), 1), 0 if lo[1] < 1 else round(float(lo[1]), 1), round(float(max(-24, lo[2])), 1), round(float(min(8, hi[0])), 1), round(float(min(32, hi[1])), 1), round(float(min(8, hi[2])), 1)]]
def modele(n, f, item=False, plancher=True, vue=(24, 212)):
    m = Model(n); m.D = 2; m.vie = False; f(m); m.bake(5, 0 if plancher else -99); q = export(m, n, item, None, None, vue); im = m.render(30, 22, 300, entity=0); ImageDraw.Draw(im).text((5, 4), f"{n} {q}", fill=(255, 255, 255)); PL.setdefault("m", []).append(im)
    if q > 700: print("   lourd :", n, q)
    return m
def garnir():
    AT.reset(2048, 2048)
    G = {}
    for id, nom, g, o, f, k in L:
        k = dict(k); inter = k.get("inter"); sol = g not in ("mural", "rang_mural", "libre") and "reglette" not in id and "suspension" not in id
        if g in ("rang", "rang_mural"):
            for i in (0, 1, 2, 3):
                m = modele(id + ("", "_g", "_d", "_m")[i], lambda m: f(m, i & 1, i >> 1), i == 0, sol)
                if i == 0: b = boites(m, k)
            etat(id, {f"droite={'true' if i >> 1 else 'false'},facing={d},gauche={'true' if i & 1 else 'false'}": var(id + ("", "_g", "_d", "_m")[i], y) for i in range(4) for d, y in YR.items()})
        elif g == "colonne":
            for i in range(4):
                m = modele(id + ("", "_h", "_b", "_m")[i], lambda m: f(m, i & 1, i >> 1), i == 0)
                if i == 0: b = boites(m, k)
            etat(id, {f"bas={'true' if i >> 1 else 'false'},haut={'true' if i & 1 else 'false'}": var(id + ("", "_h", "_b", "_m")[i]) for i in range(4)})
        elif g == "axe": m = modele(id, f, True); b = boites(m, k); etat(id, {"axis=y": var(id), "axis=z": var(id, 0, 90), "axis=x": var(id, 90, 90)})
        else:
            m = modele(id, f, True, sol); b = boites(m, k)
            if inter: modele(id + "_eteint", lambda m: f(m, False), False, sol)
            if g == "libre": R = dict(up=(0, 0), down=(180, 0), north=(90, 0), east=(90, 90), south=(90, 180), west=(90, 270)); etat(id, {(f"allume={'true' if a else 'false'}," if inter else "") + f"facing={d}": var(id if a else id + "_eteint", y, x) for a in ((1, 0) if inter else (1,)) for d, (x, y) in R.items()})
            elif g == "haut": etat(id, {f"facing={d},half={h_}": var(id, y) if h_ == "lower" else var("deco_vide") for d, y in YR.items() for h_ in ("lower", "upper")})
            elif g == "long": etat(id, {f"facing={d},part={p}": var(id, y) if p == "foot" else var("deco_vide") for d, y in YR.items() for p in ("foot", "head")})
            else: etat(id, {(f"allume={'true' if a else 'false'}," if inter else "") + f"facing={d}": var(id if a else id + "_eteint", y) for a in ((1, 0) if inter else (1,)) for d, y in YR.items()})
        ajoute(id, nom, g, o, f=b, **{q: (True if q in ("passe", "inter") else v) for q, v in k.items() if q not in ("f",)})
    # conduite raccordée et garde-corps : pièces assemblées
    modele("conduite_noeud", tuyau_c, False, False); modele("conduite_bras", tuyau_b, False, False)
    def tout(m):
        for r in (0, 180):
            with m.at(ry=r): tuyau_b(m)
    modele("conduite_bord", lambda m: (tuyau_c(m), tout(m)), True, False)
    X = dict(north=(0, 0), east=(0, 90), south=(0, 180), west=(0, 270), up=(270, 0), down=(90, 0)); js(os.path.join(A, "blockstates", "conduite_bord.json"), {"multipart": [{"apply": var("conduite_noeud")}] + [{"when": {d: "true"}, "apply": var("conduite_bras", y, x)} for d, (x, y) in X.items()]}); ajoute("conduite_bord", "Grosse conduite", "tuyau", "structure", f=[[-5, 3, -5, 5, 13, 5]])
    modele("garde_corps_bord", garde, True); js(os.path.join(A, "blockstates", "garde_corps_bord.json"), {"multipart": [{"when": {d: "true"}, "apply": var("garde_corps_bord", y)} for d, y in YR.items()]}); ajoute("garde_corps_bord", "Garde-corps", "garde", "structure", f=[[-8, 0, 6.2, 8, 16, 8]], s="grille")
    autres()
    js(os.path.join(A, "models", "block", "deco_vide.json"), {"textures": {"particle": "rebirth:block/kit_particle"}, "elements": []})
    AT.im.crop((0, 0, 2048, 2048)).save(os.path.join(A, "textures", "block", "kit_deco.png")); print("atlas", AT.cur)
    # l'atlas est à part : les .obj de la déco visent leur propre matière
    O = os.path.join(A, "models", "block", "kit"); open(os.path.join(O, "deco.mtl"), "w").write(open(os.path.join(O, "kit.mtl")).read().replace("rebirth:block/kit\n", "rebirth:block/kit_deco\n"))
    LAMPES = tuple(b["id"] for b in TOUS if b["o"] == "lumiere")   # leur partie lumineuse prend la teinte de l'ambiance
    for n in NOMS:
        for s in ("", "_glass", "_objet", "_objet_glass"):
            p = os.path.join(O, n + s + ".obj")
            if os.path.exists(p): t = open(p).read(); t = t.replace("usemtl kit_glow", "usemtl kit_lampe") if n.startswith(LAMPES) else t; open(p, "w").write(t.replace("kit/kit.mtl", "kit/deco.mtl"))
NOMS = []; _m = modele
def modele(n, *a, **k): NOMS.append(n); return _m(n, *a, **k)

def publier():
    js(os.path.join(D, "deco.json"), TOUS); ids = [b["id"] for b in TOUS]
    for l in ("fr_fr", "en_us"):
        p = os.path.join(A, "lang", l + ".json"); s = open(p).read(); j = json.loads(s)
        for b in TOUS: j["block.rebirth." + b["id"]] = b["nom"] if l == "fr_fr" else EN.get(b["id"], b["id"].replace("_bord", "").replace("_", " ").capitalize())
        open(p, "w").write(json.dumps(j, ensure_ascii=False, indent=2) + ("\n" if s.endswith("\n") else ""))
    for b in TOUS:
        c = [{"condition": "minecraft:survives_explosion"}]; e = {"type": "minecraft:item", "name": "rebirth:" + b["id"]}
        if b["g"] == "haut": c.append({"condition": "minecraft:block_state_property", "block": "rebirth:" + b["id"], "properties": {"half": "lower"}})
        if b["g"] == "long": c.append({"condition": "minecraft:block_state_property", "block": "rebirth:" + b["id"], "properties": {"part": "foot"}})
        if b["g"] == "dalle": e["functions"] = [{"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": "rebirth:" + b["id"], "properties": {"type": "double"}}]}]
        js(os.path.join(D, "loot_table", "blocks", b["id"] + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [e], "conditions": c}], "random_sequence": "rebirth:blocks/" + b["id"]})
        js(os.path.join(D, "recipe", "deco_" + b["id"] + ".json"), {"type": "minecraft:stonecutting", "ingredient": {"item": "rebirth:paroi_bord"}, "result": {"id": "rebirth:" + b["id"], "count": 2 if b["g"] == "dalle" else 1}})
    def tag(p, v):
        q = os.path.join(RES, "data", p); o = json.load(open(q)) if os.path.exists(q) else {"replace": False, "values": []}; o["values"] = [x for x in o["values"] if not (isinstance(x, str) and x.startswith("rebirth:") and x[8:] in ids)] + ["rebirth:" + i for i in v]; js(q, o)
    tag("minecraft/tags/block/mineable/pickaxe.json", ids); tag("rebirth/tags/block/airtight.json", [b["id"] for b in TOUS if b["g"] in ("mur", "sol", "plafond", "lumineux", "vitre", "guide")]); tag("minecraft/tags/block/climbable.json", ["echelle_bord"]); tag("minecraft/tags/block/stairs.json", [b["id"] for b in TOUS if b["g"] == "escalier"]); tag("minecraft/tags/block/slabs.json", [b["id"] for b in TOUS if b["g"] == "dalle"])
def feuillage():
    """Mini-serre et mur végétal : le bâti vient du kit, la verdure des textures du jeu, pour ne pas jurer à côté des vraies plantes."""
    B = os.path.join(A, "models", "block"); T = lambda t: "minecraft:block/" + t; f = lambda t, uv: {"texture": "#" + t, "uv": uv}
    def croix(x, z, t, y=3, h=8):
        o = []
        for a in (45, -45): o.append({"from": [x - h / 2, y, z], "to": [x + h / 2, y + h, z], "shade": False, "rotation": {"origin": [x, y, z], "axis": "y", "angle": a}, "faces": {d: f(t, [0, 0, 16, 16]) for d in ("north", "south")}})
        return o
    js(os.path.join(B, "mini_serre_plantes.json"), {"render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"particle": T("red_tulip"), "a": T("red_tulip"), "b": T("azure_bluet"), "c": T("allium")}, "elements": croix(4, 7, "a") + croix(8, 9.4, "b") + croix(12, 6.8, "c")})
    E = []; rr = random.Random(12)
    for j in range(4):
        for i in range(4): p = rr.choice((1, 2, 2, 3, 4)); t = rr.choice("aaab"); u, v = i * 4, j * 4; E.append({"from": [u, max(1, v), 1.4], "to": [u + 4, min(15, v + 4), 1.4 + p], "faces": {d: f(t, [u, 16 - min(15, v + 4), u + 4, 16 - max(1, v)]) if d == "south" else f(t, [u, 12 - v, u + p, 16 - v] if d in ("east", "west") else [u, 12 - v, u + 4, 12 - v + p]) for d in ("south", "east", "west", "up", "down")}})
    js(os.path.join(B, "mur_vegetal_feuilles.json"), {"render_type": "minecraft:cutout", "textures": {"particle": T("azalea_leaves"), "a": T("azalea_leaves"), "b": T("flowering_azalea_leaves")}, "elements": E})
    for id, p, dy in (("mini_serre", "mini_serre_plantes", 180), ("mur_vegetal", "mur_vegetal_feuilles", 180)):
        js(os.path.join(A, "blockstates", id + ".json"), {"multipart": [{"when": {"facing": d}, "apply": q} for d, y in YR.items() for q in (var(id, y), var(p, (y + dy) % 360))]})
EN = {}
if __name__ == "__main__":
    plates(); garnir(); feuillage(); publier(); autres_donnees(); cameleons(); I = PL["m"]
    for i in range(0, len(I), 30): tile(I[i:i + 30], f"/tmp/kit/deco_{i // 30}.png", 6)
    print(len(TOUS), "blocs de déco,", len(I), "modèles")
