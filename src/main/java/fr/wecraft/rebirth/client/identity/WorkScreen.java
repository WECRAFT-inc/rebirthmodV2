package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.wecraft.rebirth.client.chip.ChipUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Écran Travail (menu N › Travail, ou /travail) : mon métier, offres (postes et missions publiés par les RH) et groupes.
 * Tout vient du serveur (panneau « work ») ; chaque action renvoie l'écran à jour (« work-refresh »).
 */
public class WorkScreen extends MeridianPanel {
    enum Tab { JOB("Métier", ChipUi.Icon.USER), OFFERS("Offres", ChipUi.Icon.BELL), GROUPS("Groupes", ChipUi.Icon.GROUP);
        final String label; final ChipUi.Icon icon;
        Tab(String l, ChipUi.Icon i) { label = l; icon = i; } }

    private static Tab tab = Tab.JOB;
    private static String groupSel = "";
    private JsonObject data;
    /** Sous-mode : "" ; "publish" (nouvelle offre) ; "apply:<id>" ; "create" (groupe) ; "quit" (confirmer). */
    private String mode = "";
    private int jobPick, placesPick = 1, nearPick;
    private boolean entreprise, mission;
    private EditBox box, box2;

    public WorkScreen(JsonObject data) { super("Travail"); this.data = data; pw = 480; ph = 300; tag = "Menu N"; }

    public static WorkScreen forTest(JsonObject o, int t) { tab = Tab.values()[t]; return new WorkScreen(o); }

    public void refresh(JsonObject o) { data = o; mode = ""; rebuildWidgets(); }

    private static final int RAIL = 104;
    private int cx() { return px + 14 + RAIL + 8; }
    private int cw() { return pw - 28 - RAIL - 8; }
    private int top() { return py + 30; }
    private int ch() { return py + ph - 12 - top(); }

