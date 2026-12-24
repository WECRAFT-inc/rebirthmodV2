package fr.wecraft.rebirth.client.chip;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.identity.ClientIdentity;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.staff.Staff;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

/**
 * Panneau de modération : signalements du filtre, conversations de la puce (lecture, suppression, export), mots
 * surveillés, staff et grades. Les vues affichées dépendent des droits du grade.
 */
public class ModerationScreen extends GlassScreen {
    private static JsonObject data = new JsonObject();
    private static String view = "flags", conv = "";
    private String confirm = "", grade = "", cat = "insulte";
    private int count = 120, poll;
    private boolean demo;
    private static final String[][] VIEWS = {{"flags", "Signalements"}, {"convs", "Conversations"}, {"words", "Mots surveillés"}, {"staff", "Staff et grades"}};
    private static final int[] COLORS = {0xE0564E, 0xF2B33D, 0x3FBF77, 0x2FA7A0, 0x3E8EF0, 0x7A5CD0, 0xC9568E, 0x8A97A6};

    public ModerationScreen() { super("Modération"); }

    public static ModerationScreen forTest(JsonObject d, String v, String k) { data = d; view = v; conv = k; ModerationScreen s = new ModerationScreen(); s.demo = true; return s; }

    /** Données reçues ; {@code show} : ouvre l'écran. */
    public static void on(JsonObject o, boolean show) {
        data = o;
        Minecraft mc = Minecraft.getInstance();
        if (show) { view = "flags"; mc.setScreen(new ModerationScreen()); }
    }

    /** Conversation exportée : écrite en texte dans rebirth-exports/. */
    public static void onExport(JsonObject o) {
        try {
            Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("rebirth-exports");
            Files.createDirectories(dir);
            String n = ChipData.str(o, "name", "conversation").replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
            Path f = dir.resolve((n.isEmpty() ? "conversation" : n.length() > 60 ? n.substring(0, 60) : n) + " " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss")) + ".txt");
            Files.writeString(f, ChipData.str(o, "text", ""));
            ClientChip.toast("Exportée : rebirth-exports/" + f.getFileName(), true);
            net.minecraft.Util.getPlatform().openPath(dir);
        } catch (Exception e) { ClientChip.toast("Export impossible : " + e.getMessage(), false); }
    }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private boolean can(String perm) { return ChipData.arr(data, "perms").contains(new JsonPrimitive(perm)); }

    private JsonObject req(String op) {
        JsonObject a = ClientIdentity.act(op);
        a.addProperty("view", view); a.addProperty("ck", view.equals("convs") ? conv : ""); a.addProperty("cn", count); a.addProperty("q", val("find"));
        return a;
    }
    private void send(JsonObject a) { if (!demo) ClientIdentity.send(a); }
    private void open(String v) { view = v; confirm = ""; send(req("mod.open")); }

    @Override protected void init() { size(560, 310); if (data.size() == 0 || !str(data, "view").equals(view)) send(req("mod.open")); }
    @Override public void tick() { super.tick(); if (++poll % 40 == 0) send(req("mod.open")); }
    @Override protected void back() { if (!grade.isEmpty()) grade = ""; else if (view.equals("convs") && !conv.isEmpty()) conv = ""; else { onClose(); if (!demo) ClientIdentity.send(ClientIdentity.act("admin")); } }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        beginFrame(g, mouseX, mouseY, pt);
        int x = px + 14, y = py + 12, w = pw - 28;
        icon(g, Icon.SHIELD, x - 1f, y - 1f, 14, CY);
        bold(g, "Modération", x + 17, y + 1, 1.15f, TXT);
        String esc = "Échap : retour";
        small(g, esc, x + w - smallWidth(esc), y + 3, FAINT);
        y += 20;
        int h = py + ph - 12 - y, lw = pw < 480 ? 92 : 104, ly = y;
        Icon[] ic = {Icon.ALERT, Icon.MSG, Icon.BELL, Icon.GROUP};
        String[] need = {"messages", "messages", "filtre", "staff"};
        for (int i = 0; i < VIEWS.length; i++) {
            if (!can(need[i])) continue;
            boolean sel = VIEWS[i][0].equals(view), hot = over(x, ly, lw, 20);
            if (sel || hot) row(g, x, ly, lw, 20, sel ? CY : 0, sel);
            icon(g, ic[i], x + 6f, ly + 5f, 10, sel ? CY : MUTED);
            small(g, VIEWS[i][1], x + 21, ly + 7, sel ? TXT : MUTED);
            if (i == 0 && lngOf(data, "open") > 0) { String n = String.valueOf(lngOf(data, "open")); int bw = smallWidth(n) + 7; Gfx.roundRect(g, x + lw - bw - 4, ly + 5, bw, 10, 5, 0xFFE03A3A, 0xFFE03A3A); small(g, n, x + lw - bw - 1, ly + 7, 0xFFFFFFFF); }
            final String v = VIEWS[i][0];
            hits.add(new Hit(x, ly, lw, 20, () -> open(v)));
            ly += 23;
        }
        if (!can("messages") && !can("filtre") && !can("staff")) { empty(g, x, y, w, h, Icon.SHIELD, "Votre grade n'a aucun droit de modération."); endFrame(g, mouseX, mouseY, pt); return; }
        int cx = x + lw + 12, cw = w - lw - 12;
        Gfx.line(g, cx - 6, y, cx - 6, y + h, hair(), 0x30BFE4EC, 0x30BFE4EC);
        switch (view) {
            case "convs" -> convs(g, cx, y, cw, h);
            case "words" -> words(g, cx, y, cw, h);
            case "staff" -> { if (grade.isEmpty()) staff(g, cx, y, cw, h); else edit(g, cx, y, cw, h); }
            default -> flags(g, cx, y, cw, h);
        }
        endFrame(g, mouseX, mouseY, pt);
    }

