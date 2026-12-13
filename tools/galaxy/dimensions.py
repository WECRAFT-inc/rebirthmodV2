"""Une dimension par planète du catalogue réel : relief par bruit (collines, dunes, banquise, mers de lave,
îles flottantes des géantes gazeuses), palette de blocs selon le style, plaques de Rethium sur les mondes envahis.
python3 dimensions.py  →  src/main/resources/data/rebirth/{dimension, worldgen/noise_settings, worldgen/biome}"""
import json, os, hashlib
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "rebirth")
CAT = json.load(open(os.path.join(ROOT, "meridian", "shared", "nav-default.json")))

def h(s, n): return int(hashlib.md5(s.encode()).hexdigest(), 16) % n
def B(name): return {"Name": "minecraft:" + name}

# style → (dessus, dessous, profond, fluide, niveau de mer, relief, type)
STYLES = {
    "earth":        ("grass_block", "dirt", "stone", "water", 70, 0.7, "terre"),
    "desert_red":   ("red_sand", "red_sandstone", "terracotta", "air", 0, 0.55, "terre"),
    "rocky_dark":   ("smooth_basalt", "deepslate", "deepslate", "air", 0, 1.0, "terre"),
    "rocky_grey":   ("gravel", "andesite", "stone", "air", 0, 0.8, "terre"),
    "tidal":        ("tuff", "stone", "deepslate", "air", 0, 0.6, "terre"),
    "toxic_yellow": ("yellow_terracotta", "terracotta", "stone", "air", 0, 0.5, "terre"),
    "ice_blue":     ("packed_ice", "blue_ice", "stone", "air", 0, 0.7, "terre"),
    "ice_white":    ("snow_block", "packed_ice", "stone", "air", 0, 0.6, "terre"),
    "ice_grey":     ("snow_block", "tuff", "deepslate", "air", 0, 0.7, "terre"),
    "ocean":        ("sand", "sandstone", "stone", "water", 92, 0.6, "terre"),
    "ocean_cold":   ("gravel", "stone", "deepslate", "water", 92, 0.6, "terre"),
    "ocean_ice":    ("packed_ice", "gravel", "stone", "water", 90, 0.55, "terre"),
    "lava":         ("basalt", "blackstone", "blackstone", "lava", 52, 0.8, "terre"),
    "lava_methane": ("blackstone", "basalt", "deepslate", "lava", 52, 0.7, "terre"),
    "io":           ("yellow_concrete_powder", "yellow_terracotta", "basalt", "lava", 52, 0.6, "terre"),
    "gas_orange":   ("orange_terracotta", "white_terracotta", "terracotta", "air", 0, 0, "gaz"),
    "gas_pale":     ("white_terracotta", "light_gray_terracotta", "terracotta", "air", 0, 0, "gaz"),
    "gas_blue":     ("light_blue_terracotta", "cyan_terracotta", "terracotta", "air", 0, 0, "gaz"),
    "gas_purple":   ("purple_terracotta", "magenta_terracotta", "terracotta", "air", 0, 0, "gaz"),
}

def gradient(y0, y1, v0, v1):
    return {"type": "minecraft:y_clamped_gradient", "from_y": y0, "to_y": y1, "from_value": v0, "to_value": v1}

def noise(name, xz, y, sx, sz):
    return {"type": "minecraft:shifted_noise", "noise": "minecraft:" + name, "xz_scale": xz, "y_scale": y,
            "shift_x": sx, "shift_y": 0.0, "shift_z": sz}

def add(a, b): return {"type": "minecraft:add", "argument1": a, "argument2": b}
def mul(a, b): return {"type": "minecraft:mul", "argument1": a, "argument2": b}

def density(pid, kind, relief):
    sx, sz = float(h(pid + "x", 20000) - 10000), float(h(pid + "z", 20000) - 10000)
    if kind == "gaz":
        # couche de nuages solides en îles flottantes entre 100 et 150, et un pont dense tout en bas (on ne tombe pas dans le vide)
        band = add(gradient(90, 112, -1.2, 0.0), gradient(132, 156, 0.0, -1.2))
        islands = add(band, add(mul(0.9, noise("jagged", 1.4, 1.2, sx, sz)), -0.15))
        floor = gradient(24, 34, 1.0, -1.0)
        return {"type": "minecraft:max", "argument1": islands, "argument2": floor}
    ground = 80 + h(pid + "g", 12)
    base = gradient(ground - 50, ground + 50, 1.0, -1.0)
    hills = mul(0.45 * relief, noise("continentalness", 0.9 + h(pid + "s", 60) / 100, 0.0, sx, sz))
    peaks = mul(0.3 * relief, noise("ridge", 1.6, 0.0, sz, sx))
    detail = mul(0.06, noise("jagged", 4.0, 0.0, sx, sz))
    return add(base, add(hills, add(peaks, detail)))

