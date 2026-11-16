package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.RebirthClient;
import fr.wecraft.rebirth.client.chip.ChipUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/**
 * Menu de bord du joueur (touche N). Une carte d'identité en tête (visage, nom à bord, puce portée), puis quatre
 * onglets dans un rail à gauche : se présenter, puces sur soi, gestes, aide. Tout tient dans un panneau compact dont
 * la mise en page suit la hauteur réelle de l'écran (rien ne se chevauche, même en grande échelle d'interface).
 */
public class MenuScreen extends MeridianPanel {
    private enum Tab { PRESENT("Présenter", ChipUi.Icon.USER), CHIPS("Puces", ChipUi.Icon.CHIP), GESTURES("Gestes", ChipUi.Icon.PIN), HELP("Aide", ChipUi.Icon.ALERT);
        final String label; final ChipUi.Icon icon;
        Tab(String l, ChipUi.Icon i) { label = l; icon = i; } }

    private static Tab tab = Tab.PRESENT;
    private JsonObject data;
    private boolean aliasMode;
    private EditBox alias;

    MenuScreen(JsonObject data) { super("Terminal personnel"); this.data = data; pw = 400; ph = 236; tag = "Touche N"; }

    void refresh(JsonObject o) { data = o; rebuildWidgets(); }

    // Géométrie
    private static final int RAIL = 104, ID_H = 44;
    private int cx() { return px + 14 + RAIL + 8; }
    private int cw() { return pw - 28 - RAIL - 8; }
    private int top() { return py + 30 + ID_H + 8; }
    private int contentH() { return py + ph - 22 - top(); }

    private int offers() { return data.has("offers") ? data.get("offers").getAsInt() : 0; }

    @Override
    protected void init() {
        super.init();
        // Rail des onglets
        int ry = top();
        for (Tab t : Tab.values()) {
            button(t.label, px + 14, ry, RAIL, Style.TAB, () -> { tab = t; aliasMode = false; rebuildWidgets(); }).selected(tab == t);
            ry += 24;
        }
        int x = cx() + 8, w = cw() - 16, y = top() + 20;
        switch (tab) {
            case PRESENT -> {
                if (aliasMode) {
                    alias = field(x, y + 22, w, "Pseudonyme", 32);
                    setInitialFocus(alias);
                    int bw = (w - 8) / 3;
                    button("À la personne", x, y + 48, bw, Style.SOLID, () -> sendAlias(false));
                    button("À tous", x + bw + 4, y + 48, bw, () -> sendAlias(true));
                    button("Annuler", x + 2 * (bw + 4), y + 48, w - 2 * (bw + 4), Style.GHOST, () -> { aliasMode = false; rebuildWidgets(); });
                    return;
                }
                int hw = (w - 4) / 2;
                button("Se présenter", x, y, hw, Style.SOLID, () -> present("chip", false));
                button("À tous", x + hw + 4, y, w - hw - 4, () -> present("chip", true));
                button("Pseudonyme…", x, y + 24, hw, Style.GHOST, () -> { aliasMode = true; rebuildWidgets(); });
                button("Vraie identité", x + hw + 4, y + 24, w - hw - 4, Style.WARN, () -> present("real", false));
                var acc = button(offers() > 0 ? "Accepter la présentation reçue" : "Aucune présentation reçue", x, y + 50, w, Style.PRIMARY,
                        () -> ClientIdentity.send(ClientIdentity.act("accept")));
                acc.active = offers() > 0;
            }
            case CHIPS -> {
                int cy = y, max = top() + contentH() - 24;
                if (data.has("chips")) for (JsonElement e : data.getAsJsonArray("chips")) {
                    if (cy > max) break;
                    JsonObject c = e.getAsJsonObject();
                    int serial = c.get("serial").getAsInt();
                    boolean worn = data.has("worn") && data.getAsJsonObject("worn").get("serial").getAsInt() == serial;
                    var b = button((worn ? "✔ " : "") + c.get("name").getAsString() + String.format("  ·  n° %06d", serial), x, cy, w, Style.TAB, () -> {
                        JsonObject a = ClientIdentity.act("wear"); a.addProperty("serial", serial); ClientIdentity.send(a);
                    }).selected(worn);
                    b.active = !worn;
                    cy += 23;
                }
            }
            case GESTURES -> {
                button("Saluer", x, y, w - 30, Style.GHOST, () -> gesture("salut"));
                button("Garde-à-vous", x, y + 24, w - 30, Style.GHOST, () -> gesture("gardeavous"));
                button("Marche au pas", x, y + 48, w - 30, Style.GHOST, () -> gesture("marche"));
            }
            case HELP -> {
                button("Écrire au staff…", x, y + 46, w, Style.WARN, () -> minecraft.setScreen(new HelpScreen(this)));
                button("Volume des alarmes…", x, y + 72, w, Style.GHOST, () -> minecraft.setScreen(new fr.wecraft.rebirth.client.sound.AlarmVolumeScreen(this)));
            }
        }
    }

    private void gesture(String g) {
        onClose();
        if (minecraft.player != null) minecraft.player.connection.sendCommand("geste " + g);
    }

    private void present(String kind, boolean all) {
        JsonObject a = ClientIdentity.act("present"); a.addProperty("kind", kind); a.addProperty("all", all);
        ClientIdentity.send(a);
    }

