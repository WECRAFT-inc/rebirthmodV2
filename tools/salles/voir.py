# -*- coding: utf-8 -*-
"""Aperçu d'une salle : lit les vrais états, modèles (.json, .obj, .rbm) et textures du mod, et rend la scène depuis n'importe quel point.
  python3 voir.py <salle> [vue …]     → /tmp/kit/salle_<id>.png
"""
import ctypes, gzip, json, math, os, re, struct, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets"); VAN = "/root/.cache/buildkit/assets-26.1/blocks"
sys.path.insert(0, os.path.join(HERE, "..", "kit"))
import kit as K
FP = ctypes.POINTER(ctypes.c_float)
class Textures:
    """Toutes les textures utiles, empilées dans une seule grande image."""
    def __init__(s): s.i, s.o, s.h = {}, [], 0
    W = 3072
    def get(s, n):
        if n in s.i: return s.i[n]
        ns, p = n.split(":") if ":" in n else ("minecraft", n); f = os.path.join(RES, ns, "textures", p + ".png") if ns != "minecraft" else os.path.join(VAN, p.split("/")[-1] + ".png")
        im = Image.open(f).convert("RGBA") if os.path.exists(f) else Image.new("RGBA", (16, 16), (255, 0, 255, 255))
        if ns == "minecraft" and im.height > im.width: im = im.crop((0, 0, im.width, im.width))
        s.i[n] = (0, s.h, im.width, im.height); s.o.append((s.h, im)); s.h += im.height; return s.i[n]
    def image(s):
        W = Image.new("RGBA", (s.W, s.h)); [W.paste(im, (0, y)) for y, im in s.o]; return np.asarray(W, np.float32).copy()
TX = Textures(); _MOD, _BS = {}, {}
def quad(P, UV, n, col=(1, 1, 1), glow=0, alpha=1): return (np.asarray(P, float), UV, np.asarray(n, float), col, glow, alpha)
def objq(path):
    V, T, N, C, out, mt = [], [], [], [], [], ""; tx = "rebirth:block/kit"
    for l in open(os.path.join(RES, path.replace(":", "/"))):
        a = l.split()
        if not a: continue
        if a[0] == "mtllib" and "deco.mtl" in l: tx = "rebirth:block/kit_deco"
        if a[0] == "v": V.append(list(map(float, a[1:4])))
        elif a[0] == "vt": T.append(list(map(float, a[1:3])))
        elif a[0] == "vn": N.append(list(map(float, a[1:4])))
        elif a[0] == "vc": C.append(list(map(float, a[1:4])))
        elif a[0] == "usemtl": mt = a[1]
        elif a[0] == "f":
            ix = [[int(q) for q in p.split("/")] for p in a[1:]]; ix += [ix[-1]] * (4 - len(ix))
            out.append((tx, [V[i[0] - 1] for i in ix], [T[i[1] - 1] for i in ix], N[ix[0][2] - 1], [C[i[3] - 1] if len(i) > 3 else (1, 1, 1) for i in ix], mt == "kit_glow", mt == "kit_glass"))
    return out
FACE = dict(north=((1, 0, 0), (0, 0, 0), (0, 1, 0), (1, 1, 0), (0, 0, -1)), south=((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1), (0, 0, 1)), east=((1, 0, 1), (1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 0)), west=((0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0), (-1, 0, 0)),
            up=((0, 1, 1), (1, 1, 1), (1, 1, 0), (0, 1, 0), (0, 1, 0)), down=((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1), (0, -1, 0)))
