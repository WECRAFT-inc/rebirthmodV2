# -*- coding: utf-8 -*-
"""Sons des salles : interrupteur à cadre (course, fermeture, ouverture) et arcs électriques. Tout est synthétisé ici."""
import os, subprocess, wave
import numpy as np
SR = 44100; OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth", "sounds", "salle"); os.makedirs(OUT, exist_ok=True)
R = np.random.default_rng(7)
def t(d): return np.arange(int(SR * d)) / SR
def bruit(n): return R.standard_normal(n)
def filtre(x, lo, hi):
    F = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); F *= 1 / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4); return np.fft.irfft(F, len(x))
def modes(d, L, amorti):
    """Métal frappé : partiels inharmoniques qui s'éteignent chacun à sa vitesse."""
    x = t(d); return sum(a * np.sin(2 * np.pi * f * x + p) * np.exp(-x * amorti * (1 + f / 1500)) for f, a, p in L)
def choc(d=.8, base=92, dur=1.):
    x = t(d); L = [(base * q, a, i) for i, (q, a) in enumerate(((1, 1), (1.63, .8), (2.41, .6), (3.77, .5), (5.2, .4), (7.9, .3), (11.3, .22), (16.1, .15)))]
    y = modes(d, L, 7 / dur) + .9 * filtre(bruit(len(x)), 60, 900) * np.exp(-x * 42) + .5 * filtre(bruit(len(x)), 1500, 7000) * np.exp(-x * 90); return y
def arc(d, graine, dens=60):
    r = np.random.default_rng(graine); x = t(d); y = np.zeros(len(x)); k = r.uniform(0, d * .8, int(dens * d))
    for a in k:
        i = int(a * SR); n = r.integers(60, 700); j = min(len(y), i + n); y[i:j] += r.standard_normal(j - i) * np.exp(-np.arange(j - i) / (n * .22)) * r.uniform(.3, 1)
    s = np.sign(np.sin(2 * np.pi * 100 * x)) * filtre(bruit(len(x)), 900, 6000) * .35                                             # ronflement haché à cent hertz
    return filtre(y, 500, 9000) * 1.3 + s * np.exp(-x * 3 / d)
def ecrire(nom, y, vol=.9):
    y = y - y.mean(); n = int(SR * .012); y[-n:] *= np.linspace(1, 0, n); y = y / np.abs(y).max() * vol; w = f"/tmp/{nom}.wav"
    with wave.open(w, "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((y * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", w, "-c:a", "libvorbis", "-q:a", "4", os.path.join(OUT, nom + ".ogg")], check=True)
def poser(d, *L):
    y = np.zeros(int(SR * d))
    for a, q in L: i = int(a * SR); j = min(len(y), i + len(q)); y[i:j] += q[:j - i]
    return y
ecrire("lame_ferme", poser(1.1, (0, choc(.5, 150, .5) * .35), (.07, choc(1., 78, 1.25)), (.075, arc(.32, 3, 130) * .8), (.16, choc(.5, 210, .5) * .22)))
ecrire("lame_ouvre", poser(1.0, (0, arc(.42, 5, 150) * .7), (.02, choc(.7, 118, .8) * .8), (.30, choc(.6, 96, .9) * .75), (.36, choc(.4, 260, .5) * .2)))
x = t(.55); grince = np.sin(2 * np.pi * np.cumsum(210 + 60 * np.sin(2 * np.pi * 3.1 * x) + 14 * bruit(len(x))) / SR) * (.4 + .6 * (np.sin(2 * np.pi * 23 * x) > .2)); ecrire("lame_course", filtre(grince, 150, 2600) * np.sin(np.pi * x / .55) + .2 * filtre(bruit(len(x)), 80, 500) * np.sin(np.pi * x / .55), .5)
for i, (d, g, k) in enumerate(((.28, 11, 90), (.42, 12, 70), (.6, 13, 80))): ecrire(f"arc{i + 1}", arc(d, g, k), .8)
print(len(os.listdir(OUT)), "sons")
