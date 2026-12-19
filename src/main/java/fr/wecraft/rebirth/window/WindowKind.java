package fr.wecraft.rebirth.window;

import javax.annotation.Nullable;

/**
 * Catalogue des fenêtres : chaque modèle a sa forme, sa taille (en blocs) et son décor (croisillons, rayons, alvéoles).
 * Un objet par modèle ; le tournevis ne change que la finition du cadre ({@link Finish}).
 */
public enum WindowKind {
    HUBLOT("hublot", "Hublot", Shape.ROUND, 1, 1, Deco.NONE),
    HUBLOT_2("hublot_2", "Hublot moyen", Shape.ROUND, 2, 2, Deco.NONE),
    OCULUS("oculus", "Oculus", Shape.ROUND, 3, 3, Deco.CROSS),
    OCULUS_5("oculus_5", "Grand oculus", Shape.ROUND, 5, 5, Deco.SPOKES),
    HEX_2("hex_2", "Fenêtre hexagonale", Shape.HEX, 2, 2, Deco.NONE),
    HEX_3("hex_3", "Baie hexagonale", Shape.HEX, 3, 3, Deco.SPOKES),
    HEX_5("hex_5", "Dôme hexagonal", Shape.HEX, 5, 5, Deco.SPOKES_RING),
    OCTA_2("octa_2", "Fenêtre octogonale", Shape.OCTA, 2, 2, Deco.NONE),
    OCTA_3("octa_3", "Baie octogonale", Shape.OCTA, 3, 3, Deco.CROSS),
    OCTA_4("octa_4", "Grande baie octogonale", Shape.OCTA, 4, 4, Deco.SPOKES),
    LOSANGE("losange", "Losange", Shape.DIAMOND, 2, 2, Deco.NONE),
    MEURTRIERE_2("meurtriere_2", "Meurtrière", Shape.PILL, 1, 2, Deco.NONE),
    MEURTRIERE_3("meurtriere_3", "Haute meurtrière", Shape.PILL, 1, 3, Deco.NONE),
    BANDEAU_3("bandeau_3", "Bandeau", Shape.PILL, 3, 1, Deco.NONE),
    BANDEAU_5("bandeau_5", "Long bandeau", Shape.PILL, 5, 1, Deco.MULLIONS),
    BANDEAU_8("bandeau_8", "Bandeau de coursive", Shape.ROUNDED, 8, 2, Deco.MULLIONS),
    ARCHE_2("arche_2", "Fenêtre en arche", Shape.ARCH, 2, 3, Deco.NONE),
    ARCHE_3("arche_3", "Grande arche", Shape.ARCH, 3, 4, Deco.CROSS),
    CABINE("cabine", "Fenêtre de cabine", Shape.ROUNDED, 2, 2, Deco.NONE),
    PANO_3("pano_3", "Panoramique", Shape.ROUNDED, 3, 2, Deco.MULLIONS),
    PANO_4("pano_4", "Grand panoramique", Shape.ROUNDED, 4, 3, Deco.MULLIONS),
    PANO_6("pano_6", "Baie de pont", Shape.ROUNDED, 6, 3, Deco.MULLIONS),
    BAIE_8("baie_8", "Baie d'observation", Shape.ROUNDED, 8, 4, Deco.MULLIONS),
    BAIE_10("baie_10", "Grande baie d'observation", Shape.ROUNDED, 10, 5, Deco.GRID),
    ALVEOLES("alveoles", "Verrière alvéolée", Shape.ROUNDED, 4, 3, Deco.HONEY),
    VERRIERE("verriere", "Verrière", Shape.RECT, 3, 3, Deco.GRID);

    public enum Shape { RECT, ROUNDED, ROUND, HEX, OCTA, DIAMOND, ARCH, PILL }
    public enum Deco { NONE, CROSS, MULLIONS, GRID, SPOKES, SPOKES_RING, HONEY }

    /** Finitions du cadre (le tournevis passe de l'une à l'autre). */
    public enum Finish {
        ACIER("Acier sombre", "door_frame_dark"), COQUE("Blanc coque", "door_frame_white"), GRIS("Gris acier", "door_frame"),
        LOURD("Blindage", "door_frame_heavy"), CLAIR("Gris clair", "door_frame_light");
        public final String label, texture;
        Finish(String label, String texture) { this.label = label; this.texture = texture; }
    }

    public final String id, label;
    public final Shape shape;
    public final int w, h;
    public final Deco deco;

    WindowKind(String id, String label, Shape shape, int w, int h, Deco deco) {
        this.id = id; this.label = label; this.shape = shape; this.w = w; this.h = h; this.deco = deco;
    }

    @Nullable
    public static WindowKind byId(String id) {
        for (WindowKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }

    /** Ancienne fenêtre (taille seule) : le modèle le plus proche. */
    public static WindowKind closest(int w, int h) {
        WindowKind best = CABINE; int bd = Integer.MAX_VALUE;
        for (WindowKind k : values()) {
            int d = Math.abs(k.w - w) * 4 + Math.abs(k.h - h) * 4 + (k.shape == Shape.ROUNDED ? 0 : 1);
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }
}
