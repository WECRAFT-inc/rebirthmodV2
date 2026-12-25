"""Langage de description des planètes : une planète, ses biomes, leurs matières, leurs formes. Chaque fichier de planetes/ en décrit quelques-unes.
python3 genese.py [monde…]  →  data/rebirth/genese/<monde>.json et les formes (.act) ; sans argument : toutes."""
import hashlib, importlib, json, os, sys, zlib
import numpy as np
ICI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, ICI); sys.path.insert(0, os.environ.get("BUILDKIT", "/home/claude/bskill/Build-skill"))
import palette as PAL
import buildkit.assets as BA, buildkit.build as BB, buildkit.assets_batis, buildkit.statues, buildkit.lieux
from buildkit.couleurs import declarer, table
from buildkit.gammes import oklab
from buildkit.assets import THEMES
class _B(BB.Build):
    def __init__(s, *a, **k): k["mods"] = ["rebirth"]; super().__init__(*a, **k)
BA.Build = _B
SORTIE = os.path.join(ICI, "..", "..", "src", "main", "resources", "data", "rebirth", "genese")
hx = lambda c: [int(c[i:i + 2], 16) for i in (1, 3, 5)]
TOUS = {id: (g, hx(c)) for id, nom, g, c, l in PAL.blocs()}
for id, (g, c) in TOUS.items(): declarer("rebirth:" + id, c)
def propres(id, c): declarer("rebirth:" + id, c)
def _declarer_mondes():
    """Couleur moyenne des blocs de chaque monde, pour les dégradés et les formes."""
    import donnees2, textures as T  # noqa: F401
    from donnees import W
    for w in W:
        for id, nom, rec, c1, c2, o in w["blocs"]: q = np.asarray(T.make(rec, c1, c2, id).crop((0, 0, 16, 16)), float); m = q[..., 3] > 0; propres(id, [int(v) for v in q[m][:, :3].mean(0)])
_declarer_mondes()

# ---------------------------------------------------------------- matières
R = lambda t, *v: [f"rebirth:roche_{t}_{i}" for i in v]
V = lambda t, *v: [f"rebirth:velours_{t}_{i}" for i in v]
VE = lambda *t: [f"rebirth:verre_{i}" for i in t]
LU = lambda t: f"rebirth:lueur_{t}"
LI = lambda t: f"rebirth:liane_{t}[bout=false]"
LB = lambda t: f"rebirth:liane_{t}[bout=true]"
LA = lambda t: f"rebirth:lampion_{t}"
HE = lambda t: f"rebirth:herbe_{t}"
CR = lambda t: f"rebirth:cristal_{t}[facing=?]"
B = lambda *ids: ["rebirth:" + i for i in ids]
_genres = {g: ([k for k, v in TOUS.items() if v[0] == g], oklab([v[1] for v in TOUS.values() if v[0] == g])) for g in ("roche", "velours", "verre", "lueur")}
def G(couleurs, n=7, genre="roche", plus=()):
    """n blocs de la palette qui suivent un dégradé de couleurs. couleurs : « #a #b #c » ; plus : blocs admis en plus, avec leur couleur déclarée."""
    noms, lab = _genres[genre]; noms = ["rebirth:" + i for i in noms] + list(plus); lab = np.vstack([lab] + [oklab([table()[p][1]]) for p in plus]); p = oklab([hx(c) for c in couleurs.split()]); r = []
    for t in np.linspace(0, len(p) - 1, n):
        i = min(int(t), len(p) - 2); q = p[i] + (p[i + 1] - p[i]) * (t - i); d = np.linalg.norm((lab - q) * (1, 1.3, 1.3), axis=1); k = next(k for k in np.argsort(d) if noms[k] not in r[-1:]); r.append(noms[k])
    return r
