package fr.wecraft.rebirth.client;

import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import fr.wecraft.rebirth.client.security.ClientSecurity;
import fr.wecraft.rebirth.energy.EnergyUnits;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

/**
 * Tableau des systèmes : à gauche l'électricité (production, réacteur, batteries, systèmes par priorité), à droite
 * l'air (réserves, eau, pièces ventilées) et les plombs de pont. Chaque ligne dit son état en clair et propose
 * l'action utile ; rien à connaître d'avance.
 */
public class SystemsScreen extends MeridianPanel {
    private final BlockPos pos;
    private JsonObject d;
    private int refresh;

    public SystemsScreen(BlockPos pos, JsonObject d) {
        super("Systèmes du vaisseau");
        this.pos = pos;
        this.d = d;
        tag = "Électricité · air · ponts";
        pw = 470; ph = 300;
    }

    public void update(JsonObject o) { d = o; rebuildWidgets(); }

    private void send(String op, JsonObject o) { o.addProperty("op", "sys." + op); ClientSecurity.send(pos, o); }

    @Override
    public void tick() {
        super.tick();
        if (++refresh % 40 == 0) send("open", new JsonObject());
    }

    private static String w(double v) { return EnergyUnits.si(v, "W"); }

    @Override
    protected void init() {
        super.init();
        int lx = px + 12, cw = 222;
        // réacteur
        double r = d.get("reactor").getAsDouble();
        int by = py + 76;
        int[] steps = {0, 50, 80, 100, 120};
        int bw = (cw - 4 * 3) / 5;
        for (int i = 0; i < steps.length; i++) {
            int v = steps[i];
            button(v + " %", lx + i * (bw + 3), by, bw, v > 100 ? Style.WARN : Style.GHOST, () -> { JsonObject o = new JsonObject(); o.addProperty("v", v / 100.0); send("reactor", o); })
                    .selected(Math.round(r * 100) == v);
        }
        // systèmes
        int sy = py + 150;
        for (JsonElement e : d.getAsJsonArray("systems")) {
            JsonObject s = e.getAsJsonObject();
            boolean off = s.get("off").getAsBoolean();
            String id = s.get("id").getAsString();
            if (!id.equals("SURVIE"))
                button(off ? "Rétablir" : "Couper", lx + cw - 58, sy - 2, 58, off ? Style.SOLID : Style.GHOST, () -> { JsonObject o = new JsonObject(); o.addProperty("id", id); o.addProperty("on", off); send("system", o); });
            sy += 18;
        }
        // ponts
        int rx = px + 246, ry = py + 178;
        for (JsonElement e : d.getAsJsonArray("decks")) {
            if (ry > py + ph - 30) break;
            JsonObject b = e.getAsJsonObject();
            String id = b.get("id").getAsString();
            boolean tripped = b.get("tripped").getAsBoolean(), open = b.get("open").getAsBoolean();
            String act = tripped ? "reset" : open ? "close" : "open";
            button(tripped ? "Réarmer" : open ? "Rétablir" : "Couper", px + pw - 12 - 58, ry - 2, 58, tripped ? Style.WARN : open ? Style.SOLID : Style.GHOST,
                    () -> { JsonObject o = new JsonObject(); o.addProperty("id", id); o.addProperty("action", act); send("deck", o); });
            ry += 16;
        }
        button("Fermer", px + pw - 76, py + ph - 26, 64, Style.GHOST, this::onClose);
    }

