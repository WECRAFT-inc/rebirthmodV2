"""Même résultat que buildkit, en travaillant sur la seule fenêtre du bloc et non sur toute la grille : à charger avant les familles de formes."""
import numpy as np
import buildkit.assets as BA
def _bloc_taille(T, c, s, rng, faces=11, haut=1.):
    """Bloc à facettes : intersection de demi-espaces."""
    V = []
    for _ in range(faces): v = rng.normal(size=3) * (1, .8, 1); v /= np.linalg.norm(v); V.append((v, s * rng.uniform(.62, .95)))
    m = 10.; c = np.asarray(c, float); R = np.array([s * 1.25 + m, (s * 1.25 + m) * 1.19 * haut, s * 1.25 + m]); lo = np.clip(np.floor(c - R - T.lo).astype(int), 0, T.D.shape); hi = np.clip(np.ceil(c + R - T.lo).astype(int) + 1, 0, T.D.shape)
    if (hi <= lo).any(): return
    x, y, z = (np.arange(a, b, dtype=np.float32) + o - q for a, b, o, q in zip(lo, hi, T.lo, c)); x, y, z = x[:, None, None], y[None, :, None] / np.float32(haut), z[None, None, :]
    d = np.sqrt(x * x + y * y / 1.4 + z * z) - s * 1.25
    for v, e in V: np.maximum(d, x * np.float32(v[0]) + y * np.float32(v[1]) + z * np.float32(v[2]) - np.float32(e), out=d)
    w = tuple(slice(a, b) for a, b in zip(lo, hi)); T.D[w] = np.minimum(T.D[w], d)
BA._bloc_taille = _bloc_taille
_fils = BA.fils
def fils(b, n, longueur, blocs, *a, **k):
    """Sans matière, pas de fil : un monde sec n'a rien qui pende."""
    if blocs: _fils(b, n, longueur, blocs, *a, **k)
BA.fils = fils
