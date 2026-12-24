package fr.wecraft.rebirth.client.chip;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Appli Votes : à gauche les scrutins, à droite la fiche (choix, hémicycle, participation) ou le formulaire d'ouverture.
 * Les règles sont tenues par le serveur ({@link fr.wecraft.rebirth.chip.Votes}) ; ici on montre et on demande.
 */
final class VotesPage {
    private VotesPage() {}

    private static boolean past, form;
    private static String open = "", sure = "", seen = "";
    private static final TreeSet<Integer> picked = new TreeSet<>();
    private static JsonObject read;
    private static long skew;

    // formulaire
    private static int kind, time = 1, aud, level = 2, quorum;
    private static boolean secret = true, live, multi;
    private static final String[] KINDS = {"Pour / Contre", "Oui / Non", "Choix libres"}, KEYS = {"pc", "on", "libre"}, TIMES = {"5 min", "15 min", "1 h", "24 h", "Sans limite"};
    private static final int[] MINUTES = {5, 15, 60, 1440, 0}, QUORUMS = {0, 25, 50, 75};

    private static final int[] FREE = {0xFF5FD6E6, 0xFFF2B33D, 0xFFA98BFA, 0xFF5CE69A, 0xFFFF8A5B, 0xFFE879B9};
    private static final int BLANK = 0xFF8FA3AD;

    static void leave() { form = false; sure = ""; }
    static void test(String id, boolean closed, boolean create, boolean full) { open = id; past = closed; form = create; read = null; seen = ""; kind = full ? 2 : 0; aud = full ? 1 : 0; quorum = full ? 2 : 0; live = multi = full; }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private static int num(JsonObject o, String k) { return o != null && o.has(k) ? o.get(k).getAsInt() : 0; }
    private static long lng(JsonObject o, String k) { return o != null && o.has(k) ? o.get(k).getAsLong() : 0; }
    private static long now() { return System.currentTimeMillis() + skew; }

    private static int color(JsonObject v, int i) {
        return switch (str(v, "k")) { case "pc" -> i == 0 ? GREEN : i == 1 ? RED : BLANK; case "on" -> i == 0 ? GREEN : RED; default -> FREE[i % FREE.length]; };
    }

    /** « 4 min 12 », « 3 h 05 », « 2 j ». */
    private static String left(long ms) {
        long s = Math.max(0, ms / 1000);
        return s < 60 ? s + " s" : s < 3600 ? s / 60 + " min " + String.format("%02d", s % 60) : s < 86_400 ? s / 3600 + " h " + String.format("%02d", s / 60 % 60) : s / 86_400 + " j " + s / 3600 % 24 + " h";
    }

    private static void ask(String op, String id, TreeSet<Integer> c) {
        JsonObject a = GlassScreen.act(op);
        a.addProperty("id", id);
        if (c != null) { JsonArray l = new JsonArray(); c.forEach(l::add); a.add("c", l); }
        ClientChip.send(a);
    }