    private static long lngOf(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsLong() : 0; }
    private static int catColor(String c) { return c.equals("insulte") ? RED : c.equals("alerte") ? AMB : 0xFF9C8CFF; }

    /* ============================================================ signalements */

    private void flags(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray l = ChipData.arr(data, "flags");
        if (l.isEmpty()) { empty(g, x, y, w, h, Icon.SHIELD, "Rien à vérifier. Les messages contenant un mot surveillé arrivent ici."); return; }
        float yy = beginList(g, "flags", x, y, w, h), y0 = yy;
        for (JsonElement e : l) {
            JsonObject f = e.getAsJsonObject();
            boolean done = !str(f, "done").isEmpty();
            var lines = wrap(str(f, "x"), w - 20);
            int hh = 34 + lines.size() * 10, Y = Math.round(yy), c = catColor(str(f, "cat"));
            if (Y + hh > y && Y < y + h) {
                row(g, x, Y, w, hh, done ? 0x50506068 : c, false);
                String tag = str(f, "cat") + " · " + str(f, "w");
                int tw = smallWidth(tag) + 10;
                Gfx.roundRect(g, x + 8, Y + 5, tw, 11, 5, al(c, done ? 0x30 : 0x70), al(c, done ? 0x20 : 0x50));
                small(g, tag, x + 13, Y + 8, done ? MUTED : 0xFFFFFFFF);
                String who = str(f, "n") + " (" + str(f, "mc") + ") · " + str(f, "src") + " · " + ChipScreen.ago(lngOf(f, "t"));
                small(g, trimSmall(who, w - tw - 20), x + 13 + tw, Y + 8, done ? FAINT : MUTED);
                int ty = Y + 19;
                for (FormattedCharSequence q : lines) { g.drawString(font, q, x + 8, ty, done ? MUTED : TXT, false); ty += 10; }
                int bx = x + 8, id = f.get("id").getAsInt();
                String k = str(f, "k"), i = str(f, "i");
                link(g, bx, ty + 1, done ? "Rouvrir (traité par " + str(f, "done") + ")" : "Marquer comme traité", done ? FAINT : GREEN, () -> { JsonObject a = req("mod.flag"); a.addProperty("id", id); a.addProperty("done", !done); send(a); });
                bx += smallWidth(done ? "Rouvrir (traité par " + str(f, "done") + ")" : "Marquer comme traité") + 14;
                if (!i.isEmpty()) {
                    boolean ask = confirm.equals("f" + id);
                    link(g, bx, ty + 1, ask ? "Confirmer la suppression" : "Supprimer le message", RED, () -> { if (!ask) { confirm = "f" + id; return; } confirm = ""; JsonObject a = req("mod.del"); a.addProperty("k", k); a.addProperty("i", i); send(a); });
                    bx += smallWidth(ask ? "Confirmer la suppression" : "Supprimer le message") + 14;
                }
                if (k.contains("|") || k.startsWith("#")) link(g, bx, ty + 1, w < 320 ? "Conversation" : "Ouvrir la conversation", CY, () -> { conv = k; open("convs"); });
            }
            yy += hh + 5;
        }
        endList(g, yy - y0);
    }

