# -*- coding: utf-8 -*-
"""Les salles préfabriquées : chaque plan est composé ici, bloc par bloc, puis écrit dans data/rebirth/salles/<id>.json que le jeu assemble.
Repère : x vers la droite, y vers le haut (0 = là où l'on marche), p = profondeur depuis la paroi d'entrée (p = 0). On entre en regardant vers le nord.
  python3 salles.py                     écrit tous les plans
  python3 salles.py voir atlas [n …]    planche de vues /tmp/kit/salle_atlas.jpg
"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); DATA = os.path.join(HERE, "..", "..", "src", "main", "resources", "data", "rebirth", "salles")
GEANTS = {}
def specs():
    """Gabarit de chaque machine géante, lu dans le code du jeu : une seule source."""
    import re
    J = os.path.join(HERE, "..", "..", "src", "main", "java")
    for d, _, fs in os.walk(J):
        for f in fs:
            if f.endswith(".java"):
                for m in re.finditer(r'new GiantSpec\("(\w+)", (\d+), (\d+), (\d+)\)', open(os.path.join(d, f)).read()): GEANTS[m[1]] = tuple(int(q) for q in m.groups()[1:])
specs()
class Salle:
    def __init__(s, id, nom, w, d, bas, haut, texte): s.id, s.nom, s.w, s.d, s.bas, s.haut, s.texte, s.c, s.geants, s.lampes = id, nom, w, d, bas, haut, texte, {}, [], []; s.R = w // 2
    def set(s, x, y, p, st): s.c[x, y, p] = st if ":" in st else "rebirth:" + st
    def rem(s, x0, x1, y0, y1, p0, p1, st):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for p in range(min(p0, p1), max(p0, p1) + 1): s.set(x, y, p, st(x, y, p) if callable(st) else st)
    def vide(s, x0, x1, y0, y1, p0, p1):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for p in range(p0, p1 + 1): s.c.pop((x, y, p), None)
    # ---- parois : la part de plaque vient de la place dans la salle ; les plaques sont centrées sur l'axe
    def par(s, n, x, y, p, y0=0):
        px, pz, py = (x + 1) % 3, (s.d // 2 - p + 1) % 3, (y - y0) % 3
        return f"{n}[px={px},py={py},pz={pz}]"
    def mur(s, x0, x1, y0, y1, p0, p1, n="paroi_bord", base=0): s.rem(x0, x1, y0, y1, p0, p1, lambda x, y, p: s.par(n, x, y, p, base))
    def coque(s, niveaux, montants=(), motif=None):
        """Six faces : plancher, plafond, quatre murs. niveaux : pour chaque hauteur, « 0 1 2 » (rangée de la plaque), « L » (ligne de lumière) ou « M » (bandeau sombre) ;
        montants : profondeurs (et abscisses, + 1000) des nervures ; motif(mur, n, bande) : variante de la plaque n (« trappe », « ventilee ») ou rien."""
        R, D = s.R, s.d - 1; NV = niveaux.split(); assert len(NV) == s.haut - s.bas - 1, (len(NV), s.haut - s.bas - 1); s.nue = set()
        for x in range(-R, R + 1):
            for y in range(s.bas, s.haut + 1):
                for p in range(0, D + 1):
                    b = (x in (-R, R)) + (p in (0, D)); hz = y in (s.bas, s.haut)
                    if not b and not hz: continue
                    s.nue.add((x, y, p)); px, pz = (x + 1) % 3, (s.d // 2 - p + 1) % 3; P3 = lambda n, r: f"{n}[px={px},py={r},pz={pz}]"
                    if hz: s.set(x, y, p, P3("montant_bord", (y - s.bas) % 3) if b else P3("plancher_bord" if y == s.bas else "plafond_bord", 1)); continue
                    along = p if x in (-R, R) else x + 1000; q = NV[y - s.bas - 1]
                    if b == 2 or along in montants: s.set(x, y, p, P3("montant_bord", (y - s.bas) % 3))
                    elif q == "L": s.set(x, y, p, f"paroi_bord_eclairee[ambiance=jour,facing=down,px={px},pz={pz}]")
                    elif q == "M": s.set(x, y, p, P3("montant_bord", 1))
                    else:
                        n = (s.d // 2 - p + 1) // 3 if x in (-R, R) else (x + 1) // 3; bande = NV[:y - s.bas - 1].count("0") + (q == "0"); mur = "g" if x == -R else "d" if x == R else "a" if p == 0 else "f"
                        v = motif(mur, n, bande) if motif else None; s.set(x, y, p, P3("paroi_bord" + (f"_{v}" if v else ""), q))
    def geant(s, id, x, y, p, f="south", **kw):
        """Machine posée : (x, y, p) = milieu de la façade, au sol ; f = direction de la façade."""
        w, h, d = GEANTS[id]; r = dict(south=(1, 0), north=(-1, 0), east=(0, 1), west=(0, -1))[f]; b = dict(south=(0, 1), north=(0, -1), east=(-1, 0), west=(1, 0))[f]
        for lx in range(-((w - 1) // 2), w // 2 + 1):
            for ly in range(h):
                for lz in range(d):
                    q = (x + r[0] * lx + b[0] * lz, y + ly, p + r[1] * lx + b[1] * lz)
                    if q in s.c and s.c[q] != "minecraft:air": raise SystemExit(f"{s.id} : {id} heurte {s.c[q]} en {q}")
                    s.c[q] = "#" + id
        s.geants.append((x, y, p, id, f, kw.get("lien", -1)))
    def passerelle(s, x0, x1, p0, p1, y=0):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for p in range(p0, p1 + 1):
                if (x, y, p) not in s.c: s.set(x, y, p, "passerelle")
    def finir(s):
        """Garde-corps : un côté se ferme quand il donne sur le vide (même règle que dans le jeu)."""
        N = dict(north=(0, 1), south=(0, -1), east=(1, 0), west=(-1, 0)); plein = lambda q: q in s.c and not s.c[q].startswith(("rebirth:cables_pendants", "rebirth:chemin_de", "rebirth:plaque", "minecraft:air"))
        for (x, y, p), st in list(s.c.items()):
            if not st.startswith("rebirth:passerelle") or "escalier" in st: continue
            v = {}
            for n, (dx, dp) in N.items():
                q = (x + dx, y, p + dp); bas = (q[0], y - 1, q[2]); porte = p + dp == 0 or (q not in s.c and abs(q[0]) == s.R)
                v[n] = not (plein(q) or plein(bas) and "chemin" not in s.c[bas] or porte)
            s.c[x, y, p] = "rebirth:passerelle[" + ",".join(f"{k}={str(b).lower()}" for k, b in sorted(v.items())) + "]"
        return s
    # ---- sorties
    def monde(s): return {(x, y, -p): st for (x, y, p), st in s.c.items() if not st.startswith("#") and st != "minecraft:air"}, [(x, y, -p, i, f) for x, y, p, i, f, _ in s.geants]
    def ecrire(s):
        os.makedirs(DATA, exist_ok=True); pal, blocs = [], []
        ordre = lambda q: (q[1], q[2], q[0])
        for q in sorted(s.c, key=ordre):
            st = s.c[q]
            if st.startswith("#") or st == "minecraft:air": continue
            if st not in pal: pal.append(st)
            blocs.append([q[0], q[1], q[2], pal.index(st), 1 if q in s.nue else 0])
        # suites le long de x : [y, p, x0, longueur, état, coque]
        R_ = []
        for x, y, p, i, c in blocs:
            if R_ and R_[-1][0] == y and R_[-1][1] == p and R_[-1][4] == i and R_[-1][5] == c and R_[-1][2] + R_[-1][3] == x: R_[-1][3] += 1
            else: R_.append([y, p, x, 1, i, c])
        o = dict(id=s.id, nom=s.nom, texte=s.texte, largeur=s.w, profondeur=s.d, bas=s.bas, haut=s.haut, palette=pal, blocs=R_, machines=[list(g) for g in s.geants])
        json.dump(o, open(os.path.join(DATA, s.id + ".json"), "w"), ensure_ascii=False, separators=(",", ":")); print(s.id, f"{s.w} × {s.haut - s.bas + 1} × {s.d}", len(blocs), "blocs,", len(s.geants), "machines,", len(pal), "états,", os.path.getsize(os.path.join(DATA, s.id + ".json")) // 1024, "ko")
SALLES = {}
def salle(f): SALLES[f.__name__] = f; return f
exec(compile(open(os.path.join(HERE, "plans.py")).read(), "plans.py", "exec"))
def voir(id, noms=()):
    import numpy as np, voir as V
    from PIL import Image, ImageDraw
    s = SALLES[id]().finir(); c, g = s.monde(); R, D = s.R, s.d; L = [(x + .5, y + .5, z + .5, .55) for (x, y, z), st in c.items() if "eclairee" in st and (x + z) % 3 == 0] + [(x + .5, y, z + .5, .9) for (x, y, z), st in c.items() if "ship_light" in st] + [(x + .5, y + 3, z + .5, .5) for x, y, z, i, f in g if i in ("bobine_tesla", "fusion_reactor", "jump_drive")]
    A = {}
    def rendu(nom, cam, cible, fov=80, coupe=None, lum=True, W=1000, H=640):
        k = str(coupe and coupe.__name__)
        if k not in A: q = V.scene(c, g, coupe or (lambda p: False)); a = V.tableau(q); A[k] = (a, None)
        a, _ = A[k]; tex = V.TX.image(); a2 = a.copy(); im = V.vue(a2, tex, cam, cible, W, H, fov, lum=L if lum else None); ImageDraw.Draw(im).text((8, 6), nom, fill=(255, 220, 90)); return im
    def toit(p): return p[1] >= s.haut - 0 or p[2] >= 0 or p[0] >= R
    vues = {"coupe": lambda: rendu("coupe (toit et deux murs retirés)", (R * 2.6, s.haut * 2.2, D * .9), (0, 0, -D / 2), 52, toit, False), **{k: (lambda v=v, k=k: rendu(k, *v)) for k, v in s.vues.items()}}
    # les UV dépendent de la pile complète : tout préparer d'abord
    for q in (None, toit): V.tableau(V.scene(c, g, q or (lambda p: False)))
    ims = [f() for k, f in vues.items() if not noms or k in noms]; n = len(ims); W = Image.new("RGB", (1000 * min(2, n), 640 * ((n + 1) // 2))); [W.paste(im, (i % 2 * 1000, i // 2 * 640)) for i, im in enumerate(ims)]; W.save(f"/tmp/kit/salle_{id}.jpg", quality=90)
def icone(id, n=64):
    """Icône d'un module : la salle en coupe, contour sombre, comme les autres icônes du kit."""
    import numpy as np, voir as V, kit as K
    s = SALLES[id]().finir(); c, g = s.monde(); R, D = s.R, s.d; q = V.scene(c, g, lambda p: p[1] >= s.haut or p[2] >= 0 or p[0] >= R); a = V.tableau(q); a = V.tableau(q); tex = V.TX.image(); m = max(R * 2.2, s.haut - s.bas, D)
    cam = (m * 2.1, m * 1.75, m * 1.45); ct = (0, (s.haut + s.bas) / 2 - .5, -D / 2); f = [np.asarray(V.vue(a.copy(), tex, cam, ct, 512, 512, 32, bg=b)).astype(float) for b in ((255, 0, 255), (0, 255, 0))]
    al = np.clip(1 - abs(f[0] - f[1]).mean(2) / 170, 0, 1)[..., None]; im = np.concatenate([np.clip((f[0] - (1 - al) * (255, 0, 255)) / np.maximum(al, .02), 0, 255), al * 255], 2)
    ys, xs = np.nonzero(al[..., 0] > .3); y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1; k = max(y1 - y0, x1 - x0); cy, cx = (y0 + y1) // 2, (x0 + x1) // 2; pad = np.zeros((1024, 1024, 4)); pad[256:768, 256:768] = im; im = pad[cy + 256 - k // 2:cy + 256 - k // 2 + k, cx + 256 - k // 2:cx + 256 - k // 2 + k]
    K.icon(im, n).save(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "rebirth", "textures", "item", f"module_{id}.png"))
if __name__ == "__main__":
    if "voir" in sys.argv: a = sys.argv[sys.argv.index("voir") + 1:]; voir(a[0], a[1:])
    elif "icones" in sys.argv: [icone(k) for k in SALLES]
    else: [f().finir().ecrire() for f in SALLES.values()]
