"""Icônes de porte par style (nos styles + modèles NTM) et surcharges des modèles d'objet des portes.
python3 door_style_icons.py"""
import json, os, re
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..", "..")
A = os.path.join(REPO, "src", "main", "resources", "assets", "rebirth")
J = os.path.join(REPO, "src", "main", "java", "fr", "wecraft", "rebirth", "door")

def styles():
    s = open(os.path.join(J, "DoorStyle.java")).read()
    out = []
    for m in re.finditer(r'^\s+([A-Z_]+)\("([^"]+)", Mode\.(\w+), "(\w+)", "(\w+)", [\d.f]+, (null|"\w+"), (true|false), (Glass\.\w+|true|false)', s, re.M):
        name, label, mode, panel, frame, stripe, hazard, glass = m.groups()
        if name.startswith("SAS"): continue
        out.append(dict(key=name, label=label, mode=mode, panel=panel, frame=frame, stripe=None if stripe == "null" else stripe.strip('"'),
                        hazard=hazard == "true", glass=glass))
    return out

def ntm():
    s = open(os.path.join(J, "NtmDoorData.java")).read()
    return [dict(key="ntm:" + m.group(1), id=m.group(1), w=int(m.group(2)), h=int(m.group(3)), obj=m.group(4), skin=m.group(5))
            for m in re.finditer(r'new Decl\("(\w+)", "[^"]+", (\d+), (\d+),.*?\n\s+"([\w.]+)", List\.of\("([\w.]+)"', s)]

def tex(name):
    return Image.open(os.path.join(A, "textures", "block", name + ".png")).convert("RGBA")

