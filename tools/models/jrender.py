"""Rendu de contrôle de modèles Java (JSON de blocs) : orthographique, z-buffer, texels nets.
render(model_json, textures={ref: PIL.Image}, yaw, pitch, size) -> PIL.Image"""
import math, json, os
import numpy as np
from PIL import Image

FACES = {  # coins (TL, TR, BL) en convention UV Minecraft
    "north": lambda a, b: ((b[0], b[1], a[2]), (a[0], b[1], a[2]), (b[0], a[1], a[2])),
    "south": lambda a, b: ((a[0], b[1], b[2]), (b[0], b[1], b[2]), (a[0], a[1], b[2])),
    "east":  lambda a, b: ((b[0], b[1], b[2]), (b[0], b[1], a[2]), (b[0], a[1], b[2])),
    "west":  lambda a, b: ((a[0], b[1], a[2]), (a[0], b[1], b[2]), (a[0], a[1], a[2])),
    "up":    lambda a, b: ((a[0], b[1], a[2]), (b[0], b[1], a[2]), (a[0], b[1], b[2])),
    "down":  lambda a, b: ((a[0], a[1], b[2]), (b[0], a[1], b[2]), (a[0], a[1], a[2])),
}
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}
NORM = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}

def _rotm(axis, ang):
    c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    if axis == "x": return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == "y": return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])

def resolve_tex(model, key):
    t = model.get("textures", {})
    k = key
    for _ in range(8):
        if k.startswith("#"): k = t.get(k[1:], k)
        else: break
    return k

def load_textures(model, assets):
    out = {}
    for k, v in model.get("textures", {}).items():
        ref = resolve_tex(model, v)
        if ref.startswith("#"): continue
        ns, p = ref.split(":") if ":" in ref else ("minecraft", ref)
        f = os.path.join(assets, ns, "textures", p + ".png")
        if os.path.exists(f): out[ref] = Image.open(f).convert("RGBA")
    return out

def faces_of(model, block_rot=(0, 0)):
    out = []
    bx, by = block_rot
    B = _rotm("y", -by) @ _rotm("x", -bx)
    for el in model["elements"]:
        a, b = el["from"], el["to"]
        R, o = np.eye(3), np.zeros(3)
        if "rotation" in el:
            r = el["rotation"]; R = _rotm(r["axis"], r["angle"]); o = np.array(r["origin"], float)
        for fn, fd in el.get("faces", {}).items():
            P = np.array(FACES[fn](a, b), float)
            P = (P - o) @ R.T + o
            P = (P - 8) @ B.T + 8
            n = B @ R @ np.array(NORM[fn], float)
            uv = fd.get("uv")
            if uv is None:
                # uv auto
                if fn in ("up", "down"): uv = [a[0], a[2], b[0], b[2]]
                elif fn in ("north", "south"): uv = [a[0], 16 - b[1], b[0], 16 - a[1]]
                else: uv = [a[2], 16 - b[1], b[2], 16 - a[1]]
            out.append((P, n, uv, resolve_tex(model, fd["texture"]), fd.get("rotation", 0), el.get("shade", True), fn, el.get("light", 0)))
    return out

def render(model, textures, yaw=35, pitch=28, size=512, block_rot=(0, 0), bg=(40, 43, 52), bounds=None, light=True):
    fl = faces_of(model, block_rot)
    y, p = math.radians(yaw), math.radians(pitch)
    cdir = np.array([math.sin(y) * math.cos(p), math.sin(p), -math.cos(y) * math.cos(p)])
    f = -cdir; right = np.cross(f, [0, 1, 0]); right /= np.linalg.norm(right); up = np.cross(right, f)
    allp = []
    for P, *_ in fl:
        allp += [P[0], P[1], P[2], P[1] + P[2] - P[0]]
    allp = np.array(allp)
    sx, sy = allp @ right, allp @ up
    if bounds is None: bounds = (sx.min(), sx.max(), sy.min(), sy.max())
    x0, x1, y0, y1 = bounds
    sc = (size * 0.9) / max(x1 - x0, y1 - y0)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    img = np.zeros((size, size, 3), np.float32); img[:] = bg
    zb = np.full((size, size), 1e9, np.float32)
    ldir = np.array([0.3, 0.9, -0.5]); ldir /= np.linalg.norm(ldir)
    for P, n, uv, tex, frot, shade, fn, lum in fl:
        if np.dot(n, cdir) <= 1e-6: continue
        T = textures.get(tex)
        if T is None: continue
        ta = np.asarray(T, np.float32)
        th, tw = ta.shape[:2]
        A, Bp, C = P[0], P[1], P[2]
        D = Bp + C - A
        pts = np.array([A, Bp, C, D])
        X = (pts @ right - cx) * sc + size / 2
        Y = size / 2 - (pts @ up - cy) * sc
        Z = pts @ f
        xa, xb = int(max(0, math.floor(X.min()))), int(min(size - 1, math.ceil(X.max())))
        ya, yb = int(max(0, math.floor(Y.min()))), int(min(size - 1, math.ceil(Y.max())))
        if xa > xb or ya > yb: continue
        gx, gy = np.meshgrid(np.arange(xa, xb + 1) + 0.5, np.arange(ya, yb + 1) + 0.5)
        e1 = np.array([X[1] - X[0], Y[1] - Y[0]]); e2 = np.array([X[2] - X[0], Y[2] - Y[0]])
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-9: continue
        dx, dy = gx - X[0], gy - Y[0]
        s = (dx * e2[1] - dy * e2[0]) / det
        t = (e1[0] * dy - e1[1] * dx) / det
        m = (s >= 0) & (s <= 1) & (t >= 0) & (t <= 1)
        if not m.any(): continue
        z = Z[0] + s * (Z[1] - Z[0]) + t * (Z[2] - Z[0])
        u0, v0, u1, v1 = uv
        ss, tt = s, t
        for _ in range((frot // 90) % 4):
            ss, tt = tt, 1 - ss
        u = (u0 + ss * (u1 - u0)) / 16 * tw
        v = (v0 + tt * (v1 - v0)) / 16 * th
        ui = np.clip(np.floor(u).astype(int), 0, tw - 1); vi = np.clip(np.floor(v).astype(int), 0, th - 1)
        col = ta[vi, ui]
        m &= col[..., 3] > 8
        sub = zb[ya:yb + 1, xa:xb + 1]
        m &= z < sub
        if not m.any(): continue
        k = SHADE[fn] if shade else 1.0
        if lum: k = 1.0
        if light and shade and not lum: k = 0.55 + 0.45 * max(0, float(np.dot(n, ldir))) if False else k
        rgb = col[..., :3] * k
        region = img[ya:yb + 1, xa:xb + 1]
        region[m] = rgb[m]
        sub[m] = z[m]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))

def sheet(model, textures, path, size=360, block_rot=(0, 0), views=((35, 28), (215, 28), (0, 0), (90, 0), (0, 89.9))):
    ims = [render(model, textures, yw, pt, size, block_rot) for yw, pt in views]
    W = Image.new("RGB", (size * len(ims), size))
    for i, im in enumerate(ims): W.paste(im, (i * size, 0))
    W.save(path)
    return W
