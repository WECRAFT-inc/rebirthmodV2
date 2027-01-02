package fr.wecraft.rebirth.client.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.util.FormattedCharSequence;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

/** Surimpression de la puce : horloge et quart, alertes, appels, GPS (modèle 3D du vaisseau), canaux. */
public class ChipHud implements LayeredDraw.Layer {
    static final int W = 172;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof ChipScreen) return;
        if (!ClientChip.overlay()) { indicator(g, mc); return; }
        float time = (mc.player.tickCount + delta.getGameTimeDeltaPartialTick(false)) / 20f;
        int x = g.guiWidth() - W - 8, y = 8;
        if (!ChipCams.pinned.isEmpty()) {
            int ch = W * 54 / 96;
            panel(g, x - 3, g.guiHeight() - ch - 14, W + 6, ch + 6, AMB);
            ChipCams.draw(g, ChipCams.pinned, x, g.guiHeight() - ch - 11, W, ch);
        }
        JsonObject d = ClientChip.data;
        boolean chip = ChipData.bool(d, "chip");
        ClientChip.Clock c = ClientChip.clock();

        // ---- en-tête : puce, nom, heure, phase, quart
        int h = chip ? 52 : 40;
        panel(g, x, y, W, h, CY);
        icon(g, Icon.CHIP, x + 6, y + 6, CY);
        caps(g, "Puce", x + 18, y + 6, CY);
        JsonObject me = ClientChip.me();
        String name = chip ? ChipData.str(me, "n", "") : "Aucune puce valide";
        text(g, trim(name, W - 70), x + 18, y + 14, chip ? TXT : RED);
        g.pose().pushPose(); g.pose().translate(x + W - 6 - Math.round(font().width(c.time()) * 1.5f), y + 6, 0); g.pose().scale(1.5f, 1.5f, 1);
        g.drawString(font(), c.time(), 0, 0, TXT, false); g.pose().popPose();
        dot(g, x + 7, y + 27, c.color());
        caps(g, c.phase(), x + 14, y + 26, c.color());
        if (chip) {
            small(g, trim(c.shift() + (c.cycle().isEmpty() ? "" : " · " + c.cycle()), Math.round((W - 12) / 0.8f)), x + 6, y + 36, MUTED);
            bar(g, x + 6, y + 44, W - 12, 3, c.onDuty() ? 1 - c.frac() : 0, c.onDuty() ? (c.frac() > 0.9f ? AMB : CY) : FAINT);
        }
        y += h + 5;
        // ---- liaison avec le vaisseau, dès qu'elle n'est plus nette
        if (mal()) {
            JsonObject n = ClientChip.app("signal"); double q = q(); int col = q >= 0.25 ? AMB : RED; String conseil = conseil();
            panel(g, x, y, W, conseil.isEmpty() ? 18 : 28, col); barres(g, x + 6, y + 5, q, col);
            caps(g, q >= 0.8 ? "Signal correct" : q >= 0.25 ? "Signal faible" : q > 0.01 ? "Signal presque perdu" : "Aucun signal", x + 22, y + 6, col);
            double lat = n.has("lat") ? n.get("lat").getAsDouble() : 0; String t = Math.round(q * 100) + " %" + (lat >= 1 ? " · " + Math.round(lat) + " s" : ""); small(g, t, x + W - 6 - smallWidth(t), y + 7, MUTED);
            if (!conseil.isEmpty()) small(g, conseil, x + 6, y + 18, TXT);
            y += conseil.isEmpty() ? 23 : 33;
        }
        // ---- atmosphère (widget)
        int ah = fr.wecraft.rebirth.client.EnvironmentHud.widget(g, x, y, W);
        if (ah > 0) y += ah + 5;
        if (!chip) { hints(g, x, y); return; }

        // ---- mobilisations
        for (JsonElement e : ClientChip.arr("mob")) {
            JsonObject m = e.getAsJsonObject();
            boolean acked = ChipData.bool(m, "acked");
            int col = acked ? AMB : ((int) (time * 3) % 2 == 0 ? RED : 0xFFB02020);
            var lines = wrap(ChipData.str(m, "text", ""), W - 14);
            int hh = 22 + lines.size() * 10 + (acked ? 0 : 8);
            panel(g, x, y, W, hh, col);
            if (!acked) g.fill(x + 1, y + 1, x + W - 1, y + hh - 1, 0x30FF2020);
            icon(g, Icon.ALERT, x + 6, y + 5, col);
            caps(g, acked ? "Mobilisation · réponse envoyée" : "Mobilisation", x + 18, y + 6, col);
            int ly = y + 17;
            for (FormattedCharSequence l : lines) { g.drawString(font(), l, x + 6, ly, TXT, false); ly += 10; }
            if (!acked) small(g, "[" + key(ClientChip.MENU_KEY) + "] répondre « J'arrive »", x + 6, y + hh - 9, MUTED);
            y += hh + 5;
        }
        // ---- appels
        for (JsonElement e : ClientChip.arr("calls")) {
            JsonObject k = e.getAsJsonObject();
            String st = ChipData.str(k, "state", "");
            boolean ring = st.equals("in");
            int col = ring ? ((int) (time * 2) % 2 == 0 ? AMB : 0xFFB07A20) : st.equals("active") ? GREEN : CY;
            panel(g, x, y, W, 30, col);
            icon(g, Icon.PHONE, x + 6, y + 6, col);
            caps(g, switch (st) { case "in" -> "Appel entrant"; case "out" -> "Appel en cours…"; case "queue" -> "Attente du standard"; default -> "En communication"; }, x + 18, y + 7, col);
            text(g, trim(ChipData.str(k, "peer", ""), W - 14), x + 6, y + 17, TXT);
            if (st.equals("active")) small(g, since(ChipData.str(k, "t", "0")), x + W - 28, y + 7, MUTED);
            y += 35;
        }
        JsonArray board = ClientChip.arr("board");
        if (!board.isEmpty()) {
            panel(g, x, y, W, 18, AMB);
            icon(g, Icon.PHONE, x + 6, y + 5, AMB);
            caps(g, "Standard · " + board.size() + " en attente", x + 18, y + 6, AMB);
            y += 23;
        }
        // ---- GPS
        if (ClientChip.gpsActive()) {
            int vh = 104;
            panel(g, x, y, W, vh + 26, CY);
            icon(g, Icon.PIN, x + 6, y + 5, CY);
            caps(g, "GPS", x + 18, y + 6, CY);
            text(g, trim(ClientChip.gpsTarget, W - 50), x + 38, y + 4, TXT);
            if (!ClientChip.gpsStatus.isEmpty()) small(g, trim(ClientChip.gpsStatus, Math.round((W - 12) / 0.8f)), x + 6, y + 15, AMB);
            Ship3D.render(g, x + 3, y + 23, W - 6, vh, mc.player.getYRot(), 52, 1f,
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), ClientChip.path, time);
            y += vh + 31;
        }
        // ---- canaux
        y = channel(g, x, y, "Canal général", ClientChip.arr("general"), 2);
        if (ChipData.bool(me, "crew")) y = channel(g, x, y, "Canal équipage", ClientChip.arr("crew"), 2);
        hints(g, x, y);
    }

    /** Qualité de la liaison avec le vaisseau, 0 à 1 (dernier relevé du serveur). */
    private static double q() { JsonObject n = ClientChip.app("signal"); return n.has("q") ? n.get("q").getAsDouble() : 1; }
    private static boolean mal() { return q() < 0.97; }
    private static String conseil() {
        String via = ChipData.str(ClientChip.app("signal"), "via", "");
        return via.equals("faible") || via.equals("balise") ? "Posez une antenne relais à découvert." : via.equals("espace") && q() < 0.5 ? "Le vaisseau s'éloigne." : via.equals("absent") ? "Le vaisseau n'est plus dans ce système." : "";
    }
    /** Cinq barres qui montent, allumées selon la qualité. */
    private static void barres(GuiGraphics g, int x, int y, double q, int col) { for (int i = 0; i < 5; i++) { int h = 2 + i * 3 / 2; g.fill(x + i * 3, y + 8 - h, x + i * 3 + 2, y + 8, q > i * 0.2 + 0.02 ? col : 0x50FFFFFF); } }

    /** Surimpression masquée : un petit voyant dit l'état de la puce, l'alerte d'air éventuelle, et comment l'ouvrir. */
    private static void indicator(GuiGraphics g, Minecraft mc) {
        boolean chip = ChipData.bool(ClientChip.data, "chip");
        int a = fr.wecraft.rebirth.client.EnvironmentHud.alert();
        boolean calls = !ClientChip.arr("calls").isEmpty() || !ClientChip.arr("mob").isEmpty();
        float t = mc.player.tickCount / 20f;
        int col = a == 2 ? ((int) (t * 3) % 2 == 0 ? RED : 0xFFB02020) : a == 1 || calls ? AMB : chip ? CY : FAINT;
        String s = (chip ? "Puce" : "Aucune puce") + (a == 2 ? " · AIR DANGEREUX" : a == 1 ? " · air à surveiller" : "") + (calls ? " · appel / alerte" : "")
                + "   [" + key(ClientChip.OVERLAY_KEY) + "] afficher";
        int w = smallWidth(s) + 26, x = g.guiWidth() - w - 6, y = 6;
        panel(g, x, y, w, 14, col);
        icon(g, Icon.CHIP, x + 5, y + 3, col);
        small(g, s, x + 18, y + 4, col == FAINT ? MUTED : TXT);
        if (!mal()) return;
        double q = q(); int c = q >= 0.25 ? AMB : RED; String m = "Signal " + Math.round(q * 100) + " %" + (conseil().isEmpty() ? "" : " · " + conseil());
        int w2 = smallWidth(m) + 30, x2 = g.guiWidth() - w2 - 6, y2 = x2 < fr.wecraft.rebirth.client.monde.MondeClient.bordJauge(g.guiWidth()) + 4 ? 36 : y + 18; panel(g, x2, y2, w2, 14, c); barres(g, x2 + 5, y2 + 3, q, c); small(g, m, x2 + 23, y2 + 4, TXT);
    }

    private static void hints(GuiGraphics g, int x, int y) {
        String s = "[" + key(ClientChip.MENU_KEY) + "] commandes   [" + key(ClientChip.OVERLAY_KEY) + "] masquer";
        small(g, s, x + W - smallWidth(s), y, FAINT);
    }

    private static int channel(GuiGraphics g, int x, int y, String title, JsonArray msgs, int max) {
        if (msgs.isEmpty()) return y;
        int n = Math.min(max, msgs.size());
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        int hh = 16;
        for (int i = msgs.size() - n; i < msgs.size(); i++) {
            JsonObject m = msgs.get(i).getAsJsonObject();
            var l = wrap(ChipData.str(m, "text", ""), W - 14);
            if (l.size() > 3) l = l.subList(0, 3);
            rows.add(new Object[]{ChipData.str(m, "from", ""), l});
            hh += 9 + l.size() * 10;
        }
        panel(g, x, y, W, hh, CY_DIM);
        icon(g, Icon.CHAT, x + 6, y + 5, CY_DIM);
        caps(g, title, x + 18, y + 6, CY_DIM);
        int ly = y + 16;
        for (Object[] r : rows) {
            small(g, (String) r[0], x + 6, ly, CY); ly += 9;
            @SuppressWarnings("unchecked") java.util.List<FormattedCharSequence> l = (java.util.List<FormattedCharSequence>) r[1];
            for (FormattedCharSequence s : l) { g.drawString(font(), s, x + 6, ly, TXT, false); ly += 10; }
        }
        return y + hh + 5;
    }

    /** Durée d'un appel en cours. */
    static String since(String t) {
        try { long s = Math.max(0, (System.currentTimeMillis() - Long.parseLong(t)) / 1000); return String.format("%02d:%02d", s / 60, s % 60); }
        catch (Exception e) { return ""; }
    }
}
