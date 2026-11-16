package fr.wecraft.rebirth.client.health;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/**
 * Remplace les cœurs : petite silhouette à gauche de la barre d'action (couleur par partie, fractures, saignements),
 * volume sanguin et symptômes ressentis. H : fiche détaillée.
 */
public class BodyHud implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        JsonObject d = ClientHealth.get(mc.player.getId());
        if (d == null) return;
        int sw = g.guiWidth(), sh = g.guiHeight();
        int u = 2;
        int x = sw / 2 - 91 - 4 * u - 26, y = sh - 16 * u - 4;
        JsonArray parts = d.getAsJsonArray("parts");
        g.fill(x - 3, y - 3, x + 8 * u + 3, y + 16 * u + 2, 0x66000000);
        ClientHealth.drawBody(g, x, y, u, parts, -1, mc.player.tickCount);
        // Barre de vie globale (fine) à la place des cœurs
        int bx = sw / 2 - 91, by = sh - 39;
        double tot = 0, max = 0;
        for (var e : parts) { tot += e.getAsJsonObject().get("hp").getAsDouble(); max += e.getAsJsonObject().get("max").getAsDouble(); }
        double f = tot / Math.max(1, max);
        g.fill(bx, by + 1, bx + 81, by + 6, 0xAA0A1418);
        g.fill(bx + 1, by + 2, bx + 1 + (int) (79 * f), by + 5, ClientHealth.color(f));
        double blood = d.get("blood").getAsDouble() / 5000.0;
        g.fill(bx, by + 6, bx + 81, by + 9, 0xAA0A1418);
        g.fill(bx + 1, by + 7, bx + 1 + (int) (79 * blood), by + 8, blood > 0.7 ? 0xFFB01E30 : (mc.player.tickCount / 6) % 2 == 0 ? 0xFFFF3040 : 0xFF701020);
        var font = mc.font;
        JsonArray sym = d.getAsJsonArray("symptoms");
        String line = d.get("morphine").getAsInt() > 0 ? "Sous morphine" : "";
        if (!sym.isEmpty()) { StringBuilder sb = new StringBuilder(); for (var s : sym) { if (sb.length() > 0) sb.append(" · "); sb.append(s.getAsString()); } line = line.isEmpty() ? sb.toString() : line + " · " + sb; }
        if (!line.isEmpty()) g.drawString(font, line, bx, by - 9, 0xFFF5A83A, true);
    }
}
