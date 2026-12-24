"""Peinture au pixel : chaque face reçoit sa propre petite image, dessinée texel par texel sur une rampe de neuf tons
(plaques à cadres emboîtés, reflets en bandes nettes, vis, ouïes, tracés), puis assombrie par l'occlusion, elle aussi
arrondie au texel. Aucun dégradé, aucun flou : c'est ce qui garde l'aspect Minecraft."""
import colorsys, math, random, zlib
import numpy as np

def hx(c): return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float) if isinstance(c, str) else np.array(c[:3], float)
# ================================================================ rampes : ombres vers le bleu-violet, lumières vers le pâle
def ramp(base, sh=(.80, .62, .47, .34), hi=(.20, .42, .66, .88), cool=.35, top="#fbfaff"):
    b = hx(base); L = b.mean() / 255; out = []
    for i, f in enumerate(sh[::-1]):
        t = (4 - i) / 4; c = b * f; g = c.mean(); tint = np.array((.86, .90, 1.22)); c = c * (1 - cool * t) + g * tint * cool * t; out.append(c)
    out.append(b); tp = hx(top); sat = b / max(1, b.max()) * 255
    for i, t in enumerate(hi):
        k_ = t * (.62 if L < .3 else .8 if L < .5 else 1); goal = tp * .55 + sat * .45 if L < .72 else tp; out.append(b + (goal - b) * k_)
    return np.clip(np.round(np.array(out)), 0, 255).astype(np.uint8)
RAMP = dict(
    white=ramp("#e2e6f1", (.87, .72, .56, .42), (.4, .7, .9, 1), top="#ffffff"), pearl=ramp("#b1b9cb", (.82, .66, .52, .40), (.26, .50, .74, .95)),
    steel=ramp("#7f8998"), iron=ramp("#565e6c"), char=ramp("#3a404d", (.82, .66, .52, .40), (.18, .38, .60, .86)), dark=ramp("#282d38", (.82, .66, .52, .40), (.18, .36, .56, .82)), black=ramp("#1a1d25", (.86, .72, .60, .5), (.16, .32, .5, .72)),
    amber=ramp("#dd9428", (.82, .64, .48, .36), cool=.28, top="#fff2b8"), orange=ramp("#cc6428", (.80, .62, .46, .33), cool=.3, top="#ffd9a0"), red=ramp("#ad3338", cool=.3, top="#ffb9a4"), rasp=ramp("#a02c55", cool=.3, top="#ffb4c8"),
    violet=ramp("#6d45ac", top="#e6ccff"), blue=ramp("#3763b4", top="#bfe0ff"), navy=ramp("#2f406e", top="#b4c8f2"), cyan=ramp("#2b98b4", top="#c4fbff"), teal=ramp("#27857f", top="#b6f7e4"), green=ramp("#448c4d", top="#d2f7b2"),
    lime=ramp("#88ab36", top="#f4ffb0"), copper=ramp("#b0653c", cool=.3, top="#ffd2a6"), gold=ramp("#c99a42", cool=.28, top="#fff0b0"), olive=ramp("#686a40", top="#e2dfa8"), sand=ramp("#b09a70", cool=.3, top="#fff3d2"), bone=ramp("#c4b9a2", top="#fffaf0"),
    rubber=ramp("#23262e", (.82, .66, .52, .4), (.2, .4, .6, .8)), glass=ramp("#9fd0dc", top="#ffffff"))
def add(name, base, **kw): RAMP[name] = ramp(base, **kw)

