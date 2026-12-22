package fr.wecraft.rebirth.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.client.RebirthClientConfig;
import fr.wecraft.rebirth.client.health.ClientHealth;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.suit.JetpackItem;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.network.ClientEnvironment;
import fr.wecraft.rebirth.suit.Jetpack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.Locale;

/**
 * Tableau de bord du bas de l'écran (refonte du 22/12) : deux ailes autour de la barre d'outils.
 * <ul>
 *   <li>À gauche, la <b>vie</b> en barre segmentée qui monte vers la barre d'outils, l'<b>armure</b> en losanges
 *   au-dessus, la silhouette des blessures au bout ;</li>
 *   <li>à droite, l'<b>oxygène</b> de la bonbonne (minuteur quand elle se vide, réserve sinon, « O² EXT » sans
 *   bonbonne ; souffle sous l'eau), la <b>faim</b> en losanges au-dessus ;</li>
 *   <li>au centre, la <b>température</b> de la pièce ; sous la barre d'outils, le <b>carburant</b> du jetpack.</li>
 * </ul>
 */
public final class VitalsHud implements LayeredDraw.Layer {
    static final int BG = 0xB0081016, CY = 0xFF62E6F2, CY_DIM = 0x8062E6F2, EMPTY = 0x60D8E6EE, TXT = 0xFFE4EEF2, MU = 0xFF8FA6B0;
    static final int RED = 0xFFF0585E, BLUE = 0xFF4FA8E8, ARMOR = 0xFF7FD0F0, FOOD = 0xFFD89A3A, FUEL = 0xFFFF8A2A;
    private static final int T = 6, CELLS = 10;

    public static boolean enabled() { return !RebirthClientConfig.SPEC.isLoaded() || RebirthClientConfig.HUD_REBIRTH.get(); }

    /* ------------------------------------------------ oxygène : suivi de la consommation côté client */
    private static double lastAmount = -1, rate;   // mol/s
    private static long lastAt, lastDrop;

    record O2(double amount, double cap, boolean tank, boolean consuming, double seconds) {}

    static O2 oxygen(Player p) {
        double amount = 0, cap = 0;
        boolean tank = false;
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (EvaSuitItem.isTank(chest)) { amount += LifepackItem.oxygen(chest); cap += EvaSuitItem.capacity(); tank = true; }
        ItemStack back = fr.wecraft.rebirth.health.Gear.lifepack(p);
        if (back.getItem() instanceof LifepackItem) { amount += LifepackItem.oxygen(back); cap += LifepackItem.capacity(); tank = true; }
        long now = System.currentTimeMillis();
        if (lastAmount >= 0 && now - lastAt >= 1000) {
            double drop = (lastAmount - amount) / ((now - lastAt) / 1000.0);
            if (drop > 1e-6) { rate = rate <= 0 ? drop : rate * 0.7 + drop * 0.3; lastDrop = now; }
            lastAmount = amount; lastAt = now;
        } else if (lastAmount < 0) { lastAmount = amount; lastAt = now; }
        boolean consuming = tank && now - lastDrop < 3500 && rate > 0;
        return new O2(amount, cap, tank, consuming, consuming ? amount / rate : 0);
    }

    /* ------------------------------------------------ géométrie */

    /** Bord haut de l'aile gauche, de l'extérieur (bas) vers la barre d'outils (haut). */
    static float[][] leftPath(int cx, int sh) {
        int lowY = sh - 21, highY = sh - 34;
        return new float[][]{{cx - 170, lowY}, {cx - 146, lowY}, {cx - 116, highY}, {cx - 26, highY}};
    }

    static float[][] mirror(float[][] p, int cx) {
        float[][] m = new float[p.length][];
        for (int i = 0; i < p.length; i++) m[i] = new float[]{2 * cx - p[i][0], p[i][1]};
        return m;
    }

    static float length(float[][] p) {
        float l = 0;
        for (int i = 1; i < p.length; i++) l += (float) Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
        return l;
    }

    /** Point à la distance s le long du chemin. */
    static float[] at(float[][] p, float s) {
        for (int i = 1; i < p.length; i++) {
            float seg = (float) Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
            if (s <= seg || i == p.length - 1) {
                float t = seg <= 0 ? 0 : Math.min(1, s / seg);
                return new float[]{p[i - 1][0] + (p[i][0] - p[i - 1][0]) * t, p[i - 1][1] + (p[i][1] - p[i - 1][1]) * t};
            }
            s -= seg;
        }
        return p[p.length - 1];
    }

