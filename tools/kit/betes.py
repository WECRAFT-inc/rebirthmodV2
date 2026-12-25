"""Formes de vie des mondes : quarante-six corps, un par espèce, montés en caissons et peints mèche à mèche (voir vivant.py).
python3 tools/kit/betes.py [id,id…] : écrit giant/bete_*.rbm, textures/giant/bete.png et des aperçus dans /tmp/kit.
Avant vers +z, sol à y = 0, seize pixels par bloc. Chaque groupe dit son rôle au rendu : speed = rôle, bob = amplitude, pulse = phase."""
import os, sys
from vivant import *
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "mondes"))
import donnees2; from donnees import F
ESP = {}
def espece(f): ESP[f.__name__] = f; return f
for f_ in ("betes_marcheurs.py", "betes_legers.py", "betes_ailes.py", "betes_eaux.py", "betes_carapaces.py", "betes_hauts.py", "betes_neuves.py", "betes_alpha.py"):
    if os.path.exists(os.path.join(HERE, f_)): exec(compile(open(os.path.join(HERE, f_)).read(), f_, "exec"))
SOL = ("raie", "meduse", "poisson", "guepe")                    # flottent : pas d'ombre de sol cuite dessous
def finesse(taille): return min(2.4, max(1.3, 1.6 * taille ** .55))
def construire(f):
    m = Vivant("bete_" + f["id"], 1 + sum(map(ord, f["id"])) % 97); m.D = finesse(f["taille"]); ESP[f["id"]](m); m.bake(6, -99 if f["corps"] in SOL else 0, .85); return m
if __name__ == "__main__":
    only = sys.argv[1].split(",") if len(sys.argv) > 1 else None; AT.reset(2048, 1280); os.makedirs("/tmp/kit", exist_ok=True); M_ = []
    for f in F:
        if only and f["id"] not in only or f["id"] not in ESP: continue
        m = construire(f); n = len(m.a) if only else m.rbm(); lo, hi = m.bounds(); print(f["id"], n, "faces", len(m.groups), "groupes", [round(float(v), 1) for v in hi - lo], "sol", round(float(lo[1]), 1)); assert len(m.groups) < 256; M_.append(m)
    if not only: AT.im.save(os.path.join(ROOT, "textures", "giant", "bete.png"))
    print("atlas", AT.cur)
    if only: tile([v for m in M_ for v in (m.render(36, 16, 900), m.render(-128, 22, 900))], "/tmp/kit/betes_vue.png", 2)
    else: tile([m.render(38, 16, 520) for m in M_], "/tmp/kit/betes.png", 7)
