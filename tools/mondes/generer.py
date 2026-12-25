"""Écrit tout ce qui vient de donnees.py, donnees2.py et planetes/ : textures, modèles, butins, étiquettes, noms, biomes, dimensions et
data/rebirth/mondes.json. python3 generer.py   (puis python3 genese.py pour les formes, et python3 ../galaxy/construire.py pour la navigation)"""
import json, os, glob
import numpy as np
from PIL import Image
import donnees2  # noqa: F401  (complète W et F)
from donnees import W, F
import textures as T, modeles as M, ecrire as E
from ecrire import A, D, R, dump
LIBRE = {"plaques", "metal", "anneaux", "sable", "mousse", "alveoles", "craquele", "bulles", "taches", "facettes", "feuilles", "craie", "polygones", "veine", "meandres", "ouate", "paillettes", "peau_claire", "nacre"}   # sans sens : on les tourne au hasard, le damier disparaît
SOFT = {"sable": "shovel", "terre": "shovel", "neige": "shovel", "bois": "axe", "mousse": "hoe", "laine": "hoe", "herbe": None}
VIDE = {"mercure", "cancri_55_f"}
HEURE = {"proxima_b": 23250, "ross_128_b": 18000, "toi_700_d": 12500, "teegarden_b": 13000, "trappist_1b": 12700, "trappist_1e": 1200, "trappist_1g": 700, "lhs_1140_b": 6000, "gliese_581c": 5200, "wasp_12_b": 11800, "k2_18_b": 1500, "gj_1214_b": 6000, "cancri_55_e": 13200, "teegarden_c": 18000, "lhs_1140_c": 13400, "wolf_1061_d": 1000, "gliese_1061_c": 11400, "kepler_1649_b": 6000, "trappist_1f": 5000, "kepler_186_d": 12000}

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
def bout(c1, c2, seed):
    """Tranche d'un fût : cernes."""
    r = np.random.RandomState(T.hash_(seed + "bout") % 2 ** 31); Y, X = np.mgrid[0:16, 0:16] - 7.5; d = np.maximum(np.hypot(X, Y), np.maximum(abs(X), abs(Y)) * .95) + T.vn(r, 4, .7); v = np.where(d > 7, 1.6, 3.6 + 1.5 * np.sin(d * 2.1)); return T.out(v, T.ramp(c1, c2))