    static void quad(GuiGraphics g, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int argb) {
        // sens de rotation constant (l'aile droite est en miroir : sinon elle serait éliminée comme face arrière)
        float area = (x2 - x1) * (y3 - y1) - (x3 - x1) * (y2 - y1);
        if (area > 0) { float tx = x2, ty = y2; x2 = x4; y2 = y4; x4 = tx; y4 = ty; }
        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        vc.addVertex(m, x1, y1, 0).setColor(argb);
        vc.addVertex(m, x2, y2, 0).setColor(argb);
        vc.addVertex(m, x3, y3, 0).setColor(argb);
        vc.addVertex(m, x4, y4, 0).setColor(argb);
    }

    /** Barre segmentée le long du chemin ; f de 0 à 1, remplie depuis l'extérieur. */
    static void bar(GuiGraphics g, float[][] p, double f, int color, boolean blink) {
        float L = length(p), gap = 1.6f, cell = (L - gap * (CELLS - 1)) / CELLS;
        double filled = f * CELLS;
        for (int i = 0; i < CELLS; i++) {
            float s0 = i * (cell + gap), s1 = s0 + cell;
            float[] a = at(p, s0), b = at(p, s1);
            // fond (épaisseur T, cisaillé vers le bas)
            quad(g, a[0], a[1] + T + 1, b[0], b[1] + T + 1, b[0], b[1] - 1, a[0], a[1] - 1, BG);
            double fill = Math.max(0, Math.min(1, filled - i));
            if (fill <= 0) { quad(g, a[0], a[1] + T, b[0], b[1] + T, b[0], b[1], a[0], a[1], EMPTY & 0x30FFFFFF | 0x30000000); continue; }
            float[] c = at(p, s0 + cell * (float) fill);
            int col = blink ? 0xFFFFFFFF : color;
            quad(g, a[0], a[1] + T, c[0], c[1] + T, c[0], c[1], a[0], a[1], col);
            quad(g, a[0], a[1] + 1.4f, c[0], c[1] + 1.4f, c[0], c[1], a[0], a[1], 0x50FFFFFF);
        }
    }

    /** Rangée de 10 losanges au-dessus du chemin ; v de 0 à 20 (demi-losanges). */
    static void diamonds(GuiGraphics g, float[][] p, int v, int color) {
        float L = length(p), r = 2.8f;
        for (int i = 0; i < CELLS; i++) {
            float[] c = at(p, L * (i + 0.5f) / CELLS);
            float x = c[0], y = c[1] - 7;
            int units = Math.max(0, Math.min(2, v - i * 2));
            quad(g, x, y - r - 1, x - r - 1, y, x, y + r + 1, x + r + 1, y, units > 0 ? color : CY_DIM);
            if (units == 0) quad(g, x, y - r + 0.6f, x - r + 0.6f, y, x, y + r - 0.6f, x + r - 0.6f, y, 0xD0081016);
            else if (units == 1) quad(g, x, y - r + 0.6f, x, y, x, y + r - 0.6f, x + r - 0.6f, y, 0xD0081016);
        }
    }

