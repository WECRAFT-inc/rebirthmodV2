package fr.wecraft.rebirth.client.chip;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

/**
 * Écran de la puce : accueil (widgets et applis) et applis. Les données de Messages, Fil, Banque et Store viennent du
 * serveur tant que l'appli est ouverte ({@code app.open}) ; le reste est déjà dans l'état permanent de la puce.
 */
public class ChipScreen extends GlassScreen {
    public enum App {
        HOME("Accueil", Icon.CHIP, 0), CALLS("Appels", Icon.PHONE, 0x3FBF77), MSG("Messages", Icon.MSG, 0x3E8EF0), CONTACTS("Contacts", Icon.USER, 0x8A97A6), GPS("GPS", Icon.PIN, 0xE0564E),
        CHANNELS("Canaux", Icon.CHAT, 0x2FA7A0), ALERTS("Alertes", Icon.ALERT, 0xD9822B), FEED("Fil", Icon.FEED, 0x7A5CD0), VOTES("Votes", Icon.VOTE, 0xB08A2E), PHOTO("Photo", Icon.PHOTO, 0x5A6672), GALLERY("Galerie", Icon.GALLERY, 0xC9568E), BESTIARY("Carnet", Icon.PAW, 0x4E9A4A),
        BANK("Banque", Icon.BANK, 0x2E9E6B), STORE("Store", Icon.STORE, 0x3569C9), CALC("Calculette", Icon.CALC, 0x6E7B3A), CAMS("Caméras", Icon.CAM, 0x8A3A3A), SETTINGS("Réglages", Icon.GEAR, 0x4B5661);
        final String label; final Icon icon; final int color;
        App(String l, Icon i, int c) { label = l; icon = i; color = c; }
        /** En tête d'écran, le nom entier. */
        String titre() { return this == BESTIARY ? "Carnet d'exploration" : label; }
    }

    private static App app = App.HOME;
    private static String with = "";
    private static float viewYaw = 30, viewPitch = 55, viewZoom = 1;
    private String transferFor;
    private boolean dragging;
    private int vx, vy, vw, vh;   // zone de la vue 3D (GPS)
    private boolean demo;

    public ChipScreen() { this(app == App.PHOTO ? App.HOME : app); }
    public ChipScreen(App a) { super("Puce"); app = a; }

    /** Pour l'auto-test : données fournies, rien n'est demandé au serveur. */
    public static ChipScreen forTest(App a, JsonObject state, String key, JsonObject data, String conv) {
        ClientChip.data = state;
        if (key != null) ClientChip.apps.put(key, data);
        with = conv == null ? "" : conv;
        ChipScreen s = new ChipScreen(a);
        s.demo = true;
        return s;
    }

    /** Auto-test : composition d'une publication avec la dernière photo prise ; demande au staff. */
    public void testProfile(String n, boolean find) { who = n; feedTab = find ? 3 : 0; }
    public void testCompose() { compose = true; draft = ChipPhotos.gallery().isEmpty() ? null : ChipPhotos.gallery().get(0); draftSong = "minecraft:otherside"; }
    public void testStoreTab(int k) { storeTab = k; }
    public static void testVotes(String id, boolean closed, boolean create) { VotesPage.test(id, closed, create, id.equals("libre")); }
    public void testTicket() { ticket = true; }

    /** Auto-test : 0 ouvre le viseur, 1 prend la photo, 2 le ferme, 3 compte la galerie, 4 et 5 montrent et cachent la surimpression. */
    public static int testPhoto(int k) {
        switch (k) { case 0 -> ChipPhotos.start(); case 1 -> ChipPhotos.snapNow(); case 2 -> ChipPhotos.stop(false); case 4 -> ClientChip.overlay = true; case 5 -> ClientChip.overlay = false; default -> {} }
        return ChipPhotos.gallery().size();
    }

    @Override
    protected void init() {
        size(520, 300);
        subscribe();
    }

    /** Dit au serveur quelle appli est ouverte (il n'envoie que celle-là). */
    private void subscribe() {
        if (demo) return;
        String k = switch (app) { case BANK -> "bank"; case STORE -> "store"; case MSG -> "msg"; case FEED -> "feed"; case BESTIARY -> "bestiaire"; case VOTES -> "votes"; default -> ""; };
        JsonObject a = act("app.open");
        a.addProperty("app", k); a.addProperty("with", app == App.MSG ? with : app == App.FEED ? seen : "");
        ClientChip.send(a);
    }

    private void go(App t) {
        if (t == App.PHOTO) { onClose(); ChipPhotos.start(); return; }
        String tf = transferFor;
        app = t; pixels = 0; confirm = ""; transferFor = t == App.CONTACTS ? tf : null;
        photo = null; picking = false; ticket = false;
        if (t != App.FEED) ChipMusic.stop();
        VotesPage.leave();
        clearInputs();
        subscribe();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        beginFrame(g, mouseX, mouseY, pt);
        status(g);
        int cx = px + 14, cw = pw - 28, cy = py + 24, ch = ph - 36;
        if (!ChipData.bool(ClientChip.data, "chip")) empty(g, cx, cy, cw, ch, Icon.CHIP, "Aucune puce valide sur vous : interface indisponible.");
        else if (app == App.HOME) home(g, cx, cy, cw, ch);
        else {
            icon(g, Icon.BACK, cx - 2f, cy + 1f, 12, MUTED);
            icon(g, app.icon, cx + 13f, cy, 13, CY);
            bold(g, app.titre(), cx + 30, cy + 1.5f, 1.15f, TXT);
            hits.add(new Hit(cx - 4, cy - 2, 40 + Math.round(boldWidth(app.titre(), 1.15f)), 17, () -> go(App.HOME)));
            int top = cy;
            cy += 20; ch -= 20;
            switch (app) {
                case CALLS -> calls(g, cx, cy, cw, ch);
                case CONTACTS -> contacts(g, cx, cy, cw, ch);
                case GPS -> gps(g, cx, cy, cw, ch, pt);
                case CHANNELS -> channels(g, cx, cy, cw, ch, top);
                case ALERTS -> alerts(g, cx, cy, cw, ch);
                case CAMS -> cams(g, cx, cy, cw, ch);
                case MSG -> messages(g, cx, cy, cw, ch, top);
                case FEED -> feed(g, cx, cy, cw, ch, top);
                case VOTES -> VotesPage.draw(this, g, cx, cy, cw, ch, top);
                case GALLERY -> gallery(g, cx, cy, cw, ch, top);
                case BESTIARY -> bestiary(g, cx, cy, cw, ch, top, pt);
                case BANK -> bank(g, cx, cy, cw, ch);
                case STORE -> store(g, cx, cy, cw, ch, top);
                case CALC -> calc(g, cx, cy, cw, ch);
                case SETTINGS -> settings(g, cx, cy, cw, ch);
                default -> {}
            }
        }
        // barre d'accueil
        boolean hh = mx >= px + pw / 2 - 40 && mx < px + pw / 2 + 40 && my >= py + ph - 11;
        Gfx.roundRect(g, px + pw / 2f - 26, py + ph - 6.5f, 52, 2.4f, 1.2f, hh ? 0xFFFFFFFF : 0x90FFFFFF, hh ? 0xFFFFFFFF : 0x90FFFFFF);
        hits.add(new Hit(px + pw / 2 - 40, py + ph - 11, 80, 11, () -> go(App.HOME)));
        endFrame(g, mouseX, mouseY, pt);
    }

    @Override public void tick() { super.tick(); ChipCams.tick(app == App.CAMS); }
    @Override public void removed() {
        super.removed(); ChipCams.tick(false); ChipMusic.stop();
        if (!demo) { JsonObject a = act("app.open"); a.addProperty("app", ""); a.addProperty("with", ""); if (minecraft.getConnection() != null) ClientChip.send(a); }
    }

    /* ============================================================ outils */

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private static long lng(JsonObject o, String k) { return o != null && o.has(k) ? o.get(k).getAsLong() : 0; }
    private static String money(long v) { return String.format(java.util.Locale.FRANCE, "%,d", v).replace('\u202f', ' ').replace('\u00a0', ' '); }
    private static String sym() { return ChipData.str(ClientChip.data, "sym", "cr"); }

