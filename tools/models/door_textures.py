"""Textures des portes pressurisées (5 styles) — python3 door_textures.py [--write]"""
import sys
from texlib import *

def build():
    T = {}
    # Coursive : acier clair peint, joint horizontal, rivets discrets
    T["door_panel_coursive"] = face_tex(Mat(RAMPS["steel_cool"], "painted", wear=0.12, under=RAMPS["dark_metal"]),
        [("panel", dict(rect=(1, 1, -1, -1), inset=False, screws=False))], seed=11)
    # Service : lames horizontales sombres
    T["door_panel_service"] = face_tex(Mat(RAMPS["gunmetal"], "metal", seams=False),
        [("vent", dict(rect=(0, 0, 16, 16), dir="h", step=4))], seed=12)
    # Sécurité : blindage boulonné
    T["door_panel_securite"] = face_tex(Mat(RAMPS["dark_metal"], "metal"),
        [("panel", dict(rect=(1, 1, -1, -1), inset=True, screws=True))], seed=13)
    # Médical : plastique blanc, panneau en creux
    T["door_panel_medical"] = face_tex(Mat(RAMPS["white_plastic"], "plastic"),
        [("panel", dict(rect=(2, 1, -2, -1), inset=True, screws=False))], seed=14)
    # Hangar : tôle orange usée, renforts
    T["door_panel_hangar"] = face_tex(Mat(RAMPS["orange_paint"], "painted", wear=0.35, under=RAMPS["dark_metal"]),
        [("panel", dict(rect=(0, 0, 16, 8), inset=False, screws=True)), ("panel", dict(rect=(0, 8, 16, 8), inset=False, screws=True))], seed=15)
    # Cadres
    T["door_frame_light"] = face_tex(Mat(RAMPS["steel_cool"], "metal"), [("screws", dict(rect=(1, 1, -1, -1)))], seed=21)
    T["door_frame_heavy"] = face_tex(Mat(RAMPS["gunmetal"], "metal"),
        [("hazard", dict(rect=(0, 0, 16, 4), a=RAMPS["hazard_yellow"], b=RAMPS["dark_metal"], period=8, worn=True)),
         ("screws", dict(rect=(1, 5, -1, -1)))], seed=22)
    T["door_frame_white"] = face_tex(Mat(RAMPS["ivory"], "plastic"), [], seed=23)
    T["door_frame_dark"] = face_tex(Mat(RAMPS["dark_metal"], "metal"), [("screws", dict(rect=(1, 1, -1, -1)))], seed=24)
    # Pièces
    T["door_seal"] = face_tex(Mat(RAMPS["rubber"], "rubber"), [], seed=31)
    T["door_stripe_blue"] = face_tex(Mat(RAMPS["blue_paint"], "painted", wear=0.1, under=RAMPS["steel_cool"]), [], seed=32)
    T["door_stripe_teal"] = face_tex(Mat(RAMPS["teal_paint"], "plastic"), [], seed=33)
    T["door_stripe_red"] = face_tex(Mat(RAMPS["red_paint"], "painted", wear=0.2, under=RAMPS["dark_metal"]), [], seed=34)
    T["door_hazard"] = face_tex(Mat(RAMPS["dark_metal"], "metal", seams=False),
        [("hazard", dict(rect=(0, 0, 16, 16), a=RAMPS["hazard_yellow"], b=RAMPS["dark_metal"], period=8, worn=True))], seed=35)
    T["door_glass"] = face_tex(Mat(ramp("#2a4f63"), "glass", alpha=255), [], seed=36)
    T["door_handle"] = face_tex(Mat(RAMPS["hazard_yellow"], "painted", wear=0.2, under=RAMPS["dark_metal"]), [], seed=37)
    return T

if __name__ == "__main__":
    T = build()
    preview(list(T.values()), "/tmp/work/tex/doors.png", scale=6)
    if "--write" in sys.argv:
        for k, v in T.items(): save(v, k)