def modele(n):
    """Liste de (texture, 4 points, 4 uv [v vers le bas], normale, couleurs, lueur, vitre, cullface)."""
    if n in _MOD: return _MOD[n]
    ns, p = n.split(":") if ":" in n else ("minecraft", n); f = os.path.join(RES, ns, "models", p + ".json"); out = []
    if ns == "minecraft" or not os.path.exists(f): _MOD[n] = None; return None
    j = json.load(open(f)); tx, el, q = dict(j.get("textures", {})), j.get("elements"), j
    while el is None and q.get("parent", "").startswith("rebirth:"): q = json.load(open(os.path.join(RES, "rebirth", "models", q["parent"][8:] + ".json"))); tx = {**q.get("textures", {}), **tx}; el = q.get("elements"); j = {**q, **j}
    if j.get("loader") == "neoforge:composite":
        for c in j["children"].values(): out += [(t, P, UV, n_, C, g, gl, None) for t, P, UV, n_, C, g, gl in objq(c["model"])]
    elif "model" in j: out = [(t, P, UV, n_, C, g, gl, None) for t, P, UV, n_, C, g, gl in objq(j["model"])]
    elif el is None and "cube_all" in j.get("parent", ""): el = [{"from": [0] * 3, "to": [16] * 3, "faces": {d: {"texture": "#all", "cullface": d} for d in FACE}}]
    for e in el or ():
        a, b = np.array(e["from"], float) / 16, np.array(e["to"], float) / 16
        for d, fc in e["faces"].items():
            *P, nn = FACE[d]; P = [a + np.array(p_) * (b - a) for p_ in P]; t = fc["texture"]
            while t.startswith("#"): t = tx[t[1:]]
            u = fc.get("uv") or {"north": (16 - b[0] * 16, 16 - b[1] * 16, 16 - a[0] * 16, 16 - a[1] * 16), "south": (a[0] * 16, 16 - b[1] * 16, b[0] * 16, 16 - a[1] * 16), "east": (16 - b[2] * 16, 16 - b[1] * 16, 16 - a[2] * 16, 16 - a[1] * 16), "west": (a[2] * 16, 16 - b[1] * 16, b[2] * 16, 16 - a[1] * 16), "up": (a[0] * 16, a[2] * 16, b[0] * 16, b[2] * 16), "down": (a[0] * 16, 16 - b[2] * 16, b[0] * 16, 16 - a[2] * 16)}[d]
            u = [q_ / 16 for q_ in u]; col = [(1, 1, 1)] * 4 if "tintindex" not in fc else [(.95, .97, 1)] * 4
            if "neoforge_data" in e: P = [q_ + np.array(nn) * .003 for q_ in P]          # surcouche lumineuse : même plan dans le jeu
            out.append((t, P, [(u[0], u[3]), (u[2], u[3]), (u[2], u[1]), (u[0], u[1])], nn, col, "neoforge_data" in e, False, fc.get("cullface")))
    _MOD[n] = out; return out
def lire(st): m = re.match(r"([a-z0-9_:./]+)(?:\[(.*)\])?$", st); return m[1], dict(p.split("=") for p in m[2].split(",")) if m[2] else {}
def parts(st):
    """Modèles d'un état : [(nom, x, y)]."""
    if st in _BS: return _BS[st]
    b, pr = lire(st); ns, n = b.split(":"); f = os.path.join(RES, ns, "blockstates", n + ".json")
    if not os.path.exists(f): _BS[st] = []; return []
    j = json.load(open(f)); out = []; ok = lambda w: all(pr.get(k_) in str(v).split("|") for k_, v in w.items())
    for k_, v in j.get("variants", {}).items():
        if all(pr.get(q.split("=")[0]) == q.split("=")[1] for q in k_.split(",") if q): v = v[0] if isinstance(v, list) else v; out.append((v["model"], v.get("x", 0), v.get("y", 0))); break
    for c in j.get("multipart", []):
        w = c.get("when", {}); hit = any(ok(q) for q in w["OR"]) if "OR" in w else all(ok(q) for q in w["AND"]) if "AND" in w else ok(w)
        if hit: v = c["apply"]; v = v[0] if isinstance(v, list) else v; out.append((v["model"], v.get("x", 0), v.get("y", 0)))
    _BS[st] = out; return out
def rot(x, y): return K.rotm("y", -y) @ K.rotm("x", -x)
def rbm(n, spin=0):
    b = gzip.open(os.path.join(RES, "rebirth", "giant", n + ".rbm")).read(); v = b[3:4]; g, q = struct.unpack_from("<HI", b, 4); o = 10; G, out = [], []
    for _ in range(g): p = struct.unpack_from("<3fBfff", b, o); o += 25; o += 12 if v == b"3" else 1 if v == b"4" else 0; G.append(p)
    for _ in range(q):
        gi, fl, al, a, c, d = struct.unpack_from("<BBB3b", b, o); o += 6; P, U, C = [], [], []
        for _ in range(4): r = struct.unpack_from("<3h2H3B", b, o); o += 13; P.append([w / 64 for w in r[:3]]); U.append([w / 65535 for w in r[3:5]]); C.append([w / 255 for w in r[5:8]])
        N_ = np.array((a, c, d)) / 127; P = np.array(P); gr = G[gi]
        if gr[4] and spin and gr[4] < 1000: M = K.rotm("xyz"[gr[3]], spin * gr[4]); pv = np.array(gr[:3]); P = (P - pv) @ M.T + pv; N_ = M @ N_
        out.append((P, U, N_, C, bool(fl & 1), al / 255))
    return out
ANG = dict(south=0, east=90, north=180, west=270)
OPQ = {}
def opaque(st):
    b, _ = lire(st)
    if b not in OPQ: OPQ[b] = b.startswith(("rebirth:paroi_", "rebirth:plancher_", "rebirth:plafond_")) or b.startswith("minecraft:") and not any(q in b for q in ("glass", "air", "slab", "stairs", "light", "chain", "bars", "wall"))
    return OPQ[b]