    private void link(GuiGraphics g, int x, int y, String s, int color, Runnable r) {
        int w = smallWidth(s);
        boolean hot = over(x - 2, y - 2, w + 4, 11);
        small(g, s, x, y, hot ? 0xFFFFFFFF : color);
        if (hot) Gfx.line(g, x, y + 8, x + w, y + 8, hair(), color, color);
        hit(x - 2, y - 2, w + 4, 11, r);
    }

    /* ============================================================ conversations */

    private void convs(GuiGraphics g, int x, int y, int w, int h) {
        int lw = Math.min(150, w * 38 / 100);
        input(g, "find", x, y, lw, "Chercher un nom…", 40, () -> send(req("mod.open")));
        JsonArray l = ChipData.arr(data, "convs");
        float yy = beginList(g, "convs", x, y + 19, lw, h - 19), y0 = yy;
        for (JsonElement e : l) {
            JsonObject c = e.getAsJsonObject();
            String k = str(c, "k");
            boolean sel = k.equals(conv);
            int Y = Math.round(yy);
            if (sel || over(x, Y, lw, 26)) row(g, x, Y, lw, 26, 0, sel);
            icon(g, ChipData.bool(c, "g") ? Icon.GROUP : Icon.USER, x + 4f, Y + 4f, 10, sel ? CY : MUTED);
            text(g, trim(str(c, "n"), lw - 24), x + 18, Y + 4, sel ? TXT : 0xFFD2DEE3);
            small(g, trimSmall(lngOf(c, "c") + " · " + str(c, "x"), lw - 24), x + 18, Y + 16, FAINT);
            hit(x, Y, lw, 26, () -> { conv = k; count = 120; confirm = ""; listTop("conv"); send(req("mod.open")); });
            yy += 28;
        }
        endList(g, yy - y0);
        if (l.isEmpty()) small(g, "Aucune conversation.", x + 4, y + 26, FAINT);
        int cx = x + lw + 12, cw = w - lw - 12;
        if (conv.isEmpty() || !str(data, "k").equals(conv)) { empty(g, cx, y, cw, h, Icon.MSG, conv.isEmpty() ? "Choisissez une conversation." : "Chargement…"); return; }
        final String k = conv;
        int total = (int) lngOf(data, "total");
        text(g, trim(str(data, "kn"), cw - 82), cx, y + 3, TXT);
        boolean ask = confirm.equals("conv");
        btn(g, cx + cw - 76, y, 76, ask ? "Tout supprimer ?" : "Supprimer tout", RED, () -> { if (!ask) { confirm = "conv"; return; } confirm = ""; JsonObject a = req("mod.delconv"); a.addProperty("k", k); conv = ""; a.addProperty("ck", ""); send(a); });
        JsonArray m = ChipData.arr(data, "conv");
        int top = y + 19, bh = h - 38;
        yy = beginList(g, "conv", cx, top, cw, bh); y0 = yy;
        // du plus récent au plus ancien : on lit d'abord ce qui vient de se passer
        for (int n = m.size() - 1; n >= 0; n--) {
            JsonObject x0 = m.get(n).getAsJsonObject();
            var lines = str(x0, "x").isEmpty() ? List.<FormattedCharSequence>of() : wrap(str(x0, "x"), cw - 22);
            boolean pic = x0.has("p");
            int hh = 13 + lines.size() * 10 + (pic ? 66 : 0), Y = Math.round(yy);
            if (Y + hh > top && Y < top + bh) {
                boolean sys = str(x0, "f").isEmpty(), hot = over(cx, Y, cw, hh);
                if (hot) Gfx.roundRect(g, cx, Y, cw, hh, 3, 0x20BFE4EC, 0x14BFE4EC);
                small(g, sys ? "Système" : str(x0, "n"), cx + 4, Y + 3, sys ? FAINT : CY);
                String t = ChipScreen.ago(lngOf(x0, "t"));
                small(g, t, cx + 10 + smallWidth(sys ? "Système" : str(x0, "n")), Y + 3, FAINT);
                int ty = Y + 12;
                if (pic) { ChipPhotos.drawShared(g, str(x0, "p"), cx + 4, ty, 110, 62); ty += 66; }
                for (FormattedCharSequence q : lines) { g.drawString(font, q, cx + 4, ty, sys ? MUTED : TXT, false); ty += 10; }
                String i = str(x0, "i");
                boolean sure = confirm.equals(i);
                icon(g, Icon.TRASH, cx + cw - 14, Y + 2f, 10, sure ? RED : over(cx + cw - 16, Y, 16, 13) ? RED : hot ? MUTED : FAINT);
                if (sure) small(g, "Sûr ?", cx + cw - 38, Y + 4, RED);
                hit(cx + cw - 40, Y, 40, 13, () -> { if (!sure) { confirm = i; return; } confirm = ""; JsonObject a = req("mod.del"); a.addProperty("k", k); a.addProperty("i", i); send(a); });
            }
            yy += hh + 3;
        }
        if (m.size() < total && m.size() < 600) { link(g, cx + 4, Math.round(yy) + 2, "Afficher les messages plus anciens (" + (total - m.size()) + ")", CY, () -> { count += 200; send(req("mod.open")); }); yy += 14; }
        endList(g, yy - y0);
        // export
        int by = y + h - 14;
        Runnable exp = () -> { int n; try { n = Integer.parseInt(val("exp").replaceAll("[^0-9]", "")); } catch (NumberFormatException e) { n = 200; } JsonObject a = req("mod.export"); a.addProperty("k", k); a.addProperty("n", n); send(a); };
        small(g, "Exporter les", cx, by + 5, MUTED);
        int ex = cx + smallWidth("Exporter les") + 5;
        input(g, "exp", ex, by, 40, "200", 4, exp);
        int room = cw - 60 - (ex + 49 - cx);
        for (String t : new String[]{"derniers messages (sur " + total + ")", "derniers messages", "derniers", "/ " + total}) if (smallWidth(t) <= room) { small(g, t, ex + 45, by + 5, MUTED); break; }
        btn(g, cx + cw - 56, by, 56, "Exporter", CY, exp);
    }