    private void sendAlias(boolean all) {
        JsonObject a = ClientIdentity.act("present"); a.addProperty("kind", "alias"); a.addProperty("all", all); a.addProperty("alias", alias.getValue());
        ClientIdentity.send(a);
        aliasMode = false;
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        identity(g);
        int x = cx() + 8, w = cw() - 16, y = top();
        card(g, cx(), y, cw(), contentH(), switch (tab) {
            case PRESENT -> aliasMode ? "Pseudonyme" : "Se présenter";
            case CHIPS -> "Puces sur vous";
            case GESTURES -> "Gestes";
            case HELP -> "Aide";
        });
        int ty = y + 20;
        switch (tab) {
            case PRESENT -> {
                if (aliasMode) { text(g, "Ce nom remplacera celui de votre puce pour ceux qui le reçoivent.", x, ty, w, MU); break; }
                text(g, "La personne visée (ou toutes les personnes proches) retient votre nom.", x, ty + 76, w, DIM);
                if (offers() > 0) { String o = offers() + (offers() > 1 ? " reçues" : " reçue"); pill(g, o, cx() + cw() - 8 - spacedWidth(o.toUpperCase(), 1) - 9, y + 4, AMB); }
            }
            case CHIPS -> {
                if (!data.has("chips") || data.getAsJsonArray("chips").isEmpty())
                    text(g, "Aucune puce dans votre inventaire. Le bureau RH peut vous en remettre une.", x, ty, w, DIM);
            }
            case GESTURES -> {
                String[] keys = {ChipUi.key(RebirthClient.SALUTE_KEY), ChipUi.key(RebirthClient.ATTENTION_KEY), ChipUi.key(RebirthClient.MARCH_KEY)};
                for (int i = 0; i < 3; i++) keycap(g, keys[i], x + w, ty + 4 + i * 24);
                text(g, "Raccourcis utilisables à tout moment, sans ouvrir ce menu.", x, ty + 74, w, DIM);
            }
            case HELP -> {
                text(g, "Une question, un souci de rôle, un bug ou une urgence : le staff reçoit votre demande en direct.", x, ty, w, MU);
                if (data.has("tickets") && data.getAsJsonArray("tickets").size() > 0)
                    text(g, "Dernière demande : " + data.getAsJsonArray("tickets").get(0).getAsString(), x, ty + 72, w, AMB);
            }
        }
        // Pied : personnes proches
        StringBuilder near = new StringBuilder();
        if (data.has("near")) for (JsonElement e : data.getAsJsonArray("near")) {
            if (near.length() > 0) near.append(", ");
            near.append(e.getAsJsonObject().get("name").getAsString());
        }
        int fy = py + ph - 16;
        g.fill(px + 1, fy - 5, px + pw - 1, fy - 4, 0x5522505E);
        ChipUi.icon(g, ChipUi.Icon.PIN, px + 14, fy - 1, DIM);
        g.drawString(font, fit("À proximité : " + (near.length() == 0 ? "personne" : near), pw - 40), px + 26, fy, MU, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        // Pictogrammes du rail, par-dessus les boutons ; pastille si une présentation attend
        int ry = top();
        for (Tab t : Tab.values()) {
            ChipUi.icon(g, t.icon, px + 14 + 7, ry + 6, tab == t ? CY : MU);
            if (t == Tab.PRESENT && offers() > 0) ChipUi.dot(g, px + 14 + RAIL - 9, ry + 9, AMB);
            ry += 24;
        }
    }

    /** Carte d'identité : visage, nom à bord, puce portée et son état. */
    private void identity(GuiGraphics g) {
        int x = px + 14, y = py + 30, w = pw - 28;
        card(g, x, y, w, ID_H, null);
        g.fill(x, y, x + 2, y + ID_H, CY2);
        if (minecraft.player != null) {
            g.fill(x + 7, y + 5, x + 41, y + 39, LINE);
            PlayerFaceRenderer.draw(g, minecraft.player.getSkin(), x + 8, y + 6, 32);
        }
        int tx = x + 50;
        String rp = data.has("rp") ? data.get("rp").getAsString() : "?";
        g.pose().pushPose();
        g.pose().translate(tx, y + 8, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawString(font, fit(rp, (int) ((w - 60 - 110) / 1.5f)), 0, 0, TX, false);
        g.pose().popPose();
        if (data.has("worn")) {
            JsonObject wo = data.getAsJsonObject("worn");
            boolean own = wo.get("own").getAsBoolean(), valid = wo.get("valid").getAsBoolean();
            String st = !valid ? "Invalidée" : own ? "Puce valide" : "Puce d'autrui";
            int c = !valid ? RED : own ? OK : AMB;
            pill(g, st, x + w - 8 - spacedWidth(st.toUpperCase(), 1) - 9, y + 7, c);
            ChipUi.icon(g, ChipUi.Icon.CHIP, tx, y + 27, CY2);
            String line = String.format("n° %06d · %s", wo.get("serial").getAsInt(), wo.get("name").getAsString());
            if (!own) line += " — pour le vaisseau, vous êtes cette personne";
            else if (!valid) line += " — les portes la refusent";
            g.drawString(font, fit(line, w - 70), tx + 12, y + 27, own && valid ? MU : c, false);
        } else {
            pill(g, "Aucune puce", x + w - 8 - spacedWidth("AUCUNE PUCE", 1) - 9, y + 7, RED);
            g.drawString(font, fit("Portes fermées, consoles refusées.", w - 60), tx, y + 27, RED, false);
        }
    }

    /** Touche du clavier dessinée en relief. */
    private void keycap(GuiGraphics g, String k, int right, int y) {
        int kw = Math.max(14, font.width(k) + 8), x = right - kw;
        g.fill(x, y + 2, x + kw, y + 14, 0xFF030A0E);
        g.fill(x, y, x + kw, y + 12, BG2);
        border(g, x, y, kw, 12, LINE2);
        g.drawString(font, k, x + (kw - font.width(k)) / 2, y + 2, CY, false);
    }
}
