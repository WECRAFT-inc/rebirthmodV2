"""Lumière des mondes pour les shaders : cartes de matière au format LabPBR (fichiers _s.png : poli, réflectance, translucidité, éclat), lues par tout
pack qui les gère (Complementary, BSL, Photon…), et groupes de blocs du pack Rebirth (shaderpack/shaders/block.properties). Appelé par generer.py."""
import glob, os, shutil
import numpy as np
from PIL import Image
from ecrire import A, R
P = os.path.join(R, "..", "..", "..", "shaderpack", "shaders", "block.properties"); DEB, FIN = "# --- mondes et salles (écrit par tools/mondes/lumiere.py) ---", "# --- fin des mondes et salles ---"
# recette → poli (0-255), réflectance (0-229 ; 230 et plus : métal), translucidité (0-190)
MAT = dict(metal=(196, 255, 0), miroir=(238, 26, 0), miroir_noir=(242, 24, 0), nacre=(198, 24, 60), pellicule=(232, 14, 0), prisme=(218, 16, 120), cristaux=(196, 14, 110), facettes=(164, 12, 30), polygones=(96, 10, 0), craquele=(84, 10, 30),
           peau_claire=(120, 9, 150), bulles=(146, 10, 100), circuits=(170, 18, 0), glyphes=(120, 12, 0), veine=(110, 12, 60), nappe=(210, 8, 120), rideau=(120, 6, 150), chapelet=(110, 9, 170), herbes=(48, 7, 190), touffe=(48, 7, 180), fleur=(60, 7, 190),
           cloche=(72, 8, 190), nervures=(76, 8, 170), feuilles=(70, 8, 170), feuillage=(70, 8, 170), houppe=(70, 8, 170), bulbe=(150, 12, 170), dentelle=(60, 8, 170), alveoles=(104, 9, 110), membrane=(130, 9, 150), anneaux=(96, 10, 60), yeux=(120, 10, 100), paillettes=(150, 40, 0), cactus=(70, 8, 120),
           verre=(230, 14, 0), lueur=(150, 10, 60), lampion=(120, 9, 120), cristal=(218, 16, 120), liane=(60, 7, 180), herbe=(48, 7, 190), feuillage_vif=(80, 8, 170), liane_vive=(60, 7, 180), fougerette=(48, 7, 190), penne=(56, 8, 190), haute=(48, 7, 190), corolle=(60, 7, 190), fleurettes=(60, 7, 190), etoiles=(60, 7, 190), chapeau=(120, 9, 150), bolets=(110, 9, 140), filament=(120, 10, 120))
MOTS = {("glace", "banquise", "glacon", "givre"): (206, 8, 120), ("ambre", "resine", "miel"): (222, 14, 160), ("verre", "vitrifi", "fulgurite", "halite", "cristal"): (222, 14, 60), ("pyrite", "hematite", "magnetite", "fer_pur", "cuivre", "laiton", "etain", "plomb", "bronze", "meteorique"): (180, 255, 0)}
SALLES = ["rebirth:" + b for b in ("paroi_bord", "paroi_bord_trappe", "paroi_bord_ventilee", "plancher_bord", "plafond_bord", "montant_bord")]
VEGETAL = {"herbes", "touffe", "fleur", "cloche", "chapelet", "nervures", "herbe", "liane"}

def matiere(id, rec):
    for mots, v in MOTS.items():
        if any(m in id for m in mots) and rec not in VEGETAL and rec not in ("ecorce", "craie", "nappe"): return v
    return MAT.get(rec)
def carte(f, mat, lum, surcouche=False):
    """La carte d'une texture : le poli suit la clarté, l'éclat ne sort que des texels clairs."""
    a = np.asarray(Image.open(f).convert("RGBA")).astype(float); l = a[..., :3] @ [.3, .55, .15] / 255; vu = a[..., 3] > 0; p, f0, sss = mat or (36, 10, 0); o = np.zeros(a.shape, np.uint8)
    m = l[vu].mean() if vu.any() else .5; o[..., 0] = np.clip(p * (1 + (l - m) * .7), 0, 250); o[..., 1] = f0; o[..., 2] = 64 + min(190, sss) if sss else 0; o[..., 3] = 255
    if lum:
        if surcouche: e = np.where(vu, .55 + .45 * l, 0)
        else: s = np.quantile(l[vu], .55) if vu.any() else 1; e = np.clip((l - s) / max(.05, 1 - s), 0, 1) ** .8 * vu
        o[..., 3] = np.where(e > .02, np.clip(e * (90 + 164 * min(1, lum / 12)), 1, 254), 255)
    Image.fromarray(o).save(f[:-4] + "_s.png")
    if os.path.exists(f + ".mcmeta"): shutil.copy(f + ".mcmeta", f[:-4] + "_s.png.mcmeta")
