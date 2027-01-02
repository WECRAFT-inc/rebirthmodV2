# -*- coding: utf-8 -*-
"""Blocs caméléons : leur dessin vient du jeu (CameleonModel) ; ici, la texture nue, les objets, recettes, noms et étiquettes."""
CAM = {"cube": ("Bloc", "Block", [[0, 0, 0, 16, 16, 16]]), "dalle": ("Dalle", "Slab", [[0, 0, 0, 16, 8, 16]]), "panneau": ("Panneau", "Panel", [[0, 0, 0, 16, 3, 16]]), "plaque": ("Plaque fine", "Sheet", [[0, 0, 0, 16, 1, 16]]), "marche": ("Marche", "Step", [[0, 0, 0, 16, 8, 8]]),
       "pente": ("Pente", "Slope", [[0, 2 * i, 0, 16, 2 * i + 2, 16 - 2 * i] for i in range(8)]), "escalier": ("Escalier", "Stairs", [[0, 0, 0, 16, 8, 16], [0, 8, 0, 16, 16, 8]]), "coin": ("Petit cube", "Byte", [[4, 4, 4, 12, 12, 12]]), "poutre": ("Poutre", "Beam", [[4, 0, 4, 12, 16, 12]]), "tige": ("Tige", "Rod", [[6, 0, 6, 10, 16, 10]]),
       "couche": ("Couche", "Layer", [[0, 0, 0, 16, 2, 16]]), "muret": ("Muret", "Wall", [[4, 0, 4, 12, 16, 12], [0, 0, 5, 16, 14, 11]]), "barriere": ("Barrière", "Fence", [[1, 0, 6, 5, 16, 10], [11, 0, 6, 15, 16, 10], [0, 12, 7, 16, 15, 9], [0, 6, 7, 16, 9, 9]]), "trappe": ("Trappe", "Trapdoor", [[0, 0, 0, 16, 3, 16]])}
def cameleons():
    im = np.zeros((32, 32, 4), np.uint8); im[..., 3] = 255; rr = np.random.RandomState(4); g = np.full((32, 32), 92.) + rr.randint(-4, 5, (32, 32)); g[0] = g[:, 0] = 124; g[-1] = g[:, -1] = 58; g[8:24, 8:24] += 10; g[8, 8:24] = g[8:24, 8] = 66; g[23, 8:24] = g[8:24, 23] = 130
    for a, v in enumerate((.96, 1.06, 1.14)): im[..., a] = np.clip(g * v, 0, 255)
    for a, b in ((3, 3), (28, 3), (3, 28), (28, 28)): im[a:a + 2, b:b + 2, :3] = (98, 230, 242)
    Image.fromarray(im).save(os.path.join(A, "textures", "block", "cameleon.png")); t = "rebirth:block/cameleon"
    js(os.path.join(A, "models", "block", "cameleon_nu.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": t}}); ids = ["cameleon_" + k for k in CAM]
    for k, (fr, en, B) in CAM.items():
        id = "cameleon_" + k; js(os.path.join(A, "blockstates", id + ".json"), {"variants": {"": var("cameleon_nu")}})
        js(os.path.join(A, "models", "item", id + ".json"), {"parent": "minecraft:block/block", "textures": {"all": t, "particle": t}, "elements": [{"from": b[:3], "to": b[3:], "faces": {d: {"texture": "#all"} for d in ("north", "south", "east", "west", "up", "down")}} for b in B]})
        js(os.path.join(D, "recipe", "deco_" + id + ".json"), {"type": "minecraft:stonecutting", "ingredient": {"item": "rebirth:paroi_bord"}, "result": {"id": "rebirth:" + id, "count": 2 if k in ("cube", "escalier", "muret", "barriere", "trappe") else 4}})
        e = {"type": "minecraft:item", "name": "rebirth:" + id}
        if k == "couche": e["functions"] = [{"function": "minecraft:set_count", "count": n, "conditions": [{"condition": "minecraft:block_state_property", "block": "rebirth:" + id, "properties": {"layers": str(n)}}]} for n in range(2, 9)]
        js(os.path.join(D, "loot_table", "blocks", id + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [e], "conditions": [{"condition": "minecraft:survives_explosion"}]}], "random_sequence": "rebirth:blocks/" + id})
    for l in ("fr_fr", "en_us"):
        p = os.path.join(A, "lang", l + ".json"); s = open(p).read(); j = json.loads(s)
        for k, (fr, en, _) in CAM.items(): j["block.rebirth.cameleon_" + k] = (fr + " caméléon") if l == "fr_fr" else "Chameleon " + en.lower()
        open(p, "w").write(json.dumps(j, ensure_ascii=False, indent=2) + ("\n" if s.endswith("\n") else ""))
    def etiquette(p, v):
        q = os.path.join(RES, "data", p); o = json.load(open(q)) if os.path.exists(q) else {"replace": False, "values": []}; o["values"] = [x for x in o["values"] if x not in ["rebirth:" + i for i in v]] + ["rebirth:" + i for i in v]; js(q, o)
    etiquette("minecraft/tags/block/mineable/pickaxe.json", ids); etiquette("rebirth/tags/block/airtight.json", ["cameleon_cube"]); etiquette("minecraft/tags/block/walls.json", ["cameleon_muret"]); etiquette("minecraft/tags/block/fences.json", ["cameleon_barriere"]); etiquette("minecraft/tags/block/stairs.json", ["cameleon_escalier"]); etiquette("minecraft/tags/block/trapdoors.json", ["cameleon_trappe"])
