# -*- coding: utf-8 -*-
"""États, objets, butins, noms et étiquettes des blocs de salle. python3 etats.py"""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "rebirth"); D = os.path.join(A, "..", "..", "data")
def j(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), indent=2, ensure_ascii=False)
Y = dict(north=0, east=90, south=180, west=270); M = lambda n, y=0: dict(model=f"rebirth:block/{n}", **({"y": y} if y else {}))
bs = lambda n, o: j(os.path.join(A, "blockstates", n + ".json"), o)
bs("passerelle", {"multipart": [{"apply": M("passerelle")}] + [{"when": {d: "true"}, "apply": M("passerelle_rambarde", y)} for d, y in Y.items()]})
bs("passerelle_escalier", {"multipart": [q for d, y in Y.items() for q in ({"when": {"facing": d}, "apply": M("passerelle_escalier", y)}, {"when": {"AND": [{"facing": d}, {"gauche": "true"}]}, "apply": M("passerelle_escalier_g", y)}, {"when": {"AND": [{"facing": d}, {"droite": "true"}]}, "apply": M("passerelle_escalier_d", y)})]})
bs("chemin_de_cables", {"variants": {"axis=x": M("chemin_de_cables"), "axis=z": M("chemin_de_cables", 90)}}); bs("cables_pendants", {"variants": {"": M("cables_pendants")}}); bs("plaque_module", {"variants": {f"facing={d}": M("plaque_module", y) for d, y in Y.items()}})
GEANTS = dict(interrupteur_lame="Interrupteur à cadre", bobine_tesla="Bobine haute tension", armoire_electrique="Armoire électrique", baie_memoire="Baie mémoire", ventilateur_geant="Soufflerie", couronne_atlas="Couronne A.T.L.A.S.")
modele = json.load(open(os.path.join(A, "blockstates", "gravity_core.json"))); [bs(n, modele) for n in GEANTS]
BLOCS = dict(passerelle="Passerelle", passerelle_escalier="Escalier de passerelle", chemin_de_cables="Chemin de câbles", cables_pendants="Câbles pendants", plaque_module="Plaque de module",
             paroi_bord="Paroi de bord", paroi_bord_trappe="Paroi de bord à trappe", paroi_bord_ventilee="Paroi de bord ventilée", paroi_bord_eclairee="Paroi de bord éclairée", montant_bord="Montant de bord", plancher_bord="Plancher technique", plafond_bord="Plafond technique")
