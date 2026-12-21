"""Police du chat (rebirth:chat) : écussons de service (pastille colorée + symbole blanc) et écussons d'unité (forme +
motif), en glyphes superposables. python3 tools/chat_font.py
Ordre des symboles = fr.wecraft.rebirth.identity.ChatTags.DEPTS ; motifs d'unité = UniformPainter.ICONS."""
import math, os, sys, json
import cairocffi as cairo
sys.path.insert(0, os.path.dirname(__file__))
from meridian_logo import draw as logo

A = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/rebirth")
C = 64

def sheet(cols, rows):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, cols * C, rows * C)
    return s, cairo.Context(s)

def at(ctx, i, cols):
    ctx.save(); ctx.translate((i % cols) * C, (i // cols) * C)

def rrect(ctx, x, y, w, h, r):
    ctx.new_sub_path(); ctx.arc(x + w - r, y + r, r, -math.pi / 2, 0); ctx.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
    ctx.arc(x + r, y + h - r, r, math.pi / 2, math.pi); ctx.arc(x + r, y + r, r, math.pi, 3 * math.pi / 2); ctx.close_path()

def poly(ctx, pts):
    ctx.move_to(*pts[0])
    for p in pts[1:]: ctx.line_to(*p)
    ctx.close_path()

# 1. formes pleines : pastille de service, puis formes d'écusson d'unité (shield, circle, square, diamond)
s, ctx = sheet(5, 1)
ctx.set_source_rgba(1, 1, 1, 1)
at(ctx, 0, 5); rrect(ctx, 0, 0, 64, 64, 16); ctx.fill(); ctx.restore()
at(ctx, 1, 5); ctx.move_to(0, 0); ctx.line_to(64, 0); ctx.line_to(64, 30); ctx.curve_to(64, 50, 44, 60, 32, 64); ctx.curve_to(20, 60, 0, 50, 0, 30); ctx.close_path(); ctx.fill(); ctx.restore()
at(ctx, 2, 5); ctx.arc(32, 32, 32, 0, 2 * math.pi); ctx.fill(); ctx.restore()
at(ctx, 3, 5); rrect(ctx, 0, 0, 64, 64, 10); ctx.fill(); ctx.restore()
at(ctx, 4, 5); poly(ctx, [(32, 0), (64, 32), (32, 64), (0, 32)]); ctx.fill(); ctx.restore()
s.write_to_png(os.path.join(A, "textures/font/chat_shapes.png"))

# 2. symboles des services (blancs, centrés, marge 13 px)
SYM = []
def sym(f): SYM.append(f)
W = lambda: ctx.set_source_rgba(1, 1, 1, 1)
@sym
def commandement():
    t = cairo.ImageSurface(cairo.FORMAT_ARGB32, 46, 46); logo(cairo.Context(t), 46); ctx.set_source_surface(t, 9, 9); ctx.paint()
@sym
def passerelle(): poly(ctx, [(32, 10), (37, 27), (54, 32), (37, 37), (32, 54), (27, 37), (10, 32), (27, 27)]); ctx.fill()
@sym
def comms():
    ctx.set_line_width(5); ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.arc(32, 40, 4, 0, 2 * math.pi); ctx.fill()
    for r in (12, 21): ctx.arc(32, 40, r, -math.pi * 0.8, -math.pi * 0.2); ctx.stroke()
@sym
def ingenierie():
    for k in range(8):
        ctx.save(); ctx.translate(32, 32); ctx.rotate(k * math.pi / 4); ctx.rectangle(-4, -22, 8, 9); ctx.fill(); ctx.restore()
    ctx.arc(32, 32, 14, 0, 2 * math.pi); ctx.fill()
    ctx.set_operator(cairo.OPERATOR_CLEAR); ctx.arc(32, 32, 6, 0, 2 * math.pi); ctx.fill(); ctx.set_operator(cairo.OPERATOR_OVER)
@sym
def securite():
    ctx.move_to(32, 10); ctx.line_to(51, 16); ctx.curve_to(51, 36, 44, 48, 32, 55); ctx.curve_to(20, 48, 13, 36, 13, 16); ctx.close_path(); ctx.fill()
@sym
def justice():
    ctx.set_line_width(4); ctx.move_to(32, 12); ctx.line_to(32, 52); ctx.stroke(); ctx.move_to(14, 20); ctx.line_to(50, 20); ctx.stroke()
    ctx.rectangle(22, 50, 20, 4); ctx.fill()
    for x in (16, 48): ctx.move_to(x - 9, 36); ctx.line_to(x + 9, 36); ctx.line_to(x, 22); ctx.close_path(); ctx.fill()
@sym
def navettes(): poly(ctx, [(32, 9), (46, 46), (32, 39), (18, 46)]); ctx.fill(); ctx.rectangle(29, 44, 6, 10); ctx.fill()
@sym
def soute():
    ctx.set_line_width(4); ctx.rectangle(13, 17, 38, 32); ctx.stroke(); ctx.move_to(13, 27); ctx.line_to(51, 27); ctx.stroke()
@sym
def science():
    ctx.set_line_width(3.5)
    for a in (0, 60, 120):
        ctx.save(); ctx.translate(32, 32); ctx.rotate(math.radians(a)); ctx.scale(1, 0.38); ctx.arc(0, 0, 21, 0, 2 * math.pi); ctx.restore(); ctx.stroke()
    ctx.arc(32, 32, 4.5, 0, 2 * math.pi); ctx.fill()
@sym
def personnel():
    ctx.arc(32, 22, 9, 0, 2 * math.pi); ctx.fill(); ctx.move_to(14, 54); ctx.curve_to(14, 36, 50, 36, 50, 54); ctx.close_path(); ctx.fill()
@sym
def etat_major():
    for i, y in enumerate((14, 30)):
        poly(ctx, [(12, y + 12), (32, y), (52, y + 12), (52, y + 20), (32, y + 8), (12, y + 20)]); ctx.fill()
@sym
def defense():
    ctx.move_to(32, 10); ctx.line_to(51, 16); ctx.curve_to(51, 36, 44, 48, 32, 55); ctx.curve_to(20, 48, 13, 36, 13, 16); ctx.close_path(); ctx.fill()
    ctx.set_operator(cairo.OPERATOR_CLEAR); poly(ctx, [(32, 20), (35, 29), (44, 29), (37, 35), (40, 44), (32, 38), (24, 44), (27, 35), (20, 29), (29, 29)]); ctx.fill(); ctx.set_operator(cairo.OPERATOR_OVER)
@sym
def operations():
    ctx.arc(32, 32, 12, 0, 2 * math.pi); ctx.fill()
    ctx.set_line_width(4); ctx.save(); ctx.translate(32, 32); ctx.rotate(-0.45); ctx.scale(1, 0.32); ctx.arc(0, 0, 23, 0, 2 * math.pi); ctx.restore(); ctx.stroke()
@sym
def sante(): poly(ctx, [(26, 12), (38, 12), (38, 26), (52, 26), (52, 38), (38, 38), (38, 52), (26, 52), (26, 38), (12, 38), (12, 26), (26, 26)]); ctx.fill()
@sym
def secours():
    ctx.set_line_width(9); ctx.arc(32, 32, 16, 0, 2 * math.pi); ctx.stroke()
    ctx.set_operator(cairo.OPERATOR_CLEAR); ctx.set_line_width(4)
    for a in (45, 135, 225, 315):
        r = math.radians(a); ctx.move_to(32 + 11 * math.cos(r), 32 + 11 * math.sin(r)); ctx.line_to(32 + 22 * math.cos(r), 32 + 22 * math.sin(r)); ctx.stroke()
    ctx.set_operator(cairo.OPERATOR_OVER)
@sym
def agriculture():
    ctx.set_line_width(4); ctx.move_to(32, 54); ctx.line_to(32, 14); ctx.stroke()
    for y in (18, 28, 38):
        for sgn in (-1, 1):
            ctx.save(); ctx.translate(32 + sgn * 7, y); ctx.rotate(sgn * 0.6); ctx.scale(0.5, 1); ctx.arc(0, 0, 7, 0, 2 * math.pi); ctx.restore(); ctx.fill()
@sym
def extraction():
    ctx.set_line_width(5); ctx.set_line_cap(cairo.LINE_CAP_ROUND); ctx.move_to(18, 52); ctx.line_to(42, 24); ctx.stroke()
    ctx.move_to(22, 20); ctx.curve_to(34, 12, 48, 16, 54, 28); ctx.stroke()
@sym
def habitat():
    poly(ctx, [(32, 10), (54, 30), (48, 30), (48, 54), (16, 54), (16, 30), (10, 30)]); ctx.fill()
    ctx.set_operator(cairo.OPERATOR_CLEAR); ctx.rectangle(27, 38, 10, 16); ctx.fill(); ctx.set_operator(cairo.OPERATOR_OVER)
@sym
def education():
    poly(ctx, [(10, 18), (31, 22), (31, 52), (10, 48)]); ctx.fill(); poly(ctx, [(33, 22), (54, 18), (54, 48), (33, 52)]); ctx.fill()
@sym
def economie():
    for i, (x, y) in enumerate(((24, 38), (40, 30))):
        ctx.arc(x, y, 13, 0, 2 * math.pi); ctx.fill()
        ctx.set_operator(cairo.OPERATOR_CLEAR); ctx.set_line_width(2.5); ctx.arc(x, y, 8, 0, 2 * math.pi); ctx.stroke(); ctx.set_operator(cairo.OPERATOR_OVER)
@sym
def amenagement():
    ctx.set_line_width(4); ctx.arc(32, 32, 20, 0, 2 * math.pi); ctx.stroke()
    poly(ctx, [(32, 14), (37, 32), (32, 50), (27, 32)]); ctx.fill()
@sym
def releve():
    ctx.set_line_width(4); ctx.move_to(32, 54); ctx.line_to(32, 30); ctx.stroke()
    ctx.save(); ctx.translate(22, 26); ctx.rotate(-0.6); ctx.scale(1, 0.55); ctx.arc(0, 0, 11, 0, 2 * math.pi); ctx.restore(); ctx.fill()
    ctx.save(); ctx.translate(42, 22); ctx.rotate(0.6); ctx.scale(1, 0.55); ctx.arc(0, 0, 12, 0, 2 * math.pi); ctx.restore(); ctx.fill()
@sym
def autre(): ctx.arc(32, 32, 9, 0, 2 * math.pi); ctx.fill()

COLS = 8
rows = (len(SYM) + COLS - 1) // COLS
s, ctx = sheet(COLS, rows)
for i, f in enumerate(SYM):
    at(ctx, i, COLS); W(); f(); ctx.restore()
s.write_to_png(os.path.join(A, "textures/font/chat_symbols.png"))

# 3. motifs d'écusson d'unité (7×7 bits de UniformPainter), blancs, centrés
src = open(os.path.join(os.path.dirname(__file__), "..", "src/main/java/fr/wecraft/rebirth/client/uniform/UniformPainter.java")).read()
import re
bits = re.findall(r'"([01]{49})"', src[src.index("ICON_BITS"):])
s, ctx = sheet(8, 2)
for i, b in enumerate(bits):
    at(ctx, i, 8); W()
    for r in range(7):
        for c in range(7):
            if b[r * 7 + c] == "1": ctx.rectangle(14 + c * 5, 14 + r * 5, 5, 5)
    ctx.fill(); ctx.restore()
s.write_to_png(os.path.join(A, "textures/font/chat_patch_icons.png"))

def chars(start, n, cols):
    out, k = [], start
    for r in range((n + cols - 1) // cols):
        row = ""
        for c in range(cols):
            row += chr(k) if k < start + n else "\u0000"
            k += 1
        out.append(row)
    return out

font = {"providers": [
    {"type": "bitmap", "file": "rebirth:font/chat_shapes.png", "height": 9, "ascent": 8, "chars": chars(0xE100, 5, 5)},
    {"type": "bitmap", "file": "rebirth:font/chat_symbols.png", "height": 9, "ascent": 8, "chars": chars(0xE110, len(SYM), COLS)},
    {"type": "bitmap", "file": "rebirth:font/chat_patch_icons.png", "height": 9, "ascent": 8, "chars": chars(0xE140, len(bits), 8)},
    {"type": "space", "advances": {"\ue1f0": -10, "\ue1f1": 1, "\ue1f2": 2}},
    {"type": "reference", "id": "minecraft:default"}]}
os.makedirs(os.path.join(A, "textures/font"), exist_ok=True)
json.dump(font, open(os.path.join(A, "font/chat.json"), "w"), indent=1, ensure_ascii=True)
print(len(SYM), "symboles,", len(bits), "motifs")
