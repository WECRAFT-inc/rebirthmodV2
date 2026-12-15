"""Postes informatiques repris de NTM Doors (LGPL-3.0) : bureaux et écrans en modèles de blocs.

  python3 tools/ntm/port_computers.py <ntmdoors.jar dézippé>

Copie les modèles (textures renommées rebirth:block/ntm/…), écrit l'état de bloc du poste multi-blocs
(computer_desk : facing × setup × layer × column) et celui de l'ordinateur simple (meridian_computer : écran NTM).
"""
import json, os, shutil, sys

SRC = sys.argv[1]
NA = os.path.join(SRC, "assets", "ntmdoors")
A = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "rebirth")
os.makedirs(f"{A}/models/block/ntm", exist_ok=True)
os.makedirs(f"{A}/textures/block/ntm", exist_ok=True)

# setup → {(layer, column): modèle NTM}
SETUPS = {
    "single": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "right"): "dual_monitor_setup_bottom_right",
               ("middle", "left"): "single_monitor_middle_left", ("middle", "right"): "single_monitor_middle_right"},
    "dual": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "center"): "dual_monitor_setup_bottom_center", ("bottom", "right"): "dual_monitor_setup_bottom_right",
             ("middle", "left"): "dual_monitor_setup_middle_left", ("middle", "center"): "dual_monitor_setup_middle_center", ("middle", "right"): None},
    "quad": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "right"): "dual_monitor_setup_bottom_right",
             ("middle", "left"): "dual_monitor_2x2_middle_left", ("middle", "right"): "dual_monitor_2x2_middle_right"},
    "triple": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "center"): "dual_monitor_setup_bottom_center", ("bottom", "right"): "dual_monitor_setup_bottom_right",
               ("middle", "left"): "dual_monitor_setup_middle_left", ("middle", "center"): "dual_monitor_setup_middle_center", ("middle", "right"): "monitor_1x3_right"},
    "wall": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "center"): "dual_monitor_setup_bottom_center", ("bottom", "right"): "dual_monitor_setup_bottom_right",
             ("middle", "left"): "monitor_setup_middle_left", ("middle", "center"): "monitor_setup_middle_center", ("middle", "right"): "monitor_setup_middle_right",
             ("top", "left"): "monitor_setup_top_left", ("top", "center"): "monitor_setup_top_center", ("top", "right"): "monitor_setup_top_right"},
    "desk2": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "right"): "dual_monitor_setup_bottom_right"},
    "desk3": {("bottom", "left"): "dual_monitor_setup_bottom_left", ("bottom", "center"): "dual_monitor_setup_bottom_center", ("bottom", "right"): "dual_monitor_setup_bottom_right"},
}
textures = set()


def port_model(name):
    m = json.load(open(f"{NA}/models/block/{name}.json"))
    if m.get("parent", "").startswith("ntmdoors:"):
        port_model(m["parent"].split(":")[1].split("/")[-1])
        m["parent"] = "rebirth:block/ntm/" + m["parent"].split("/")[-1].split(":")[-1]
    for k, v in list(m.get("textures", {}).items()):
        if v.startswith("ntmdoors:blocks/"):
            t = v.split("/")[-1]
            textures.add(t)
            m["textures"][k] = "rebirth:block/ntm/" + t
    json.dump(m, open(f"{A}/models/block/ntm/{name}.json", "w"))


used = {mdl for s in SETUPS.values() for mdl in s.values() if mdl} | {"single_monitor", "single_desk"}
for n in used: port_model(n)
for t in textures: shutil.copy(f"{NA}/textures/blocks/{t}.png", f"{A}/textures/block/ntm/{t}.png")
json.dump({"textures": {"particle": "rebirth:block/ntm/desk_frame"}, "elements": []}, open(f"{A}/models/block/ntm/empty.json", "w"))

ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
v = {}
for f, y in ROT.items():
    for setup, parts in SETUPS.items():
        for layer in ("bottom", "middle", "top"):
            for col in ("left", "center", "right"):
                mdl = parts.get((layer, col))
                e = {"model": "rebirth:block/ntm/" + (mdl or "empty")}
                if y: e["y"] = y
                v[f"column={col},facing={f},layer={layer},setup={setup}"] = e
json.dump({"variants": v}, open(f"{A}/blockstates/computer_desk.json", "w"))
# objets : vue d'ensemble NTM
for setup, item in (("single", "single_monitor_setup_item"), ("dual", "dual_monitor_setup_item"), ("quad", "dual_monitor_setup_2x2_item"),
                    ("triple", "triple_monitor_setup_item"), ("wall", "monitor_setup_item"), ("desk2", "dual_monitor_setup_item"), ("desk3", "triple_monitor_setup_item")):
    port_model(item)
    if setup.startswith("desk"):
        # bureau nu : le modèle d'objet sans les écrans
        m = json.load(open(f"{A}/models/block/ntm/{item}.json"))
        m["elements"] = [e for e in m["elements"] if e["to"][1] <= 8.5 or e["from"][1] < 1.6]
        json.dump(m, open(f"{A}/models/block/ntm/{item}_{setup}.json", "w"))
        item = f"{item}_{setup}"
    json.dump({"parent": f"rebirth:block/ntm/{item}"}, open(f"{A}/models/item/computer_{setup}.json", "w"))
# ordinateur simple : écran NTM
mc = json.load(open(f"{A}/blockstates/meridian_computer.json"))
for k, e in mc["variants"].items(): e["model"] = "rebirth:block/ntm/single_monitor"
json.dump(mc, open(f"{A}/blockstates/meridian_computer.json", "w"), indent=1)
json.dump({"parent": "rebirth:block/ntm/single_monitor"}, open(f"{A}/models/item/meridian_computer.json", "w"))
print(len(used), "modèles,", len(textures), "textures")
