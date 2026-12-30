# -*- coding: utf-8 -*-
"""Seconde série de plaques : colonies et pièces de vie. Mêmes outils que plaques.py, ajoutées à ses listes."""
from plaques import *
import plaques as Q, math
from plaques import coque
PX.add("ocre", "#b98a5a", sh=(.84, .70, .56, .44), hi=(.18, .36, .56, .76), cool=.1)
PX.add("regol", "#a4796a", sh=(.84, .70, .56, .44), hi=(.18, .36, .56, .78), cool=.15)
PX.add("beton", "#8e9196", sh=(.84, .70, .56, .44), hi=(.18, .36, .56, .78), cool=.2)
PX.add("lin", "#c9c2b4", sh=(.84, .70, .56, .44), hi=(.24, .46, .68, .9), cool=.1)
PX.add("rouille", "#8a4a35", sh=(.82, .66, .52, .40), hi=(.16, .32, .50, .70), cool=.2)
PX.add("mylar", "#c9a24c", sh=(.80, .62, .46, .34), hi=(.26, .52, .78, .98), cool=.1)
PX.add("petrole", "#2f5a63", sh=(.82, .66, .52, .40), hi=(.18, .36, .56, .78), cool=.3)
def nuage(seed, amp=.8, pas=12):
    """Bruit doux qui se raccorde d'une plaque à l'autre."""
    r = np.random.default_rng(seed); n = N // pas; g = r.uniform(-1, 1, (n, n)); y, x = Y / pas, X / pas; i, j = y.astype(int), x.astype(int); fy, fx = y - i, x - j; fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx); q = lambda a, b: g[a % n, b % n]
    return amp * ((q(i, j) * (1 - fx) + q(i, j + 1) * fx) * (1 - fy) + (q(i + 1, j) * (1 - fx) + q(i + 1, j + 1) * fx) * fy)
def grain(seed, amp=.5): return np.random.default_rng(seed).uniform(-amp, amp, (N, N))
# ---------------------------------------------------------------- murs
def bandeau():
    """Large bande pétrole entre deux champs clairs, filet ambre : la paroi des lieux communs."""
    p = Plaque("coque", 301); p.reflets(0, 0, N, N, .45); p.joint(); p.rect(0, 34, N, 62, 0, "petrole"); p.reflets(0, 34, N, 62, .4); p.rect(0, 33, N, 34, -2); p.rect(0, 34, N, 35, 1.8); p.rect(0, 61, N, 62, -1.8); p.rect(0, 62, N, 63, 1.4); p.rect(0, 65, N, 67, 0, "amber"); p.rect(0, 65, N, 66, 1.4)
    p.cadre(6, 5, N - 6, 28, -1.2, 1.1); p.cadre(6, 72, N - 6, N - 6, -1.2, 1.1); p.rect(48, 35, 49, 61, -1.6); p.rect(49, 35, 50, 61, 1); [p.vis(x, y) for x in (10, N - 12) for y in (9, 22, 76, 86)]; p.usure(18, .4); return p
def perforee():
    """Tôle percée de rangées de trous, entre deux longerons."""
    p = Plaque("steel", 303); p.reflets(0, 0, N, N, .5); p.joint(); p.rect(0, 0, N, 12, 0, "iron"); p.rect(0, 0, N, 1, 1.8); p.rect(0, 11, N, 12, -2.2); p.rect(0, N - 12, N, N, 0, "iron"); p.rect(0, N - 12, N, N - 11, 1.8); p.rect(0, N - 1, N, N, -2.4)
    for j in range(8):
        for i in range(12): x, y = 2 + i * 8 + (j % 2) * 4, 17 + j * 8; p.v[y:y + 4, x % N:x % N + 4] = -3.2; p.r[y:y + 4, x % N:x % N + 4] = "char"; p.v[(y + 4), x % N:x % N + 4] = 1.6
    [p.vis(x, y) for x in range(6, N, 24) for y in (5, N - 7)]; return p