    /* ============================================================ mots */

    private void words(GuiGraphics g, int x, int y, int w, int h) {
        small(g, trimSmall("Le message part quand même ; le staff est prévenu.", w), x, y + 2, MUTED);
        String[] names = {"Insultes", "Hors RP", "Alertes"};
        int bw = (w - 8) / 3;
        for (int i = 0; i < 3; i++) { String c = Staff.CATS[i]; btn(g, x + i * (bw + 4), y + 15, bw, names[i] + " (" + ChipData.arr(ChipData.obj(data, "words"), c).size() + ")", c.equals(cat) ? catColor(c) : FAINT, () -> { cat = c; listTop("words"); }); }
        Runnable add = () -> { if (val("word").isBlank()) return; JsonObject a = req("mod.word"); a.addProperty("cat", cat); a.addProperty("w", val("word").trim()); send(a); set("word", ""); };
        input(g, "word", x, y + 35, w - 74, "Ajouter un mot ou une expression…", 40, add);
        btn(g, x + w - 70, y + 35, 70, "Ajouter", GREEN, add);
        float yy = beginList(g, "words", x, y + 56, w, h - 72);
        int cx = x, Y = Math.round(yy);
        for (JsonElement e : ChipData.arr(ChipData.obj(data, "words"), cat)) {
            String s = e.getAsString();
            int cw = font.width(s) + 24;
            if (cx + cw > x + w) { cx = x; Y += 19; }
            boolean hot = over(cx, Y, cw, 15);
            Gfx.roundRect(g, cx, Y, cw, 15, 7.5f, al(catColor(cat), hot ? 0x60 : 0x38), al(catColor(cat), hot ? 0x48 : 0x24));
            text(g, s, cx + 8, Y + 4, TXT);
            text(g, "×", cx + cw - 12, Y + 4, hot ? 0xFFFFFFFF : MUTED);
            hit(cx, Y, cw, 15, () -> { JsonObject a = req("mod.word"); a.addProperty("cat", cat); a.addProperty("w", s); a.addProperty("del", true); send(a); });
            cx += cw + 5;
        }
        endList(g, Y + 19 - yy);
        small(g, trimSmall("Clic sur un mot : le retirer. Les variantes d'écriture sont reconnues.", w), x, y + h - 8, FAINT);
    }

