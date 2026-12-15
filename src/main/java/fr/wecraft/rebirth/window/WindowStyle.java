package fr.wecraft.rebirth.window;

/**
 * Styles de fenêtres (autant que de portes) : cadre, teinte de la vitre, forme de l'ouverture, croisillons. Chacune a
 * son rideau de lamelles intégré, découpé à la forme de la vitre.
 */
public enum WindowStyle {
    SIMPLE("Simple", "door_frame", 0x8896CDE1, Shape.RECT, Grid.NONE, 2, 7),
    CROISILLON("À croisillons", "door_frame_light", 0x8896CDE1, Shape.RECT, Grid.CELLS, 2, 6),
    BANDEAU("Bandeau", "door_frame_dark", 0x8080B8D8, Shape.RECT, Grid.VERTICAL, 2, 6),
    HUBLOT("Hublot rond", "door_frame_heavy", 0x8896CDE1, Shape.ROUND, Grid.NONE, 3, 1),
    HEXAGONE("Hexagonale (observation)", "door_frame_white", 0x7090D0F0, Shape.HEX, Grid.RADIAL, 3, 1),
    OCTOGONE("Octogonale", "door_frame_heavy", 0x8090C8E0, Shape.OCTA, Grid.NONE, 3, 1),
    PASSERELLE("Passerelle", "door_frame_heavy", 0x7070A8D0, Shape.RECT, Grid.VERTICAL, 3, 6),
    BLINDEE("Blindée", "door_frame_heavy", 0x9070A0B8, Shape.RECT, Grid.CELLS, 4, 7),
    LABO("Laboratoire", "door_frame_white", 0x7AA8E8E0, Shape.RECT, Grid.NONE, 2, 7),
    SERRE("Serre", "door_frame_white", 0x70A8E0A0, Shape.RECT, Grid.FINE, 1, 6),
    OBSERVATION("Grande baie", "door_frame_dark", 0x608CC8E8, Shape.RECT, Grid.NONE, 1, 6),
    HANGAR("Industrielle", "door_frame_heavy", 0x8898B0B8, Shape.RECT, Grid.HORIZONTAL, 3, 6),
    QUARTIERS("Quartiers", "door_frame_light", 0x80C8D8E0, Shape.RECT, Grid.CROSS, 2, 3),
    MEURTRIERE("Meurtrière", "door_frame_heavy", 0x9080A0B0, Shape.SLIT, Grid.NONE, 3, 7),
    ALVEOLES("Alvéoles", "door_frame_white", 0x7090D0F0, Shape.RECT, Grid.HONEY, 2, 6);

    public enum Shape { RECT, ROUND, HEX, OCTA, SLIT }
    public enum Grid { NONE, CELLS, VERTICAL, HORIZONTAL, CROSS, FINE, RADIAL, HONEY }

    public final String label, frame;
    public final int tint, framepx;
    public final Shape shape;
    public final Grid grid;
    /** Tailles proposées : 1 petites (≤ 2×2), 2 moyennes, 4 grandes ; formes rondes/hexagonales : carrées seulement. */
    private final int sizes;

    WindowStyle(String label, String frame, int tint, Shape shape, Grid grid, int framepx, int sizes) {
        this.label = label; this.frame = frame; this.tint = tint; this.shape = shape; this.grid = grid; this.framepx = framepx; this.sizes = sizes;
    }

    static int cat(int w, int h) { return w <= 2 && h <= 2 ? 1 : w <= 6 ? 2 : 4; }

    public boolean fits(int w, int h) {
        if ((shape == Shape.ROUND || shape == Shape.HEX || shape == Shape.OCTA) && w != h) return false;
        if (shape == Shape.SLIT && w > 2) return false;
        return (sizes & cat(w, h)) != 0;
    }

    public static WindowStyle auto(int w, int h) {
        if (w == h && w <= 3) return HUBLOT;
        if (w >= 7) return OBSERVATION;
        return w * h <= 4 ? SIMPLE : CROISILLON;
    }

    public WindowStyle next(int w, int h, int dir) {
        WindowStyle[] v = values();
        for (int k = 1; k <= v.length; k++) {
            WindowStyle d = v[Math.floorMod(ordinal() + dir * k, v.length)];
            if (d.fits(w, h)) return d;
        }
        return this;
    }

    /** Demi-largeur de l'ouverture à la hauteur relative t (0..1, du bas vers le haut), en fraction de la demi-largeur. */
    public float rowExtent(float t) {
        float y = t * 2 - 1;
        return switch (shape) {
            case ROUND -> (float) Math.sqrt(Math.max(0, 1 - y * y));
            case HEX -> 1f - 0.5f * Math.abs(y);
            case OCTA -> Math.abs(y) > 0.7f ? 1f - (Math.abs(y) - 0.7f) : 1f;
            default -> 1f;
        };
    }
}
