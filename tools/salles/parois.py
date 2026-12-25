# -*- coding: utf-8 -*-
"""Parois de bord : de grandes plaques de 3 × 3 blocs, raccordées sans autre mod. Chaque état (px, py, pz) dit quelle part de la plaque
montre chaque face ; une plaque se peint d'un seul tenant (96 × 96 texels, comme les machines du kit) puis se découpe en neuf.
  python3 parois.py          tout écrire (textures, modèles, états, objets)
  python3 parois.py voir     planche /tmp/kit/parois.png
"""
import json, os, sys, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, "..", "kit"))
import pixels as PX
PX.add("coque", "#b4b8bf", sh=(.82, .66, .52, .40), hi=(.26, .50, .74, .95), cool=.25)      # gris clair presque neutre des coques
ROOT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "rebirth")
N = 96; R = PX.RAMP
def teinte(v, rampe): return R[rampe][np.clip(np.round(v + 4), 0, 8).astype(int)].astype(np.uint8)

class Plaque:
    """Carte de valeurs (tons autour de la base) et rampe par texel ; ce qui dépasse d'un bord revient par l'autre."""
    def __init__(s, rampe, seed): s.v, s.r, s.g, s.rr, s.base = np.zeros((N, N)), np.full((N, N), rampe, object), np.zeros((N, N)), random.Random(seed), rampe
    def rect(s, x0, y0, x1, y1, v=None, rampe=None, plus=0):
        z = np.s_[y0:y1, x0:x1]
        if v is not None: s.v[z] = v
        s.v[z] += plus
        if rampe: s.r[z] = rampe
    def cadre(s, x0, y0, x1, y1, haut, bas):
        PX._frame(s.v, x0, y0, x1, y1, haut, bas)
    def reflets(s, x0, y0, x1, y1, amp=.8):
        """Tôle brossée : longues bandes horizontales de valeurs voisines, comme sur les machines."""
        s.v[y0:y1, x0:x1] += PX._bands(y1 - y0, s.rr, amp, 1)[:, None]
    def vis(s, x, y): s.v[y, x] = 2.8; s.v[y + 1, x] = -3.2; s.v[y, x + 1] = -1.6
    def fente(s, x0, y0, x1, y1, pas=3):
        s.v[y0:y1, x0:x1] = -2.6
        for y in range(y0 + 1, y1 - 1, pas): s.v[y, x0 + 1:x1 - 1] = 1.2; s.v[y, x0 + 1:x0 + 1 + (x1 - x0) // 3] = 2.0
    def texte(s, t, x, y, rampe, v=2.5):
        m = PX.pixtext(t); hh, w = m.shape; z = s.v[y:y + hh, x:x + w]; z[m] = v; q = s.r[y:y + hh, x:x + w]; q[m] = rampe; return w
    def usure(s, n=26, amp=.6): s.v += PX._soft(N, N, s.rr, n, amp)
    def joint(s, clair=1.5):
        """Bord de la grande plaque : un joint sombre partagé, puis une arête claire en haut et à gauche."""
        s.rect(0, 0, N, 1, -2.4); s.rect(0, 0, 1, N, -2.4); s.rect(1, 1, N, 2, clair); s.rect(1, 1, 2, N, clair * .7); s.rect(1, N - 1, N, N, -1.5); s.rect(N - 1, 1, N, N, -1.1); g = s.rr.randrange(8, 50); s.rect(g, 1, g + 26, 2, clair + 1)
    def image(s):
        o = np.zeros((N, N, 4), np.uint8); o[..., 3] = 255
        for k in set(s.r.ravel()): m = s.r == k; o[m, :3] = teinte(s.v, k)[m]
        return o

def coque(p, seuil=22):
    """Fond commun aux parois claires : bandeau haut, grand champ, plinthe ; un filet ambre court dans le bandeau, à la même hauteur partout."""
    p.reflets(0, 0, N, seuil, .5); p.reflets(0, seuil, N, N - 18, .55); p.reflets(0, N - 18, N, N, .4); p.joint()
    p.rect(0, seuil, N, seuil + 1, -1.9); p.rect(0, seuil + 1, N, seuil + 2, 1.5); p.rect(0, N - 18, N, N - 17, -1.9); p.rect(0, N - 17, N, N - 16, 1.4); p.rect(0, N - 16, N, N - 1, None, "steel", -.3)
    for x in (5, N - 7):
        for y in (5, N - 9): p.vis(x, y)
def paroi():
    p = Plaque("coque", 11); coque(p); p.cadre(9, 29, N - 9, N - 25, -1.5, 1.3); p.cadre(10, 30, N - 10, N - 26, 1.0, -1.1)
    p.rect(14, 10, 38, 12, 0, "amber"); p.rect(41, 10, 44, 12, 0, "amber"); p.rect(14, 10, 38, 11, 1.6, "amber"); p.rect(N // 2, N - 16, N // 2 + 1, N - 1, -1.8); p.rect(N // 2 + 1, N - 16, N // 2 + 2, N - 1, 1.2); p.usure(); return p
def trappe():
    p = Plaque("coque", 23); coque(p); x0, y0, x1, y1 = 20, 28, 76, 74
    p.rect(x0, y0, x1, y1, -2.8); p.rect(x0 + 2, y0 + 2, x1 - 2, y1 - 2, 0, "steel"); p.reflets(x0 + 2, y0 + 2, x1 - 2, y1 - 2, .7); p.cadre(x0 + 2, y0 + 2, x1 - 2, y1 - 2, 1.9, -1.9); p.cadre(x0 + 7, y0 + 7, x1 - 7, y1 - 7, -1.8, 1.3)
    for y in (y0 + 8, y1 - 15): p.rect(x0 - 3, y, x0 + 6, y + 7, 0, "iron"); p.cadre(x0 - 3, y, x0 + 6, y + 7, 1.8, -2); p.rect(x0 - 1, y + 3, x0 + 4, y + 4, -2, "iron")
    p.rect(x1 - 15, y0 + 17, x1 - 5, y0 + 29, -2.6, "char"); p.rect(x1 - 13, y0 + 19, x1 - 9, y0 + 27, 0, "amber"); p.cadre(x1 - 13, y0 + 19, x1 - 9, y0 + 27, 2, -2)
    [p.vis(x, y) for x in (x0 + 4, x1 - 6) for y in (y0 + 4, y1 - 7)]; p.texte("ACCÈS", x0 + 11, y0 + 13, "char", 0); p.rect(x0 + 11, y0 + 26, x0 + 31, y0 + 27, 0, "char"); p.rect(x0 + 11, y0 + 29, x0 + 24, y0 + 30, 0, "char")
    p.rect(14, 10, 38, 12, 0, "amber"); p.rect(14, 10, 38, 11, 1.6, "amber"); p.usure(18); return p
def ventilee():
    p = Plaque("coque", 37); coque(p); x0, y0, x1, y1 = 14, 29, 82, 73; p.rect(x0 - 2, y0 - 2, x1 + 2, y1 + 2, 0, "iron"); p.cadre(x0 - 2, y0 - 2, x1 + 2, y1 + 2, 1.8, -2)
    p.r[y0:y1, x0:x1] = "char"; m = (x0 + x1) // 2; p.fente(x0, y0, m - 2, y1, 4); p.fente(m + 2, y0, x1, y1, 4); [p.vis(x, y) for x in (x0 - 1 + 1, x1 - 1) for y in ()]
    p.rect(14, 10, 38, 12, 0, "amber"); p.rect(14, 10, 38, 11, 1.6, "amber"); p.rect(60, 8, 82, 15, -2.4, "char"); [p.rect(62 + i * 5, 10, 65 + i * 5, 13, 1.4, c) for i, c in enumerate(("green", "green", "amber", "green"))]; p.usure(18); return p
def eclairee(lueur=False):
    """Paroi à ligne de lumière : la rampe traverse la plaque d'un bord à l'autre ; elle suit l'ambiance du bord et les alertes."""
    p = Plaque("coque", 41); p.reflets(0, 0, N, N, .5); p.joint(); y = 38
    for a, b in ((0, 24), (72, N)): p.cadre(6, a + 6, N - 6, b - 4 if b < N else b - 6, -1.4, 1.2)
    p.rect(0, 28, N, 68, 0, "iron"); p.rect(0, 28, N, 29, 1.9); p.rect(0, 67, N, 68, -2.2); p.reflets(0, 29, N, 67, .5); p.rect(0, y - 2, N, y + 22, -3, "char"); p.rect(0, y, N, y + 20, 0, "char"); p.g[y:y + 20, :] = 1
    for x in (0, 48): p.rect(x, 31, x + 1, 36, -2); p.rect(x + 1, 31, x + 2, 36, 1.2); p.rect(x, 60, x + 1, 66, -2); p.rect(x + 1, 60, x + 2, 66, 1.2)
    p.usure(14)
    if not lueur: return p
    o = np.zeros((N, N, 4), np.uint8); q = np.interp(np.arange(20), (0, 2, 5, 14, 17, 19), (150, 205, 255, 255, 205, 150)).round()
    for x in range(N): o[y:y + 20, x, :3] = q[:, None] * (1 if x % 48 not in (0, 47) else .55); o[y:y + 20, x, 3] = 255
    return o
def plancher():
    p = Plaque("iron", 53); p.reflets(0, 0, N, N, .35); p.joint(1.1)
    for i in range(2):
        for j in range(2):
            x0, y0 = 4 + i * 46, 4 + j * 46; p.cadre(x0, y0, x0 + 43, y0 + 43, -1.5, 1.0); p.cadre(x0 + 1, y0 + 1, x0 + 42, y0 + 42, .8, -.9)
            for y in range(y0 + 6, y0 + 38, 4):
                for k, x in enumerate(range(x0 + 5 + ((y - y0 - 6) // 4 % 2) * 4, x0 + 36, 8)): p.v[y, x:x + 4] = 1.3; p.v[y + 1, x:x + 4] = -1.3
            for x in (x0 + 3, x0 + 38):
                for y in (y0 + 3, y0 + 38): p.v[y, x] = 2; p.v[y + 1, x] = -2.4
    p.usure(30, .5); return p
def plafond():
    p = Plaque("char", 67); p.reflets(0, 0, N, N, .4); p.joint(1.2); p.cadre(6, 6, N - 6, N - 6, -1.6, 1.2)
    for a in (0, 1):                                    # deux caissons, une grille ronde au centre
        x0 = 12 + a * 38; p.rect(x0, 12, x0 + 34, N - 12, -.6); p.cadre(x0, 12, x0 + 34, N - 12, 1.5, -1.8); p.cadre(x0 + 4, 16, x0 + 30, 38, -1.6, 1.1); p.cadre(x0 + 4, N - 38, x0 + 30, N - 16, -1.6, 1.1)
    Y, X = np.mgrid[0:N, 0:N]; d = np.hypot(X - 47.5, Y - 47.5); p.v[d < 15] = -2.6; p.v[(d >= 13) & (d < 15)] = 1.6
    for r in (4, 8, 12): p.v[(d >= r - .7) & (d < r + .7)] = .9
    p.v[(d < 13) & ((abs(X - 47.5) < 1) | (abs(Y - 47.5) < 1))] = 1.4; p.usure(24, .5); return p
def montant():
    """Montant : même dessin à chaque bloc de large, trois blocs de haut ; une saignée sombre au milieu, un filet ambre."""
    p = Plaque("char", 71); p.reflets(0, 0, N, N, .5)
    for i in range(3):
        x = i * 32; p.rect(x, 0, x + 1, N, -2.2); p.rect(x + 1, 0, x + 2, N, 1.6); p.rect(x + 31, 0, x + 32, N, -1.6); p.rect(x + 11, 0, x + 21, N, -2.4); p.rect(x + 12, 0, x + 13, N, 1.0); p.rect(x + 15, 0, x + 17, N, 0, "iron")
        for y in (0, 48): p.rect(x + 2, y, x + 31, y + 1, -2.2); p.rect(x + 2, y + 1, x + 31, y + 2, 1.7); p.vis(x + 5, y + 6); p.vis(x + 25, y + 6); p.vis(x + 5, y + 40); p.vis(x + 25, y + 40); p.rect(x + 13, y + 14, x + 19, y + 34, 0, "amber"); p.cadre(x + 13, y + 14, x + 19, y + 34, 2, -2)
    return p
FAMILLE = dict(montant_bord=("Montant de bord", montant), paroi_bord=("Paroi de bord", paroi), paroi_bord_trappe=("Paroi de bord à trappe", trappe), paroi_bord_ventilee=("Paroi de bord ventilée", ventilee), paroi_bord_eclairee=("Paroi de bord éclairée", eclairee),
               plancher_bord=("Plancher technique", plancher), plafond_bord=("Plafond technique", plafond))

def j(path, o): os.makedirs(os.path.dirname(path), exist_ok=True); json.dump(o, open(path, "w"), indent=1, ensure_ascii=False)
def ecrire():
    T = os.path.join(ROOT, "textures", "block", "paroi"); os.makedirs(T, exist_ok=True); [os.remove(os.path.join(T, f)) for f in os.listdir(T)]
    for nom, (fr, f) in FAMILLE.items():
        c = nom.replace("paroi_bord", "p").replace("_bord", ""); feuilles = {c: f().image()}
        if nom == "paroi_bord_eclairee": feuilles[c + "_l"] = eclairee(True)
        for k, im in feuilles.items():
            for a in range(3):
                for b in range(3):
                    q = im[(2 - b) * 32:(3 - b) * 32, a * 32:(a + 1) * 32]                      # b : rangée depuis le bas
                    if q[..., 3].any(): Image.fromarray(q).save(os.path.join(T, f"{k}_{a}{b}.png"))
        st = {}; t = lambda a, b, k=c: f"rebirth:block/paroi/{k}_{a}{b}"
        lum = nom == "paroi_bord_eclairee"
        for x in range(3):
            for y in ((1,) if lum else range(3)):
                for z in range(3):
                    n = f"{nom}_{x}{y}{z}"
                    # colonne vue de l'extérieur : vers l'ouest pour la face nord, vers l'est pour la face sud…
                    faces = dict(north=(2 - x, y), south=(x, y), east=(2 - z, y), west=(z, y), up=(x, 2 - z), down=(x, z)); el = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"texture": "#" + d, "cullface": d} for d in faces}}
                    tx = {d: t(*q) if not lum or d not in ("up", "down") else t(q[0], q[1], "p") for d, q in faces.items()}; mo = {"parent": "minecraft:block/block", "textures": dict(tx, particle=t(1, 1)), "elements": [el]}
                    if lum:
                        cot = ("north", "south", "east", "west"); mo["render_type"] = "minecraft:cutout"; mo["textures"].update({d + "_l": t(*faces[d], c + "_l") for d in cot})
                        mo["elements"].append({"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}, "faces": {d: {"texture": f"#{d}_l", "cullface": d, "tintindex": 0} for d in cot}})
                    j(os.path.join(ROOT, "models", "block", "paroi", n + ".json"), mo); st[f"px={x},py={y},pz={z}" if not lum else f"px={x},pz={z}"] = {"model": f"rebirth:block/paroi/{n}"}
        j(os.path.join(ROOT, "blockstates", nom + ".json"), {"variants": st}); j(os.path.join(ROOT, "models", "item", nom + ".json"), {"parent": f"rebirth:block/paroi/{nom}_111"})
    print(len(FAMILLE), "parois,", len(os.listdir(T)), "textures")
def voir():
    ims = []
    for nom, (fr, f) in FAMILLE.items():
        a = f().image()
        if nom == "paroi_bord_eclairee": l = eclairee(True); a = np.where(l[..., 3:] > 0, l, a)
        ims.append(np.tile(a, (2, 2, 1)))
    W = Image.new("RGB", (3 * 400, 3 * 400), (20, 20, 24)); [W.paste(Image.fromarray(a[..., :3]).resize((388, 388), Image.NEAREST), (i % 3 * 400 + 6, i // 3 * 400 + 6)) for i, a in enumerate(ims)]; W.save("/tmp/kit/parois.png")
if __name__ == "__main__": voir() if "voir" in sys.argv else ecrire()