def isolee():
    """Matelas isolant doré, cousu en losanges : l'intérieur des modules de colonie."""
    p = Plaque("mylar", 305); u, w = (X + Y) % 24, (X - Y) % 24; d = np.minimum(np.minimum(u, 23 - u), np.minimum(w, 23 - w)).astype(float); p.v = np.clip(d * .5 - 2.4, -2.4, 1.2) + nuage(5, 1.1, 8) + grain(6, .35); p.v[(u < 2) & (w > 6) & (w < 18)] -= .8; p.v[(d < 1)] = -3; c = (d > 5) & ((X * 7 + Y * 3) % 23 < 3); p.v[c] += 1.6
    for y in (0, 48): p.rect(0, y, N, y + 5, 0, "iron"); p.rect(0, y, N, y + 1, 1.8); p.rect(0, y + 4, N, y + 5, -2.4); [p.vis(x, y + 1) for x in range(11, N, 24)]
    return p
def imprimee(ramp="regol", seed=307):
    """Mur imprimé sur place : cordons de matière empilés, un joint tous les trois blocs."""
    p = Plaque(ramp, seed); p.v += nuage(seed, .9, 16) + grain(seed + 1, .45); r = np.random.default_rng(seed)
    for i in range(16):
        y = i * 6; o = np.round(np.sin((np.arange(N) / N * 2 * math.pi) * r.integers(1, 4) + r.uniform(0, 6)) * .8).astype(int)
        for x in range(N): a = (y + o[x]) % N; p.v[a, x] -= 2.2; p.v[(a + 1) % N, x] += 1.5; p.v[(a + 2) % N, x] += .6; p.v[(a - 1) % N, x] -= .7
    p.rect(0, 0, 2, N, -2.2); p.rect(2, 0, 3, N, 1.2); return p
def tole():
    """Tôle ondulée claire, verticale, vis en quinconce."""
    p = Plaque("coque", 311); t = (X % 12) / 12.; p.v = 1.9 * np.sin(t * 2 * math.pi) + nuage(311, .35, 24); p.v[(X % 12) == 9] -= .7
    for k, y in enumerate((6, 54)): [p.vis((x + k * 12) % N, y) for x in range(3, N, 24)]
    p.rect(0, 0, N, 1, -2.4); p.rect(0, 1, N, 2, 1.4); p.rect(0, N - 1, N, N, -2); p.usure(20, .5); return p
def blindee():
    """Plaques de blindage à pans coupés, gros boulons."""
    p = Plaque("iron", 313); p.reflets(0, 0, N, N, .5); p.rect(0, 0, N, N, None, "iron"); p.v -= .2
    for a in (0, 1):
        for b in (0, 1):
            x0, y0 = a * 48, b * 48; dx, dy = np.minimum(X - x0, x0 + 47 - X), np.minimum(Y - y0, y0 + 47 - Y); q = np.minimum(np.minimum(dx, dy), (dx + dy - 9) * .8); z = np.s_[y0:y0 + 48, x0:x0 + 48]; e = q[z]; v = p.v[z]
            v[e < 1] = -3; haut = (Y[z] - y0 < 24); v[(e >= 1) & (e < 3) & haut] = 2; v[(e >= 1) & (e < 3) & ~haut] = -1.6; v[(e >= 6) & (e < 7)] = -1.2
            for x in (x0 + 11, x0 + 34):
                for y in (y0 + 10, y0 + 34): p.rect(x, y, x + 4, y + 4, .6, "steel"); p.cadre(x, y, x + 4, y + 4, 2.2, -2.4)
    p.rect(20, 22, 28, 24, 0, "amber"); p.rect(20, 22, 28, 23, 1.6, "amber"); p.usure(40, .7); return p
def lattes():
    """Lattes claires horizontales, joint sombre : cabines et salons."""
    p = Plaque("lin", 317)
    for i in range(8): y = i * 12; p.v[y:y + 12] += nuage(317 + i, .12, 24)[y:y + 12] + np.random.default_rng(317 + i).uniform(-.4, .4); p.rect(0, y, N, y + 1, 1.6); p.rect(0, y + 9, N, y + 10, -1.3); p.rect(0, y + 10, N, y + 12, -3, "char")
    p.rect(0, 0, 2, N, -1.6); p.rect(2, 0, 3, N, 1); return p
