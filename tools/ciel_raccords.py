"""Raccorde les six faces du ciel de l'espace (textures/sky/space_*.png) : la nébuleuse changeait de teinte d'un coup aux arêtes du cube.
De part et d'autre de chaque arête, l'écart des basses fréquences est réparti sur les deux faces et s'efface en s'éloignant ; les étoiles ne bougent pas.
python3 tools/ciel_raccords.py"""
import os
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, median_filter, gaussian_filter1d
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "rebirth", "textures", "sky", "space_%s.png")
A = {'px': ((1, 0, 0), (0, 0, -1), (0, -1, 0)), 'nx': ((-1, 0, 0), (0, 0, 1), (0, -1, 0)), 'py': ((0, 1, 0), (1, 0, 0), (0, 0, 1)), 'ny': ((0, -1, 0), (1, 0, 0), (0, 0, -1)), 'pz': ((0, 0, 1), (1, 0, 0), (0, -1, 0)), 'nz': ((0, 0, -1), (-1, 0, 0), (0, -1, 0))}
T = {k: np.asarray(Image.open(D % k).convert("RGB")).astype(np.float32) for k in A}; N = T["px"].shape[0]; c = (np.arange(N) + .5) / N * 2 - 1
FOND = {k: np.minimum(t, np.median(t, axis=(0, 1))) for k, t in T.items()}   # le noir du ciel ne descend jamais plus bas qu'avant
def basses(t): return np.stack([gaussian_filter(median_filter(t[..., i], 9), 9, mode="nearest") for i in range(3)], -1)
def bord(f, g):
    """Points de la face f le long de son arête avec g, dans le sens de l'axe commun."""
    n, u, v = (np.array(q) for q in A[f]); m = np.array(A[g][0]); ax = np.abs(np.cross(n, m)); s = np.arange(N)
    if m @ u: i = N - 1 if m @ u > 0 else 0; o = s if ax @ v > 0 else s[::-1]; return "col", i, o
    i = N - 1 if m @ v > 0 else 0; o = s if ax @ u > 0 else s[::-1]; return "lig", i, o
for passe in range(3):
    B = {k: basses(t) for k, t in T.items()}; add = {k: np.zeros_like(t) for k, t in T.items()}; pire = 0; L = 340
    for f in A:
        for g in A:
            if A[f][0] == A[g][0] or np.array(A[f][0]) @ np.array(A[g][0]): continue
            a, b = bord(f, g), bord(g, f); q = lambda k, z: B[k][z[2], z[1]] if z[0] == "col" else B[k][z[1], z[2]]
            d = gaussian_filter1d((q(g, b) - q(f, a)) / 2, 5, axis=0, mode="nearest"); pire = max(pire, np.abs(d).max() * 2); r = np.arange(N) if a[1] == 0 else np.arange(N)[::-1]; w = np.clip(1 - r / L, 0, 1) ** 2 * (3 - 2 * np.clip(1 - r / L, 0, 1))
            e = np.empty_like(d); e[a[2]] = d
            add[f] += (e[:, None] * w[None, :, None]) if a[0] == "col" else (w[:, None, None] * e[None])
    print("écart au pire :", round(float(pire), 1))
    for k in T: T[k] = np.clip(np.maximum(T[k] + add[k], FOND[k]), 0, 255)
for k, t in T.items(): Image.fromarray(np.round(t).astype(np.uint8)).save(D % k)
