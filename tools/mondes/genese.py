"""Langage de description des planètes : une planète, ses biomes, leurs matières, leurs formes. Chaque fichier de planetes/ en décrit quelques-unes.
python3 genese.py [monde…]  →  data/rebirth/genese/<monde>.json et les formes (.act) ; sans argument : toutes."""
import builtins, hashlib, importlib, json, os, sys, zlib
import numpy as np
ICI = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, ICI); sys.path.insert(0, os.environ.get("BUILDKIT", "/home/claude/bskill/Build-skill"))
import palette as PAL, fin as FI
from fiches import VIE
import vite  # noqa: F401  (avant les familles)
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
LV = lambda t: f"rebirth:liane_vive_{t}[bout=false]"
FV = lambda *t: [f"rebirth:feuillage_vif_{i}" for i in t]
FF = lambda t, *v: [f"rebirth:feuillage_{t}_{i}" for i in v]
LA = lambda t: f"rebirth:lampion_{t}"
HE = lambda t: f"rebirth:herbe_{t}"
CR = lambda t: f"rebirth:cristal_{t}[facing=?]"
B = lambda *ids: ["rebirth:" + i for i in ids]
_genres = {g: ([k for k, v in TOUS.items() if v[0] == g], oklab([v[1] for v in TOUS.values() if v[0] == g])) for g in ("roche", "velours", "verre", "lueur", "feuillage")}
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
    def __init__(s, id, graine=None, mer=0, cellule=300, fondu=16, flore=None, nuit=None, **k):
        global _cour; _cour = s; s.flore = id in VIE if flore is None else flore; s.nuit = k.get("ciel", {}).get("lueur", 0) > 3 if nuit is None else nuit
        s.c = dict(id=id, graine=graine or zlib.crc32(id.encode()) % 100000, mer=mer, cellule=cellule, fondu=fondu, biomes=[], **{a: b for a, b in k.items() if a not in ("ciel",)}); s.ciel = k.get("ciel", {}); s.noms = {}; s.ciels = {}; s.formes = []; MONDES[id] = s
    def biome(s, id, nom, relief, dessus, falaise, ciel=None, **k):
        """relief : (forme, réglages) ; dessus, falaise : listes de blocs ou dégradés."""
        g = lambda v: G(v, 6) if isinstance(v, str) and v.startswith("#") else [v] if isinstance(v, str) else list(v); g0 = g; g = lambda v: [naturel(q) for q in g0(v)]; b = dict(id=id, relief=dict(relief), dessus=g(dessus), falaise=g(falaise)); cor = k.pop("cortege", None); fins = k.pop("fins", None)
        for a in ("grains", "grainsFalaise"):
            if a in k: k[a] = [[naturel(q), p] for q, p in k[a]]
        for a in ("fond", "rive", "plafond", "sous"):
            if a in k: b[a] = g(k.pop(a))
        b.setdefault("coeur", b["falaise"][0]); b.update({a: v for a, v in k.items() if a != "actifs"}); b["actifs"] = list(k.get("actifs", []))
        if cor: b["actifs"] += cortege(*cor) if isinstance(cor, tuple) else cor
        b.setdefault("sente", [b["dessus"][0]]); b["semis"] = list(b.get("semis", [])) + tapis_fin(s, b, fins); s.c["biomes"].append(b); s.noms[id] = nom; s.ciels[id] = dict(s.ciel, **(ciel or {})); return s
