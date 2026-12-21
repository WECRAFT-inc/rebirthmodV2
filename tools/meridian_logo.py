"""Logo du Meridian et de son administration : un globe coupé par son méridien, traversé par la flèche du vaisseau.
Blanc sur transparent (teinté en jeu). Usage : python3 tools/meridian_logo.py [sortie.png] [taille]"""
import math, sys
import cairocffi as cairo

def draw(ctx, S):
    c = S / 2
    R = S * 0.36
    cy = c + S * 0.07
    ctx.set_source_rgba(1, 1, 1, 1)
    # anneau du globe
    ctx.set_line_width(S * 0.06)
    ctx.arc(c, cy, R, 0, 2 * math.pi); ctx.stroke()
    # méridien (ellipse étroite) et équateur, dans le globe
    ctx.save()
    ctx.arc(c, cy, R, 0, 2 * math.pi); ctx.clip()
    ctx.set_line_width(S * 0.035)
    ctx.save(); ctx.translate(c, cy); ctx.scale(0.45, 1); ctx.arc(0, 0, R, 0, 2 * math.pi); ctx.restore(); ctx.stroke()
    ctx.set_line_width(S * 0.03)
    ctx.move_to(c - R, cy); ctx.line_to(c + R, cy); ctx.stroke()
    ctx.restore()
    # le vaisseau : une flèche effilée qui monte le long du méridien et perce le haut du globe
    def ship(g):
        ctx.move_to(c, S * 0.03 - g)
        ctx.line_to(c + S * 0.12 + g, S * 0.62 + g)
        ctx.line_to(c, S * 0.52 + g * 0.5)
        ctx.line_to(c - S * 0.12 - g, S * 0.62 + g)
        ctx.close_path()
    ctx.set_operator(cairo.OPERATOR_CLEAR); ship(S * 0.04); ctx.fill()
    ctx.set_operator(cairo.OPERATOR_OVER); ctx.set_source_rgba(1, 1, 1, 1); ship(0); ctx.fill()

if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "meridian_logo.png"
    S = int(sys.argv[2]) if len(sys.argv) > 2 else 256
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, S, S)
    ctx = cairo.Context(surf)
    draw(ctx, S)
    surf.write_to_png(out)
