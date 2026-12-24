package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Menu admin en jeu (F9) : demandes d'aide, équipage (puces, réinitialisation), outils du vaisseau. */
public class AdminScreen extends MeridianPanel {
    private static final int ROW = 26;
    private JsonObject data;
    private String tab = "aide";
    private int scroll;
    /** Joueur dont la réinitialisation attend confirmation. */
    private String confirmReset;
    /** Lignes à dessiner : {y, titre, sous-titre, couleur, état} */
    private final List<Object[]> rows = new ArrayList<>();

    AdminScreen(JsonObject data) { super("Poste admin"); this.data = data; pw = 520; ph = 316; tag = "Staff"; }

    void refresh(JsonObject o) { data = o; rebuildWidgets(); }

    /** Droit du grade (données anciennes ou de test sans liste : tout). */
    private boolean can(String perm) { return !data.has("perms") || data.getAsJsonArray("perms").contains(new com.google.gson.JsonPrimitive(perm)); }

    private int max() { return (ph - 104) / ROW; }

    @Override
    protected void init() {
        super.init();
        rows.clear();
        int x = px + 14, inner = pw - 28;
        List<String[]> on = new ArrayList<>();
        if (can("tickets")) on.add(new String[]{"aide", "Demandes d'aide"});
        if (can("joueurs")) on.add(new String[]{"equipage", "Équipage"});
        if (can("messages") || can("filtre") || can("staff")) on.add(new String[]{"moderation", "Modération"});
        if (can("outils")) on.add(new String[]{"outils", "Vaisseau et outils"});
        String[][] tabs = on.toArray(new String[0][]);
        if (on.stream().noneMatch(t -> t[0].equals(tab)) && !on.isEmpty() && !on.get(0)[0].equals("moderation")) tab = on.get(0)[0];
        int tw = (inner - 4 * (tabs.length - 1)) / Math.max(1, tabs.length);
        int open = 0;
        for (var t : data.getAsJsonArray("tickets")) if (!t.getAsJsonObject().get("status").getAsString().equals("closed")) open++;
        for (int i = 0; i < tabs.length; i++) {
            String k = tabs[i][0];
            String l = tabs[i][1] + (k.equals("aide") && open > 0 ? " (" + open + ")" : k.equals("moderation") && data.has("flags") && data.get("flags").getAsInt() > 0 ? " (" + data.get("flags").getAsInt() + ")" : k.equals("equipage") ? " (" + data.getAsJsonArray("players").size() + ")" : "");
            button(l, x + i * (tw + 4), py + 30, tw, Style.TAB, () -> { if (k.equals("moderation")) { command("moderation"); return; } tab = k; scroll = 0; confirmReset = null; rebuildWidgets(); }).selected(k.equals(tab));
        }
        int y = py + 60, max = max();
        switch (tab) {
            case "aide" -> {
                JsonArray list = data.getAsJsonArray("tickets");
                for (int i = scroll, n = 0; i < list.size() && n < max; i++, n++) {
                    JsonObject t = list.get(i).getAsJsonObject();
                    int id = t.get("id").getAsInt();
                    String st = t.get("status").getAsString();
                    String sub = t.get("who").getAsString() + " · il y a " + t.get("ago").getAsLong() + " min" + (t.has("by") && !t.get("by").getAsString().isEmpty() ? " · pris par " + t.get("by").getAsString() : "");
                    rows.add(new Object[] {y, "#" + id + " " + t.get("type").getAsString() + " — " + t.get("msg").getAsString(), sub,
                            st.equals("open") ? AMB : st.equals("claimed") ? CY : DIM, st.equals("open") ? "en attente" : st.equals("claimed") ? "prise" : "close"});
                    int bx = px + pw - 22 - 170;
                    if (st.equals("open")) button("Prendre", bx, y + 3, 60, Style.SOLID, () -> ticket(id, "claim"));
                    if (!t.get("anon").getAsBoolean()) button("TP", bx + 64, y + 3, 32, Style.GHOST, () -> ticket(id, "tp"));
                    button(st.equals("closed") ? "Rouvrir" : "Clore", bx + 100, y + 3, 70, st.equals("closed") ? Style.GHOST : Style.PRIMARY,
                            () -> ticket(id, st.equals("closed") ? "reopen" : "close"));
                    y += ROW;
                }
                pager(list.size(), max);
            }
            case "equipage" -> {
                JsonArray list = data.getAsJsonArray("players");
                for (int i = scroll, n = 0; i < list.size() && n < max; i++, n++) {
                    JsonObject p = list.get(i).getAsJsonObject();
                    String uuid = p.get("uuid").getAsString();
                    String chip = p.get("chip").getAsString();
                    boolean bad = chip.contains("VOLÉE") || chip.equals("aucune") || chip.contains("invalide");
                    rows.add(new Object[] {y, p.get("rp").getAsString() + "  (" + p.get("mc").getAsString() + ")",
                            "Puce : " + chip + " · " + p.get("hp").getAsInt() + " PV · " + p.get("where").getAsString(), bad ? AMB : TX, null});
                    int bx = px + pw - 22 - 214;
                    button("TP", bx, y + 3, 32, Style.GHOST, () -> player(uuid, "tp"));
                    button("Nouvelle puce", bx + 36, y + 3, 92, Style.PRIMARY, () -> player(uuid, "chip"));
                    boolean confirm = uuid.equals(confirmReset);
                    button(confirm ? "Confirmer ?" : "Réinitialiser", bx + 132, y + 3, 82, Style.DANGER, () -> {
                        if (uuid.equals(confirmReset)) { confirmReset = null; player(uuid, "reset"); }
                        else { confirmReset = uuid; rebuildWidgets(); }
                    }).selected(confirm);
                    y += ROW;
                }
                pager(list.size(), max);
            }
            default -> {
                boolean seeAll = data.has("seeAll") && data.get("seeAll").getAsBoolean();
                int w = (inner - 16 - 6) / 2, bx = x + 8;
                y += 18;
                button("Vrais noms au-dessus des têtes : " + (seeAll ? "oui" : "non"), bx, y, w, Style.TAB, () -> ClientIdentity.send(ClientIdentity.act("seeall"))).selected(seeAll);
                button("Ouvrir la console admin", bx + w + 6, y, w, Style.SOLID, () -> command("meridian console"));
                button("Renvoyer la structure au site", bx, y + 24, w, () -> command("meridian sync"));
                button("Scanner la coque", bx + w + 6, y + 24, w, () -> command("meridian coque scan"));
                button("Liste des ponts et anneaux", bx, y + 48, w, Style.GHOST, () -> command("rebirth pont liste"));
                button("Pièces nommées (ClRoom)", bx + w + 6, y + 48, w, Style.GHOST, () -> command("rebirth ClRoom liste"));
                button("Plans de nettoyage", bx, y + 72, w, Style.GHOST, () -> command("rebirth ClClean plans"));
                button("Statut de la liaison", bx + w + 6, y + 72, w, Style.GHOST, () -> command("meridian statut"));
            }
        }
    }

