package fr.wecraft.rebirth.client.uniform;

/**
 * Pose sur les textures d'uniforme ce qui dépend du porteur : insignes de grade (galons de manche, chevrons,
 * pattes d'épaule, épingles de col), couleur de la ceinture (armure portée) et écussons d'épaule.
 * Pur Java (tableaux ARGB) : la même classe sert en jeu et dans l'outil d'aperçu.
 * Les textures font 64 x 32 pixels de skin (pièces : 64 x 64), à S texels par pixel.
 */
public final class UniformPainter {
    private UniformPainter() {}

    /** Image ARGB (0xAARRGGBB). */
    public static final class Img {
        public final int w, h;
        public final int[] px;
        public Img(int w, int h) { this(w, h, new int[w * h]); }
        public Img(int w, int h, int[] px) { this.w = w; this.h = h; this.px = px; }
        public int get(int x, int y) { return x < 0 || y < 0 || x >= w || y >= h ? 0 : px[y * w + x]; }
        public void set(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = c; }
        public Img copy() { return new Img(w, h, px.clone()); }
    }

    public static int tierColor(String tier) {
        return switch (tier) {
            case "leather" -> 0xFF7A4A2A; case "chainmail" -> 0xFF9A9A9A; case "iron" -> 0xFFDCDCDC; case "gold" -> 0xFFE8C04A;
            case "diamond" -> 0xFF4EE0E0; case "netherite" -> 0xFF5A4A63; case "turtle" -> 0xFF3FA34A; default -> 0;
        };
    }

    static int shade(int c, double f) {
        int r = (int) Math.min(255, ((c >> 16) & 255) * f), g = (int) Math.min(255, ((c >> 8) & 255) * f), b = (int) Math.min(255, (c & 255) * f);
        return (c & 0xFF000000) | r << 16 | g << 8 | b;
    }