def theme(bois="#1c1512 #3a2a22 #5c4433", feuille="#1c3a24 #3f7a46 #8fbf6a", lueur="minecraft:ochre_froglight", fil=None, bout=None, chapeau="#7a2418 #c05030 #f0a060", taches="#f0e4d0 #ffffff", lamelle="#cdb88f #f7ecd2", pied="#a8946f #f7ecd2", verre=("celeste",), coeur=None, corail="#1c1238 #50348c #b64fae", pointe=("minecraft:pearlescent_froglight",), roche="#1a1d28 #4d5367", veine=("minecraft:shroomlight",), mousse="#3f4d1f #87993d", os="#a8946f #f7ecd2", petale="#862f82 #f1cbc0", herbe=("minecraft:short_grass",), brindille="dark_oak_fence", feuilles=None, **k):
    """Thème complet pour les familles de formes : chaque rôle se donne en dégradé de couleurs ou en liste de blocs."""
    g = lambda v, n, genre="roche": G(v, n, genre) if isinstance(v, str) and v.startswith("#") else [v] if isinstance(v, str) else list(v)
    f = feuilles or g(feuille, 7, "velours"); return dict(BA._BASE, bois=g(bois, 6), feuille=f, lueur=lueur, fil=list(fil) if isinstance(fil, (list, tuple)) else [fil or LI("olivine")], bout=bout[0] if isinstance(bout, (list, tuple)) else bout, chapeau=g(chapeau, 7, "velours"), taches=g(taches, 3), lamelle=g(lamelle, 3), pied=g(pied, 5), verre=VE(*verre) if not str(verre[0]).count(":") else list(verre), coeur=list(coeur or [lueur, lueur]), corail=g(corail, 8, "velours"), pointe=list(pointe), roche=g(roche, 7), veine=list(veine), mousse=g(mousse, 4, "velours"), os=g(os, 5), petale=g(petale, 5, "velours"), herbe=list(herbe), brindille=brindille, **{a: g(v, 6, "velours" if a in ("tige", "urne", "gueule", "chair", "iris", "voile") else "roche") if isinstance(v, str) and v.startswith("#") else [v] if isinstance(v, str) else v for a, v in k.items()})

# ---------------------------------------------------------------- planètes
MONDES = {}
class Monde:
    def __init__(s, id, graine=None, mer=0, cellule=300, fondu=16, **k): s.c = dict(id=id, graine=graine or zlib.crc32(id.encode()) % 100000, mer=mer, cellule=cellule, fondu=fondu, biomes=[], **{a: b for a, b in k.items() if a not in ("ciel",)}); s.ciel = k.get("ciel", {}); s.noms = {}; s.ciels = {}; s.formes = []; MONDES[id] = s
    def biome(s, id, nom, relief, dessus, falaise, ciel=None, **k):
        """relief : (forme, réglages) ; dessus, falaise : listes de blocs ou dégradés."""
        g = lambda v: G(v, 6) if isinstance(v, str) and v.startswith("#") else [v] if isinstance(v, str) else list(v); b = dict(id=id, relief=dict(relief), dessus=g(dessus), falaise=g(falaise))
        for a in ("fond", "rive", "plafond", "sous"):
            if a in k: b[a] = g(k.pop(a))
        b.setdefault("coeur", b["falaise"][0]); b.update({a: v for a, v in k.items() if a != "actifs"}); b["actifs"] = k.get("actifs", []); s.c["biomes"].append(b); s.noms[id] = nom; s.ciels[id] = dict(s.ciel, **(ciel or {})); return s
def rel(forme, base=90, amp=14, ech=90, **k): return dict(forme=forme, base=base, amp=amp, ech=ech, **k)
_long = None
def _plein(th):
    """Étire les listes trop courtes à la longueur que les familles attendent, sans changer l'ordre des teintes."""
    global _long
    if isinstance(th, str): return th
    if _long is None: _long = {k: len(v) for k, v in theme().items() if isinstance(v, list)}
    r = {}
    for k, v in th.items():
        if isinstance(v, (list, tuple)) and v and all(isinstance(q, str) for q in v): n = max(_long.get(k, 3), 1); v = [v[int(i * len(v) / n)] for i in range(n)] if len(v) < n else list(v)
        r[k] = v
    return r
def A(fam, h, th, n, pente=2., v=3, graine=0, opt=None, **k):
    """Groupe de formes : v tailles entre h[0] et h[1], n pour cent blocs sur cent."""
    th = _plein(th); h = h if isinstance(h, tuple) else (h, h); return dict(_f=[(fam, int(round(h[0] + (h[1] - h[0]) * i / max(1, v - 1))) if v > 1 else h[1], th, graine * 13 + 5 * i + len(fam), opt or {}) for i in range(v)], n=n, pente=pente, **k)