def signaletique():
    """Bande de repérage : flèches ambre dans un champ sombre, sous un champ clair."""
    p = Plaque("coque", 319); coque(p); p.rect(0, 40, N, 60, -.2, "char"); p.rect(0, 39, N, 40, -2.2); p.rect(0, 40, N, 41, 1.6); p.rect(0, 59, N, 60, -2.4)
    for x0 in range(4, N, 32):
        for k in range(12): d = abs(k - 5.5); a = int(x0 + 14 - d * 1.4); p.r[44 + k, a:a + 6] = "amber"; p.v[44 + k, a:a + 6] = .8; p.v[44 + k, a] = 2
        p.rect(x0 - 1, 49, x0 + 4, 51, 0, "steel")
    p.usure(16, .4); return p
# ---------------------------------------------------------------- sols
def damier():
    p = Plaque("clair", 331); p.v -= .5
    for i in range(6):
        for j in range(6): z = np.s_[j * 16:j * 16 + 16, i * 16:i * 16 + 16]; p.r[z] = "clair" if (i + j) % 2 else "beton"; p.v[z] += np.random.default_rng(i * 7 + j).uniform(-.12, .12); p.rect(i * 16, j * 16, i * 16 + 16, j * 16 + 1, None, None, 1.2); p.rect(i * 16, j * 16, i * 16 + 1, j * 16 + 16, None, None, .8); p.rect(i * 16, j * 16 + 15, i * 16 + 16, j * 16 + 16, -1.8); p.rect(i * 16 + 15, j * 16, i * 16 + 16, j * 16 + 16, -1.6)
    p.usure(26, .4); return p
def larmee():
    """Tôle larmée."""
    p = Plaque("steel", 333); p.reflets(0, 0, N, N, .3); p.joint(1)
    for j in range(8):
        for i in range(8):
            cx, cy = i * 12 + 6, j * 12 + 6; s = 1 if (i + j) % 2 else -1; u, w = ((X - cx) + s * (Y - cy)) * .707, ((X - cx) - s * (Y - cy)) * .707; e = (u / 5.4) ** 2 + (w / 1.7) ** 2; p.v[e < 1] = 1.5; p.v[(e < 1) & (Y > cy)] = .5; p.v[(e >= 1) & (e < 1.9) & (Y > cy)] = -1.7
    p.usure(36, .6); return p
def moquette_rouille():
    p = moquette(); m = p.r == "nuit"; p.r[m] = "rouille"; p.r[p.r == "amber"] = "lin"; return p
def tapis():
    """Dalles de tapis pétrole, posées en quinconce, fil visible."""
    p = Plaque("petrole", 337)
    for i in range(4):
        for j in range(4): z = np.s_[j * 24:j * 24 + 24, i * 24:i * 24 + 24]; p.v[z] = np.where(((Y if (i + j) % 2 else X)[z] % 3) == 0, -.9, .25) + grain(i * 9 + j, .35)[z] + (.35 if (i + j) % 2 else -.2); p.rect(i * 24, j * 24, i * 24 + 24, j * 24 + 1, None, None, -.8); p.rect(i * 24, j * 24, i * 24 + 1, j * 24 + 24, None, None, -.8)
    return p
def regolithe():
    """Sol fondu sur place : grandes dalles irrégulières de poussière du monde."""
    p = Plaque("regol", 339); r = np.random.default_rng(341); P_ = np.array([((i + .5 + r.uniform(-.3, .3)) * 32, (j + .5 + r.uniform(-.3, .3)) * 32) for i in range(3) for j in range(3)]); D_ = []
    for cx, cy in P_: dx, dy = np.abs(X - cx), np.abs(Y - cy); D_.append(np.hypot(np.minimum(dx, N - dx), np.minimum(dy, N - dy)))
    D_ = np.sort(np.array(D_), 0); A = np.argmin(np.array([np.hypot(np.minimum(abs(X - c[0]), N - abs(X - c[0])), np.minimum(abs(Y - c[1]), N - abs(Y - c[1]))) for c in P_]), 0); e = D_[1] - D_[0]; p.v = nuage(343, 1, 12) + grain(345, .5) + ((A * 7) % 5 - 2) * .22; p.v[e < 2] = -2.6; b = (e >= 2) & (e < 4); p.v[b & (np.roll(e, 2, 0) < 2)] = 1.5; return p