    private void bar(GuiGraphics g, int x, int y, int w, double f, int color) {
        g.fill(x, y, x + w, y + 5, 0xFF0B1E27);
        g.fill(x, y, x + (int) Math.round(w * Math.max(0, Math.min(1, f))), y + 5, color);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int lx = px + 12, cw = 222, rx = px + 246, rw = pw - 258;
        double prod = d.get("prod").getAsDouble(), dem = d.get("demand").getAsDouble();
        String mode = d.get("mode").getAsString();
        // ---- électricité
        label(g, "Électricité", lx, py + 30);
        int mc = mode.equals("normal") ? OK : mode.equals("délestage") ? AMB : RED;
        pill(g, mode.equals("normal") ? "Tout est alimenté" : mode.equals("délestage") ? "Délestage" : "Pénurie", lx + cw - 100, py + 28, mc);
        g.drawString(font, "Production " + w(prod) + "  ·  demande " + w(dem), lx, py + 44, TX, false);
        bar(g, lx, py + 55, cw, dem <= 0 ? 0 : Math.min(1, dem / Math.max(1, prod)), dem > prod ? RED : CY);
        double r = d.get("reactor").getAsDouble();
        g.drawString(font, String.format(Locale.ROOT, "Réacteur à fusion : consigne %.0f %%", r * 100) + (d.get("reactors").getAsInt() == 0 ? " (aucun réacteur)" : ""), lx, py + 64, r > 1 ? AMB : MU, false);
        double bj = d.get("battJ").getAsDouble(), bc = d.get("battCapJ").getAsDouble(), bwt = d.get("battW").getAsDouble();
        g.drawString(font, String.format(Locale.ROOT, "Batteries %.0f %%", bc > 0 ? bj / bc * 100 : 0) + (Math.abs(bwt) > 100 ? (bwt > 0 ? " · se chargent " : " · se vident ") + w(Math.abs(bwt)) : ""), lx, py + 100, MU, false);
        bar(g, lx, py + 111, cw, bc > 0 ? bj / bc : 0, OK);
        label(g, "Systèmes, du plus au moins prioritaire", lx, py + 128);
        int sy = py + 150;
        for (JsonElement e : d.getAsJsonArray("systems")) {
            JsonObject s = e.getAsJsonObject();
            boolean off = s.get("off").getAsBoolean(), shed = s.get("shed").getAsBoolean();
            g.drawString(font, s.get("label").getAsString(), lx, sy, TX, false);
            g.drawString(font, w(s.get("w").getAsDouble()), lx + 104, sy, MU, false);
            g.drawString(font, off ? "coupé" : shed ? "délesté" : "ok", lx + 140, sy, off ? DIM : shed ? AMB : OK, false);
            sy += 18;
        }
        // ---- air
        label(g, "Air et eau (réserves centrales)", rx, py + 30);
        JsonObject air = d.getAsJsonObject("air");
        int ay = py + 44;
        String[][] gases = {{"O2", "Oxygène"}, {"N2", "Azote"}, {"H2", "Deutérium (H₂)"}, {"CO2", "CO₂ capté"}};
        for (String[] gs : gases) {
            JsonObject j = air.getAsJsonObject(gs[0]);
            double mol = j.get("mol").getAsDouble(), cap = j.get("cap").getAsDouble();
            double f = cap > 0 ? mol / cap : 0;
            g.drawString(font, gs[1], rx, ay, TX, false);
            g.drawString(font, String.format(Locale.ROOT, "%.0f %%", f * 100), rx + rw - font.width(String.format(Locale.ROOT, "%.0f %%", f * 100)), ay, MU, false);
            bar(g, rx, ay + 10, rw, f, gs[0].equals("CO2") ? DIM : f < 0.15 ? RED : f < 0.35 ? AMB : CY);
            ay += 19;
        }
        int wt = air.get("water").getAsInt(), wc = air.get("waterCap").getAsInt();
        g.drawString(font, String.format(Locale.ROOT, "Eau des citernes : %d L", wt / 1000), rx, ay, TX, false);
        bar(g, rx, ay + 10, rw, wc > 0 ? (double) wt / wc : 0, wc > 0 && (double) wt / wc < 0.15 ? RED : CY);
        ay += 19;
        int rooms = air.get("rooms").getAsInt(), starved = air.get("starved").getAsInt();
        g.drawString(font, rooms + " pièce(s) ventilée(s)" + (starved > 0 ? " · " + starved + " sans oxygène !" : ""), rx, ay, starved > 0 ? RED : MU, false);
        // ---- ponts
        label(g, "Plombs de pont", rx, py + 166);
        int ry = py + 178;
        for (JsonElement e : d.getAsJsonArray("decks")) {
            if (ry > py + ph - 30) break;
            JsonObject b = e.getAsJsonObject();
            boolean tripped = b.get("tripped").getAsBoolean(), open = b.get("open").getAsBoolean();
            g.drawString(font, fit(b.get("name").getAsString(), 70), rx, ry, TX, false);
            g.drawString(font, tripped ? "sauté" : open ? "coupé" : w(b.get("load").getAsDouble()), rx + 74, ry, tripped ? RED : open ? DIM : MU, false);
            ry += 16;
        }
        if (d.getAsJsonArray("decks").isEmpty()) text(g, "Aucun tableau de pont posé : les appareils sont tous sur le pont « ? ».", rx, ry, rw, DIM);
    }
}
