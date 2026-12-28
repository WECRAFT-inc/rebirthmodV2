package fr.wecraft.rebirth.client.health;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/** À gauche des jauges, seulement quand quelque chose ne va pas : la silhouette et ses parties touchées, et les jauges d'asphyxie et de surpression. */
public class BodyHud implements LayeredDraw.Layer {
    /** Captures de contrôle : affiché même en créatif. */
    public static boolean essai;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.gameMode == null || !essai && !mc.gameMode.canHurtPlayer() || mc.getDebugOverlay().showDebugScreen()) return;
        JsonObject d = ClientHealth.get(mc.player.getId());
        if (d == null || d.get("sain").getAsBoolean()) return;
        float u = 1.9f, x = Math.max(6, g.guiWidth() / 2f - 196), y = g.guiHeight() - ClientHealth.H * u - 8; long t = mc.player.tickCount;
        Gfx.roundRect(g, x - 4, y - 4, 8 * u + 8, ClientHealth.H * u + 8, 4, 0xB80F171C, 0xC8080D11);
        ClientHealth.drawBody(g, x, y, u, d.getAsJsonArray("parts"), -1, t);
        float yy = y - 9;
        yy = critique(g, mc, "SURPRESSION", d.get("pression").getAsFloat(), 0xFFB98CFF, x - 4, yy, t);
        critique(g, mc, "ASPHYXIE", d.get("asphyxie").getAsFloat(), 0xFF7CC4FF, x - 4, yy, t);
    }
    private static float critique(GuiGraphics g, Minecraft mc, String nom, float f, int c, float x, float y, long t) {
        if (f < 0.01f) return y;
        int k = f > .6f && t / 5 % 2 == 0 ? 0xFFFF4A5E : c; float w = 74;
        Gfx.para(g, x + 2, y, w, 4, 3, 0xD0262E35, 0xD01A2026); if (f > .03f) Gfx.para(g, x + 2, y, w * Math.min(1, f), 4, 3, Gfx.mix(k, 0xFFFFFFFF, .15f), Gfx.mix(k, 0xFF05090C, .2f));
        g.pose().pushPose(); g.pose().translate(x + 4, y - 6.5f, 0); g.pose().scale(.62f, .62f, 1); Gfx.text(g, mc.font, nom, .8f, .8f, 0x90000000, true); Gfx.text(g, mc.font, nom, 0, 0, k, true); g.pose().popPose();
        return y - 15;
    }
}
