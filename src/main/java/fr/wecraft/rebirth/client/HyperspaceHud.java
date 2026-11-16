package fr.wecraft.rebirth.client;

import java.util.Locale;

import fr.wecraft.rebirth.space.ClientHyperspace;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Encart en haut de l'écran pendant le saut : titre, compte à rebours (HH:MM:SS ou MM:SS) et barre de progression.
 * Apparaît en fondu 3 s après le lancement, disparaît à l'arrivée.
 */
public class HyperspaceHud implements LayeredDraw.Layer {
    private static final int ACCENT = 0x7FE7FF;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        long t = ClientHyperspace.elapsed();
        long remaining = ClientHyperspace.remainingMillis(t);
        if (remaining < 0) return;

        long shown = t - Hyperspace.TIMER_DELAY_MS;
        float fade = Mth.clamp(shown / 600.0F, 0.0F, 1.0F);
        float pulse = 0.65F + 0.35F * Mth.sin(t / 220.0F);
        Font font = mc.font;

        String time = format(remaining);
        Component title = Component.translatable("hud.rebirth.hyperspace.title");
        // Les sauts durent plusieurs minutes : après 15 s, le compteur se fait discret.
        int timeScale = shown > 15000 ? 1 : 2;
        int width = Math.max(font.width(title) + 24, font.width(time) * timeScale + 40);
        int height = timeScale == 1 ? 36 : 46;
        int x = (g.guiWidth() - width) / 2;
        int y = 6;

        int bg = ((int) (0xC0 * fade) << 24) | 0x05101C;
        int border = ((int) (255 * fade * pulse) << 24) | ACCENT;
        g.fill(x, y, x + width, y + height, bg);
        // Cadre et coins accentués
        g.fill(x, y, x + width, y + 1, border);
        g.fill(x, y + height - 1, x + width, y + height, border);
        g.fill(x, y, x + 1, y + height, border);
        g.fill(x + width - 1, y, x + width, y + height, border);
        int corner = ((int) (255 * fade) << 24) | 0xFFFFFF;
        for (int[] c : new int[][]{{x, y}, {x + width - 6, y}, {x, y + height - 2}, {x + width - 6, y + height - 2}}) {
            g.fill(c[0], c[1], c[0] + 6, c[1] + 2, corner);
        }

        int textAlpha = Math.max(4, (int) (255 * fade)) << 24;
        g.drawString(font, title, x + (width - font.width(title)) / 2, y + 5, textAlpha | ACCENT, false);

        g.pose().pushPose();
        g.pose().translate(x + (width - font.width(time) * timeScale) / 2.0F, y + 16, 0);
        g.pose().scale(timeScale, timeScale, 1);
        g.drawString(font, time, 0, 0, textAlpha | 0xFFFFFF, true);
        g.pose().popPose();

        // Barre de progression du trajet
        long total = ClientHyperspace.durationMillis();
        float progress = total <= 0 ? 1 : 1.0F - remaining / (float) total;
        int barX = x + 8, barY = y + height - 7, barW = width - 16;
        g.fill(barX, barY, barX + barW, barY + 2, ((int) (0x60 * fade) << 24) | 0xFFFFFF);
        g.fill(barX, barY, barX + (int) (barW * progress), barY + 2, ((int) (255 * fade) << 24) | ACCENT);
    }

    private static String format(long millis) {
        long s = (millis + 999) / 1000;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec) : String.format(Locale.ROOT, "%02d:%02d", m, sec);
    }
}
