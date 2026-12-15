"""Icônes d'inventaire représentatives : rendu 3/4 des machines géantes, des portes pressurisées (à leurs vraies
proportions et dans leur style par défaut) et des portes de sas, réduit en sprite 32×32 à contour net.
python3 icons.py [--sheet]"""
import json, os, sys
import numpy as np
from PIL import Image
from jrender import render
import giant_preview as GP
import door_preview as DP

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")
ITEMS = os.path.join(ROOT, "textures", "item")
KEY = (255, 0, 255)


def sprite(model, tex, yaw, pitch, out=32, big=320):
    """Rendu sur fond magenta → masque → réduction → alpha net + contour sombre d'un pixel."""
    im = np.asarray(render(model, tex, yaw, pitch, big, bg=KEY)).astype(np.int16)
    mask = ~((np.abs(im[..., 0] - 255) < 3) & (im[..., 1] < 3) & (np.abs(im[..., 2] - 255) < 3))
    ys, xs = np.where(mask)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    side = max(y1 - y0, x1 - x0)
    cy, cx = (y0 + y1) // 2, (x0 + x1) // 2
    rgba = np.zeros((side, side, 4), np.float32)
    sy0, sx0 = cy - side // 2, cx - side // 2
    for yy in range(side):
        ry = sy0 + yy
        if not 0 <= ry < big: continue
        row = slice(max(0, sx0), min(big, sx0 + side))
        dst = slice(row.start - sx0, row.stop - sx0)
        rgba[yy, dst, :3] = im[ry, row, :3] * mask[ry, row, None]
        rgba[yy, dst, 3] = mask[ry, row] * 255.0
    inner = out - 2
    # réduction pondérée par l'alpha (pas de halo magenta)
    a = Image.fromarray(rgba[..., 3].astype(np.uint8)).resize((inner, inner), Image.BOX)
    c = [Image.fromarray(rgba[..., i].astype(np.uint8)).resize((inner, inner), Image.BOX) for i in range(3)]
    A = np.asarray(a).astype(np.float32)
    C = np.stack([np.asarray(x).astype(np.float32) for x in c], -1)
    C = np.where(A[..., None] > 0, C * 255.0 / np.maximum(A[..., None], 1), 0)
    # léger relevé de contraste et de saturation : lisible en petit
    lum = C.mean(-1, keepdims=True)
    C = np.clip((C - lum) * 1.25 + (lum - 128) * 1.12 + 128 + 6, 0, 255)
    res = np.zeros((out, out, 4), np.uint8)
    solid = A > 110
    res[1:-1, 1:-1, :3] = C.astype(np.uint8)
    res[1:-1, 1:-1, 3] = np.where(solid, 255, 0)
    # contour : pixels transparents voisins d'un pixel plein
    full = res[..., 3] > 0
    edge = np.zeros_like(full)
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        edge |= np.roll(np.roll(full, dy, 0), dx, 1)
    edge &= ~full
    res[edge] = (18, 20, 26, 255)
    return Image.fromarray(res, "RGBA")


def giants():
    at = Image.open(os.path.join(ROOT, "textures", "giant", "atlas.png")).convert("RGBA")
    out = {}
    for f in sorted(os.listdir(os.path.join(ROOT, "giant"))):
        n = f[:-5]
        gm = json.load(open(os.path.join(ROOT, "giant", f)))
        out[n] = sprite(GP.to_j(gm), {"rebirth:giant": at}, 215, 26)
    return out


DOORS = [(1, 1), (1, 2), (2, 2), (2, 3), (3, 3), (4, 3), (4, 4), (5, 4), (5, 5), (6, 4), (6, 5), (7, 4), (7, 5), (7, 6), (8, 5), (8, 6), (9, 6), (10, 6), (11, 7), (12, 7)]


def door_style(w, h):
    if w == 1: return "SERVICE"
    if w * h <= 6: return "COURSIVE"
    if w * h <= 16: return "SECURITE"
    return "HANGAR"


def doors():
    out = {}
    for w, h in DOORS:
        m, t = DP.door(door_style(w, h), w, h, 0)
        out[f"pressure_door_{w}x{h}"] = sprite(m, t, 200, 12)
    return out


def gates():
    """Portes de sas : la porte dans son cadre de sas, posée comme en jeu (latérale, rampe, trappe)."""
    out = {}
    DP.STYLES.setdefault("SAS", ("SPLIT", "airlock_platform", "airlock_frame", 2, "door_stripe_red", True, True, False))
    DP.STYLES.setdefault("SAS_TRAPPE", ("SPLIT", "airlock_floor", "airlock_frame", 2, None, True, False, False))
    glyphs = {"airlock_gate_ramp": ["#......", "##.....", "###....", "####...", "#####..", "######.", "#######"],
              "airlock_gate_lift_up": ["...#...", "..###..", ".#####.", "#######", "..###..", "..###..", "..###.."],
              "airlock_gate_lift_down": ["..###..", "..###..", "..###..", "#######", ".#####.", "..###..", "...#..."]}
    for n, st in (("airlock_gate_lateral", "SAS"), ("airlock_gate_ramp", "SAS"), ("airlock_gate_lift_up", "SAS_TRAPPE"), ("airlock_gate_lift_down", "SAS_TRAPPE")):
        m, t = DP.door(st, 3, 3, 0.25 if "lateral" in n else 0)
        im = sprite(m, t, 200, 12)
        g = glyphs.get(n)
        if g:   # pictogramme ambre détouré en bas à droite : rampe, montée, descente
            a = np.asarray(im).copy()
            ox, oy = 32 - 9, 32 - 9
            for yy, row in enumerate(g):
                for xx, ch in enumerate(row):
                    if ch == "#":
                        for dy in (-1, 0, 1):
                            for dx in (-1, 0, 1):
                                Y, X = oy + yy + dy, ox + xx + dx
                                if 0 <= Y < 32 and 0 <= X < 32 and not (0 <= dy + yy < 7 and 0 <= dx + xx < 7 and g[yy + dy][xx + dx] == "#"):
                                    a[Y, X] = (18, 20, 26, 255)
            for yy, row in enumerate(g):
                for xx, ch in enumerate(row):
                    if ch == "#": a[oy + yy, ox + xx] = (255, 190, 60, 255)
            im = Image.fromarray(a, "RGBA")
        out[n] = im
    return out


if __name__ == "__main__":
    allicons = {**giants(), **doors(), **gates()}
    for n, im in allicons.items():
        im.save(os.path.join(ITEMS, n + ".png"))
    print(len(allicons), "icônes écrites")
    if "--sheet" in sys.argv:
        ims = list(allicons.values())
        cols = 12
        S = 96
        sh = Image.new("RGBA", (S * cols, S * ((len(ims) + cols - 1) // cols)), (40, 43, 52, 255))
        for i, im in enumerate(ims):
            sh.alpha_composite(im.resize((S, S), Image.NEAREST), ((i % cols) * S, (i // cols) * S))
        sh.save("/tmp/work/icons_sheet.png")
