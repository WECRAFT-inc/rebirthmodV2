# -*- coding: utf-8 -*-
"""Parois, sols et plafonds de la déco : grandes plaques de 3 × 3 blocs, peintes comme celles des salles (tools/salles/parois.py)."""
import os, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, "..", "salles"))
import parois as P
from parois import Plaque, coque, N, PX
PX.add("clair", "#cfd2d6", sh=(.84, .70, .56, .44), hi=(.24, .48, .72, .94), cool=.2)
PX.add("nuit", "#2f3a52", sh=(.80, .64, .50, .38), hi=(.16, .32, .50, .70), cool=.3)
PX.add("sauge", "#7fa39a", sh=(.84, .70, .56, .44), hi=(.2, .4, .62, .85), cool=.2)
PX.add("sable_t", "#a89a83", sh=(.84, .70, .56, .44), hi=(.18, .36, .56, .76), cool=.1)
PX.add("menthe", "#8ccfc4", sh=(.84, .70, .56, .44), hi=(.25, .48, .7, .92), cool=.2)
Y, X = np.mgrid[0:N, 0:N]
def filet(p, x0=14, x1=38, y=10, c="amber"): p.rect(x0, y, x1, y + 2, 0, c); p.rect(x0, y, x1, y + 1, 1.6, c)
def hachures(p, x0, y0, x1, y1, pas=16):
    """Bande jaune et noire ; le pas divise 96 : elle continue d'une plaque à l'autre."""
    z = np.zeros((N, N), bool); z[y0:y1, x0:x1] = True; m = ((X + Y) % pas) < pas // 2; p.r[z & m] = "amber"; p.v[z & m] = .4; p.r[z & ~m] = "char"; p.v[z & ~m] = -1.2; p.rect(x0, y0, x1, y0 + 1, None, None, 1.2); p.rect(x0, y1 - 1, x1, y1, None, None, -1.6)
def sombre(p): p.reflets(0, 0, N, N, .5); p.joint(1.2)

# ---------------------------------------------------------------- murs
def lisse():
    p = Plaque("coque", 101); p.reflets(0, 0, N, N, .55); p.joint(); p.cadre(5, 5, N - 5, N - 5, -1.3, 1.2); [p.vis(x, y) for x in (8, N - 10) for y in (8, N - 11)]; p.usure(); return p
def double():
    p = Plaque("coque", 103); coque(p)
    for x0 in (8, 51): p.cadre(x0, 29, x0 + 37, N - 25, -1.6, 1.4); p.rect(x0 + 1, 30, x0 + 36, N - 26, -.5); p.reflets(x0 + 1, 30, x0 + 36, N - 26, .5); p.cadre(x0 + 5, 34, x0 + 32, N - 30, 1.5, -1.7); p.rect(x0 + 8, 60, x0 + 14, 62, 0, "steel")
    filet(p); p.usure(20); return p
def technique():
    p = Plaque("steel", 107); p.reflets(0, 0, N, N, .5); p.joint(); rr = p.rr
    p.rect(8, 10, N - 8, 34, -2.6, "char"); p.cadre(7, 9, N - 7, 35, -1.6, 1.5)
    for i in range(10): x = 13 + i * 7; p.rect(x, 15, x + 4, 19, 1.2, rr.choice(("green", "green", "cyan", "amber"))); p.rect(x, 23, x + 4, 30, .4, "iron"); p.rect(x, 23, x + 4, 24, 2, "iron")
    for j in range(2):
        for i in range(3): x, y = 9 + i * 27, 41 + j * 24; p.rect(x, y, x + 24, y + 20, -.3, "iron"); p.cadre(x, y, x + 24, y + 20, 1.6, -1.9); [p.vis(a, b) for a in (x + 2, x + 20) for b in (y + 2, y + 15)]; p.fente(x + 6, y + 6, x + 18, y + 15) if (i + j) % 2 else p.rect(x + 7, y + 8, x + 17, y + 12, 0, "char")
    p.usure(18); return p