# ================================================================ police pixel 5 × 7 (accents sur deux lignes au-dessus)
_F = {"A": "01110 10001 10001 11111 10001 10001 10001", "B": "11110 10001 10001 11110 10001 10001 11110", "C": "01111 10000 10000 10000 10000 10000 01111", "D": "11110 10001 10001 10001 10001 10001 11110", "E": "11111 10000 10000 11110 10000 10000 11111",
      "F": "11111 10000 10000 11110 10000 10000 10000", "G": "01111 10000 10000 10011 10001 10001 01111", "H": "10001 10001 10001 11111 10001 10001 10001", "I": "111 010 010 010 010 010 111", "J": "00111 00010 00010 00010 00010 10010 01100", "K": "10001 10010 10100 11000 10100 10010 10001",
      "L": "10000 10000 10000 10000 10000 10000 11111", "M": "10001 11011 10101 10101 10001 10001 10001", "N": "10001 11001 11001 10101 10011 10011 10001", "O": "01110 10001 10001 10001 10001 10001 01110", "P": "11110 10001 10001 11110 10000 10000 10000", "Q": "01110 10001 10001 10001 10101 10010 01101",
      "R": "11110 10001 10001 11110 10100 10010 10001", "S": "01111 10000 10000 01110 00001 00001 11110", "T": "11111 00100 00100 00100 00100 00100 00100", "U": "10001 10001 10001 10001 10001 10001 01110", "V": "10001 10001 10001 10001 01010 01010 00100", "W": "10001 10001 10001 10101 10101 11011 10001",
      "X": "10001 01010 00100 00100 00100 01010 10001", "Y": "10001 10001 01010 00100 00100 00100 00100", "Z": "11111 00001 00010 00100 01000 10000 11111", "0": "01110 10001 10011 10101 11001 10001 01110", "1": "010 110 010 010 010 010 111", "2": "01110 10001 00001 00110 01000 10000 11111",
      "3": "11110 00001 00001 01110 00001 00001 11110", "4": "00010 00110 01010 10010 11111 00010 00010", "5": "11111 10000 11110 00001 00001 10001 01110", "6": "01110 10000 10000 11110 10001 10001 01110", "7": "11111 00001 00010 00100 00100 01000 01000", "8": "01110 10001 10001 01110 10001 10001 01110",
      "9": "01110 10001 10001 01111 00001 00001 01110", "-": "000 000 000 111 000 000 000", ".": "0 0 0 0 0 0 1", "·": "0 0 0 1 0 0 0", "'": "1 1 0 0 0 0 0", "/": "00001 00001 00010 00100 01000 10000 10000", "%": "11001 11010 00010 00100 01000 01011 10011", "+": "00000 00100 00100 11111 00100 00100 00000",
      ":": "0 0 1 0 1 0 0", "!": "1 1 1 1 1 0 1", "°": "11 11 00 00 00 00 00", " ": "00 00 00 00 00 00 00", ">": "100 010 010 001 010 010 100", "<": "001 010 010 100 010 010 001", "&": "01100 10010 10100 01000 10101 10010 01101", "=": "000 000 111 000 111 000 000"}
_AC = {"É": ("E", 3, 1), "È": ("E", 1, 3), "Ê": ("E", 2, 2), "À": ("A", 1, 3), "Ç": ("C", 0, 0), "Ô": ("O", 2, 2), "Î": ("I", 1, 1), "Û": ("U", 2, 2), "Â": ("A", 2, 2), "Ë": ("E", 2, 2)}
def pixtext(s):
    """Masque booléen (9 lignes : 2 d'accents + 7)."""
    cols = []; s = " ".join("".join(c for c in s.upper() if c in _F or c in _AC).split())
    for ch in s.upper():
        ac = _AC.get(ch); g = _F.get(ac[0] if ac else ch)
        if g is None: continue
        a = np.array([[c == "1" for c in r] for r in g.split()]); a = np.vstack([np.zeros((2, a.shape[1]), bool), a])
        if ac and ac[1]: a[0, min(a.shape[1] - 1, ac[1])] = True; a[0 if ac[1] == ac[2] else 0, ac[1]] = True
        cols += [a, np.zeros((9, 1), bool)]
    a = np.hstack(cols[:-1]) if cols else np.zeros((9, 1), bool); return a if a[:2].any() else a[2:]

# ================================================================ matières → recette
# M[nom] = (rampe, recette, niveau de détail)
M = {n: (n, "plate", 1) for n in ("white", "pearl", "steel", "iron", "char", "dark", "black", "amber", "orange", "red", "rasp", "violet", "blue", "navy", "cyan", "teal", "green", "lime", "copper", "gold", "olive", "sand", "bone")}
M.update({n + "_p": (n, "plate", 2) for n in ("white", "pearl", "steel", "iron", "char", "dark")})
M.update(ribs=("iron", "louvre", 3), ribs_d=("char", "louvre", 3), ribs_w=("white", "louvre", 3), fins=("steel", "louvre", 2), mesh=("dark", "mesh", 0), tread=("iron", "tread", 0), coil=("copper", "coil", 0), coil_v=("violet", "coil", 0), coil_b=("blue", "coil", 0),
         hazard=("amber", "hazard", 0), foil=("gold", "foil", 0), foil_s=("pearl", "foil", 0), rubber=("rubber", "rubber", 0), hose=("rubber", "rubber", 0), hose_o=("orange", "rubber", 0), hose_y=("amber", "rubber", 0), hose_s=("steel", "rubber", 0), glass=("glass", "glass", 0), glass_c=("glass", "glass_c", 0),
         port=("char", "port", 0), flange=("steel", "flange", 0), cloth=("navy", "cloth", 0))
