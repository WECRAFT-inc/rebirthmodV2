package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;

/** Compteur de pièce ou de pont : le vaisseau a-t-il du courant, couper ou rendre celui d'ici, et les appareils rattachés. */
public class PowerPanelScreen extends MeridianPanel {
    private final BlockPos pos;
    private JsonObject data;

    public PowerPanelScreen(BlockPos pos, String json) {
        super(JsonParser.parseString(json).getAsJsonObject().has("deckMeter") && JsonParser.parseString(json).getAsJsonObject().get("deckMeter").getAsBoolean() ? "Compteur de pont" : "Compteur de pièce");
        this.pos = pos; this.data = JsonParser.parseString(json).getAsJsonObject(); pw = 380; ph = 236;
    }

    public BlockPos pos() { return pos; }
    public void update(String json) { data = JsonParser.parseString(json).getAsJsonObject(); rebuildWidgets(); }

    private boolean saute() { return data.has("blown") && data.get("blown").getAsBoolean(); }
    /** Première ligne de compteurs : plus bas quand le message des plombs tient sur deux lignes. */
    private int debut() { return py + (saute() ? 72 : 62); }

    void act(String breaker, String action) { PacketDistributor.sendToServer(new fr.wecraft.rebirth.power.PowerPayloads.PanelAction(pos, breaker, action)); }

    @Override
    protected void init() {
        super.init();
        tag = "";
        JsonArray chain = data.has("chain") ? data.getAsJsonArray("chain") : new JsonArray();
        int y = debut();
        for (int i = 0; i < chain.size(); i++) {
            JsonObject b = chain.get(i).getAsJsonObject();
            String id = b.get("id").getAsString();
            if (b.get("health").getAsDouble() <= 0) {}
            else if (b.get("open").getAsBoolean()) button("Rétablir", px + pw - 84, y - 4, 72, Style.PRIMARY, () -> act(id, "close"));
            else button("Couper", px + pw - 84, y - 4, 72, Style.GHOST, () -> act(id, "open"));
            y += 23;
        }
        if (saute() && chain.size() > 0) { String id = chain.get(0).getAsJsonObject().get("id").getAsString(); button("Réarmer les plombs", px + pw - 130, py + 36, 118, Style.WARN, () -> act(id, "reset")); }
        button("État du vaisseau", px + 10, py + ph - 26, 110, Style.SOLID, () -> {
            com.google.gson.JsonObject o = new com.google.gson.JsonObject(); o.addProperty("op", "sys.open");
            fr.wecraft.rebirth.client.security.ClientSecurity.send(pos(), o);
        });
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if (!data.has("chain")) { text(g, "Panneau non enregistré sur le réseau.", px + 14, py + 34, pw - 28, RED); return; }
        boolean deckM = data.has("deckMeter") && data.get("deckMeter").getAsBoolean();
        label(g, deckM ? "Pont " + data.get("deck").getAsString() : "Pièce " + data.get("room").getAsString() + " · pont " + data.get("deck").getAsString(), px + 12, py + 30);
        String mode = data.get("mode").getAsString(); boolean ok = mode.equals("normal");
        text(g, ok ? "Un réacteur tourne : tout le vaisseau est alimenté." : mode.equals("plombs") ? "Plombs sautés : " + data.get("why").getAsString() + "." : "Aucun réacteur en marche : courant de secours.", px + 12, py + 43, pw - 24 - (saute() ? 128 : 0), ok ? OK : RED);
        JsonArray chain = data.getAsJsonArray("chain");
        int y = debut();
        for (int i = 0; i < chain.size(); i++) {
            JsonObject b = chain.get(i).getAsJsonObject(); boolean coupe = b.get("open").getAsBoolean(), casse = b.get("health").getAsDouble() <= 0;
            g.drawString(font, b.get("name").getAsString(), px + 12, y, TX, false);
            g.drawString(font, casse ? "compteur détruit, à réparer à la trousse" : coupe ? "coupé" : "en service", px + 130, y, casse ? RED : coupe ? DIM : OK, false);
            y += 23;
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
            g.drawString(font, !on ? "éteint" : fr > 0.5 ? d.get("vital").getAsBoolean() ? "alimenté, survie" : "alimenté" : "pas de courant", px + 240, yy, on ? fr > 0.5 ? MU : RED : DIM, false);
            yy += 11;
        }
        if (data.getAsJsonArray("devices").isEmpty()) g.drawString(font, "Aucun appareil pour l'instant : ils se rattachent tout seuls.", px + 18, yy, DIM, false);
    }
}
