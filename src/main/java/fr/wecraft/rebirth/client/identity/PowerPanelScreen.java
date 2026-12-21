package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tableau du panneau électrique de pièce : la chaîne des plombs (pièce → section → pont → production) avec leur charge,
 * et les appareils branchés. Le plomb de la pièce se réarme ou se coupe d'ici ; les plombs en amont depuis l'ingénierie.
 */
public class PowerPanelScreen extends MeridianPanel {
    private final BlockPos pos;
    private JsonObject data;

    public PowerPanelScreen(BlockPos pos, String json) {
        super(JsonParser.parseString(json).getAsJsonObject().has("deckMeter") && JsonParser.parseString(json).getAsJsonObject().get("deckMeter").getAsBoolean() ? "Compteur de pont" : "Compteur de pièce");
        this.pos = pos; this.data = JsonParser.parseString(json).getAsJsonObject(); pw = 380; ph = 236;
    }

    public BlockPos pos() { return pos; }
    public void update(String json) { data = JsonParser.parseString(json).getAsJsonObject(); rebuildWidgets(); }

    void act(String breaker, String action) { PacketDistributor.sendToServer(new fr.wecraft.rebirth.power.PowerPayloads.PanelAction(pos, breaker, action)); }

    @Override
    protected void init() {
        super.init();
        tag = data.has("mode") ? data.get("mode").getAsString() : "";
        JsonArray chain = data.has("chain") ? data.getAsJsonArray("chain") : new JsonArray();
        int y = py + 46;
        for (int i = 0; i < chain.size(); i++) {
            JsonObject b = chain.get(i).getAsJsonObject();
            String id = b.get("id").getAsString();
            if (b.get("tripped").getAsBoolean() || b.get("health").getAsDouble() <= 0) button("Réarmer", px + pw - 84, y - 4, 72, Style.WARN, () -> act(id, "reset"));
            else if (b.get("open").getAsBoolean()) button("Fermer", px + pw - 84, y - 4, 72, Style.PRIMARY, () -> act(id, "close"));
            else button("Couper", px + pw - 84, y - 4, 72, Style.GHOST, () -> act(id, "open"));
            y += 24;
        }
        button("Fermer", px + pw - 70, py + ph - 26, 60, Style.GHOST, this::onClose);
        button("Tous les systèmes", px + 10, py + ph - 26, 110, Style.SOLID, () -> {
            com.google.gson.JsonObject o = new com.google.gson.JsonObject(); o.addProperty("op", "sys.open");
            fr.wecraft.rebirth.client.security.ClientSecurity.send(pos(), o);
        });
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if (!data.has("chain")) { text(g, "Panneau non enregistré sur le réseau.", px + 14, py + 34, pw - 28, RED); return; }
        boolean deckM = data.has("deckMeter") && data.get("deckMeter").getAsBoolean();
        label(g, (deckM ? "Pont " + data.get("deck").getAsString() : "Pièce " + data.get("room").getAsString() + " · pont " + data.get("deck").getAsString())
                + (data.has("prod") ? " · production " + fmt(data.get("prod").getAsDouble()) + " / demande " + fmt(data.get("demand").getAsDouble()) : ""), px + 12, py + 30);
        JsonArray chain = data.getAsJsonArray("chain");
        int y = py + 46;
        for (int i = 0; i < chain.size(); i++) {
            JsonObject b = chain.get(i).getAsJsonObject();
            double load = b.get("load").getAsDouble(), rating = data.has("prod") ? Math.max(1, data.get("prod").getAsDouble()) : b.get("rating").getAsDouble();
            boolean tripped = b.get("tripped").getAsBoolean(), open = b.get("open").getAsBoolean();
            int x = px + 12 + i * 6;
            g.drawString(font, (i == 0 ? "" : "↳ ") + b.get("name").getAsString(), x, y - 2, TX, false);
            int barX = px + 160, barW = 120;
            double f = rating > 0 ? load / rating : 0;
            g.fill(barX, y - 1, barX + barW, y + 5, 0xFF0A1418);
            int col = tripped ? RED : open ? DIM : f > 1 ? RED : f > 0.85 ? AMB : OK;
            g.fill(barX, y - 1, barX + (int) (barW * Math.min(1, f)), y + 5, col);
            g.drawString(font, fmt(load) + " consommés", barX, y + 7, MU, false);
            String st = tripped ? "SAUTÉ" + (b.get("reason").getAsString().isEmpty() ? "" : " — " + b.get("reason").getAsString()) : open ? "COUPÉ" : "EN SERVICE";
            if (b.get("health").getAsDouble() < 1) st += String.format(" · état %.0f %%", b.get("health").getAsDouble() * 100);
            g.drawString(font, fit(st, 150), x, y + 7, tripped ? RED : open ? DIM : OK, false);
            y += 24;
        }
        y += 2;
        card(g, px + 10, y, pw - 20, py + ph - 32 - y, "Appareils rattachés");
        int yy = y + 18;
        for (var e : data.getAsJsonArray("devices")) {
            JsonObject d = e.getAsJsonObject();
            if (yy > py + ph - 44) { g.drawString(font, "…", px + 18, yy, MU, false); break; }
            double fr = d.get("f").getAsDouble();
            g.fill(px + 18, yy + 2, px + 22, yy + 6, fr > 0.95 ? OK : fr > 0.05 ? AMB : RED);
            g.drawString(font, fit(d.get("label").getAsString(), 200), px + 28, yy, TX, false);
            boolean on = !d.has("on") || d.get("on").getAsBoolean();
            g.drawString(font, (on ? fmt(d.get("w").getAsDouble()) : "éteint") + (d.get("vital").getAsBoolean() ? " · survie" : ""), px + 240, yy, on ? MU : DIM, false);
            yy += 11;
        }
        if (data.getAsJsonArray("devices").isEmpty()) g.drawString(font, "Aucun appareil pour l'instant : ils se rattachent tout seuls.", px + 18, yy, DIM, false);
    }

    static String fmt(double w) {
        if (w >= 1e6) return String.format("%.2f MW", w / 1e6);
        if (w >= 1e3) return String.format("%.1f kW", w / 1e3);
        return String.format("%.0f W", w);
    }
}