    private JsonObject me() { return data.has("me") ? data.getAsJsonObject("me") : new JsonObject(); }
    private JsonArray arr(String k) { return data.has(k) && data.get(k).isJsonArray() ? data.getAsJsonArray(k) : new JsonArray(); }
    private static String s(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : ""; }
    private static boolean b(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).getAsBoolean(); }

    private boolean rh() { return data.has("rh") && data.get("rh").getAsBoolean(); }

    /** Hauteur d'une offre : en-tête, et une ligne par candidature pour les RH. */
    private int offerH(JsonObject of) { return 33 + (of.has("cands") ? of.getAsJsonArray("cands").size() * 15 + (of.getAsJsonArray("cands").isEmpty() ? 0 : 3) : 0); }

    private void act(JsonObject a) { ClientIdentity.send(a); }
    private JsonObject a(String op) { return ClientIdentity.act(op); }

    private MButton small(String label, int x, int y, int w, Style st, Runnable r) { return addRenderableWidget(new MButton(x, y, w, 14, label, st, r)); }

    @Override
    protected void init() {
        super.init();
        int ry = top();
        for (Tab t : Tab.values()) {
            addRenderableWidget(new MButton(px + 14, ry, RAIL, 20, t.label, Style.TAB, () -> { tab = t; mode = ""; rebuildWidgets(); })).left(23).selected(tab == t);
            ry += 23;
        }
        addRenderableWidget(new MButton(px + 14, py + ph - 34, RAIL, 20, "‹ Menu", Style.GHOST, () -> ClientIdentity.send(ClientIdentity.act("menu"))));
        int x = cx() + 8, w = cw() - 16, y = top() + 20, bottom = top() + ch();
        switch (tab) {
            case JOB -> {
                if (!s(me(), "job").isEmpty()) {
                    if (mode.equals("quit")) {
                        button("Oui, quitter mon poste", x, bottom - 26, w / 2 - 2, Style.DANGER, () -> act(a("work.quit")));
                        button("Annuler", x + w / 2 + 2, bottom - 26, w / 2 - 2, Style.GHOST, () -> { mode = ""; rebuildWidgets(); });
                    } else button("Quitter mon poste…", x + w / 2 + 2, bottom - 26, w / 2 - 2, Style.WARN, () -> { mode = "quit"; rebuildWidgets(); });
                }
                if (!mode.equals("quit")) button("Voir les offres", x, bottom - 26, w / 2 - 2, Style.GHOST, () -> { tab = Tab.OFFERS; rebuildWidgets(); });
            }
            case OFFERS -> {
                JsonArray jobs = arr("jobs");
                if (mode.equals("publish") && rh()) {
                    small((!mission ? "✔ " : "") + "Poste", x, y, 60, Style.TAB, () -> { mission = false; rebuildWidgets(); }).selected(!mission);
                    small((mission ? "✔ " : "") + "Mission", x + 64, y, 64, Style.TAB, () -> { mission = true; rebuildWidgets(); }).selected(mission);
                    small("− place", x + w - 76, y, 38, Style.GHOST, () -> { placesPick = Math.max(1, placesPick - 1); rebuildWidgets(); });
                    small("+ " + placesPick, x + w - 36, y, 36, Style.GHOST, () -> { placesPick = Math.min(20, placesPick + 1); rebuildWidgets(); });
                    if (!mission && !jobs.isEmpty()) {
                        jobPick = Math.floorMod(jobPick, jobs.size());
                        small("‹", x, y + 20, 16, Style.GHOST, () -> { jobPick--; rebuildWidgets(); });
                        small(fit(jobs.get(jobPick).getAsString(), w - 44), x + 18, y + 20, w - 36, Style.TAB, () -> {}).selected(true);
                        small("›", x + w - 16, y + 20, 16, Style.GHOST, () -> { jobPick++; rebuildWidgets(); });
                    } else box2 = field(x, y + 17, w, "Titre de la mission (ex. : réparer l'antenne du pont 4)", 60);
                    box = field(x, y + 40, w, "Description : ce qu'il faut faire, quand, qui on cherche…", 200);
                    button("Publier", x, y + 64, w / 2 - 2, Style.SOLID, () -> {
                        JsonObject o = a("work.offer"); o.addProperty("kind", mission ? "mission" : "poste");
                        if (!mission && !jobs.isEmpty()) o.addProperty("job", jobs.get(jobPick).getAsString());
                        if (mission && box2 != null) o.addProperty("title", box2.getValue());
                        o.addProperty("text", box.getValue()); o.addProperty("places", placesPick); act(o); });
                    button("Annuler", x + w / 2 + 2, y + 64, w / 2 - 2, Style.GHOST, () -> { mode = ""; rebuildWidgets(); });
                    return;
                }
                if (mode.startsWith("apply:")) {
                    String id = mode.substring(6);
                    box = field(x, y + 14, w, "Votre mot : expérience, motivation…", 200);
                    setInitialFocus(box);
                    button("Envoyer ma candidature", x, y + 40, w / 2 - 2, Style.SOLID, () -> { JsonObject o = a("work.apply"); o.addProperty("id", id); o.addProperty("text", box.getValue()); act(o); });
                    button("Annuler", x + w / 2 + 2, y + 40, w / 2 - 2, Style.GHOST, () -> { mode = ""; rebuildWidgets(); });
                    return;
                }
                if (rh()) small("+ Publier", x + w - 66, top() + 4, 66, Style.SOLID, () -> { mode = "publish"; rebuildWidgets(); });
                int cy = y + 2;
                for (JsonElement e : arr("offers")) {
                    JsonObject of = e.getAsJsonObject();
                    if (cy + offerH(of) > bottom - 4) break;
                    String id = s(of, "id");
                    if (rh()) {
                        small("Fermer", x + w - 54, cy + 2, 54, Style.WARN, () -> { JsonObject o = a("work.offer.close"); o.addProperty("id", id); act(o); });
                        int ly = cy + 33;
                        if (of.has("cands")) for (JsonElement c : of.getAsJsonArray("cands")) {
                            String cid = s(c.getAsJsonObject(), "id");
                            boolean mis = s(of, "kind").equals("mission");
                            small(mis ? "Retenir" : "Embaucher", x + w - 136, ly, 74, Style.SOLID, () -> { JsonObject o = a("work.app"); o.addProperty("id", cid); o.addProperty("ok", true); act(o); });
                            small("Refuser", x + w - 60, ly, 60, Style.GHOST, () -> { JsonObject o = a("work.app"); o.addProperty("id", cid); o.addProperty("ok", false); act(o); });
                            ly += 15;
                        }
                    } else if (b(of, "applied")) small("Envoyée", x + w - 76, cy + 2, 76, Style.TAB, () -> {}).active = false;
                    else small("Candidater", x + w - 76, cy + 2, 76, Style.SOLID, () -> { mode = "apply:" + id; rebuildWidgets(); }).active = data.has("chip") && data.get("chip").getAsBoolean();
                    cy += offerH(of) + 3;
                }
            }
            case GROUPS -> groupsInit(x, y, w, bottom);
        }
    }

    private JsonObject selectedGroup() {
        JsonArray gs = arr("groups");
        for (JsonElement e : gs) if (s(e.getAsJsonObject(), "id").equals(groupSel)) return e.getAsJsonObject();
        if (!gs.isEmpty()) { groupSel = s(gs.get(0).getAsJsonObject(), "id"); return gs.get(0).getAsJsonObject(); }
        return null;
    }

    private void groupsInit(int x, int y, int w, int bottom) {
        if (mode.equals("create")) {
            box = field(x, y + 14, w - 80, "Nom (3 à 32 caractères)", 32);
            box2 = field(x + w - 76, y + 14, 76, "Sigle", 5);
            setInitialFocus(box);
            small((entreprise ? "✔ " : "") + "Entreprise", x, y + 40, 90, Style.TAB, () -> { entreprise = true; rebuildWidgets(); }).selected(entreprise);
            small((!entreprise ? "✔ " : "") + "Groupe / association", x + 94, y + 40, 130, Style.TAB, () -> { entreprise = false; rebuildWidgets(); }).selected(!entreprise);
            button("Créer", x, y + 60, w / 2 - 2, Style.SOLID, () -> {
                JsonObject o = a("grp.create"); o.addProperty("name", box.getValue()); o.addProperty("sigle", box2.getValue()); o.addProperty("kind", entreprise ? "entreprise" : "groupe"); act(o); });
            button("Annuler", x + w / 2 + 2, y + 60, w / 2 - 2, Style.GHOST, () -> { mode = ""; rebuildWidgets(); });
            return;
        }
        // rangée des groupes + créer
        int gx = x;
        for (JsonElement e : arr("groups")) {
            JsonObject g = e.getAsJsonObject();
            String id = s(g, "id"), sg = s(g, "sigle");
            int bw = font.width(sg) + 16;
            if (gx + bw > x + w - 70) break;
            small(sg, gx, y - 2, bw, Style.TAB, () -> { groupSel = id; rebuildWidgets(); }).selected(id.equals(groupSel) || (groupSel.isEmpty() && gx == x));
            gx += bw + 3;
        }
        small("+ Créer", x + w - 54, y - 2, 54, Style.SOLID, () -> { mode = "create"; rebuildWidgets(); });
        int cy = y + 16;
        for (JsonElement e : arr("invites")) {
            JsonObject iv = e.getAsJsonObject();
            String id = s(iv, "id");
            small("Rejoindre", x + w - 130, cy, 66, Style.SOLID, () -> { JsonObject o = a("grp.join"); o.addProperty("id", id); act(o); });
            small("Refuser", x + w - 60, cy, 60, Style.GHOST, () -> { JsonObject o = a("grp.decline"); o.addProperty("id", id); act(o); });
            cy += 17;
        }
        JsonObject g = selectedGroup();
        if (g == null) return;
        String id = s(g, "id"), rank = s(g, "rank");
        int gy = cy + 22;
        // membres (colonne gauche), avec actions selon le rang
        int mw = w / 2 - 4, my = gy + 12;
        for (JsonElement e : g.getAsJsonArray("members")) {
            if (my > bottom - 44) break;
            JsonObject m = e.getAsJsonObject();
            String u = s(m, "uuid"), r = s(m, "rank");
            boolean self = minecraft.player != null && u.equals(minecraft.player.getUUID().toString());
            if (!self && rank.equals("chef")) {
                String next = r.equals("membre") ? "adjoint" : "membre";
                small(r.equals("membre") ? "▲" : "▼", x + mw - 34, my, 16, Style.GHOST, () -> { JsonObject o = a("grp.rank"); o.addProperty("id", id); o.addProperty("target", u); o.addProperty("rank", next); act(o); });
            }
            if (!self && rankIdx(rank) > rankIdx(r)) small("✕", x + mw - 16, my, 16, Style.WARN, () -> { JsonObject o = a("grp.kick"); o.addProperty("id", id); o.addProperty("target", u); act(o); });
            my += 15;
        }
        // invitation d'une personne proche
        JsonArray near = arr("near");
        if (rankIdx(rank) >= 1 && !near.isEmpty()) {
            nearPick = Math.floorMod(nearPick, near.size());
            JsonObject n = near.get(nearPick).getAsJsonObject();
            small("‹", x, bottom - 40, 14, Style.GHOST, () -> { nearPick--; rebuildWidgets(); });
            small("Inviter " + fit(s(n, "name"), mw - 70), x + 16, bottom - 40, mw - 32, Style.SOLID, () -> {
                JsonObject o = a("grp.invite"); o.addProperty("id", id); o.addProperty("target", s(n, "uuid")); act(o); });
            small("›", x + mw - 14, bottom - 40, 14, Style.GHOST, () -> { nearPick++; rebuildWidgets(); });
        }
        small("Quitter", x, bottom - 22, 60, Style.WARN, () -> { JsonObject o = a("grp.leave"); o.addProperty("id", id); act(o); });
        if (rank.equals("chef")) small("Dissoudre", x + 64, bottom - 22, 70, Style.DANGER, () -> { JsonObject o = a("grp.disband"); o.addProperty("id", id); act(o); });
        // discussion (colonne droite)
        int rx = x + w / 2 + 4, rw = w / 2 - 4;
        box = field(rx, bottom - 22, rw - 64, "Message…", 200);
        small("Envoyer", rx + rw - 60, bottom - 19, 60, Style.SOLID, this::sendChat);
    }

    private void sendChat() {
        JsonObject g = selectedGroup();
        if (g == null || box == null || box.getValue().isBlank()) return;
        JsonObject o = a("grp.say"); o.addProperty("id", s(g, "id")); o.addProperty("text", box.getValue()); act(o);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (tab == Tab.GROUPS && box != null && box.isFocused() && (key == 257 || key == 335) && mode.isEmpty()) { sendChat(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    private static int rankIdx(String r) { return r.equals("chef") ? 2 : r.equals("adjoint") ? 1 : 0; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = cx() + 8, w = cw() - 16, y = top(), bottom = top() + ch();
        card(g, cx(), y, cw(), ch(), switch (tab) {
            case JOB -> "Mon métier";
            case OFFERS -> mode.equals("publish") ? "Nouvelle offre des RH" : mode.startsWith("apply:") ? "Candidater" : "Postes et missions à pourvoir";
            case GROUPS -> mode.equals("create") ? "Créer un groupe" : "Groupes";
        });
        int ty = y + 20;
        if (!data.has("link") || !data.get("link").getAsBoolean()) pill(g, "Ordinateur de bord hors ligne", x + w - spacedWidth("ORDINATEUR DE BORD HORS LIGNE", 1) - 9, y + 4, AMB);
        switch (tab) {
            case JOB -> job(g, x, ty, w);
            case OFFERS -> offers(g, x, ty, w, bottom);
            case GROUPS -> groups(g, x, ty, w, bottom);
        }
    }

    private void row(GuiGraphics g, String k, String v, int x, int y, int w) {
        g.drawString(font, k, x, y, MU, false);
        g.drawString(font, fit(v.isEmpty() ? "—" : v, w - 70), x + 70, y, TX, false);
    }

    private void job(GuiGraphics g, int x, int y, int w) {
        JsonObject me = me();
        if (s(me, "job").isEmpty()) {
            int ny = text(g, "Vous n'avez pas encore de poste à bord.", x, y, w, TX);
            text(g, "Consultez les offres d'emploi : un chef de service peut vous embaucher. Le bureau RH peut aussi vous affecter depuis la console.", x, ny + 4, w, MU);
            return;
        }
        row(g, "Poste", s(me, "job"), x, y, w);
        row(g, "Service", s(me, "service") + (s(me, "category").isEmpty() ? "" : " · " + s(me, "category")), x, y + 13, w);
        String shift = s(me, "shift");
        row(g, "Quart", shift.isEmpty() ? "libre" : shift, x, y + 26, w / 2);
        row(g, "Accès", me.has("level") ? "niveau " + me.get("level").getAsInt() : "—", x + w / 2, y + 26, w / 2);
        StringBuilder t = new StringBuilder();
        if (me.has("tags")) for (JsonElement e : me.getAsJsonArray("tags")) { if (t.length() > 0) t.append(", "); t.append("#").append(e.getAsString()); }
        String extra = (b(me, "chief") ? "chef de service" : "") + (b(me, "rh") ? (b(me, "chief") ? " · " : "") + "RH : publie les offres" : "");
        row(g, "Droits", t + (t.length() > 0 && !extra.isEmpty() ? " · " : "") + extra, x, y + 39, w);
        int ny = y + 54;
        if (!s(me, "desc").isEmpty()) ny = text(g, s(me, "desc"), x, ny, w, MU) + 4;
        g.fill(x, ny, x + w, ny + 1, 0x5522505E);
        ny += 5;
        label(g, "Chefs", x, ny);
        int cy = ny + 12;
        for (JsonElement e : arr("chiefs")) { person(g, e.getAsJsonObject(), x, cy, w / 2 - 6); cy += 11; if (cy > top() + ch() - 40) break; }
        if (arr("chiefs").isEmpty()) g.drawString(font, "—", x + 8, cy, DIM, false);
        label(g, "Collègues", x + w / 2, ny);
        int my = ny + 12;
        for (JsonElement e : arr("mates")) { person(g, e.getAsJsonObject(), x + w / 2, my, w / 2); my += 11; if (my > top() + ch() - 40) break; }
        if (arr("mates").isEmpty()) g.drawString(font, "—", x + w / 2 + 8, my, DIM, false);
    }

    private void person(GuiGraphics g, JsonObject p, int x, int y, int w) {
        ChipUi.dot(g, x + 2, y + 3, b(p, "on") ? OK : DIM);
        g.drawString(font, fit(s(p, "n") + "  ·  " + s(p, "job"), w - 10), x + 8, y, b(p, "on") ? TX : MU, false);
    }

    private void offers(GuiGraphics g, int x, int y, int w, int bottom) {
        if (mode.equals("publish")) { text(g, "Postes : un métier du fichier ; l'embauche le donne. Missions : une tâche ponctuelle.", x, y + 88, w, DIM); return; }
        if (mode.startsWith("apply:")) { text(g, "Les RH du vaisseau reçoivent votre candidature et vous répondent.", x, y, w, MU); return; }
        JsonArray offers = arr("offers");
        if (offers.isEmpty()) text(g, "Aucun poste ni mission à pourvoir pour l'instant." + (rh() ? " Publiez-en avec « + Publier »." : ""), x, y + 4, w, MU);
        int cy = y + 2;
        for (JsonElement e : offers) {
            JsonObject of = e.getAsJsonObject();
            int h = offerH(of);
            if (cy + h > bottom - 4) { g.drawString(font, "…", x, cy, DIM, false); break; }
            boolean mis = s(of, "kind").equals("mission");
            int acc = mis ? AMB : CY2;
            g.fill(x, cy, x + w, cy + h, 0x40030A0E);
            g.fill(x, cy, x + 2, cy + h, acc);
            g.drawString(font, fit(s(of, "job"), w - 90), x + 6, cy + 3, TX, false);
            g.drawString(font, fit((mis ? "Mission" : "Poste · " + s(of, "service")) + " · " + s(of, "places") + " place(s)", w - 90), x + 6, cy + 13, acc, false);
            if (!s(of, "text").isEmpty()) g.drawString(font, fit(s(of, "text"), w - 12), x + 6, cy + 23, MU, false);
            if (of.has("cands")) {
                int ly = cy + 33;
                if (of.getAsJsonArray("cands").isEmpty()) g.drawString(font, "", x, ly, DIM, false);
                for (JsonElement c : of.getAsJsonArray("cands")) {
                    JsonObject ap = c.getAsJsonObject();
                    g.drawString(font, fit("▸ " + s(ap, "name") + (s(ap, "text").isEmpty() ? "" : " — « " + s(ap, "text") + " »"), w - 150), x + 10, ly + 3, TX, false);
                    ly += 15;
                }
            }
            cy += h + 3;
        }
        JsonArray mine = arr("myApps");
        if (!mine.isEmpty() && cy < bottom - 24 && !rh()) {
            label(g, "Mes candidatures", x, cy + 2);
            cy += 14;
            for (int i = mine.size() - 1; i >= 0 && cy < bottom - 10; i--) {
                JsonObject ap = mine.get(i).getAsJsonObject();
                String st = s(ap, "status");
                int c = st.equals("ok") ? OK : st.equals("no") ? RED : st.equals("closed") ? DIM : AMB;
                String lbl = st.equals("ok") ? "retenue" : st.equals("no") ? "refusée" : st.equals("closed") ? "offre fermée" : "en attente";
                g.drawString(font, fit(s(ap, "job") + " — " + lbl, w), x + 8, cy, c, false);
                cy += 10;
            }
        }
    }

    private void groups(GuiGraphics g, int x, int y, int w, int bottom) {
        if (mode.equals("create")) { text(g, "Nom et sigle (2 à 5 lettres). Vous en serez le chef ; vous inviterez ensuite les personnes proches.", x, y, w, MU); return; }
        int cy = y + 16;
        for (JsonElement e : arr("invites")) {
            JsonObject iv = e.getAsJsonObject();
            g.drawString(font, fit("Invitation : " + s(iv, "name") + " [" + s(iv, "sigle") + "]", w - 140), x, cy + 3, AMB, false);
            cy += 17;
        }
        JsonObject gr = selectedGroup();
        if (gr == null) { text(g, "Vous n'êtes dans aucun groupe. Créez une entreprise, une association ou une bande, puis invitez les personnes proches.", x, cy + 4, w, MU); return; }
        int col = 0xFF000000 | gr.get("color").getAsInt();
        g.fill(x, cy, x + 3, cy + 18, col);
        g.drawString(font, fit(s(gr, "name") + "  [" + s(gr, "sigle") + "]", w - 150), x + 8, cy + 1, TX, false);
        g.drawString(font, (s(gr, "kind").equals("entreprise") ? "Entreprise" : "Groupe") + " · vous : " + s(gr, "rank"), x + 8, cy + 10, MU, false);
        String cs = "CAISSE " + gr.get("caisse").getAsLong();
        pill(g, cs, x + w - spacedWidth(cs, 1) - 9, cy + 2, col);
        int gy = cy + 22, mw = w / 2 - 4;
        label(g, "Membres", x, gy);
        int my = gy + 12;
        for (JsonElement e : gr.getAsJsonArray("members")) {
            if (my > bottom - 44) break;
            JsonObject m = e.getAsJsonObject();
            ChipUi.dot(g, x + 2, my + 3, b(m, "on") ? OK : DIM);
            String r = s(m, "rank");
            String rk = r.equals("chef") ? "★ " : r.equals("adjoint") ? "☆ " : "";
            g.drawString(font, fit(rk + s(m, "n"), mw - 44), x + 8, my + 3, r.equals("chef") ? col : TX, false);
            my += 15;
        }
        // discussion
        int rx = x + w / 2 + 4, rw = w / 2 - 4;
        label(g, "Discussion", rx, gy);
        g.fill(rx, gy + 12, rx + rw, bottom - 26, 0x50030A0E);
        JsonArray chat = gr.getAsJsonArray("chat");
        List<String[]> lines = new ArrayList<>();
        for (JsonElement e : chat) { JsonObject m = e.getAsJsonObject(); lines.add(new String[]{s(m, "n"), s(m, "x")}); }
        int ly = bottom - 36;
        for (int i = lines.size() - 1; i >= 0 && ly > gy + 14; i--) {
            String[] l = lines.get(i);
            String t = l[0].isEmpty() ? l[1] : l[0] + " : " + l[1];
            var split = font.split(net.minecraft.network.chat.Component.literal(t), rw - 8);
            ly -= 10 * (split.size() - 1);
            int yy = ly;
            for (var seq : split) { if (yy > gy + 13) g.drawString(font, seq, rx + 4, yy, l[0].isEmpty() ? DIM : TX, false); yy += 10; }
            ly -= 10;
        }
        if (lines.isEmpty()) g.drawString(font, "Aucun message. /groupe " + s(gr, "sigle") + " <message> marche aussi.", rx + 4, gy + 16, DIM, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int ry = top();
        for (Tab t : Tab.values()) {
            ChipUi.icon(g, t.icon, px + 14 + 7, ry + 6, tab == t ? CY : MU);
            if (t == Tab.OFFERS && rh()) { int n = 0; for (JsonElement e : arr("offers")) if (e.getAsJsonObject().has("cands")) n += e.getAsJsonObject().getAsJsonArray("cands").size(); if (n > 0) ChipUi.dot(g, px + 14 + RAIL - 9, ry + 9, AMB); }
            if (t == Tab.GROUPS && !arr("invites").isEmpty()) ChipUi.dot(g, px + 14 + RAIL - 9, ry + 9, AMB);
            ry += 23;
        }
    }
}