def conduites():
    p = Plaque("coque", 109); p.reflets(0, 0, N, N, .5); p.joint(); p.rect(0, 20, N, 78, -2.8, "char"); p.rect(0, 19, N, 20, -1.8); p.rect(0, 78, N, 79, 1.6)
    for y, h, c in ((24, 13, "steel"), (40, 9, "cyan"), (52, 9, "amber"), (64, 10, "iron")):
        for i in range(h): t = (i + .5) / h; p.rect(0, y + i, N, y + i + 1, 2.4 - 5.4 * abs(t - .28) if t > .28 else .4 + 7 * t, c)
    for x in (14, 62):
        p.rect(x, 21, x + 7, 77, 0, "iron"); p.rect(x, 21, x + 1, 77, 1.9); p.rect(x + 6, 21, x + 7, 77, -2); [p.vis(x + 3, y) for y in (22, 38, 50, 62, 74)]
    filet(p, 70, 88); p.usure(14); return p
def capitonnee():
    p = Plaque("nuit", 113); p.rect(0, 0, N, N, 0)
    for j in range(4):
        for i in range(4):
            x0, y0 = i * 24, j * 24; d = np.minimum(np.minimum(X - x0, x0 + 23 - X), np.minimum(Y - y0, y0 + 23 - Y)).astype(float); z = np.s_[y0:y0 + 24, x0:x0 + 24]; p.v[z] = np.clip(d[z] * .55 - 2.2, -2.4, .8); p.v[y0 + 2:y0 + 4, x0 + 4:x0 + 20] += .9; p.v[y0 + 19:y0 + 22, x0 + 3:x0 + 21] -= .7
            p.v[y0 + 11:y0 + 13, x0 + 11:x0 + 13] = -2.6; p.v[y0 + 11, x0 + 11] = 1.6
    p.usure(40, .4); return p
def paroi_sombre():
    p = Plaque("char", 127); sombre(p); p.rect(0, 22, N, 23, -1.9); p.rect(0, 23, N, 24, 1.3); p.rect(0, N - 18, N, N - 17, -1.9); p.rect(0, N - 17, N, N - 16, 1.2); p.cadre(9, 29, N - 9, N - 25, -1.5, 1.1); p.cadre(10, 30, N - 10, N - 26, .9, -1.1); [p.vis(x, y) for x in (5, N - 7) for y in (5, N - 9)]; filet(p); p.rect(41, 10, 44, 12, 0, "amber"); p.usure(); return p
def nervuree():
    p = Plaque("char", 131); p.reflets(0, 0, N, N, .3)
    for i in range(12): x = i * 8; p.rect(x, 0, x + 2, N, -2.4); p.rect(x + 2, 0, x + 3, N, 1.7); p.rect(x + 7, 0, x + 8, N, -1)
    p.rect(0, 0, N, 3, .3, "iron"); p.rect(0, 0, N, 1, 1.8); p.rect(0, N - 4, N, N, .1, "iron"); p.rect(0, N - 4, N, N - 3, 1.5); p.rect(0, N - 1, N, N, -2.4); p.rect(0, 46, N, 50, 0, "iron"); p.rect(0, 46, N, 47, 1.8); p.rect(0, 49, N, 50, -2.2); [p.vis(x, 47) for x in range(11, N, 24)]; return p
def medicale():
    p = Plaque("clair", 137); p.reflets(0, 0, N, N, .3); p.joint(1.2); p.rect(0, 58, N, 66, 0, "menthe"); p.rect(0, 58, N, 59, 1.6); p.rect(0, 66, N, 67, -1.4); p.rect(0, 68, N, 69, .3, "menthe")
    for x in (32, 64): p.rect(x, 0, x + 1, N, -1.3); p.rect(x + 1, 0, x + 2, N, 1.1)
    p.rect(0, 30, N, 31, -1.2); p.rect(0, 31, N, 32, 1.0); p.rect(76, 9, 80, 21, 0, "menthe"); p.rect(72, 13, 84, 17, 0, "menthe"); p.usure(12, .35); return p