# matières portées : gros texels, valeurs franches, éclats d'une seconde matière sur les bords
add("suit", "#a9abb8", sh=(.80, .60, .44, .32), hi=(.34, .62, .86, 1)); add("slate", "#555866", sh=(.80, .62, .48, .36), hi=(.22, .44, .66, .88)); add("under", "#30323d", sh=(.80, .66, .54, .44), hi=(.16, .32, .5, .72)); add("cop", "#ab6547", sh=(.80, .60, .44, .32), cool=.3, top="#ffc9a0")
add("tan", "#a08a56", sh=(.80, .62, .46, .33), cool=.3, top="#e9e2a4"); add("tan_d", "#6f5c40", cool=.3, top="#d8c78c"); add("coal", "#3f424d", sh=(.80, .62, .48, .38), hi=(.2, .4, .62, .86)); add("denim", "#3c4a6e", top="#a9bbe6"); add("ash", "#c9c9c2", top="#ffffff"); add("tint", "#b4b4b4", sh=(.80, .62, .46, .34), cool=.0, top="#ffffff"); add("rust", "#8a4436", cool=.3, top="#f0a884"); add("blanc", "#c2c6d1", sh=(.72, .5, .34, .22), hi=(.36, .62, .84, 1))
M.update(blanc=("blanc", "worn", ("ash", .14)), blanc_c=("blanc", "worn", ("suit", .24)), suit=("suit", "worn", ("cop", .10)), suit_c=("suit", "worn", ("slate", .16)), slate=("slate", "worn", ("suit", .10)), under=("under", "worn", ("slate", .12)), cop=("cop", "worn", ("suit", .10)), tan=("tan", "worn", ("tan_d", .22)), tan_d=("tan_d", "worn", ("tan", .16)), coal=("coal", "worn", ("slate", .16)), denim=("denim", "worn", ("under", .14)),
         ash=("ash", "worn", ("suit", .2)), tint=("tint", "worn", ("tint", 0)), rust=("rust", "worn", ("coal", .16)), gun=("char", "worn", ("steel", .10)), gun_l=("steel", "worn", ("char", .14)), gun_r=("copper", "worn", ("char", .16)), gun_t=("sand", "worn", ("copper", .10)), gun_w=("pearl", "worn", ("violet", .0)), gun_o=("olive", "worn", ("char", .12)))
GLOWC = dict(cyan="#5fe6ff", blue="#5aa0ff", green="#5dff96", red="#ff5542", amber="#ffbe48", violet="#c583ff", white="#fdf6e0", magenta="#ff6cda", lime="#beff48", orange="#ff8c38")

def _bands(n, rr, amp=1.0, lo=2):
    """Reflets d'une tôle brillante : bandes nettes de valeur différente."""
    v = np.zeros(n)
    if n < 5: return v
    k = 2 if n < 9 else 3 if n < 20 else 4 + n // 24; cuts = sorted(rr.sample(range(lo, n - 1), min(k, n - 1 - lo))); cur = 0; off = rr.choice((.35, 0, -.35))
    for i in range(n):
        if cur < len(cuts) and i >= cuts[cur]: cur += 1; off = rr.choice([o for o in (.75, .35, 0, -.35, -.6) if abs(o - off) > .3])
        v[i] = off * amp
    return v
def _frame(v, x0, y0, x1, y1, lit, dark, a=1.0):
    """Cadre d'un texel : haut et gauche à lit, bas et droite à dark."""
    v[y0:y1, x0] = lit * a; v[y0:y1, x1 - 1] = dark * a; v[y0, x0:x1] = lit * a; v[y1 - 1, x0:x1] = dark * a; v[y1 - 1, x0] = v[y0, x1 - 1] = (lit + dark) / 2 * a
def _screw(v, x, y, H, W):
    if 0 <= x < W and 0 <= y < H - 1: v[y, x] = 3.2; v[y + 1, x] = -3.4
