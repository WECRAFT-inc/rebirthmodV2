package fr.wecraft.rebirth.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.client.RebirthClientConfig;
import fr.wecraft.rebirth.client.health.ClientHealth;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.network.ClientEnvironment;
import fr.wecraft.rebirth.suit.Jetpack;
import fr.wecraft.rebirth.suit.JetpackItem;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tableau de bord du bas de l'écran (d'après le schéma du 22/12) : deux ailes courbes autour de la barre d'outils.
 * À gauche la vie (barre segmentée qui monte en courbe vers la barre d'outils) et l'armure en losanges ; à droite
 * l'oxygène de la bonbonne et la faim ; au centre la température ; sous la barre d'outils le carburant.
 * Tout est tracé en pixels réels de l'écran (pas en pixels d'interface) pour des courbes et des filets fins.
 */
public final class VitalsHud implements LayeredDraw.Layer {
    static final int CY = 0xFF5FD6E6, TXT = 0xFFF2F6F8;
    static final int RED = 0xFFE23E4C, RED_HI = 0xFFFF8088, BLUE = 0xFF3D8FE0, BLUE_HI = 0xFF8CC8FF;
    static final int ARMOR = 0xFF4F9FE0, FOOD = 0xFF8C6418, FUEL = 0xFFF07A1E, FUEL_HI = 0xFFFFB060;
    private static final int CELLS = 10;

    public static boolean enabled() { return !RebirthClientConfig.SPEC.isLoaded() || RebirthClientConfig.HUD_REBIRTH.get(); }