def tapis_fin(m, b, fins):
    """Le ras du sol : herbes, fougerettes, fleurettes, galets, litière, aux teintes du sol, par nappes. fins : part (0 à 1), ou (part, [blocs])."""
    part, plus = fins if isinstance(fins, tuple) else (1. if fins is None else fins, ()); T = lambda q, p=None: FI.teinte(q, p); f = list(dict.fromkeys(T(q) for q in b["falaise"])); L = []
    if part <= 0: return []
    if m.flore:   # deux teintes seulement, la plus vive pour les nappes : le sol reste lisible
        d = list(dict.fromkeys(T(q) for q in b["dessus"])); vif = sorted(d, key=lambda t: -float(np.ptp(FI.TE[t][2]))); a, c = d[0], next((t for t in vif if t != d[0]), VOISINE[d[0]])
        L = [S(f"rebirth:herbe_{c}", .16 * part, ech=26, seuil=.14), S(f"rebirth:haute_{c}", .10 * part, ech=22, seuil=.20), S(f"rebirth:herbe_{a}", .10 * part, ech=15, seuil=-.3), S(f"rebirth:fougerette_{a}", .035 * part, ech=12, seuil=-.05), S(f"rebirth:litiere_{c}", .025 * part, ech=9, seuil=.05)]
    L += [S(f"rebirth:galets_{t}", (.010 if m.flore else .030) * part, ech=13, seuil=0.) for t in f[:2]]; return L + [S(q, p * part, ech=14 + i, seuil=.05) for i, (q, p) in enumerate(plus)]
def rel(forme, base=90, amp=14, ech=90, **k): return dict(forme=forme, base=base, amp=amp, ech=ech, **k)
_long = None; _FINS = {'cristaux_fins', 'chapeaux', 'corolles', 'ramille', 'tiges', 'fleurs', 'lampions', 'filaments', 'plumes', 'herbes', 'metal_fin', 'plantes'}
_CONSTRUIT = {"bricks": "", "planks": "", "purpur": "", "polished": "", "tiles": "", "chiseled": "", "cut_": "", "smooth_": "", "quartz": "", "stripped": "", "_fence": "", "copper_block": "", "weathered_copper": "", "oxidized_copper": "", "exposed_copper": "", "concrete": "", "wool": ""}
def naturel(bloc):
    """Un bloc façonné (brique, planche, pierre polie…) devient la matière de palette la plus proche : rien ici n'a été bâti."""
    n = bloc.split("[")[0].replace("minecraft:", "")
    if n.startswith("rebirth:") or n in ("raw_copper_block",) or not any(k in n for k in _CONSTRUIT): return bloc
    if "fence" in n: return FI.ramille(bloc)
    c = table().get("minecraft:" + n) or table().get(n); q = oklab([[float(v) for v in (c[1] if c else (120, 110, 100))]])[0]; noms, lab = _genres["roche"]; return "rebirth:" + noms[int(np.argmin(np.linalg.norm((lab - q) * (1, 1.3, 1.3), axis=1)))]
def feuillu(q):
    """La version ébouriffée d'une matière de feuille : feuillage de la même teinte. Le verre et les blocs propres à un monde restent."""
    n = q.split("[")[0].replace("minecraft:", "")
    if n in _FEUILLES: return "rebirth:feuillage_" + _FEUILLES[n]
    if n.startswith("rebirth:velours_"): return n.replace("velours_", "feuillage_")
    if n.startswith("rebirth:") and not n.startswith("rebirth:roche_") or "glass" in n or "froglight" in n or "lantern" in n or n in ("shroomlight", "glowstone"): return q
    c = TOUS[n[8:]][1] if n.startswith("rebirth:") else (table().get("minecraft:" + n) or table().get(n) or (0, (120, 110, 100)))[1]; q = oklab([[float(v) for v in c]])[0]; noms, lab = _genres["feuillage"]; return "rebirth:" + noms[int(np.argmin(np.linalg.norm((lab - q) * (1, 1.3, 1.3), axis=1)))]
