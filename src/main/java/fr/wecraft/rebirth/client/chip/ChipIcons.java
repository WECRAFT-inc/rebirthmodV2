package fr.wecraft.rebirth.client.chip;

import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Pictogrammes au trait, sur une grille de 24. Un tracé par ligne : « L » polyligne, « Z » polyligne fermée,
 * « F » polygone convexe plein, « C » cercle (x y r), « O » disque, « R » rectangle arrondi (x y l h r), « A » arc (x y r début fin).
 */
final class ChipIcons {
    private ChipIcons() {}

    static final java.util.Map<ChipUi.Icon, String[]> P = new java.util.EnumMap<>(ChipUi.Icon.class);

    private static void put(ChipUi.Icon i, String... ops) { P.put(i, ops); }

    static {
        put(ChipUi.Icon.PHONE, "L 5 4 9 4 11 9 8.5 11 10 13.5 13 15.5 15 13 20 15 20 19 18 20.5 12.5 18.8 7.5 15 4.8 10 3.8 6 5 4");
        put(ChipUi.Icon.PIN, "A 12 9.5 6.5 155 385", "L 6.1 12.2 12 21 17.9 12.2", "C 12 9.5 2.4");
        put(ChipUi.Icon.CHAT, "Z 4 5 20 5 20 16 11.5 16 7 20 7 16 4 16", "L 8 9 16 9", "L 8 12.3 13.5 12.3");
        put(ChipUi.Icon.ALERT, "Z 12 3.5 21 19.5 3 19.5", "L 12 9.5 12 14", "O 12 16.7 1.1");
        put(ChipUi.Icon.USER, "C 12 8 4", "A 12 20.5 7.5 180 360");
        put(ChipUi.Icon.CHIP, "R 6 6 12 12 2", "R 9.5 9.5 5 5 1", "L 9 3 9 6", "L 15 3 15 6", "L 9 18 9 21", "L 15 18 15 21", "L 3 9 6 9", "L 3 15 6 15", "L 18 9 21 9", "L 18 15 21 15");
        put(ChipUi.Icon.CLOCK, "C 12 12 8.5", "L 12 7 12 12 15.5 14");
        put(ChipUi.Icon.CAM, "R 3 7 12 10 2", "Z 15 10.5 21 7.5 21 16.5 15 13.5");
        put(ChipUi.Icon.MSG, "R 3.5 5.5 17 13 2", "L 4 7 12 13 20 7");
        put(ChipUi.Icon.FEED, "O 6 18 1.8", "A 5 19 8 270 360", "A 5 19 14 270 360");
        put(ChipUi.Icon.VOTE, "L 7.5 12.5 4 12.5 4 20 20 20 20 12.5 16.5 12.5", "L 7.5 16 16.5 16", "Z 8 4 16 4 16 12.8 8 12.8", "L 9.9 8.4 11.4 10 14.2 6.8");
        put(ChipUi.Icon.PHOTO, "R 3 7 18 12.5 2", "L 8 7 9.5 4.5 14.5 4.5 16 7", "C 12 13 3.6");
        put(ChipUi.Icon.GALLERY, "R 3.5 4.5 17 15 2", "C 8.5 9.5 1.7", "L 4 17 9.5 12.5 13 16 16 13 20 16.5");
        put(ChipUi.Icon.MUSIC, "L 9 17.5 9 6 19 4 19 15.5", "C 6.6 17.5 2.4", "C 16.6 15.5 2.4");
        put(ChipUi.Icon.BANK, "Z 12 3.5 20.5 8.5 3.5 8.5", "L 6 11 6 16.5", "L 10 11 10 16.5", "L 14 11 14 16.5", "L 18 11 18 16.5", "L 3.5 19.5 20.5 19.5");
        put(ChipUi.Icon.CALC, "R 5 3.5 14 17 2", "L 8 7.5 16 7.5", "O 8.6 12 1", "O 12 12 1", "O 15.4 12 1", "O 8.6 16 1", "O 12 16 1", "O 15.4 16 1");
        put(ChipUi.Icon.GEAR, "C 12 12 3", "C 12 12 6.3", "L 12 2.8 12 5.7", "L 12 18.3 12 21.2", "L 2.8 12 5.7 12", "L 18.3 12 21.2 12", "L 5.5 5.5 7.5 7.5", "L 16.5 16.5 18.5 18.5", "L 18.5 5.5 16.5 7.5", "L 7.5 16.5 5.5 18.5");
        put(ChipUi.Icon.STORE, "Z 5 8.5 19 8.5 20 20 4 20", "A 12 8.5 3.8 180 360");
        put(ChipUi.Icon.HEART, "L 12 19.5 4.6 11.8 4 9 5.2 6.4 7.8 5.4 10.4 6.2 12 8.4 13.6 6.2 16.2 5.4 18.8 6.4 20 9 19.4 11.8 12 19.5");
        put(ChipUi.Icon.HEART_ON, "F 12 20 4.4 12 4 9 5.2 6.4 7.8 5.4 12 8.6", "F 12 20 19.6 12 20 9 18.8 6.4 16.2 5.4 12 8.6", "F 4.4 12 12 8.6 12 20", "F 19.6 12 12 20 12 8.6");
        put(ChipUi.Icon.PLAY, "F 8 5 19 12 8 19");
        put(ChipUi.Icon.PAUSE, "F 7 5 10.5 5 10.5 19 7 19", "F 13.5 5 17 5 17 19 13.5 19");
        put(ChipUi.Icon.BACK, "L 14.5 5 7.5 12 14.5 19");
        put(ChipUi.Icon.BELL, "L 5 17 19 17 17.2 14.5 17.2 10 15.7 6.6 12 5 8.3 6.6 6.8 10 6.8 14.5 5 17", "A 12 17.5 2.2 0 180");
        put(ChipUi.Icon.PLUS, "L 12 5 12 19", "L 5 12 19 12");
        put(ChipUi.Icon.TRASH, "L 4.5 7 19.5 7", "L 6.5 7 7.5 20 16.5 20 17.5 7", "L 9.5 7 9.5 4 14.5 4 14.5 7");
        put(ChipUi.Icon.SAVE, "L 6.5 4 17.5 4 17.5 20 12 15.6 6.5 20 6.5 4");
        put(ChipUi.Icon.SAVE_ON, "F 6.5 4 17.5 4 17.5 20 12 15.6", "F 6.5 4 12 15.6 6.5 20");
        put(ChipUi.Icon.SOUND, "Z 4 9.5 7.5 9.5 12 5.5 12 18.5 7.5 14.5 4 14.5", "A 12.5 12 4 310 410", "A 12.5 12 7.5 310 410");
        put(ChipUi.Icon.MUTE, "Z 4 9.5 7.5 9.5 12 5.5 12 18.5 7.5 14.5 4 14.5", "L 15.5 9.5 20.5 14.5", "L 20.5 9.5 15.5 14.5");
        put(ChipUi.Icon.TICKET, "L 3.5 7 20.5 7 20.5 10.2 18.6 12 20.5 13.8 20.5 17 3.5 17 3.5 13.8 5.4 12 3.5 10.2 3.5 7", "L 14 9.2 14 10.8", "L 14 13.2 14 14.8");
        put(ChipUi.Icon.SHIELD, "Z 12 3.5 19 6.2 19 12 16.6 16.8 12 20.5 7.4 16.8 5 12 5 6.2", "L 9 12 11.2 14.2 15.2 9.8");
        put(ChipUi.Icon.DRONE, "R 9 9.5 6 5 1.5", "L 9 10 5.5 7.5", "L 15 10 18.5 7.5", "L 9 14 5.5 16.5", "L 15 14 18.5 16.5", "C 5 7 2.6", "C 19 7 2.6", "C 5 17 2.6", "C 19 17 2.6");
        put(ChipUi.Icon.PARCEL, "Z 12 3.5 20 7.5 20 16.5 12 20.5 4 16.5 4 7.5", "L 4 7.5 12 11.5 20 7.5", "L 12 11.5 12 20.5", "L 8 5.5 16 9.5");
        put(ChipUi.Icon.PAW, "O 12 16 4", "O 8.8 17.4 2.2", "O 15.2 17.4 2.2", "O 5.4 11.2 2", "O 9.6 7 2.2", "O 14.4 7 2.2", "O 18.6 11.2 2");
        put(ChipUi.Icon.CHECK, "L 5 12.5 10 17.5 19 7");
        put(ChipUi.Icon.GROUP, "C 9 9 3.2", "A 9 19.5 6 180 360", "A 16 9 3 250 450", "A 16 19.5 5 290 360");
    }