def scene(cells, geants, cache=lambda p: False, spin=0):
    """cells : {(x, y, z): état} dans le repère du monde ; geants : [(x, y, z, id, façade)]."""
    out = []; NB = dict(north=(0, 0, -1), south=(0, 0, 1), east=(1, 0, 0), west=(-1, 0, 0), up=(0, 1, 0), down=(0, -1, 0))
    for (x, y, z), st in cells.items():
        if cache((x, y, z)): continue
        L = parts(st); o = np.array((x, y, z), float)
        if not L and st.startswith("minecraft:"):
            n = lire(st)[0][10:]
            if n == "air": continue
            for d, (dx, dy, dz) in NB.items():
                q = cells.get((x + dx, y + dy, z + dz))
                if q and opaque(q) and not cache((x + dx, y + dy, z + dz)): continue
                *P, nn = FACE[d]; out.append((f"minecraft:block/{n}", [np.array(p_) + o for p_ in P], [(0, 1), (1, 1), (1, 0), (0, 0)], nn, [(1, 1, 1)] * 4, n in ("sea_lantern", "glowstone", "pearlescent_froglight"), "glass" in n and .5 or 1))
            continue
        for mo, rx, ry in L:
            M = rot(rx, ry) if rx or ry else None
            for t, P, UV, nn, C, g, gl, cu in modele(mo) or ():
                if cu and M is None:
                    dx, dy, dz = NB[cu]; q = cells.get((x + dx, y + dy, z + dz))
                    if q and opaque(q) and not cache((x + dx, y + dy, z + dz)): continue
                P = np.asarray(P, float); nn = np.asarray(nn, float)
                if M is not None: P = (P - .5) @ M.T + .5; nn = M @ nn
                out.append((t, P + o, UV, nn, C, g, .45 if gl else 1))
    for x, y, z, n, f in geants:
        M = K.rotm("y", ANG[f]); o = np.array((x + .5, y, z + .5))
        for P, UV, nn, C, g, al in rbm(n, spin): out.append(("rebirth:giant/kit_grand" if n.startswith("grand_") else "rebirth:giant/kit", P / 16 @ M.T + o, UV, M @ nn, C, g, al))
    return out
def tableau(Q):
    a = np.zeros((len(Q), 37), np.float32); [TX.get(q[0]) for q in Q]
    for i, (t, P, UV, nn, C, g, al) in enumerate(Q):
        x, y, w, hh = TX.get(t); a[i, :12] = np.asarray(P).ravel(); uv = np.asarray(UV, float); a[i, 12:20] = np.stack([(x + np.clip(uv[:, 0], 0, 1) * (w - .02)) / TX.W, (y + np.clip(uv[:, 1], 0, 1) * (hh - .02)) / TX.h], 1).ravel(); a[i, 20:23] = nn; a[i, 23:35] = np.asarray(C, float).ravel(); a[i, 35] = g; a[i, 36] = al
    return a
def vue(a, tex, cam, cible, W=1000, H=700, fov=75, bg=(10, 11, 15), lum=None):
    cam, cible = np.array(cam, float), np.array(cible, float); f = cible - cam; f /= np.linalg.norm(f); r = np.cross(f, (0, 1, 0)); r /= np.linalg.norm(r); u = np.cross(r, f); S = 2; P = a[:, :12].reshape(-1, 4, 3); z = (P - cam) @ f
    k = (z > .08).all(1); b = np.ascontiguousarray(a[k].copy()); pers = 10.; ctr = cam + f * pers; sc = W * S / 2 / math.tan(math.radians(fov / 2)) / pers
    if lum is not None:                                              # lumière approchée : chaque lampe éclaire en s'éloignant
        m = b[:, :12].reshape(-1, 4, 3).mean(1); L = np.full(len(b), .30)
        for (x, y, zz, p) in lum: d2 = ((m - (x, y, zz)) ** 2).sum(1); L += p / (1 + d2 * .10)
        L = np.clip(L, 0, 1.12); gl = b[:, 35] > 0; L[gl] = 1; b[:, 23:35] *= L[:, None]
    im = np.zeros((H * S, W * S, 3), np.float32); im[:] = bg; zb = np.full((H * S, W * S), 1e9, np.float32); t = tex.copy(); t[..., 3] /= 255; F = lambda v: np.ascontiguousarray(np.asarray(v, np.float32))
    R_, U_, F_, C_ = F(r), F(u), F(f), F(ctr)
    K.LIB.raster(b.ctypes.data_as(FP), len(b), t.ctypes.data_as(FP), t.shape[1], t.shape[0], R_.ctypes.data_as(FP), U_.ctypes.data_as(FP), F_.ctypes.data_as(FP), C_.ctypes.data_as(FP), ctypes.c_float(sc), ctypes.c_float(pers), W * S, H * S, im.ctypes.data_as(FP), zb.ctypes.data_as(FP), 0)
    return Image.fromarray(np.clip(im, 0, 255).astype("uint8")).resize((W, H), Image.BOX)
