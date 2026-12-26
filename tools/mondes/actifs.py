"""Grandes formes des planètes : construites avec buildkit (github.com/elit722/Build-skill), écrites en .act (voir monde/gen/Actif.java).
Une forme déjà faite avec les mêmes réglages n'est pas refaite."""
import hashlib, json, os, struct, sys
import numpy as np
ICI = os.path.dirname(os.path.abspath(__file__)); SORTIE = os.path.join(ICI, "..", "..", "src", "main", "resources", "data", "rebirth", "genese", "actifs"); CACHE = os.environ.get("ACTIFS_CACHE") or os.path.join(ICI, "actifs.json")
sys.path.insert(0, os.environ.get("BUILDKIT", "/home/claude/bskill/Build-skill"))
from buildkit.assets import asset, THEMES
import fin
_c = json.load(open(CACHE)) if os.path.exists(CACHE) else {}
VUS = {}

def ecrire(b, chemin):
    lo, hi = b.limites(); a = b.a[tuple(slice(l, h + 1) for l, h in zip(lo, hi))]; o = np.asarray(b.o, int) + lo; u, inv = np.unique(a, return_inverse=True); inv = inv.reshape(a.shape); noms = [b.etats[k] for k in u]
    vide = {i for i, n in enumerate(noms) if n in ("air", "cave_air")}; pal, idx = [], {}
    for i, n in enumerate(noms):
        if i in vide: continue
        n = n.replace("minecraft:", "")
        if n not in pal: pal.append(n)
        idx[i] = pal.index(n)
    X, Y, Z = a.shape; assert Y <= 255, (chemin, Y); nb, y0, ln, pl = [], [], [], []
    for x in range(X):
        for z in range(Z):
            c = inv[x, :, z]; k = 0; y = 0
            while y < Y:
                v = c[y]
                if v in vide: y += 1; continue
                e = y
                while e < Y and c[e] == v: e += 1
                y0.append(y); ln.append(e - y); pl.append(idx[v]); k += 1; y = e
            if k > 255: raise ValueError(chemin)
            nb.append(k)
    f = open(chemin, "wb"); f.write(struct.pack(">IH", 0x41435431, len(pal)))
    for n in pal: q = n.encode(); f.write(struct.pack(">H", len(q)) + q)
    f.write(struct.pack(">hhhHHHI", *o, X, Y, Z, len(y0))); f.write(bytes(nb)); f.write(bytes(y0)); f.write(bytes(ln)); f.write(struct.pack(f">{len(pl)}{'H' if len(pal) > 255 else 'B'}", *pl)); f.close(); return X, Y, Z, int(sum(ln))

def forme(nom, fam, h, theme, graine=0, **opt):
    """Fabrique (ou retrouve) une forme ; renvoie son nom. theme : nom de thème ou dictionnaire de rôles."""
    th = THEMES[theme] if isinstance(theme, str) and theme in THEMES else theme; cle = hashlib.md5(json.dumps([fam if isinstance(fam, str) else fam.__name__, h, th, graine, opt, VERSION.get(fam, 0), PASSE, *([GROS] if h >= fin.GRAND else [])], sort_keys=True, default=str).encode()).hexdigest(); VUS[nom] = cle; p = os.path.join(SORTIE, nom + ".act")
    if _c.get(nom) == cle and os.path.exists(p): return nom
    os.makedirs(SORTIE, exist_ok=True); b = fin.fabriquer(fam, h, th, graine, **opt); t = ecrire(b, p); _c[nom] = cle; len(_c) % 25 == 0 and json.dump(_c, open(CACHE, "w"), indent=0, sort_keys=True); os.environ.get("BAVARD") and print(f"  {nom} : {t[0]}x{t[1]}x{t[2]}, {t[3]} blocs, {os.path.getsize(p) // 1024} Ko", flush=True); return nom
GROS = 1   # la même chose pour les seules formes de cinquante-cinq blocs et plus
PASSE = 2   # à augmenter quand la dernière passe (fin.raffiner, tailles.etoffer) change : toutes les formes sont refaites
VERSION = {'arbre_monde': 2, 'porteuse': 3, 'arbre_tresse': 3, 'nid_de_fougeres': 3, 'jeune_arbre': 3, 'rosette': 5, 'panaches': 3, 'gorgone': 3, 'villosites': 3, 'anemone': 2, 'bouquet_fleurs': 2, 'buisson_fleuri': 2, 'champignons_touffe': 3, 'lampes': 2, 'liane_rideau': 2, 'souche': 2, 'touffe': 2, 'dendrite': 2}
def garder(): json.dump({k: _c[k] for k in sorted(_c)}, open(CACHE, "w"), indent=0, sort_keys=True)
def menage():
    """Retire les formes que plus aucun monde n'utilise."""
    for f in os.listdir(SORTIE):
        if f.endswith(".act") and f[:-4] not in VUS: os.remove(os.path.join(SORTIE, f)); _c.pop(f[:-4], None)
    json.dump({k: _c[k] for k in sorted(_c) if k in VUS}, open(CACHE, "w"), indent=0, sort_keys=True)