    static void draw(GuiGraphics g, ChipUi.Icon icon, float x, float y, float size, int col) {
        String[] ops = P.get(icon);
        if (ops == null) return;
        float s = Gfx.begin(g), k = size * s / 24f, X = x * s, Y = y * s, w = Math.max(1f, size * s / 24f * 1.7f);
        for (String op : ops) {
            String[] t = op.split(" ");
            float[] v = new float[t.length - 1];
            for (int i = 0; i < v.length; i++) v[i] = Float.parseFloat(t[i + 1]);
            switch (t[0]) {
                case "L", "Z", "F" -> {
                    int n = v.length / 2;
                    float[] xs = new float[n], ys = new float[n];
                    for (int i = 0; i < n; i++) { xs[i] = X + v[2 * i] * k; ys[i] = Y + v[2 * i + 1] * k; }
                    if (t[0].equals("F")) { int[] c = new int[n]; java.util.Arrays.fill(c, col); Gfx.poly(g, xs, ys, c); }
                    else Gfx.strokePx(g, xs, ys, t[0].equals("Z"), w, col, col);
                }
                case "C", "O", "A" -> {
                    boolean arc = t[0].equals("A");
                    float a0 = arc ? v[3] : 0, a1 = arc ? v[4] : 360;
                    int n = arc ? 14 : 20;
                    float[] xs = new float[n], ys = new float[n];
                    for (int i = 0; i < n; i++) {
                        double a = Math.toRadians(a0 + (a1 - a0) * i / (arc ? n - 1 : n));
                        xs[i] = X + (v[0] + (float) Math.cos(a) * v[2]) * k; ys[i] = Y + (v[1] + (float) Math.sin(a) * v[2]) * k;
                    }
                    if (t[0].equals("O")) { int[] c = new int[n]; java.util.Arrays.fill(c, col); Gfx.poly(g, xs, ys, c); }
                    else Gfx.strokePx(g, xs, ys, !arc, w, col, col);
                }
                case "R" -> { float u = k / s; Gfx.end(g); Gfx.roundStroke(g, x + v[0] * u, y + v[1] * u, v[2] * u, v[3] * u, v[4] * u, w, col); Gfx.begin(g); }
                default -> {}
            }
        }
        Gfx.end(g);
    }
}