def resine():
    """Résine sombre et lisse, coulée par grandes nappes."""
    p = Plaque("petrole", 347); p.r[:] = "char"; p.v[:] = 0; p.reflets(0, 0, N, N, .2); p.rect(0, 0, N, 1, -2.2); p.rect(0, 0, 1, N, -2.2); p.rect(1, 1, N, 2, 1.1); p.rect(1, 1, 2, N, .8); c = np.random.default_rng(5); [p.rect(int(x), int(y), int(x) + 1, int(y) + 1, 1.6, "steel") for x, y in c.uniform(3, N - 3, (170, 2))]; [p.rect(int(x), int(y), int(x) + 1, int(y) + 1, 0, "petrole") for x, y in c.uniform(3, N - 3, (150, 2))]; return p
def dalles():
    """Dalles de béton 1 × 1,5, coins vissés."""
    p = Plaque("beton", 349); p.v = nuage(349, .6, 16) + grain(351, .4)
    for x0, y0, x1, y1 in ((0, 0, 48, 32), (48, 0, 96, 32), (24, 32, 72, 64), (72, 32, 96, 64), (0, 32, 24, 64), (0, 64, 48, 96), (48, 64, 96, 96)):
        p.rect(x0, y0, x1, y0 + 1, -2.4); p.rect(x0, y0 + 1, x1, y0 + 2, 1.3); p.rect(x0 if x0 != 0 or y0 != 32 else x0, y0, x0 + 1, y1, -2.4) if not (x0 == 0 and y0 == 32) else None; p.rect(x0 + 1, y0 + 1, x0 + 2, y1, .9) if not (x0 == 0 and y0 == 32) else None; p.rect(x0 + 2, y1 - 1, x1, y1, -1)
    p.usure(30, .5); return p
# ---------------------------------------------------------------- plafonds
def coffre():
    """Caissons profonds, croisée de poutres."""
    p = Plaque("coque", 353); p.reflets(0, 0, N, N, .35)
    for i in range(3):
        for j in range(3): x, y = i * 32, j * 32; p.rect(x + 5, y + 5, x + 27, y + 27, -2.6, "char"); p.rect(x + 8, y + 8, x + 27, y + 27, -.4, "char"); p.cadre(x + 5, y + 5, x + 27, y + 27, -3, 1.2); p.rect(x, y, x + 32, y + 1, 1.4); p.rect(x, y, x + 1, y + 32, 1.1); p.rect(x + 27, y + 4, x + 28, y + 28, 1.6); p.rect(x + 4, y + 27, x + 28, y + 28, 1.6); p.vis(x + 2, y + 2)
    return p
def lames():
    """Lames suspendues espacées sur fond noir."""
    p = Plaque("char", 359); p.v[:] = -3.2
    for i in range(8): x = i * 12; p.rect(x + 1, 0, x + 8, N, .2, "lin"); p.rect(x + 1, 0, x + 2, N, 1.9); p.rect(x + 7, 0, x + 8, N, -1.6)
    for y in (0, 48): p.rect(0, y, N, y + 2, -.6, "iron")
    return p
# ---------------------------------------------------------------- lumières : base peinte, puis diffuseur blanc que le jeu teinte
def _diff(z, d, fond=170): o = np.zeros((N, N, 4), np.uint8); v = np.interp(d, (0, 2, 6, 30), (fond, 215, 248, 255)); [o[..., k].__setitem__(z, v[z]) for k in range(3)]; o[..., 3][z] = 255; return o
def mur_lumineux(l=False):
    """Colonnes de lumière verticales : sans fin de bas en haut."""
    p = Plaque("coque", 367); p.r[:] = "coque"; 
    for i in range(3): x = i * 32; p.rect(x, 0, x + 1, N, -2.2); p.rect(x + 1, 0, x + 2, N, 1.5); p.rect(x + 9, 0, x + 23, N, -2.6, "char"); p.rect(x + 8, 0, x + 9, N, -1.8); p.rect(x + 23, 0, x + 24, N, 1.6); p.rect(x + 31, 0, x + 32, N, -1.4)
    if not l: return p
    x = X % 32; return _diff((x >= 11) & (x < 21), np.minimum(x - 11, 20 - x))
