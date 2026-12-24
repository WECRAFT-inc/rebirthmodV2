"""Recettes des objets qui n'en avaient pas : sécurité, fenêtres, bâtons lumineux, passerelle, ordinateurs, circuit des gaz.
python3 tools/recettes.py : n'écrit que les recettes absentes (les objets d'admin et de récolte n'en ont volontairement pas)."""
import json, os, re, sys
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "rebirth", "recipe")
M = {"I": "minecraft:iron_ingot", "B": "minecraft:iron_block", "G": "minecraft:glass", "V": "minecraft:glass_pane", "R": "minecraft:redstone", "D": "minecraft:redstone_block", "C": "minecraft:copper_ingot", "O": "minecraft:gold_ingot", "Q": "minecraft:quartz",
     "T": "minecraft:comparator", "E": "minecraft:ender_eye", "L": "minecraft:glowstone_dust", "P": "minecraft:piston", "H": "minecraft:hopper", "K": "minecraft:stone_button", "S": "minecraft:obsidian", "W": "minecraft:gray_wool", "A": "minecraft:amethyst_shard",
     "F": "rebirth:flatscreen", "Y": "rebirth:gas_pipe", "X": "rebirth:exotite", "N": "minecraft:diamond", "J": "minecraft:compass", "Z": "minecraft:blaze_powder", "U": "minecraft:gunpowder", "M": "minecraft:observer", "o": "minecraft:slime_ball", "b": "minecraft:bone_meal", "c": "rebirth:carbon"}
def shaped(rows, n=1, cat="redstone", **kw):
    k = {c: {"item": kw.get(c, M.get(c))} for c in sorted(set("".join(rows)) - {" "})}
    return {"type": "minecraft:crafting_shaped", "category": cat, "pattern": rows, "key": k, "result": {"id": None, "count": n}}
def loose(items, n=1, cat="misc"): return {"type": "minecraft:crafting_shapeless", "category": cat, "ingredients": [{"item": i} for i in items], "result": {"id": None, "count": n}}
out = {
    "keypad": shaped(["IKI", "KRK", "IKI"], 1), "biometric_reader": shaped(["IVI", "RER", "ITI"], 1), "multi_reader": loose(["rebirth:keypad", "rebirth:biometric_reader", "rebirth:card_reader_unlinked"], 1, "redstone"),
    "motion_module": shaped(["IMI", "RTR"], 2), "thermite_charge": shaped(["IUI", "UZU", "IRI"], 2), "safe": shaped(["BIB", "I I", "BKB"], 1, "misc"), "safe_biometric": loose(["rebirth:safe", "rebirth:biometric_reader"], 1),
    "force_field_generator": shaped(["AXA", "RDR", "BBB"], 1), "hull_patch": shaped(["III", "ICI", "III"], 4, "building"), "door_tool": shaped([" II", " RI", "O  "], 1, "equipment"),
    "compressor": shaped(["IYI", "PRP", "IDI"], 1, "misc"), "condenser": shaped(["IYI", "CCC", "IDI"], 1, "misc"), "bottler": shaped(["IYI", "GHG", "IDI"], 1, "misc"), "depressurizer": shaped(["IVI", "PRP", "IYI"], 1), "directional_pipe": loose(["rebirth:gas_pipe", "minecraft:repeater"], 1, "redstone"),
    "biowaste": shaped(["IHI", "I I", "III"], 1, "misc", I="minecraft:copper_ingot"), "fertilizer": loose(["minecraft:bone_meal", "minecraft:bone_meal", "minecraft:clay_ball"], 4), "medicine": loose(["minecraft:glass_bottle", "minecraft:sugar", "minecraft:glistering_melon_slice"], 2),
    "bridge_command_chair": shaped(["W I", "WTW", "IDI"], 1, "building"), "bridge_holotable": shaped(["VAV", "IEI", "BDB"], 1, "building"),
    "door_plate": shaped(["III", " K "], 2, "building"), "ship_sign": shaped(["III", "ILI"], 3, "building"), "memorial_plaque": shaped(["OOO", "OIO"], 1, "building"),
    "computer_single": shaped([" F ", "IRI"], 1, "misc"), "computer_dual": shaped(["F F", "IRI"], 1, "misc"), "computer_triple": shaped(["FFF", "IRI"], 1, "misc"), "computer_quad": shaped(["F F", "F F", "IRI"], 1, "misc"), "computer_wall": shaped(["FI", "IR"], 1, "misc"),
    "computer_desk2": shaped(["F F", "III", "I I"], 1, "misc"), "computer_desk3": shaped(["FFF", "III", "I I"], 1, "misc"),
}
for n, c in (("navigation", "J"), ("engines", "Z"), ("sensors", "M"), ("comms", "N"), ("tactical", "S")): out["bridge_" + n] = shaped([" F ", f"I{c}I", "IDI"], 1, "building"); out[f"bridge_{n}_wide"] = loose([f"rebirth:bridge_{n}", f"rebirth:bridge_{n}"], 1, "building")
for n, d in (("blanc", "white"), ("bleu", "blue"), ("orange", "orange"), ("rouge", "red"), ("vert", "lime"), ("violet", "purple")): out["glowstick_" + n] = shaped(["V", "L", "d"], 4, "misc", d=f"minecraft:{d}_dye")
# fenêtres : plus la baie est grande, plus elle demande de verre, d'acier et de quartz
src = open(os.path.join(R, "..", "..", "..", "..", "java", "fr", "wecraft", "rebirth", "window", "WindowKind.java")).read()
PAT = {"ROUND": ["IGI", "GqG", "IGI"], "HEX": ["GIG", "IqI", "GIG"], "OCTA": ["IGI", "IqI", "IGI"], "DIAMOND": [" G ", "GqG", " I "], "PILL": ["III", "GqG", "III"], "ROUNDED": ["GGG", "IqI", "GGG"], "ARCH": ["GIG", "GqG", "IGI"], "RECT": ["GGG", "GqG", "III"]}
WIN = re.findall(r'\("(\w+)", "[^"]+", Shape\.(\w+), (\d+), (\d+), Deco\.(\w+)\)', src); seen = {}
for i, s, w, h, d in WIN:
    a = int(w) * int(h); big = a > 9; q = "minecraft:quartz" if a <= 2 else "minecraft:quartz_block" if a <= 9 else "minecraft:iron_block" if a <= 24 else "minecraft:diamond"
    rows = PAT[s]; key = (tuple(rows), q)
    if key in seen:      # même tracé : la fenêtre voisine sert de base, avec une décoration qui la distingue
        extra = ["minecraft:iron_bars", "minecraft:copper_ingot", "minecraft:iron_nugget", "minecraft:gold_nugget", "minecraft:iron_trapdoor"][seen[key][1]]; seen[key][1] += 1; out["window_" + i] = loose(["rebirth:window_" + seen[key][0], extra], 1, "building")
    else: seen[key] = [i, 0]; out["window_" + i] = shaped(rows, 1, "building", q=q)