def surface(top, under, deep, rethium, pid):
    seq = [{"type": "minecraft:condition",
            "if_true": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
                        "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}},
            "then_run": {"type": "minecraft:block", "result_state": B("bedrock")}}]
    floor = {"type": "minecraft:stone_depth", "offset": 0, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}
    if rethium:
        # plaques de Rethium (améthyste, terre cuite violette) sur le sol des mondes envahis
        seq.append({"type": "minecraft:condition", "if_true": floor, "then_run": {"type": "minecraft:sequence", "sequence": [
            {"type": "minecraft:condition", "if_true": {"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": 0.35, "max_threshold": 10.0},
             "then_run": {"type": "minecraft:block", "result_state": B("amethyst_block")}},
            {"type": "minecraft:condition", "if_true": {"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": 0.05, "max_threshold": 10.0},
             "then_run": {"type": "minecraft:block", "result_state": B("purple_terracotta")}}]}})
    seq.append({"type": "minecraft:condition", "if_true": floor, "then_run": {"type": "minecraft:block", "result_state": B(top)}})
    seq.append({"type": "minecraft:condition",
                "if_true": {"type": "minecraft:stone_depth", "offset": 3, "surface_type": "floor", "add_surface_depth": True, "secondary_depth_range": 0},
                "then_run": {"type": "minecraft:block", "result_state": B(under)}})
    return {"type": "minecraft:sequence", "sequence": seq}

def noise_settings(p, st):
    top, under, deep, fluid, sea, relief, kind = st
    zero = 0.0
    router = {k: zero for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation",
                                "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}
    d = density(p["id"], kind, relief)
    router["initial_density_without_jaggedness"] = d
    router["final_density"] = {"type": "minecraft:interpolated", "argument": d}
    fluid_state = B("water") if fluid == "water" else B("lava") if fluid == "lava" else B("air")
    return {"sea_level": sea, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False,
            "legacy_random_source": False, "default_block": B(deep), "default_fluid": fluid_state,
            "noise": {"min_y": 0, "height": 384, "size_horizontal": 1, "size_vertical": 2},
            "noise_router": router, "spawn_target": [], "surface_rule": surface(top, under, deep, p.get("rethium"), p["id"])}

def biome(p):
    c = int(p.get("atmosphere", "#8899aa").lstrip("#"), 16)
    r, g, b = c >> 16 & 255, c >> 8 & 255, c & 255
    fog = (int(r * 0.75) << 16) | (int(g * 0.75) << 8) | int(b * 0.75)
    cold = p["style"].startswith("ice") or p["style"] == "ocean_ice"
    return {"has_precipitation": False, "temperature": -0.5 if cold else 0.8, "downfall": 0.0,
            "effects": {"sky_color": c, "fog_color": fog, "water_color": 0x3F76E4 if p["style"] != "lava" else 0xFF6A00,
                        "water_fog_color": 0x050533, "grass_color": 0x6FA040,
                        "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
            "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []}

def dim_type(p):
    if p["style"] in ("tidal",): return "rebirth:planet_locked"
    return "rebirth:planet"

made = []
for s in CAT["systems"]:
    for p in s["planets"]:
        dim = p["dimension"]
        if not dim.startswith("rebirth:") or dim == "rebirth:rethium": continue
        name = dim.split(":")[1]
        st = STYLES.get(p["style"], STYLES["rocky_grey"])
        bpath = os.path.join(DATA, "worldgen", "biome", f"planet_{name}.json")
        if not os.path.exists(bpath) or json.load(open(bpath)).get("rebirth_generated", True):
            json.dump(biome(p), open(bpath, "w"), indent=2)
        os.makedirs(os.path.join(DATA, "worldgen", "noise_settings"), exist_ok=True)
        json.dump(noise_settings(p, st), open(os.path.join(DATA, "worldgen", "noise_settings", f"planet_{name}.json"), "w"), indent=1)
        json.dump({"type": dim_type(p), "generator": {"type": "minecraft:noise", "settings": f"rebirth:planet_{name}",
                   "biome_source": {"type": "minecraft:fixed", "biome": f"rebirth:planet_{name}"}}},
                  open(os.path.join(DATA, "dimension", f"{name}.json"), "w"), indent=2)
        made.append(name)
print(len(made), "dimensions")