    static void label(GuiGraphics g, Font f, String k, String v, int x, int y, int kc, boolean right) {
        String s = k + " ";
        int w = f.width(s) + f.width(v);
        int x0 = right ? x - w : x;
        g.drawString(f, s, x0, y, kc, true);
        g.drawString(f, v, x0 + f.width(s), y, TXT, true);
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!enabled() || p == null || mc.options.hideGui || mc.player.isSpectator() || mc.getDebugOverlay().showDebugScreen()) return;
        int sw = g.guiWidth(), sh = g.guiHeight(), cx = sw / 2;
        g.pose().pushPose();
        Font font = mc.font;
        boolean survival = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        int tick = p.tickCount;
        float[][] L = leftPath(cx, sh), R = mirror(L, cx);
        if (survival) {
            // --- vie
            JsonObject d = ClientHealth.get(p.getId());
            double hf = p.getHealth() / Math.max(1, p.getMaxHealth());
            JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
            if (parts != null && !parts.isEmpty()) {
                double tot = 0, max = 0;
                for (var e : parts) { tot += e.getAsJsonObject().get("hp").getAsDouble(); max += e.getAsJsonObject().get("max").getAsDouble(); }
                hf = Math.min(hf, tot / Math.max(1, max));
            }
            bar(g, L, hf, RED, hf < 0.25 && (tick / 8) % 2 == 0);
            diamonds(g, L, p.getArmorValue(), ARMOR);
            g.flush();
            int hp = (int) Math.round(hf * p.getMaxHealth());
            label(g, font, "VIE", Integer.toString(hp), (int) L[0][0], sh - 11, 0xFFF07A7E, false);
            if (p.getArmorValue() > 0) label(g, font, "ARMURE", Integer.toString(p.getArmorValue()), (int) L[3][0] - 70, sh - 55, ARMOR, false);
            // silhouette des blessures au bout de l'aile
            if (parts != null) {
                int u = 1, bx = (int) L[0][0] - 14, by = sh - 38;
                g.fill(bx - 2, by - 2, bx + 8 * u + 2, by + 16 * u + 2, 0x80081016);
                ClientHealth.drawBody(g, bx, by, u, parts, -1, tick);
                double blood = d.get("blood").getAsDouble() / 5000.0;
                if (blood < 0.95) { g.fill(bx - 2, by + 19, bx + 10, by + 21, 0xAA0A1418); g.fill(bx - 2, by + 19, bx - 2 + (int) (12 * blood), by + 21, blood > 0.7 ? 0xFFB01E30 : (tick / 6) % 2 == 0 ? 0xFFFF3040 : 0xFF701020); }
                JsonArray sym = d.getAsJsonArray("symptoms");
                String line = d.get("morphine").getAsInt() > 0 ? "Sous morphine" : "";
                if (!sym.isEmpty()) { StringBuilder sb = new StringBuilder(); for (var s : sym) { if (sb.length() > 0) sb.append(" · "); sb.append(s.getAsString()); } line = line.isEmpty() ? sb.toString() : line + " · " + sb; }
                if (!line.isEmpty()) g.drawString(font, line, (int) L[0][0] - 14, sh - 66, 0xFFF5A83A, true);
            }
            // --- oxygène
            O2 o = oxygen(p);
            boolean water = !o.tank() && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            double of = water ? Math.max(0, p.getAirSupply()) / (double) p.getMaxAirSupply() : o.tank() ? o.amount() / Math.max(1e-9, o.cap()) : 0;
            bar(g, R, of, of < 0.2 ? 0xFFFF5050 : BLUE, of < 0.15 && (o.consuming() || water) && (tick / 8) % 2 == 0);
            // --- faim
            int food = p.getFoodData().getFoodLevel();
            diamonds(g, R, food, FOOD);
            g.flush();
            String ov = water ? Math.round(of * 100) + " %" : !o.tank() ? "EXT" : o.consuming() ? String.format(Locale.ROOT, "%02d:%02d", (int) (o.seconds() / 60), (int) (o.seconds() % 60)) : Integer.toString((int) Math.round(of * 20));
            label(g, font, water ? "SOUFFLE" : "O²", ov, (int) R[0][0], sh - 11, 0xFF8CC8F0, true);
            label(g, font, "FAIM", Integer.toString(food), (int) R[3][0] + 70, sh - 55, FOOD, true);
        }
        // --- température de la pièce
        var env = ClientEnvironment.current();
        if (env != null && env.inCompartment() && !Float.isNaN(env.tempC())) {
            float t = env.tempC();
            int col = t < 10 ? 0xFF6FB8FF : t > 30 ? 0xFFFF6A4A : t > 26 ? 0xFFF5A83A : 0xFFE4EEF2;
            int y = sh - 37, w = 40;
            quad(g, cx - w / 2f, y, cx - w / 2f + 5, y + 11, cx + w / 2f - 5, y + 11, cx + w / 2f, y, (col & 0x00FFFFFF) | 0xC0000000);
            quad(g, cx - w / 2f + 1.2f, y + 0.8f, cx - w / 2f + 5.6f, y + 10.2f, cx + w / 2f - 5.6f, y + 10.2f, cx + w / 2f - 1.2f, y + 0.8f, 0xE0081016);
            g.flush();
            String s = Math.round(t) + "°";
            g.drawString(font, s, cx - font.width(s) / 2, y + 2, col, false);
        }
        // --- carburant du jetpack
        ItemStack jp = Jetpack.stack(p);
        if (!jp.isEmpty()) {
            double ff = JetpackItem.fuel(jp) / JetpackItem.CAPACITY;
            int x0 = cx - 91, x1 = cx + 91, y = sh - 3;
            g.fill(x0, y, x1, y + 2, 0xB0081016);
            g.fill(x0, y, x0 + (int) Math.round((x1 - x0) * Math.max(0, Math.min(1, ff))), y + 2, ff < 0.15 && (tick / 8) % 2 == 0 ? 0xFFFFFFFF : FUEL);
            g.pose().pushPose();
            g.pose().translate(x1 + 4, y - 2, 0);
            g.pose().scale(0.6f, 0.6f, 1);
            g.drawString(font, "CARBURANT " + Math.round(ff * 100) + " %", 0, 0, FUEL, true);
            g.pose().popPose();
        }
        g.pose().popPose();
    }
}