# portes : une recette de départ par famille, puis chaque taille s'obtient en agrandissant la précédente (avant, plusieurs tailles partageaient la même recette)
FAM = [["1x1", "1x2", "2x2", "2x3", "3x3"], ["4x3", "4x4", "5x4", "5x5", "6x4", "7x4", "6x5", "7x5", "8x5", "7x6", "8x6", "9x6", "10x6", "11x7", "12x7", "13x12"]]
FORCE = {}
for f in FAM:
    for a, b in zip(f, f[1:]): FORCE["pressure_door_" + b] = loose(["rebirth:pressure_door_" + a, "minecraft:iron_ingot" if f is FAM[0] else "minecraft:iron_block"], 1, "redstone")
FORCE["pressure_door_26x24"] = loose(["rebirth:pressure_door_13x12"] * 2 + ["minecraft:iron_block", "minecraft:piston"], 1, "redstone"); out.update(FORCE)
if __name__ == "__main__":
    n = 0; items = {f[:-5] for f in os.listdir(os.path.join(R, "..", "..", "..", "assets", "rebirth", "models", "item"))}
    for k, r in out.items():
        assert k in items, k
        for v in list(r.get("key", {}).values()) + r.get("ingredients", []): assert v["item"] and (not v["item"].startswith("rebirth:") or v["item"][8:] in items), (k, v)
        p = os.path.join(R, k + ".json"); r["result"]["id"] = "rebirth:" + k
        if not os.path.exists(p) or "-f" in sys.argv or k in FORCE: json.dump(r, open(p, "w"), ensure_ascii=False, indent=2); n += 1
    keys = {}
    for f in sorted(os.listdir(R)):   # deux recettes identiques se masqueraient
        j = json.load(open(os.path.join(R, f))); s = json.dumps([j.get("pattern"), j.get("key"), sorted(i.get("item", "") for i in j.get("ingredients", []))], sort_keys=True)
        if s in keys: print("CONFLIT", f, keys[s])
        keys[s] = f
    print(n, "recettes écrites")
