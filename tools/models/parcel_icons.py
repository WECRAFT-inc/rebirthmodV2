"""Icônes d'inventaire des points relais, du drone et de sa télécommande (32×32), tirées des modèles."""
import json, os, sys
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from giant_preview import to_j
from jrender import render
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "rebirth")
AT = Image.open(os.path.join(ROOT, "textures", "giant", "parcel.png")).convert("RGBA")
def icon(name, yaw, pitch):
    m = to_j(json.load(open(os.path.join(ROOT, "giant", name + ".json"))), 16)
    a, b = (np.asarray(render(m, {"rebirth:giant": AT}, yaw, pitch, 512, bg=c)).astype(int) for c in ((0, 0, 0), (255, 255, 255)))
    alpha = 255 - np.clip((b - a).max(axis=2), 0, 255)
    im = Image.fromarray(np.dstack([a, alpha]).astype(np.uint8), "RGBA")
    pre = Image.fromarray((np.asarray(im).astype(float) * np.dstack([alpha / 255] * 3 + [np.ones_like(alpha)])).astype(np.uint8), "RGBA").resize((32, 32), Image.BOX)
    p = np.asarray(pre).astype(float); al = p[..., 3:4]
    rgb = np.where(al > 0, p[..., :3] * 255 / np.maximum(al, 1), 0) * 1.12
    Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.where(al > 96, 255, 0)]).astype(np.uint8), "RGBA").save(os.path.join(ROOT, "textures", "item", name + ".png"))
icon("meridian_locker", 205, 20); icon("meridian_relay", 155, 20); icon("drone", 210, 38); icon("distress_beacon", 205, 14)
# télécommande : boîtier, écran, deux manches, antennes
im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im)
d.line([(9, 3), (11, 12)], fill=(28, 32, 38, 255), width=2); d.line([(23, 3), (21, 12)], fill=(28, 32, 38, 255), width=2); d.point([(9, 2), (23, 2)], fill=(242, 133, 29, 255))
d.rounded_rectangle([2, 11, 29, 27], 4, fill=(43, 49, 56, 255), outline=(20, 23, 27, 255)); d.line([(6, 12), (25, 12)], fill=(98, 108, 118, 255))
d.rectangle([11, 13, 20, 20], fill=(10, 18, 24, 255), outline=(82, 92, 101, 255)); d.line([(12, 19), (15, 16), (17, 18), (19, 15)], fill=(122, 242, 255, 255))
for x in (6, 25): d.ellipse([x - 3, 15, x + 3, 21], fill=(20, 23, 27, 255)); d.ellipse([x - 1, 16, x + 1, 18], fill=(190, 198, 205, 255)); d.point((x - 1, 16), fill=(255, 255, 255, 255))
d.rectangle([12, 23, 19, 24], fill=(242, 133, 29, 255)); d.point([(6, 24), (8, 24)], fill=(92, 245, 154, 255)); d.point([(24, 24), (26, 24)], fill=(255, 90, 77, 255))
im.save(os.path.join(ROOT, "textures", "item", "drone_remote.png"))
# marqueur de zone, découpeur d'ingénieur, plan de balise
im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im)
d.line([(6, 27), (19, 14)], fill=(24, 27, 32, 255), width=5); d.line([(7, 25), (18, 14)], fill=(92, 101, 110, 255), width=2); d.rectangle([5, 25, 8, 28], fill=(242, 133, 29, 255))
d.rectangle([17, 5, 27, 15], fill=(35, 40, 47, 255), outline=(20, 23, 27, 255)); d.rectangle([19, 7, 25, 13], outline=(242, 133, 29, 255)); d.point([(19, 7), (25, 7), (19, 13), (25, 13)], fill=(255, 232, 170, 255)); d.rectangle([21, 9, 23, 11], fill=(255, 192, 74, 255))
im.save(os.path.join(ROOT, "textures", "item", "zone_marker.png"))
im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im)
d.rounded_rectangle([3, 15, 17, 24], 2, fill=(242, 133, 29, 255), outline=(120, 60, 10, 255)); d.line([(4, 16), (16, 16)], fill=(255, 190, 110, 255)); d.rectangle([6, 24, 11, 29], fill=(29, 32, 36, 255)); d.rectangle([5, 18, 9, 21], fill=(35, 40, 47, 255)); d.point([(6, 19), (8, 19)], fill=(92, 245, 154, 255))
d.rectangle([17, 16, 23, 20], fill=(139, 148, 156, 255), outline=(60, 66, 73, 255)); d.rectangle([23, 17, 26, 19], fill=(60, 66, 73, 255)); d.line([(26, 18), (30, 18)], fill=(122, 242, 255, 255), width=2); d.point([(29, 15), (30, 21), (28, 22), (27, 14)], fill=(255, 230, 150, 255)); d.line([(12, 15), (14, 9), (20, 9)], fill=(29, 32, 36, 255), width=2)
im.save(os.path.join(ROOT, "textures", "item", "hull_cutter.png"))
im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im)
d.rectangle([5, 3, 26, 28], fill=(30, 74, 122, 255), outline=(16, 42, 74, 255))
for q in range(7, 27, 4): d.line([(q, 4), (q, 27)], fill=(42, 92, 145, 255)); d.line([(6, q), (25, q)], fill=(42, 92, 145, 255))
c = (220, 240, 255, 255); d.line([(16, 8), (16, 18)], fill=c); d.rectangle([14, 6, 18, 9], outline=c); d.rectangle([12, 16, 20, 20], outline=c); d.line([(13, 20), (9, 25)], fill=c); d.line([(19, 20), (23, 25)], fill=c); d.line([(16, 20), (16, 25)], fill=c)
im.save(os.path.join(ROOT, "textures", "item", "beacon_plan.png"))
