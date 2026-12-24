package fr.wecraft.rebirth.client;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.chip.ChipUi;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Départ annoncé, côté client : texte affiché sur tous les écrans du vaisseau et, pour les personnes dehors, bannière de
 * puce impossible à masquer. Le compte à rebours avance entre deux messages du serveur.
 */
public final class ClientJump {
    private ClientJump() {}

    public static final ResourceLocation LAYER = RebirthMod.id("jump_call");
    private static int left;
    private static long at;
    private static String to = "";
    private static boolean out;

    public static void on(JsonObject o) {
        left = o.has("left") ? o.get("left").getAsInt() : 0; at = System.currentTimeMillis();
        to = ChipData.str(o, "to", ""); out = ChipData.bool(o, "out");
    }

    public static void clear() { left = 0; }
    /** Secondes restantes, 0 si aucun départ n'est annoncé. */
    public static int left() { long e = (System.currentTimeMillis() - at) / 1000; return left <= 0 || e > 5 ? 0 : (int) Math.max(1, left - e); }
    public static String to() { return to; }
    public static String clock() { int s = left(); return String.format("%d:%02d", s / 60, s % 60); }

    public static void hud(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (!out || left() == 0 || mc.player == null) return;
        boolean blink = (mc.player.tickCount / 8) % 2 == 0, late = left() <= 60;
        int c = late ? ChipUi.RED : ChipUi.AMB, h = 40, y = 44;
        String t = clock(), sub = "Veuillez regagner le vaisseau" + (to.isEmpty() ? "" : " · cap sur " + to);
        int tw = Math.round(ChipUi.font().width(t) * 1.7f);
        int w = Math.min(g.guiWidth() - 16, Math.max(220, 30 + ChipUi.smallWidth(sub) + 18 + tw + 14)), x = (g.guiWidth() - w) / 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);   // par-dessus les écrans ouverts
        Gfx.glow(g, x, y, w, h, 8, (c & 0xFFFFFF) | (blink ? 0x70000000 : 0x30000000), 9);
        Gfx.roundRect(g, x, y, w, h, 8, 0xE8240D0D, 0xF0140707);
        Gfx.roundStroke(g, x, y, w, h, 8, Math.max(1f, Gfx.scale() * 0.5f), c);
        ChipUi.icon(g, ChipUi.Icon.ALERT, x + 12, y + 14, blink ? c : 0xFFFFFFFF);
        ChipUi.text(g, "Saut imminent", x + 30, y + 8, 0xFFFFFFFF);
        ChipUi.small(g, sub, x + 30, y + 23, 0xFFF1D9D0);
        g.pose().pushPose();
        g.pose().translate(x + w - 14 - tw, y + 13, 0); g.pose().scale(1.7f, 1.7f, 1);
        g.drawString(ChipUi.font(), t, 0, 0, c, false);
        g.pose().popPose();
        g.pose().popPose();
    }
}