    /* ============================================================ staff */

    private void staff(GuiGraphics g, int x, int y, int w, int h) {
        int lw = w * 56 / 100, rx = x + lw + 12, rw = w - lw - 12;
        caps(g, "Membres", x, y + 2, CY);
        JsonObject mem = ChipData.obj(data, "members");
        JsonArray gr = ChipData.arr(data, "grades");
        float yy = beginList(g, "mem", x, y + 14, lw, h - 34), y0 = yy;
        if (mem != null) for (String u : mem.keySet()) {
            JsonObject m = mem.getAsJsonObject(u), gg = find(gr, str(m, "g"));
            int Y = Math.round(yy), c = 0xFF000000 | (int) (gg == null ? 0x8A97A6 : lngOf(gg, "c"));
            row(g, x, Y, lw, 20, c, false);
            int gw = Math.min(92, lw * 46 / 100);
            text(g, trim(str(m, "n"), lw - gw - 38), x + 9, Y + 6, TXT);
            String n = gg == null ? "?" : str(gg, "n");
            btn(g, x + lw - 24 - gw, Y + 3, gw, n, c, () -> { JsonObject a = req("mod.member"); a.addProperty("u", u); a.addProperty("g", next(gr, str(m, "g"))); send(a); });
            boolean ask = confirm.equals(u);
            icon(g, Icon.TRASH, x + lw - 18, Y + 4f, 12, ask || over(x + lw - 20, Y, 20, 20) ? RED : FAINT);
            hit(x + lw - 20, Y, 20, 20, () -> { if (!ask) { confirm = u; ClientChip.toast("Cliquez encore pour retirer " + str(m, "n") + " du staff.", false); return; } confirm = ""; JsonObject a = req("mod.member"); a.addProperty("u", u); a.addProperty("g", ""); send(a); });
            yy += 22;
        }
        if (mem == null || mem.size() == 0) { small(g, "Personne d'inscrit. Les opérateurs du serveur ont déjà tous les droits.", x, Math.round(yy) + 4, FAINT); yy += 16; }
        // joueurs en ligne qui ne sont pas du staff : un clic pour les inscrire
        small(g, "En ligne", x, Math.round(yy) + 6, MUTED); yy += 16;
        for (JsonElement e : ChipData.arr(data, "online")) {
            JsonObject o = e.getAsJsonObject();
            if (mem != null && mem.has(str(o, "u"))) continue;
            int Y = Math.round(yy);
            text(g, trim(str(o, "n"), lw - 110) + (ChipData.bool(o, "op") ? "  (opérateur)" : ""), x + 9, Y + 4, MUTED);
            btn(g, x + lw - 72, Y + 1, 72, "Inscrire", CY, () -> { JsonObject a = req("mod.member"); a.addProperty("u", str(o, "u")); a.addProperty("g", gr.isEmpty() ? "" : str(gr.get(gr.size() - 1).getAsJsonObject(), "id")); send(a); });
            yy += 17;
        }
        endList(g, yy - y0);
        Runnable add = () -> { if (val("mname").isBlank() || gr.isEmpty()) return; JsonObject a = req("mod.member"); a.addProperty("n", val("mname").trim()); a.addProperty("g", str(gr.get(gr.size() - 1).getAsJsonObject(), "id")); send(a); set("mname", ""); };
        input(g, "mname", x, y + h - 14, lw - 74, "Pseudo…", 16, add);
        btn(g, x + lw - 70, y + h - 14, 70, "Inscrire", GREEN, add);

        caps(g, "Grades", rx, y + 2, CY);
        yy = beginList(g, "grades", rx, y + 14, rw, h - 34); y0 = yy;
        for (JsonElement e : gr) {
            JsonObject o = e.getAsJsonObject();
            int Y = Math.round(yy), c = 0xFF000000 | (int) lngOf(o, "c");
            boolean hot = over(rx, Y, rw, 28);
            row(g, rx, Y, rw, 28, c, hot);
            text(g, trim(str(o, "n"), rw - 20), rx + 9, Y + 5, TXT);
            int n = ChipData.arr(o, "p").size();
            small(g, n == Staff.PERMS.length ? "Tous les droits" : n + " droit" + (n > 1 ? "s" : ""), rx + 9, Y + 17, MUTED);
            hit(rx, Y, rw, 28, () -> edit(o));
            yy += 31;
        }
        endList(g, yy - y0);
        btn(g, rx, y + h - 14, rw, "Nouveau grade", GREEN, () -> edit(null));
    }