def our_icon(st):
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    fr = tex(st["frame"]).resize((32, 32), Image.NEAREST)
    pn = tex(st["panel"]).resize((22, 26), Image.NEAREST)
    body = Image.new("RGBA", (26, 30), (0, 0, 0, 0))
    body.paste(fr.crop((0, 0, 26, 30)), (0, 0))
    body.paste(pn, (2, 2))
    px = body.load()
    if st["stripe"]:
        sc = tex(st["stripe"]).resize((1, 1), Image.BOX).getpixel((0, 0))
        for x in range(2, 24):
            for y in (17, 18): px[x, y] = sc
    if st["hazard"]:
        for x in range(2, 24):
            for y in (25, 26): px[x, y] = (230, 180, 40, 255) if ((x + y) // 2) % 2 == 0 else (30, 30, 34, 255)
    g = st["glass"]
    glass = (120, 190, 220, 255)
    if g in ("Glass.PORTHOLE", "true"):
        for y in range(5, 12):
            for x in range(9, 17):
                if (x - 12.5) ** 2 + (y - 8) ** 2 <= 10: px[x, y] = glass
    elif g == "Glass.SLIT":
        for y in range(4, 15): px[12, y] = glass; px[13, y] = glass
    elif g == "Glass.BAND":
        for x in range(4, 22):
            for y in (7, 8, 9): px[x, y] = glass
    elif g == "Glass.FULL":
        for x in range(5, 21):
            for y in range(4, 16): px[x, y] = glass
    elif g == "Glass.BARS":
        for x in range(6, 20):
            for y in range(5, 13): px[x, y] = (40, 46, 52, 255) if x % 3 == 0 else (90, 100, 110, 255)
    mode = st["mode"]
    line = (18, 20, 24, 255)
    if mode == "SPLIT":
        for y in range(2, 28): px[12, y] = line
    elif mode == "JAW":
        for x in range(2, 24): px[x, 15] = line
    elif mode == "UP":
        for x in range(2, 24): px[x, 4] = line
    im.paste(body, (3, 1), body)
    return outline(im)

def outline(im):
    a = np.array(im)
    from scipy import ndimage
    al = a[..., 3] > 40
    e = ndimage.binary_dilation(al) & ~al
    a[e] = (18, 22, 28, 255)
    return Image.fromarray(a)

def load_obj(path):
    V, T, F = [], [], []
    for line in open(path, errors="ignore"):
        p = line.split()
        if not p: continue
        if p[0] == "v": V.append([float(x) for x in p[1:4]])
        elif p[0] == "vt": T.append([float(x) for x in p[1:3]])
        elif p[0] == "f":
            idx = []
            for q in p[1:]:
                s = q.split("/")
                idx.append((int(s[0]) - 1, int(s[1]) - 1 if len(s) > 1 and s[1] else -1))
            for i in range(1, len(idx) - 1): F.append((idx[0], idx[i], idx[i + 1]))
    return np.array(V), np.array(T) if T else np.zeros((1, 2)), F

def ntm_icon(d):
    V, T, F = load_obj(os.path.join(A, "models", "ntm", d["obj"]))
    texi = np.array(Image.open(os.path.join(A, "textures", "ntm", "doors", d["skin"])).convert("RGBA"))
    th, tw = texi.shape[:2]
    ext = V.max(0) - V.min(0)
    n = int(np.argmin(ext))                    # axe le plus mince = normale de la porte
    ax = [i for i in range(3) if i != n]
    if ax[0] != 1 and ax[1] == 1: ax = [ax[0], 1]
    R = 128
    lo, hi = V.min(0), V.max(0)
    span = max(hi[ax[0]] - lo[ax[0]], hi[ax[1]] - lo[ax[1]])
    img = np.zeros((R, R, 4), np.uint8); zb = np.full((R, R), -1e9)
    def P(v):
        return ((v[ax[0]] - lo[ax[0]]) / span * (R - 1) + (R - 1 - (hi[ax[0]] - lo[ax[0]]) / span * (R - 1)) / 2,
                (hi[ax[1]] - v[ax[1]]) / span * (R - 1) + (R - 1 - (hi[ax[1]] - lo[ax[1]]) / span * (R - 1)) / 2, v[n])
    for tri in F:
        ps = [P(V[i]) for i, _ in tri]
        uv = [T[t] if t >= 0 else (0, 0) for _, t in tri]
        x0, x1 = int(max(0, min(p[0] for p in ps))), int(min(R - 2, max(p[0] for p in ps)))
        y0, y1 = int(max(0, min(p[1] for p in ps))), int(min(R - 2, max(p[1] for p in ps)))
        (ax_, ay_, az), (bx, by, bz), (cx, cy, cz) = ps
        den = (by - cy) * (ax_ - cx) + (cx - bx) * (ay_ - cy)
        if abs(den) < 1e-9: continue
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                l1 = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / den
                l2 = ((cy - ay_) * (x - cx) + (ax_ - cx) * (y - cy)) / den
                l3 = 1 - l1 - l2
                if l1 < -0.01 or l2 < -0.01 or l3 < -0.01: continue
                z = l1 * az + l2 * bz + l3 * cz
                if z <= zb[y, x]: continue
                u = l1 * uv[0][0] + l2 * uv[1][0] + l3 * uv[2][0]; v = l1 * uv[0][1] + l2 * uv[1][1] + l3 * uv[2][1]
                c = texi[int(min(th - 1, max(0, (1 - v % 1) * th))), int(min(tw - 1, max(0, (u % 1) * tw)))]
                if c[3] < 20: continue
                zb[y, x] = z; img[y, x] = c
    # deux faces possibles : on garde la plus remplie (z max ou min)
    im = Image.fromarray(img).resize((30, 30), Image.LANCZOS)
    out = Image.new("RGBA", (32, 32), (0, 0, 0, 0)); out.paste(im, (1, 1), im)
    return outline(out)

if __name__ == "__main__":
    os.makedirs(os.path.join(A, "textures", "item", "door_icon"), exist_ok=True)
    os.makedirs(os.path.join(A, "models", "item", "door_icon"), exist_ok=True)
    keys = []
    for st in styles():
        k = st["key"]; keys.append(k)
        our_icon(st).save(os.path.join(A, "textures", "item", "door_icon", k.lower() + ".png"))
    for d in ntm():
        k = d["key"]; keys.append(k)
        try: ntm_icon(d).save(os.path.join(A, "textures", "item", "door_icon", "ntm_" + d["id"] + ".png"))
        except Exception as e: print("NTM", d["id"], e)
    def fname(k): return ("ntm_" + k[4:]) if k.startswith("ntm:") else k.lower()
    for k in keys:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"rebirth:item/door_icon/{fname(k)}"}},
                  open(os.path.join(A, "models", "item", "door_icon", fname(k) + ".json"), "w"), indent=2)
    json.dump(keys, open(os.path.join(A, "door_icon_keys.json"), "w"), indent=1)
    for f in os.listdir(os.path.join(A, "models", "item")):
        if not re.match(r"pressure_door_\d+x\d+\.json$", f) and f != "pressure_hatch.json": continue
        p = os.path.join(A, "models", "item", f)
        j = json.load(open(p))
        j["overrides"] = [{"predicate": {"rebirth:style": (i + 1) / 1000}, "model": f"rebirth:item/door_icon/{fname(k)}"} for i, k in enumerate(keys)]
        json.dump(j, open(p, "w"), indent=2)
    print(len(keys), "icônes")
