"""Maquette de bureau du Meridian, tirée du schematic du vaisseau (Sponge v2).
python3 meridian_model.py <meridian.schem> <S blocs par voxel> <taille voxel px>
Sortie : models/block/meridian_model.json + textures/block/meridian_model.png"""
import sys, os, json, gzip
import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "rebirth")
CACHE = "/tmp/meridian_vox.npz"

def load(path):
    if os.path.exists(CACHE):
        z = np.load(CACHE, allow_pickle=True); return z["a"], z["pal"].item()
    import nbtlib
    r = nbtlib.load(path)
    W, H, L = int(r["Width"]), int(r["Height"]), int(r["Length"])
    pal = {int(v): str(k) for k, v in r["Palette"].items()}
    raw = np.array(r["BlockData"], dtype=np.int8).astype(np.uint8)
    assert len(pal) < 128  # chaque varint tient sur un octet
    a = raw.reshape(H, L, W)
    np.savez(CACHE, a=a, pal=np.array(pal, dtype=object))
    return a, pal

# Couleurs moyennes des blocs du schematic (teintes du modèle réduit).
COL = {
 "polished_andesite": "#8a8d8c", "deepslate_tiles": "#3a3a3d", "polished_tuff": "#646b66", "light_gray_concrete": "#83837b",
 "smooth_stone": "#a3a3a3", "polished_diorite": "#c4c4c6", "industrial_iron_block": "#5f6266", "white_concrete": "#d4dadb",
 "gray_concrete": "#3b3e43", "calcite": "#e0e1dc", "polished_deepslate": "#4a4a4c", "light_gray_concrete_powder": "#9d9d97",
 "smooth_quartz": "#ebe6df", "andesite": "#8a8a8a", "smooth_basalt": "#4a4a50", "white_concrete_powder": "#e2e4e4",
 "gray_concrete_powder": "#505558", "deepslate_bricks": "#474747", "quartz_block": "#ebe5de", "hazard_blockz_0": "#d9a524",
 "light_blue_stained_glass": "#78b4e6", "orange_terracotta": "#b05a28", "framed_glass": "#9cc8dc", "black_concrete": "#121418",
 "sea_lantern": "#cfe8e0", "red_concrete": "#962424", "lime_terracotta": "#6c7c38", "light_blue_concrete": "#2a8fd0",
 "orange_concrete": "#e46a08", "red_terracotta": "#94402f", "cyan_terracotta": "#5a6060", "green_concrete": "#4c5e26",
 "shroomlight": "#f4a050", "verdant_froglight": "#e6f6e4",
}
TOL = 60
SMOOTH = 1
GLOW = {"sea_lantern", "shroomlight", "verdant_froglight", "light_blue_stained_glass", "framed_glass"}

def short(name):
    n = name.split(":")[-1].split("[")[0]
    return n

def hexrgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))

