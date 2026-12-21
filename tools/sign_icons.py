"""Pictogrammes des panneaux de bord (blanc sur transparent, teintés en jeu) : atlas 4×4 de cases de 64 px.
python3 tools/sign_icons.py  →  assets/rebirth/textures/gui/sign_icons.png
Ordre = SignData.ICONS."""
import math, os, sys
import cairocffi as cairo
sys.path.insert(0, os.path.dirname(__file__))
from meridian_logo import draw as logo

N, C = 4, 64
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/rebirth/textures/gui/sign_icons.png")

def cell(ctx, i):
    ctx.save(); ctx.translate((i % N) * C, (i // N) * C)

def poly(ctx, pts):
    ctx.move_to(*pts[0])
    for p in pts[1:]: ctx.line_to(*p)
    ctx.close_path()

def icons(ctx):
    W = (1, 1, 1, 1)
    def go(i, f):
        cell(ctx, i); ctx.set_source_rgba(*W); ctx.set_line_width(5); ctx.set_line_cap(cairo.LINE_CAP_ROUND); ctx.set_line_join(cairo.LINE_JOIN_ROUND)
        f(); ctx.restore()
    # 0 logo du Meridian
    def i0():
        ctx.save(); ctx.translate(2, 2); s = cairo.ImageSurface(cairo.FORMAT_ARGB32, 60, 60); c2 = cairo.Context(s); logo(c2, 60)
        ctx.set_source_surface(s, 0, 0); ctx.paint(); ctx.restore()
    go(0, i0)
    # 1 flèche (vers la droite)
    go(1, lambda: (poly(ctx, [(8, 26), (34, 26), (34, 12), (56, 32), (34, 52), (34, 38), (8, 38)]), ctx.fill()))
    # 2 médical
    go(2, lambda: (poly(ctx, [(24, 8), (40, 8), (40, 24), (56, 24), (56, 40), (40, 40), (40, 56), (24, 56), (24, 40), (8, 40), (8, 24), (24, 24)]), ctx.fill()))
    # 3 ingénierie : engrenage
    def i3():
        for k in range(8):
            a = k * math.pi / 4
            ctx.save(); ctx.translate(32, 32); ctx.rotate(a); ctx.rectangle(-5, -27, 10, 12); ctx.fill(); ctx.restore()
        ctx.arc(32, 32, 18, 0, 2 * math.pi); ctx.fill()
        ctx.set_operator(cairo.OPERATOR_CLEAR); ctx.arc(32, 32, 8, 0, 2 * math.pi); ctx.fill(); ctx.set_operator(cairo.OPERATOR_OVER)
    go(3, i3)
    # 4 passerelle : étoile à 4 branches dans un cercle
    def i4():
        ctx.arc(32, 32, 26, 0, 2 * math.pi); ctx.stroke()
        poly(ctx, [(32, 10), (37, 27), (54, 32), (37, 37), (32, 54), (27, 37), (10, 32), (27, 27)]); ctx.fill()
    go(4, i4)
    # 5 danger
    def i5():
        poly(ctx, [(32, 6), (60, 56), (4, 56)]); ctx.fill()
        ctx.set_operator(cairo.OPERATOR_CLEAR)
        ctx.rectangle(29, 22, 6, 18); ctx.fill(); ctx.arc(32, 47, 3.6, 0, 2 * math.pi); ctx.fill()
        ctx.set_operator(cairo.OPERATOR_OVER)
    go(5, i5)
    # 6 sas : porte ronde et volant
    def i6():
        ctx.arc(32, 32, 26, 0, 2 * math.pi); ctx.stroke()
        ctx.arc(32, 32, 10, 0, 2 * math.pi); ctx.stroke()
        for k in range(4):
            a = k * math.pi / 2 + math.pi / 4
            ctx.move_to(32 + 10 * math.cos(a), 32 + 10 * math.sin(a)); ctx.line_to(32 + 20 * math.cos(a), 32 + 20 * math.sin(a)); ctx.stroke()
    go(6, i6)
    # 7 oxygène : O₂
    def i7():
        ctx.set_line_width(6); ctx.arc(26, 30, 16, 0, 2 * math.pi); ctx.stroke()
        ctx.set_line_width(4.5)
        ctx.move_to(44, 42); ctx.curve_to(44, 34, 58, 34, 56, 42); ctx.line_to(44, 56); ctx.line_to(57, 56); ctx.stroke()
    go(7, i7)
    # 8 énergie : éclair
    go(8, lambda: (poly(ctx, [(36, 4), (14, 36), (30, 36), (24, 60), (50, 24), (34, 24), (42, 4)]), ctx.fill()))
    # 9 quartiers : lit
    def i9():
        ctx.rectangle(6, 32, 52, 12); ctx.fill(); ctx.rectangle(6, 18, 6, 36); ctx.fill(); ctx.rectangle(52, 40, 6, 14); ctx.fill()
        ctx.arc(22, 26, 6, 0, 2 * math.pi); ctx.fill(); ctx.rectangle(30, 22, 24, 9); ctx.fill()
    go(9, i9)
    # 10 restauration : fourchette et couteau
    def i10():
        ctx.set_line_width(5)
        for x in (14, 22, 30): ctx.move_to(x, 8); ctx.line_to(x, 24); ctx.stroke()
        ctx.move_to(14, 24); ctx.curve_to(14, 32, 30, 32, 30, 24); ctx.stroke()
        ctx.move_to(22, 30); ctx.line_to(22, 58); ctx.stroke()
        poly(ctx, [(42, 8), (52, 8), (52, 34), (47, 34), (47, 58), (42, 58)]); ctx.fill()
    go(10, i10)
    # 11 laboratoire : fiole
    def i11():
        poly(ctx, [(25, 6), (39, 6), (39, 24), (56, 54), (52, 60), (12, 60), (8, 54), (25, 24)]); ctx.fill()
        ctx.set_operator(cairo.OPERATOR_CLEAR); poly(ctx, [(29, 10), (35, 10), (35, 26), (44, 40), (20, 40), (29, 26)]); ctx.fill(); ctx.set_operator(cairo.OPERATOR_OVER)
    go(11, i11)
    # 12 sécurité : écu
    def i12():
        ctx.move_to(32, 4); ctx.line_to(56, 12); ctx.curve_to(56, 38, 46, 52, 32, 60); ctx.curve_to(18, 52, 8, 38, 8, 12); ctx.close_path(); ctx.fill()
        ctx.set_operator(cairo.OPERATOR_CLEAR); ctx.set_line_width(5); ctx.move_to(20, 32); ctx.line_to(29, 41); ctx.line_to(45, 23); ctx.stroke(); ctx.set_operator(cairo.OPERATOR_OVER)
    go(12, i12)
    # 13 cargo : caisse
    def i13():
        ctx.rectangle(8, 14, 48, 40); ctx.stroke()
        ctx.move_to(8, 26); ctx.line_to(56, 26); ctx.stroke(); ctx.move_to(32, 14); ctx.line_to(32, 26); ctx.stroke()
        ctx.move_to(18, 36); ctx.line_to(46, 44); ctx.stroke()
    go(13, i13)
    # 14 sortie : porte et flèche
    def i14():
        ctx.rectangle(8, 6, 26, 52); ctx.stroke()
        poly(ctx, [(26, 28), (44, 28), (44, 18), (60, 32), (44, 46), (44, 36), (26, 36)]); ctx.fill()
    go(14, i14)
    # 15 incendie : flamme
    def i15():
        ctx.move_to(32, 4); ctx.curve_to(44, 20, 56, 30, 50, 46); ctx.curve_to(46, 58, 38, 60, 32, 60)
        ctx.curve_to(22, 60, 12, 54, 12, 42); ctx.curve_to(12, 30, 22, 26, 24, 14); ctx.curve_to(30, 22, 30, 28, 28, 34)
        ctx.curve_to(34, 30, 36, 18, 32, 4); ctx.close_path(); ctx.fill()
    go(15, i15)

if __name__ == "__main__":
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, N * C, N * C)
    icons(cairo.Context(s))
    s.write_to_png(OUT)