FEU_VEL = lambda q: q.replace("rebirth:feuillage_", "rebirth:velours_") if q[-1:] in "123" else q
_vie = {}
def roles(th):
    """Rôles du détail fin, déduits des couleurs du thème : ramilles, tiges, fleurs, lampions, filaments, herbes, et ce qui pousse sur les mousses."""
    r = {k: [naturel(q) for q in v] if isinstance(v, (list, tuple)) and v and all(isinstance(q, str) for q in v) else naturel(v) if isinstance(v, str) and k in ("lueur",) else v for k, v in th.items()}; T = FI.teinte; u = lambda l: list(dict.fromkeys(l)); vert = [q for q in r["feuille"] if "glass" not in q and "verre" not in q] or r["mousse"]
    r["feuille"] = [feuillu(q) for q in r["feuille"]]; vivant = _cour is None or _cour.flore; pet = r["petale"]; lum = r["lueur"]
    fv, fp = u([T(q) for q in vert[len(vert) // 3:]]), u([T(q, FI.FLEURS) for q in pet[1:]]); fl = T(lum, FI.VIFS) if lum.split(":")[-1] not in ("shroomlight", "ochre_froglight", "magma_block") else "ocre"; fm = u([T(q) for q in r["mousse"]]); ro = u([T(q) for q in r["roche"][1:]])
    d = dict(ramille=u([FI.ramille(q) for q in r["bois"][1:4]]), tiges=u(["rebirth:ramille_" + t for t in fv[:3]]), corolles=[f"rebirth:corolle_{t}" for t in fp[:3]], chapeaux=u([f"rebirth:chapeau_{T(q, FI.FLEURS)}" for q in r["chapeau"][1:]])[:3], charnu=[FEU_VEL(q) for q in r["feuille"]], fleurs=[f"rebirth:feuillage_{t}_{n}" for t in fp[:3] for n in (3, 2)], lampions=["rebirth:lampion_" + t for t in u([fl] + [T(q, FI.VIFS) for q in pet[-2:]])], filaments=["rebirth:filament_" + t for t in u([fl] + [T(q, FI.VIFS) for q in pet[-2:]])], plumes=u(["rebirth:ramille_" + T(q) for q in pet[1:]]), metal_fin=u(["rebirth:ramille_" + T(q) for q in list(r.get("metal", r["roche"]))[1:]])[:3], cristaux_fins=["rebirth:lueur_" + T(q) for q in list(r["verre"])[1:4]],
             herbes=[f"rebirth:{g}_{t}" for t in fv[:2] for g in ("haute", "herbe", "fougerette")] if vivant else ["rebirth:galets_" + t for t in ro[:2]])
    if vivant: d["plantes"] = [(f"rebirth:{g}_{t}", w) for t in fv[:2] for g, w in (("herbe", 5), ("fougerette", 3), ("haute", 1.6), ("litiere", 1.2))] + [(f"rebirth:fleurettes_{t}", 1.4) for t in fp[:2]] + [(f"rebirth:etoiles_{fl}", 1.0 if _cour is None or _cour.nuit else .25)] + ([(f"rebirth:bolets_{T(r['chapeau'][len(r['chapeau']) // 2], FI.FLEURS)}", .7)])
    else: d["plantes"] = [(f"rebirth:galets_{t}", 3) for t in ro[:2]]; d["semer"] = .12
    return {**r, **{k: (v * 2 if len(v) == 1 and k != "plantes" else v) if isinstance(v, list) else v for k, v in d.items() if k not in th}}
_FEUILLES = {"dark_oak_leaves": "olivine_1", "spruce_leaves": "malachite_1", "oak_leaves": "olivine_2", "jungle_leaves": "malachite_2", "azalea_leaves": "olivine_3", "flowering_azalea_leaves": "olivine_3", "birch_leaves": "olivine_3", "acacia_leaves": "olivine_2", "mangrove_leaves": "malachite_2", "cherry_leaves": "rose_3"}
_cour = None
def _plein(th):
    """Étire les listes trop courtes à la longueur que les familles attendent, sans changer l'ordre des teintes ; ajoute les rôles fins."""
    global _long
    if isinstance(th, str): th = THEMES[th]
    k = (builtins.id(th), _cour.c["id"] if _cour else "")
    if k not in _vie: _vie[k] = (th, _etire(roles(th)))
    return _vie[k][1]
def _etire(th):
    global _long
    if _long is None: _long = {k: len(v) for k, v in theme().items() if isinstance(v, list)}
    r = {}
    for k, v in th.items():
        if k not in _FINS and isinstance(v, (list, tuple)) and v and all(isinstance(q, str) for q in v): n = max(_long.get(k, 3), 1); v = [v[int(i * len(v) / n)] for i in range(n)] if len(v) < n else list(v)
        r[k] = v
    return r
# Anciennes petites formes, trop simples : au-dessous d'une taille, une famille plus fine prend le relais. (hauteur max, famille, facteur, min, max)
RELEVE = {"rochers": (99, "chaos", 1.25, 3, 14), "arche": (99, "arche_rocheuse", 1., 12, 60), "fougere": (99, "nid_de_fougeres", .72, 3, 8), "buisson": (99, "buisson_fleuri", 1.1, 3, 6), "fleur_geante": (13, "bouquet_fleurs", .68, 3, 8), "chene_geant": (15, "jeune_arbre", .95, 6, 14), "saule": (15, "jeune_arbre", .95, 6, 14),
          "champignon_cloche": (12, "champignons_touffe", .8, 3, 10), "champignon_plat": (12, "champignons_touffe", .8, 3, 10), "champignon_cone": (12, "champignons_touffe", .8, 3, 10), "champignon_disque": (12, "champignons_touffe", .8, 3, 10), "corail_eventail": (18, "gorgone", 1., 5, 18), "corail_tubes": (10, "eponge", 1., 4, 10), "bulbes": (14, "lampes", .8, 3, 11), "crosse": (10, "nid_de_fougeres", .72, 3, 8)}
def A(fam, h, th, n, pente=2., v=None, graine=0, opt=None, **k):
    """Groupe de formes : v tailles entre h[0] et h[1], n pour cent blocs sur cent."""
    th = _plein(th); h = h if isinstance(h, tuple) else (h, h)
    if fam in RELEVE and h[1] <= RELEVE[fam][0] and not k.get("brut"): _, fam, f, a, b = RELEVE[fam]; h = tuple(int(np.clip(round(q * f), a, b)) for q in h); opt = None
    k.pop("brut", None); v = v or (5 if h[1] <= 16 else 4 if h[1] <= 40 else 3)
    return _A(fam, h, th, n, pente, v, graine, opt, k)
def _A(fam, h, th, n, pente, v, graine, opt, k): return dict(_f=[(fam, int(round(h[0] + (h[1] - h[0]) * i / max(1, v - 1))) if v > 1 else h[1], th, graine * 13 + 5 * i + len(fam), opt or {}) for i in range(v)], n=n, pente=pente, **k)
# Cortèges : ce qui pousse, s'éboule ou cristallise entre les grandes formes. (famille, tailles, nombre pour cent blocs sur cent, pente)
CORTEGES = {
 "foret": [("nid_de_fougeres", (3, 7), 26, 2.8), ("buisson_fleuri", (3, 6), 20, 2.6), ("jeune_arbre", (7, 13), 13, 2.4), ("bouquet_fleurs", (3, 6), 12, 2.4), ("champignons_touffe", (3, 7), 12, 2.6), ("coussins", (2, 3), 12, 2.6), ("touffe", (3, 6), 10, 2.4), ("souche", (4, 8), 2.4, 1.8), ("tronc_creux", (14, 24), 1.0, 1.0), ("racines_arquees", (7, 15), 1.6, 2.), ("polypores", (10, 20), 1.3, 2.), ("liane_rideau", (8, 14), 1.1, 1.6), ("chaos", (5, 13), 2.0, 9.), ("barre", (5, 10), 1.5, 9.), ("galets", (2, 3), 5, 9.), ("buisson_houppes", (3, 6), 13, 2.6), ("ombelle", (6, 13), 6, 2.4), ("quenouille", (6, 14), 5, 2.4), ("arbre_grappes", (8, 14), 3, 2.2), ("eboulis", (2, 4), 5, 9.)],
 "prairie": [("touffe", (3, 8), 26, 2.4), ("bouquet_fleurs", (3, 7), 26, 2.4), ("buisson_fleuri", (3, 5), 9, 2.4), ("jeune_arbre", (7, 13), 5, 2.), ("coussins", (2, 3), 12, 2.4), ("nid_de_fougeres", (3, 6), 10, 2.4), ("rosette", (4, 7), 6, 2.2), ("champignons_touffe", (3, 5), 5, 2.4), ("barre", (4, 9), 1.5, 9.), ("chaos", (4, 10), 1.6, 9.), ("souche", (3, 6), .8, 1.6), ("galets", (2, 3), 5, 9.), ("buisson_houppes", (3, 5), 9, 2.4), ("quenouille", (5, 11), 6, 2.4), ("ombelle", (5, 10), 5, 2.4), ("arbre_grappes", (8, 13), 1.6, 2.2), ("eboulis", (2, 4), 4, 9.)],
 "savane": [("touffe", (3, 7), 24, 2.4), ("rosette", (4, 8), 10, 2.4), ("boules", (3, 5), 7, 2.2), ("cierges", (6, 13), 4, 2.), ("buisson_fleuri", (3, 5), 10, 2.4), ("jeune_arbre", (7, 13), 4, 2.), ("bouquet_fleurs", (3, 5), 8, 2.4), ("table_de_pierre", (8, 16), .7, 3.), ("barre", (5, 11), 1.8, 9.), ("chaos", (4, 12), 2.2, 9.), ("souche", (3, 7), 1., 1.6), ("galets", (2, 3), 9, 9.), ("buisson_houppes", (2, 5), 9, 2.4), ("ombelle", (7, 14), 3.4, 2.2), ("quenouille", (5, 10), 4, 2.4), ("eboulis", (2, 5), 7, 9.)],
 "nuit": [("lampes", (4, 9), 14, 2.4), ("champignons_touffe", (3, 8), 14, 2.6), ("nid_de_fougeres", (3, 7), 16, 2.8), ("panaches", (6, 11), 4, 2.2), ("bouquet_fleurs", (3, 7), 10, 2.4), ("buisson_fleuri", (3, 5), 9, 2.6), ("jeune_arbre", (7, 13), 9, 2.4), ("coussins", (2, 3), 9, 2.6), ("touffe", (3, 7), 9, 2.4), ("racines_arquees", (7, 14), 1.6, 2.), ("polypores", (9, 18), 1.4, 2.), ("liane_rideau", (8, 14), 1.4, 1.6), ("chaos", (4, 12), 2., 9.), ("barre", (4, 9), 1.2, 9.), ("souche", (4, 8), 1.4, 1.8), ("couvee", (3, 6), 6, 2.6), ("ombelle", (6, 13), 7, 2.4), ("arbre_grappes", (8, 14), 4, 2.4), ("buisson_houppes", (3, 5), 8, 2.6), ("eboulis", (2, 4), 3, 9.)],
 "marais": [("touffe", (4, 9), 24, 2.4), ("lampes", (4, 9), 9, 2.4), ("nid_de_fougeres", (3, 6), 12, 2.6), ("coussins", (2, 3), 12, 2.4), ("champignons_touffe", (3, 7), 8, 2.4), ("bouquet_fleurs", (3, 7), 10, 2.4), ("racines_arquees", (6, 13), 2.4, 2.), ("jeune_arbre", (7, 13), 6, 2.2), ("liane_rideau", (8, 13), 1.4, 1.6), ("souche", (4, 7), 1.6, 1.8), ("tronc_creux", (13, 20), .9, 1.), ("chaos", (3, 9), 1.2, 9.), ("quenouille", (5, 11), 9, 2.4), ("couvee", (2, 5), 5, 2.4), ("ombelle", (5, 11), 5, 2.4), ("buisson_houppes", (2, 5), 8, 2.4)],
 "corail": [("anemone", (3, 8), 12, 2.6), ("gorgone", (5, 13), 9, 2.6), ("eponge", (4, 10), 7, 2.6), ("polypes", (3, 7), 8, 2.6), ("villosites", (3, 7), 7, 2.6), ("panaches", (5, 10), 6, 2.4), ("galets", (2, 3), 6, 9.), ("chaos", (4, 11), 2., 9.), ("barre", (4, 9), 1.2, 9.), ("couvee", (3, 7), 10, 2.6), ("arbre_grappes", (6, 11), 4, 2.6), ("eboulis", (2, 4), 5, 9.)],
 "chair": [("villosites", (3, 8), 16, 2.8), ("polypes", (3, 7), 7, 2.8), ("anemone", (3, 8), 8, 2.8), ("panaches", (6, 12), 4, 2.4), ("gorgone", (6, 13), 4, 2.6), ("os_epars", (4, 9), 3, 2.4), ("eponge", (4, 9), 4, 2.6), ("couvee", (3, 8), 10, 2.8), ("arbre_grappes", (6, 12), 3, 2.4)],
 "os": [("os_epars", (3, 10), 7, 2.6), ("chaos", (4, 11), 2.2, 9.), ("galets", (2, 3), 11, 9.), ("barre", (4, 9), 1.6, 9.), ("tafoni", (6, 12), 1.2, 3.), ("stalagmites", (4, 10), 1.6, 3.), ("eboulis", (2, 5), 9, 9.)],
 "desert": [("galets", (2, 3), 13, 9.), ("chaos", (4, 13), 3., 9.), ("barre", (4, 11), 2.2, 9.), ("yardang", (5, 14), 1.4, 2.4), ("table_de_pierre", (7, 16), .9, 3.), ("tafoni", (5, 13), 1.5, 3.), ("dalles_inclinees", (6, 15), 1., 3.), ("eboulis", (2, 5), 12, 9.)],
 "cristal": [("druse", (3, 8), 8, 4.), ("galets", (2, 3), 8, 9.), ("chaos", (4, 11), 2., 9.), ("dalles_inclinees", (6, 14), 1., 3.), ("epines", (4, 9), 2.4, 3.), ("barre", (4, 9), 1.2, 9.), ("eboulis", (2, 5), 7, 9.)],
 "metal": [("dendrite", (5, 11), 4, 3.), ("vrilles", (6, 15), 2.6, 3.), ("epines", (4, 10), 3.4, 3.), ("cubes", (4, 9), 1.8, 3.), ("druse", (3, 6), 3, 4.), ("galets", (2, 3), 9, 9.), ("chaos", (4, 11), 2., 9.), ("barre", (4, 9), 1.2, 9.), ("eboulis", (2, 5), 7, 9.)],
 "lave": [("lave_cordee", (2, 4), 9, 2.4), ("hornito", (4, 12), 2., 2.4), ("pave_de_colonnes", (3, 8), 2., 2.4), ("galets", (2, 3), 11, 9.), ("chaos", (4, 12), 2.4, 9.), ("druse", (3, 6), 2., 4.), ("barre", (4, 9), 1.2, 9.), ("tafoni", (5, 11), 1., 3.), ("eboulis", (2, 5), 9, 9.)],
 "glace": [("penitents", (4, 10), 4, 2.6), ("serac", (8, 20), 1.6, 3.), ("congere", (2, 5), 7, 2.2), ("druse", (3, 7), 3, 4.), ("chaos", (4, 11), 2., 9.), ("galets", (2, 3), 6, 9.), ("barre", (4, 9), 1.2, 9.), ("eboulis", (2, 5), 6, 9.)],
 "sel": [("stalagmites", (3, 11), 3., 3.), ("druse", (3, 7), 5, 4.), ("galets", (2, 3), 8, 9.), ("dalles_inclinees", (5, 12), 1., 3.), ("barre", (4, 9), 1.6, 9.), ("chaos", (3, 9), 1.6, 9.), ("congere", (2, 4), 3, 2.2), ("eboulis", (2, 5), 7, 9.)],
}
def cortege(sorte, th, d=1., sauf=(), eau=False, **k):
    """Les groupes d'un cortège, à la densité d. sorte : un ou plusieurs noms séparés par +. sauf : familles à taire."""
    L, vus = [], set()
    for q in sorte.split("+"):
        for fam, h, n, p in CORTEGES[q]:
            if fam in sauf or fam in vus: continue
            vus.add(fam); L.append(A(fam, h, th, round(n * d, 3), p, **({"eau": True} if eau else {}), **k))
    return L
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

VOISINE = {"jais": "cendre", "cendre": "ivoire", "ivoire": "soufre", "rouille": "garance", "ocre": "rouille", "soufre": "ocre", "olivine": "malachite", "malachite": "olivine", "turquoise": "celeste", "celeste": "turquoise", "lapis": "amethyste", "amethyste": "orchidee", "orchidee": "rose", "garance": "ocre", "rose": "orchidee"}
def teintes(flore):
    """Trois livrées de plus pour chaque forme : feuillage plus clair, plus sombre, ou d'une teinte voisine. Troncs et roches ne changent que de valeur."""
    clair, sombre, voisin = [], [], []
    for t in FI.TE:
        for g, n in (("feuillage", 3), ("velours", 3)):
            for i in range(1, n + 1): clair.append(f"rebirth:{g}_{t}_{i}>rebirth:{g}_{t}_{min(n, i + 1)}"); sombre.append(f"rebirth:{g}_{t}_{i}>rebirth:{g}_{t}_{max(1, i - 1)}"); voisin.append(f"rebirth:{g}_{t}_{i}>rebirth:{g}_{VOISINE[t]}_{i}")
        for g in ("herbe", "fougerette", "haute", "penne", "houppe") + (("ramille", "branche") if t != "ivoire" else ()): voisin.append(f"rebirth:{g}_{t}>rebirth:{g}_{VOISINE[t]}")
        if t in FI.FLEURS and VOISINE[t] in FI.FLEURS:
            for g in ("corolle", "fleurettes", "chapeau", "bolets"): voisin.append(f"rebirth:{g}_{t}>rebirth:{g}_{VOISINE[t]}"); sombre.append(f"rebirth:{g}_{t}>rebirth:{g}_{VOISINE[t]}")
    return [clair, sombre, voisin] if flore else [clair, sombre]
def ecrire(m):
    import actifs as AC, formes, vivants, roches, variable, titans  # noqa: F401  (elles enregistrent leurs familles)
    c = json.loads(json.dumps({k: v for k, v in m.c.items() if k != "biomes"})); c["biomes"] = []; tot = 0
    if c.get("forme", "") not in ("iles", "bulles"): c.setdefault("sentes", dict(ech=150, larg=.075))
    c.setdefault("teintes", teintes(m.flore))
    for b in m.c["biomes"]:
        q = {k: v for k, v in b.items() if k != "actifs"}; q["actifs"] = []
        for a in b["actifs"]:
            noms = []
            for fam, h, th, gr, opt in a["_f"]:
                k = hashlib.md5(json.dumps([th, opt], sort_keys=True, default=str).encode()).hexdigest()[:6]; noms.append(AC.forme(f"{fam}_{h}_{k}_{gr}", fam, h, th, gr, **opt))
            q["actifs"].append(dict({k: v for k, v in a.items() if k != "_f"}, a=noms)); tot += len(noms)
        c["biomes"].append(q)
    AC.garder(); os.makedirs(SORTIE, exist_ok=True); json.dump(c, open(os.path.join(SORTIE, m.c["id"] + ".json"), "w"), ensure_ascii=False, separators=(",", ":")); return tot
def charger():
    d = os.path.join(ICI, "planetes")
    for f in sorted(os.listdir(d)):
        if f.endswith(".py") and not f.startswith("_"): importlib.import_module("planetes." + f[:-3])
    import cortege as CO; CO.appliquer(sys.modules[__name__]) if not getattr(CO, "fait", False) else None; CO.fait = True
    import scenes as SC; SC.appliquer(sys.modules[__name__]) if not getattr(SC, "fait", False) else None; SC.fait = True
    # filons communs à toutes les régions d'un monde : ce que sa fiche annonce doit s'y trouver
    commun = {"alpha_centauri": [F("minecraft:coal_block", .20, 2.4), F("minecraft:raw_iron_block", .22, 2.4), F("minecraft:raw_copper_block", .20, 2.4), F("minecraft:raw_gold_block", .05, 1.8), F("rebirth:exotite_ore", .012, 1.4)], "ross_128_b": [F("minecraft:coal_block", .40, 2.8)], "kepler_442b": [F("minecraft:coal_block", .35, 2.6)]}
    for id, L in commun.items():
        for b in MONDES[id].c["biomes"]: b["filons"] = [*b.get("filons", ()), *L]
if __name__ == "__main__":
    import genese; genese.charger(); q = sys.argv[1:]
    for id, m in genese.MONDES.items():
        if q and id not in q: continue
        print(id, genese.ecrire(m), "formes", flush=True)
    import actifs; actifs.garder() if q else actifs.menage()