def blocs():
    d = E.Dossier("monde")
    for w in W:
        rock = w["blocs"][1]
        for i, (id, nom, rec, c1, c2, o) in enumerate(w["blocs"]):
            k = o.get("k", "plein"); im = T.make(rec, c1, c2, id); lum = o.get("l", 0); outil = SOFT.get(o.get("s"), "pickaxe"); don = o.get("d")
            if k in ("plante", "cristal"): t = d.png(id, im); d.simple(id, [d.modele(id, M.croix(t, lum >= 3))]); d.objet(id, plat=t); d.fini(id, nom, None if k == "plante" else outil, don)
            elif k == "touffe": t = d.png(id, im); d.simple(id, [d.modele(id, M.touffe(t, lum >= 3))]); d.objet(id, plat=t); d.fini(id, nom, None, don)
            elif k == "liane": t = d.png(id, im); a, b = d.modele(id, M.liane(t, lum >= 3)), d.modele(id + "_bout", M.liane(t, lum >= 3, bout=True)); d.etats(id, {"variants": {"bout=false": {"model": a}, "bout=true": {"model": b}}}); d.objet(id, plat=t); d.fini(id, nom, None, don)
            elif k == "grappe": E.grappe(d, id, d.png(id, im)); d.fini(id, nom, outil, don)
            elif k == "tapis": m = d.modele(id, M.tapis(d.png(id, im), 1, lum >= 3)); d.simple(id, [m], True); d.objet(id, m); d.fini(id, nom, outil, don)
            elif k == "chute":
                t = d.png(id, im); dump(f"{A}/textures/block/monde/{id}.png.mcmeta", {"animation": {"frametime": 2, "interpolate": True}}); a, b = d.modele(id, M.chute(t)), d.modele(id + "_bas", M.chute(t, True)); d.etats(id, {"variants": {"bas=false": {"model": a}, "bas=true": {"model": b}}}); d.objet(id, a); d.fini(id, nom, None, don)
            elif k == "colonne":
                t = {"side": d.png(id, im), "top": d.png(id + "_bout", bout(c1, c2, id))}; t["bottom"] = t["top"]; m = d.modele(id, M.cube(t)); d.etats(id, {"variants": {"axis=y": {"model": m}, "axis=x": {"model": m, "x": 90, "y": 90}, "axis=z": {"model": m, "x": 90}}}); d.objet(id, m); d.fini(id, nom, outil, don)
            elif k == "luisant": m = d.modele(id, M.luisant(d.png(id, im))); d.simple(id, [m], rec in LIBRE); d.objet(id, m); d.fini(id, nom, outil, don)
            else:
                rt = glow = None
                if k == "verre":
                    a = np.array(im)
                    if rec in ("nappe", "rideau"): rt = "translucent"; dump(f"{A}/textures/block/monde/{id}.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})
                    elif rec == "pellicule": rt = "translucent"
                    elif (a[..., 3] == 0).any(): rt = "cutout"
                    else: a[..., 3] = np.where(a[..., :3].sum(-1) > np.quantile(a[..., :3].sum(-1), .8), 226, 158); im = Image.fromarray(a); rt = "translucent"
                if lum >= 3 and k != "verre": glow = d.png(id + "_lueur", lueur(im, .80 if rec in ("yeux", "glyphes", "craquele", "anneaux", "veine") else .86))
                t = d.png(id, im); ms = []
                if i == 0 and rec in ("sable", "mousse", "taches", "bulles", "fibres", "craie") and k == "plein":
                    rim = T.make(rock[2], rock[3], rock[4], rock[0]); f = d.png(id + "_flanc", frange(im, rim, id)); ms = [d.modele(id, M.cube({"top": t, "side": f, "bottom": d.tex(rock[0])}))]
                else:
                    ms = [d.modele(id, M.cube({"all": t}, rt, glow))]
                    if (i == 1 or rec in ("strates", "plaques", "metal", "anneaux", "facettes", "ondes", "polygones", "craie", "ecorce", "ouate")) and k == "plein" and not glow: ms.append(d.modele(id + "_b", M.cube({"all": d.png(id + "_b", T.make(rec, c1, c2, id + "b"))})))   # seconde variante : le mur ne se répète pas
                d.simple(id, ms, k == "plein" and rec in LIBRE); d.objet(id, ms[0]); d.fini(id, nom, outil, don)
    for f in F: d.lang["espece.rebirth." + f["id"]] = f["nom"]
    return d

def dimensions():
    """Un biome par recette de planète, une dimension par monde ; le terrain vient du générateur rebirth:genese."""
    import genese; genese.charger(); c = lambda s: int(s.lstrip("#"), 16)
    for p in ("noise_settings/planet_*.json", "noise/*.json", "biome/planet_*.json", "configured_feature/monde.json", "placed_feature/monde.json"):
        for f in glob.glob(f"{D}/worldgen/{p}"):
            if not any(q in f for q in ("rethium", "io_2b", "neo_titan")): os.remove(f)
    base = json.load(open(f"{D}/dimension_type/planet_locked.json")); base["effects"] = "rebirth:planete"
    for f in glob.glob(f"{D}/dimension_type/planet_[0-9]*.json"): os.remove(f)
    for t in set(HEURE.values()): dump(f"{D}/dimension_type/planet_{t}.json", dict(base, fixed_time=t, ambient_light=.12 if t == 18000 else .16 if 12000 < t < 23000 else 0.0), indent=2)
    q = {k: v for k, v in base.items() if k != "fixed_time"}; dump(f"{D}/dimension_type/planet.json", q, indent=2); dump(f"{D}/dimension_type/planet_douce.json", dict(q, ambient_light=.09), indent=2); dump(f"{D}/dimension_type/planet_vide.json", dict(q, effects="rebirth:space", ambient_light=.06), indent=2)
    for w in W:
        m = genese.MONDES[w["id"]]; ids = []
        for b in m.c["biomes"]:
            ci = m.ciels[b["id"]]; eau = c(ci.get("eau", "#3f76e4")); i = f"planet_{w['id']}_{b['id']}"; ids.append("rebirth:" + i)
            dump(f"{D}/worldgen/biome/{i}.json", {"has_precipitation": False, "temperature": -.5 if w["t"] < -20 else .8, "downfall": 0.0, "effects": {"sky_color": c(ci.get("haut", w["ciel"])), "fog_color": c(ci.get("bas", w["brume"])), "water_color": eau, "water_fog_color": (eau >> 2) & 0x3f3f3f, "grass_color": c(ci.get("herbe", "#6fa040")), "foliage_color": c(ci.get("feuille", ci.get("herbe", "#5f9a3a"))),
                "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}}, "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": [[], [], [], [], [], [], [], [], [], ["rebirth:monde"]]}, indent=2)
        dt = "rebirth:planet_vide" if w["id"] in VIDE else f"rebirth:planet_{HEURE[w['id']]}" if w["id"] in HEURE else "rebirth:planet_douce" if w["id"] == "alpha_centauri" else "rebirth:planet"
        dump(f"{D}/dimension/{w['id']}.json", {"type": dt, "generator": {"type": "rebirth:genese", "monde": w["id"], "biome_source": {"type": "rebirth:genese", "monde": w["id"], "biomes": ids}}}, indent=2)
    dump(f"{D}/worldgen/configured_feature/monde.json", {"type": "rebirth:monde", "config": {}}); dump(f"{D}/worldgen/placed_feature/monde.json", {"feature": "rebirth:monde", "placement": [{"type": "minecraft:biome"}]})
    return genese

def joue(w, d):
    """Garde du décor ce qui a un rôle dans la loi du lieu ; le reste du paysage vient du générateur."""
    b = next((q for q in w["blocs"] if q[0] == d[1]), None); x = b[5].get("x", "") if b else ""
    return d[0] in ("noeud", "event", "affleurement", "racines") or x and d[0] in ("semis", "aiguille") or d[1] == "membrane"
def catalogue(G):
    """Ce que le mod lit : mondes, blocs, biomes nommés, espèces."""
    out = {"mondes": [{**{k: w[k] for k in ("id", "planete", "titre", "loi", "brume", "brins", "texte", "danger", "conseil", "butin")}, "nuit": w["nuit"], "mer": G.MONDES[w["id"]].c["mer"] if G else 0, "vie": w["id"] in VIE, "note": NOTE.get(w["id"], 0), "habitable": HABITABLE.get(w["id"], ""), "abonde": ABONDE.get(w["id"], ""), "manque": MANQUE.get(w["id"], ""),
        "biomes": dict(G.MONDES[w["id"]].noms) if G else {}, "blocs": [{"id": b[0], "nom": b[1], "c1": b[3], "c2": b[4], "k": b[5].get("k", "plein"), "l": b[5].get("l", 0), "h": b[5].get("h", 1.2), "s": b[5].get("s", "pierre"), "x": b[5].get("x", "")} for b in w["blocs"]],
        "deco": [list(d) for d in w["deco"] if joue(w, d)]} for w in W], "especes": F}
    dump(f"{D}/mondes.json", out, indent=1); print(len(W), "mondes,", sum(len(w["blocs"]) for w in W), "blocs,", len(F), "espèces")
from fiches import VIE, NOTE, HABITABLE, ABONDE, MANQUE, ESSENCE, NOM_ESSENCE, DE
OBJETS = {"block.rebirth.analyseur_terrain": "Analyseur de terrain", "block.rebirth.coeur_colonie": "Cœur de colonie", "item.rebirth.sonde_de_releve": "Sonde de relevé", "item.rebirth.catalyseur_boreal": "Catalyseur boréal", "item.rebirth.doublure_thermique": "Doublure thermique", "item.rebirth.sifflet": "Sifflet d'os"}
def fabrication():
    """Cinq choses à fabriquer, pas une de plus : les quatre essences (étiquettes d'objets), leurs recettes, leurs noms."""
    par = {w["id"]: w for w in W}
    for e, l in ESSENCE.items():
        v = []
        for m in l: v += ["rebirth:" + par[m]["butin"]] + ["rebirth:" + b[0] for b in par[m]["blocs"] if b[5].get("k") == "grappe"]
        dump(f"{D}/tags/item/essence/{e}.json", {"replace": False, "values": sorted(set(v))}, indent=2)
    I, T = (lambda i: {"item": i if ":" in i else "minecraft:" + i}), (lambda t: {"tag": t}); E_ = lambda e: T("rebirth:essence/" + e)
    def forme(id, motif, cle, n=1): dump(f"{D}/recipe/{id}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": motif, "key": cle, "result": {"id": "rebirth:" + id, "count": n}}, indent=2)
    forme("coeur_colonie", ["VGF", "MXT", "ISI"], {"V": E_("vie"), "F": E_("feu"), "M": E_("memoire"), "T": E_("froid"), "G": T("c:glass_blocks"), "X": I("rebirth:exotite"), "I": I("iron_block"), "S": T("minecraft:saplings")})
    forme("analyseur_terrain", ["ILI", "GRG", "IDI"], {"I": I("iron_ingot"), "L": I("lightning_rod"), "G": T("c:glass_panes"), "R": I("redstone_block"), "D": I("diamond")})
    forme("sonde_de_releve", [" C ", "MRM", "IFI"], {"C": I("compass"), "M": E_("memoire"), "R": I("redstone_block"), "I": I("iron_ingot"), "F": I("firework_rocket")})
    forme("catalyseur_boreal", [" B ", "CXC", " B "], {"B": I("rebirth:cristal_boreal"), "C": I("copper_ingot"), "X": I("rebirth:exotite")})
    forme("doublure_thermique", ["LCL", "FTF", "LCL"], {"L": I("leather"), "C": I("copper_ingot"), "F": E_("feu"), "T": E_("froid")})
    forme("sifflet", [" S", "OV"], {"S": I("string"), "O": I("bone"), "V": E_("vie")})
    for L in ("fr_fr", "en_us"):
        q = f"{A}/lang/{L}.json"; j = json.load(open(q)); j.update(OBJETS); j.update({"tag.item.rebirth.essence." + e: n for e, n in NOM_ESSENCE.items()}); dump(q, j, indent=2)
    G2 = ["coeur_colonie", "analyseur_terrain"]
    q = f"{R}/data/minecraft/tags/block/mineable/pickaxe.json"; j = json.load(open(q)); j["values"] = [v for v in j["values"] if v not in ["rebirth:" + g for g in G2]] + ["rebirth:" + g for g in G2]; dump(q, j, indent=2)
    for g in G2:
        dump(f"{A}/blockstates/{g}.json", {"variants": {"": {"model": "rebirth:block/giant_empty"}}})
        dump(f"{D}/loot_table/blocks/{g}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "rebirth:" + g}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        dump(f"{A}/models/item/{g}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "rebirth:item/" + g}})
if __name__ == "__main__":
    import sys
    E.publier([E.palette(), blocs()]); catalogue(None if "blocs" in sys.argv else dimensions()); fabrication()
    import lumiere, palette as P; lumiere.ecrire(W, [(id, g, l) for id, nom, g, c, l in P.blocs()])