MODULES = dict(module_atlas="Module préfabriqué : salle A.T.L.A.S.", module_reacteur="Module préfabriqué : salle du réacteur", module_saut="Module préfabriqué : salle de saut", module_vie="Module préfabriqué : support de vie")
for n in (*GEANTS, *BLOCS):
    if n == "plaque_module": continue
    j(os.path.join(D, "rebirth", "loot_table", "blocks", n + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"rebirth:{n}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for n in GEANTS: j(os.path.join(A, "models", "item", n + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"rebirth:item/{n}"}})
for n in MODULES: j(os.path.join(A, "models", "item", n + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"rebirth:item/{n}"}})
j(os.path.join(A, "models", "item", "passerelle_escalier.json"), json.load(open(os.path.join(A, "models", "item", "passerelle_escalier_objet.json")))); 
L = os.path.join(A, "lang", "fr_fr.json"); l = json.load(open(L)); l.update({f"block.rebirth.{k}": v for k, v in {**GEANTS, **BLOCS}.items()}); l.update({f"item.rebirth.{k}": v for k, v in MODULES.items()})
l.update({"subtitles.rebirth.salle.lame_course": "Un cadre d'interrupteur grince", "subtitles.rebirth.salle.lame_ferme": "Le courant passe", "subtitles.rebirth.salle.lame_ouvre": "Le courant est coupé", "subtitles.rebirth.salle.arc": "Un arc électrique claque"}); json.dump(l, open(L, "w"), indent=2, ensure_ascii=False)
def tag(p, v):
    f = os.path.join(D, p); o = json.load(open(f)) if os.path.exists(f) else {"replace": False, "values": []}; o["values"] += [q for q in v if q not in o["values"]]; j(f, o)
tag("minecraft/tags/block/mineable/pickaxe.json", [f"rebirth:{n}" for n in (*GEANTS, *BLOCS)]); tag("rebirth/tags/block/leaky.json", ["rebirth:" + n for n in ("passerelle", "passerelle_escalier", "chemin_de_cables", "cables_pendants", "plaque_module")]); tag("rebirth/tags/block/airtight.json", ["rebirth:" + n for n in BLOCS if n.startswith(("paroi", "montant", "plancher", "plafond"))])
S = os.path.join(A, "sounds.json"); s = json.load(open(S)); q = lambda n, d=24: {"name": f"rebirth:salle/{n}", "attenuation_distance": d}
s.update({"salle.lame_course": {"subtitle": "subtitles.rebirth.salle.lame_course", "sounds": [q("lame_course", 16)]}, "salle.lame_ferme": {"subtitle": "subtitles.rebirth.salle.lame_ferme", "sounds": [q("lame_ferme", 40)]}, "salle.lame_ouvre": {"subtitle": "subtitles.rebirth.salle.lame_ouvre", "sounds": [q("lame_ouvre", 40)]}, "salle.arc": {"subtitle": "subtitles.rebirth.salle.arc", "sounds": [q(f"arc{i}", 16) for i in (1, 2, 3)]}}); json.dump(s, open(S, "w"), indent=2, ensure_ascii=False)
R = os.path.join(D, "rebirth", "recipe"); I = lambda n: {"item": n if ":" in n else "rebirth:" + n}
def recette(n, rows, nb=1, **k): j(os.path.join(R, n + ".json"), {"type": "minecraft:crafting_shaped", "category": "building", "pattern": rows, "key": {c: I(v) for c, v in k.items()}, "result": {"id": f"rebirth:{n}", "count": nb}})
F, V = "minecraft:iron_ingot", "minecraft:quartz"; B, C, O = "minecraft:iron_block", "minecraft:copper_ingot", "minecraft:orange_dye"
recette("paroi_bord", ["FQF", "QOQ", "FQF"], 16, F=F, Q=V, O=O); recette("paroi_bord_trappe", ["PPP", "PTP", "PPP"], 8, P="paroi_bord", T="minecraft:iron_trapdoor"); recette("paroi_bord_ventilee", ["PPP", "PTP", "PPP"], 8, P="paroi_bord", T="minecraft:iron_bars"); recette("paroi_bord_eclairee", ["PPP", "LLL", "PPP"], 6, P="paroi_bord", L="ship_light")
recette("montant_bord", ["F F", "FOF", "F F"], 12, F=F, O=O); recette("plancher_bord", ["FFF", "FCF", "FFF"], 16, F=F, C="minecraft:coal"); recette("plafond_bord", ["FFF", "FCF", "F F"], 16, F=F, C="minecraft:coal")
recette("passerelle", ["B B", "BBB", "F F"], 6, F=F, B="minecraft:iron_bars"); recette("passerelle_escalier", ["  P", " PF", "PF "], 4, P="passerelle", F=F); recette("chemin_de_cables", ["F F", "CRC", "F F"], 6, F=F, C=C, R="minecraft:redstone"); recette("cables_pendants", ["F", "C", "R"], 4, F=F, C=C, R="minecraft:redstone")
recette("interrupteur_lame", ["CLC", "CBC", "CRC"], C=C, L="minecraft:lever", B=B, R="minecraft:redstone_block")
recette("bobine_tesla", [" B ", "CCC", "FRF"], B=B, C="minecraft:copper_block", F=F, R="minecraft:redstone_block"); recette("armoire_electrique", ["FCF", "FTF", "FRF"], F=F, C=C, T="minecraft:comparator", R="minecraft:redstone_block"); recette("baie_memoire", ["FQF", "FTF", "FEF"], F=F, Q="minecraft:quartz_block", T="minecraft:comparator", E="minecraft:ender_eye"); recette("ventilateur_geant", ["BFB", "FRF", "BFB"], B=B, F=F, R="minecraft:redstone_block"); recette("couronne_atlas", ["BBB", "MEM", "CCC"], B=B, M="baie_memoire", E="minecraft:ender_eye", C="cables_pendants")
def module(n, *m): j(os.path.join(R, f"module_{n}.json"), {"type": "minecraft:crafting_shapeless", "category": "building", "ingredients": [I(q) for q in m], "result": {"id": f"rebirth:module_{n}", "count": 1}})
module("atlas", "atlas_core", "couronne_atlas", "bobine_tesla", "baie_memoire", "ventilateur_geant", "interrupteur_lame", "paroi_bord_eclairee", "paroi_bord", "passerelle"); module("reacteur", "fusion_reactor", "bobine_tesla", "bobine_tesla", "ventilateur_geant", "interrupteur_lame", "passerelle_escalier", "paroi_bord_eclairee", "paroi_bord", "passerelle")
module("saut", "jump_drive", "bobine_tesla", "bobine_tesla", "ventilateur_geant", "interrupteur_lame", "passerelle_escalier", "paroi_bord_eclairee", "paroi_bord", "passerelle"); module("vie", "atmo_recycler", "industrial_electrolyzer", "water_tank", "hvac", "interrupteur_lame", "ventilateur_geant", "paroi_bord_eclairee", "paroi_bord", "passerelle")
print("états écrits")