def downsample(a, pal, S):
    H, L, W = a.shape
    solid = a != 0
    surf = np.zeros_like(solid)
    for ax in range(3):
        for d in (1, -1): surf |= np.roll(~solid, d, axis=ax)
    surf &= solid
    Hc, Lc, Wc = -(-H // S), -(-L // S), -(-W // S)
    pad = np.zeros((Hc * S, Lc * S, Wc * S), np.uint8); pad[:H, :L, :W] = a
    sp = np.zeros(pad.shape, bool); sp[:H, :L, :W] = surf
    cnt = (pad != 0).reshape(Hc, S, Lc, S, Wc, S).sum(axis=(1, 3, 5))
    v = np.where(sp, pad, 0).reshape(Hc, S, Lc, S, Wc, S)
    best = np.zeros((Hc, Lc, Wc), np.int32); mat = np.zeros((Hc, Lc, Wc), np.int16)
    glow = np.zeros((Hc, Lc, Wc), np.int32)
    for m in range(1, max(pal) + 1):
        c = (v == m).sum(axis=(1, 3, 5), dtype=np.int32)
        if short(pal[m]) in GLOW: glow += c
        upd = c > best; mat[upd] = m; best[upd] = c[upd]
    return cnt, mat, glow

def main():
    path, S, vs = sys.argv[1], int(sys.argv[2]), float(sys.argv[3])
    thr = float(sys.argv[4]) if len(sys.argv) > 4 else 0.006
    a, pal = load(path)
    cnt, mat, glow = downsample(a, pal, S)
    occ = cnt > thr * S ** 3
    # axes (y, z, x) -> on garde l'ordre du schematic : x = longueur (proue en +x), z = largeur
    Hc, Lc, Wc = occ.shape
    # nuancier : regroupe les teintes proches
    names = {m: short(pal[m]) for m in pal if m}
    tone = {}
    swatches = []
    def sw(rgb):
        for i, s in enumerate(swatches):
            if sum(abs(p - q) for p, q in zip(s, rgb)) < TOL: return i
        swatches.append(rgb); return len(swatches) - 1
    cell_sw = np.full(occ.shape, -1, np.int16)
    for (y, z, x) in zip(*np.nonzero(occ)):
        m = int(mat[y, z, x])
        n = names.get(m, "polished_andesite")
        rgb = hexrgb(COL.get(n, "#8a8d8c"))
        if glow[y, z, x] > 0.25 * max(1, (cnt[y, z, x])) ** 0.5 * 4 and n not in GLOW and glow[y, z, x] >= S:
            rgb = hexrgb("#bfe6f2"); n = "sea_lantern"
        cell_sw[y, z, x] = sw(rgb) + (1000 if n in GLOW else 0)
    # extérieur : remplissage depuis les bords
    from collections import deque
    ext = np.zeros(occ.shape, bool)
    q = deque()
    for y in range(Hc):
        for z in range(Lc):
            for x in range(Wc):
                if (y in (0, Hc - 1) or z in (0, Lc - 1) or x in (0, Wc - 1)) and not occ[y, z, x]:
                    ext[y, z, x] = True; q.append((y, z, x))
    while q:
        y, z, x = q.popleft()
        for dy, dz, dx in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            Y, Z, X = y + dy, z + dz, x + dx
            if 0 <= Y < Hc and 0 <= Z < Lc and 0 <= X < Wc and not ext[Y, Z, X] and not occ[Y, Z, X]:
                ext[Y, Z, X] = True; q.append((Y, Z, X))
    solid = ~ext  # les vides intérieurs sont pleins
    def exposed(y, z, x):
        for dy, dz, dx in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            Y, Z, X = y + dy, z + dz, x + dx
            if not (0 <= Y < Hc and 0 <= Z < Lc and 0 <= X < Wc) or ext[Y, Z, X]: return True
        return False
    surf = np.zeros(occ.shape, bool)
    for (y, z, x) in zip(*np.nonzero(solid)):
        surf[y, z, x] = exposed(y, z, x)
    # intérieur caché : joker ; surface sans couleur (vide intérieur exposé ? non) -> voisine
    key = np.where(surf, cell_sw, -2)  # -2 = joker
    for (y, z, x) in zip(*np.nonzero(surf & (cell_sw < 0))):
        key[y, z, x] = sw(hexrgb("#8a8d8c"))
    # tuyères : la face arrière (x = 0) brille en cyan au cœur de la poupe
    x_st = int(np.nonzero(surf.any(axis=(0, 1)))[0].min())
    ys, zs = np.nonzero(surf[:, :, x_st])
    if len(ys):
        yc, zc = (ys.min() + ys.max()) / 2, (zs.min() + zs.max()) / 2
        hy, hz = (ys.max() - ys.min()) / 2, (zs.max() - zs.min()) / 2
        g = sw(hexrgb("#8fe8ff")) + 1000
        for y, z in zip(ys, zs):
            if abs(y - yc) < 0.55 * hy and abs(z - zc) < 0.6 * hz and (y - ys.min()) % 3 != 0:
                key[y, z, x_st] = g
    # lissage : chaque case de surface prend la teinte majoritaire de ses voisines de surface (moins de mouchetis)
    for _ in range(SMOOTH):
        nk = key.copy()
        for (y, z, x) in zip(*np.nonzero(surf)):
            if key[y, z, x] >= 1000: continue
            nb = key[max(0, y - 1):y + 2, max(0, z - 1):z + 2, max(0, x - 1):x + 2]
            nb = nb[(nb >= 0) & (nb < 1000)]
            if len(nb): nk[y, z, x] = np.bincount(nb).argmax()
        key = nk
    done = np.zeros(occ.shape, bool)
    boxes = []
    def ok(y0, y1, z0, z1, x0, x1, k):
        blk = key[y0:y1, z0:z1, x0:x1]; d = done[y0:y1, z0:z1, x0:x1]
        return bool(np.all(solid[y0:y1, z0:z1, x0:x1]) and np.all((blk == k) | (blk == -2)) and not np.any(d & (blk != -2)))
    for y in range(Hc):
        for z in range(Lc):
            for x in range(Wc):
                if not surf[y, z, x] or done[y, z, x]: continue
                k = key[y, z, x]
                x1 = x + 1
                while x1 < Wc and ok(y, y + 1, z, z + 1, x1, x1 + 1, k): x1 += 1
                z1 = z + 1
                while z1 < Lc and ok(y, y + 1, z1, z1 + 1, x, x1, k): z1 += 1
                y1 = y + 1
                while y1 < Hc and ok(y1, y1 + 1, z, z1, x, x1, k): y1 += 1
                # ne compte la boîte que si elle couvre des cases de surface de sa couleur
                done[y:y1, z:z1, x:x1] |= (key[y:y1, z:z1, x:x1] == k)
                boxes.append((x, y, z, x1, y1, z1, int(k)))
    print(len(boxes), "boîtes,", len(swatches), "teintes", occ.shape)
    return boxes, swatches, (Wc, Hc, Lc), ext

if __name__ == "__main__" and sys.argv[-1] != "--write":
    main()

def ship_elements(boxes, swatches, dims, ext, vs, ox, oy, oz):
    Wc, Hc, Lc = dims
    n = len(swatches)
    per = 8  # 8×8 cases de 2 px dans une texture 16×16
    def uv_of(k):
        i = k % 1000
        cx, cy = (i % per) * 2, (i // per) * 2
        return [cx + 0.5, cy + 0.5, cx + 1.5, cy + 1.5]
    def anyext(sl):
        return bool(ext[sl].any())
    els = []
    for (x0, y0, z0, x1, y1, z1, k) in boxes:
        faces = {}
        uv = uv_of(k)
        chk = {
            "west":  (x0 == 0) or anyext((slice(y0, y1), slice(z0, z1), slice(x0 - 1, x0))),
            "east":  (x1 == Wc) or anyext((slice(y0, y1), slice(z0, z1), slice(x1, x1 + 1))),
            "down":  (y0 == 0) or anyext((slice(y0 - 1, y0), slice(z0, z1), slice(x0, x1))),
            "up":    (y1 == Hc) or anyext((slice(y1, y1 + 1), slice(z0, z1), slice(x0, x1))),
            "north": (z0 == 0) or anyext((slice(y0, y1), slice(z0 - 1, z0), slice(x0, x1))),
            "south": (z1 == Lc) or anyext((slice(y0, y1), slice(z1, z1 + 1), slice(x0, x1))),
        }
        for f, vis in chk.items():
            if vis: faces[f] = {"uv": uv, "texture": "#ship"}
        if not faces: continue
        e = {"from": [round(ox + x0 * vs, 4), round(oy + y0 * vs, 4), round(oz + z0 * vs, 4)],
             "to": [round(ox + x1 * vs, 4), round(oy + y1 * vs, 4), round(oz + z1 * vs, 4)], "faces": faces}
        if k >= 1000: e["neoforge_data"] = {"block_light": 15, "sky_light": 15}; e["shade"] = False; e["light"] = 1
        els.append(e)
    tex = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = tex.load()
    for i, c in enumerate(swatches):
        cx, cy = (i % per) * 2, (i // per) * 2
        for dx in range(2):
            for dy in range(2): px[cx + dx, cy + dy] = c + (255,)
    return els, tex

SKILL = "/root/.claude/skills/synced/7a325ac5-f4a7-4fc9-b400-990d6dbaa051_5f1e9307-5b06-4983-be06-3f7cf67d4dab/modelisation-3d-minecraft/scripts"

def stand(hull_y, x_stern, x_bow):
    sys.path.insert(0, SKILL)
    from mcmodel import Model, Mat, RAMPS
    m = Model("meridian_stand", fmt="java_block", seed=7, ao=0.5)
    DARK = Mat(RAMPS["gunmetal"], "metal", seams=False, name="socle")
    TRIM = Mat(RAMPS["brass"], "metal", seams=False, name="laiton")
    PLATE = Mat(RAMPS["dark_metal"], "flat", name="plaque")
    g = m.group("socle")
    g.cube("pied", (-8, 0, 3), (24, 1, 13), DARK)
    g.cube("plateau", (-7, 1, 4), (23, 2, 12), DARK).decal("up", "panel", rect=(1, 1, -1, -1), inset=True, screws=False)
    g.cube("liseré", (-7.5, 0.99, 3.5), (23.5, 1.25, 12.5), TRIM, faces=("north", "south", "east", "west"))
    pl = g.cube("cartouche", (2, 0.25, 2.4), (14, 1.75, 3), PLATE.variant(ppu=4), faces=("north", "up", "east", "west"))
    pl.decal("north", "text", text="MERIDIAN", color=RAMPS["brass"][4])
    for i, x in enumerate((x_stern, x_bow)):
        g.cube(f"pylone_{i}", (x - 1, 2, 7), (x + 1, hull_y, 9), TRIM)
        g.cube(f"berceau_{i}", (x - 1.5, hull_y - 0.75, 6), (x + 1.5, hull_y, 10), DARK)
        g.cube(f"pied_pylone_{i}", (x - 2, 2, 6), (x + 2, 2.75, 10), DARK)
    m.display = {}
    j = m.to_java_json("rebirth:block/meridian_model_stand")
    m.bake()
    tex = Image.fromarray(m.atlas)
    return j, tex

def build(path, S, vs, thr=0.006):
    sys.argv = ["", path, str(S), str(vs), str(thr)]
    boxes, swatches, dims, ext = main()
    Wc, Hc, Lc = dims
    ox, oy, oz = 8 - Wc * vs / 2, 3.0, 8 - Lc * vs / 2
    els, tex = ship_elements(boxes, swatches, dims, ext, vs, ox, oy, oz)
    # hauteur de la coque au-dessus des pylônes : premier voxel plein sous la poupe et la proue
    def hull_bottom(xv):
        col = ~ext[:, :, xv]
        ys = np.nonzero(col.any(axis=1))[0]
        return oy + ys.min() * vs if len(ys) else oy
    xs, xb = int(Wc * 0.13), int(Wc * 0.84)
    sj, stex = stand(max(hull_bottom(xs), hull_bottom(xb)), ox + (xs + 0.5) * vs, ox + (xb + 0.5) * vs)
    for e in sj["elements"]:
        for f in e["faces"].values(): f["texture"] = "#stand"
        e.pop("name", None)
    for e in els: e.pop("light", None)
    model = {"credit": "Rebirth — maquette du Meridian (tools/models/meridian_model.py)",
             "textures": {"ship": "rebirth:block/meridian_model", "stand": "rebirth:block/meridian_model_stand",
                          "particle": "rebirth:block/meridian_model_stand"},
             "elements": sj["elements"] + els,
             "display": {
                 "gui": {"rotation": [25, -30, 0], "translation": [0, 1.5, 0], "scale": [0.42, 0.42, 0.42]},
                 "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                 "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
                 "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.25, 0.25, 0.25]},
                 "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                 "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]}}}
    return model, tex, stex

if __name__ == "__main__" and len(sys.argv) > 1 and sys.argv[-1] == "--write":
    model, tex, stex = build(sys.argv[1], 12, 0.375)
    with open(os.path.join(ASSETS, "models", "block", "meridian_model.json"), "w") as fh:
        json.dump(model, fh, separators=(",", ":"))
    tex.save(os.path.join(ASSETS, "textures", "block", "meridian_model.png"))
    stex.save(os.path.join(ASSETS, "textures", "block", "meridian_model_stand.png"))