def ecrire(W, palette):
    """W : les mondes de donnees.py ; palette : [(id, genre, lumière)]."""
    L = [("monde", b[0], b[2], b[5].get("k", "plein"), b[5].get("l", 0)) for w in W for b in w["blocs"]] + [("palette", id, g, g, l) for id, g, l in palette]
    G = {k: [] for k in (10011, 10012, 10020, 10021, 10022, 10030, 10031, 10032, 10033)}; n = 0
    for f in glob.glob(f"{A}/textures/block/monde/*_s.png*") + glob.glob(f"{A}/textures/block/palette/*_s.png*"): os.remove(f)
    for dos, id, rec, k, lum in L:
        T = f"{A}/textures/block/{dos}/{id}"; mat = matiere(id, rec); veg = k in ("plante", "touffe", "liane", "herbe", "fougerette", "penne", "haute", "corolle", "fleurettes", "etoiles", "liane_vive") and rec not in ("prisme", "cristaux"); pierre = k in ("grappe", "cristal", "luisant") or rec in ("prisme", "cristaux")
        for s in ("", "_b", "_lueur", "_flanc", "_bout", "_haut", "_brin", "_b_brin", "_b_lueur"):
            if os.path.exists(T + s + ".png") and (mat or lum) and not (s in ("_flanc", "_bout") and not mat): carte(T + s + ".png", mat, lum if s in ("", "_b", "_lueur", "_b_lueur") else 0, s.endswith("_lueur")); n += 1
        eclaire = lum >= 3 and k not in ("chapeau",) or k in ("lueur", "lampion")
        g = 10033 if k == "feuillage_vif" else 10032 if k in ("feuillage", "houppe") else (10031 if eclaire else 10030) if veg else 10012 if pierre else 10011 if eclaire else 10020 if mat and mat[1] >= 230 else 10022 if k == "verre" else 10021 if mat and mat[0] >= 160 else 0
        if g: G[g].append("rebirth:" + id)
    G[10011].append("rebirth:paroi_bord_eclairee"); G[10021] += SALLES
    for q in glob.glob(f"{A}/textures/block/paroi/*.png"):                # parois des salles : tôle peinte, bandeau lumineux
        if not q.endswith("_s.png"): carte(q, (120, 24, 0), 14 if "_eclairee_l" in q else 0, True)
    t = open(P, encoding="utf-8").read()
    if DEB in t: t = t[:t.index(DEB)] + t[t.index(FIN) + len(FIN):].lstrip("\n")
    lignes, noms = t.rstrip("\n").split("\n"), {10011: "Blocs qui brillent (la surcouche lumineuse garde sa couleur)", 10012: "Cristaux : reflets nets, tranche qui s'allume", 10030: "Plantes : elles bougent et laissent passer la lumière", 10031: "Plantes lumineuses", 10032: "Feuillages : la couronne respire", 10033: "Feuillages lumineux"}
    for g in (10020, 10021, 10022):                                   # groupes du pack : une seule ligne par identifiant, on la complète
        for i, q in enumerate(lignes):
            if q.startswith(f"block.{g}="): v = q.split("=", 1); m = [x for x in v[1].split() if x not in TOUS(L)]; lignes[i] = v[0] + "=" + " ".join(m + G[g])
    t = "\n".join(lignes) + "\n" + DEB + "\n" + "".join(f"# {noms[g]}\nblock.{g}=" + " ".join(G[g]) + "\n" for g in noms) + FIN + "\n"
    open(P, "w", encoding="utf-8").write(t); print(n, "cartes de matière,", {g: len(v) for g, v in G.items()})
def TOUS(L): return {"rebirth:" + q[1] for q in L} | set(SALLES)
