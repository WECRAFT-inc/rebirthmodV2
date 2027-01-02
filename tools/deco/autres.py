# -*- coding: utf-8 -*-
"""Petits blocs du jeu qui partagent l'atlas de la déco sans en être : leur code, leurs états et leurs recettes vivent ailleurs. Lu par deco.py."""
def piquet(m, on=True):
    c = "led_cyan" if on else "dark"
    m.cbox((-5, 0, -5), (5, 1.6, 5), "char_p", 1.2); m.cbox((-3.6, 1.6, -3.6), (3.6, 3.4, 3.6), "steel_p", 1); [m.cyl(x, 1.7, z, .7, .8, "steel", "y", 6) for x in (-4, 4) for z in (-4, 4)]
    m.lathe([(2.3, 3.4), (2.3, 26)], "white_p", 8); m.lathe([(2.9, 3.4), (2.9, 5.4), (2.3, 6.4)], "amber", 8)
    for i in range(5):                                          # cinq émetteurs, à la hauteur des faisceaux du bas ; les autres suivent la perche
        y = 8 + i * 3.8; m.lathe([(2.6, y - .9), (3.2, y - .5), (3.2, y + .5), (2.6, y + .9)], "char", 8); m.lathe([(3.3, y - .22), (3.3, y + .22)], c, 8, glow=1 if on else 0)
    for r in range(4):
        with m.at(ry=r * 90 + 45): m.box((-.5, 3.4, 2.1), (.5, 25, 2.9), "steel_p")
    m.lathe([(2.9, 26), (3.5, 27), (3.5, 29), (2.2, 30)], ["char", "steel_p", "char"], 8, (None, "dark")); m.lathe([(1.5, 30), (1.5, 31.2), (.6, 31.9)], "led_amber" if on else "dark", 8, (None, "led_amber" if on else "dark"), 1 if on else 0)
    m.cable([(2.4, 6, 2.4), (4.4, 3, 4.2), (4.8, 1, 5.4)], .45, "rubber")
def borne_palier(m, on=True):
    m.cbox((-4, 2, -8), (4, 14, -6.6), "char_p", .8, axis="z"); m.cbox((-3.3, 2.7, -6.8), (3.3, 13.3, -6), "white_p", .6, axis="z"); scr(m, 0, 10.6, -5.8, 4.8, 3.4, "d_pup"); m.cyl(0, 5.6, -5.8, 1.7, .8, "steel_p", "z", 10); m.cyl(0, 5.6, -5.5, 1.2, .7, "led_green" if on else "led_cyan", "z", 10, glow=1); m.box((-2.6, 2.9, -6), (2.6, 3.3, -5.8), "amber", faces=("south",))
def autres():
    """Maillages et états ; appelé par garnir() avant l'enregistrement de l'atlas."""
    for n, f, sol in (("piquet_perimetre", piquet, True), ("borne_palier", borne_palier, False)):
        for s, v in (("", True), ("_eteint", False)): modele(n + s, lambda m, v=v: f(m, v), s == ("_eteint" if n == "borne_palier" else ""), sol)
    js(os.path.join(A, "models", "item", "borne_palier.json"), json.load(open(os.path.join(A, "models", "item", "borne_palier_eteint.json")))) if os.path.exists(os.path.join(A, "models", "item", "borne_palier_eteint.json")) else objet("borne_palier", "borne_palier_eteint")
    etat("piquet_perimetre", {f"actif={a},half={h}": var("piquet_perimetre" + ("" if a == "true" else "_eteint")) if h == "lower" else var("deco_vide") for a in ("true", "false") for h in ("lower", "upper")})
    etat("borne_palier", {f"cabine={a},facing={d}": var("borne_palier" + ("" if a == "true" else "_eteint"), y) for a in ("true", "false") for d, y in YR.items()})
    js(os.path.join(A, "blockstates", "champ_perimetre.json"), {"variants": {"": var("deco_vide")}})
AUTRES = {"piquet_perimetre": ("Piquet de périmètre", "Security perimeter post", ["NRN", " T ", "PTP"], {"N": "minecraft:iron_nugget", "R": "minecraft:lightning_rod", "T": "minecraft:iron_ingot", "P": "rebirth:paroi_bord"}, 2, "half"),
          "borne_palier": ("Borne de palier", "Elevator call panel", ["PGP", "PBP", "PRP"], {"P": "minecraft:iron_ingot", "G": "minecraft:glass", "B": "minecraft:stone_button", "R": "minecraft:redstone"}, 2, None)}
def autres_donnees():
    for id, (fr, en, pat, key, n, half) in AUTRES.items():
        js(os.path.join(D, "recipe", id + ".json"), {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": "rebirth:" + id, "count": n}})
        c = [{"condition": "minecraft:survives_explosion"}] + ([{"condition": "minecraft:block_state_property", "block": "rebirth:" + id, "properties": {"half": "lower"}}] if half else [])
        js(os.path.join(D, "loot_table", "blocks", id + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "rebirth:" + id}], "conditions": c}], "random_sequence": "rebirth:blocks/" + id})
    js(os.path.join(D, "recipe", "cabine_ascenseur.json"), {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PLP", "GBG", "PMP"], "key": {k: {"item": v} for k, v in {"P": "rebirth:paroi_bord", "L": "rebirth:ship_light", "G": "minecraft:glass", "B": "minecraft:iron_block", "M": "minecraft:piston"}.items()}, "result": {"id": "rebirth:cabine_ascenseur", "count": 1}})
    for l in ("fr_fr", "en_us"):
        p = os.path.join(A, "lang", l + ".json"); s = open(p).read(); j = json.loads(s); i = 0 if l == "fr_fr" else 1
        for id, q in AUTRES.items(): j["block.rebirth." + id] = q[i]
        j["item.rebirth.cabine_ascenseur"] = j["entity.rebirth.ascenseur"] = ("Cabine d'ascenseur", "Elevator cabin")[i]; j["block.rebirth.champ_perimetre"] = ("Barrière électromagnétique", "Electromagnetic barrier")[i]
        open(p, "w").write(json.dumps(j, ensure_ascii=False, indent=2) + ("\n" if s.endswith("\n") else ""))
    q = os.path.join(RES, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json"); o = json.load(open(q)); o["values"] = [x for x in o["values"] if x not in ["rebirth:" + i for i in AUTRES]] + ["rebirth:" + i for i in AUTRES]; js(q, o)
