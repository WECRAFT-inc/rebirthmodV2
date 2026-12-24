"""Écrit tout ce qui vient de donnees.py : textures, modèles, butins, étiquettes, noms, dimensions, biomes et data/rebirth/mondes.json.
python3 generer.py   (puis python3 ../galaxy/construire.py pour le catalogue de navigation)"""
import json, os, glob
import numpy as np
from PIL import Image
from donnees import W, F
from reliefs import relief, NOISES
import textures as T
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources"); A = os.path.join(R, "assets", "rebirth"); D = os.path.join(R, "data", "rebirth")
def dump(p, o, **k): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), ensure_ascii=False, **k)
def png(name, im): p = os.path.join(A, "textures", "block", "monde", name + ".png"); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)
tex = lambda n: "rebirth:block/monde/" + n
SOFT = {"sable": "shovel", "terre": "shovel", "neige": "shovel", "bois": "axe", "mousse": "hoe", "laine": "hoe", "herbe": None}
LIBRE = {"sable", "mousse", "alveoles", "craquele", "bulles", "taches", "facettes", "feuilles"}   # textures sans sens : on les tourne au hasard, le damier disparaît

def frange(top, rock, seed):
    """Flanc d'un bloc de surface : la matière du dessus déborde en frange irrégulière sur la roche."""
    r = np.random.RandomState(T.hash_(seed) % 2 ** 31); a, b = np.array(top), np.array(rock).copy(); H = 3 + np.round(np.convolve(np.tile(r.rand(16), 3), [.25, .5, .25], "same")[16:32] * 4.4 - .8).astype(int)
    for x in range(16):
        n = max(2, H[x]); b[:n, x] = a[:n, x]; b[n - 1, x, :3] = b[n - 1, x, :3] * .72
        if n < 16: b[n, x, :3] = b[n, x, :3] * .7
    return Image.fromarray(b)
def lueur(im, thr):
    """Les texels clairs seuls, pour la couche qui brille dans le noir."""
    a = np.array(im); l = a[..., :3].astype(float) @ [.3, .55, .15]; a[..., 3] = np.where((l > np.quantile(l[a[..., 3] > 0], thr)) & (a[..., 3] > 0), 255, 0); return Image.fromarray(a)