def sol_lumineux(l=False):
    """Plancher à lisières éclairées : un cadre de lumière dans chaque plaque."""
    p = P.plancher(); d = np.minimum(np.minimum(X, N - 1 - X), np.minimum(Y, N - 1 - Y)); m = (d >= 7) & (d < 14); p.r[m] = "char"; p.v[m] = -2.4; p.v[d == 14] = 1.5; p.v[d == 6] = -1.6
    return p if not l else _diff((d >= 9) & (d < 12), np.minimum(d - 9, 11 - d) + 2)
def plafond_rails(l=False):
    p = Plaque("char", 373); p.reflets(0, 0, N, N, .3); p.joint(1.1)
    for x in (18, 66): p.rect(x - 4, 0, x + 16, N, 0, "iron"); p.rect(x - 4, 0, x - 3, N, 1.8); p.rect(x + 15, 0, x + 16, N, -2.2); p.rect(x, 0, x + 12, N, -2.6, "char")
    p.fente(40, 10, 56, 86, 4)
    if not l: return p
    a = np.minimum(np.where(X >= 48, X - 48, X) - 20, 27 - np.where(X >= 48, X - 48, X)); return _diff(a >= 0, a)
def plafond_rond(l=False):
    p = Plaque("coque", 379); p.reflets(0, 0, N, N, .35); p.joint(1.2); r = np.hypot(X - 47.5, Y - 47.5); p.r[r < 38] = "iron"; p.v[(r >= 36) & (r < 38) & (Y < 48)] = -2; p.v[(r >= 36) & (r < 38) & (Y >= 48)] = 1.8; p.r[r < 32] = "char"; p.v[r < 32] = -2; p.cadre(4, 4, N - 4, N - 4, -1.2, 1); [p.vis(x, y) for x in (8, N - 10) for y in (8, N - 11)]
    return p if not l else _diff(r < 30, 30 - r)
Q.MURS += [("paroi_bord_bandeau", "Paroi à bandeau", bandeau), ("paroi_bord_perforee", "Paroi perforée", perforee), ("paroi_bord_isolee", "Paroi isolée", isolee), ("paroi_bord_imprimee", "Paroi imprimée", imprimee), ("paroi_bord_beton", "Paroi de béton imprimé", lambda: imprimee("beton", 389)), ("paroi_bord_tole", "Paroi de tôle ondulée", tole), ("paroi_bord_blindee", "Paroi blindée", blindee), ("paroi_bord_lattes", "Paroi à lattes claires", lattes), ("paroi_bord_reperage", "Paroi de repérage", signaletique)]
Q.SOLS += [("plancher_bord_damier", "Carrelage à damier", damier), ("plancher_bord_larme", "Tôle larmée", larmee), ("moquette_bord_rouille", "Moquette rouille", moquette_rouille), ("moquette_bord_petrole", "Dalles de tapis pétrole", tapis), ("plancher_bord_regolithe", "Sol de régolithe fondu", regolithe), ("plancher_bord_resine", "Sol de résine sombre", resine), ("plancher_bord_dalles", "Dalles de béton", dalles)]
Q.PLAFONDS += [("plafond_bord_coffre", "Plafond à caissons", coffre), ("plafond_bord_lames", "Plafond à lames", lames)]
LUMIERES = [("paroi_bord_lumineuse", "Paroi à colonnes de lumière", mur_lumineux, "MUR", 13), ("plancher_bord_lumineux", "Plancher à lisière lumineuse", sol_lumineux, "SOL", 9), ("plafond_bord_rails", "Plafond à rails lumineux", plafond_rails, "PLAFOND", 14), ("plafond_bord_rond", "Plafond à hublot lumineux", plafond_rond, "PLAFOND", 14)]
if __name__ == "__main__":
    L = Q.MURS[-9:] + Q.SOLS[-7:] + Q.PLAFONDS[-2:] + [(a, b, c) for a, b, c, *_ in LUMIERES]; W = Image.new("RGB", (6 * 330, 4 * 330), (20, 20, 24))
    for i, (n, fr, f) in enumerate(L):
        a = f().image()
        if i >= 18: l = f(True); a = np.where(l[..., 3:] > 0, l, a)
        W.paste(Image.fromarray(np.tile(a, (2, 2, 1))[..., :3]).resize((322, 322), Image.NEAREST), (i % 6 * 330 + 4, i // 6 * 330 + 4))
    W.save("/tmp/kit/plaques2.png"); print(len(L))