    static void draw(ChipScreen s, GuiGraphics g, int x, int y, int w, int h, int top) {
        JsonObject d = ClientChip.app("votes");
        if (d != read) { read = d; if (d.has("now")) skew = lng(d, "now") - System.currentTimeMillis(); }
        List<JsonObject> on = new ArrayList<>(), off = new ArrayList<>();
        for (JsonElement e : ChipData.arr(d, "list")) (e.getAsJsonObject().has("closed") ? off : on).add(e.getAsJsonObject());
        boolean can = ChipData.bool(d, "can");
        // onglets et bouton, alignés à droite du titre
        int r = x + w;
        if (can) { int bw = smallWidth("Ouvrir un vote") + 18; r -= bw; s.btn(g, r, top - 1, bw, form ? "Annuler" : "Ouvrir un vote", form ? MUTED : GREEN, () -> { form = !form; s.clearInputs(); }); r -= 10; }
        String b = "Terminés " + off.size(), a = "En cours " + on.size();
        r -= smallWidth(b) + 14; s.tabPill(g, r, top - 1, b, past && !form, CY, () -> { past = true; form = false; s.clearInputs(); });
        r -= smallWidth(a) + 18; s.tabPill(g, r, top - 1, a, !past && !form, CY, () -> { past = false; form = false; s.clearInputs(); });
        if (form && can) { create(s, g, x, y, w, h, d); return; }
        List<JsonObject> l = past ? off : on;
        if (l.isEmpty()) {
            GlassScreen.empty(g, x, y, w, h - 10, Icon.VOTE, past ? "Aucun vote terminé." : can ? "Aucun vote en cours. Ouvrez-en un avec le bouton en haut à droite." : "Aucun vote en cours. En ouvrir un demande le niveau " + num(d, "min") + ".");
            return;
        }
        JsonObject sel = l.get(0);
        for (JsonObject v : l) if (str(v, "id").equals(open)) sel = v;
        if (!str(sel, "id").equals(open)) choose(s, sel);
        String mine = open + ChipData.arr(sel, "mine");       // bulletin connu du serveur : on ne le recharge que s'il a changé
        if (!mine.equals(seen)) { seen = mine; picked.clear(); for (JsonElement e : ChipData.arr(sel, "mine")) picked.add(e.getAsInt()); }
        int lw = Math.min(176, w * 36 / 100), used = 0;
        float y0 = s.beginList(g, "votes", x, y, lw, h);
        for (JsonObject v : l) {
            List<String> q = lines(str(v, "q"), lw - 18, -1);
            int Y = Math.round(y0) + used, rh = q.size() > 1 ? 41 : 30;
            used += rh + 3;
            if (Y < y - rh || Y > y + h) continue;
            boolean me = v == sel, done = v.has("closed"), voted = ChipData.bool(v, "voted"), hot = s.over(x, Y, lw - 2, rh);
            int c = done ? num(v, "ok") == 1 ? GREEN : num(v, "ok") == 0 ? RED : MUTED : voted || !ChipData.bool(v, "in") ? MUTED : AMB;
            row(g, x, Y, lw - 2, rh, c, me || hot);
            text(g, q.get(0), x + 9, Y + 5, me ? 0xFFFFFFFF : TXT);
            if (q.size() > 1) text(g, q.size() > 2 ? trim(q.get(1) + " " + q.get(2) + " …", lw - 18) : q.get(1), x + 9, Y + 16, me ? 0xFFFFFFFF : TXT);
            String t = done ? str(v, "verdict") : (voted ? "A voté" : ChipData.bool(v, "in") ? "À voter" : "Suivi") + (lng(v, "end") > 0 ? " · " + left(lng(v, "end") - now()) : "");
            small(g, trimSmall(t, lw - 18), x + 9, Y + rh - 11, c);
            final JsonObject V = v;
            s.hit(x, Y, lw - 2, rh, () -> choose(s, V));
        }
        s.endList(g, used);
        sheet(s, g, x + lw + 14, y, w - lw - 14, h, sel);
    }

    private static void choose(ChipScreen s, JsonObject v) {
        open = str(v, "id"); sure = "";
        s.listTop("voteFiche");
    }

    /* ============================================================ fiche */