def _slots(v, x0, y0, x1, y1, step=3, horiz=True):
    v[y0:y1, x0:x1] = -2.4
    if horiz:
        for y in range(y0 + 1, y1 - 1, step - 1 if y1 - y0 < 6 else step): v[y, x0 + 1:x1 - 1] = 1.1; v[y, x0 + 1:x0 + 1 + max(1, (x1 - x0) // 3)] = 2.2
    else:
        for x in range(x0 + 1, x1 - 1, step - 1 if x1 - x0 < 6 else step): v[y0 + 1:y1 - 1, x] = 1.1; v[y0 + 1:y0 + 1 + max(1, (y1 - y0) // 3), x] = 2.2
def _panel(v, x0, y0, x1, y1, rr, det, light):
    """Une plaque : arête claire en haut, sombre en bas, reflets, cadre intérieur gravé et motif selon la place."""
    W, H = x1 - x0, y1 - y0; s = v[y0:y1, x0:x1]; m = min(W, H)
    if W >= H: s += _bands(H, rr, .9)[:, None]
    else: s += _bands(H, rr, .7)[:, None] * .5 + _bands(W, rr, .8)[None, :]
    if m < 3: return
    # liseré : la moitié du bord brille plus que l'autre, comme une arête polie
    s[0, :] = 1.6; s[:, 0] = np.maximum(s[:, 0], 1.0); s[H - 1, :] = -1.7; s[:, W - 1] = np.minimum(s[:, W - 1], -1.0); s[0, W - 1] = .4; s[H - 1, 0] = -.8
    g = rr.randrange(0, max(1, W - W // 3)); s[0, g:g + max(1, W // 3)] = 2.8
    if H > 5: g = rr.randrange(0, max(1, H - H // 3)); s[g:g + H // 3, 0] += .8
    if m < 7: 
        if max(W, H) >= 10 and m >= 5 and det: # réglette : une fente au milieu
            if W > H: a, b = W // 4, W - W // 4; s[H // 2, a:b] = -2.2; s[H // 2 + 1 if H > 5 else H // 2, a:b] = 1.2 if H > 5 else -2.2
            else: a, b = H // 4, H - H // 4; s[a:b, W // 2] = -2.2
        return
    if m >= 9 or det > 1:
        i = 2 if m >= 9 else 1; fr = s[i:H - i, i:W - i]; fr[0, :] = -2.0; fr[:, 0] = -1.6; fr[-1, :] = 1.3; fr[:, -1] = .9; fr[0, -1] = -.5; fr[-1, 0] = -.5
        w, hh = fr.shape[1] - 2, fr.shape[0] - 2; c = fr[1:-1, 1:-1]
        if min(w, hh) < 3: return
        if m >= 12:
            for px, py in ((1, 1), (w - 2, 1), (1, hh - 3), (w - 2, hh - 3)): _screw(c, px, py, hh, w)
        if det > 1 and min(w, hh) >= 8:
            k = rr.randrange(6)
            if k == 0: a = max(2, w // 5); b = max(3, hh // 4); _slots(c, a, b, w - a, hh - b)
            elif k == 1: a = max(3, w // 4); _slots(c, a, 3, w - a, hh - 3, horiz=False)
            elif k == 2:                           # tracé en L gravé
                x, y = w // 3, hh // 3; c[y, 2:x + 1] = -2.2; c[y:hh - 2, x] = -2.2; c[y + 1, 2:x] = 1.2; c[y + 1:hh - 2, x + 1] = 1.1; X = w * 2 // 3; c[2:hh * 2 // 3, X] = -2.2; c[hh * 2 // 3, X:w - 2] = -2.2; c[2:hh * 2 // 3, X + 1] = 1.1
            elif k == 3: a = w // 4; _frame(c, a, hh // 4, w - a, hh - hh // 4, 1.8, -2.0); c[hh // 4 + 1:hh - hh // 4 - 1, a + 1:w - a - 1] = .5
            elif k == 4:                           # petite plaque signalétique
                a, b = w // 5, max(3, hh // 2 - 3); c[b:b + 6, a:w - a] = -1.9
                for q in range(2): x = a + 1; 
                for y in (b + 1, b + 3):
                    x = a + 1
                    while x < w - a - 1: L = rr.randrange(1, 4); c[y, x:min(w - a - 1, x + L)] = 2.0; x += L + 1
            else: q = hh // 2; c[q, :] = -2.0; c[q + 1, :] = 1.3; a = w // 2; c[2:q - 1, a] = -1.8; c[2:q - 1, a + 1] = 1.1
def _split(n, rr, lo, hi):
    """Découpe d'une grande longueur en tronçons inégaux."""
    if n <= hi: return [(0, n)]
    k = max(2, round(n / ((lo + hi) / 2))); w = [rr.uniform(.8, 1.25) for _ in range(k)]; t = sum(w); c = [0]; a = 0
    for q in w: a += q; c.append(round(a / t * n))
    return list(zip(c, c[1:]))
def _soft(H, W, rr, n, amp):
    """Quelques amas de deux à quatre texels : usure discrète."""
    a = np.zeros((H, W))
    for _ in range(int(n)): x, y = rr.randrange(W), rr.randrange(H); L = rr.randrange(1, 4); a[y, x:x + L] = rr.choice((-amp, amp))
    return a

def value(mat, W, H, rr, up):
    """Carte de valeurs (en tons autour de la base) et masque alpha pour une face de W × H texels. up : 1 dessus, −1 dessous, 0 côté."""
    rmp, kind, det = M[mat]; v = np.zeros((H, W)); al = None; m = min(W, H)
    if kind == "plate":
        if m >= 7 and max(W, H) > 30 or m > 26:
            for a, b in _split(W, rr, 13, 27):
                for c, d in _split(H, rr, 11, 24): _panel(v, a, c, b, d, rr, det if rr.random() < .55 else 1, up)
        elif m < 7 and max(W, H) > 18:
            if W > H:
                for a, b in _split(W, rr, 9, 17): _panel(v, a, 0, b, H, rr, det, up)
            else:
                for c, d in _split(H, rr, 9, 17): _panel(v, 0, c, W, d, rr, det, up)
        else: _panel(v, 0, 0, W, H, rr, det, up)
        if W * H >= 40: v += _soft(H, W, rr, W * H * .022, .7)
        if m <= 2 and max(W, H) >= 4:   # baguette d'un ou deux texels : tronçons clairs et sombres
            n = max(W, H); t = _bands(n, rr, 1.5, 1); v += t[None, :] if W >= H else t[:, None]
            if W >= H and H == 2: v[0] += .9; v[1] -= .9
            if W < H and W == 2: v[:, 0] += .7; v[:, 1] -= .7
    elif kind == "worn":
        # plaque portée : lumière en haut à gauche, ombre en bas à droite, pavés de deux ou trois texels
        v += _bands(H, rr, .8, 1)[:, None]
        for _ in range(max(1, int(W * H / 7))):
            a, b = rr.randrange(1, 4), rr.randrange(1, 3); x, y = rr.randrange(W), rr.randrange(H); v[y:y + b, x:x + a] += rr.choice((-1.1, -.8, .8, 1.1))
        if m >= 2:
            v[0] += 1.7; v[-1] -= 1.5; v[:, 0] += .7; v[:, -1] -= .7; g = rr.randrange(max(1, W - W // 2)); v[0, g:g + max(1, W // 2)] += 1.1
        elif W > H: v += _bands(W, rr, 1.6, 1)[None, :]
        else: v += _bands(H, rr, 1.6, 1)[:, None]
        if m >= 8: _frame(v[2:-2, 2:-2], 0, 0, W - 4, H - 4, -1.6, 1.2)
    elif kind == "louvre":
        s = det
        for y in range(H): q = y % s; v[y] = (1.9, -.4, -2.9)[q] if s == 3 else (1.5, -2.0)[q]
        if W > 6: v[:, 0] = v[:, W - 1] = -1; v[::s, 0] = .5; g = rr.randrange(1, W - W // 3); v[::s, g:g + W // 3] += 1
    elif kind == "mesh":
        v[:] = 1.2; v[1::2, 1::2] = -4; v[::2, 1::2] = .2
    elif kind == "tread":
        v[:] = -.3
        for y in range(H):
            for x in range(W):
                q, p = x % 6, (y + (x // 6 % 2) * 3) % 6
                if p == 1 and q in (1, 2, 3): v[y, x] = 2.0
                elif p == 2 and q in (1, 2, 3): v[y, x] = -1.8
        if m > 8: _frame(v, 0, 0, W, H, 1.2, -1.6)
    elif kind == "coil":
        for y in range(H): v[y] = (1.7, .2, -1.8)[y % 3]
        for x in range(rr.randrange(3), W, 5): v[::3, x:x + 2] += 1.2
    elif kind == "hazard":
        al = "hz"
    elif kind == "foil":
        for _ in range(max(2, W * H // 5)):
            x, y = rr.randrange(W), rr.randrange(H); a, b = rr.randrange(1, 4), rr.randrange(1, 4); v[y:y + b, x:x + a] = rr.choice((-2.4, -1.4, -.6, .8, 1.8, 3))
    elif kind == "rubber":
        if H >= W:
            for y in range(H): v[y] = (1.6, 0, -1.8)[y % 3]
        else:
            for y in range(H): v[y] = (1.0, -.6)[y % 2] if H > 2 else (1.0, -1.0)[y % 2]
        if m > 7: _frame(v, 0, 0, W, H, 1.2, -1.6)
        g = rr.randrange(max(1, W)); v[:, g:g + max(1, W // 4)] += .8
    elif kind == "cloth":
        for y in range(H):
            for x in range(W): v[y, x] = .6 if (x + y) % 4 == 0 else -.3
        if m > 5: v[:, W // 3] -= 1; v[H // 2:, W * 2 // 3] -= 1.2; v[0] += 1
    elif kind == "glass":
        al = np.full((H, W), .20); v[:] = .5
        if m >= 3:
            al[0] = al[-1] = .92; al[:, 0] = al[:, -1] = .92; v[0] = v[-1] = 3.6; v[:, 0] = v[:, -1] = 3.2; v[-1] = 2.6
            if m >= 7:
                al[2, 2:min(5, W - 2)] = .95; al[2:min(4, H - 2), 2] = .95; v[2, 2:5] = v[2:4, 2] = 4
                k = rr.randrange(W // 4, max(W // 4 + 1, W // 2 + 1))
                for y in range(2, H - 2):
                    x = k + (H - y) // 2
                    if 2 < x < W - 3: al[y, x:x + 2] = .42; v[y, x:x + 2] = 3
        else: al[:] = .55; v[:] = 2.5
    elif kind == "glass_c":                        # verre bombé : un pan sur trois accroche la lumière
        al = np.full((H, W), .17); v[:] = 1; al[:, 0] = .34; v[:, 0] = 3; al[0] = .42; v[0] = 3.4
        if rr.random() < .4 and m >= 4: al[1:-1, W // 3:W // 3 + max(1, W // 5)] = .5; v[1:-1, W // 3:W // 3 + max(1, W // 5)] = 4
    elif kind in ("port", "flange"):
        cy, cx = (H - 1) / 2, (W - 1) / 2; Y, X = np.mgrid[0:H, 0:W]; r = np.maximum(abs(X - cx) / max(1, W / 2), abs(Y - cy) / max(1, H / 2)); r = np.maximum(r, (abs(X - cx) / max(1, W / 2) + abs(Y - cy) / max(1, H / 2)) * .72)
        if kind == "port": v[:] = np.where(r > .78, 1.4, np.where(r > .62, -1.2, np.where(r > .5, .8, -3.4))); v += np.where((r > .62) & (Y < cy), .9, 0)
        else:
            v[:] = np.where(r > .82, 1.2, np.where(r > .45, -.2, np.where(r > .34, -2.2, 1.0))); v += np.where(Y < cy, .5, -.5)
            if m >= 8:
                for i in range(8): t = math.pi / 4 * (i + .5); x, y = round(cx + math.cos(t) * W * .33), round(cy + math.sin(t) * H * .33); v[min(H - 1, max(0, y)), min(W - 1, max(0, x))] = -3
    return v, al

def ngon(dist, side, W, H, rr, det, up):
    """Plaque à pans coupés : cadres concentriques qui suivent le contour. dist : distance au bord en texels ; side : éclairage de ce bord (−1 … 1)."""
    m = dist.max(); v = np.zeros((H, W)); b = _bands(H, rr, .8, 1); v += b[:, None]; k = dist < 1; v[k] = np.where(side[k] > .1, 2.2, np.where(side[k] < -.1, -1.8, .4))
    if m >= 4:
        a = 2 if m < 9 else 3; k = (dist >= a) & (dist < a + 1); v[k] = np.where(side[k] > -.1, -2.0, 1.4); k = (dist >= a + 1) & (dist < a + 2); v[k] += np.where(side[k] > -.1, .9, -.3)
        if m >= 8 and det:
            c = int(m * .55); k = (dist >= c) & (dist < c + 1); v[k] = np.where(side[k] > -.1, 1.6, -1.8); k = dist >= c + 1; v[k] = v[k] * .5 - .8 + (rr.random() < .5) * 1.2
        if m >= 14: c = int(m * .8); k = (dist >= c) & (dist < c + 1); v[k] = -2.2; v[dist >= c + 1] += .8
    return v
def paint(mat, W, H, key, ao, mask, up, slope, tone=0, poly=None):
    """Image RGBA (H × W) d'une face. ao : 0 (bouché) … 1 ; slope : (part verticale du haut, du côté) ; mask : texels dans le contour."""
    rr = random.Random(zlib.crc32(repr((mat, W, H, key)).encode()))
    if mat.startswith("led_"):
        im = led(GLOWC[mat[4:]], W, H, rr)
        if poly is not None: d = poly[0]; b = hx(GLOWC[mat[4:]]); q = max(1, d.max() * .4); im[..., :3] = np.where((d < q)[..., None], b * .9, np.where((d < q * 1.7)[..., None], b + (255 - b) * .35, b + (255 - b) * .72))
        return im
    if mat.startswith("plasma_"): return plasma(GLOWC[mat[7:]], W, H, rr)
    if mat == "lamp": return led("#fff2cc", W, H, rr)
    rmp, kind, det = M[mat]; R_ = RAMP[rmp]; al = None
    if poly is not None and kind == "plate": v = ngon(*poly, W, H, rr, det, up)
    else: v, al = value(mat, W, H, rr, up)
    if up == 0 and H >= 4: v = v + np.interp(np.arange(H), (0, H * .3, H * .3 + .01, H * .72, H * .72 + .01, H), (.35, .35, 0, 0, -.45, -.45))[:, None]      # bas plus sombre, en trois paliers
    d = 3.4 if kind not in ("glass", "glass_c") else 0
    v = v + tone - d * (1 - ao)
    if al is not None and isinstance(al, str):     # rayures de danger
        Y, X = np.mgrid[0:H, 0:W]; p = 4 if min(W, H) < 5 else 6; k = ((X + Y) % p) < p // 2; w = v * 1; w[0] += .9; w[-1] -= .9
        idx = np.clip(np.round(w + 4), 0, 8).astype(int); out = np.where(k[..., None], RAMP["amber"][idx], RAMP["dark"][idx]); al = None
    else: out = R_[np.clip(np.round(v + 4), 0, 8).astype(int)]
    if kind == "worn" and det[1] > 0 and min(W, H) >= 2:      # éclats : la seconde matière paraît le long des bords
        R2 = RAMP[det[0]]; k = np.zeros((H, W), bool)
        for _ in range(max(1, int((W + H) * det[1]))):
            a, b = rr.randrange(1, 4), rr.randrange(1, 3); e = rr.randrange(4); x = 0 if e == 0 else W - a if e == 1 else rr.randrange(W); y = 0 if e == 2 else H - b if e == 3 else rr.randrange(H); k[max(0, y):y + b, max(0, x):x + a] = True
        if rr.random() < .7: out = np.where(k[..., None], R2[np.clip(np.round(v + 4), 0, 8).astype(int)], out)
    A = np.full((H, W, 1), 255, np.uint8) if al is None else (al * 255).astype(np.uint8)[..., None]
    return np.concatenate([out.astype(np.uint8), A], 2)

def led(c, W, H, rr):
    b = hx(c); im = np.tile(b, (H, W, 1)); m = min(W, H)
    if m >= 3: im[1:-1, 1:-1] = b + (255 - b) * .62; im[0, 0] = im[-1, -1] = im[0, -1] = im[-1, 0] = b * .78
    elif max(W, H) >= 3:
        n = max(W, H); g = n // 3; sl = slice(g, n - g); f = b + (255 - b) * .55
        if W >= H: im[:, sl] = f
        else: im[sl, :] = f
    return np.concatenate([np.clip(im, 0, 255), np.full((H, W, 1), 255.)], 2).astype(np.uint8)
def plasma(c, W, H, rr):
    """Liquide lumineux : tirets horizontaux de cinq tons, éclats clairs."""
    b = hx(c); T = [b * .42 + np.array((10, 6, 30)), b * .62 + np.array((6, 4, 18)), b * .84, b, b + (255 - b) * .5, b + (255 - b) * .85]; im = np.zeros((H, W, 3))
    big = W > 14
    for y in range(H):
        x = 0; t = y / max(1, H - 1)
        while x < W: L = rr.randrange(3, 9) if big else rr.randrange(2, 6); im[y, x:x + L] = T[rr.choice((1, 2, 2, 3, 3, 3, 4) if t < .4 else (1, 1, 2, 2, 3, 3) if t < .75 else (0, 1, 1, 2, 2, 3))]; x += L
    for _ in range(max(1, W * H // 70)): im[rr.randrange(H), rr.randrange(W)] = T[5]
    if min(W, H) >= 5: im[:, 0] = im[:, 0] * .4 + T[4] * .6; im[:, -1] = im[:, -1] * .5 + T[0] * .5
    return np.concatenate([np.clip(im, 0, 255), np.full((H, W, 1), 255.)], 2).astype(np.uint8)

# ================================================================ décalques dessinés à la taille de la face
def fan(W, H, blades, base, hub):
    im = np.zeros((H, W, 4), np.uint8); im[..., 3] = 255; B, S, U = RAMP[base], RAMP["steel"], RAMP[hub]; Y, X = np.mgrid[0:H, 0:W]; cx, cy = (W - 1) / 2, (H - 1) / 2; r = np.hypot((X - cx) / (W / 2), (Y - cy) / (H / 2)); t = np.arctan2(Y - cy, X - cx)
    im[..., :3] = B[4]; im[0, :, :3] = B[6]; im[-1, :, :3] = B[2]; k = r < .98; im[k, :3] = S[6]; im[k & (Y > cy), :3] = S[3]; k = r < .84; im[k, :3] = B[0]; n = max(4, min(blades, 6 if W < 16 else 8 if W < 24 else 11)); p = ((t + r * .9) / (2 * math.pi) * n) % 1
    im[k & (p < .55), :3] = S[4]; im[k & (p < .22), :3] = S[6]; k = r < .30; im[k, :3] = U[4]; im[k & (Y < cy), :3] = U[6]; im[r < .1, :3] = U[8]; return im
def dial(W, H, acc):
    im = np.zeros((H, W, 4), np.uint8); im[..., 3] = 255; Y, X = np.mgrid[0:H, 0:W]; cx, cy = (W - 1) / 2, (H - 1) / 2; r = np.hypot((X - cx) / (W / 2), (Y - cy) / (H / 2)); C, P = RAMP["char"], RAMP["white"]
    im[..., :3] = C[4]; im[r < 1, :3] = C[6]; im[r < .8, :3] = P[6]; im[(r < .8) & (Y > cy + H * .12), :3] = P[4]; n = int(max(W, H) * .4)
    for q in range(n): x, y = int(round(cx + q * .75)), int(round(cy - q * .75)); im[max(0, y), min(W - 1, x), :3] = RAMP["red"][5]
    im[int(cy), int(cx), :3] = C[2]; return im
def keys(W, H, seed, colored=.3, base="char"):
    rr = random.Random(seed); B = RAMP[base]; im = np.zeros((H, W, 4), np.uint8); im[..., 3] = 255; im[..., :3] = B[1]; p = 3 if min(W, H) >= 6 else 2; ox, oy = (W % p + 1) // 2, (H % p + 1) // 2
    for y in range(oy, H - p + 2, p):
        for x in range(ox, W - p + 2, p):
            q = rr.random(); c = hx(rr.choice(list(GLOWC.values()))) if q < colored * .5 else RAMP["white"][6] if q < colored else B[6]; im[y:y + p - 1, x:x + p - 1, :3] = c
            if p > 2: im[y + p - 2, x:x + p - 1, :3] = np.array(c, float) * .72
    return im
def textplate(W, H, s, fg, bg, stripe=None, d=1):
    """Plaque et texte au pixel ; d : nombre de fois où la face a été raffinée pour que le mot entre."""
    B = RAMP.get(bg); im = np.zeros((H, W, 4), np.uint8); im[..., 3] = 255; im[..., :3] = B[4] if B is not None else hx(bg)
    if B is not None and H > 10: im[:H // 2 - 1, :, :3] = B[5]
    t = pixtext(s); f = max(1, min((W - 2) // t.shape[1], (H - 1) // t.shape[0])); t = np.repeat(np.repeat(t, f, 0), f, 1); hh, w = t.shape; w = min(w, W); hh = min(hh, H); x = (W - w) // 2 + (2 if stripe and W - w > 6 else 0); y = (H - hh) // 2; F = hx(fg)
    sub = im[y:y + hh, x:x + w]; tt = t[:hh, :w][:sub.shape[0], :sub.shape[1]]; sub[tt, :3] = F; low = tt.copy(); low[:int(sub.shape[0] * .66)] = False; sub[low, :3] = F * .82
    if stripe: im[:, :max(1, W // 24 + 1), :3] = RAMP[stripe][5]
    return im
