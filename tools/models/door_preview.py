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
 "CABINE": ("SIDE", "door_panel_cabine", "door_frame_light", 2, None, False, "PORTHOLE", False),
 "VITREE": ("SIDE", "door_panel_labo", "door_frame_white", 2, None, False, "FULL", False),
 "LABO": ("SPLIT", "door_panel_labo", "door_frame_white", 2, "door_stripe_teal", False, "SLIT", False),
 "TECHNIQUE": ("UP", "door_panel_technique", "door_frame_dark", 2.5, None, False, None, True),
 "PASSERELLE": ("SPLIT", "door_panel_passerelle", "door_frame_heavy", 2, "door_stripe_gold", False, "BAND", False),
 "CELLULE": ("SIDE", "door_panel_securite", "door_frame_heavy", 3, "door_stripe_red", True, "BARS", False),
 "CARGO": ("UP", "door_panel_cargo", "door_frame_heavy", 3, "door_stripe_yellow", True, None, False),
 "BLINDEE": ("JAW", "door_panel_blindee", "door_frame_heavy", 3, "door_stripe_red", True, None, False),
 "SOUTE": ("SPLIT", "door_panel_soute", "door_frame_dark", 3, None, True, "BAND", False),
 "HANGAR_VITRE": ("UP", "door_panel_hangar", "door_frame_heavy", 3, None, True, "BAND", False),
}


def window(kind, mode, x0, x1, y0, y1, edge):
    lw, lh = x1 - x0, y1 - y0
    if kind in (True, "PORTHOLE"):
        if lh < 1.2: return None
        ww, wh = min(lw * 0.5, 0.75), min(lh * 0.28, 1)
        cx = x1 - lw * 0.42 if edge == 1 else (x0 + lw * 0.42 if edge == -1 and mode == "SPLIT" else (x0 + x1) / 2)
        return (cx - ww / 2, cx + ww / 2, y0 + lh * 0.58, y0 + lh * 0.58 + wh)
    if kind == "SLIT":
        if lh < 1.2: return None
        ww = max(3 * PX, min(lw * 0.2, 0.3)); cx = x1 - lw * 0.3 if edge == 1 else (x0 + lw * 0.3 if edge == -1 else (x0 + x1) / 2)
        return (cx - ww / 2, cx + ww / 2, y0 + lh * 0.45, y0 + lh * 0.88)
    if kind == "BAND":
        bh = max(4 * PX, min(0.6, lh * 0.14)); wy = y0 + lh * 0.62; m = min(0.25, lw * 0.12)
        return (x0 + m, x1 - m, wy, wy + bh)
    if kind == "FULL":
        m = min(3 * PX, lw * 0.15); return (x0 + m, x1 - m, y0 + min(lh * 0.12, 0.3), y1 - m)
    if kind == "BARS":
        if lh < 1.2: return None
        ww = min(lw * 0.6, 1.2); cx = (x0 + x1) / 2
        return (cx - ww / 2, cx + ww / 2, y0 + lh * 0.5, y0 + lh * 0.85)
    return None

def door(style, w, h, p):
    mode, panel, frame, fpx, stripe, hazard, window_kind, handle = STYLES[style]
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
        win = window(window_kind, mode, x0, x1, y0, y1, edge)
        if win is None: part(x0 + dx, x1 + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy)
        else:
            a, b, wy0, wy1 = win
            part(x0 + dx, a + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy); part(b + dx, x1 + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy)
            part(a + dx, b + dx, y0 + dy, wy0 + dy, PN0, PN1, panel, dx, dy); part(a + dx, b + dx, wy1 + dy, y1 + dy, PN0, PN1, panel, dx, dy)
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
        if stripe and window_kind != "FULL":
            ys = y0 + max(0.35, lh * 0.38)
            part(x0 + dx, x1 + dx, ys + dy, ys + 2.5 * PX + dy, PN0 - .25 * PX, PN1 + .25 * PX, stripe, 0, 0)
        if win is not None:
            a, b, wy, wy1 = win; e = 1.2 * PX; zm = (PN0 + PN1) / 2
            part(a + dx, b + dx, wy + dy, wy1 + dy, zm - .4 * PX, zm + .4 * PX, "door_glass", 0, 0)
            part(a - e + dx, b + e + dx, wy - e + dy, wy + dy, PN0 - d, PN1 + d, frame, 0, 0)
            part(a - e + dx, b + e + dx, wy1 + dy, wy1 + e + dy, PN0 - d, PN1 + d, frame, 0, 0)
            part(a - e + dx, a + dx, wy + dy, wy1 + dy, PN0 - d, PN1 + d, frame, 0, 0)
            part(b + dx, b + e + dx, wy + dy, wy1 + dy, PN0 - d, PN1 + d, frame, 0, 0)
            if window_kind == "FULL" and wy1 - wy > 1.2:
                my = wy + (wy1 - wy) * 0.42; part(a + dx, b + dx, my + dy, my + 1.5 * PX + dy, PN0 - d, PN1 + d, frame, 0, 0)
            if window_kind == "BARS":
                x = a + 0.18
                while x < b - 0.05:
                    part(x + dx, x + 1.6 * PX + dx, wy + dy, wy1 + dy, PN0 - .6 * PX, PN1 + .6 * PX, frame, 0, 0); x += 0.25
        if handle:
            hw, cx, hy = min(lw * 0.5, 0.6), (x0 + x1) / 2, y0 + min(0.3, lh * 0.25)
            part(cx - hw / 2 + dx, cx + hw / 2 + dx, hy + dy, hy + 2 * PX + dy, PN0 - PX, PN1 + PX, "door_handle", 0, 0)
    m = mode
    if w < 2 and m == "SPLIT" and not window_kind: m = "UP"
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
    cases = [(a, 1, 2) for a in ("SERVICE", "CABINE", "VITREE", "LABO", "TECHNIQUE", "PASSERELLE", "CELLULE", "BLINDEE")] + \
            [(a, 4, 3) for a in ("PASSERELLE", "CARGO", "SOUTE", "HANGAR_VITRE")]
    if len(sys.argv) > 2: cases = [(a, int(sys.argv[3]), int(sys.argv[4])) for a in sys.argv[2].split(",")]
    S = 300
    out = Image.new("RGB", (S * len(cases), S * 2), (40, 43, 52))
    for i, (st, w, h) in enumerate(cases):
        for j, p in enumerate((0, 0.55)):
            m, t = door(st, w, h, p)
            im = render(m, t, yaw=200, pitch=8, size=S, bg=(40, 43, 52)) if "bg" in render.__code__.co_varnames else render(m, t, yaw=200, pitch=8, size=S)
            out.paste(im, (i * S, j * S))
    out.save(sys.argv[1])