    private static void sheet(ChipScreen s, GuiGraphics g, int x, int y, int w, int h, JsonObject v) {
        boolean done = v.has("closed"), in = ChipData.bool(v, "in"), voted = ChipData.bool(v, "voted"), many = num(v, "max") > 1, res = v.has("res");
        JsonArray o = ChipData.arr(v, "o"), n = ChipData.arr(v, "res"), who = ChipData.arr(v, "who");
        int nv = num(v, "nv"), ne = Math.max(1, num(v, "ne")), foot = !done && in || ChipData.bool(v, "own") ? 34 : 17, body = h - foot, sum = 0, oh = h > 200 ? 19 : 16;
        for (JsonElement e : n) sum += e.getAsInt();
        float f0 = s.beginList(g, "voteFiche", x, y, w, body);
        int y0 = Math.round(f0), yy = y0, hw = Math.min(118, w * 42 / 100), tw = w - hw - 10;
        // en-tête : nature du scrutin, question, auteur ; l'hémicycle en regard
        caps(g, (str(v, "k").equals("pc") ? "Vote" : "Sondage") + (ChipData.bool(v, "secret") ? " · secret" : " · nominatif"), x, yy + 1, CY);
        yy += 12;
        for (String line : lines(str(v, "q"), tw, 1.15f)) { bold(g, line, x, yy, 1.15f, 0xFFFFFFFF); yy += 12; }
        yy += 2;
        if (!str(v, "d").isEmpty()) for (String line : lines(str(v, "d"), tw, 0)) { small(g, line, x, yy, MUTED); yy += 9; }
        String to = " · " + str(v, "aud").toLowerCase(java.util.Locale.ROOT), by1 = str(v, "n") + (str(v, "job").isEmpty() ? "" : " · " + str(v, "job")) + to;
        small(g, trimSmall(smallWidth(by1) <= tw ? by1 : str(v, "n") + to, tw), x, yy + 1, FAINT); yy += 12;
        yy = Math.max(yy, y0 + seats(g, x + w - hw, y0 + 2, hw, v, n, nv, ne) + 4);
        // verdict
        if (done) {
            int c = num(v, "ok") == 1 ? GREEN : num(v, "ok") == 0 ? RED : CY;
            Gfx.roundRect(g, x, yy, w, 18, 5, al(c, 0x40), al(c, 0x1C)); Gfx.roundStroke(g, x, yy, w, 18, 5, hair(), al(c, 0xB0));
            String t = trimBold(str(v, "verdict"), w - 20, 1.15f);
            bold(g, t, x + (w - boldWidth(t, 1.15f)) / 2, yy + 4.5f, 1.15f, Gfx.mix(c, 0xFFFFFFFF, 0.55f));
            yy += 21;
        }
        // choix ; à réponses multiples, les pourcentages se lisent sur les votants
        String names = ""; int hy = 0;
        int base = Math.max(1, many ? nv : sum);
        for (int i = 0; i < o.size(); i++) {
            int c = color(v, i), k = res ? n.get(i).getAsInt() : 0, I = i;
            boolean mine = picked.contains(i), act = !done && in, hot = s.over(x, yy, w, oh);
            Gfx.roundRect(g, x, yy, w, oh, 4, hot && act ? 0x40BFE4EC : 0x1EBFE4EC, hot && act ? 0x2CBFE4EC : 0x12BFE4EC);
            if (res && sum > 0 && k > 0) Gfx.roundRect(g, x, yy, Math.max(8, Math.min(w, w * (float) k / base)), oh, 4, al(c, 0x58), al(c, 0x2C));
            if (mine || done && num(v, "win") == i) Gfx.roundStroke(g, x, yy, w, oh, 4, hair(), al(c, 0xE0));
            float bx = x + 7, by = yy + oh / 2f - 4, R = many ? 2 : 4;
            Gfx.roundRect(g, bx, by, 8, 8, R, mine ? c : 0x50060B0F, mine ? c : 0x50060B0F); Gfx.roundStroke(g, bx, by, 8, 8, R, hair(), mine ? c : 0x90BFE4EC);
            if (mine) icon(g, Icon.CHECK, bx + 0.6f, by + 0.6f, 6.8f, 0xFF081014);
            String pct = res ? Math.round(100f * k / base) + " %" : "", cnt = res ? String.valueOf(k) : "";
            int rx = x + w - 8 - smallWidth(pct);
            small(g, pct, rx, yy + oh / 2 - 3, MUTED);
            float cw = res ? boldWidth(cnt, 1) : 0;
            if (res) bold(g, cnt, x + w - 38 - cw, yy + oh / 2 - 4, 1, 0xFFFFFFFF);
            text(g, trim(o.get(i).getAsString(), w - 26 - (res ? 46 + Math.round(cw) : 0)), x + 21, yy + oh / 2 - 4, mine ? 0xFFFFFFFF : TXT);
            if (hot && i < who.size()) { names = o.get(i).getAsString() + " : " + (who.get(i).getAsString().isEmpty() ? "personne" : who.get(i).getAsString()); hy = yy; }
            if (act) s.hit(x, yy, w, oh, () -> { if (many) { if (!picked.remove(I)) picked.add(I); } else if (!picked.remove(I)) { picked.clear(); picked.add(I); } });
            yy += oh + 2;
        }
        if (!who.isEmpty()) { small(g, "Passez sur un choix pour voir qui l'a pris.", x, yy + 1, FAINT); yy += 9; }
        else if (!res) { small(g, "Résultats cachés jusqu'à la clôture.", x, yy + 1, FAINT); yy += 9; }
        s.endList(g, yy - y0 + 2);

        // pied : participation et quorum, puis les boutons
        int fy = y + body + 4, quorum = num(v, "quorum");
        float part = Math.min(1, nv / (float) ne);
        boolean reached = quorum == 0 || nv * 100 >= quorum * num(v, "ne");
        String p = nv + " sur " + num(v, "ne") + " · " + Math.round(part * 100) + " %", t = done ? "Clos le " + date(lng(v, "closed")) : lng(v, "end") > 0 ? "Encore " + left(lng(v, "end") - now()) : "Sans limite";
        if (quorum > 0) p += reached ? " · quorum atteint" : " · quorum " + quorum + " %";
        small(g, trimSmall(p, w - smallWidth(t) - 8), x, fy, reached ? TXT : AMB);
        small(g, t, x + w - smallWidth(t), fy, !done && lng(v, "end") > 0 && lng(v, "end") - now() < 60_000 ? AMB : MUTED);
        bar(g, x, fy + 9, w, 3, part, reached ? CY : AMB);
        if (quorum > 0) Gfx.roundRect(g, x + w * quorum / 100f - 0.5f, fy + 7, 1, 7, 0.5f, 0xFFEAF4F7, 0xFFEAF4F7);
        String id = str(v, "id");
        int by = fy + 16, bx = x;
        if (!done && in) {
            TreeSet<Integer> old = new TreeSet<>();
            for (JsonElement e : ChipData.arr(v, "mine")) old.add(e.getAsInt());
            boolean change = !picked.equals(old), ready = change && !(picked.isEmpty() && !voted);
            String lab = !voted ? "Voter" : picked.isEmpty() ? "Retirer mon vote" : change ? "Changer mon vote" : "Vote enregistré";
            int bw = Math.max(86, smallWidth(lab) + 20);
            TreeSet<Integer> c = new TreeSet<>(picked);
            s.btn(g, bx, by, bw, lab, ready ? GREEN : voted && !change ? CY : FAINT, () -> { if (ready) ask("vote.cast", id, c); else if (!voted) ClientChip.toast("Choisissez d'abord une réponse.", false); });
        }
        if (ChipData.bool(v, "own")) {
            int rx = x + w;
            boolean ask = sure.equals("del" + id);
            int dw = smallWidth("Confirmer") + 16; rx -= dw;
            s.btn(g, rx, by, dw, ask ? "Confirmer" : "Supprimer", RED, () -> { if (ask) { sure = ""; ask("vote.del", id, null); } else sure = "del" + id; });
            if (!done) {
                boolean end = sure.equals("end" + id);
                int ew = smallWidth("Clore maintenant") + 16; rx -= ew + 5;
                s.btn(g, rx, by, ew, end ? "Confirmer" : "Clore maintenant", AMB, () -> { if (end) { sure = ""; ask("vote.close", id, null); } else sure = "end" + id; });
            }
        }
        if (!names.isEmpty()) {                     // qui a choisi quoi : une bulle au-dessus de tout, sous le choix ou au-dessus s'il manque de place
            List<String> l = lines(names, w - 16, 0);
            if (l.size() > 6) { l = new ArrayList<>(l.subList(0, 6)); l.set(5, trimSmall(l.get(5) + " …", w - 16)); }
            int bh = l.size() * 9 + 7, ny = hy + oh + bh + 2 > y + h ? hy - bh - 2 : hy + oh + 2;
            Gfx.roundRect(g, x, ny, w, bh, 5, 0xFA13232B, 0xFA0B141A); Gfx.roundStroke(g, x, ny, w, bh, 5, hair(), 0xA05FD6E6);
            for (int i = 0; i < l.size(); i++) small(g, l.get(i), x + 8, ny + 5 + i * 9, TXT);
        }
    }

