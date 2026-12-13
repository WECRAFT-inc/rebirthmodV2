package fr.wecraft.rebirth.client;

import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.network.ClientEnvironment;
import fr.wecraft.rebirth.network.EnvironmentPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/** Petit panneau en haut à gauche : O2, pression, CO2, gravité, état du compartiment. */
public class EnvironmentHud implements LayeredDraw.Layer {
    private static final int OK = 0x7CFC9A;
    private static final int WARN = 0xFFD24A;
    private static final int DANGER = 0xFF5555;
    private static final int TEXT = 0xE0E6F0;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.getDebugOverlay().showDebugScreen()) return;
        EnvironmentPayload env = ClientEnvironment.current();
        if (env == null || !env.managed()) return;

        Font font = mc.font;
        int x = 6, y = 6, lh = font.lineHeight + 2;

        float p = env.pressureKPa();
        Component title;
        int titleColor;
        if (env.inCompartment()) {
            title = Component.translatable("hud.rebirth.status." + statusKey(env.status()));
            titleColor = env.status() == 1 ? OK : DANGER;
        } else if (p < 1f) {
            title = Component.translatable("hud.rebirth.space");
            titleColor = DANGER;
        } else {
            title = Component.translatable("hud.rebirth.open_air");
            titleColor = TEXT;
        }
        float o2 = env.o2KPa();
        float co2 = env.co2KPa();

        Component[] lines = {
                title,
                Component.translatable("hud.rebirth.pressure", f1(p)),
                Component.translatable("hud.rebirth.o2", f1(o2), p > 0 ? f0(o2 / p * 100) : "0"),
                Component.translatable("hud.rebirth.co2", f2(co2)),
                gravityLine(env),
        };
        int[] colors = {
                titleColor,
                level(p, RebirthConfig.DECOMPRESSION_KPA.get(), RebirthConfig.LOW_PRESSURE_KPA.get()),
                level(o2, RebirthConfig.SEVERE_HYPOXIA_KPA.get(), RebirthConfig.HYPOXIA_KPA.get()),
                co2 > RebirthConfig.CO2_TOXIC_KPA.get() ? DANGER : co2 > RebirthConfig.CO2_WARNING_KPA.get() ? WARN : TEXT,
                gColor(env.gravity()),
        };

        int width = 0;
        for (Component c : lines) width = Math.max(width, font.width(c));
        int pw = width + 10, ph = lines.length * lh + 6;
        double ax = RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.ALERTS_X.get() : 0, ay = RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.ALERTS_Y.get() : 0;
        int px = (int) Math.round(ax * (g.guiWidth() - pw)), py = (int) Math.round(ay * (g.guiHeight() - ph));
        x = px + 6; y = py + 4;
        RebirthHud.panel(g, px, py, pw, ph);
        for (int i = 0; i < lines.length; i++) {
            g.drawString(font, lines[i], x, y + i * lh, colors[i], true);
        }
    }

    private static Component gravityLine(EnvironmentPayload env) {
        String dir = env.gravityDirection();
        if (dir.isEmpty() || dir.equals("down")) {
            return Component.translatable("hud.rebirth.gravity", f2(env.gravity()));
        }
        Component dirName = dir.contains(",")
                ? Component.literal(dir)
                : Component.translatable("hud.rebirth.direction." + dir);
        return Component.translatable("hud.rebirth.gravity.directed", f2(env.gravity()), dirName);
    }

    private static int gColor(double g) {
        if (g > RebirthConfig.G_GREYOUT.get()) return DANGER;
        if (g > RebirthConfig.G_HEAVY.get()) return WARN;
        return TEXT;
    }

    private static int level(double v, double danger, double warn) {
        return v < danger ? DANGER : v < warn ? WARN : OK;
    }

    private static String statusKey(int status) {
        return switch (status) {
            case 1 -> "sealed";
            case 2 -> "breached";
            default -> "unscanned";
        };
    }

    private static String f0(double v) { return String.format(Locale.ROOT, "%.0f", v); }
    private static String f1(double v) { return String.format(Locale.ROOT, "%.1f", v); }
    private static String f2(double v) { return String.format(Locale.ROOT, "%.2f", v); }
}
