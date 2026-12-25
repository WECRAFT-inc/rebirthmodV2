"""Écrit textures, modèles, états, butins et étiquettes d'une liste de blocs. Sert à la palette commune et aux blocs de chaque monde."""
import json, os, glob
import modeles as M
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources"); A = os.path.join(R, "assets", "rebirth"); D = os.path.join(R, "data", "rebirth")
def dump(p, o, **k): os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), ensure_ascii=False, **k)
class Dossier:
    """Un dossier de textures et de modèles, vidé puis rempli."""
    def __init__(s, nom):
        s.nom = nom; s.tags = {"pickaxe": [], "shovel": [], "axe": [], "hoe": []}; s.lang = {}; s.ids = []
        for g in (f"{A}/textures/block/{nom}/*.png", f"{A}/models/block/{nom}/*.json"):
            for f in glob.glob(g): os.remove(f)
    def tex(s, n): return f"rebirth:block/{s.nom}/{n}"
    def png(s, n, im): p = f"{A}/textures/block/{s.nom}/{n}.png"; os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p); return s.tex(n)
    def modele(s, n, m): dump(f"{A}/models/block/{s.nom}/{n}.json", m); return f"rebirth:block/{s.nom}/{n}"
    def etats(s, id, v): dump(f"{A}/blockstates/{id}.json", v if "variants" in v or "multipart" in v else {"variants": v})
    def simple(s, id, modeles, tourne=False, props=("",)):
        v = [dict({"model": m}, **({"y": y} if y else {})) for m in modeles for y in ((0, 90, 180, 270) if tourne else (0,))]; s.etats(id, {"variants": {p: v if len(v) > 1 else v[0] for p in props}})
    def objet(s, id, m=None, plat=None): dump(f"{A}/models/item/{id}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": plat}} if plat else {"parent": m})
    def fini(s, id, nom, outil="pickaxe", donne=None):
        s.ids.append(id); s.lang["block.rebirth." + id] = nom
        if outil: s.tags[outil].append("rebirth:" + id)
        dump(f"{D}/loot_table/blocks/{id}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": donne or "rebirth:" + id}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
def grappe(d, id, t, formes="abcd", poids=(5, 5, 6, 2)):
    ms = [d.modele(f"{id}_{f}", M.cristal(t, f)) for f in formes]; d.etats(id, M.variantes_faces(ms, list(poids)[:len(ms)])); d.objet(id, ms[0])
def publier(dossiers):
    """Étiquettes d'outils et noms, sans toucher à ce qui vient d'ailleurs."""
    ours = {"rebirth:" + i for d in dossiers for i in d.ids}
    for t in ("pickaxe", "shovel", "axe", "hoe"):
        p = f"{R}/data/minecraft/tags/block/mineable/{t}.json"; j = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}; j["values"] = [v for v in j["values"] if v not in ours] + [v for d in dossiers for v in d.tags[t]]; dump(p, j, indent=2)
    for L in ("fr_fr", "en_us"):
        p = f"{A}/lang/{L}.json"; j = json.load(open(p)); [j.update(d.lang) for d in dossiers]; dump(p, j, indent=2)
def palette():
    import palette as P
    d = Dossier("palette"); out = []
    import fin as FI, tailles as TA
    for id, nom, g, c, l in P.blocs():
        if g in TA.GENRES: TA.ecrire(d, id, nom, g, c, l); out.append(dict(id=id, nom=nom, g=g, c=c, l=l)); continue
        if g in FI.GENRES: FI.ecrire(d, id, nom, g, c, dump); out.append(dict(id=id, nom=nom, g=g, c=c, l=l)); continue
        t = d.png(id, P.image(id, g, c)); out.append(dict(id=id, nom=nom, g=g, c=c, l=l))
        if g in ("roche", "velours"): ms = [d.modele(id, M.cube({"all": t})), d.modele(id + "_b", M.cube({"all": d.png(id + "_b", P.image(id, g, c, "b"))}))]; d.simple(id, ms, True); d.objet(id, ms[0]); d.fini(id, nom, "pickaxe" if g == "roche" else "hoe")
        elif g == "verre": m = d.modele(id, M.cube({"all": t}, "translucent")); d.simple(id, [m]); d.objet(id, m); d.fini(id, nom)
        elif g == "lueur": m = d.modele(id, M.luisant(t)); d.simple(id, [m]); d.objet(id, m); d.fini(id, nom)
        elif g == "liane": a, b = d.modele(id, M.liane(t)), d.modele(id + "_bout", M.liane(t, bout=True)); d.etats(id, {"variants": {"bout=false": {"model": a}, "bout=true": {"model": b}}}); d.objet(id, plat=t); d.fini(id, nom, None)
        elif g == "lampion": m = d.modele(id, M.lampion(t, d.tex(id.replace("lampion", "liane")))); d.simple(id, [m]); d.objet(id, m); d.fini(id, nom, None)
        elif g == "herbe": m = d.modele(id, M.touffe(t)); d.simple(id, [m]); d.objet(id, plat=t); d.fini(id, nom, None)
        elif g == "cristal": grappe(d, id, t); d.fini(id, nom)
    dump(f"{D}/palette.json", {"blocs": out}, indent=0); return d
if __name__ == "__main__": publier([palette()])