    private static String date(long t) { return new java.text.SimpleDateFormat("dd/MM à HH:mm", java.util.Locale.FRANCE).format(new java.util.Date(t)); }

    /** Coupe un texte en lignes ; k : échelle du gras, 0 pour le petit texte, -1 pour le texte courant. */
    private static List<String> lines(String s, int w, float k) {
        List<String> l = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        for (String m : s.split(" ")) {
            String t = b.isEmpty() ? m : b + " " + m;
            if (!b.isEmpty() && (k > 0 ? boldWidth(t, k) : k < 0 ? Gfx.measure(net.minecraft.client.Minecraft.getInstance().font, t, false, 1) : smallWidth(t)) > w) { l.add(b.toString()); b = new StringBuilder(m); } else b = new StringBuilder(t);
        }
        if (!b.isEmpty()) l.add(b.toString());
        l.replaceAll(t -> k > 0 ? trimBold(t, w, k) : k < 0 ? trim(t, w) : trimSmall(t, w));
        return l;
    }
    private static String trimBold(String s, int w, float k) {
        if (boldWidth(s, k) <= w) return s;
        while (s.length() > 1 && boldWidth(s + "…", k) > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    /** Hémicycle : une place par inscrit, colorée par choix de gauche à droite ; les absents restent vides. Renvoie la hauteur prise. */
    private static int seats(GuiGraphics g, int x, int y, int w, JsonObject v, JsonArray n, int nv, int ne) {
        int total = Math.min(140, Math.max(ne, nv)), rows = total <= 5 ? 1 : total <= 16 ? 2 : total <= 36 ? 3 : total <= 70 ? 4 : total <= 105 ? 5 : 6;
        float cx = x + w / 2f, R = w / 2f - 5.5f, in = R * (rows <= 2 ? 0.76f : 0.56f), cy = y + R + 3, arc = 0;
        float[] rad = new float[rows];
        for (int i = 0; i < rows; i++) { rad[i] = rows == 1 ? R : in + (R - in) * i / (rows - 1); arc += rad[i]; }
        List<float[]> at = new ArrayList<>();
        int left = total;
        float gap = rows == 1 ? 14 : (R - in) / (rows - 1);
        for (int i = 0; i < rows; i++) {
            int k = i == rows - 1 ? left : Math.min(left, Math.round(total * rad[i] / arc));
            left -= k;
            if (k > 1) gap = Math.min(gap, (float) Math.PI * rad[i] / (k - 1));
            for (int j = 0; j < k; j++) { double t = Math.PI * (k == 1 ? 0.5 : j / (double) (k - 1)); at.add(new float[]{(float) t, cx - (float) Math.cos(t) * rad[i], cy - (float) Math.sin(t) * rad[i]}); }
        }
        at.sort((p, q) -> Float.compare(p[0], q[0]));
        // couleurs : les voix par choix (réparties au prorata si plusieurs réponses), puis les votants sans résultat visible, puis les absents
        int sum = 0;
        for (JsonElement e : n) sum += e.getAsInt();
        int voters = Math.round(nv * total / (float) Math.max(ne, Math.max(1, nv))), done = 0, seen = 0;
        int[] col = new int[at.size()];
        if (sum > 0) for (int i = 0; i < n.size(); i++) { seen += n.get(i).getAsInt(); int to = Math.min(col.length, Math.round(voters * seen / (float) sum)); while (done < to) col[done++] = color(v, i); }
        while (done < Math.min(voters, col.length)) col[done++] = CY;
        float r = Math.max(1.4f, Math.min(5.2f, gap * 0.40f));
        for (int i = 0; i < col.length; i++) {
            float[] p = at.get(i);
            if (col[i] == 0) { Gfx.roundRect(g, p[1] - r, p[2] - r, 2 * r, 2 * r, r, 0x26BFE4EC, 0x26BFE4EC); if (r > 2) Gfx.roundStroke(g, p[1] - r, p[2] - r, 2 * r, 2 * r, r, hair(), 0x50BFE4EC); }
            else Gfx.roundRect(g, p[1] - r, p[2] - r, 2 * r, 2 * r, r, Gfx.mix(col[i], 0xFFFFFFFF, 0.18f), Gfx.mix(col[i], 0xFF05080A, 0.16f));
        }
        String big = String.valueOf(nv);
        float k = w > 100 ? 1.7f : 1.4f;
        bold(g, big, cx - boldWidth(big, k) / 2, cy - 4 - 10 * k * 0.8f, k, 0xFFFFFFFF);
        String t = nv > 1 ? "votants" : "votant";
        small(g, t, Math.round(cx - smallWidth(t) / 2f), Math.round(cy - 3), MUTED);
        return Math.round(cy + 6 - y);
    }

    /* ============================================================ formulaire */

    private static int group(GuiGraphics g, String title, int x, int y) { caps(g, title, x, y + 1, MUTED); return y + 10; }

    /** Pastilles à choix unique, à la ligne si besoin ; renvoie l'ordonnée suivante. */
    private static int pills(ChipScreen s, GuiGraphics g, int x, int y, int w, String[] l, int sel, java.util.function.IntConsumer set) {
        int X = x;
        for (int i = 0; i < l.length; i++) {
            int pw = smallWidth(l[i]) + 14, k = i;
            if (X > x && X + pw > x + w) { X = x; y += 17; }
            X = s.tabPill(g, X, y, l[i], sel == i, CY, () -> set.accept(k));
        }
        return y + 20;
    }

    private static void create(ChipScreen s, GuiGraphics g, int x, int y, int w, int h, JsonObject d) {
        int lw = (w - 16) * 52 / 100, rx = x + lw + 16, rw = w - lw - 16;
        // ce qu'on demande
        int yy = group(g, "Question", x, y);
        s.input(g, "vq", x, yy, lw, "Dérouter le vaisseau vers Proxima ?", 120, null); yy += 17;
        s.input(g, "vd", x, yy, lw, "Précisions (facultatif)", 200, null); yy += 20;
        yy = group(g, "Réponses", x, yy);
        yy = pills(s, g, x, yy, lw, KINDS, kind, i -> kind = i);
        if (kind == 2) {
            int cw = (lw - 6) / 2;
            for (int i = 0; i < 6; i++) s.input(g, "vo" + i, x + i % 2 * (cw + 6), yy + i / 2 * 17, cw, i < 2 ? "Choix " + (i + 1) : "Facultatif", 40, null);
            yy += 53;
            s.toggle(g, x, yy, lw, "Plusieurs réponses possibles", multi, () -> multi = !multi);
        } else {
            String[] o = kind == 0 ? new String[]{"Pour", "Contre", "Abstention"} : new String[]{"Oui", "Non"};
            int X = x;
            for (int i = 0; i < o.length; i++) { int c = i == 0 ? GREEN : i == 1 ? RED : BLANK; dot(g, X + 4, yy + 3, c); small(g, o[i], X + 11, yy + 1, TXT); X += smallWidth(o[i]) + 26; }
            yy += 13;
            for (String line : lines(kind == 0 ? "Vote officiel : adopté si les Pour dépassent les Contre. L'abstention compte dans la participation." : "Sondage simple : la réponse la plus donnée l'emporte.", lw, 0)) { small(g, line, x, yy, FAINT); yy += 9; }
        }
        // à qui, combien de temps
        yy = group(g, "Durée", rx, y);
        yy = pills(s, g, rx, yy, rw, TIMES, time, i -> time = i);
        yy = group(g, "Qui vote", rx, yy);
        if (aud == 1) { String t = "Recliquez : autre niveau"; small(g, t, rx + rw - smallWidth(t), yy - 9, FAINT); }
        int dept = num(d, "dept");
        String[] who = dept >= 0 ? new String[]{"Tout l'équipage", "Niveau " + level + " et plus", "Mon service"} : new String[]{"Tout l'équipage", "Niveau " + level + " et plus"};
        yy = pills(s, g, rx, yy, rw, who, aud, i -> { if (i == 1 && aud == 1) level = level % 7 + 1; aud = i; });
        yy = group(g, "Participation minimale", rx, yy);
        yy = pills(s, g, rx, yy, rw, new String[]{"Aucune", "25 %", "50 %", "75 %"}, quorum, i -> quorum = i);
        int tw = (lw - 6) / 2, ty = y + h - 17;            // les deux interrupteurs sur la ligne du bouton d'envoi
        s.toggle(g, x, ty, tw, "Secret", secret, () -> secret = !secret);
        s.toggle(g, x + tw + 6, ty, lw - tw - 6, "En direct", live, () -> live = !live);
        for (String line : lines((secret ? "Personne ne voit qui a voté quoi" : "Le choix de chacun est affiché") + (live ? ", et les résultats se suivent en direct." : ", et les résultats sortent à la clôture."), rw, 0)) { small(g, line, rx, yy, FAINT); yy += 9; }
        s.btn(g, rx, y + h - 17, rw, "Ouvrir le vote", s.val("vq").trim().length() >= 4 ? GREEN : FAINT, () -> {
            JsonObject a = GlassScreen.act("vote.new");
            JsonArray o = new JsonArray();
            int full = 0;
            if (kind == 2) for (int i = 0; i < 6; i++) { String c = s.val("vo" + i).trim(); if (!c.isEmpty()) { o.add(c); full++; } }
            if (s.val("vq").trim().length() < 4) { ClientChip.toast("Écrivez d'abord la question.", false); return; }
            if (kind == 2 && full < 2) { ClientChip.toast("Donnez au moins deux choix.", false); return; }
            a.addProperty("q", s.val("vq")); a.addProperty("d", s.val("vd")); a.addProperty("k", KEYS[kind]); a.add("o", o); a.addProperty("multi", kind == 2 && multi);
            a.addProperty("min", MINUTES[time]); a.addProperty("aud", aud == 1 ? "lvl" : aud == 2 ? "dept" : "all"); a.addProperty("av", level); a.addProperty("quorum", QUORUMS[quorum]);
            a.addProperty("secret", secret); a.addProperty("live", live);
            ClientChip.send(a);
            form = false; past = false; open = ""; s.clearInputs();
        });
    }
}
