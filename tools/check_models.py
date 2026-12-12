#!/usr/bin/env python3
"""Vérifie les modèles JSON du mod avant la compilation : rotations autorisées par Minecraft (±22,5/45),
coordonnées dans [-16, 32], textures référencées présentes."""
import glob, json, os, sys
root = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets")
errors = []
for f in glob.glob(os.path.join(root, "rebirth", "models", "**", "*.json"), recursive=True):
    try:
        m = json.load(open(f))
    except Exception as e:
        errors.append(f"{f}: JSON illisible ({e})"); continue
    for e in m.get("elements", []):
        r = e.get("rotation")
        if r and r.get("angle") not in (-45, -22.5, 0, 22.5, 45):
            errors.append(f"{f}: rotation {r.get('angle')} interdite")
        for c in e.get("from", []) + e.get("to", []):
            if c < -16 or c > 32:
                errors.append(f"{f}: coordonnée {c} hors de [-16, 32]"); break
    for k, v in m.get("textures", {}).items():
        if isinstance(v, str) and v.startswith("rebirth:"):
            p = os.path.join(root, "rebirth", "textures", v.split(":", 1)[1] + ".png")
            if not os.path.exists(p): errors.append(f"{f}: texture manquante {v}")
for e in errors: print(e)
print(f"{len(errors)} erreur(s) dans les modèles")
sys.exit(1 if errors else 0)
