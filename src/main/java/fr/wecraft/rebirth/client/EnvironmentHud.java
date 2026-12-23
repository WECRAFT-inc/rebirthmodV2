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

/**
 * Atmosphère du compartiment (état, pression, O₂, CO₂, gravité). Elle n'est plus affichée seule à l'écran : c'est un
 * widget de la puce ({@link #widget}). Sans surimpression de la puce, seul un voyant d'alerte reste visible.
 */
public class EnvironmentHud implements LayeredDraw.Layer {
    private static final int OK = 0x7CFC9A;
    private static final int WARN = 0xFFD24A;
    private static final int DANGER = 0xFF5555;
    private static final int TEXT = 0xE0E6F0;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        // les infos d'atmosphère vivent dans la puce (widget) ; rien ici
    }

    /** Niveau d'alerte de l'air respiré : 0 bon, 1 à surveiller, 2 danger ; -1 hors zone gérée. */
    public static int alert() {
        EnvironmentPayload env = ClientEnvironment.current();
        if (env == null || !env.managed()) return -1;
        float p = env.pressureKPa(), o2 = env.o2KPa(), co2 = env.co2KPa();
        if (p < RebirthConfig.DECOMPRESSION_KPA.get() || o2 < RebirthConfig.SEVERE_HYPOXIA_KPA.get() || co2 > RebirthConfig.CO2_TOXIC_KPA.get()) return 2;
        if (p < RebirthConfig.LOW_PRESSURE_KPA.get() || o2 < RebirthConfig.HYPOXIA_KPA.get() || co2 > RebirthConfig.CO2_WARNING_KPA.get()) return 1;
        return 0;
    }

    /** Widget de la puce : lignes d'atmosphère dans un panneau de largeur w ; renvoie la hauteur dessinée (0 si rien). */
    public static int widget(GuiGraphics g, int px, int py, int w) {
        Minecraft mc = Minecraft.getInstance();
        EnvironmentPayload env = ClientEnvironment.current();
        if (env == null || !env.managed()) return 0;

        Font font = fr.wecraft.rebirth.client.ui.UiFont.get();
        int lh = font.lineHeight + 1;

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

        int ph = 16 + (lines.length - 1) * lh + 4;
        int a = alert();
        int acc = a == 2 ? 0xFFFF5555 : a == 1 ? 0xFFFFD24A : 0xFF3FB6C8;
        fr.wecraft.rebirth.client.chip.ChipUi.panel(g, px, py, w, ph, acc);
        fr.wecraft.rebirth.client.chip.ChipUi.caps(g, "Atmosphère", px + 6, py + 6, acc);
        g.drawString(font, lines[0], px + w - 6 - font.width(lines[0]), py + 5, 0xFF000000 | colors[0], false);
        for (int i = 1; i < lines.length; i++) g.drawString(font, lines[i], px + 6, py + 16 + (i - 1) * lh, 0xFF000000 | colors[i], false);
        return ph;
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