    private static JsonObject find(JsonArray l, String id) { for (JsonElement e : l) if (str(e.getAsJsonObject(), "id").equals(id)) return e.getAsJsonObject(); return null; }
    private static String next(JsonArray l, String id) { for (int i = 0; i < l.size(); i++) if (str(l.get(i).getAsJsonObject(), "id").equals(id)) return str(l.get((i + 1) % l.size()).getAsJsonObject(), "id"); return l.isEmpty() ? "" : str(l.get(0).getAsJsonObject(), "id"); }

    private final Set<String> perms = new HashSet<>();
    private int color = COLORS[4];
    private String start = "";

    private void edit(JsonObject o) {
        grade = o == null ? "new" : str(o, "id");
        perms.clear();
        if (o != null) for (JsonElement e : ChipData.arr(o, "p")) perms.add(e.getAsString());
        color = o == null ? COLORS[4] : (int) lngOf(o, "c");
        start = o == null ? "" : str(o, "n");
        clearInputs();
        saved.put("gn", start);
        confirm = "";
    }

    private void edit(GuiGraphics g, int x, int y, int w, int h) {
        caps(g, grade.equals("new") ? "Nouveau grade" : "Grade « " + start + " »", x, y + 2, CY);
        Runnable save = () -> {
            JsonObject a = req("mod.grade"); a.addProperty("id", grade.equals("new") ? "" : grade); a.addProperty("n", val("gn")); a.addProperty("c", color);
            JsonArray p = new JsonArray(); perms.forEach(p::add); a.add("p", p);
            if (val("gn").trim().length() < 2) { ClientChip.toast("Donnez un nom au grade.", false); return; }
            send(a); grade = "";
        };
        input(g, "gn", x, y + 14, 170, "Nom du grade", 24, save);
        for (int i = 0; i < COLORS.length; i++) {
            int c = 0xFF000000 | COLORS[i], bx = x + 182 + i * 20;
            Gfx.roundRect(g, bx + 2, y + 15, 12, 12, 6, c, Gfx.mix(c, 0xFF05080A, 0.3f));
            if (COLORS[i] == color) Gfx.roundStroke(g, bx, y + 13, 16, 16, 8, hair() * 1.6f, 0xFFFFFFFF);
            final int k = COLORS[i];
            hits.add(new Hit(bx, y + 13, 18, 16, () -> color = k));
        }
        for (int i = 0; i < Staff.PERMS.length; i++) {
            String k = Staff.PERMS[i][0];
            toggle(g, x, y + 36 + i * 19, w, Staff.PERMS[i][1], perms.contains(k), () -> { if (!perms.remove(k)) perms.add(k); });
        }
        btn(g, x, y + h - 14, 80, "Annuler", MUTED, () -> grade = "");
        if (!grade.equals("new")) btn(g, x + 84, y + h - 14, 100, confirm.equals("gdel") ? "Confirmer ?" : "Supprimer", RED, () -> { if (!confirm.equals("gdel")) { confirm = "gdel"; return; } confirm = ""; JsonObject a = req("mod.grade"); a.addProperty("id", grade); a.addProperty("del", true); send(a); grade = ""; });
        btn(g, x + w - 100, y + h - 14, 100, "Enregistrer", GREEN, save);
    }
}
