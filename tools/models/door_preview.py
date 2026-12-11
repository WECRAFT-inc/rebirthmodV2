"""Aperçu des portes (portage Python de PressureDoorRenderer) : python3 door_preview.py out.png"""
import sys, math, os
from PIL import Image
from jrender import render
TEXD = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "rebirth", "textures", "block")
PX = 1 / 16; PN0, PN1 = 6 / 16, 10 / 16
STYLES = {  # mode, panel, frame, framepx, stripe, hazard, window, handle
 "COURSIVE": ("SPLIT", "door_panel_coursive", "door_frame_light", 2, "door_stripe_blue", False, True, False),
 "SERVICE": ("UP", "door_panel_service", "door_frame_dark", 2.5, None, True, False, True),
 "SECURITE": ("SPLIT", "door_panel_securite", "door_frame_heavy", 3, "door_stripe_red", True, False, False),
 "MEDICAL": ("SIDE", "door_panel_medical", "door_frame_white", 2, "door_stripe_teal", False, True, False),
 "HANGAR": ("JAW", "door_panel_hangar", "door_frame_heavy", 3, None, True, False, False),
}

def door(style, w, h, p):
    mode, panel, frame, fpx, stripe, hazard, window, handle = STYLES[style]
    els = []
    F = min(fpx * PX, min(w, h) * 0.2)
    fz = (4 if fpx >= 3 else 5) / 16
    def box(x0, y0, z0, x1, y1, z1, sp, su0=None, su1=None, sv0=None, sv1=None):
        if su0 is None: su0, su1, sv0, sv1 = x0, x1, y0, y1
        fu, fv = math.floor(su0 + 1e-4), math.floor(sv0 + 1e-4)
        cl = lambda v: max(0, min(1, v)) * 16
        uv = [cl(su0 - fu), cl(1 - (sv1 - fv)), cl(su1 - fu), cl(1 - (sv0 - fv))]
        side = [0, 0, cl(z1 - z0), cl(z1 - z0)]
        els.append({"from": [x0 * 16, y0 * 16, z0 * 16], "to": [x1 * 16, y1 * 16, z1 * 16],
                    "faces": {f: {"uv": uv if f in ("north", "south") else side, "texture": "#" + sp} for f in ("north", "south", "east", "west", "up", "down")}})
    def part(u0, u1, v0, v1, z0, z1, sp, tx, ty):
        a0, a1, b0, b1 = max(u0, F), min(u1, w - F), max(v0, F), min(v1, h - F)
        if a1 - a0 < 1e-3 or b1 - b0 < 1e-3: return
        x = a0
        while x < a1 - 1e-4:
            xe = min(a1, math.floor(x - tx + 1e-4) + 1 + tx)
            y = b0
            while y < b1 - 1e-4:
                ye = min(b1, math.floor(y - ty + 1e-4) + 1 + ty)
                box(x, y, z0, xe, ye, z1, sp, x - tx, xe - tx, y - ty, ye - ty)
                y = ye
            x = xe
    box(0, 0, fz, F, h, 1 - fz, frame); box(w - F, 0, fz, w, h, 1 - fz, frame)
    box(F, h - F, fz, w - F, h, 1 - fz, frame); box(F, 0, fz, w - F, F, 1 - fz, frame)
    if hazard and w >= 2: box(F, F - 0.6 * PX, fz - 0.2 * PX, w - F, F, 1 - fz + 0.2 * PX, "door_hazard")
    def leaf(x0, x1, y0, y1, dx, dy, edge):
        part(x0 + dx, x1 + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy)
        lw, lh, d, t = x1 - x0, y1 - y0, 0.35 * PX, 1.5 * PX
        if edge == 1: part(x1 - t + dx, x1 + dx, y0 + dy, y1 + dy, PN0 - d, PN1 + d, "door_seal", 0, 0)
        if edge == -1: part(x0 + dx, x0 + t + dx, y0 + dy, y1 + dy, PN0 - d, PN1 + d, "door_seal", 0, 0)
        if edge == 2: part(x0 + dx, x1 + dx, y1 - t + dy, y1 + dy, PN0 - d, PN1 + d, "door_seal", 0, 0)
        if edge == -2: part(x0 + dx, x1 + dx, y0 + dy, y0 + t + dy, PN0 - d, PN1 + d, "door_seal", 0, 0)
        if hazard and mode in ("JAW", "SPLIT"):
            bh = min(0.5, lh * 0.18)
            if mode == "JAW":
                yb = y1 - t - bh if edge == 2 else y0 + t
                part(x0 + dx, x1 + dx, yb + dy, yb + bh + dy, PN0 - .2 * PX, PN1 + .2 * PX, "door_hazard", dx, dy)
            else: part(x0 + dx, x1 + dx, y0 + dy, y0 + bh + dy, PN0 - .2 * PX, PN1 + .2 * PX, "door_hazard", dx, dy)
        if stripe:
            ys = y0 + max(0.35, lh * 0.38)
            part(x0 + dx, x1 + dx, ys + dy, ys + 2.5 * PX + dy, PN0 - .25 * PX, PN1 + .25 * PX, stripe, 0, 0)
        if window and lh >= 1.2:
            ww, wh = min(lw * 0.5, 0.75), min(lh * 0.28, 1)
            cx = x1 - lw * 0.42 if edge == 1 else (x0 + lw * 0.42 if edge == -1 and mode == "SPLIT" else (x0 + x1) / 2)
            wy, a, b, e = y0 + lh * 0.58, cx - ww / 2, cx + ww / 2, 1.2 * PX
            part(a + dx, b + dx, wy + dy, wy + wh + dy, PN0 - .08 * PX, PN1 + .08 * PX, "door_glass", 0, 0)
            part(a - e + dx, b + e + dx, wy - e + dy, wy + dy, PN0 - d, PN1 + d, frame, 0, 0)
            part(a - e + dx, b + e + dx, wy + wh + dy, wy + wh + e + dy, PN0 - d, PN1 + d, frame, 0, 0)
            part(a - e + dx, a + dx, wy + dy, wy + wh + dy, PN0 - d, PN1 + d, frame, 0, 0)
            part(b + dx, b + e + dx, wy + dy, wy + wh + dy, PN0 - d, PN1 + d, frame, 0, 0)
        if handle:
            hw, cx, hy = min(lw * 0.5, 0.6), (x0 + x1) / 2, y0 + min(0.3, lh * 0.25)
            part(cx - hw / 2 + dx, cx + hw / 2 + dx, hy + dy, hy + 2 * PX + dy, PN0 - PX, PN1 + PX, "door_handle", 0, 0)
    m = mode
    if w < 2 and m in ("SPLIT", "SIDE"): m = "UP"
    half, mid = w / 2, h / 2
    if p < 0.999:
        if m == "SPLIT":
            s = p * (half - F); leaf(F, half, F, h - F, -s, 0, 1); leaf(half, w - F, F, h - F, s, 0, -1)
        elif m == "SIDE": leaf(F, w - F, F, h - F, p * (w - 2 * F), 0, -1)
        elif m == "UP": leaf(F, w - F, F, h - F, 0, p * (h - 2 * F), -2)
        else:
            s = p * (mid - F); leaf(F, w - F, mid, h - F, 0, s, -2); leaf(F, w - F, F, mid, 0, -s, 2)
    names = {e["faces"]["north"]["texture"][1:] for e in els}
    model = {"textures": {n: "rebirth:block/" + n for n in names}, "elements": els}
    tex = {"rebirth:block/" + n: Image.open(os.path.join(TEXD, n + ".png")).convert("RGBA") for n in names}
    return model, tex

if __name__ == "__main__":
    cases = [("COURSIVE", 2, 3), ("MEDICAL", 2, 3), ("SERVICE", 1, 2), ("SECURITE", 4, 3), ("HANGAR", 6, 5)]
    S = 300
    out = Image.new("RGB", (S * len(cases), S * 2), (40, 43, 52))
    for i, (st, w, h) in enumerate(cases):
        for j, p in enumerate((0, 0.55)):
            m, t = door(st, w, h, p)
            im = render(m, t, yaw=200, pitch=8, size=S)
            out.paste(im, (i * S, j * S))
    out.save(sys.argv[1])
