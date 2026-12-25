"""Photos d'un morceau de planète écrit par Apercu.java : textures du jeu et du mod, soleil, ombres, lumière colorée, brume, reflets.
Le moteur de modèles vient de Build-skill (variable BUILDKIT, sinon le dossier voisin)."""
import ctypes, json, os, subprocess, sys
from functools import lru_cache
import numpy as np
from PIL import Image
ICI = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(ICI, "..", "..", "..", "src", "main", "resources"); ASS = os.path.join(RES, "assets", "rebirth")
sys.path.insert(0, os.environ.get("BUILDKIT", "/home/claude/bskill/Build-skill"))
from buildkit import modeles as MD
from buildkit.versions import lire_etat
SO = "/tmp/regard.so"
def lib():
    src = os.path.join(ICI, "regard.c")
    if not os.path.exists(SO) or os.path.getmtime(SO) < os.path.getmtime(src): subprocess.check_call(["gcc", "-O3", "-march=native", "-ffast-math", "-fopenmp", "-shared", "-fPIC", "-o", SO, src, "-lm"])
    return ctypes.CDLL(SO)
P = lambda a: a.ctypes.data_as(ctypes.c_void_p)
hx = lambda s: tuple(int(s.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4))
lin = lambda s, k=1.: np.array([(c / 255) ** 2.2 * k for c in (hx(s) if isinstance(s, str) else s)])
LUM = {"shroomlight": (15, (255, 150, 70)), "ochre_froglight": (15, (255, 205, 110)), "verdant_froglight": (15, (170, 255, 150)), "pearlescent_froglight": (15, (255, 170, 235)), "sea_lantern": (15, (170, 235, 255)), "glowstone": (15, (255, 200, 110)), "magma_block": (6, (255, 90, 20)), "lava": (15, (255, 110, 25)), "amethyst_cluster": (6, (190, 120, 255)), "large_amethyst_bud": (4, (190, 120, 255)),
       "crying_obsidian": (10, (140, 50, 255)), "end_rod": (14, (250, 240, 255)), "glow_lichen": (7, (140, 220, 190)), "candle": (12, (255, 190, 100)), "sea_pickle": (12, (190, 255, 170)), "lantern": (15, (255, 180, 90)), "soul_lantern": (10, (80, 220, 255)), "soul_fire": (10, (70, 210, 255)), "fire": (15, (255, 150, 50)), "beacon": (15, (180, 240, 255)), "torch": (14, (255, 190, 100)), "cave_vines": (14, (255, 180, 80)), "cave_vines_plant": (14, (255, 180, 80)), "jack_o_lantern": (15, (255, 170, 70)), "sculk_catalyst": (6, (60, 200, 210)), "respawn_anchor": (12, (160, 70, 255)), "conduit": (15, (190, 235, 255)), "redstone_lamp": (15, (255, 190, 110)), "enchanting_table": (7, (190, 120, 255)), "ender_chest": (7, (90, 255, 190))}

@lru_cache(None)
def mj(chemin):
    f = os.path.join(ASS, chemin); return json.load(open(f)) if os.path.exists(f) else None
@lru_cache(None)
def modele(nom):
    """(éléments, textures, rendu) d'un modèle du mod, parents compris."""
    t, el, rt, vus = {}, None, None, 0
    while nom and vus < 10:
        ns, _, c = nom.rpartition(":"); m = mj(f"models/{c}.json") if ns == "rebirth" else None
        if m is None:
            e, tx = MD._modele(nom) if nom else ([], {}); el = el or e
            for k, v in tx.items(): t.setdefault(k, v)
            break
        for k, v in m.get("textures", {}).items(): t.setdefault(k, v)
        el = el or m.get("elements"); rt = rt or m.get("render_type"); nom, vus = m.get("parent"), vus + 1
    def suivre(v):
        for _ in range(8):
            if not v.startswith("#"): return v
            v = t.get(v[1:], "")
        return ""
    return el or [], {k: suivre(v) for k, v in t.items()}, rt
