package fr.wecraft.rebirth.airlock;

/** Section du sas : rectangle, octogone (angles coupés) ou voûte (plafond arrondi). */
public enum AirlockShape {
    BOX("Rectangulaire"), OCTO("Octogonale"), VAULT("Voûtée");

    public final String label;

    AirlockShape(String label) { this.label = label; }

    /** Vrai si la case (i, j) de la section intérieure (1..w, 1..h) est pleine (coque). */
    public boolean solid(int i, int j, int w, int h) {
        int a = i - 1, b = j - 1, a2 = w - i, b2 = h - j;
        switch (this) {
            case OCTO -> {
                int c = Math.max(1, Math.min(w, h) / 4);
                if (w < 3 || h < 3) return false;
                return a + b < c || a2 + b < c || a + b2 < c || a2 + b2 < c;
            }
            case VAULT -> {
                if (w < 3 || h < 3) return false;
                double r = w / 2.0, cy = h - r + 0.5, dx = i - (w + 1) / 2.0, dy = j - cy;
                return dy > 0 && dx * dx + dy * dy > (r + 0.15) * (r + 0.15);
            }
            default -> { return false; }
        }
    }

    public static AirlockShape byIndex(int i) {
        AirlockShape[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
