"""Textures du sas préfabriqué — python3 airlock_textures.py [--write]"""
import sys
from texlib import *

def build():
    T = {}
    T["airlock_hull"] = face_tex(Mat(RAMPS["steel_cool"], "painted", wear=0.18, under=RAMPS["dark_metal"]),
        [("panel", dict(rect=(0, 0, 16, 16), inset=False, screws=True))], seed=41)
    T["airlock_frame"] = face_tex(Mat(RAMPS["gunmetal"], "metal"),
        [("hazard", dict(rect=(0, 0, 16, 3), a=RAMPS["hazard_yellow"], b=RAMPS["dark_metal"], period=8, worn=True)),
         ("hazard", dict(rect=(0, 13, 16, 3), a=RAMPS["hazard_yellow"], b=RAMPS["dark_metal"], period=8, worn=True)),
         ("screws", dict(rect=(1, 4, -1, -4)))], seed=42)
    T["airlock_floor"] = face_tex(Mat(RAMPS["dark_metal"], "metal"),
        [("grill", dict(rect=(1, 1, 14, 14)))], seed=43)
    T["airlock_platform"] = face_tex(Mat(RAMPS["gunmetal"], "metal"),
        [("hazard", dict(rect=(0, 0, 16, 2), a=RAMPS["hazard_yellow"], b=RAMPS["dark_metal"], period=4, worn=True)),
         ("panel", dict(rect=(1, 3, 14, 12), inset=True, screws=True))], seed=44)
    # « airlock_light » : en jeu, le bandeau lumineux est dans un calque blanc à part (airlock_light_l.png) que l'ambiance de bord teinte
    T["airlock_light"] = face_tex(Mat(RAMPS["steel_cool"], "painted", wear=0.1, under=RAMPS["dark_metal"]),
        [("light", dict(rect=(2, 6, 12, 4), glow_ramp=RAMPS["cyan_glow"]))], seed=45)
    T["airlock_core"] = face_tex(Mat(RAMPS["gunmetal"], "metal"),
        [("screen", dict(rect=(3, 2, 10, 6), content="auto")),
         ("lights", dict(rect=(3, 10, 10, 1), step=2)),
         ("vent", dict(rect=(3, 12, 10, 3), dir="h", step=2))], seed=46)
    return T

if __name__ == "__main__":
    T = build()
    if "--write" in sys.argv:
        for k, v in T.items(): save(v, k)
    preview(list(T.values()), "/tmp/airlock_tex.png")