def soute():
    p = Plaque("steel", 139); p.reflets(0, 0, N, N, .5)
    for i in range(6): y = 2 + i * 10; p.rect(0, y, N, y + 5, .5); p.rect(0, y, N, y + 1, 2); p.rect(0, y + 5, N, y + 6, -2.4); p.rect(0, y + 6, N, y + 10, -.9)
    p.rect(0, 0, N, 1, -2.4); p.rect(0, 62, N, 64, -2, "char"); hachures(p, 0, 64, N, 80); p.rect(0, 80, N, N, 0, "char"); p.reflets(0, 80, N, N, .5); p.rect(0, 81, N, 82, 1.3); p.rect(0, N - 1, N, N, -2.2); [p.vis(x, 87) for x in range(8, N, 16)]; p.usure(36, .9); return p
def acoustique():
    p = Plaque("clair", 149); p.reflets(0, 0, N, N, .3); p.joint(1.2); p.cadre(5, 5, N - 5, N - 5, -1.3, 1.1)
    for j in range(10, N - 10, 5):
        for i in range(10 + (j // 5 % 2) * 2, N - 10, 5): p.v[j:j + 2, i:i + 2] = -2.6; p.v[j + 2, i:i + 2] = 1.1
    p.rect(8, 44, N - 8, 52, 0, "sauge"); p.rect(8, 44, N - 8, 45, 1.4); p.rect(8, 51, N - 8, 52, -1.4); return p
def alveolee(ramp="char", seed=151, s=12, v0=-.5):
    """Nid d'abeilles : les cellules se raccordent d'une plaque à l'autre."""
    p = Plaque(ramp, seed); p.reflets(0, 0, N, N, .3); q = np.full((N, N), 99.); C = np.zeros((N, N), int); h_ = N / 8; w = N / 8
    for j in range(-1, 10):
        for i in range(-1, 10):
            cx, cy = (i + (j % 2) * .5) * w * 1.0, j * h_; dx, dy = np.abs(X + .5 - cx), np.abs(Y + .5 - cy); d = np.maximum(dx * 1.0, dx * .5 + dy * .866 * 1.0); m = d < q; q[m] = d[m]; C[m] = (i % 8) * 31 + (j % 8) * 7
    e = w / 2; p.v += v0 + ((C * 2654435761 >> 5) % 5 - 2) * .25; p.v[q > e - 1.6] = -2.6; hi = (q > e - 3) & (q <= e - 1.6); p.v[hi & (np.roll(q > e - 1.6, 2, 0))] = 1.7; return p
def montant_clair():
    p = Plaque("coque", 157); p.reflets(0, 0, N, N, .5)
    for i in range(3):
        x = i * 32; p.rect(x, 0, x + 1, N, -2.2); p.rect(x + 1, 0, x + 2, N, 1.6); p.rect(x + 31, 0, x + 32, N, -1.6); p.rect(x + 11, 0, x + 21, N, -2.2, "char"); p.rect(x + 12, 0, x + 13, N, .8, "char"); p.rect(x + 15, 0, x + 17, N, 0, "iron")
        for y in (0, 48): p.rect(x + 2, y, x + 31, y + 1, -2); p.rect(x + 2, y + 1, x + 31, y + 2, 1.6); [p.vis(a, b) for a in (x + 5, x + 25) for b in (y + 6, y + 40)]; p.rect(x + 13, y + 14, x + 19, y + 34, 0, "amber"); p.cadre(x + 13, y + 14, x + 19, y + 34, 2, -2)
    return p
# ---------------------------------------------------------------- sols
def sol_clair():
    p = Plaque("clair", 163); p.reflets(0, 0, N, N, .3); p.joint(1.0); p.v -= .6
    for x in (48,): p.rect(x, 0, x + 1, N, -1.6); p.rect(x + 1, 0, x + 2, N, .8)
    p.rect(0, 48, N, 49, -1.6); p.rect(0, 49, N, 50, .8); [p.vis(x, y) for x in (4, 42, 52, 90) for y in (4, 42, 52, 90)]; p.usure(40, .5); return p
def sol_guide():
    p = P.plancher(); p.rect(0, 40, N, 56, -1.8, "char"); p.rect(0, 39, N, 40, -2.4); p.rect(0, 56, N, 57, 1.5); p.rect(0, 45, N, 51, 1.2, "cyan"); p.rect(0, 45, N, 46, 2.6, "cyan")
    for x in range(4, N, 24): [p.rect(x + k, 46 + abs(k - 2), x + k + 3, 50 - abs(k - 2) + 1, 3.6, "clair") for k in range(0, 5)]
    return p
def sol_caoutchouc():
    p = Plaque("rubber", 173); p.joint(.8); c = (X % 8 - 3.5) ** 2 + (Y % 8 - 3.5) ** 2; p.v[c < 9] += 1.6; p.v[(c < 9) & (Y % 8 < 3)] += 1.4; p.v[(c >= 9) & (c < 15) & (Y % 8 > 4)] -= 1.4; p.usure(40, .4); return p
def moquette():
    p = Plaque("nuit", 179); r = np.random.default_rng(7); p.v += r.integers(0, 3, (N, N)) * .7 - .7; p.v[(X + Y) % 4 == 0] -= .6
    p.rect(0, 0, N, 1, -1.8); p.rect(0, 0, 1, N, -1.8)
    for a, b, c in ((6, 8, "amber"), (10, 11, "sable_t")): [p.rect(*q, 0, c) for q in ((a, a, N - a, b), (a, N - b, N - a, N - a), (a, a, b, N - a), (N - b, a, N - a, N - a))]
    return p
def sol_hexa(): p = alveolee("iron", 181, v0=-.2); return p
def sol_soute():
    p = P.plancher(); hachures(p, 0, 0, N, 10); hachures(p, 0, N - 10, N, N); p.rect(0, 10, N, 11, -2.4); p.rect(0, N - 11, N, N - 10, -2.4); return p
def sol_medical():
    p = Plaque("clair", 191); p.reflets(0, 0, N, N, .2); p.v -= .3
    for i in range(6):
        p.rect(i * 16, 0, i * 16 + 1, N, -1.5); p.rect(i * 16 + 1, 0, i * 16 + 2, N, .8); p.rect(0, i * 16, N, i * 16 + 1, -1.5); p.rect(0, i * 16 + 1, N, i * 16 + 2, .8)
    for i in range(6):
        for j in range(6):
            if (i + j) % 3 == 0: p.r[j * 16 + 2:j * 16 + 16, i * 16 + 2:i * 16 + 16] = "menthe"
    return p
def caillebotis():
    p = Plaque("char", 193); p.rect(0, 0, N, N, -3.4)
    for y in range(0, N, 6): p.rect(0, y, N, y + 2, .4, "iron"); p.rect(0, y, N, y + 1, 1.9, "iron")
    for x in range(0, N, 16): p.rect(x, 0, x + 2, N, .2, "steel"); p.rect(x, 0, x + 1, N, 1.6, "steel")
    p.rect(0, 0, N, 3, 0, "iron"); p.rect(0, 0, 3, N, 0, "iron"); p.rect(0, 0, N, 1, -2); p.rect(0, 0, 1, N, -2); p.rect(0, 1, N, 2, 1.8, "iron"); return p
# ---------------------------------------------------------------- plafonds
def plafond_clair():
    p = Plaque("coque", 197); p.reflets(0, 0, N, N, .4); p.joint(1.2)
    for a in (0, 1):
        for b in (0, 1): x0, y0 = 6 + a * 43, 6 + b * 43; p.cadre(x0, y0, x0 + 41, y0 + 41, -1.5, 1.2); p.cadre(x0 + 4, y0 + 4, x0 + 37, y0 + 37, 1.3, -1.5); p.rect(x0 + 17, y0 + 17, x0 + 24, y0 + 24, -.5, "steel"); p.cadre(x0 + 17, y0 + 17, x0 + 24, y0 + 24, 1.6, -1.8)
    p.usure(20, .4); return p
def plafond_conduites():
    p = conduites(); p.r[:20][p.r[:20] == "coque"] = "char"; p.r[78:][p.r[78:] == "coque"] = "char"; return p
def plafond_acoustique():
    p = Plaque("char", 199); p.reflets(0, 0, N, N, .3); p.joint(1.1)
    for i in range(8): y = 6 + i * 11; p.rect(5, y, N - 5, y + 7, .2, "iron"); p.rect(5, y, N - 5, y + 1, 1.8); p.rect(5, y + 6, N - 5, y + 7, -2); p.rect(5, y + 7, N - 5, y + 11, -2.6)
    return p
def lumineux(lueur=False):
    """Caisson lumineux : le diffuseur suit l'ambiance du bord."""
    p = Plaque("iron", 211); p.reflets(0, 0, N, N, .4); p.joint(1.4); p.cadre(6, 6, N - 6, N - 6, -2, 1.6); p.rect(8, 8, N - 8, N - 8, 0, "char"); [p.vis(x, y) for x in (2, N - 5) for y in (2, N - 6)]
    if not lueur: return p
    o = np.zeros((N, N, 4), np.uint8); d = np.minimum(np.minimum(X - 8, N - 9 - X), np.minimum(Y - 8, N - 9 - Y)); z = d >= 0; v = np.interp(d, (0, 3, 9, 40), (150, 205, 245, 255)); v[(X % 40 == 8) | (Y % 40 == 8)] *= .72
    for k in range(3): o[..., k][z] = v[z]
    o[..., 3][z] = 255; return o

MURS = [("paroi_bord_lisse", "Paroi de bord lisse", lisse), ("paroi_bord_double", "Paroi de bord à deux panneaux", double), ("paroi_bord_technique", "Paroi technique", technique), ("paroi_bord_conduites", "Paroi à conduites", conduites), ("paroi_bord_capitonnee", "Paroi capitonnée", capitonnee),
        ("paroi_bord_sombre", "Paroi de bord sombre", paroi_sombre), ("paroi_bord_nervuree", "Paroi nervurée", nervuree), ("paroi_bord_medicale", "Paroi d'infirmerie", medicale), ("paroi_bord_soute", "Paroi de soute", soute), ("paroi_bord_acoustique", "Paroi acoustique", acoustique), ("paroi_bord_alveolee", "Paroi alvéolée", alveolee), ("montant_bord_clair", "Montant de bord clair", montant_clair)]
SOLS = [("plancher_bord_clair", "Plancher clair", sol_clair), ("plancher_bord_caoutchouc", "Sol caoutchouc", sol_caoutchouc), ("moquette_bord", "Moquette de quartier", moquette), ("plancher_bord_hexagonal", "Sol hexagonal", sol_hexa), ("plancher_bord_soute", "Plancher de soute", sol_soute), ("plancher_bord_medical", "Carrelage d'infirmerie", sol_medical), ("plancher_bord_caillebotis", "Plancher à caillebotis", caillebotis)]
PLAFONDS = [("plafond_bord_clair", "Plafond clair", plafond_clair), ("plafond_bord_conduites", "Plafond à conduites", plafond_conduites), ("plafond_bord_acoustique", "Plafond acoustique", plafond_acoustique)]
def verriere():
    """Grande vitre de 3 × 3 : cadre d'acier aux bords de la plaque, verre presque clair, deux reflets."""
    p = Plaque("iron", 223); p.reflets(0, 0, N, N, .4); p.joint(1.6); p.cadre(5, 5, N - 5, N - 5, -2, 1.6); [p.vis(x, y) for x in (2, N - 4) for y in (2, N - 5)]; a = p.image(); d = np.minimum(np.minimum(X, N - 1 - X), np.minimum(Y, N - 1 - Y)); v = d >= 6
    a[v] = (150, 205, 224, 34); r = ((X + Y) % 96); a[v & (r > 30) & (r < 42)] = (225, 244, 250, 66); a[v & (r > 48) & (r < 52)] = (225, 244, 250, 54); a[v & (d < 8)] = (40, 52, 62, 150); return a
if __name__ == "__main__":
    L = MURS + SOLS + PLAFONDS + [("plafond_bord_lumineux", "", lumineux)]; W = Image.new("RGB", (6 * 330, 4 * 330), (20, 20, 24))
    for i, (n, fr, f) in enumerate(L):
        a = f().image()
        if n.endswith("lumineux"): l = lumineux(True); a = np.where(l[..., 3:] > 0, l, a)
        W.paste(Image.fromarray(np.tile(a, (2, 2, 1))[..., :3]).resize((322, 322), Image.NEAREST), (i % 6 * 330 + 4, i // 6 * 330 + 4))
    W.save("/tmp/kit/plaques.png"); print(len(L))