    private void pager(int size, int max) {
        if (size <= max) return;
        button("▲", px + pw - 14 - 50, py + ph - 30, 24, Style.GHOST, () -> { scroll = Math.max(0, scroll - max); rebuildWidgets(); }).active = scroll > 0;
        button("▼", px + pw - 14 - 24, py + ph - 30, 24, Style.GHOST, () -> { scroll = Math.min(Math.max(0, size - max), scroll + max); rebuildWidgets(); }).active = scroll + max < size;
    }

    private void ticket(int id, String op) {
        JsonObject a = ClientIdentity.act("ticket"); a.addProperty("id", id); a.addProperty("op", op); ClientIdentity.send(a);
    }

    private void player(String uuid, String op) {
        JsonObject a = ClientIdentity.act("player"); a.addProperty("uuid", uuid); a.addProperty("op", op); ClientIdentity.send(a);
    }

    private void command(String cmd) {
        onClose();
        if (minecraft.player != null) minecraft.player.connection.sendCommand(cmd);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = px + 14, inner = pw - 28;
        card(g, x, py + 56, inner, ph - 92, null);
        if (tab.equals("outils")) {
            label(g, "Outils", x + 8, py + 64);
            boolean link = data.get("link").getAsBoolean();
            int ly = py + 64 + 18 + 96 + 8;
            g.drawString(font, "Liaison avec l'ordinateur de bord :", x + 8, ly, MU, false);
            pill(g, link ? "En ligne" : "Hors ligne", x + 14 + font.width("Liaison avec l'ordinateur de bord :"), ly - 2, link ? OK : RED);
            ly = text(g, "Ponts : /rebirth pont definir <id> <y0> <y1> [nom], ou pont sol / plafond <id> sur place.", x + 8, ly + 18, inner - 16, DIM);
            text(g, "Anneaux : sélection pos1 / pos2 puis /rebirth anneau definir <id> <sections> <rayonInterieur>.", x + 8, ly + 2, inner - 16, DIM);
            return;
        }
        int room = inner - 16 - (tab.equals("aide") ? 186 : 230);
        int k = 0;
        for (Object[] r : rows) {
            int y = (int) r[0];
            if (k++ % 2 == 1) g.fill(x + 1, y, x + inner - 1, y + ROW, 0x14000000 | 0x62E6F2);
            g.fill(x + 1, y + ROW - 1, x + inner - 1, y + ROW, 0x3322505E);
            g.fill(x + 1, y + 4, x + 3, y + ROW - 4, (int) r[3]);
            g.drawString(font, fit((String) r[1], room), x + 10, y + 4, (int) r[3], false);
            g.drawString(font, fit((String) r[2], room), x + 10, y + 14, DIM, false);
        }
        if (rows.isEmpty()) g.drawString(font, tab.equals("aide") ? "Aucune demande d'aide." : "Aucun joueur en ligne.", x + 10, py + 66, DIM, false);
        if (tab.equals("equipage") && confirmReset != null)
            g.drawString(font, fit("Réinitialiser : inventaire vidé, nom et puce oubliés, retour au point d'apparition, dossier Meridian remis à zéro.", inner - 70), x, py + ph - 26, RED, false);
    }
}