S = lambda b, part, **k: dict(b=b, part=part, **k)
def L(n, l, t, bout=None, **k): return dict(n=n, l=l, mid=LI(t) if ":" not in t else t, bout=bout or LB(t), **k)
def C(t, part, **k): t = t if isinstance(t, (list, tuple)) else [t]; return dict(blocs=[CR(q) if ":" not in q else q for q in t], part=part, **k)
def F(b, p, r=2.4, **k): return dict(b=b, p=p, r=r, **k)
def fissures(bloc, ech=60, larg=.02, prof=5, droit=False): return dict(bloc=bloc, ech=ech, larg=larg, prof=prof, droit=droit)
MC = lambda *i: ["minecraft:" + q for q in i]
def LL(n, l, id, bout=None, **k): return dict(n=n, l=l, mid=f"rebirth:{id}[bout=false]", bout=bout or f"rebirth:{id}[bout=true]", **k)
def CK(id, part, **k): return dict(blocs=[f"rebirth:{q}[facing=?]" for q in ([id] if isinstance(id, str) else id)], part=part, **k)
def CHU(id, n=6, mini=12): return dict(blocs=[f"rebirth:{id}[bas=false]", f"rebirth:{id}[bas=true]"], n=n, min=mini)
def strates(blocs, ep=3, ondul=4, ech=70, part=.8): return dict(blocs=list(blocs), ep=ep, ondul=ondul, ech=ech, part=part)
soleil = lambda az, el, c="#ffe2b8", k=2.6: dict(soleil=(az, el), lum=(c, k))
def ciel(haut, bas, az=215, el=34, lum="#ffe6c4", k=2.6, amb=None, a=.72, ambb=None, ab=.32, brume=.0012, nuages=.35, **o):
    """Ciel d'un biome : couleurs du zénith et de l'horizon (elles vont aussi dans le jeu), soleil, ambiance (aperçu seulement)."""
    return dict(haut=haut, bas=bas, soleil=(az, el), lum=(lum, k), amb=(amb or haut, a), ambb=(ambb or bas, ab), brume=brume, nuages=nuages, **o)

def ecrire(m):
    import actifs as AC, formes  # noqa: F401  (formes enregistre ses familles)
    c = json.loads(json.dumps({k: v for k, v in m.c.items() if k != "biomes"})); c["biomes"] = []; tot = 0
    for b in m.c["biomes"]:
        q = {k: v for k, v in b.items() if k != "actifs"}; q["actifs"] = []
        for a in b["actifs"]:
            noms = []
            for fam, h, th, gr, opt in a["_f"]:
                k = hashlib.md5(json.dumps([th, opt], sort_keys=True, default=str).encode()).hexdigest()[:6]; noms.append(AC.forme(f"{fam}_{h}_{k}_{gr}", fam, h, th, gr, **opt))
            q["actifs"].append(dict({k: v for k, v in a.items() if k != "_f"}, a=noms)); tot += len(noms)
        c["biomes"].append(q)
    os.makedirs(SORTIE, exist_ok=True); json.dump(c, open(os.path.join(SORTIE, m.c["id"] + ".json"), "w"), ensure_ascii=False, separators=(",", ":")); return tot
def charger():
    d = os.path.join(ICI, "planetes")
    for f in sorted(os.listdir(d)):
        if f.endswith(".py") and not f.startswith("_"): importlib.import_module("planetes." + f[:-3])
    # filons communs à toutes les régions d'un monde : ce que sa fiche annonce doit s'y trouver
    commun = {"alpha_centauri": [F("minecraft:coal_block", .20, 2.4), F("minecraft:raw_iron_block", .22, 2.4), F("minecraft:raw_copper_block", .20, 2.4), F("minecraft:raw_gold_block", .05, 1.8), F("rebirth:exotite_ore", .012, 1.4)], "ross_128_b": [F("minecraft:coal_block", .40, 2.8)], "kepler_442b": [F("minecraft:coal_block", .35, 2.6)]}
    for id, L in commun.items():
        for b in MONDES[id].c["biomes"]: b["filons"] = [*b.get("filons", ()), *L]
if __name__ == "__main__":
    import genese; genese.charger(); q = sys.argv[1:]
    for id, m in genese.MONDES.items():
        if q and id not in q: continue
        print(id, genese.ecrire(m), "formes", flush=True)
    if not q: import actifs; actifs.menage()