    /* ================================================================ oxygène (consommation observée) */
    private static double lastAmount = -1, rate;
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
        if (lastAmount < 0) { lastAmount = amount; lastAt = now; }
        else if (now - lastAt >= 1000) {
            double drop = (lastAmount - amount) / ((now - lastAt) / 1000.0);
            if (drop > 1e-6) { rate = rate <= 0 ? drop : rate * 0.7 + drop * 0.3; lastDrop = now; }
            lastAmount = amount; lastAt = now;
        }
        boolean consuming = tank && now - lastDrop < 3500 && rate > 0;
        return new O2(amount, cap, tank, consuming, consuming ? amount / rate : 0);
    }

    /* ================================================================ chemins lissés */

    /** Polyligne fine (en pixels réels), longueurs cumulées. */
    static final class Path {
        final List<float[]> pts = new ArrayList<>();
        float[] cum;
        void add(float x, float y) { pts.add(new float[]{x, y}); }
        void done() {
            cum = new float[pts.size()];
            for (int i = 1; i < pts.size(); i++) cum[i] = cum[i - 1] + (float) Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[1] - pts.get(i - 1)[1]);
        }
        float len() { return cum[cum.length - 1]; }
        int seg(float s) { int i = 1; while (i < cum.length - 1 && cum[i] < s) i++; return i; }
        float[] at(float s) {
            s = Math.max(0, Math.min(len(), s));
            int i = seg(s); float a = cum[i - 1], b = cum[i], t = b > a ? (s - a) / (b - a) : 0;
            float[] p = pts.get(i - 1), q = pts.get(i);
            return new float[]{p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t};
        }
        /** Normale tournée vers le bas de l'écran. */
        float[] normal(float s) {
            int i = seg(Math.max(0, Math.min(len(), s)));
            float[] p = pts.get(i - 1), q = pts.get(i);
            float dx = q[0] - p[0], dy = q[1] - p[1], l = (float) Math.max(1e-6, Math.hypot(dx, dy));
            float nx = -dy / l, ny = dx / l;
            if (ny < 0) { nx = -nx; ny = -ny; }
            return new float[]{nx, ny};
        }
        float[] off(float s, float d) { float[] p = at(s), n = normal(s); return new float[]{p[0] + n[0] * d, p[1] + n[1] * d}; }
    }

    /** Aile (bord haut) : départ bas à l'extérieur, montée en S, palier au-dessus de la barre d'outils. dir = -1 gauche, +1 droite. */
    static Path wing(float cx, float sh, float s, int dir) {
        Path p = new Path();
        float[][] c = {{-160, -20}, {-136, -20}, {-123, -35}, {-101, -35}};
        for (int i = 0; i <= 40; i++) {
            float t = i / 40f, u = 1 - t;
            float x = u * u * u * c[0][0] + 3 * u * u * t * c[1][0] + 3 * u * t * t * c[2][0] + t * t * t * c[3][0];
            float y = u * u * u * c[0][1] + 3 * u * u * t * c[1][1] + 3 * u * t * t * c[2][1] + t * t * t * c[3][1];
            p.add((cx + dir * -x) * s, (sh + y) * s);
        }
        p.add((cx + dir * 29) * s, (sh - 35) * s);
        p.done();
        return p;
    }

    /* ================================================================ primitives */

    static void quad(GuiGraphics g, float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd) {
        float area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]);
        if (area > 0) { float[] t = b; b = d; d = t; int k = cb; cb = cd; cd = k; }
        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        vc.addVertex(m, a[0], a[1], 0).setColor(ca);
        vc.addVertex(m, b[0], b[1], 0).setColor(cb);
        vc.addVertex(m, c[0], c[1], 0).setColor(cc);
        vc.addVertex(m, d[0], d[1], 0).setColor(cd);
    }

    static void quad(GuiGraphics g, float[] a, float[] b, float[] c, float[] d, int col) { quad(g, a, b, c, d, col, col, col, col); }

    /** Bande le long du chemin entre s0 et s1, du bord d0 au bord d1 (distance le long de la normale), coupe biaisée. */
    static void band(GuiGraphics g, Path p, float s0, float s1, float d0, float d1, float slant, int top, int bottom) {
        int n = Math.max(1, (int) Math.ceil((s1 - s0) / 3f));
        for (int i = 0; i < n; i++) {
            float a = s0 + (s1 - s0) * i / n, b = s0 + (s1 - s0) * (i + 1) / n;
            float k0 = (d1 - d0) == 0 ? 0 : slant;
            float[] ta = p.off(a, d0), tb = p.off(b, d0), bb = p.off(b - k0, d1), ba = p.off(a - k0, d1);
            if (i == 0) ba = p.off(a - k0, d1);
            quad(g, ta, tb, bb, ba, top, top, bottom, bottom);
        }
    }

    static int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f)), gg = Math.min(255, (int) (((c >> 8) & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
        return (c & 0xFF000000) | r << 16 | gg << 8 | b;
    }

    /** Barre segmentée : 10 cellules biaisées, remplies depuis l'extérieur ; filet clair dessous. */
    static void bar(GuiGraphics g, Path p, float s, double f, int lo, int hi, boolean blink) {
        float T = 8 * s, gap = 1.8f * s, slant = 3f * s, px = Math.max(1, Math.round(s / 2.5f));
        float L = p.len(), cell = (L - gap * (CELLS - 1)) / CELLS;
        double filled = f * CELLS;
        for (int i = 0; i < CELLS; i++) {
            float s0 = i * (cell + gap), s1 = s0 + cell;
            double fill = Math.max(0, Math.min(1, filled - i));
            // cadre clair + intérieur sombre
            band(g, p, s0, s1, 0, T, slant, 0x88D6E2E8, 0x88D6E2E8);
            band(g, p, s0 + px * 1.4f, s1 - px * 1.4f, px, T - px, slant, 0xC00A1218, 0xC00A1218);
            if (fill > 0) {
                float e = s0 + (s1 - s0) * (float) fill;
                int glow = (lo & 0x00FFFFFF) | 0x28000000;
                band(g, p, s0, e, -1.6f * s, T + 1.6f * s, slant, glow, glow);
                band(g, p, s0, e, 0, T, slant, blink ? 0xFFFFFFFF : hi, blink ? 0xFFFFFFFF : lo);
                band(g, p, s0, e, 0, T * 0.22f, slant * 0.22f, 0x40FFFFFF, 0x10FFFFFF);
            }
        }
        // filet fin sous l'aile
        band(g, p, cell * 0.3f, L - cell * 0.15f, T + 2.6f * s, T + 2.6f * s + px, 0, 0x88E8F0F4, 0x88E8F0F4);
    }

    /** Losange (centre x,y ; demi-diagonale r) plein, à moitié (côté extérieur) ou vide. */
    static void diamond(GuiGraphics g, float x, float y, float r, int units, int color, int outerSide) {
        float[] t = {x, y - r}, l = {x - r, y}, b = {x, y + r}, rr = {x + r, y};
        if (units == 2) {
            quad(g, t, l, b, rr, color);
            quad(g, t, new float[]{x - r * 0.5f, y - r * 0.5f}, new float[]{x, y}, new float[]{x + r * 0.5f, y - r * 0.5f}, 0x50FFFFFF);
            return;
        }
        float k = 1.2f;
        quad(g, t, l, b, rr, units == 1 ? color : 0xCC9FC4E0);
        quad(g, new float[]{x, y - r + k * 1.4f}, new float[]{x - r + k * 1.4f, y}, new float[]{x, y + r - k * 1.4f}, new float[]{x + r - k * 1.4f, y}, 0xD0081016);
        if (units == 1) {   // moitié extérieure pleine
            float sx = outerSide < 0 ? -1 : 1;
            quad(g, t, new float[]{x, y + r}, new float[]{x + sx * r, y}, new float[]{x, y - r}, color);
        }
    }

    static void diamonds(GuiGraphics g, Path p, float s, int v, int color, int outerSide) {
        float L = p.len(), gap = 2 * s, cell = (L - gap * (CELLS - 1)) / CELLS;
        for (int i = 0; i < CELLS; i++) {
            float[] c = p.off(i * (cell + gap) + cell / 2, -6.2f * s);
            diamond(g, c[0], c[1], 3.3f * s, Math.max(0, Math.min(2, v - i * 2)), color, outerSide);
        }
    }

    /** Texte à l'échelle de l'interface, positionné en pixels réels. */
    static void text(GuiGraphics g, Font f, String k, int kc, String v, float x, float y, float s, boolean right) {
        String a = k + " ";
        float w = (f.width(a) + f.width(v)) * s;
        g.pose().pushPose();
        g.pose().translate(right ? x - w : x, y, 0);
        g.pose().scale(s, s, 1);
        g.drawString(f, a, 0, 0, kc, true);
        g.drawString(f, v, f.width(a), 0, TXT, true);
        g.pose().popPose();
    }

    /** Libellé couché le long de l'aile (centré sur le point, lisible de gauche à droite). */
    static void along(GuiGraphics g, Font f, String k, int kc, String v, Path p, float at, float dist, float s) {
        float[] c = p.off(at, dist);
        float[] a = p.at(Math.max(0, at - 6 * s)), b = p.at(Math.min(p.len(), at + 6 * s));
        float dx = b[0] - a[0], dy = b[1] - a[1];
        if (dx < 0) { dx = -dx; dy = -dy; }
        float ang = (float) Math.atan2(dy, dx);
        String key = k + " ";
        float w = (f.width(key) + f.width(v)) * s;
        g.pose().pushPose();
        g.pose().translate(c[0], c[1], 0);
        g.pose().mulPose(new org.joml.Quaternionf().rotateZ(ang));
        g.pose().translate(-w / 2f, -4 * s, 0);
        g.pose().scale(s, s, 1);
        g.drawString(f, key, 0, 0, kc, true);
        g.drawString(f, v, f.width(key), 0, TXT, true);
        g.pose().popPose();
    }

    /** Température ressentie : la pièce, sinon le vide ou le climat du lieu. */
    static float temperature(Minecraft mc, Player p) {
        var env = ClientEnvironment.current();
        if (env != null && env.inCompartment() && !Float.isNaN(env.tempC())) return env.tempC();
        String dim = p.level().dimension().location().getPath();
        if (dim.contains("space") || dim.contains("hyperspace") || dim.contains("orbit")) return -270;
        if (env != null && env.managed() && env.pressureKPa() < 5) return -150;
        return Math.round(p.level().getBiome(p.blockPosition()).value().getBaseTemperature() * 25f);
    }

    /* ================================================================ rendu */

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!enabled() || p == null || mc.options.hideGui || p.isSpectator() || mc.getDebugOverlay().showDebugScreen()) return;
        float s = (float) mc.getWindow().getGuiScale();
        float cx = g.guiWidth() / 2f, sh = g.guiHeight();
        Font font = mc.font;
        int tick = p.tickCount;
        boolean survival = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        Path L = wing(cx, sh, s, -1), R = wing(cx, sh, s, 1);
        String hpTxt = "", o2Txt = "", o2Key = "O²";
        int food = p.getFoodData().getFoodLevel(), armor = p.getArmorValue();
        JsonObject d = ClientHealth.get(p.getId());
        if (survival) {
            double hf = p.getHealth() / Math.max(1, p.getMaxHealth());
            JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
            if (parts != null && !parts.isEmpty()) {
                double tot = 0, max = 0;
                for (var e : parts) { tot += e.getAsJsonObject().get("hp").getAsDouble(); max += e.getAsJsonObject().get("max").getAsDouble(); }
                hf = Math.min(hf, tot / Math.max(1, max));
            }
            bar(g, L, s, hf, RED, RED_HI, hf < 0.25 && (tick / 8) % 2 == 0);
            diamonds(g, L, s, armor, ARMOR, -1);
            hpTxt = Integer.toString((int) Math.round(hf * p.getMaxHealth()));
            O2 o = oxygen(p);
            boolean water = !o.tank() && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            double of = water ? Math.max(0, p.getAirSupply()) / (double) p.getMaxAirSupply() : o.tank() ? o.amount() / Math.max(1e-9, o.cap()) : 0;
            bar(g, R, s, of, of < 0.2 ? 0xFFD83040 : BLUE, of < 0.2 ? 0xFFFF7070 : BLUE_HI, of < 0.15 && (o.consuming() || water) && (tick / 8) % 2 == 0);
            diamonds(g, R, s, food, FOOD, 1);
            if (water) { o2Key = "SOUFFLE"; o2Txt = Math.round(of * 100) + " %"; }
            else if (!o.tank()) o2Txt = "EXT";
            else if (o.consuming()) o2Txt = String.format(Locale.ROOT, "%02d:%02d", (int) (o.seconds() / 60), (int) (o.seconds() % 60));
            else o2Txt = Integer.toString((int) Math.round(of * 20));
        }
        // --- température (trapèze au centre)
        float t = temperature(mc, p);
        int tc = t < 5 ? 0xFF6FB8FF : t > 30 ? 0xFFFF5A4A : t > 25 ? 0xFFF5A83A : 0xFFB8343C;
        {
            float y0 = (sh - 39) * s, y1 = (sh - 27.5f) * s, wt = 16 * s, wb = 23 * s, X = cx * s;
            quad(g, new float[]{X - wt, y0}, new float[]{X - wb, y1}, new float[]{X + wb, y1}, new float[]{X + wt, y0}, shade(tc, 1.05f));
            float k = 1.3f;
            quad(g, new float[]{X - wt + k, y0 + k}, new float[]{X - wb + k * 2.2f, y1 - k}, new float[]{X + wb - k * 2.2f, y1 - k}, new float[]{X + wt - k, y0 + k},
                    (shade(tc, 0.45f) & 0x00FFFFFF) | 0xE0000000, (shade(tc, 0.3f) & 0x00FFFFFF) | 0xE0000000, (shade(tc, 0.3f) & 0x00FFFFFF) | 0xE0000000, (shade(tc, 0.45f) & 0x00FFFFFF) | 0xE0000000);
        }
        // --- carburant sous la barre d'outils
        ItemStack jp = Jetpack.stack(p);
        double ff = jp.isEmpty() ? -1 : JetpackItem.fuel(jp) / JetpackItem.CAPACITY;
        if (ff >= 0) {
            float x0 = (cx - 91) * s, x1 = (cx + 91) * s, y0 = (sh - 5) * s, y1 = (sh - 0.6f) * s, k = (y1 - y0);
            quad(g, new float[]{x0 + k, y0}, new float[]{x0, y1}, new float[]{x1 - k, y1}, new float[]{x1, y0}, 0xC00A1218);
            float xe = x0 + (x1 - x0) * (float) Math.max(0, Math.min(1, ff));
            if (xe > x0 + k) quad(g, new float[]{x0 + k, y0}, new float[]{x0, y1}, new float[]{xe - k, y1}, new float[]{xe, y0},
                    ff < 0.15 && (tick / 8) % 2 == 0 ? 0xFFFFFFFF : FUEL_HI, FUEL, FUEL, FUEL_HI);
        }
        g.flush();
        // --- textes
        if (survival) {
            float ramp = L.cum[17];
            along(g, font, "VIE", 0xFFFF7A82, hpTxt, L, ramp, 8 * s + 8.5f * s, s);
            if (armor > 0) along(g, font, "ARMURE", 0xFF8CC8FF, Integer.toString(armor), L, L.cum[30], -6.2f * s - 12.5f * s, s);
            along(g, font, o2Key, 0xFF8CC8FF, o2Txt, R, ramp, 8 * s + 8.5f * s, s);
            along(g, font, "FAIM", 0xFFD8A040, Integer.toString(food), R, R.cum[30], -6.2f * s - 12.5f * s, s);
            // silhouette des blessures, sang, symptômes
            JsonArray parts = d == null ? null : d.getAsJsonArray("parts");
            if (parts != null) {
                g.pose().pushPose();
                g.pose().scale(s, s, 1);
                int bx = (int) (cx - 174), by = (int) (sh - 42);
                ClientHealth.drawBody(g, bx, by, 1, parts, -1, tick);
                double blood = d.get("blood").getAsDouble() / 5000.0;
                if (blood < 0.95) { g.fill(bx - 1, by + 18, bx + 9, by + 19, 0xAA0A1418); g.fill(bx - 1, by + 18, bx - 1 + (int) (10 * blood), by + 19, blood > 0.7 ? 0xFFB01E30 : (tick / 6) % 2 == 0 ? 0xFFFF3040 : 0xFF701020); }
                JsonArray sym = d.getAsJsonArray("symptoms");
                String line = d.get("morphine").getAsInt() > 0 ? "Sous morphine" : "";
                if (!sym.isEmpty()) { StringBuilder sb = new StringBuilder(); for (var x : sym) { if (sb.length() > 0) sb.append(" · "); sb.append(x.getAsString()); } line = line.isEmpty() ? sb.toString() : line + " · " + sb; }
                if (!line.isEmpty()) g.drawString(font, line, bx, (int) (sh - 70), 0xFFF5A83A, true);
                g.pose().popPose();
            }
        }
        String ts = Math.round(t) + "°";
        g.pose().pushPose();
        g.pose().translate(cx * s - font.width(ts) * s / 2f, (sh - 36.6f) * s, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, ts, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        if (ff >= 0) {
            String fs = "carburant : " + Math.round(ff * 100) + "%";
            float sc = Math.max(1, Math.round(s * 0.5f));
            g.pose().pushPose();
            g.pose().translate(cx * s - font.width(fs) * sc / 2f, (sh - 2.8f) * s - 4 * sc, 0);
            g.pose().scale(sc, sc, 1);
            g.drawString(font, fs, 0, 0, 0xFFFFF2E4, true);
            g.pose().popPose();
        }
        g.pose().popPose();
    }
}
