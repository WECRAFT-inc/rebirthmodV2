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
 * Fiche de poste et groupes (menu N, ou /travail). La fiche se consulte, elle ne se choisit pas : le staff attribue les métiers dans un fichier.
 * Tout vient du serveur (panneau « work ») ; chaque action renvoie l'écran à jour (« work-refresh »).
 */
public class WorkScreen extends MeridianPanel {
    enum Tab { JOB("Fiche de poste", ChipUi.Icon.USER), GROUPS("Groupes", ChipUi.Icon.GROUP);
        final String label; final ChipUi.Icon icon;
        Tab(String l, ChipUi.Icon i) { label = l; icon = i; } }

    private static Tab tab = Tab.JOB;
    private static String groupSel = "";
    private JsonObject data;
    /** Sous-mode : "" ou "create" (nouveau groupe). */
    private String mode = "";
    private int nearPick;
    private boolean entreprise;
    private EditBox box, box2;

    public WorkScreen(JsonObject data) { super("À bord"); this.data = data; pw = 480; ph = 300; tag = "Menu N"; }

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
        if (tab == Tab.GROUPS) groupsInit(x, y, w, bottom);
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
        int quit = (mw - 4) * 45 / 100;
        small("Quitter", x, bottom - 22, quit, Style.WARN, () -> { JsonObject o = a("grp.leave"); o.addProperty("id", id); act(o); });
        if (rank.equals("chef")) small("Dissoudre", x + quit + 4, bottom - 22, mw - quit - 4, Style.DANGER, () -> { JsonObject o = a("grp.disband"); o.addProperty("id", id); act(o); });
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
            case JOB -> "Fiche de poste";
            case GROUPS -> mode.equals("create") ? "Créer un groupe" : "Groupes";
        });
        int ty = y + 20;
        if (!data.has("link") || !data.get("link").getAsBoolean()) pill(g, "Ordinateur de bord hors ligne", x + w - spacedWidth("ORDINATEUR DE BORD HORS LIGNE", 1) - 9, y + 4, AMB);
        switch (tab) {
            case JOB -> job(g, x, ty, w);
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
            int ny = text(g, "Aucun métier ne vous est encore attribué.", x, y + 4, w, TX);
            text(g, "C'est l'équipe d'organisation qui répartit les postes. Votre fiche apparaîtra ici dès que ce sera fait.", x, ny + 4, w, MU);
            return;
        }
        g.pose().pushPose(); g.pose().translate(x, y + 2, 0); g.pose().scale(1.35f, 1.35f, 1); g.drawString(font, fit(s(me, "job"), (int) (w / 1.35f)), 0, 0, TX, false); g.pose().popPose();
        g.drawString(font, fit(s(me, "service") + (s(me, "category").isEmpty() ? "" : " · " + s(me, "category")) + (b(me, "chief") ? " · chef de service" : ""), w), x, y + 17, CY, false);
        int ny = y + 32;
        if (!s(me, "desc").isEmpty()) ny = text(g, s(me, "desc"), x, ny, w, TX) + 5;
        if (me.has("tasks") && !me.getAsJsonArray("tasks").isEmpty()) {
            label(g, "Vos tâches", x, ny); ny += 13;
            for (JsonElement e : me.getAsJsonArray("tasks")) { g.fill(x, ny + 3, x + 3, ny + 5, CY); ny = text(g, e.getAsString(), x + 9, ny, w - 9, MU) + 2; }
        }
        ny += 4; g.fill(x, ny, x + w, ny + 1, 0x5522505E); ny += 6;
        row(g, "Lieu", s(me, "place"), x, ny, w); ny += 12;
        String shift = s(me, "shift"); StringBuilder t = new StringBuilder(me.has("level") ? "niveau " + me.get("level").getAsInt() : "");
        if (me.has("tags")) for (JsonElement e : me.getAsJsonArray("tags")) t.append(t.length() > 0 ? ", " : "").append(e.getAsString());
        row(g, "Accès", t + (shift.isEmpty() ? "" : " · quart " + shift), x, ny, w); ny += 15;
        int max = top() + ch() - 12;
        label(g, "Chefs", x, ny); label(g, "Collègues", x + w / 2, ny);
        liste(g, arr("chiefs"), x, ny + 12, w / 2 - 6, max); liste(g, arr("mates"), x + w / 2, ny + 12, w / 2, max);
    }
    private void liste(GuiGraphics g, JsonArray l, int x, int y, int w, int max) {
        if (l.isEmpty()) { g.drawString(font, "personne pour l'instant", x, y, DIM, false); return; }
        int i = 0; for (JsonElement e : l) { if (y > max - 10 && l.size() - i > 1) { g.drawString(font, "et " + (l.size() - i) + " autres", x, y, DIM, false); return; } person(g, e.getAsJsonObject(), x, y, w); y += 11; i++; }
    }

    private void person(GuiGraphics g, JsonObject p, int x, int y, int w) {
        ChipUi.dot(g, x + 2, y + 3, b(p, "on") ? OK : DIM);
        g.drawString(font, fit(s(p, "n") + "  ·  " + s(p, "job"), w - 10), x + 8, y, b(p, "on") ? TX : MU, false);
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
            if (t == Tab.GROUPS && !arr("invites").isEmpty()) ChipUi.dot(g, px + 14 + RAIL - 9, ry + 9, AMB);
            ry += 23;
        }
    }
}
