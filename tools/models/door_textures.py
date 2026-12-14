"""Textures des portes pressurisées, repeintes de zéro en 32×32 (une tuile par bloc, raccord sans couture).
Chaque style a son caractère : coursive (acier clair brossé, caisson en relief), médical (plastique blanc arrondi),
sécurité (acier sombre à croisillon boulonné), service (rideau à lames), hangar (tôles orange soudées et écaillées).
python3 door_textures.py [--sheet]"""
import os, sys
import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth", "textures", "block")
N = 32
rng = np.random.default_rng(7)


def hexc(h):
    h = h.lstrip("#"); return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], np.float32)


def base(col, noise=6, brushed=0.0):
    img = np.tile(hexc(col), (N, N, 1))
    img += rng.normal(0, noise * 0.35, (N, N, 1))
    if brushed:   # stries horizontales (acier brossé)
        img += (rng.normal(0, brushed, (N, 1, 1)) * np.ones((1, N, 1)))
    return img


def rect(img, x0, y0, x1, y1, col=None, add=None):
    if col is not None: img[y0:y1, x0:x1] = hexc(col) + rng.normal(0, 3, (y1 - y0, x1 - x0, 1))
    if add is not None: img[y0:y1, x0:x1] += add


def bevel(img, x0, y0, x1, y1, raised=True, k=26):
    k *= 1.5
    """Caisson en relief : arête claire en haut/à gauche, sombre en bas/à droite (inversé si creux)."""
    s = 1 if raised else -1
    img[y0, x0:x1] += s * k; img[y0:y1, x0] += s * k * 0.7
    img[y1 - 1, x0:x1] -= s * k; img[y0:y1, x1 - 1] -= s * k * 0.7


def rivet(img, x, y, dark="#1c2128"):
    img[y, x] += 40; img[y + 1, x + 1] = hexc(dark); img[y, x + 1] += 10; img[y + 1, x] -= 10


def seams(img, k=34):
    """Joints de tôle sur les bords : la tuile se répète en plaques jointives."""
    img[0, :] -= k; img[:, 0] -= k * 0.8; img[1, :] += k * 0.4; img[:, 1] += k * 0.3


def wear(img, under, amount=0.04, size=2):
    m = rng.random((N // size, N // size)) < amount
    m = np.kron(m, np.ones((size, size), bool))
    img[m] = hexc(under) + rng.normal(0, 4, (m.sum(), 3))


def save(img, name):
    a = np.clip(img, 0, 255).astype(np.uint8)
    Image.fromarray(a, "RGB").convert("RGBA").save(os.path.join(OUT, name + ".png"))
    return a


def coursive():
    img = base("#8f97a3", 4, 5)
    seams(img)
    rect(img, 4, 4, 28, 28, add=-6); bevel(img, 4, 4, 28, 28, True, 22)
    rect(img, 7, 7, 25, 25, add=-20); bevel(img, 7, 7, 25, 25, False, 18)
    for y in range(9, 24, 3): img[y, 9:23] += 7
    for x in (2, 29):
        for y in (2, 29): rivet(img, x, y)
    rect(img, 13, 14, 19, 18, "#5d6673"); bevel(img, 13, 14, 19, 18, True, 18)   # plaque de manœuvre
    return save(img, "door_panel_coursive")


def medical():
    img = base("#dfe3e8", 3)
    seams(img, 22)
    rect(img, 3, 3, 29, 29, add=6); bevel(img, 3, 3, 29, 29, True, 14)
    for (x, y) in ((3, 3), (28, 3), (3, 28), (28, 28)):   # coins arrondis
        img[y, x] = img[y, x] - 18
    rect(img, 3, 21, 29, 23, "#2fa59a"); img[21, 3:29] += 22
    rect(img, 6, 6, 26, 8, add=-8)
    return save(img, "door_panel_medical")


def securite():
    img = base("#2b3139", 5, 3)
    seams(img, 18)
    rect(img, 2, 2, 30, 30, add=4); bevel(img, 2, 2, 30, 30, True, 18)
    for i in range(3, 29):   # croisillon en X
        for d in (0, 1):
            img[i, min(31, i + d)] += 30; img[i, max(0, 31 - i - d)] += 30
        img[min(31, i + 2), i] -= 18
    rect(img, 12, 12, 20, 20, "#3a414b"); bevel(img, 12, 12, 20, 20, True, 24)
    for x in (4, 26):
        for y in (4, 26): rivet(img, x, y, "#111418")
    for x in (15,): rivet(img, x, 15, "#111418")
    rect(img, 2, 29, 30, 30, add=-20)
    return save(img, "door_panel_securite")


def service():
    img = base("#3a4049", 4, 4)
    for y in range(0, N, 4):   # lames du rideau
        img[y] += 26; img[y + 1] += 8; img[y + 3] -= 26
        for x in (6, 25): img[y + 1:y + 3, x] -= 14
    for x in range(0, N, 16): img[:, x] -= 10
    wear(img, "#59606b", 0.03, 1)
    return save(img, "door_panel_service")


def hangar():
    img = base("#d4701e", 6)
    seams(img, 40)
    img[16, :] -= 44; img[17, :] += 18   # joint soudé au milieu
    for x in range(2, N, 3): img[15, x] += 18; img[18, x] -= 12   # cordon de soudure
    for y in (4, 12, 20, 28):
        for x in (4, 27): rivet(img, x, y, "#3a2410")
    for y in range(3, 15, 2): img[y, 9:23] += (6 if y % 4 == 1 else -4)   # nervures embouties
    wear(img, "#4b4f55", 0.05, 2)
    img[28:32, :] -= 18 * np.linspace(0, 1, 4)[:, None, None]   # salissures en bas
    return save(img, "door_panel_hangar")


def frame(name, col, k=24, bolts=True):
    img = base(col, 5, 3)
    img[:, :3] += k * 0.6; img[:, 29:] -= k; img[:3, :] += k * 0.4
    rect(img, 6, 0, 26, 32, add=-8); img[:, 6] -= k * 0.8; img[:, 25] += k * 0.5
    if bolts:
        for y in (4, 20): rivet(img, 15, y)
    return save(img, name)


if __name__ == "__main__":
    outs = [coursive(), medical(), securite(), service(), hangar(),
            frame("door_frame_light", "#9aa1ab"), frame("door_frame_white", "#e4e2da", 16, False),
            frame("door_frame_heavy", "#2e333b", 22), frame("door_frame_dark", "#23272e", 18)]
    print(len(outs), "textures de porte écrites")
    if "--sheet" in sys.argv:
        sh = Image.new("RGB", (len(outs) * 130, 260), (40, 40, 50))
        for i, a in enumerate(outs):
            im = Image.fromarray(a).resize((64, 64), Image.NEAREST)
            sh.paste(Image.fromarray(a).resize((128, 128), Image.NEAREST), (i * 130, 0))
            for dx in (0, 64):
                for dy in (0, 64): sh.paste(im, (i * 130 + dx, 130 + dy))
        sh.save("/tmp/work/doortex_new.png")