    static int blend(int dst, int src) {
        int a = src >>> 24;
        if (a == 0) return dst;
        if (a == 255 || (dst >>> 24) == 0) return src;
        double t = a / 255.0;
        int r = (int) (((src >> 16) & 255) * t + ((dst >> 16) & 255) * (1 - t));
        int g = (int) (((src >> 8) & 255) * t + ((dst >> 8) & 255) * (1 - t));
        int b = (int) ((src & 255) * t + (dst & 255) * (1 - t));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void fillOpaque(Img im, int x0, int y0, int w, int h, int c) {
        for (int x = x0; x < x0 + w; x++) for (int y = y0; y < y0 + h; y++) if ((im.get(x, y) >>> 24) != 0) im.set(x, y, c);
    }

    /** Galon : une bande métallique avec reflet en haut et ombre en bas. */
    private static void braid(Img im, int x0, int y0, int w, int h, int c) {
        for (int k = 0; k < h; k++) fillOpaque(im, x0, y0 + k, w, 1, k == 0 ? shade(c, 1.3) : k == h - 1 ? shade(c, 0.65) : c);
    }

    /** Calque 1 : ceinture, galons, chevrons, épingles, plaque de grade, badge nominatif, nom au dos, écussons. */
    public static void paintLayer1(Img im, String template, String kind, int count, int color, String tier, String name,
                                   Img patch, boolean left, String unitPatch, boolean eva) {
        int S = im.w / 64;
        if (!eva) belt(im, tier);
        int n = "none".equals(kind) ? 0 : Math.max(0, Math.min(5, count));
        int ax = 40 * S, ay = 20 * S, aw = 16 * S, faceH = 12 * S, u = S / 8 == 0 ? 1 : S / 8; // u = un texel « de base »
        // Galons de manche (officiers) : bien visibles de tous les côtés.
        if (kind.equals("bar")) for (int i = 0; i < n; i++) braid(im, ax, ay + faceH - 16 * u - i * 7 * u, aw, 4 * u, color);
        if (kind.equals("star")) {
            braid(im, ax, ay + faceH - 20 * u, aw, 7 * u, color);
            for (int i = 0; i < Math.min(n, 3); i++) for (int f = 0; f < 4; f++)
                star(im, ax + f * 4 * S + 16 * u - (Math.min(n, 3) - 1) * 5 * u + i * 10 * u, ay + faceH - 30 * u, 4 * u, color);
        }
        // Chevrons (hommes du rang) : manche droite, sous l'écusson du service.
        if (kind.equals("chevron") && !left) {
            for (int i = 0; i < n; i++) {
                int top = ay + 44 * u + i * 8 * u, t = 4 * u;
                line(im, ax + 1 * u, top, ax + 16 * u, top + 10 * u, t, color);
                line(im, ax + 16 * u, top + 10 * u, ax + 31 * u, top, t, color);
            }
        }
        int fx = 20 * S, fy = 20 * S; // face avant du buste (64 x 96 texels)
        // Pattes de col : deux petits écussons sombres de part et d'autre du col, insignes du grade.
        if (n > 0 && !eva) {
            for (int side = 0; side < 2; side++) {
                int x0 = side == 0 ? fx + 5 * u : fx + 64 * u - 18 * u, y0 = fy + 1 * u, w = 13 * u, h = 8 * u;
                for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
                    boolean edge = x == 0 || y == 0 || x == w - 1 || y == h - 1;
                    im.set(x0 + x, y0 + y, edge ? color : y == 1 ? shade(color, 0.5) : shade(color, 0.32));
                }
                int k = Math.min(n, 3);
                for (int i = 0; i < k; i++) {
                    int cx = x0 + w / 2 - (k - 1) * 4 * u / 2 + i * 4 * u, cy = y0 + 4 * u;
                    switch (kind) {
                        case "bar" -> { for (int b = -2 * u; b <= 2 * u; b++) { im.set(cx, cy + b, shade(color, 1.3)); im.set(cx + 1, cy + b, color); } }
                        case "star" -> star(im, cx, cy, 2 * u, color);
                        default -> { im.set(cx - 1, cy - 1, color); im.set(cx, cy, color); im.set(cx + 1, cy - 1, color); im.set(cx, cy + 1, shade(color, 0.7)); }
                    }
                }
            }
        }
        // Nom au dos (combinaisons de travail, armée, sécurité)
        if (!eva && name != null && !name.isBlank() && backName(template)) {
            String[] parts = clean(name).trim().split("\\s+");
            String l2 = parts[parts.length - 1];
            int bx = 32 * S, by = 20 * S + 12 * u, bw = 8 * S;
            String nm = fitText(l2, 12);
            int scale = textWidth(nm) * 2 + 2 <= 54 ? 2 : 1;
            int tw = textWidth(nm) * scale * u, bh = (5 * scale + 4) * u;
            for (int x = 4 * u; x < bw - 4 * u; x++) for (int y = 0; y < bh; y++) im.set(bx + x, by + y, y == 0 || y == bh - 1 ? 0xFF0B0E12 : 0xFF161B22);
            text(im, bx + (bw - tw) / 2, by + 2 * u, nm, 0xFFE9EDF0, scale * u);
        }
        // Écusson : service (bras droit), mission (bras gauche).
        if (patch != null) {
            int px0 = ax + (4 * S - patch.w) / 2, py0 = ay + 7 * u;
            for (int x = 0; x < patch.w; x++) for (int y = 0; y < patch.h; y++) {
                int src = patch.get(left ? patch.w - 1 - x : x, y);
                int dx = px0 + x, dy = py0 + y;
                if ((im.get(dx, dy) >>> 24) != 0) im.set(dx, dy, blend(im.get(dx, dy), src));
            }
        }
        // Écusson d'unité, sous l'écusson de mission (bras gauche).
        if (left && unitPatch != null && !unitPatch.isEmpty()) {
            Img up = unitPatch(unitPatch, 26 * u, 30 * u);
            int px0 = ax + (4 * S - up.w) / 2, py0 = ay + 42 * u;
            for (int x = 0; x < up.w; x++) for (int y = 0; y < up.h; y++) {
                int dx = px0 + x, dy = py0 + y;
                if ((im.get(dx, dy) >>> 24) != 0) im.set(dx, dy, blend(im.get(dx, dy), up.get(up.w - 1 - x, y)));
            }
        }
    }