    /** « à l'instant », « 12 min », « 3 h », « 23/12 ». */
    static String ago(long t) {
        long m = Math.max(0, (System.currentTimeMillis() - t) / 60000);
        if (m < 1) return "à l'instant";
        if (m < 60) return m + " min";
        if (m < 1440) return m / 60 + " h";
        var d = java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault());
        return String.format("%02d/%02d", d.getDayOfMonth(), d.getMonthValue());
    }

    /** Écusson de service devant un nom ou un métier (0 si inconnu) ; renvoie la largeur prise. */
    private int badge(GuiGraphics g, String from, int x, int y) {
        int d = -1;
        for (String part : from.split("[·,(—-]")) { int k = java.util.Arrays.asList(fr.wecraft.rebirth.identity.ChatTags.DEPTS).indexOf(part.trim()); if (k < 0) k = fr.wecraft.rebirth.identity.ChatTags.dept(part.trim()); if (k >= 0 && k < fr.wecraft.rebirth.identity.ChatTags.DEPTS.length - 1) { d = k; break; } }
        return badge(g, d, x, y);
    }
    private int badge(GuiGraphics g, int dept, int x, int y) {
        if (dept < 0) return 0;
        g.drawString(Minecraft.getInstance().font, fr.wecraft.rebirth.identity.ChatTags.badge(dept), x, y, 0xFFFFFFFF, false);
        return 13;
    }

    /* ============================================================ barre d'état et accueil */

    private void status(GuiGraphics g) {
        ClientChip.Clock c = ClientChip.clock();
        int y = py + 8, x = px + 14, r = px + pw - 14;
        text(g, c.time(), x, y, TXT);
        dot(g, x + 34, y + 3, c.color());
        small(g, c.phase(), x + 41, y + 1, MUTED);
        String n = str(ClientChip.me(), "n");
        small(g, n, r - smallWidth(n), y + 1, TXT);
        int ix = r - smallWidth(n) - 14;
        if (ChipPrefs.dnd) { icon(g, Icon.BELL, ix, y - 1f, 10, AMB); Gfx.line(g, ix + 1, y + 8, ix + 9, y, hair() * 1.5f, AMB, AMB); ix -= 14; }
        if (ClientChip.gpsActive()) { icon(g, Icon.PIN, ix, y - 1f, 10, CY); ix -= 14; }
        if (ChipMusic.on()) icon(g, Icon.MUSIC, ix, y - 1f, 10, CY);
    }

    private static int badgeOf(App t) {
        return switch (t) {
            case CALLS -> { int n = 0; for (JsonElement e : ClientChip.arr("calls")) if ("in".equals(ChipData.str(e.getAsJsonObject(), "state", ""))) n++; yield n + ClientChip.arr("board").size(); }
            case ALERTS -> { int n = 0; for (JsonElement e : ClientChip.arr("mob")) if (!ChipData.bool(e.getAsJsonObject(), "acked")) n++; yield n; }
            case MSG -> (int) lng(ClientChip.data, "unread");
            case VOTES -> (int) lng(ClientChip.data, "votes");
            case BANK -> (int) lng(ClientChip.data, "bills");
            case STORE -> (int) lng(ClientChip.data, "parc");
            default -> 0;
        };
    }

    private void home(GuiGraphics g, int x, int y, int w, int h) {
        int lw = Math.min(220, w * 46 / 100), gx = x + lw + 14, gw = w - lw - 14;
        widgets(g, x, y, lw, h);
        List<App> l = new ArrayList<>();
        for (App a : App.values()) if (a != App.HOME && (a != App.CAMS || !ChipCams.CAMS.isEmpty())) l.add(a);
        int cols = 4, rows = (l.size() + cols - 1) / cols, cell = gw / cols, rh = Math.min(62, h / rows);
        float sz = Math.min(34, rh - 18);
        for (int i = 0; i < l.size(); i++) {
            App a = l.get(i);
            int cx = gx + i % cols * cell, cy = y + i / cols * rh;
            float ix = cx + (cell - sz) / 2f;
            boolean hot = over(cx + 2, cy, cell - 4, rh - 2);
            float grow = hot ? 1.5f : 0, s = sz + 2 * grow;
            tile(g, a, ix - grow, cy + 2 - grow, s, hot);
            small(g, a.label, cx + (cell - smallWidth(a.label)) / 2, Math.round(cy + sz + 7), hot ? 0xFFFFFFFF : TXT);
            int n = badgeOf(a);
            if (n > 0) {
                String b = n > 99 ? "99" : String.valueOf(n);
                float bw = Math.max(10, smallWidth(b) + 6), bx = ix + sz - bw / 2 - 1;
                Gfx.roundRect(g, bx, cy - 1, bw, 10, 5, 0xFFFF5B5B, 0xFFE03A3A);
                small(g, b, Math.round(bx + (bw - smallWidth(b)) / 2), cy + 1, 0xFFFFFFFF);
            }
            hits.add(new Hit(cx + 2, cy, cell - 4, rh - 2, () -> go(a)));
        }
    }

    /** Icône d'appli : carré arrondi teinté, reflet, pictogramme au trait. */
    private static void tile(GuiGraphics g, App a, float x, float y, float s, boolean hot) {
        int c = 0xFF000000 | a.color;
        if (hot) Gfx.glow(g, x, y, s, s, s * 0.24f, al(c, 0x80), 5);
        Gfx.roundRect(g, x, y, s, s, s * 0.24f, Gfx.mix(c, 0xFFFFFFFF, hot ? 0.24f : 0.12f), Gfx.mix(c, 0xFF05080A, 0.38f));
        Gfx.roundStroke(g, x, y, s, s, s * 0.24f, hair(), 0x50FFFFFF);
        icon(g, a.icon, x + s * 0.21f, y + s * 0.21f, s * 0.58f, 0xFFFFFFFF);
    }

    private void widgets(GuiGraphics g, int x, int y, int w, int h) {
        boolean[] on = new boolean[ChipPrefs.WIDGETS.length];
        for (int i = 0; i < on.length; i++) on[i] = !ChipPrefs.hidden.contains(ChipPrefs.WIDGETS[i]);
        int y0 = y, half = (w - 6) / 2;
        if (on[0]) {
            ClientChip.Clock c = ClientChip.clock();
            box(g, x, y, w, 66, null);
            bold(g, c.time(), x + 11, y + 10, 2.7f, TXT);
            int rx = x + Math.round(boldWidth(c.time(), 2.7f)) + 22;
            dot(g, rx, y + 15, c.color());
            small(g, trimSmall(c.phase(), x + w - rx - 14), rx + 7, y + 13, c.color());
            small(g, trimSmall(str(ClientChip.me(), "job"), x + w - rx - 8), rx - 1, y + 24, MUTED);
            small(g, trimSmall(c.shift() + (c.cycle().isEmpty() ? "" : " · " + c.cycle()), w - 22), x + 11, y + 42, MUTED);
            bar(g, x + 11, y + 54, w - 22, 3, c.onDuty() ? 1 - c.frac() : 0, c.frac() > 0.9f ? AMB : CY);
            y += 72;
        }
        List<Integer> two = new ArrayList<>();
        for (int i = 1; i < on.length; i++) if (on[i]) two.add(i);
        int rows = (two.size() + 1) / 2;
        if (rows == 0) return;
        int rh = Math.min(60, (y0 + h - y - (rows - 1) * 6) / rows);
        for (int k = 0; k < two.size(); k++) {
            boolean wide = k == two.size() - 1 && k % 2 == 0;
            widget(g, two.get(k), x + (k % 2) * (half + 6), y + k / 2 * (rh + 6), wide ? w : half, rh);
        }
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, App open) {
        boolean hot = open != null && over(x, y, w, h);
        Gfx.roundRect(g, x, y, w, h, 7, hot ? 0x48BFE4EC : 0x28BFE4EC, hot ? 0x30BFE4EC : 0x16BFE4EC);
        Gfx.roundStroke(g, x, y, w, h, 7, hair(), hot ? al(CY, 0xC0) : 0x38BFE4EC);
        if (open != null) hits.add(new Hit(x, y, w, h, () -> go(open)));
    }

    private void widget(GuiGraphics g, int k, int x, int y, int w, int h) {
        App a = switch (k) { case 1 -> App.BANK; case 2 -> App.MSG; case 3 -> App.GPS; case 4 -> App.ALERTS; default -> App.FEED; };
        box(g, x, y, w, h, a);
        boolean two = h >= 44;   // seconde ligne seulement si la case est assez haute
        int c = Gfx.mix(0xFF000000 | a.color, 0xFFFFFFFF, 0.35f), ix = x + 8, iw = w - 16, ty = h >= 44 ? y + 19 : y + 17;
        icon(g, a.icon, ix - 1f, y + 5f, 10, c);
        caps(g, a.label, ix + 12, y + 7, c);
        switch (k) {
            case 1 -> {
                String v = money(lng(ClientChip.data, "bal"));
                float vs = two ? 1.5f : 1.15f;
                bold(g, v, ix, ty + 1, vs, TXT);
                small(g, sym(), Math.round(ix + boldWidth(v, vs)) + 4, ty + (two ? 6 : 3), MUTED);
                int n = badgeOf(App.BANK);
                if (h >= 48) small(g, trimSmall(n > 0 ? n + " paiement" + (n > 1 ? "s" : "") + " demandé" + (n > 1 ? "s" : "") : "Rien à régler", iw), ix, ty + 20, n > 0 ? AMB : FAINT);
            }
            case 2, 5 -> {
                JsonObject m = ChipData.obj(ClientChip.data, k == 2 ? "lastMsg" : "lastPost");
                if (m == null) { small(g, trimSmall(k == 2 ? "Aucun message" : "Aucune publication", iw), ix, ty + 2, FAINT); break; }
                text(g, trim(str(m, "n"), iw), ix, ty, TXT);
                if (two) small(g, trimSmall((ChipData.bool(m, "me") ? "Vous : " : "") + str(m, "x"), iw), ix, ty + 12, MUTED);
                if (h >= 52) small(g, ago(lng(m, "t")), ix, ty + 23, FAINT);
            }
            case 3 -> {
                boolean on = ClientChip.gpsActive();
                text(g, trim(on ? ClientChip.gpsTarget : "Aucun trajet", iw), ix, ty, on ? TXT : MUTED);
                if (two) small(g, trimSmall(on ? ClientChip.gpsStatus : "Choisir une pièce", iw), ix, ty + 12, FAINT);
            }
            case 4 -> {
                int n = badgeOf(App.ALERTS), all = ClientChip.arr("mob").size();
                text(g, trim(n > 0 ? "Mobilisation" : all > 0 ? "Réponse envoyée" : "Rien à signaler", iw), ix, ty, n > 0 ? RED : all > 0 ? AMB : TXT);
                if (two) small(g, trimSmall(all > 0 ? str(ClientChip.arr("mob").get(0).getAsJsonObject(), "text") : "Pas de mobilisation", iw), ix, ty + 12, FAINT);
            }
            default -> {}
        }
    }

    /* ------------------------------------------------------------ caméras détournées */
    private void cams(GuiGraphics g, int x, int y, int w, int h) {
        if (ChipCams.CAMS.isEmpty()) { text(g, "Aucun flux. Boîtier d'intrusion sur une caméra.", x, y + 16, MUTED); return; }
        int lw = 110, k = 0;
        float l0 = beginList(g, "cams", x, y, lw, h);
        for (ChipCams.Cam c : ChipCams.CAMS) {
            int ly = Math.round(l0) + k++ * 16;
            boolean sel = c.id().equals(ChipCams.selected), hov = over(x, ly, lw, 14);
            if (sel || hov) row(g, x, ly, lw, 14, sel ? CY : 0, hov);
            dot(g, x + 6, ly + 6, c.ok() ? GREEN : RED);
            text(g, trim(c.name(), lw - 18), x + 12, ly + 3, sel ? TXT : MUTED);
            hit(x, ly, lw, 14, () -> ChipCams.selected = c.id());
        }
        endList(g, k * 16);
        int vx0 = x + lw + 12, vw0 = w - lw - 12, vh0 = Math.min(h - 40, vw0 * 54 / 96);
        if (!ChipCams.selected.isEmpty()) {
            ChipCams.draw(g, ChipCams.selected, vx0, y, vw0, vh0);
            boolean pin = ChipCams.selected.equals(ChipCams.pinned);
            btn(g, vx0, y + 6 + vh0, 150, pin ? "Retirer de la surimpression" : "Épingler à la surimpression", pin ? AMB : CY,
                    () -> ChipCams.pinned = ChipCams.selected.equals(ChipCams.pinned) ? "" : ChipCams.selected);
        }
    }

    /* ------------------------------------------------------------ appels */
    private void calls(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray calls = ClientChip.arr("calls");
        for (JsonElement e : calls) {
            JsonObject c = e.getAsJsonObject();
            int id = c.get("id").getAsInt();
            String st = ChipData.str(c, "state", "");
            int col = st.equals("in") ? AMB : st.equals("active") ? GREEN : CY;
            JsonArray log = ChipData.arr(c, "log");
            int ch = 30 + Math.min(4, log.size()) * 10 + (st.equals("active") ? 20 : 0);
            row(g, x, y, w, ch, col, false);
            caps(g, switch (st) { case "in" -> "Appel entrant"; case "out" -> "Appel sortant"; case "queue" -> "Attente du standard"; default -> "En communication · " + ChipHud.since(ChipData.str(c, "t", "0")); }, x + 8, y + 5, col);
            text(g, trim(ChipData.str(c, "peer", ""), w - 220), x + 8, y + 16, TXT);
            int bx = x + w - 6;
            bx -= 70; btn(g, bx, y + 6, 66, "Raccrocher", RED, () -> { JsonObject a = act("hangup"); a.addProperty("id", id); ClientChip.send(a); });
            if (st.equals("in")) { bx -= 70; btn(g, bx, y + 6, 66, "Répondre", GREEN, () -> { JsonObject a = act("answer"); a.addProperty("id", id); ClientChip.send(a); }); }
            if (st.equals("active") && ChipData.bool(ClientChip.me(), "duty")) { bx -= 70; btn(g, bx, y + 6, 66, "Transférer", AMB, () -> { transferFor = String.valueOf(id); go(App.CONTACTS); }); }
            int ly = y + 28;
            for (int i = Math.max(0, log.size() - 4); i < log.size(); i++) { small(g, trim(ClientChip.name(log.get(i)), Math.round((w - 16) / 0.8f)), x + 8, ly, MUTED); ly += 10; }
            if (st.equals("active")) {
                Runnable say = () -> { if (val("say").isBlank()) return; JsonObject a = act("say"); a.addProperty("id", id); a.addProperty("text", val("say")); ClientChip.send(a); set("say", ""); };
                input(g, "say", x + 8, ly, w - 92, "Message (si pas de voix)…", 200, say);
                btn(g, x + w - 76, ly, 70, "Envoyer", CY, say);
            }
            y += ch + 4;
        }
        JsonObject sv = ChipData.obj(ClientChip.data, "services");
        if (calls.isEmpty() && sv != null) {
            small(g, "Appeler un service (le standard vous transfère) ou un contact.", x, y, MUTED);
            y += 12;
            int bw = (w - 8) / 3, i = 0;
            for (String k : sv.keySet()) {
                btn(g, x + (i % 3) * (bw + 4), y + (i / 3) * 18, bw, sv.get(k).getAsString(), CY, () -> { JsonObject a = act("call"); a.addProperty("service", k); ClientChip.send(a); });
                i++;
            }
            y += ((i + 2) / 3) * 18 + 8;
        }
        JsonObject me = ClientChip.me();
        if (ChipData.bool(me, "op")) {
            boolean duty = ChipData.bool(me, "duty");
            header(g, x, y, Icon.PHONE, "Standard", AMB);
            btn(g, x + w - 120, y - 2, 120, duty ? "Quitter le standard" : "Tenir le standard", duty ? AMB : CY, () -> { JsonObject a = act("duty"); a.addProperty("on", !duty); ClientChip.send(a); });
            y += 18;
            JsonArray board = ClientChip.arr("board");
            if (duty && board.isEmpty()) small(g, "Aucun appel en attente.", x, y, FAINT);
            for (JsonElement e : board) {
                JsonObject c = e.getAsJsonObject();
                int id = c.get("id").getAsInt();
                row(g, x, y, w, 18, AMB, false);
                text(g, trim(ChipData.str(c, "service", "") + " · " + ChipData.str(c, "from", ""), w - 90), x + 8, y + 5, TXT);
                btn(g, x + w - 70, y + 2, 66, "Prendre", AMB, () -> { JsonObject a = act("answer"); a.addProperty("id", id); ClientChip.send(a); });
                y += 20;
            }
        }
    }

    /* ------------------------------------------------------------ contacts */
    private void contacts(GuiGraphics g, int x, int y, int w, int h) {
        if (transferFor != null) {
            header(g, x, y, Icon.USER, "Transférer l'appel à…", AMB);
            btn(g, x + w - 70, y - 2, 70, "Annuler", MUTED, () -> transferFor = null);
            y += 18; h -= 18;
        }
        JsonArray cs = ClientChip.arr("contacts");
        if (cs.isEmpty()) { empty(g, x, y, w, h, Icon.USER, "Les personnes qui se présentent à vous apparaissent ici."); return; }
        float y0 = beginList(g, "contacts", x, y, w, h);
        for (int i = 0; i < cs.size(); i++) {
            y = Math.round(y0) + i * 20;
            JsonObject c = cs.get(i).getAsJsonObject();
            String id = ChipData.str(c, "id", ""), n = ChipData.str(c, "n", "");
            boolean on = ChipData.bool(c, "on");
            row(g, x, y, w, 18, 0, false);
            avatar(g, n, x + 3, y + 1, 16, on);
            text(g, trim(n, w - 280), x + 24, y + 5, on ? TXT : MUTED);
            small(g, on ? "en ligne" : "hors réseau", x + w - 252, y + 6, on ? GREEN : FAINT);
            if (on && transferFor != null) {
                final String call = transferFor;
                btn(g, x + w - 82, y + 2, 78, "Transférer", AMB, () -> { JsonObject a = act("transfer"); a.addProperty("id", Integer.parseInt(call)); a.addProperty("to", id); ClientChip.send(a); transferFor = null; go(App.CALLS); });
            } else if (on) {
                btn(g, x + w - 132, y + 2, 62, "Appeler", GREEN, () -> { JsonObject a = act("call"); a.addProperty("to", id); ClientChip.send(a); go(App.CALLS); });
                btn(g, x + w - 66, y + 2, 62, "GPS", CY, () -> { JsonObject a = act("gps"); a.addProperty("person", id); a.addProperty("label", n); ClientChip.send(a); ClientChip.overlay = true; go(App.GPS); });
            }
            if (transferFor == null) btn(g, x + w - 198, y + 2, 62, "Message", CY, () -> { with = id; go(App.MSG); });
        }
        endList(g, cs.size() * 20);
    }

    /* ------------------------------------------------------------ GPS */
    private void gps(GuiGraphics g, int x, int y, int w, int h, float pt) {
        int lw = Math.min(170, w / 3);
        btn(g, x, y, lw, "Point relais le plus proche", ClientChip.gpsTarget.startsWith("Meridian ") || ClientChip.gpsTarget.equals("Point relais") ? AMB : CY, () -> { JsonObject a = act("gps"); a.addProperty("relay", true); ClientChip.send(a); ClientChip.overlay = true; });
        input(g, "gps", x, y + 18, lw, "Chercher une pièce…", 60, null);
        int ly = y + 38;
        List<JsonObject> rooms = new ArrayList<>();
        String q = val("gps").toLowerCase();
        for (JsonElement e : Ship3D.rooms) {
            JsonObject r = e.getAsJsonObject();
            if (q.isEmpty() || (ChipData.str(r, "n", "") + " " + ChipData.str(r, "d", "")).toLowerCase().contains(q)) rooms.add(r);
        }
        if (rooms.isEmpty()) small(g, "Aucune pièce nommée.", x, ly, FAINT);
        int lh = y + h - ly;
        float l0 = beginList(g, "rooms", x, ly, lw, lh);
        for (int i = 0; i < rooms.size(); i++) {
            ly = Math.round(l0) + i * 20;
            if (!inClip(ly) && !inClip(ly + 18)) continue;
            JsonObject r = rooms.get(i);
            String id = ChipData.str(r, "id", ""), n = ChipData.str(r, "n", "");
            boolean hover = over(x, ly, lw, 18), cur = n.equals(ClientChip.gpsTarget);
            row(g, x, ly, lw, 18, cur ? AMB : 0, hover);
            text(g, trim(n, lw - 8), x + 5, ly + 1, cur ? AMB : TXT);
            small(g, trim(ChipData.str(r, "d", ""), Math.round((lw - 8) / 0.8f)), x + 5, ly + 11, FAINT);
            hit(x, ly, lw, 18, () -> { JsonObject a = act("gps"); a.addProperty("room", id); ClientChip.send(a); ClientChip.overlay = true; });
        }
        endList(g, rooms.size() * 20);
        // vue 3D
        vx = x + lw + 12; vy = y; vw = w - lw - 12; vh = h - 22;
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.player.tickCount + pt) / 20f;
        Ship3D.render(g, vx, vy, vw, vh, viewYaw, viewPitch, viewZoom, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), ClientChip.path, time);
        if (!Ship3D.hasModel()) small(g, "Modèle du vaisseau indisponible (console hors ligne) : seul l'itinéraire est tracé.", vx + 6, vy + 6, FAINT);
        small(g, "Glisser : tourner · molette : zoom", vx + 4, vy + vh - 9, FAINT);
        int by = y + h - 16;
        if (ClientChip.gpsActive()) {
            caps(g, "Vers", vx, by + 4, MUTED);
            String tg = trim(ClientChip.gpsTarget, vw - 170);
            text(g, tg, vx + 26, by + 3, AMB);
            if (!ClientChip.gpsStatus.isEmpty()) small(g, trim(ClientChip.gpsStatus, Math.round((vw - 180 - font.width(tg)) / 0.8f)), vx + 32 + font.width(tg), by + 4, MUTED);
            btn(g, vx + vw - 66, by, 66, "Arrêter", RED, () -> { ClientChip.send("gps.stop"); ClientChip.path = new float[0]; ClientChip.gpsTarget = ""; ClientChip.gpsStatus = ""; });
        } else small(g, "Choisissez une destination : une bande lumineuse au sol, visible de vous seul, montre le chemin.", vx, by + 4, MUTED);
        btn(g, vx + vw - 136, by, 66, "Recentrer", CY, () -> { viewYaw = mc.player.getYRot(); viewPitch = 55; viewZoom = 1; });
    }

    /* ------------------------------------------------------------ canaux */
    private boolean ticket;
    private String ticketType = "question";
    private boolean ticketAnon;

    private void channels(GuiGraphics g, int x, int y, int w, int h, int top) {
        btn(g, x + w - 104, top, 104, ticket ? "Retour aux canaux" : "Contacter le staff", ticket ? MUTED : AMB, () -> ticket = !ticket);
        if (ticket) { ticket(g, x, y, w, h); return; }
        boolean crew = ChipData.bool(ClientChip.me(), "crew");
        int cw = crew ? (w - 8) / 2 : w;
        channel(g, x, y, cw, h, "Canal général", "La passerelle publie, tout le monde lit", ClientChip.arr("general"));
        if (crew) channel(g, x + cw + 8, y, cw, h, "Canal de l'équipage", "Réservé à l'équipage", ClientChip.arr("crew"));
    }

    /** Demande au staff (tickets internes), sans quitter la puce. */
    private void ticket(GuiGraphics g, int x, int y, int w, int h) {
        header(g, x, y, Icon.TICKET, "Ticket pour le staff", AMB);
        small(g, "Hors jeu : le staff reçoit votre demande en direct et sait où vous êtes.", x, y + 15, FAINT);
        String[][] types = {{"question", "Question"}, {"role", "Rôle"}, {"bug", "Bug"}, {"urgence", "Urgence"}};
        int bw = (w - 12) / 4;
        for (int i = 0; i < 4; i++) { String k = types[i][0]; btn(g, x + i * (bw + 4), y + 30, bw, types[i][1], k.equals(ticketType) ? CY : FAINT, () -> ticketType = k); }
        Runnable send = () -> {
            if (val("ticket").trim().length() < 3) { ClientChip.toast("Décrivez votre demande.", false); return; }
            JsonObject a = fr.wecraft.rebirth.client.identity.ClientIdentity.act("help");
            a.addProperty("type", ticketType); a.addProperty("msg", val("ticket")); a.addProperty("anon", ticketAnon);
            fr.wecraft.rebirth.client.identity.ClientIdentity.send(a);
            set("ticket", ""); ClientChip.toast("Demande envoyée au staff.", true);
        };
        input(g, "ticket", x, y + 50, w - 74, "Votre demande…", 400, send);
        btn(g, x + w - 70, y + 50, 70, "Envoyer", CY, send);
        toggle(g, x, y + 70, Math.min(220, w), "Demande anonyme", ticketAnon, () -> ticketAnon = !ticketAnon);
        caps(g, "Mes demandes", x, y + 96, MUTED);
        JsonArray l = ClientChip.arr("tk");
        if (l.isEmpty()) small(g, "Aucune demande.", x, y + 108, FAINT);
        int ly = Math.round(beginList(g, "tickets", x, y + 108, w, h - 108));
        for (JsonElement e : l) {
            JsonObject t = e.getAsJsonObject();
            String st = str(t, "st");
            int c = st.equals("claimed") ? GREEN : st.equals("closed") ? FAINT : AMB;
            row(g, x, ly, w, 18, c, false);
            text(g, trim("#" + lng(t, "id") + " · " + str(t, "ty") + " · " + str(t, "x"), w - 110), x + 8, ly + 5, st.equals("closed") ? MUTED : TXT);
            String s = st.equals("claimed") ? "prise en charge" : st.equals("closed") ? "close" : "en attente";
            small(g, s, x + w - 8 - smallWidth(s), ly + 7, c);
            ly += 21;
        }
        endList(g, l.size() * 21);
    }

    private void channel(GuiGraphics g, int x, int y, int w, int h, String title, String sub, JsonArray msgs) {
        header(g, x, y, Icon.CHAT, title, CY);
        small(g, sub, x, y + 15, FAINT);
        if (msgs.isEmpty()) { small(g, "Aucun message.", x, y + 26, MUTED); return; }
        float y0 = beginList(g, "ch" + title, x, y + 26, w - 4, h - 26);
        int ly = Math.round(y0);
        for (int i = msgs.size() - 1; i >= 0; i--) {
            JsonObject m = msgs.get(i).getAsJsonObject();
            var lines = wrap(ChipData.str(m, "text", ""), w - 12);
            int hh = 15 + lines.size() * 10;
            row(g, x, ly, w - 4, hh, 0, false);
            String from = ChipData.str(m, "from", "");
            int bx = x + 6 + badge(g, from, x + 6, ly + 3);
            small(g, from, bx, ly + 4, CY);
            int yy = ly + 14;
            for (FormattedCharSequence l : lines) { g.drawString(font, l, x + 6, yy, TXT, false); yy += 10; }
            ly += hh + 3;
        }
        endList(g, ly - Math.round(y0));
    }

    /* ------------------------------------------------------------ alertes */
    private void alerts(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray ms = ClientChip.arr("mob");
        if (ms.isEmpty()) empty(g, x, y, w, h - 30, Icon.BELL, "Aucune mobilisation en cours.");
        float a0 = beginList(g, "alerts", x, y, w, h - ("Colons".equals(ChipData.str(ClientChip.me(), "grp", "")) ? 32 : 0));
        y = Math.round(a0);
        for (JsonElement e : ms) {
            JsonObject m = e.getAsJsonObject();
            String id = ChipData.str(m, "id", ""), room = ChipData.str(m, "room", "");
            boolean acked = ChipData.bool(m, "acked");
            var lines = wrap(ChipData.str(m, "text", ""), w - 16);
            int hh = 36 + lines.size() * 10;
            row(g, x, y, w, hh, acked ? AMB : RED, false);
            if (!acked) Gfx.roundRect(g, x, y, w, hh, 4, 0x38FF3030, 0x20FF3030);
            caps(g, (acked ? "Réponse envoyée · " : "") + "Ordre de " + ChipData.str(m, "by", ""), x + 8, y + 5, acked ? AMB : RED);
            int yy = y + 15;
            for (FormattedCharSequence l : lines) { g.drawString(font, l, x + 8, yy, TXT, false); yy += 10; }
            int bx = x + 8;
            if (!acked) { btn(g, bx, yy + 2, 80, "J'arrive", RED, () -> { JsonObject a = act("ack"); a.addProperty("id", id); ClientChip.send(a); }); bx += 84; }
            if (!room.isEmpty()) btn(g, bx, yy + 2, 140, "GPS vers le rendez-vous", CY, () -> { JsonObject a = act("gps"); a.addProperty("room", room); ClientChip.send(a); ClientChip.overlay = true; go(App.GPS); });
            y += hh + 4;
        }
        endList(g, y - Math.round(a0));
        JsonObject me = ClientChip.me();
        if ("Colons".equals(ChipData.str(me, "grp", ""))) {
            boolean vol = ChipData.bool(me, "vol");
            int sy = py + ph - 26;
            small(g, "Les colons ne sont mobilisés que s'ils sont volontaires.", x, sy - 11, FAINT);
            btn(g, x, sy, 170, vol ? "Ne plus être volontaire" : "Me déclarer volontaire", vol ? AMB : CY, () -> { JsonObject a = act("vol"); a.addProperty("on", !vol); ClientChip.send(a); });
        }
    }

    /* ============================================================ messages */

    private boolean picking;
    /** Groupe auquel on ajoute quelqu'un (vide : on en crée un). */
    private String addTo = "";
    private final java.util.Set<String> picked = new java.util.LinkedHashSet<>();

    /** Choix des personnes d'un nouveau groupe, ou d'une personne à ajouter. */
    private void picker(GuiGraphics g, int x, int y, int w, int h) {
        boolean add = !addTo.isEmpty();
        Runnable make = () -> {
            JsonObject a = act("msg.group"); a.addProperty("n", val("gname"));
            JsonArray m = new JsonArray(); picked.forEach(m::add); a.add("m", m);
            if (val("gname").trim().length() < 2) { ClientChip.toast("Donnez un nom au groupe.", false); return; }
            if (picked.isEmpty()) { ClientChip.toast("Choisissez au moins une personne.", false); return; }
            ClientChip.send(a); picking = false; picked.clear(); with = "";
        };
        if (!add) {
            input(g, "gname", x, y, w - 90, "Nom du groupe", 32, make);
            btn(g, x + w - 84, y, 84, "Créer" + (picked.isEmpty() ? "" : " (" + (picked.size() + 1) + ")"), GREEN, make);
        } else text(g, "Qui ajouter au groupe ?", x, y + 3, TXT);
        JsonArray cs = ClientChip.arr("contacts");
        if (cs.isEmpty()) { empty(g, x, y + 18, w, h - 18, Icon.USER, "Personne ne s'est encore présenté à vous."); return; }
        int cols = 2, cw = (w - 8) / cols;
        float yy = beginList(g, "pick", x, y + 20, w, h - 20);
        for (int i = 0; i < cs.size(); i++) {
            JsonObject c = cs.get(i).getAsJsonObject();
            String id = str(c, "id");
            int cx = x + i % cols * (cw + 8), cy = Math.round(yy) + i / cols * 25;
            boolean on = picked.contains(id);
            row(g, cx, cy, cw, 22, on ? CY : 0, on || over(cx, cy, cw, 22));
            avatar(g, str(c, "n"), cx + 7, cy + 3, 16, ChipData.bool(c, "on"));
            text(g, trim(str(c, "n"), cw - 50), cx + 28, cy + 7, TXT);
            if (on) icon(g, Icon.CHECK, cx + cw - 18, cy + 6f, 11, CY);
            hit(cx, cy, cw, 22, () -> {
                if (add) { JsonObject a = act("msg.add"); a.addProperty("k", addTo); a.addProperty("to", id); ClientChip.send(a); picking = false; }
                else if (!picked.remove(id)) picked.add(id);
            });
        }
        endList(g, (cs.size() + 1) / cols * 25);
    }

    private void messages(GuiGraphics g, int x, int y, int w, int h, int bar) {
        JsonObject d = ClientChip.app("msg");
        JsonArray list = ChipData.arr(d, "list");
        btn(g, x + w - 100, bar, 100, picking ? "Annuler" : "Nouveau groupe", picking ? MUTED : CY, () -> { picking = !picking; addTo = ""; picked.clear(); });
        if (picking) { picker(g, x, y, w, h); return; }
        if (list.isEmpty()) { empty(g, x, y, w, h, Icon.MSG, "Vos conversations avec les personnes qui se sont présentées à vous apparaîtront ici."); return; }
        List<JsonObject> l = new ArrayList<>();
        for (JsonElement e : list) l.add(e.getAsJsonObject());
        l.sort((a, b) -> Long.compare(lng(b, "t"), lng(a, "t")));
        int lw = 158, ly;
        String name = "";
        for (JsonObject c : l) if (str(c, "id").equals(with)) name = str(c, "n");
        float l0 = beginList(g, "talks", x, y, lw, h);
        for (int i = 0; i < l.size(); i++) {
            JsonObject c = l.get(i);
            ly = Math.round(l0) + i * 32;
            if (ly + 32 < y || ly > y + h) continue;
            String id = str(c, "id"), n = str(c, "n");
            boolean sel = id.equals(with), hot = over(x, ly, lw, 29);
            if (sel || hot) row(g, x, ly, lw, 29, 0, sel || hot);
            if (ChipData.bool(c, "g")) { Gfx.roundRect(g, x + 4, ly + 5, 19, 19, 6, al(CY, 0x60), al(CY, 0x30)); icon(g, Icon.GROUP, x + 7f, ly + 8f, 13, 0xFFFFFFFF); }
            else avatar(g, n, x + 4, ly + 5, 19, ChipData.bool(c, "on"));
            int nw = (int) lng(c, "new");
            text(g, trim(n, lw - 62), x + 28, ly + 5, TXT);
            if (c.has("t")) { String t = ago(lng(c, "t")); small(g, t, x + lw - 5 - smallWidth(t), ly + 6, FAINT); }
            small(g, trimSmall(c.has("last") ? str(c, "last") : "Écrire un message", lw - 50), x + 28, ly + 17, nw > 0 ? TXT : MUTED);
            if (nw > 0) { Gfx.roundRect(g, x + lw - 16, ly + 16, 11, 10, 5, CY, CY); small(g, String.valueOf(Math.min(99, nw)), x + lw - 10 - smallWidth(String.valueOf(Math.min(99, nw))) / 2, ly + 18, 0xFF06181D); }
            hit(x, ly, lw, 29, () -> { with = id; pixels = 0; set("msg", ""); subscribe(); });
        }
        endList(g, l.size() * 32);
        int cx = x + lw + 14, cw = w - lw - 14;
        Gfx.line(g, x + lw + 9, y, x + lw + 9, y + h, hair(), 0x30BFE4EC, 0x30BFE4EC);
        if (with.isEmpty() || name.isEmpty()) { empty(g, cx, y, cw, h, Icon.MSG, "Choisissez une conversation."); return; }
        final String to = with;
        boolean grp = to.startsWith("#"), work = to.startsWith("#W");
        bold(g, trim(name, cw - (grp ? 150 : 80)), cx, y + 1, 1f, TXT);
        if (!grp) btn(g, cx + cw - 62, y - 2, 62, "Appeler", GREEN, () -> { JsonObject a = act("call"); a.addProperty("to", to); ClientChip.send(a); go(App.CALLS); });
        else if (work) { String t = "Groupe de travail"; small(g, t, cx + cw - smallWidth(t), y + 3, FAINT); }
        else {
            btn(g, cx + cw - 62, y - 2, 62, confirm.equals("leave") ? "Confirmer" : "Quitter", RED, () -> { if (!confirm.equals("leave")) { confirm = "leave"; return; } confirm = ""; JsonObject a = act("msg.leave"); a.addProperty("k", to); ClientChip.send(a); with = ""; });
            btn(g, cx + cw - 128, y - 2, 62, "Ajouter", CY, () -> { picking = true; addTo = to; picked.clear(); });
        }
        JsonArray conv = to.equals(str(d, "with")) ? ChipData.arr(d, "conv") : new JsonArray();
        int top = y + 16, bh = h - 36;
        if (grp && !work && to.equals(str(d, "with"))) {
            StringBuilder who = new StringBuilder();
            for (JsonElement e : ChipData.arr(d, "who")) who.append(who.length() == 0 ? "" : ", ").append(e.getAsString());
            small(g, trimSmall(who.toString(), cw), cx, top, FAINT);
            top += 10; bh -= 10;
        }
        String mine = str(ClientChip.me(), "id");
        float used = 4;
        List<Object[]> bub = new ArrayList<>();
        for (JsonElement e : conv) {
            JsonObject m = e.getAsJsonObject();
            var lines = str(m, "x").isEmpty() ? List.<FormattedCharSequence>of() : wrap(str(m, "x"), cw - 90);
            int tw = 0; for (var q : lines) tw = Math.max(tw, font.width(q));
            boolean ph0 = m.has("p");
            int bw = Math.max(ph0 ? 132 : 0, tw + 14), hh = lines.size() * 10 + (lines.isEmpty() ? 2 : 6) + (ph0 ? 74 : 0);
            boolean sys = str(m, "f").isEmpty();
            boolean head = grp && !sys && !str(m, "f").equals(mine);   // qui parle, dans un groupe
            if (sys) hh = lines.size() * 10;
            bub.add(new Object[]{m, lines, bw, hh, head ? 10 : 0});
            used += hh + 12 + (head ? 10 : 0);
        }
        beginClip(g, cx, top, cw, bh);
        float yy = top + Math.max(0, bh - used) - Math.max(0, used - bh) + pixels;   // le plus récent en bas, molette pour remonter
        for (Object[] b : bub) {
            JsonObject m = (JsonObject) b[0];
            @SuppressWarnings("unchecked") List<FormattedCharSequence> lines = (List<FormattedCharSequence>) b[1];
            int bw = (int) b[2], hh = (int) b[3], up = (int) b[4];
            if (str(m, "f").isEmpty()) {
                if (yy + hh > top && yy < top + bh) { int ty = Math.round(yy) + 2; for (FormattedCharSequence q : lines) { g.drawString(font, q, cx + (cw - font.width(q)) / 2, ty, FAINT, false); ty += 10; } }
                yy += hh + 12;
                continue;
            }
            if (up > 0) { if (yy + 10 > top && yy < top + bh) small(g, trimSmall(str(m, "n"), cw - 40), cx + 2, Math.round(yy) + 2, CY); yy += up; }
            boolean own = str(m, "f").equals(mine);
            int bx = own ? cx + cw - bw : cx;
            if (yy + hh + 12 > top && yy < top + bh) {
                Gfx.roundRect(g, bx, yy, bw, hh, 6, own ? al(CY, 0x70) : 0x38BFE4EC, own ? al(CY, 0x50) : 0x26BFE4EC);
                float ty = yy + 4;
                if (m.has("p")) { ChipPhotos.drawShared(g, str(m, "p"), bx + 4, ty, 124, 69.75f); ty += 74; }
                for (FormattedCharSequence q : lines) { g.drawString(font, q, bx + 7, Math.round(ty), own ? 0xFFFFFFFF : TXT, false); ty += 10; }
                String t = ago(lng(m, "t"));
                small(g, t, own ? cx + cw - smallWidth(t) - 2 : cx + 2, Math.round(yy + hh + 2), FAINT);
            }
            yy += hh + 12;
        }
        endClip(g, cx, top, cw, bh, used);
        if (conv.isEmpty()) small(g, "Pas encore de message.", cx, top + bh - 12, FAINT);
        Runnable send = () -> { if (val("msg").isBlank()) return; JsonObject a = act("msg.send"); a.addProperty("to", to); a.addProperty("x", val("msg")); ClientChip.send(a); set("msg", ""); pixels = 0; };
        int px0 = work ? 0 : 22;
        if (!work) {
            btn(g, cx, y + h - 14, 18, "", MUTED, () -> { shareTo = to; go(App.GALLERY); });
            icon(g, Icon.GALLERY, cx + 4f, y + h - 12f, 10, TXT);
        }
        input(g, "msg", cx + px0, y + h - 14, cw - 68 - px0, "Message…", 240, send);
        btn(g, cx + cw - 64, y + h - 14, 64, "Envoyer", CY, send);
    }

    /** Initiales sur pastille colorée (couleur tirée du nom), point vert si en ligne. */
    static void avatar(GuiGraphics g, String n, int x, int y, int s, boolean on) {
        int[] pal = {0x3E8EF0, 0x2E9E6B, 0xC9568E, 0xD9822B, 0x7A5CD0, 0x2FA7A0, 0xC0504A, 0x6E7B3A};
        int c = 0xFF000000 | pal[Math.floorMod(n.hashCode(), pal.length)];
        Gfx.roundRect(g, x, y, s, s, s / 2f, Gfx.mix(c, 0xFFFFFFFF, 0.1f), Gfx.mix(c, 0xFF05080A, 0.35f));
        StringBuilder i = new StringBuilder();
        for (String p : n.split("[ '-]+")) if (!p.isEmpty() && i.length() < 2 && Character.isLetterOrDigit(p.charAt(0))) i.append(Character.toUpperCase(p.charAt(0)));
        String face = ClientChip.face(n);
        if (!face.isEmpty() && ChipPhotos.round(g, face, x, y, s)) i.setLength(0);
        float k = s / 22f;
        bold(g, i.toString(), x + (s - boldWidth(i.toString(), k)) / 2, y + s / 2f - 4 * k, k, 0xFFFFFFFF);
        if (on) { Gfx.roundRect(g, x + s - 6, y + s - 6, 6, 6, 3, 0xFF0B1419, 0xFF0B1419); Gfx.roundRect(g, x + s - 5, y + s - 5, 4, 4, 2, GREEN, GREEN); }
    }

    /* ============================================================ fil */

    private static final String[] TABS = {"Pour vous", "Mes suivis", "Enregistrés", "Rechercher", "Mon profil"};
    /** Profil ouvert dans le fil (nom affiché) ; vide : aucun. */
    private String who = "";
    private static int feedTab;
    /** Publication au centre : sa musique joue, ses commentaires sont à droite. */
    private static String seen = "";
    private String near = "";
    private long nearAt;
    private boolean compose;
    private static Path draft;
    private static String draftSong = "";
    private static boolean draftTall = true;

    /** Publication depuis l'action choisie (aimer, enregistrer, suivre, supprimer). */
    private static void feedAct(String op, String id) { JsonObject a = act(op); a.addProperty("id", id); ClientChip.send(a); }

    /**
     * Fil vertical : une colonne de publications qu'on fait défiler (en-tête, photo pleine largeur, actions, légende), les
     * rubriques à gauche, les commentaires de la publication affichée à droite.
     */
    private void feed(GuiGraphics g, int x, int y, int w, int h, int bar) {
        JsonObject d = ClientChip.app("feed");
        int lw = 100, rw = Math.min(158, w * 32 / 100), cx = x + lw + 12, cw = w - lw - rw - 24, rx = cx + cw + 12;
        // rubriques
        btn(g, x, y, lw, compose ? "Retour au fil" : "Publier", compose ? MUTED : CY, () -> { compose = !compose; who = ""; ChipMusic.stop(); });
        Icon[] ic = {Icon.FEED, Icon.HEART, Icon.SAVE, Icon.GROUP, Icon.USER};
        int ly = y + 20;
        String mine = str(ClientChip.me(), "n");
        for (int i = 0; i < TABS.length; i++) {
            boolean sel = i == feedTab && !compose && who.isEmpty(), hot = over(x, ly, lw, 18);
            if (sel || hot) row(g, x, ly, lw, 18, 0, sel);
            icon(g, ic[i], x + 5f, ly + 4f, 10, sel ? CY : MUTED);
            text(g, trim(TABS[i], lw - 22), x + 20, ly + 5, sel ? TXT : MUTED);
            final int k = i;
            hits.add(new Hit(x, ly, lw, 18, () -> { feedTab = k; compose = false; near = ""; who = ""; listTop("feed"); listTop("prof"); }));
            ly += 19;
        }
        if (feedTab == 1 && !compose) {
            JsonArray fl = ChipData.arr(d, "follow");
            float fy = beginList(g, "follow", x, ly + 4, lw, y + h - ly - 24);
            for (JsonElement e : fl) {
                String n = str(e.getAsJsonObject(), "n");
                int Y = Math.round(fy);
                small(g, trimSmall(n, lw - 22), x + 6, Y + 4, over(x, Y, lw - 16, 12) ? TXT : MUTED);
                hit(x, Y, lw - 16, 12, () -> { who = n; listTop("prof"); });
                boolean hot = over(x + lw - 14, Y, 12, 12);
                small(g, "×", x + lw - 11, Y + 3, hot ? RED : FAINT);
                hit(x + lw - 14, Y, 12, 12, () -> { JsonObject a = act("feed.unfollow"); a.addProperty("n", n); ClientChip.send(a); });
                fy += 13;
            }
            endList(g, fl.size() * 13);
        }
        boolean mute = ChipPrefs.mute;
        icon(g, mute ? Icon.MUTE : Icon.SOUND, x + 5f, y + h - 13f, 11, mute ? FAINT : CY);
        small(g, mute ? "Son coupé" : "Son activé", x + 20, y + h - 10, MUTED);
        hits.add(new Hit(x, y + h - 15, lw, 15, () -> { ChipPrefs.mute = !ChipPrefs.mute; ChipPrefs.save(); if (ChipPrefs.mute) ChipMusic.stop(); }));
        if (compose) { composer(g, cx, y, cw, h, rx, rw); return; }
        if (!who.isEmpty() || feedTab == 4) { ChipMusic.want(""); profile(g, cx, y, w - lw - 12, h, who.isEmpty() ? mine : who, d); return; }
        if (feedTab == 3) { ChipMusic.want(""); people(g, cx, y, w - lw - 12, h, d); return; }

        List<JsonObject> posts = new ArrayList<>();
        for (JsonElement e : ChipData.arr(d, "posts")) {
            JsonObject p = e.getAsJsonObject();
            if (feedTab == 1 && !ChipData.bool(p, "fol") || feedTab == 2 && !ChipData.bool(p, "sav")) continue;
            posts.add(p);
        }
        if (posts.isEmpty()) {
            empty(g, cx, y, cw + 12 + rw, h, ic[feedTab], feedTab == 1 ? "Vous ne suivez personne. « Rechercher » montre qui suivre." : feedTab == 2 ? "Le signet sous une publication la range ici." : "Aucune publication pour l'instant.");
            ChipMusic.want("");
            return;
        }
        // colonne des publications
        float yy = beginList(g, "feed", cx, y, cw, h), y0 = yy, best = Float.MAX_VALUE;
        JsonObject mid = null;
        for (JsonObject p : posts) {
            float ph0 = post(g, p, cx, yy, cw, y, h);
            if (str(p, "id").equals(goTo)) { listTo("feed", yy - y0); goTo = ""; }
            float dist = Math.abs(yy + ph0 / 2 - (y + h / 2f));
            if (yy < y + h && yy + ph0 > y && dist < best) { best = dist; mid = p; }
            yy += ph0 + 12;
        }
        endList(g, yy - y0 - 12);
        if (mid == null) mid = posts.get(0);
        // la publication du milieu devient la courante après un court arrêt : musique et commentaires suivent
        String id = str(mid, "id");
        if (!id.equals(near)) { near = id; nearAt = System.currentTimeMillis(); }
        if (!near.equals(seen) && System.currentTimeMillis() - nearAt > 250) { seen = near; subscribe(); }
        for (JsonObject p : posts) if (str(p, "id").equals(seen) && !demo) ChipMusic.want(ChipPrefs.mute ? "" : str(p, "s"));
        comments(g, rx, y, rw, h, mid, d);
    }

    private static float ratio(JsonObject p) { return p.has("r") ? Math.max(50, Math.min(200, lng(p, "r"))) / 100f : 1.78f; }

    /** Une publication à l'ordonnée yy ; renvoie sa hauteur. */
    private float post(GuiGraphics g, JsonObject p, int x, float yy, int w, int top, int bh) {
        boolean pic = p.has("p");
        String id = str(p, "id"), n = str(p, "n"), song = str(p, "s");
        var cap = str(p, "x").isEmpty() ? List.<FormattedCharSequence>of() : wrap(str(p, "x"), w - 4);
        var big = pic ? List.<FormattedCharSequence>of() : wrap(str(p, "x"), Math.round((w - 36) / 1.25f));
        float ih = pic ? w / ratio(p) : Math.max(84, big.size() * 13 + 44), hh = 28 + ih + 20 + (pic ? cap.size() * 10 : 0) + 11;
        if (yy + hh < top || yy > top + bh) return hh;
        int Y = Math.round(yy);
        // en-tête
        avatar(g, n, x, Y + 2, 20, false);
        if (ChipData.bool(p, "own") && !ChipData.bool(p, "me") && !ClientChip.face(n).isEmpty()) hit(x, Y + 2, 20, 20, () -> {   // modération
            if (confirm.equals("face" + id)) { feedAct("face.clear", id); confirm = ""; } else { confirm = "face" + id; ClientChip.toast("Cliquez encore pour retirer cette photo de profil.", false); } });
        else hit(x, Y + 2, 20, 20, () -> { who = n; listTop("prof"); });
        boolean me = ChipData.bool(p, "me"), fol = ChipData.bool(p, "fol");
        int right = x + w;
        hit(x + 24, Y + 1, Math.min(font.width(n) + 4, w - 90), 11, () -> { who = n; listTop("prof"); });
        if (!me) {
            String s = fol ? "Suivi" : "Suivre";
            int bw = smallWidth(s) + 16;
            right -= bw;
            boolean hot = over(right, Y + 5, bw, 13);
            Gfx.roundRect(g, right, Y + 5, bw, 13, 6.5f, fol ? 0x30BFE4EC : al(CY, hot ? 0x90 : 0x60), fol ? 0x20BFE4EC : al(CY, hot ? 0x70 : 0x40));
            small(g, s, right + 8, Y + 9, fol ? MUTED : 0xFFFFFFFF);
            hit(right, Y + 5, bw, 13, () -> feedAct("feed.follow", id));
        }
        text(g, trim(n, right - x - 34), x + 25, Y + 3, TXT);
        int sx = x + 25;
        if (!song.isEmpty()) { icon(g, Icon.MUSIC, sx - 1f, Y + 13f, 8, CY); small(g, trimSmall(ChipMusic.title(song), right - sx - 16), sx + 9, Y + 15, MUTED); }
        else { sx += badge(g, p.has("dept") ? p.get("dept").getAsInt() : -1, sx, Y + 13); small(g, trimSmall(str(p, "job").isEmpty() ? ago(lng(p, "t")) : str(p, "job"), right - sx - 6), sx, Y + 15, FAINT); }
        // image, ou texte en grand sur fond teinté
        float iy = Y + 28;
        if (pic) ChipPhotos.cover(g, str(p, "p"), null, x, iy, w, ih);
        else {
            int hue = n.hashCode();
            int c1 = 0xFF000000 | java.awt.Color.HSBtoRGB((hue & 255) / 255f, 0.45f, 0.42f), c2 = 0xFF000000 | java.awt.Color.HSBtoRGB(((hue & 255) + 26) / 255f, 0.55f, 0.2f);
            Gfx.roundRect(g, x, iy, w, ih, 5, c1, c2);
            float ty = iy + (ih - big.size() * 13) / 2f;
            for (FormattedCharSequence q : big) {
                g.pose().pushPose(); g.pose().translate(x + (w - font.width(q) * 1.25f) / 2f, ty, 0); g.pose().scale(1.25f, 1.25f, 1);
                g.drawString(font, q, 0, 0, 0xFFFFFFFF, false); g.pose().popPose(); ty += 13;
            }
        }
        if (!song.isEmpty()) {
            int bx = x + w - 20, by = Math.round(iy + ih - 20);
            Gfx.roundRect(g, bx, by, 15, 15, 7.5f, 0xA0060A0E, 0xA0060A0E);
            icon(g, ChipPrefs.mute ? Icon.MUTE : Icon.SOUND, bx + 2.5f, by + 2.5f, 10, 0xFFFFFFFF);
            hit(bx, by, 15, 15, () -> { ChipPrefs.mute = !ChipPrefs.mute; ChipPrefs.save(); if (ChipPrefs.mute) ChipMusic.stop(); });
        }
        // actions
        int ay = Math.round(iy + ih) + 4;
        boolean liked = ChipData.bool(p, "liked"), sav = ChipData.bool(p, "sav");
        String nl = String.valueOf(lng(p, "nl")), nc = String.valueOf(lng(p, "nc"));
        icon(g, liked ? Icon.HEART_ON : Icon.HEART, x, ay, 13, liked ? 0xFFFF6B81 : over(x, ay, 28, 13) ? 0xFFFFFFFF : TXT);
        text(g, nl, x + 17, ay + 3, TXT);
        int c2x = x + 22 + font.width(nl) + 8;
        hit(x, ay - 1, c2x - x - 4, 15, () -> feedAct("feed.like", id));
        icon(g, Icon.CHAT, c2x, ay, 13, TXT);
        text(g, nc, c2x + 17, ay + 3, TXT);
        icon(g, sav ? Icon.SAVE_ON : Icon.SAVE, x + w - 13, ay, 13, sav ? CY : over(x + w - 16, ay, 16, 13) ? 0xFFFFFFFF : TXT);
        hit(x + w - 16, ay - 1, 16, 15, () -> { feedAct("feed.save", id); ClientChip.toast(sav ? "Retirée des enregistrements." : "Enregistrée.", true); });
        if (ChipData.bool(p, "own")) {
            boolean ask = confirm.equals("del" + id), hd = over(x + w - 34, ay, 14, 13);
            icon(g, Icon.TRASH, x + w - 32, ay + 0.5f, 12, ask || hd ? RED : FAINT);
            hit(x + w - 35, ay - 1, 16, 15, () -> { if (ask) { feedAct("feed.del", id); confirm = ""; } else { confirm = "del" + id; ClientChip.toast("Cliquez encore pour supprimer.", false); } });
        }
        int ty = ay + 18;
        if (pic) for (FormattedCharSequence q : cap) { g.drawString(font, q, x + 1, ty, TXT, false); ty += 10; }
        small(g, "Il y a ".concat(ago(lng(p, "t"))).replace("Il y a à l'instant", "À l'instant").replaceFirst("^Il y a (\\d\\d/)", "Le $1"), x + 1, ty + 1, FAINT);
        return hh;
    }

    private static boolean follows(JsonObject d, String n) { for (JsonElement e : ChipData.arr(d, "follow")) if (str(e.getAsJsonObject(), "n").equals(n)) return true; return false; }

    /** Bouton « Suivre » / « Suivi », aligné à droite de {@code right}. */
    private void followBtn(GuiGraphics g, int right, int y, int bw, String n, boolean fol) {
        btn(g, right - bw, y, bw, fol ? "Suivi" : "Suivre", fol ? MUTED : GREEN, () -> { JsonObject a = act("feed.who"); a.addProperty("n", n); ClientChip.send(a); });
    }

    /** Personnes à suivre : auteurs du fil et contacts, avec recherche. */
    private void people(GuiGraphics g, int x, int y, int w, int h, JsonObject d) {
        input(g, "whoq", x, y, w, "Chercher un nom…", 40, null);
        String q = val("whoq").trim().toLowerCase(java.util.Locale.ROOT), mine = str(ClientChip.me(), "n");
        java.util.LinkedHashMap<String, String> l = new java.util.LinkedHashMap<>();
        for (JsonElement e : ChipData.arr(d, "posts")) { JsonObject p = e.getAsJsonObject(); if (!ChipData.bool(p, "me")) l.putIfAbsent(str(p, "n"), str(p, "job")); }
        for (JsonElement e : ClientChip.arr("contacts")) l.putIfAbsent(str(e.getAsJsonObject(), "n"), "");
        l.remove(mine); l.remove("");
        if (!q.isEmpty()) l.keySet().removeIf(n -> !n.toLowerCase(java.util.Locale.ROOT).contains(q));
        if (l.isEmpty()) { empty(g, x, y + 20, w, h - 20, Icon.USER, q.isEmpty() ? "Personne n'a encore publié, et personne ne s'est présenté à vous." : "Personne de ce nom."); return; }
        int cols = w > 300 ? 2 : 1, cw = (w - 8 * (cols - 1)) / cols, i = 0;
        float yy = beginList(g, "whol", x, y + 20, w, h - 20);
        for (var e : l.entrySet()) {
            String n = e.getKey();
            int cx = x + i % cols * (cw + 8), cy = Math.round(yy) + i / cols * 31;
            i++;
            if (cy + 31 < y || cy > y + h) continue;
            row(g, cx, cy, cw, 28, 0, over(cx, cy, cw, 28));
            avatar(g, n, cx + 5, cy + 4, 20, false);
            text(g, trim(n, cw - 94), cx + 31, cy + 5, TXT);
            long fans = lng(ChipData.obj(d, "fans"), n);
            small(g, trimSmall(e.getValue().isEmpty() ? fans + (fans > 1 ? " abonnés" : " abonné") : e.getValue(), cw - 94), cx + 31, cy + 17, MUTED);
            hit(cx, cy, cw, 28, () -> { who = n; listTop("prof"); });
            followBtn(g, cx + cw - 5, cy + 7, 50, n, follows(d, n));
        }
        endList(g, (i + cols - 1) / cols * 31);
    }

    /** Profil d'une personne : photo, abonnés, bouton Suivre (ou réglage de sa propre photo), puis ses publications en vignettes. */
    private void profile(GuiGraphics g, int x, int y, int w, int h, String n, JsonObject d) {
        boolean me = n.equals(str(ClientChip.me(), "n"));
        List<JsonObject> l = new ArrayList<>();
        for (JsonElement e : ChipData.arr(d, "posts")) if (me ? ChipData.bool(e.getAsJsonObject(), "me") : str(e.getAsJsonObject(), "n").equals(n)) l.add(e.getAsJsonObject());
        int s = Math.min(52, h / 3), tx = x + s + 12;
        avatar(g, n, x, y, s, false);
        Gfx.roundStroke(g, x - 1.5f, y - 1.5f, s + 3, s + 3, (s + 3) / 2f, hair() * 1.4f, al(CY, 0xB0));
        bold(g, trim(n, w - s - 12), tx, y + 2, 1.15f, 0xFFFFFFFF);
        String job = me ? str(ClientChip.me(), "job") : l.isEmpty() ? "" : str(l.get(0), "job");
        if (!job.isEmpty()) small(g, trimSmall(job, w - s - 12), tx, y + 15, MUTED);
        long fans = me ? lng(d, "mine") : lng(ChipData.obj(d, "fans"), n);
        small(g, l.size() + (l.size() > 1 ? " publications · " : " publication · ") + fans + (fans > 1 ? " abonnés" : " abonné"), tx, y + 25, TXT);
        int by = y + s - 13;
        if (me) {
            boolean has = !ClientChip.face(n).isEmpty();
            int bw = Math.min(96, (w - s - 12 - 10) / 3);
            btn(g, tx, by, bw, "Photo", CY, () -> { shareTo = "profil"; go(App.PHOTO); });
            btn(g, tx + bw + 5, by, bw, "Galerie", CY, () -> { shareTo = "profil"; go(App.GALLERY); });
            if (has) btn(g, tx + 2 * (bw + 5), by, bw, "Retirer", MUTED, () -> ClientChip.send("face.clear"));
        } else followBtn(g, tx + 74, by, 74, n, follows(d, n));
        int top = y + s + 10, bh = h - s - 10;
        Gfx.line(g, x, top - 4, x + w, top - 4, hair(), 0x30BFE4EC, 0x30BFE4EC);
        if (l.isEmpty()) { empty(g, x, top, w, bh, Icon.PHOTO, me ? "Vous n'avez encore rien publié." : "Aucune publication récente."); return; }
        int cols = Math.max(3, w / 84), gap = 5, tw = (w - gap * (cols - 1)) / cols, th = tw;
        float yy = beginList(g, "prof", x, top, w, bh);
        for (int i = 0; i < l.size(); i++) {
            JsonObject p = l.get(i);
            int cx = x + i % cols * (tw + gap), cy = Math.round(yy) + i / cols * (th + gap);
            if (cy + th < top || cy > top + bh) continue;
            if (p.has("p")) ChipPhotos.cover(g, str(p, "p"), null, cx, cy, tw, th);
            else {
                int hue = n.hashCode();
                Gfx.roundRect(g, cx, cy, tw, th, 5, 0xFF000000 | java.awt.Color.HSBtoRGB((hue & 255) / 255f, 0.45f, 0.42f), 0xFF000000 | java.awt.Color.HSBtoRGB(((hue & 255) + 26) / 255f, 0.55f, 0.2f));
                var t = wrap(str(p, "x"), tw - 10);
                int ty = cy + 6;
                for (int k = 0; k < t.size() && ty + 10 < cy + th - 12; k++, ty += 10) g.drawString(font, t.get(k), cx + 5, ty, 0xFFFFFFFF, false);
            }
            if (over(cx, cy, tw, th)) Gfx.roundStroke(g, cx, cy, tw, th, 5, hair() * 2, CY);
            String nl = String.valueOf(lng(p, "nl"));
            icon(g, Icon.HEART_ON, cx + 4f, cy + th - 12f, 8, 0xFFFFFFFF);
            small(g, nl, cx + 14, cy + th - 10, 0xFFFFFFFF);
            String id = str(p, "id");
            hit(cx, cy, tw, th, () -> { who = ""; feedTab = 0; goTo = id; });
        }
        endList(g, (l.size() + cols - 1) / cols * (th + gap));
    }
    /** Publication à amener sous les yeux au prochain dessin du fil. */
    private String goTo = "";

    /** Commentaires de la publication affichée. */
    private void comments(GuiGraphics g, int x, int y, int w, int h, JsonObject p, JsonObject d) {
        String id = str(p, "id");
        Gfx.line(g, x - 6, y, x - 6, y + h, hair(), 0x30BFE4EC, 0x30BFE4EC);
        caps(g, "Commentaires", x, y + 2, CY);
        String n = String.valueOf(lng(p, "nc"));
        small(g, n, x + w - smallWidth(n), y + 2, FAINT);
        JsonArray cs = id.equals(str(d, "comOf")) ? ChipData.arr(d, "com") : new JsonArray();
        int bh = h - 32;
        if (cs.isEmpty()) small(g, lng(p, "nc") > 0 ? "Chargement…" : "Soyez le premier à commenter.", x, y + 18, FAINT);
        float yy = beginList(g, "com" + id, x, y + 14, w, bh), y0 = yy;
        for (JsonElement e : cs) {
            JsonObject c = e.getAsJsonObject();
            var lines = wrap(str(c, "x"), w - 22);
            int Y = Math.round(yy);
            avatar(g, str(c, "n"), x, Y + 1, 14, false);
            String cn = str(c, "n");
            hit(x, Y, Math.min(w - 40, 21 + smallWidth(cn)), 12, () -> { who = cn; listTop("prof"); });
            small(g, trimSmall(cn, w - 60), x + 19, Y + 2, TXT);
            String t = ago(lng(c, "t"));
            boolean own = ChipData.bool(c, "own");
            small(g, t, x + w - smallWidth(t) - (own ? 11 : 0), Y + 2, FAINT);
            if (own) {
                String cid = str(c, "id");
                small(g, "×", x + w - 6, Y + 2, over(x + w - 9, Y, 9, 10) ? RED : FAINT);
                hit(x + w - 9, Y, 9, 10, () -> { JsonObject a = act("feed.comdel"); a.addProperty("id", id); a.addProperty("c", cid); ClientChip.send(a); });
            }
            int ty = Y + 11;
            for (FormattedCharSequence q : lines) { g.drawString(font, q, x + 19, ty, MUTED, false); ty += 10; }
            yy += 15 + lines.size() * 10;
        }
        endList(g, yy - y0);
        Runnable send = () -> { if (val("com").isBlank()) return; JsonObject a = act("feed.com"); a.addProperty("id", id); a.addProperty("x", val("com")); ClientChip.send(a); set("com", ""); };
        input(g, "com", x, y + h - 14, w - 24, "Commenter…", 240, send);
        btn(g, x + w - 20, y + h - 14, 20, "", CY, send);
        icon(g, Icon.CHECK, x + w - 15f, y + h - 12f, 10, 0xFFFFFFFF);
    }

    /** Nouvelle publication : aperçu au centre ; légende, format et musique à droite. */
    private void composer(GuiGraphics g, int cx, int y, int cw, int h, int rx, int rw) {
        float r = draftTall ? 0.8f : 16 / 9f, ih = Math.min(h - 22, cw / r), iw = ih * r, ix = cx + (cw - iw) / 2;
        if (draft != null) ChipPhotos.cover(g, "", draft, ix, y, iw, ih);
        else {
            Gfx.roundRect(g, ix, y, iw, ih, 5, 0x28BFE4EC, 0x16BFE4EC); Gfx.roundStroke(g, ix, y, iw, ih, 5, hair(), 0x50BFE4EC);
            icon(g, Icon.PHOTO, ix + iw / 2 - 12, y + ih / 2 - 20, 24, MUTED);
            String s = "Choisir une photo";
            small(g, s, Math.round(ix + (iw - smallWidth(s)) / 2), Math.round(y + ih / 2 + 10), MUTED);
        }
        hits.add(new Hit(Math.round(ix), y, Math.round(iw), Math.round(ih), () -> { shareTo = "feed"; go(App.GALLERY); }));
        if (draft != null) btn(g, cx, y + h - 14, cw, "Retirer la photo", MUTED, () -> draft = null);
        caps(g, "Légende", rx, y + 2, CY);
        Runnable send = () -> {
            if (val("post").isBlank() && draft == null) { ClientChip.toast("Ajoutez une photo ou un texte.", false); return; }
            JsonObject a = act("feed.post"); a.addProperty("x", val("post")); a.addProperty("s", draftSong);
            if (draft != null) { a.addProperty("r", draftTall ? 80 : 178); ChipPhotos.share(draft, a, draftTall); } else ClientChip.send(a);
            draft = null; draftSong = ""; set("post", ""); compose = false; feedTab = 0; listTop("feed"); ChipMusic.stop();
        };
        input(g, "post", rx, y + 12, rw, "Quoi de neuf à bord ?", 240, send);
        caps(g, "Format", rx, y + 34, CY);
        int hw = (rw - 4) / 2;
        btn(g, rx, y + 44, hw, "Vertical", draftTall ? CY : FAINT, () -> draftTall = true);
        btn(g, rx + hw + 4, y + 44, hw, "Paysage", draftTall ? FAINT : CY, () -> draftTall = false);
        caps(g, "Musique", rx, y + 66, CY);
        if (!draftSong.isEmpty()) { String s = "Retirer"; small(g, s, rx + rw - smallWidth(s), y + 66, over(rx + rw - 30, y + 62, 30, 12) ? RED : MUTED); hits.add(new Hit(rx + rw - 32, y + 62, 32, 12, () -> { draftSong = ""; ChipMusic.stop(); })); }
        input(g, "songq", rx, y + 76, rw, "Chercher un morceau…", 40, null);
        String q = val("songq").toLowerCase();
        int lt = y + 94, lh = h - 94 - 20, k = 0;
        float yy = beginList(g, "songs", rx, lt, rw, lh);
        for (String id : ChipMusic.songs()) {
            String t = ChipMusic.title(id);
            if (!q.isEmpty() && !t.toLowerCase().contains(q)) continue;
            int Y = Math.round(yy) + k++ * 15;
            boolean sel = id.equals(draftSong);
            if (Y + 15 < lt || Y > lt + lh) continue;
            if (sel || over(rx, Y, rw, 14)) row(g, rx, Y, rw, 14, 0, sel);
            icon(g, sel ? Icon.SOUND : Icon.PLAY, rx + 4f, Y + 2.5f, 9, sel ? CY : MUTED);
            small(g, trimSmall(t, rw - 22), rx + 17, Y + 5, sel ? CY : TXT);
            hit(rx, Y, rw, 14, () -> { if (sel) { draftSong = ""; ChipMusic.stop(); } else { draftSong = id; ChipMusic.want(id); } });
        }
        endList(g, k * 15);
        btn(g, rx, y + h - 14, rw, "Publier", GREEN, send);
    }

    /* ============================================================ galerie */

    private String confirm = "";
    private Path photo;
    /** Destination choisie avant d'ouvrir la galerie : « feed » ou l'identité d'un contact. */
    private static String shareTo = "";

    private void gallery(GuiGraphics g, int x, int y, int w, int h, int top) {
        List<Path> l = ChipPhotos.gallery();
        btn(g, x + w - 100, top, 100, "Prendre une photo", CY, () -> go(App.PHOTO));
        if (!shareTo.isEmpty()) btn(g, x + w - 204, top, 100, "Annuler le partage", MUTED, () -> shareTo = "");
        if (l.isEmpty()) { empty(g, x, y, w, h, Icon.GALLERY, "Vos photos apparaîtront ici. Elles restent sur votre ordinateur tant que vous ne les partagez pas."); return; }
        if (photo != null) { viewer(g, x, y, w, h); return; }
        int cols = 4, gap = 6, tw = (w - gap * (cols - 1)) / cols, th = tw * 9 / 16;
        if (!shareTo.isEmpty()) { small(g, shareTo.equals("profil") ? "Choisissez votre photo de profil." : "Choisissez la photo à partager.", x, y, AMB); y += 12; h -= 12; }
        beginClip(g, x, y, w, h);
        for (int i = 0; i < l.size(); i++) {
            int tx = x + i % cols * (tw + gap), ty = Math.round(y - pixels + i / cols * (th + gap));
            if (ty + th < y || ty > y + h) continue;
            ChipPhotos.drawLocal(g, l.get(i), tx, ty, tw, th);
            if (over(tx, ty, tw, th)) Gfx.roundStroke(g, tx, ty, tw, th, 2, hair() * 2, CY);
            Path f = l.get(i);
            hit(tx, ty, tw, th, () -> { if (shareTo.equals("profil")) { ChipPhotos.shareFace(f); shareTo = ""; go(App.SETTINGS); return; } photo = f; confirm = ""; });
        }
        endClip(g, x, y, w, h, (l.size() + cols - 1) / cols * (th + gap));
    }

    private void viewer(GuiGraphics g, int x, int y, int w, int h) {
        int iw = Math.min(w - 140, (h) * 16 / 9), ih = iw * 9 / 16;
        ChipPhotos.drawLocal(g, photo, x, y, iw, ih);
        int bx = x + iw + 10, bw = w - iw - 10, by = y;
        small(g, trimSmall(photo.getFileName().toString().replace(".jpg", "").replace('_', ' '), bw), bx, by + 1, FAINT);
        by += 13;
        input(g, "legend", bx, by, bw, "Légende", 200, null);
        by += 18;
        final Path f = photo;
        btn(g, bx, by, bw, "En faire ma photo de profil", shareTo.equals("profil") ? GREEN : CY, () -> { ChipPhotos.shareFace(f); shareTo = ""; go(App.SETTINGS); });
        by += 17;
        btn(g, bx, by, bw, "Publier sur le fil", shareTo.equals("feed") ? GREEN : CY, () -> { String t = val("legend"); draft = f; shareTo = ""; go(App.FEED); compose = true; if (!t.isBlank()) saved.put("post", t); });
        by += 22;
        caps(g, "Envoyer à", bx, by, MUTED);
        by += 11;
        JsonArray cs = ClientChip.arr("contacts");
        if (cs.isEmpty()) small(g, "Aucun contact", bx, by, FAINT);
        int c0 = by;
        by = Math.round(beginList(g, "sendto", bx, c0, bw - 6, y + h - 54 - c0));
        for (JsonElement e : cs) {
            JsonObject c = e.getAsJsonObject();
            String id = str(c, "id");
            btn(g, bx, by, bw - 6, str(c, "n"), id.equals(shareTo) ? GREEN : MUTED, () -> { JsonObject a = act("msg.send"); a.addProperty("to", id); a.addProperty("x", val("legend")); ChipPhotos.share(f, a); shareTo = ""; with = id; go(App.MSG); });
            by += 17;
        }
        endList(g, cs.size() * 17);
        btn(g, bx, y + h - 32, bw, confirm.equals("rm") ? "Confirmer la suppression" : "Supprimer", RED, () -> { if (confirm.equals("rm")) { ChipPhotos.delete(f); photo = null; confirm = ""; } else confirm = "rm"; });
        btn(g, bx, y + h - 14, bw, "Retour à la galerie", MUTED, () -> photo = null);
    }

    /* ============================================================ carnet d'exploration */

    /** 0 faune, 1 flore, 2 mondes. */
    private static int zooTab = 2;
    private static String zooPage = "";
    private static String zoo = "";
    private static float zooYaw = 30;
    private static long zooAt;

    private static JsonObject seen(JsonObject d, String part, String id) { return ChipData.obj(ChipData.obj(d, part), id); }
    private static String day(long t) { return new java.text.SimpleDateFormat("dd/MM", java.util.Locale.FRANCE).format(new java.util.Date(t)); }
    private static boolean analyse(JsonObject d, String monde) { JsonObject an = ChipData.obj(d, "an"); return an != null && an.has(monde); }

    /** Ce que le carnet montre d'un onglet : les mondes où l'on s'est posé ; les espèces des mondes analysés, et celles qu'on a photographiées avant. */
    private static List<String> pages(JsonObject d, int tab) {
        JsonObject sp = ChipData.obj(d, "especes"), mo = ChipData.obj(d, "mondes"); List<String> l = new ArrayList<>();
        if (tab == 2) { for (String id : fr.wecraft.rebirth.monde.Mondes.MONDES.keySet()) if (mo != null && mo.has(id) || analyse(d, id)) l.add(id); }
        else if (tab == 0) { for (var e : fr.wecraft.rebirth.monde.Mondes.ESPECES.values()) if (analyse(d, e.monde) || sp != null && sp.has(e.id)) l.add(e.id); }
        else for (var e : fr.wecraft.rebirth.monde.Mondes.FLORE.entrySet()) if (analyse(d, e.getValue().id) || sp != null && sp.has(e.getKey())) l.add(e.getKey());
        return l;
    }

    /** Le carnet s'écrit en explorant : un monde entre quand on s'y pose, ses espèces quand son terrain est analysé, leurs fiches quand on les photographie. */
    private void bestiary(GuiGraphics g, int x, int y, int w, int h, int top, float pt) {
        JsonObject d = ClientChip.app("bestiaire"), sp = ChipData.obj(d, "especes");
        var E = fr.wecraft.rebirth.monde.Mondes.ESPECES; var M = fr.wecraft.rebirth.monde.Mondes.MONDES; var F = fr.wecraft.rebirth.monde.Mondes.FLORE;
        List<List<String>> P = List.of(pages(d, 0), pages(d, 1), pages(d, 2)); if (P.get(zooTab).isEmpty()) zooTab = 2;
        String[] tabs = new String[3]; for (int i = 0; i < 3; i++) { long n = i == 2 ? 0 : P.get(i).stream().filter(k -> sp != null && sp.has(k)).count(); tabs[i] = P.get(i).isEmpty() && i < 2 ? null : i == 2 ? "Mondes " + P.get(2).size() : (i == 0 ? "Faune " : "Flore ") + n + "/" + P.get(i).size(); }
        int tx = x + w; for (int i : new int[]{1, 0, 2}) { if (tabs[i] == null) continue; int tw = smallWidth(tabs[i]) + 16, k = i; tx -= tw + 4; boolean on = zooTab == i, hot = over(tx, top - 1, tw, 15); Gfx.roundRect(g, tx, top - 1, tw, 15, 7.5f, on ? al(CY, 0x60) : hot ? 0x40BFE4EC : 0x22BFE4EC, on ? al(CY, 0x38) : hot ? 0x30BFE4EC : 0x16BFE4EC); if (on) Gfx.roundStroke(g, tx, top - 1, tw, 15, 7.5f, hair(), CY); small(g, tabs[i], tx + 8, top + 4, on ? 0xFFFFFFFF : MUTED); hit(tx, top - 1, tw, 15, () -> { zooTab = k; zoo = ""; listTop("zoo"); }); }
        List<String> ids = P.get(zooTab);
        if (ids.isEmpty()) {
            String[] l = {"Le carnet est vierge.", "La page d'un monde s'ouvre quand quelqu'un s'y pose. Un analyseur de terrain y écrit le reste : ce qui y tue, comment y vivre, et les espèces à trouver."}; bold(g, l[0], x + (w - boldWidth(l[0], 1.4f)) / 2, y + h / 2f - 26, 1.4f, TXT); int yy = y + h / 2 - 6;
            for (var q : wrap(l[1], Math.min(w - 20, 260))) { g.drawString(font, q, x + (w - font.width(q)) / 2, yy, MUTED, false); yy += 11; } return;
        }
        int lw = Math.min(176, w * 38 / 100), rx = x + lw + 14, rw = w - lw - 14;
        if (!ids.contains(zoo)) { zoo = ids.get(0); for (String i : ids) if (zooTab == 2 || sp != null && sp.has(i)) { zoo = i; break; } }
        float yy = beginList(g, "zoo", x, y, lw, h); String avant = ""; int used = 0;
        for (String id : ids) {
            String monde = zooTab == 0 ? E.get(id).monde : zooTab == 1 ? F.get(id).id : ""; boolean su = zooTab == 2 || sp != null && sp.has(id);
            if (!monde.equals(avant)) { avant = monde; int Y = Math.round(yy) + used; if (Y > y - 14 && Y < y + h) caps(g, M.get(monde).planete, x + 2, Y + 4, analyse(d, monde) ? CY : FAINT); used += 14; }
            int Y = Math.round(yy) + used; used += 22; if (Y < y - 22 || Y > y + h) continue;
            boolean sel = id.equals(zoo); row(g, x, Y, lw - 2, 20, sel ? CY : 0, sel || over(x, Y, lw - 2, 20));
            Gfx.roundRect(g, x + 5, Y + 4, 12, 12, 3, su ? 0xFF000000 | zooColor(id) : 0x40BFE4EC, su ? Gfx.mix(0xFF000000 | zooColor(id), 0xFF05080A, 0.45f) : 0x20BFE4EC);
            if (!su) small(g, "?", x + 9, Y + 7, FAINT);
            small(g, trimSmall(su ? zooName(id) : "Inconnue", lw - 30), x + 23, Y + 7, su ? TXT : FAINT);
            if (zooTab == 2 && analyse(d, id)) dot(g, x + lw - 12, Y + 8, GREEN);
            hit(x, Y, lw - 2, 20, () -> { zoo = id; zooAt = System.currentTimeMillis(); });
        }
        endList(g, used);
        zooSheet(g, rx, y, rw, h, d, pt);
    }
    private static int zooColor(String id) {
        var e = fr.wecraft.rebirth.monde.Mondes.ESPECES.get(id); if (e != null) return e.couleur();
        var m = fr.wecraft.rebirth.monde.Mondes.FLORE.get(id); if (m != null) for (var b : m.blocs) if (b.id.equals(id)) return Integer.parseInt(b.c2.substring(1), 16);
        m = fr.wecraft.rebirth.monde.Mondes.MONDES.get(id); return m == null ? 0x889099 : Integer.parseInt(m.blocs.get(0).c2.substring(1), 16);
    }
    private static String zooName(String id) { var m = fr.wecraft.rebirth.monde.Mondes.MONDES.get(id); return m != null && zooTab == 2 ? m.planete : fr.wecraft.rebirth.monde.Bestiaire.nom(id); }

    private void zooSheet(GuiGraphics g, int x, int y, int w, int h, JsonObject d, float pt) {
        var e = zooTab == 0 ? fr.wecraft.rebirth.monde.Mondes.ESPECES.get(zoo) : null; var m = zooTab == 2 ? fr.wecraft.rebirth.monde.Mondes.MONDES.get(zoo) : zooTab == 1 ? fr.wecraft.rebirth.monde.Mondes.FLORE.get(zoo) : fr.wecraft.rebirth.monde.Mondes.MONDES.get(e.monde);
        JsonObject o = seen(d, zooTab == 2 ? "mondes" : "especes", zoo); boolean su = o != null; int n = su && o.has("c") ? o.get("c").getAsInt() : 0;
        boolean lu = analyse(d, m.id);
        if (zooTab == 2) {      // la fiche défile quand elle dépasse
            if (!zoo.equals(zooPage)) { zooPage = zoo; listTop("zooM"); }
            int y0 = Math.round(beginList(g, "zooM", x, y, w, h)), D = 64; y = y0;
            fr.wecraft.rebirth.client.AstreCube.monde(g, m, x + w - D, y - 2, D, 1); String titre = lu ? m.titre : m.planete;
            caps(g, lu ? m.planete : "Monde", x, y + 4, CY); bold(g, titre, x, y + 16, Math.min(1.9f, (w - D - 6) / Math.max(1f, boldWidth(titre, 1))), 0xFFFFFFFF); int yy = y + 40;
            if (su) small(g, "Premier pas : " + str(o, "by") + ", le " + day(lng(o, "t")), x, yy, FAINT); yy += 24;
            if (!lu) {
                Gfx.roundRect(g, x, yy, w - 2, 44, 6, al(AMB, 0x26), al(AMB, 0x14)); Gfx.roundStroke(g, x, yy, w - 2, 44, 6, hair(), al(AMB, 0x80)); caps(g, "Terrain non analysé", x + 9, yy + 7, AMB);
                para(g, "Posez-y un analyseur de terrain : cette page s'écrira d'elle-même.", x + 9, yy + 19, w - 20, TXT); endList(g, yy + 50 - y0); return;
            }
            yy = para(g, m.texte, x, yy, w, TXT) + 5; if (!m.merveille.isEmpty()) { caps(g, "À voir : " + m.merveille, x, yy, CY); yy = para(g, m.raison, x, yy + 10, w, TXT) + 5; } caps(g, "Ce qui tue", x, yy, RED); yy = para(g, m.danger, x, yy + 10, w, MUTED) + 5; caps(g, "Pour y vivre", x, yy, GREEN); yy = para(g, m.conseil, x, yy + 10, w, TXT) + 5;
            caps(g, "Relevé de terrain", x, yy, CY); yy += 11;
            for (int i = 0; i < 5; i++) Gfx.para(g, x + i * 13, yy + 1, 11, 4, 1.2f, i < m.note ? m.note >= 3 ? GREEN : AMB : ROW, i < m.note ? m.note >= 3 ? GREEN : AMB : ROW); small(g, "habitabilité " + m.note + " sur 5 · analysé par " + ChipData.obj(d, "an").get(m.id).getAsString(), x + 70, yy, FAINT); yy += 11;
            yy = para(g, m.habitable, x, yy, w, TXT) + 3; small(g, "Abonde", x, yy + 1, GREEN); yy = para(g, m.abonde, x + 42, yy, w - 42, TXT) + 2; small(g, "Manque", x, yy + 1, AMB); yy = para(g, m.manque, x + 42, yy, w - 42, TXT) + 5;
            int nf = 0, tf = 0, np = 0, tp = 0; JsonObject sp = ChipData.obj(d, "especes"); for (var q : fr.wecraft.rebirth.monde.Mondes.ESPECES.values()) if (q.monde.equals(m.id)) { tf++; if (sp != null && sp.has(q.id)) nf++; } for (var q : fr.wecraft.rebirth.monde.Mondes.FLORE.entrySet()) if (q.getValue() == m) { tp++; if (sp != null && sp.has(q.getKey())) np++; }
            caps(g, "Au carnet", x, yy, CY); yy += 11; small(g, "Faune : " + nf + " sur " + tf + "   ·   Flore et roches : " + np + " sur " + tp, x, yy, TXT); yy += 14;
            caps(g, "Sols et plantes", x, yy, CY); yy += 11; int X = x; for (var b : m.blocs) { var st = new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.monde.Mondes.bloc(b.id)); slot(g, st, X, yy); X += 26; if (X > x + w - 24) break; }
            endList(g, yy + 28 - y0); return;
        }
        // photo ou maquette
        int ph0 = Math.min(h * (h < 210 ? 42 : 56) / 100, w * 9 / 16), pw0 = ph0 * 16 / 9, ix = x + w - pw0; boolean photo = su && o.has("p") && !over(ix, y, pw0, ph0);
        Gfx.roundRect(g, ix, y, pw0, ph0, 6, 0xD0060B0F, 0xD00C171D);
        if (photo) ChipPhotos.drawShared(g, str(o, "p"), ix, y, pw0, ph0);
        else if (e != null) model3d(g, e, ix, y, pw0, ph0, su, pt);
        else { g.pose().pushPose(); g.pose().translate(ix + pw0 / 2f, y + ph0 / 2f, 0); g.pose().scale(3.4f, 3.4f, 1); if (su) g.renderItem(new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.monde.Mondes.bloc(zoo)), -8, -8); g.pose().popPose(); if (!su) bold(g, "?", ix + pw0 / 2f - 4, y + ph0 / 2f - 9, 2.2f, FAINT); }
        Gfx.roundStroke(g, ix, y, pw0, ph0, 6, hair(), 0x60BFE4EC);
        int lw = pw0 >= w - 70 ? 0 : w - pw0 - 10, yy = lw == 0 ? y + ph0 + 6 : y + 1, tw = lw == 0 ? w : lw;
        caps(g, m.planete, x, yy, CY); yy += 10;
        for (var q : wrap(su ? zooName(zoo) : e != null ? "Espèce inconnue" : "Inconnue", Math.round(tw / 1.25f))) { StringBuilder b = new StringBuilder(); q.accept((i, s, c) -> { b.appendCodePoint(c); return true; }); bold(g, b.toString(), x, yy, 1.25f, 0xFFFFFFFF); yy += 13; }
        if (su) { small(g, trimSmall("Par " + str(o, "by"), tw), x, yy + 2, MUTED); small(g, "le " + day(lng(o, "t")) + " · " + n + " observation" + (n > 1 ? "s" : ""), x, yy + 12, FAINT); }
        int y2 = Math.max(y + ph0 + 8, yy + (lw == 0 ? 26 : 0));
        if (!su) { para(g, e != null ? "Une silhouette, rien de plus. Photographiez-la avec l'appareil de la puce : la première observation est payée." : "À photographier de près, sur " + m.planete + ".", x, y2, w, MUTED); return; }
        if (!lu) { para(g, "Au carnet, mais sans explication : le terrain de " + m.planete + " n'a pas encore été analysé.", x, y2, w, AMB); return; }
        if (e == null) { fr.wecraft.rebirth.monde.Mondes.Bloc b = null; for (var q : m.blocs) if (q.id.equals(zoo)) b = q; para(g, b == null || b.x.isEmpty() ? "Pousse sur " + m.planete + ", nulle part ailleurs." : m.conseil, x, y2, w, TXT); return; }
        y2 = para(g, e.vu, x, y2, w, TXT) + 5;
        if (n >= 2) para(g, e.observe, x, y2, w, 0xFFD6E4E9); else small(g, "Une seconde photo complétera la fiche.", x, y2, AMB);
    }
    private int para(GuiGraphics g, String s, int x, int y, int w, int col) { for (net.minecraft.util.FormattedCharSequence q : wrap(s, w)) { g.drawString(font, q, x, y, col, false); y += 10; } return y; }

    /** Maquette tournante de l'espèce ; une ombre tant qu'elle n'a pas été vue. */
    private void model3d(GuiGraphics g, fr.wecraft.rebirth.monde.Mondes.Espece e, int x, int y, int w, int h, boolean su, float pt) {
        var mesh = fr.wecraft.rebirth.client.giant.GiantMesh.get("bete_" + e.id); if (mesh == null) return;
        zooYaw += 0.35f; float t = (System.currentTimeMillis() % 1_000_000) / 50f; g.flush(); g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        float[] q = mesh.extent(); float haut = q[1] - q[0], tour = q[2] * 2;   // cadrée sur ses vraies dimensions, quelle que soit sa pose pendant le tour
        float k = Math.min(h * 0.92f / (haut * 0.97f + tour * 0.12f), w * 0.94f / tour); var ps = g.pose(); ps.pushPose(); ps.translate(x + w / 2f, y + h / 2f, 150); ps.scale(k, -k, k);
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(14)); ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(zooYaw)); ps.translate(0, -(q[0] + q[1]) / 2, 0); com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory(); com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        fr.wecraft.rebirth.client.monde.BeteRenderer.draw(mesh, ps, g.bufferSource(), net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, su ? 0xFFFFFF : 0x0E1A20, t, t * 0.22f, 0.7f, t * 0.16f, 0, 0, 0, e.corps.equals("raie") ? 0.55f : 1);
        g.flush(); com.mojang.blaze3d.platform.Lighting.setupFor3DItems(); ps.popPose(); g.disableScissor();
    }

    public static void testZoo(int tab, String id) { zooTab = tab; zoo = id; }

    /* ============================================================ banque */

    private static String payee = "", payeeName = "", treasury = "";

    private long typed(String key) { try { return Long.parseLong(val(key).replaceAll("[^0-9]", "")); } catch (NumberFormatException e) { return 0; } }

    private void bank(GuiGraphics g, int x, int y, int w, int h) {
        JsonObject d = ClientChip.app("bank");
        if (!d.has("bal")) { small(g, "Connexion à la banque…", x, y, MUTED); return; }
        int lw = w * 56 / 100, rx = x + lw + 10, rw = w - lw - 10;
        // carte de solde
        Gfx.roundRect(g, x, y, lw, 50, 8, 0xE0247A56, 0xE0103A32);
        Gfx.roundStroke(g, x, y, lw, 50, 8, hair(), 0x60FFFFFF);
        caps(g, "Solde", x + 11, y + 9, 0xC0FFFFFF);
        String v = money(lng(d, "bal"));
        bold(g, v, x + 11, y + 22, 2.1f, 0xFFFFFFFF);
        small(g, str(d, "cur"), Math.round(x + 17 + boldWidth(v, 2.1f)), y + 31, 0xC0FFFFFF);
        String n = str(ClientChip.me(), "n");
        small(g, n, x + lw - 11 - smallWidth(n), y + 9, 0xC0FFFFFF);
        if (d.has("tier")) { String t = str(d, "tier"); int tw = smallWidth(t) + 12, tc = 0xFF000000 | (int) lng(d, "tierCol"); Gfx.roundRect(g, x + lw - 10 - tw, y + 30, tw, 12, 6, al(tc, 0xC0), al(tc, 0x90)); small(g, t, x + lw - 4 - tw, y + 33, 0xFFFFFFFF); }
        int yy = y + 58;
        // demandes reçues
        for (JsonElement e : ChipData.arr(d, "bills")) {
            if (yy > y + h - 100) break;
            JsonObject b = e.getAsJsonObject();
            String id = str(b, "id");
            row(g, x, yy, lw, 26, AMB, false);
            text(g, trim(str(b, "n"), lw - 128), x + 9, yy + 4, TXT);
            small(g, trimSmall(money(lng(b, "a")) + " " + sym() + (str(b, "x").isEmpty() ? "" : " · " + str(b, "x")), lw - 128), x + 9, yy + 15, AMB);
            btn(g, x + lw - 114, yy + 6, 54, "Payer", GREEN, () -> { JsonObject a = act("bank.bill"); a.addProperty("id", id); a.addProperty("ok", true); ClientChip.send(a); });
            btn(g, x + lw - 57, yy + 6, 52, "Refuser", MUTED, () -> { JsonObject a = act("bank.bill"); a.addProperty("id", id); a.addProperty("ok", false); ClientChip.send(a); });
            yy += 30;
        }
        // onglets : virement, puis une pastille par caisse de groupe
        JsonArray gs = ChipData.arr(d, "groups");
        boolean found = false;
        for (JsonElement e : gs) if (str(e.getAsJsonObject(), "id").equals(treasury)) found = true;
        if (!found) treasury = "";
        int bx = tabPill(g, x, yy, "Envoyer ou demander", treasury.isEmpty(), CY, () -> { treasury = ""; confirm = ""; });
        for (JsonElement e : gs) {
            JsonObject o = e.getAsJsonObject();
            if (bx + 40 > x + lw) break;
            bx = tabPill(g, bx, yy, str(o, "sigle"), str(o, "id").equals(treasury), 0xFF000000 | (int) lng(o, "color"), () -> { treasury = str(o, "id"); confirm = ""; });
        }
        yy += 19;
        if (treasury.isEmpty()) payForm(g, x, yy, lw, d); else groupForm(g, x, yy, lw, gs);
        // opérations
        caps(g, "Opérations", rx, y + 1, CY);
        JsonArray log = ChipData.arr(d, "log");
        int top = y + 13, bh = h - 13;
        beginClip(g, rx, top, rw, bh);
        float ly = top - pixels;
        for (int i = log.size() - 1; i >= 0; i--) {
            JsonObject o = log.get(i).getAsJsonObject();
            long a = lng(o, "a");
            int Y = Math.round(ly);
            if (Y + 24 > top && Y < top + bh) {
                String t = (a >= 0 ? "+" : "−") + money(Math.abs(a));
                row(g, rx, Y, rw, 22, 0, false);
                small(g, trimSmall(str(o, "x"), rw - 22 - font.width(t)), rx + 7, Y + 5, TXT);
                small(g, ago(lng(o, "t")), rx + 7, Y + 14, FAINT);
                text(g, t, rx + rw - 7 - font.width(t), Y + 7, a >= 0 ? GREEN : TXT);
            }
            ly += 25;
        }
        endClip(g, rx, top, rw, bh, log.size() * 25);
    }

    int tabPill(GuiGraphics g, int x, int y, String label, boolean sel, int col, Runnable r) {
        int w = smallWidth(label) + 14;
        boolean hot = over(x, y, w, 14);
        Gfx.roundRect(g, x, y, w, 14, 7, sel ? al(col, 0x88) : hot ? 0x48BFE4EC : 0x20BFE4EC, sel ? al(col, 0x60) : hot ? 0x38BFE4EC : 0x18BFE4EC);
        small(g, label, x + 7, y + 4, sel ? 0xFFFFFFFF : MUTED);
        hits.add(new Hit(x, y, w, 14, r));
        return x + w + 4;
    }

    private void payForm(GuiGraphics g, int x, int yy, int lw, JsonObject d) {
        List<String[]> who = new ArrayList<>();
        for (JsonElement e : ChipData.arr(d, "near")) who.add(new String[]{str(e.getAsJsonObject(), "id"), str(e.getAsJsonObject(), "n"), "1"});
        for (JsonElement e : ClientChip.arr("contacts")) { String id = str(e.getAsJsonObject(), "id"); if (who.stream().noneMatch(q -> q[0].equals(id))) who.add(new String[]{id, str(e.getAsJsonObject(), "n"), ""}); }
        if (who.isEmpty()) small(g, "Approchez-vous de quelqu'un, ou présentez-vous pour échanger vos contacts.", x, yy, FAINT);
        int cx = x, line = 0;
        for (String[] q : who) {
            int tw = Math.min(lw, smallWidth(q[1]) + 14);
            if (cx + tw > x + lw) { cx = x; if (++line == 2) break; }
            boolean sel = q[0].equals(payee);
            int ry = yy + line * 16;
            boolean hot = over(cx, ry, tw, 13);
            Gfx.roundRect(g, cx, ry, tw, 13, 6.5f, sel ? al(CY, 0x90) : hot ? 0x50BFE4EC : 0x28BFE4EC, sel ? al(CY, 0x70) : hot ? 0x40BFE4EC : 0x1CBFE4EC);
            small(g, trimSmall(q[1], tw - 10), cx + 7, ry + 4, sel ? 0xFFFFFFFF : q[2].isEmpty() ? MUTED : TXT);
            hits.add(new Hit(cx, ry, tw, 13, () -> { payee = q[0]; payeeName = q[1]; }));
            cx += tw + 4;
        }
        yy += Math.min(2, line + 1) * 16 + 2;
        input(g, "amount", x, yy, 74, "Montant", 10, null);
        input(g, "why", x + 78, yy, lw - 78, "Motif (facultatif)", 60, null);
        yy += 18;
        boolean ready = !payee.isEmpty() && typed("amount") > 0;
        String key = "pay" + payee + typed("amount");
        btn(g, x, yy, lw / 2 - 2, confirm.equals(key) ? "Confirmer l'envoi" : "Envoyer", ready ? GREEN : FAINT, () -> {
            if (!ready) { ClientChip.toast("Choisissez une personne et un montant.", false); return; }
            if (!confirm.equals(key)) { confirm = key; ClientChip.toast(money(typed("amount")) + " " + sym() + " à " + payeeName + " : cliquez encore pour confirmer.", true); return; }
            JsonObject a = act("bank.pay"); a.addProperty("to", payee); a.addProperty("a", val("amount")); a.addProperty("x", val("why")); ClientChip.send(a); set("amount", ""); set("why", ""); confirm = ""; });
        btn(g, x + lw / 2 + 2, yy, lw - lw / 2 - 2, "Demander", ready ? AMB : FAINT, () -> {
            if (!ready) { ClientChip.toast("Choisissez une personne et un montant.", false); return; }
            JsonObject a = act("bank.ask"); a.addProperty("to", payee); a.addProperty("a", val("amount")); a.addProperty("x", val("why")); ClientChip.send(a); set("amount", ""); set("why", ""); });
            }

    private void groupForm(GuiGraphics g, int x, int yy, int lw, JsonArray gs) {
        JsonObject sel = gs.get(0).getAsJsonObject();
        for (JsonElement e : gs) if (str(e.getAsJsonObject(), "id").equals(treasury)) sel = e.getAsJsonObject();
        final JsonObject s = sel;
        boolean can = ChipData.bool(s, "out");
        row(g, x, yy, lw, 26, 0xFF000000 | (int) lng(s, "color"), false);
        String cv = money(lng(s, "caisse")) + " " + sym();
        text(g, trim(str(s, "n"), lw - 24 - font.width(cv)), x + 9, yy + 4, TXT);
        small(g, can ? "Caisse du groupe · dépôt et retrait" : "Caisse du groupe · dépôt seulement", x + 9, yy + 15, MUTED);
        text(g, cv, x + lw - 8 - font.width(cv), yy + 8, GREEN);
        yy += 31;
        input(g, "amount", x, yy, lw, "Montant", 10, null);
        yy += 18;
        for (int k = 0; k < (can ? 2 : 1); k++) {
            boolean out = k == 1;
            int bw = can ? lw / 2 - 2 : lw;
            btn(g, x + k * (lw / 2 + 2), yy, bw, out ? "Retirer vers mon compte" : "Déposer dans la caisse", typed("amount") <= 0 ? FAINT : out ? AMB : GREEN, () -> {
                if (typed("amount") <= 0) { ClientChip.toast("Indiquez un montant.", false); return; }
                JsonObject a = act("bank.group"); a.addProperty("id", str(s, "id")); a.addProperty("a", val("amount")); a.addProperty("out", out); ClientChip.send(a); set("amount", ""); });
        }
    }

    /* ============================================================ store */

    private static int storeTab;

    private void store(GuiGraphics g, int x, int y, int w, int h, int top) {
        JsonObject d = ClientChip.app("store");
        if (!d.has("bal")) { small(g, "Connexion au Store…", x, y, MUTED); return; }
        String bal = money(lng(d, "bal")) + " " + sym();
        text(g, bal, x + w - font.width(bal), top + 3, GREEN);
        JsonArray shops = ChipData.arr(d, "shops");
        int n = shops.size() + 3, tx = x;
        storeTab = Math.max(0, Math.min(storeTab, n - 1));
        for (int i = 0; i < n; i++) {
            String s = i < shops.size() ? str(shops.get(i).getAsJsonObject(), "n") : i == shops.size() ? "Petites annonces" : i == shops.size() + 1 ? "Vendre" : "Mes colis" + (d.has("parcels") && !ChipData.arr(d, "parcels").isEmpty() ? " (" + ChipData.arr(d, "parcels").size() + ")" : "");
            int tw = Math.min(130, smallWidth(s) + 16);
            boolean sel = i == storeTab, hot = over(tx, y, tw, 15);
            Gfx.roundRect(g, tx, y, tw, 15, 7, sel ? al(CY, 0x80) : hot ? 0x48BFE4EC : 0x20BFE4EC, sel ? al(CY, 0x58) : hot ? 0x38BFE4EC : 0x18BFE4EC);
            small(g, trimSmall(s, tw - 12), tx + 8, y + 5, sel ? 0xFFFFFFFF : MUTED);
            final int k = i;
            hits.add(new Hit(tx, y, tw, 15, () -> { storeTab = k; pixels = 0; confirm = ""; }));
            tx += tw + 5;
        }
        y += 21; h -= 21;
        if (storeTab == shops.size() + 1) { sell(g, x, y, w, h, d); return; }
        if (storeTab == shops.size() + 2) { parcels(g, x, y, w, h, d); return; }
        boolean ads = storeTab == shops.size();
        JsonArray items = ads ? ChipData.arr(d, "ads") : ChipData.arr(shops.get(storeTab).getAsJsonObject(), "items");
        if (items.isEmpty()) { empty(g, x, y, w, h, Icon.STORE, ads ? "Aucune annonce. Prenez un objet en main et ouvrez « Vendre »." : "Rien en rayon."); return; }
        int cols = 3, gap = 6, cw = (w - gap * (cols - 1)) / cols, ch = ads ? 58 : 46;
        beginClip(g, x, y, w, h);
        for (int i = 0; i < items.size(); i++) {
            JsonObject o = items.get(i).getAsJsonObject();
            int cx = x + i % cols * (cw + gap), cy = Math.round(y - pixels + i / cols * (ch + gap));
            if (cy + ch < y || cy > y + h) continue;
            Gfx.roundRect(g, cx, cy, cw, ch, 6, 0x28BFE4EC, 0x16BFE4EC);
            Gfx.roundStroke(g, cx, cy, cw, ch, 6, hair(), 0x38BFE4EC);
            ItemStack st = stack(o);
            slot(g, st, cx + 6, cy + 6);
            text(g, trim(label(o, st), cw - 40), cx + 34, cy + 6, TXT);
            long price = lng(o, "price");
            boolean mine = ChipData.bool(o, "mine"), poor = !mine && price > lng(d, "bal"), out = o.has("left") && lng(o, "left") == 0;
            String p = money(price) + " " + sym();
            text(g, p, cx + 34, cy + 17, poor ? RED : GREEN);
            if (ads) small(g, trimSmall(str(o, "by") + (str(o, "x").isEmpty() ? "" : " · " + str(o, "x")), cw - 12), cx + 6, cy + 32, MUTED);
            else if (lng(o, "left") > 0) { String s = "reste " + lng(o, "left"); small(g, s, cx + cw - 6 - smallWidth(s), cy + 19, FAINT); }
            String id = ads ? str(o, "id") : str(o, "k"), key = "buy" + id;
            btn(g, cx + 6, cy + ch - 17, cw - 12, out ? "Épuisé" : mine ? ChipData.bool(o, "coming") ? "Drone en route · annuler" : "Retirer l'annonce" : confirm.equals(key) ? "Confirmer l'achat" : "Acheter", out || poor ? FAINT : mine ? AMB : confirm.equals(key) ? GREEN : CY, () -> {
                if (out) return;
                if (poor) { ClientChip.toast("Solde insuffisant.", false); return; }
                if (!mine && !confirm.equals(key)) { confirm = key; return; }
                confirm = "";
                JsonObject a = act(ads ? "shop.ad" : "shop.buy"); a.addProperty(ads ? "id" : "k", id); if (ads) a.addProperty("price", price); ClientChip.send(a); });
        }
        endClip(g, x, y, w, h, (items.size() + cols - 1) / cols * (ch + gap));
    }

    static ItemStack stack(JsonObject o) {
        ResourceLocation r = ResourceLocation.tryParse(str(o, "item"));
        return r == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(r), (int) Math.max(1, lng(o, "count")));
    }
    static String label(JsonObject o, ItemStack s) { return str(o, "label").isEmpty() ? s.getHoverName().getString() : str(o, "label"); }

    static void slot(GuiGraphics g, ItemStack s, int x, int y) {
        Gfx.roundRect(g, x, y, 22, 22, 4, 0x70060B0F, 0x70060B0F);
        g.flush();
        g.renderItem(s, x + 3, y + 3);
        g.renderItemDecorations(font(), s, x + 3, y + 3);
    }

    private static String sellAs = "";

    /** Colis commandés : où ils en sont, et le chemin vers le point relais. */
    private void parcels(GuiGraphics g, int x, int y, int w, int h, JsonObject d) {
        JsonArray l = ChipData.arr(d, "parcels");
        boolean hand = !d.has("hand_over") || ChipData.bool(d, "hand_over"); int bw = Math.min(104, (w - 6) / 3);
        for (int k = 0; k < 2; k++) { boolean on = (k == 0) == hand, main = k == 0; btn(g, x + k * (bw + 3), y, bw, main ? "En main propre" : "Point relais", on ? AMB : FAINT, () -> { if (on) return; JsonObject a = act("parcel.mode"); a.addProperty("on", main); ClientChip.send(a); }); }
        int tx = x + 2 * (bw + 3) + 6, tw = w - (tx - x);
        if (hand) small(g, trimSmall(smallWidth("Un drone vous rejoint, où que vous soyez à bord.") <= tw ? "Un drone vous rejoint, où que vous soyez à bord." : "Un drone vous rejoint.", tw), tx, y + 5, FAINT);
        else btn(g, tx - 6, y, Math.min(tw + 6, 170), tw < 130 ? "GPS" : "GPS vers le point relais", CY, () -> { JsonObject a = act("gps"); a.addProperty("relay", true); ClientChip.send(a); ClientChip.overlay = true; go(App.GPS); });
        y += 21; h -= 21;
        if (l.isEmpty()) { empty(g, x, y, w, h, Icon.PARCEL, "Aucun colis en attente."); return; }
        beginClip(g, x, y, w, h);
        float yy = y - pixels, y0 = yy;
        for (JsonElement e : l) {
            JsonObject o = e.getAsJsonObject();
            int Y = Math.round(yy);
            boolean ready = ChipData.bool(o, "ready");
            row(g, x, Y, w, 28, ready ? GREEN : CY, false);
            ItemStack st = stack(o);
            slot(g, st, x + 7, Y + 3);
            text(g, trim(label(o, st), w - 170), x + 36, Y + 5, TXT);
            small(g, trimSmall(str(o, "from"), w - 170), x + 36, Y + 17, FAINT);
            long left = Math.max(0, (lng(o, "eta") - System.currentTimeMillis()) / 1000);
            String a = ready ? "À retirer" : left > 0 ? "En route · " + left + " s" : "En route", b = str(o, "pt");
            small(g, a, x + w - 28 - smallWidth(a), Y + 7, ready ? GREEN : CY); small(g, b, x + w - 28 - smallWidth(b), Y + 17, MUTED);
            icon(g, ready ? Icon.PARCEL : Icon.DRONE, x + w - 22, Y + 7, 14, ready ? GREEN : CY);
            yy += 31;
        }
        endClip(g, x, y, w, h, yy - y0);
    }

    private void sell(GuiGraphics g, int x, int y, int w, int h, JsonObject d) {
        JsonObject o = ChipData.obj(d, "hand");
        if (o == null) { empty(g, x, y, w, h, Icon.STORE, "Prenez en main l'objet à vendre, puis rouvrez la puce."); return; }
        ItemStack st = stack(o);
        int bw = Math.min(300, w), bx = x + (w - bw) / 2;
        Gfx.roundRect(g, bx, y, bw, 138, 8, 0x28BFE4EC, 0x16BFE4EC);
        slot(g, st, bx + 12, y + 12);
        text(g, trim(label(o, st), bw - 60), bx + 42, y + 13, TXT);
        small(g, "Toute la pile en main : " + lng(o, "count") + (o.has("wear") ? " · état " + lng(o, "wear") + " %" : ""), bx + 42, y + 26, MUTED);
        input(g, "price", bx + 12, y + 44, 90, "Prix", 10, null);
        input(g, "note", bx + 106, y + 44, bw - 118, "Description (facultatif)", 80, null);
        JsonArray gs = ChipData.arr(d, "groups");
        List<String[]> as = new ArrayList<>();
        as.add(new String[]{"", "Mon compte"});
        for (JsonElement e : gs) as.add(new String[]{str(e.getAsJsonObject(), "id"), str(e.getAsJsonObject(), "n")});
        int k = 0;
        for (int i = 0; i < as.size(); i++) if (as.get(i)[0].equals(sellAs)) k = i;
        final int next = (k + 1) % as.size();
        small(g, "L'argent ira à :", bx + 12, y + 69, MUTED);
        btn(g, bx + 106, y + 65, bw - 118, as.get(k)[1] + (as.size() > 1 ? "  ›" : ""), CY, () -> sellAs = as.get(next)[0]);
        final String group = as.get(k)[0];
        small(g, "Un drone vient chercher l'objet où que vous soyez. Annonce retirable à tout moment.", bx + 12, y + 90, FAINT);
        btn(g, bx + 12, y + 108, bw - 24, "Publier l'annonce", typed("price") > 0 ? GREEN : FAINT, () -> {
            JsonObject a = act("shop.sell"); a.addProperty("a", val("price")); a.addProperty("x", val("note")); a.addProperty("group", group); ClientChip.send(a); set("price", ""); set("note", ""); storeTab--; });
    }

    /* ============================================================ calculette */

    private String shown = "0", op = "";
    private double left;
    private boolean fresh = true;

    private void calc(GuiGraphics g, int x, int y, int w, int h) {
        String[][] k = {{"C", "±", "%", "÷"}, {"7", "8", "9", "×"}, {"4", "5", "6", "−"}, {"1", "2", "3", "+"}, {"0", ",", "⌫", "="}};
        int bw = 48, bh = Math.min(30, (h - 46) / 5 - 4), tw = bw * 4 + 12, bx = x + (w - tw) / 2;
        Gfx.roundRect(g, bx, y, tw, 36, 6, 0x90060B0F, 0x90060B0F);
        small(g, op.isEmpty() ? "" : num(left) + " " + op, bx + 9, y + 5, FAINT);
        float sc = Math.min(1.9f, (tw - 18) / Math.max(1, boldWidth(shown, 1)));
        bold(g, shown, bx + tw - 9 - boldWidth(shown, sc), y + 25 - 7 * sc / 1.4f, sc, TXT);
        for (int r = 0; r < 5; r++) for (int c = 0; c < 4; c++) {
            String s = k[r][c];
            int kx = bx + c * (bw + 4), ky = y + 42 + r * (bh + 4);
            boolean hot = over(kx, ky, bw, bh), eq = c == 3, fn = r == 0 && c < 3;
            int base = eq ? CY : fn ? 0xFFBFD0D8 : 0xFFBFE4EC;
            Gfx.roundRect(g, kx, ky, bw, bh, 6, al(base, (eq ? 0x60 : fn ? 0x40 : 0x24) + (hot ? 0x30 : 0)), al(base, (eq ? 0x40 : fn ? 0x28 : 0x16) + (hot ? 0x28 : 0)));
            if (s.equals("⌫")) icon(g, Icon.BACK, kx + bw / 2f - 6, ky + bh / 2f - 6, 12, TXT);
            else bold(g, s, kx + (bw - boldWidth(s, 1.3f)) / 2, ky + bh / 2f - 5, 1.3f, TXT);
            hits.add(new Hit(kx, ky, bw, bh, () -> press(s)));
        }
    }

    private static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "Erreur";
        String s = new java.math.BigDecimal(v).round(new java.math.MathContext(11)).stripTrailingZeros().toPlainString();
        return (s.length() > 16 ? String.format(java.util.Locale.ROOT, "%.6e", v) : s).replace('.', ',');
    }
    private double cur() { try { return Double.parseDouble(shown.replace(',', '.')); } catch (NumberFormatException e) { return 0; } }

    private void press(String s) {
        switch (s) {
            case "C" -> { shown = "0"; op = ""; left = 0; fresh = true; }
            case "±" -> shown = num(-cur());
            case "%" -> { shown = num(op.equals("+") || op.equals("−") ? left * cur() / 100 : cur() / 100); fresh = true; }
            case "⌫" -> { shown = fresh || shown.length() <= 1 ? "0" : shown.substring(0, shown.length() - 1); if (shown.equals("-")) shown = "0"; }
            case "+", "−", "×", "÷", "=" -> {
                if (!op.isEmpty() && !(fresh && !s.equals("="))) {
                    double b = cur();
                    left = switch (op) { case "+" -> left + b; case "−" -> left - b; case "×" -> left * b; default -> left / b; };
                    shown = num(left);
                } else left = cur();
                op = s.equals("=") ? "" : s; fresh = true;
            }
            default -> {
                if (fresh) { shown = s.equals(",") ? "0," : s; fresh = false; }
                else if (shown.length() < 14 && !(s.equals(",") && shown.contains(","))) shown = shown.equals("0") && !s.equals(",") ? s : shown + s;
            }
        }
    }

    /* ============================================================ réglages */

    private void settings(GuiGraphics g, int x, int y, int w, int h) {
        int cw = (w - 14) / 2, rx = x + cw + 14;
        // photo de profil, au bas de la colonne de droite
        String me = str(ClientChip.me(), "n"), face = ClientChip.face(me);
        int fy = y + 18 + ChipPrefs.WIDGETS.length * 19;
        caps(g, "Photo de profil", rx, fy, CY);
        avatar(g, me, rx, fy + 12, 34, false);
        btn(g, rx + 42, fy + 14, cw - 42, face.isEmpty() ? "Choisir dans la galerie" : "Changer", CY, () -> { shareTo = "profil"; go(App.GALLERY); });
        btn(g, rx + 42, fy + 31, cw - 42, face.isEmpty() ? "Se prendre en photo" : "Retirer", face.isEmpty() ? CY : MUTED, () -> { if (face.isEmpty()) { shareTo = "profil"; go(App.PHOTO); } else ClientChip.send("face.clear"); });
        caps(g, "Couleur d'accent", x, y + 1, CY);
        for (int i = 0; i < ChipPrefs.ACCENTS.length; i++) {
            int c = 0xFF000000 | ChipPrefs.ACCENTS[i], bx = x + i * 26;
            Gfx.roundRect(g, bx + 2, y + 14, 16, 16, 8, c, Gfx.mix(c, 0xFF05080A, 0.35f));
            if (i == ChipPrefs.accent) Gfx.roundStroke(g, bx, y + 12, 20, 20, 10, hair() * 1.6f, 0xFFFFFFFF);
            final int k = i;
            hits.add(new Hit(bx, y + 12, 22, 20, () -> { ChipPrefs.accent = k; ChipPrefs.save(); }));
        }
        caps(g, "Fond", x, y + 42, CY);
        int ww = (cw - 16) / 5;
        for (int i = 0; i < ChipPrefs.WALLS.length; i++) {
            int bx = x + i * (ww + 4);
            Gfx.roundRect(g, bx, y + 54, ww, 34, 5, ChipPrefs.WALLS[i][0] | 0xFF000000, ChipPrefs.WALLS[i][1] | 0xFF000000);
            Gfx.roundStroke(g, bx, y + 54, ww, 34, 5, hair() * (i == ChipPrefs.wall ? 2 : 1), i == ChipPrefs.wall ? 0xFFFFFFFF : 0x50BFE4EC);
            String s = trimSmall(ChipPrefs.WALL_NAMES[i], ww + 3);
            small(g, s, bx + (ww - smallWidth(s)) / 2, y + 92, i == ChipPrefs.wall ? TXT : MUTED);
            final int k = i;
            hits.add(new Hit(bx, y + 54, ww, 46, () -> { ChipPrefs.wall = k; ChipPrefs.save(); }));
        }
        toggle(g, x, y + 112, cw, "Ne pas déranger", ChipPrefs.dnd, () -> { ChipPrefs.dnd = !ChipPrefs.dnd; ChipPrefs.save(); ClientChip.sendDnd(); });
        small(g, "Messages et appels arrivent sans sonner.", x + 7, y + 131, FAINT);
        toggle(g, x, y + 144, cw, "Surimpression [" + key(ClientChip.OVERLAY_KEY) + "]", ClientChip.overlay, () -> ClientChip.overlay = !ClientChip.overlay);
        small(g, "Horloge, alertes, appels et GPS affichés en jeu.", x + 7, y + 163, FAINT);
        caps(g, "Widgets de l'accueil", rx, y + 1, CY);
        for (int i = 0; i < ChipPrefs.WIDGETS.length; i++) {
            String k = ChipPrefs.WIDGETS[i];
            toggle(g, rx, y + 13 + i * 19, cw, ChipPrefs.WIDGET_NAMES[i], !ChipPrefs.hidden.contains(k), () -> { if (!ChipPrefs.hidden.remove(k)) ChipPrefs.hidden.add(k); ChipPrefs.save(); });
        }
    }

    /* ============================================================ entrées */
    @Override
    protected boolean clicked(double x, double y) {
        if (app == App.GPS && x >= vx && x < vx + vw && y >= vy && y < vy + vh) { dragging = true; return true; }
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int b) { dragging = false; return super.mouseReleased(x, y, b); }

    @Override
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        if (dragging) { viewYaw -= (float) dx * 0.8f; viewPitch = Math.max(5, Math.min(89, viewPitch + (float) dy * 0.6f)); return true; }
        return super.mouseDragged(x, y, b, dx, dy);
    }

    @Override protected boolean upward() { return app == App.MSG; }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (app == App.GPS && x >= vx && x < vx + vw && y >= vy && y < vy + vh) { viewZoom = Math.max(0.4f, Math.min(5f, viewZoom * (sy > 0 ? 1.15f : 1 / 1.15f))); return true; }
        return super.mouseScrolled(x, y, sx, sy);
    }

    @Override protected void back() { if (photo != null) photo = null; else if (compose) compose = false; else if (picking) picking = false; else if (ticket) ticket = false; else if (app != App.HOME) go(App.HOME); else onClose(); }
    @Override protected boolean closes(int key, int scan) { return ClientChip.MENU_KEY.matches(key, scan); }

    @Override
    public boolean charTyped(char c, int mods) {
        if (app == App.CALC) {
            String s = switch (c) { case '*' -> "×"; case '/' -> "÷"; case '-' -> "−"; case '.' -> ","; default -> String.valueOf(c); };
            if ("0123456789,+−×÷=%".contains(s)) { press(s); return true; }
        }
        return super.charTyped(c, mods);
    }
}
