package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.health.ClientHealth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fiche médicale : silhouette par parties, constantes, symptômes et maladies diagnostiquées. Ouverte avec un objet de
 * soin, un clic sur une partie l'applique à cet endroit.
 */
public class BodyScreen extends MeridianPanel {
    static final String[] NAMES = {"Tête", "Torse", "Bras gauche", "Bras droit", "Jambe gauche", "Jambe droite"};
    private final int entity;
    private final boolean offhand, treating;
    private int hover = -1;
    private static final int U = 9;

    public BodyScreen(int entity, boolean offhand, boolean treating) {
        super("Fiche médicale");
        this.entity = entity; this.offhand = offhand; this.treating = treating;
        pw = 330; ph = 210;
    }

    private boolean holdsTool() {
        var p = Minecraft.getInstance().player;
        if (p == null) return false;
        var st = offhand ? p.getOffhandItem() : p.getMainHandItem();
        return st.getItem() instanceof fr.wecraft.rebirth.health.MedicalItem mi && mi.targetsPart();
    }

    @Override
    protected void init() {
        super.init();
        var p = Minecraft.getInstance().player;
        tag = p != null && entity == p.getId() ? "vous" : "patient";
        button("Fermer", px + pw - 70, py + ph - 28, 60, Style.GHOST, this::onClose);
    }

    int bx() { return px + 22; }
    int by() { return py + 34; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        JsonObject d = ClientHealth.get(entity);
        if (d == null) { text(g, "Examen en cours…", px + 20, py + 40, 200, MU); return; }
        JsonArray parts = d.getAsJsonArray("parts");
        hover = ClientHealth.hit(bx(), by(), U, mx, my);
        card(g, bx() - 10, by() - 6, 8 * U + 20, 16 * U + 12, null);
        ClientHealth.drawBody(g, bx(), by(), U, parts, hover, Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount);
        int x = bx() + 8 * U + 22, y = py + 32, w = pw - (x - px) - 12;
        label(g, d.get("name").getAsString(), x, y); y += 14;
        for (int i = 0; i < parts.size(); i++) {
            JsonObject p = parts.get(i).getAsJsonObject();
            double hp = p.get("hp").getAsDouble(), max = p.get("max").getAsDouble();
            int c = i == hover ? CY : TX;
            g.drawString(font, NAMES[i], x, y, c, false);
            String st = String.format("%.1f / %.0f", hp, max);
            g.drawString(font, st, x + 74, y, ClientHealth.color(hp / max), false);
            int tx = x + 124;
            if (p.get("fracture").getAsBoolean()) tx += pill(g, p.get("splint").getAsBoolean() ? "attelle" : "fracture", tx, y - 2, p.get("splint").getAsBoolean() ? MU : AMB) + 3;
            if (p.get("bleed").getAsInt() > 0) pill(g, "saigne ×" + p.get("bleed").getAsInt(), tx, y - 2, RED);
            y += 13;
        }
        y += 4;
        g.drawString(font, String.format("Sang : %d mL", d.get("blood").getAsInt()), x, y, d.get("blood").getAsInt() < 3600 ? RED : TX, false);
        g.drawString(font, String.format("Température : %.1f °C", d.get("temp").getAsDouble()), x + 100, y, d.get("temp").getAsDouble() > 37.8 ? AMB : TX, false);
        y += 13;
        JsonArray sym = d.getAsJsonArray("symptoms");
        if (!sym.isEmpty()) { StringBuilder sb = new StringBuilder("Symptômes : "); for (int i = 0; i < sym.size(); i++) sb.append(i > 0 ? ", " : "").append(sym.get(i).getAsString()); y = text(g, sb.toString(), x, y, w, AMB); }
        for (var e : d.getAsJsonArray("diseases")) {
            JsonObject o = e.getAsJsonObject();
            y = text(g, "Diagnostic : " + o.get("name").getAsString() + " — stade " + o.get("stage").getAsInt() + "/" + o.get("stages").getAsInt() + (o.get("treated").getAsBoolean() ? " (sous traitement)" : ""), x, y, w, VIO);
        }
        String hint = treating && holdsTool() ? (hover >= 0 ? "Cliquer pour soigner : " + NAMES[hover].toLowerCase() : "Choisissez la partie à soigner.") : "Bandage, attelle ou trousse en main pour soigner.";
        g.drawString(font, hint, px + 14, py + ph - 22, treating && holdsTool() ? CY : DIM, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (b == 0 && treating && holdsTool()) {
            int part = ClientHealth.hit(bx(), by(), U, mx, my);
            if (part >= 0) {
                PacketDistributor.sendToServer(new fr.wecraft.rebirth.health.Health.Treat(entity, part, offhand));
                return true;
            }
        }
        return super.mouseClicked(mx, my, b);
    }
}