    /** Bande patronymique : nom de famille en blanc sur toile sombre, liserés piqués. */
    public static Img nameTag(String name) {
        String[] parts = clean(name).trim().split("\\s+");
        String nm = fitText(parts[parts.length - 1], 12);
        int sc = textWidth(nm) * 2 + 6 <= 58 ? 2 : 1, w = Math.max(30, textWidth(nm) * sc + 8), h = 5 * sc + 6;
        Img im = new Img(w, h);
        for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) { boolean e = x == 0 || y == 0 || x == w - 1 || y == h - 1; im.set(x, y, e ? 0xFF0B0E12 : (y == 1 || y == h - 2) && x % 2 == 0 ? 0xFF39424E : (x + y) % 3 == 0 ? 0xFF1B212A : 0xFF161B22); }
        text(im, (w - textWidth(nm) * sc) / 2, 3, nm, 0xFFE9EDF0, sc);
        return im;
    }

    /** Métiers qui portent leur nom au dos. */
    public static boolean backName(String t) {
        return switch (t) { case "equipage", "armee", "securite", "pilote", "ingenieur", "explorateur", "logistique", "communications", "chercheur",
                    "technicien", "pompier", "mineur", "raffineur", "constructeur", "entretien" -> true; default -> false; };
    }

    /**
     * Ceinture selon l'armure portée : couleur ET motif propres à chaque matériau, boucle comprise.
     * Cuir : piqûres claires, boucle laiton. Mailles : maillage. Fer : plaques rivetées. Or : reflets, boucle ouvragée.
     * Diamant : gemmes serties. Netherite : métal sombre et liseré de braise. Carapace : écailles.
     */
    static void belt(Img im, String tier) {
        int base = tierColor(tier);
        if (base == 0) return;
        int S = im.w / 64, u = Math.max(1, S / 8), y0 = 30 * S, x0 = 16 * S, x1 = 40 * S, bh = S;
        int bx0 = 20 * S + 27 * u, bx1 = 20 * S + 37 * u; // boucle (face avant)
        for (int x = x0; x < x1; x++) for (int k = 0; k < bh; k++) {
            int y = y0 + k;
            if ((im.get(x, y) >>> 24) == 0) continue;
            int c = shade(base, k == 0 ? 1.3 : k == bh - 1 ? 0.6 : 1.0);
            int lx = x - x0;
            switch (tier) {
                case "leather" -> { if (k == bh / 2 && lx % 3 == 0) c = shade(base, 1.7); }
                case "chainmail" -> { if (k > 0 && k < bh - 1) c = ((lx / u + k / u) % 2 == 0) ? shade(base, 1.25) : shade(base, 0.7); }
                case "iron" -> { if (lx % (6 * u) == 0) c = shade(base, 0.62); else if (k == 2 && lx % (6 * u) == 3 * u) c = 0xFF6E6E6E; }
                case "gold" -> { if ((lx + k * 2) % (9 * u) < 2 * u) c = 0xFFFFF2B0; }
                case "diamond" -> { int m = lx % (8 * u); if (k >= 2 && k <= bh - 3 && m >= 3 * u && m < 5 * u) c = (k == 2 && m == 3 * u) ? 0xFFFFFFFF : 0xFF8FF8F8; else if (k > 0 && k < bh - 1) c = 0xFF2E6E78; }
                case "netherite" -> { if (k == bh / 2) c = 0xFFE0602A; }
                case "turtle" -> { if (k > 0 && k < bh - 1 && ((lx / (2 * u)) + (k / (2 * u))) % 2 == 0) c = shade(base, 1.3); }
                default -> {}
            }
            if (x >= bx0 && x < bx1) c = buckle(tier, x - bx0, k, bx1 - bx0, bh);
            im.set(x, y, c);
        }
    }

    private static int buckle(String tier, int x, int y, int w, int h) {
        int metal = switch (tier) { case "leather" -> 0xFFB08A3A; case "gold" -> 0xFFF6D25A; case "diamond" -> 0xFFBFF6F6; case "netherite" -> 0xFF4A3F52; case "turtle" -> 0xFF9AC08A; default -> 0xFFC9CFD4; };
        boolean frame = x < 1 || y < 1 || x >= w - 1 || y >= h - 1 || x == w / 2;
        if (tier.equals("diamond") && x >= w / 2 - 1 && x <= w / 2 && y >= h / 2 - 1 && y <= h / 2) return 0xFF7FF2F2;
        return frame ? (y == 0 ? shade(metal, 1.25) : metal) : shade(metal, 0.55);
    }

    /** EVA : bandes de grade autour du casque (pièces). */
    public static void paintEvaParts(Img im, String kind, int count, int color) {
        int S = im.w / 64, u = Math.max(1, S / 8), n = "none".equals(kind) ? 0 : Math.max(0, Math.min(4, count));
        for (int i = 0; i < n; i++) braid(im, 0, 54 * S + 9 * u + i * 4 * u, 40 * S, 2 * u, color);
        // sur le sac dorsal : une bande par niveau
        for (int i = 0; i < n; i++) braid(im, 56 * S + 4 * u, 36 * S + 10 * u + i * 4 * u, 56 * u, 2 * u, color);
    }

    /** EVA : bandes de grade sur les cuisses (calque 2). */
    public static void paintEvaLegs(Img im, String kind, int count, int color) {
        int S = im.w / 64, u = Math.max(1, S / 8), n = "none".equals(kind) ? 0 : Math.max(0, Math.min(4, count));
        for (int i = 0; i < n; i++) braid(im, 0, 20 * S + 10 * u + i * 6 * u, 16 * S, 3 * u, color);
    }

    /* ------------------------------------------------------------ texte 3 x 5 */
    private static final String FONT_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-.' ";
    private static final String[] FONT = {
            "010101111101101", "110101110101110", "011100100100011", "110101101101110", "111100110100111", "111100110100100",
            "011100101101011", "101101111101101", "111010010010111", "001001001101010", "101101110101101", "100100100100111",
            "101111101101101", "110101101101101", "010101101101010", "110101110100100", "010101101110011", "110101110101101",
            "011100010001110", "111010010010010", "101101101101111", "101101101101010", "101101111111101", "101101010101101",
            "101101010010010", "111001010100111", "111101101101111", "010110010010111", "110001010100111", "110001010001110",
            "101101111001001", "111100110001110", "011100111101111", "111001010010010", "111101111101111", "111101111001110",
            "000000111000000", "000000000000010", "010010000000000", "000000000000000"};

    /** Majuscules sans accents, caractères de la police seulement. */
    public static String clean(String s) {
        String n = java.text.Normalizer.normalize(s == null ? "" : s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(java.util.Locale.ROOT);
        StringBuilder b = new StringBuilder();
        for (char c : n.toCharArray()) if (FONT_CHARS.indexOf(c) >= 0) b.append(c);
        return b.toString();
    }

    static String fitText(String s, int max) { s = clean(s); return s.length() <= max ? s : s.substring(0, max - 1) + "."; }

    static int textWidth(String s) { return Math.max(0, s.length() * 4 - 1); }

    /** Texte en police 3 x 5 ; px = taille d'un point en texels. */
    static void text(Img im, int x, int y, String s, int c, int px) {
        for (char ch : s.toCharArray()) {
            int idx = FONT_CHARS.indexOf(ch);
            if (idx >= 0) {
                String g = FONT[idx];
                for (int r = 0; r < 5; r++) for (int col = 0; col < 3; col++)
                    if (g.charAt(r * 3 + col) == '1') for (int a = 0; a < px; a++) for (int b = 0; b < px; b++) im.set(x + col * px + a, y + r * px + b, c);
            }
            x += 4 * px;
        }
    }

    /* ------------------------------------------------------------ écussons d'unité */
    public static final String[] SHAPES = {"shield", "circle", "square", "diamond"};
    public static final String[] ICONS = {"star", "gear", "cross", "wings", "compass", "sprout", "atom", "skull", "anchor", "bolt", "eye", "planet", "sword", "wrench", "flame"};
    private static final String[] ICON_BITS = {
            "0001000000100011111110111110001110001101101000001", "0101010111111101101101100011011011011111110101010",
            "0011100001110011111111111111111111100111000011100", "0000000100000111000111111111011111000111000001000",
            "0001000000100000111001110111001110000010000001000", "1100011111011101101100011100000100000010000111110",
            "0110110100100101010100011100010101010010010110110", "0111110111111110010011111111011111001010100000000",
            "0011100000100001111100001000100100101010100011100", "0000110000110000110000111110000110000110000110000",
            "0000000011111011000111001001110001101111100000000", "0001110001111111111110111110111111101111100011100",
            "0000001000001000001001001000011000001100001001000", "0110000100100010010000110100000001000000010000000",
            "0001000001100000111000111100011111011101110111110"};

    /** Format : forme;fond;bordure;motif;couleur du motif;texte (ex. shield;13233b;e0b94a;star;e0b94a;ALPH). */
    public static String cleanPatch(String d) {
        if (d == null) return "";
        String[] p = d.split(";", -1);
        if (p.length < 6) return "";
        String shape = java.util.Arrays.asList(SHAPES).contains(p[0]) ? p[0] : "shield";
        String icon = java.util.Arrays.asList(ICONS).contains(p[3]) ? p[3] : "star";
        return shape + ";" + hex(p[1], "13233b") + ";" + hex(p[2], "e0b94a") + ";" + icon + ";" + hex(p[4], "e0b94a") + ";" + fitText(p[5], 4).replace(".", "");
    }

    private static String hex(String s, String def) { return s != null && s.matches("[0-9a-fA-F]{6}") ? s.toLowerCase(java.util.Locale.ROOT) : def; }

    private static boolean inside(String shape, double x, double y, double w, double h) {
        double cx = w / 2, dx = Math.abs(x - cx) / cx, dy = (y - h / 2) / (h / 2);
        return switch (shape) {
            case "circle" -> dx * dx + dy * dy <= 1;
            case "diamond" -> dx + Math.abs(dy) <= 1;
            case "square" -> { double r = 0.18; double ex = Math.max(0, dx - (1 - r)), ey = Math.max(0, Math.abs(dy) - (1 - r)); yield ex * ex + ey * ey <= r * r; }
            default -> { double t = (y - h * 0.5) / (h * 0.5); yield y < h * 0.5 ? true : dx <= Math.sqrt(Math.max(0, 1 - t * t)); }
        };
    }

    /** Dessine un écusson d'unité de w x h texels. */
    public static Img unitPatch(String design, int w, int h) {
        Img im = new Img(w, h);
        String d = cleanPatch(design);
        if (d.isEmpty()) return im;
        String[] p = d.split(";", -1);
        int bg = 0xFF000000 | Integer.parseInt(p[1], 16), bd = 0xFF000000 | Integer.parseInt(p[2], 16), fg = 0xFF000000 | Integer.parseInt(p[4], 16);
        int b = Math.max(1, w / 13);
        for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
            double cx = x + .5, cy = y + .5;
            if (!inside(p[0], cx, cy, w, h)) continue;
            boolean edge = !inside(p[0], cx - b, cy, w, h) || !inside(p[0], cx + b, cy, w, h) || !inside(p[0], cx, cy - b, w, h) || !inside(p[0], cx, cy + b, w, h);
            im.set(x, y, edge ? (y < h / 3 ? shade(bd, 1.15) : bd) : (((x + y) & 1) == 0 ? shade(bg, 1.05) : bg));
        }
        String bits = ICON_BITS[Math.max(0, java.util.Arrays.asList(ICONS).indexOf(p[3]))];
        boolean hasText = !p[5].isEmpty();
        int s = Math.max(1, Math.min((w - 4 * b) / 7, (h - (hasText ? 10 : 4) * b) / 7));
        int ix = (w - 7 * s) / 2, iy = hasText ? Math.max(2 * b, h / 2 - 7 * s + b) : (h - 7 * s) / 2 - (p[0].equals("shield") ? b : 0);
        for (int r = 0; r < 7; r++) for (int c = 0; c < 7; c++)
            if (bits.charAt(r * 7 + c) == '1') for (int a = 0; a < s; a++) for (int e = 0; e < s; e++) im.set(ix + c * s + a, iy + r * s + e, a == 0 && e == 0 ? shade(fg, 1.25) : fg);
        if (hasText) {
            int ts = Math.max(1, s / 2), tw = textWidth(p[5]) * ts;
            text(im, (w - tw) / 2, iy + 7 * s + Math.max(1, s / 2), p[5], fg, ts);
        }
        return im;
    }

    /** Pièces 3D : insignes sur le dessus des pattes d'épaule (5 x 5 pixels de skin, en (5,24) et (25,24)). */
    public static void paintParts(Img im, String kind, int count, int color) {
        int S = im.w / 64, n = "none".equals(kind) ? 0 : Math.max(0, Math.min(4, count));
        // Tranches des pattes d'épaule à la couleur du grade : visibles de face.
        if (n > 0) for (int x = 0; x < 40 * S; x++) for (int k = 0; k < S; k++)
            im.set(x, 29 * S + k, k == 0 ? shade(color, 1.35) : (x % 3 == 0 ? shade(color, 0.7) : color));
        for (int u : new int[] {5, 25}) {
            int x0 = u * S, y0 = 24 * S, sz = 5 * S;
            switch (kind) {
                case "bar" -> { for (int i = 0; i < n; i++) braid(im, x0 + sz / 2 - (n - 1) * 7 * S / 16 + i * 7 * S / 8 - S / 4, y0 + 7 * S / 8, Math.max(2, 3 * S / 8), 26 * S / 8, color); }
                case "star" -> { for (int i = 0; i < n; i++) star(im, x0 + sz / 2 - (n - 1) * 9 * S / 16 + i * 9 * S / 8, y0 + sz / 2, Math.max(3, 4 * S / 8), color); }
                case "chevron" -> { for (int i = 0; i < n; i++) braid(im, x0 + 6 * S / 8, y0 + 8 * S / 8 + i * 6 * S / 8, sz - 12 * S / 8, Math.max(2, 2 * S / 8), color); }
                default -> {}
            }
        }
    }

    private static void line(Img im, int x0, int y0, int x1, int y1, int t, int c) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int k = 0; k <= steps; k++) {
            int x = x0 + (x1 - x0) * k / Math.max(1, steps), y = y0 + (y1 - y0) * k / Math.max(1, steps);
            for (int j = 0; j < t; j++) if ((im.get(x, y + j) >>> 24) != 0) im.set(x, y + j, j == 0 ? shade(c, 1.3) : j == t - 1 ? shade(c, 0.7) : c);
        }
    }

    /** Étoile à cinq branches, pleine. */
    private static void star(Img im, int cx, int cy, int r, int c) {
        double[] xs = new double[10], ys = new double[10];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.45;
            xs[i] = cx + rr * Math.cos(a); ys[i] = cy + rr * Math.sin(a);
        }
        for (int x = cx - r - 1; x <= cx + r + 1; x++) for (int y = cy - r - 1; y <= cy + r + 1; y++) {
            boolean in = false;
            for (int i = 0, j = 9; i < 10; j = i++)
                if ((ys[i] > y + .5) != (ys[j] > y + .5) && x + .5 < (xs[j] - xs[i]) * (y + .5 - ys[i]) / (ys[j] - ys[i]) + xs[i]) in = !in;
            if (in) im.set(x, y, y < cy ? shade(c, 1.2) : c);
        }
    }

    /** Écusson d'épaule droite selon le modèle d'uniforme (l'épaule gauche porte l'écusson de mission). */
    public static String servicePatch(String template) {
        return switch (template) {
            case "officier" -> "commandement";
            case "ia_bord", "ia_holo" -> "ia";
            case "armee", "armee_officier", "securite" -> "securite";
            case "colon" -> "colons";
            case "ingenieur" -> "ingenierie";
            case "medecin" -> "medical";
            case "pilote" -> "pilotage";
            case "explorateur" -> "exploration";
            case "scientifique" -> "sciences";
            case "chercheur" -> "recherche";
            case "agronome" -> "colons";
            case "cuisinier", "logistique" -> "intendance";
            case "communications" -> "communications";
            case "administration", "accueil" -> "administration";
            case "technicien" -> "ingenierie";
            case "medecin_bord", "infirmier" -> "medical";
            case "pompier" -> "secours";
            case "mineur", "raffineur", "constructeur", "entretien" -> "travaux";
            default -> "alterra";
        };
    }

    public static boolean cap(String t) { return t.equals("officier") || t.equals("armee_officier") || t.equals("securite"); }
    public static boolean epaulettes(String t) { return t.equals("equipage") || t.equals("officier") || t.equals("armee_officier") || t.equals("securite") || t.equals("pilote") || t.equals("communications") || t.equals("administration") || t.equals("medecin_bord") || t.equals("accueil") || t.equals("ia_bord"); }
    public static boolean holster(String t) { return t.equals("armee") || t.equals("armee_officier") || t.equals("securite"); }
    public static boolean pouch(String t) { return t.equals("ingenieur") || t.equals("explorateur") || t.equals("armee") || t.equals("colon") || t.equals("agronome") || t.equals("logistique") || t.equals("technicien") || t.equals("mineur") || t.equals("constructeur") || t.equals("entretien") || t.equals("pompier"); }
    public static boolean pack(String t) { return t.equals("explorateur"); }
}