def texture(atlas, nom):
    if not nom: return -1
    if not nom.startswith("rebirth:"): return atlas.texture(MD._court(nom))
    if nom in atlas.index: return atlas.index[nom]
    f = os.path.join(ASS, "textures", nom.split(":")[1] + ".png")
    if not os.path.exists(f): return atlas.unie((255, 0, 255))
    im = Image.open(f).convert("RGBA"); l = im.size[0]; im = im.crop((0, 0, l, min(l, im.size[1])))
    if im.size != (16, 16): im = im.resize((16, 16), Image.BOX)
    a = np.asarray(im, np.float32) / 255; a = a.copy(); a[..., :3] = a[..., :3] ** 2.2; return atlas.ajouter(nom, a)
def paves(etat, atlas):
    if "|" in etat:   # ce qui déborde d'une case voisine : ramilles
        e, *plus = etat.split("|"); out = [] if e in ("minecraft:air", "minecraft:cave_air") else list(paves(e, atlas))
        for p in plus:
            q, dx, dy, dz = p.split("@"); d = np.array([int(dx), int(dy), int(dz)], float); out += [(a, m, c - m @ d, f, g) for a, m, c, f, g in paves(q, atlas) if not ("feuillage" in q and np.allclose(m, np.eye(3)))]
        return out
    nom, props = lire_etat(etat)
    if nom == "minecraft:lava": t = atlas.unie((236, 112, 26)); return [(np.array([0, 0, 0, 1, 1, 1.]), np.eye(3), np.zeros(3), np.array([(t, 0, 0, 1, 1, 0)] * 6, float), 0.)]
    if not nom.startswith("rebirth:"): return MD.paves(etat.replace("minecraft:", ""), atlas)
    e = mj(f"blockstates/{nom.split(':')[1]}.json"); out = []
    for ap in MD._applique(e, props) if e else []:
        el, tex, _ = modele(ap["model"]); Rb = MD._rot("y", -ap.get("y", 0)) @ MD._rot("x", -ap.get("x", 0))
        for q in el:
            if q.get("shade") is False and "neoforge_data" in q and len(el) > 1 and q["from"] == [0, 0, 0]: continue   # couche de lueur : la lumière du bloc suffit ici
            p0, p1 = np.array(q["from"], float), np.array(q["to"], float); M, o = np.eye(3), np.full(3, 8.); r = q.get("rotation")
            if r and "axis" in r:
                M, o = MD._rot(r["axis"], r.get("angle", 0)), np.array(r["origin"], float)
                if r.get("rescale"): k = 1 / np.cos(np.radians(abs(r.get("angle", 0)))); M = M @ np.diag([1 if c == r["axis"] else k for c in "xyz"])
            Ai = np.linalg.inv(Rb @ M); dec = o - Ai @ (Rb @ (o - 8) + 8); faces = np.full((6, 6), -1.)
            for i, f in enumerate(MD.FACES):
                w = q["faces"].get(f)
                if not w: continue
                n = w["texture"]; n = tex.get(n[1:], "") if n.startswith("#") else n; uv = w.get("uv") or MD._uv_defaut(f, p0, p1); faces[i] = (texture(atlas, n), *np.array(uv, float) / 16, w.get("rotation", 0) // 90)
            out.append((np.r_[p0, p1] / 16, Ai, dec / 16, faces, 0.))
    if out: return out
    t = atlas.unie((200, 0, 200)); return [(np.array([0, 0, 0, 1, 1, 1.]), np.eye(3), np.zeros(3), np.array([(t, 0, 0, 1, 1, 0)] * 6, float), 0.)]
@lru_cache(None)
def lumieres_mod():
    r = {}
    try:
        for w in json.load(open(os.path.join(RES, "data", "rebirth", "mondes.json")))["mondes"]:
            for b in w["blocs"]:
                if b["l"]: r["rebirth:" + b["id"]] = (b["l"], hx(b["c2"]))
        for b in json.load(open(os.path.join(RES, "data", "rebirth", "palette.json")))["blocs"]:
            if b["l"]: r["rebirth:" + b["id"]] = (b["l"], hx(b["c"]))
    except Exception: pass
    return r

class Scene:
    touffu = False   # montrer aussi ce qui déborde des feuillages (lent : pour une forme seule)
    def __init__(s, base):
        t = open(base + ".txt").read().split("\n"); s.S, s.H = map(int, t[0].split()); s.etats = [e for e in t[1:] if e]; s.a = np.fromfile(base + ".raw", "<u2").reshape(s.H, s.S, s.S)
        so = np.fromfile(base + ".sol", "<i2"); so = so.reshape(s.S, s.S, -1); s.bas = so[..., :2]; s.haut = so[..., 2:] if so.shape[2] > 2 else s.bas; s.sol, s.bio = s.bas[..., 0], s.bas[..., 1]; s.preparer()
    def deborder(s):
        """Le lancer de rayons ne lit que la case où il est : on y ajoute la fin des ramilles venues d'à côté."""
        ram = {i: dict(kv.split("=") for kv in e.split("[")[1][:-1].split(",")) for i, e in enumerate(s.etats) if e.startswith(("rebirth:ramille_", "rebirth:penne_", "rebirth:filament_", "rebirth:branche_", "rebirth:houppe_", "rebirth:bulbe_")) and "vers=" in e}
        feu = {i for i, e in enumerate(s.etats) if e.startswith("rebirth:feuillage_")} if s.touffu else set()
        if not ram and not feu: return
        aj = {}
        for i in feu:
            for y, z, x in np.argwhere(s.a == i):
                for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                    q = (y + d[1], z + d[2], x + d[0])
                    if 0 <= q[0] < s.H and 0 <= q[1] < s.S and 0 <= q[2] < s.S and s.a[q] == 0: aj.setdefault(q, set()).add(f"{s.etats[i]}@{-d[0]}@{-d[1]}@{-d[2]}")
        for i, p in ram.items():
            v = p["vers"]; d = ((("e" in v) - (v.endswith("o"))), ("h" in v) - (v[:1] == "b"), ("s" in v) - ("n" in v and v != "rien")) if v != "rien" else (0, 0, 0)
            if d == (0, 0, 0): continue
            for y, z, x in np.argwhere(s.a == i):
                q = (y + d[1], z + d[2], x + d[0])
                if 0 <= q[0] < s.H and 0 <= q[1] < s.S and 0 <= q[2] < s.S: aj.setdefault(q, set()).add(f"{s.etats[i]}@{-d[0]}@{-d[1]}@{-d[2]}")
        idx = {}
        for q, l in aj.items():
            e = s.etats[s.a[q]]; b = e.split("[")[0]
            if not (b == "minecraft:air" or any(k in b for k in ("ramille", "branche", "houppe", "bulbe", "rocaille", "penne", "filament", "herbe_", "fougerette", "haute_", "liane", "lampion", "etoiles", "bolets", "fleurettes", "galets", "litiere"))): continue
            n = "|".join([e, *sorted(l)])
            if n not in idx: idx[n] = len(s.etats); s.etats.append(n)
            s.a[q] = idx[n]
    def preparer(s):
        s.deborder()
        L = s.L = lib(); at = MD.Atlas(); vides = ("minecraft:air", "minecraft:cave_air", "minecraft:barrier", "minecraft:light", "minecraft:structure_void"); utiles = set(np.unique(s.a)); bl = [[] if e in vides or i not in utiles else paves(e, at) for i, e in enumerate(s.etats)]
        s.deb = np.cumsum([0] + [len(b) for b in bl]).astype(np.int32); tous = [q for b in bl for q in b] or [(np.zeros(6), np.eye(3), np.zeros(3), np.full((6, 6), -1.), 0.)]
        s.pv, s.mt, s.dc, s.fc = (np.ascontiguousarray(np.array([q[k] for q in tous], np.float32)) for k in range(4)); droit = np.array([np.allclose(q[1], np.eye(3)) and np.allclose(q[2], 0) for q in tous]); s.vr = (2 * droit).astype(np.uint8); s.tex = at.niveaux()
        s.pl = np.zeros(len(bl), np.uint8); s.eau = np.zeros(len(bl), np.uint8); s.lum = np.zeros((len(bl), 4), np.uint8); mod = lumieres_mod()
        for k, b in enumerate(bl):
            if not b: continue
            nom, pr = lire_etat(s.etats[k].split('|')[0]); c = nom.replace("minecraft:", ""); al = np.concatenate([s.tex[int(t), 0, ..., 3].ravel() for q in b for t in q[3][:, 0] if t >= 0] or [np.zeros(4)]); plein = len(b) == 1 and np.allclose(b[0][0], [0, 0, 0, 1, 1, 1]) and droit[s.deb[k]]
            s.eau[k] = c == "water"; s.pl[k] = 2 if s.eau[k] or "chute" in nom and False or ((al > .04) & (al < .96)).mean() > .25 else 1 if plein and al.min() > .96 or c == "grass_block" else 0
            v = mod.get(nom) or (15, (255, 130, 40)) * (c == "lava") or LUM.get(c) or next((LUM[q] for q in ("candle", "lantern", "torch") if c.endswith(q)), None)
            if v and pr.get("lit") != "false" and pr.get("berries") != "false": s.lum[k] = (v[0], *v[1])
        s.a = np.ascontiguousarray(s.a); n = s.a.size; s.d = np.zeros(n, np.uint8); L.distances(P(s.a), P(s.d), s.S, s.H, s.S); s.lu = np.zeros(n * 4, np.uint8); src = s.lum[:, 0].copy(); col = np.ascontiguousarray(s.lum[:, 1:]); L.lumiere(P(s.a), P(s.pl), P(src), P(col), P(s.lu), s.S, s.H, s.S)
    def photo(s, oeil, cible, taille=(1280, 720), fov=68, soleil=(215, 32), lum=("#ffe2b8", 2.6), haut="#3a78d8", bas="#bcd8ee", amb=("#a8c4f0", .75), ambb=("#8a8478", .30), lueur=2.6, brume=.0011, sol=0., hsol=70, nuages=.42, eau="#2a6a8a", etoiles=0., expo=1., ss=1, nao=6, bloom=.55, **_):
        W, H = taille[0] * ss, taille[1] * ss; o, c = np.array(oeil, float), np.array(cible, float); d = c - o; d /= np.linalg.norm(d); r = np.cross(d, [0, 1., 0]); r /= np.linalg.norm(r); u = np.cross(r, d); f = np.tan(np.radians(fov) / 2); cam = np.array([*o, *d, *r, *u, f * W / H, f], np.float32)
        a, e = np.radians(soleil[0]), np.radians(soleil[1]); S = (np.sin(a) * np.cos(e), np.sin(e), -np.cos(a) * np.cos(e)); A = np.array([*S, *lin(*lum), *lin(haut), *lin(bas), *lin(*amb), *lin(*ambb), lueur, brume, sol, hsol, nuages, *lin(eau), etoiles], np.float32); out = np.zeros((H, W, 3), np.float32)
        s.L.image(P(s.a), P(s.d), s.S, s.H, s.S, P(s.deb), P(s.pl), P(s.pv), P(s.mt), P(s.dc), P(s.fc), P(s.vr), P(s.tex), P(s.lum), P(s.lu), P(cam), P(A), W, H, ctypes.c_float(2 * f / H), nao, P(s.eau), P(out))
        import cv2
        if ss > 1: out = cv2.resize(out, taille, interpolation=cv2.INTER_AREA)
        if bloom:
            q = np.minimum(np.maximum(out - 1.05, 0), 3); p = cv2.resize(q, (taille[0] // 4, taille[1] // 4), interpolation=cv2.INTER_AREA); g = sum(cv2.GaussianBlur(p, (0, 0), k) * w for k, w in ((2, .5), (6, .35), (18, .25))); out = out + bloom * cv2.resize(g, taille)
        im = out * .62 * expo; im = np.clip(im * (2.51 * im + .03) / (im * (2.43 * im + .59) + .14), 0, 1) ** (1 / 2.2); return Image.fromarray((im * 255 + .5).astype(np.uint8))
    def belvedere(s, graine=0, hauteur=(2, 12), portee=260, n=500, bio=None, haut=.62, marge=.06):
        """Point de vue de promeneur : un endroit plutôt élevé, dégagé devant, avec un lointain et quelque chose de proche."""
        from scipy.ndimage import uniform_filter
        q = s.haut if bio is not None and not (s.bas[..., 1] == bio).any() else s.bas; s.sol, s.bio = q[..., 0], q[..., 1]
        rng = np.random.default_rng(graine); plein = s.a != 0; best = (-9, None, None); r = np.concatenate([np.arange(1, 40, 1.), np.arange(40, portee, 2.)]); S = s.S; so = np.maximum(s.sol, 0).astype(np.float32); m = uniform_filter(so, 91); e = np.sqrt(np.maximum(uniform_filter(so * so, 91) - m * m, 1)); rang = (so - m) / e; k0 = np.sort(rang[s.bio == bio] if bio is not None and (s.bio == bio).any() else rang.ravel()); lim = k0[int(haut * (len(k0) - 1))] if len(k0) else -9
        for _ in range(n):
            x, z = int(rng.uniform(marge, 1 - marge) * S), int(rng.uniform(marge, 1 - marge) * S); g = s.sol[z, x]
            if g < 2 or bio is not None and s.bio[z, x] != bio or rang[z, x] < lim: continue
            y = g + rng.uniform(*hauteur)
            if y >= s.H - 2 or plein[int(y) - 1:int(y) + 2, max(0, z - 2):z + 3, max(0, x - 2):x + 3].any(): continue
            for cap in rng.uniform(0, 2 * np.pi, 4):
                a = cap + np.linspace(-.5, .5, 11)[:, None, None]; e_ = np.linspace(-.30, .28, 9)[None, :, None]; X, Y, Z = (np.round(v).astype(int) for v in (x + r * np.cos(a) * np.cos(e_), y + r * np.sin(e_), z + r * np.sin(a) * np.cos(e_))); dans = (X >= 0) & (X < S) & (Y >= 0) & (Y < s.H) & (Z >= 0) & (Z < S); t = plein[np.clip(Y, 0, s.H - 1), np.clip(Z, 0, S - 1), np.clip(X, 0, S - 1)] & dans
                d = np.where(t.any(-1), r[t.argmax(-1)], 999); sorti = np.where((~dans).any(-1), r[(~dans).argmax(-1)], 999); vide = (d == 999)
                k = np.mean((d > 24) & (d < 90)) * .8 + 1.3 * np.mean((d >= 90) & (d < 999)) - 2.6 * np.mean(d < 9) - .5 * np.mean(d[:, :4] == 999) - .9 * np.mean(vide[:, :5] & (sorti[:, :5] < 130)) + .35 * np.std(np.minimum(d, portee)) / portee + .10 * np.mean((d > 9) & (d < 24)) - .35 * max(0, np.mean(d[:, 5:] < 999) - .75)
                if bio is not None:   # on regarde son biome, pas le voisin
                    q = np.arange(10, 120, 8); xx, zz = np.round(x + q * np.cos(cap)).astype(int), np.round(z + q * np.sin(cap)).astype(int); ok = (xx >= 0) & (xx < S) & (zz >= 0) & (zz < S); k += .6 * np.mean((s.bio[np.clip(zz, 0, S - 1), np.clip(xx, 0, S - 1)] == bio) & ok)
                if k > best[0]: best = (k, (x + .5, y + .5, z + .5), (x + 50 * np.cos(cap), y - 1., z + 50 * np.sin(cap)))
        return best[1], best[2]