FACES = ("down", "up", "north", "south", "west", "east")
def cube(textures, glow, rt=None):
    m = {"parent": "minecraft:block/block", "textures": dict(textures, particle=textures.get("side", textures.get("all")))}
    if rt or glow: m["render_type"] = rt or "minecraft:cutout"
    pick = lambda f: "#all" if "all" in textures else "#top" if f == "up" else "#bottom" if f == "down" else "#side"
    e = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": pick(f), "cullface": f} for f in FACES}}]
    if glow: m["textures"]["glow"] = glow; e.append({"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15}, "faces": {f: {"texture": "#glow", "cullface": f} for f in FACES}})
    m["elements"] = e; return m
def croix(t, bright):
    q = {"neoforge_data": {"block_light": 12, "sky_light": 12}} if bright else {}
    rot = lambda a: {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}
    return {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout", "textures": {"particle": t, "cross": t}, "elements": [
        dict({"from": [.8, 0, 8], "to": [15.2, 16, 8], "rotation": rot(0), "shade": False, "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "south": {"uv": [0, 0, 16, 16], "texture": "#cross"}}}, **q),
        dict({"from": [8, 0, .8], "to": [8, 16, 15.2], "rotation": rot(0), "shade": False, "faces": {"west": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "east": {"uv": [0, 0, 16, 16], "texture": "#cross"}}}, **q)]}

for old in glob.glob(os.path.join(A, "textures/block/monde/*.png")) + glob.glob(os.path.join(A, "models/block/monde/*.json")): os.remove(old)
tags = {"pickaxe": [], "shovel": [], "axe": [], "hoe": []}; lang = {}
for w in W:
    rock = w["blocs"][1]
    for i, (id, nom, rec, c1, c2, o) in enumerate(w["blocs"]):
        k = o.get("k", "plein"); im = T.make(rec, c1, c2, id); lum = o.get("l", 0); lang["block.rebirth." + id] = nom; models = [id]
        if k in ("plante", "cristal"):
            png(id, im); dump(f"{A}/models/block/monde/{id}.json", croix(tex(id), lum >= 3))
            dump(f"{A}/models/item/{id}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex(id)}})
        else:
            rt = None
            if k == "verre":
                a = np.array(im)
                if (a[..., 3] == 0).any(): rt = "minecraft:cutout"
                else: a[..., 3] = np.where(a[..., :3].sum(-1) > np.quantile(a[..., :3].sum(-1), .8), 235, 168); im = Image.fromarray(a); rt = "minecraft:translucent"
            glow = None
            if lum >= 3 and k != "verre": png(id + "_lueur", lueur(im, .80 if rec in ("yeux", "glyphes", "craquele", "anneaux") else .86)); glow = tex(id + "_lueur")
            png(id, im); variants = [""]
            if i == 0 and rec in ("sable", "mousse", "taches", "bulles", "fibres") and k == "plein":
                rim = T.make(rock[2], rock[3], rock[4], rock[0]); png(id + "_flanc", frange(im, rim, id)); t = {"top": tex(id), "side": tex(id + "_flanc"), "bottom": tex(rock[0])}
                dump(f"{A}/models/block/monde/{id}.json", cube(t, None))
            else:
                dump(f"{A}/models/block/monde/{id}.json", cube({"all": tex(id)}, glow, rt))
                if i == 1 or rec in ("strates", "plaques", "facettes") and k == "plein":   # seconde variante de la roche : le mur ne se répète pas
                    png(id + "_b", T.make(rec, c1, c2, id + "b")); dump(f"{A}/models/block/monde/{id}_b.json", cube({"all": tex(id + "_b")}, glow and None)); 
                    if not glow: models.append(id + "_b")
            dump(f"{A}/models/item/{id}.json", {"parent": "rebirth:block/monde/" + id})
            tool = SOFT.get(o.get("s"), "pickaxe")
            if tool: tags[tool].append("rebirth:" + id)
        free = k == "plein" and rec in LIBRE
        v = [dict({"model": "rebirth:block/monde/" + m}, **({"y": y} if y else {})) for m in models for y in ((0, 90, 180, 270) if free else (0,))]
        dump(f"{A}/blockstates/{id}.json", {"variants": {"": v if len(v) > 1 else v[0]}})
        dump(f"{D}/loot_table/blocks/{id}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": o.get("d", "rebirth:" + id)}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for t, l in tags.items():
    p = os.path.join(R, "data/minecraft/tags/block/mineable", t + ".json"); j = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
    ours = {"rebirth:" + b[0] for w in W for b in w["blocs"]}; j["values"] = [v for v in j["values"] if v not in ours] + l; dump(p, j, indent=2)
for f in F: lang["espece.rebirth." + f["id"]] = f["nom"]
for L in ("fr_fr", "en_us"):
    p = f"{A}/lang/{L}.json"; j = json.load(open(p)); j.update(lang); dump(p, j, indent=2)

# ---------------------------------------------------------------- dimensions
B = lambda n: {"Name": n if ":" in n else "rebirth:" + n}; floor = lambda off, deep=False: {"type": "minecraft:stone_depth", "offset": off, "surface_type": "floor", "add_surface_depth": deep, "secondary_depth_range": 0}
cond = lambda c, *r: {"type": "minecraft:condition", "if_true": c, "then_run": r[0] if len(r) == 1 else {"type": "minecraft:sequence", "sequence": list(r)}}; blk = lambda n: {"type": "minecraft:block", "result_state": B(n)}
thr = lambda n, a, b=10.: {"type": "minecraft:noise_threshold", "noise": n, "min_threshold": a, "max_threshold": b}
above = lambda y: {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": 0, "add_stone_depth": False}
for n, (o, a) in NOISES.items(): dump(f"{D}/worldgen/noise/{n}.json", {"firstOctave": o, "amplitudes": a})
TACHE = {"mars": "roche_rouille", "gliese_581c": "sel_gris", "trappist_1b": "scorie", "kepler_442b": "terre_de_kepler", "mercure": "roche_vitrifiee", "wolf_1061_c": "gres_peigne", "gliese_1061_d": "os_de_monde", "kepler_186_f": "humus_gris", "cancri_55_e": "suie_tassee", "gj_1214_b": "galet_noir", "kepler_452_b": "limaille", "tau_ceti_f": "muscle", "ross_128_b": "ardoise_nocturne", "kepler_22_b": "gres_de_rive", "trappist_1e": "pierre_de_suie", "toi_700_d": "terre", "venus": "neige_de_plomb"}
def surface(w):
    id = w["id"]; s, r = w["blocs"][0][0], w["blocs"][1][0]
    seq = [cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, blk("minecraft:bedrock"))]
    if id == "venus": seq += [cond(above(160), cond(floor(0), cond(thr("minecraft:surface", .45), blk("coussin_de_gaz"))), blk("ecume_dure"))]
    if id == "trappist_1b": seq += [cond(floor(0, True), cond(thr("minecraft:surface", .22), blk("scorie")))]          # îlots de roche ferme dans la croûte
    if id == "trappist_1b": seq += [cond({"type": "minecraft:not", "invert": {"type": "minecraft:steep"}}, cond(floor(0), blk(s)), cond(floor(2), blk("minecraft:lava")))]
    if id == "kepler_22_b": seq += [cond(floor(7), blk(s))]
    if id == "lhs_1140_b" or id == "kepler_62_e": seq += [cond(floor(0), cond({"type": "minecraft:not", "invert": above(w["mer"][1] - 2)}, blk(r)))]
    if id == "kepler_62_e": s = r
    t = TACHE.get(id)
    if t and t in {b[0] for b in w["blocs"]}: seq += [cond(floor(0), cond(thr("minecraft:surface", .32), blk(t)))]
    seq += [cond(floor(0), blk(s))]
    if w["blocs"][0][2] in ("sable", "craquele") and id != "trappist_1b": seq += [cond(floor(2, True), blk(s))]
    return {"type": "minecraft:sequence", "sequence": seq}
HEURE = {"proxima_b": 23250, "ross_128_b": 18000, "toi_700_d": 12500, "teegarden_b": 13000, "trappist_1b": 12700, "trappist_1e": 1200, "trappist_1g": 700, "lhs_1140_b": 6000, "gliese_581c": 5200, "wasp_12_b": 11800, "k2_18_b": 1500, "gj_1214_b": 6000, "cancri_55_e": 13200}
AIR = {"mercure"}
kinds = {}
for w in W:
    id = w["id"]; st = relief(id, *w["relief"], w["mer"]); z = 0.0
    router = {k: z for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}
    router["initial_density_without_jaggedness"] = st; router["final_density"] = {"type": "minecraft:interpolated", "argument": st}; mer = w["mer"]
    dump(f"{D}/worldgen/noise_settings/planet_{id}.json", {"sea_level": mer[1] if mer else 0, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": B(w["blocs"][1][0]),
        "default_fluid": {"Name": "minecraft:" + mer[0], "Properties": {"level": "0"}} if mer else B("minecraft:air"), "noise": {"min_y": 0, "height": 384, "size_horizontal": 1, "size_vertical": 1 if w["relief"][0] in ("terrasses", "plaques", "creux", "arches", "iles", "deux_etages") else 2}, "noise_router": router, "spawn_target": [], "surface_rule": surface(w)}, indent=1)
    c = lambda s: int(s.lstrip("#"), 16); eau = {"lhs_1140_b": 0x2a8aa8, "luyten_b": 0x2a7aff, "k2_18_b": 0x4a90a8, "kepler_62_e": 0x3aa890, "kepler_442b": 0x5aa0c0, "gj_1214_b": 0x6a9a98, "proxima_b": 0x7a6a90}.get(id, 0x3F76E4)
    dump(f"{D}/worldgen/biome/planet_{id}.json", {"has_precipitation": False, "temperature": -.5 if w["t"] < -20 else .8, "downfall": 0.0, "effects": {"sky_color": c(w["ciel"]), "fog_color": c(w["brume"]), "water_color": eau, "water_fog_color": (eau >> 2) & 0x3f3f3f, "grass_color": 0x6FA040,
        "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}}, "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": [[], [], [], [], [], [], [], [], [], ["rebirth:monde"]]}, indent=2)
    dt = "rebirth:planet_vide" if id in AIR else f"rebirth:planet_{HEURE[id]}" if id in HEURE else "rebirth:planet"
    dump(f"{D}/dimension/{id}.json", {"type": dt, "generator": {"type": "minecraft:noise", "settings": f"rebirth:planet_{id}", "biome_source": {"type": "minecraft:fixed", "biome": f"rebirth:planet_{id}"}}}, indent=2)
base = json.load(open(f"{D}/dimension_type/planet_locked.json")); base["effects"] = "rebirth:planete"
for t in set(HEURE.values()): dump(f"{D}/dimension_type/planet_{t}.json", dict(base, fixed_time=t, ambient_light=.07 if t == 18000 else .13 if t > 12000 and t < 23000 else 0.0), indent=2)
q = {k: v for k, v in base.items() if k != "fixed_time"}; dump(f"{D}/dimension_type/planet.json", q, indent=2); dump(f"{D}/dimension_type/planet_vide.json", dict(q, effects="rebirth:space", ambient_light=.06), indent=2)
dump(f"{D}/worldgen/configured_feature/monde.json", {"type": "rebirth:monde", "config": {}}); dump(f"{D}/worldgen/placed_feature/monde.json", {"feature": "rebirth:monde", "placement": [{"type": "minecraft:biome"}]})
# ---------------------------------------------------------------- ce que le mod lit
out = {"mondes": [{**{k: w[k] for k in ("id", "planete", "titre", "loi", "brume", "brins", "texte", "danger", "conseil", "butin")}, "nuit": w["nuit"], "mer": w["mer"][1] if w["mer"] else 0,
    "blocs": [{"id": b[0], "nom": b[1], "c1": b[3], "c2": b[4], "k": b[5].get("k", "plein"), "l": b[5].get("l", 0), "h": b[5].get("h", 1.2), "s": b[5].get("s", "pierre"), "x": b[5].get("x", "")} for b in w["blocs"]],
    "deco": [list(d) for d in w["deco"]]} for w in W], "especes": F}
dump(f"{D}/mondes.json", out, indent=1)
print(len(W), "mondes,", len(lang) - len(F), "blocs,", len(F), "espèces")
