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
public class ChipScreen extends Screen {
    public enum App {
        HOME("Accueil", Icon.CHIP, 0), CALLS("Appels", Icon.PHONE, 0x3FBF77), MSG("Messages", Icon.MSG, 0x3E8EF0), CONTACTS("Contacts", Icon.USER, 0x8A97A6), GPS("GPS", Icon.PIN, 0xE0564E),
        CHANNELS("Canaux", Icon.CHAT, 0x2FA7A0), ALERTS("Alertes", Icon.ALERT, 0xD9822B), FEED("Fil", Icon.FEED, 0x7A5CD0), PHOTO("Photo", Icon.PHOTO, 0x5A6672), GALLERY("Galerie", Icon.GALLERY, 0xC9568E),
        MUSIC("Musique", Icon.MUSIC, 0xD8455F), BANK("Banque", Icon.BANK, 0x2E9E6B), STORE("Store", Icon.STORE, 0x3569C9), CALC("Calculette", Icon.CALC, 0x6E7B3A), CAMS("Caméras", Icon.CAM, 0x8A3A3A), SETTINGS("Réglages", Icon.GEAR, 0x4B5661);
        final String label; final Icon icon; final int color;
        App(String l, Icon i, int c) { label = l; icon = i; color = c; }
    }

    private record Hit(int x, int y, int w, int h, Runnable run) {}

    private static App app = App.HOME;
    private static String with = "";
    private static float viewYaw = 30, viewPitch = 55, viewZoom = 1;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, EditBox> boxes = new LinkedHashMap<>();
    private final Map<String, String> saved = new HashMap<>();
    private Runnable enter;
    private String transferFor;
    private int scroll, px, py, pw, ph, mx, my;
    private float pixels, content;   // défilement au pixel des listes riches
    private boolean dragging;
    private int vx, vy, vw, vh;   // zone de la vue 3D (GPS)
    private boolean demo;

    public ChipScreen() { this(app == App.PHOTO ? App.HOME : app); }
    public ChipScreen(App a) { super(Component.literal("Puce")); app = a; }

    /** Pour l'auto-test : données fournies, rien n'est demandé au serveur. */
    public static ChipScreen forTest(App a, JsonObject state, String key, JsonObject data, String conv) {
        ClientChip.data = state;
        if (key != null) ClientChip.apps.put(key, data);
        with = conv == null ? "" : conv;
        ChipScreen s = new ChipScreen(a);
        s.demo = true;
        return s;
    }

    /** Auto-test : 0 ouvre le viseur, 1 prend la photo, 2 le ferme, 3 compte la galerie, 4 et 5 montrent et cachent la surimpression. */
    public static int testPhoto(int k) {
        switch (k) { case 0 -> ChipPhotos.start(); case 1 -> ChipPhotos.snapNow(); case 2 -> ChipPhotos.stop(false); case 4 -> ClientChip.overlay = true; case 5 -> ClientChip.overlay = false; default -> {} }
        return ChipPhotos.gallery().size();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        font = font();
        pw = Math.min(520, width - 16); ph = Math.min(300, height - 16);
        px = (width - pw) / 2; py = (height - ph) / 2;
        boxes.forEach((k, b) -> saved.put(k, b.getValue()));
        boxes.clear();
        subscribe();
    }

    /** Dit au serveur quelle appli est ouverte (il n'envoie que celle-là). */
    private void subscribe() {
        if (demo) return;
        String k = switch (app) { case BANK -> "bank"; case STORE -> "store"; case MSG -> "msg"; case FEED -> "feed"; default -> ""; };
        JsonObject a = act("app.open");
        a.addProperty("app", k); a.addProperty("with", app == App.MSG ? with : "");
        ClientChip.send(a);
    }

    private void go(App t) {
        if (t == App.PHOTO) { onClose(); ChipPhotos.start(); return; }
        String tf = transferFor;
        app = t; scroll = 0; pixels = 0; confirm = ""; transferFor = t == App.CONTACTS ? tf : null;
        photo = null;
        for (EditBox b : boxes.values()) removeWidget(b);
        boxes.clear(); saved.clear(); setFocused(null);
        subscribe();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fillGradient(0, 0, width, height, 0x28000000, 0x60000000); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        mx = mouseX; my = mouseY;
        hits.clear();
        enter = null;
        renderBackground(g, mouseX, mouseY, pt);
        for (EditBox b : boxes.values()) b.visible = false;
        int[] wall = ChipPrefs.WALLS[ChipPrefs.wall];
        Gfx.glow(g, px, py, pw, ph, 9, al(CY, 0x26), 9);
        Gfx.roundRect(g, px, py, pw, ph, 9, wall[0], wall[1]);
        Gfx.roundStroke(g, px, py, pw, ph, 9, hair(), al(CY, 0x90));
        status(g);
        int cx = px + 14, cw = pw - 28, cy = py + 24, ch = ph - 36;
        if (!ChipData.bool(ClientChip.data, "chip")) empty(g, cx, cy, cw, ch, Icon.CHIP, "Aucune puce valide sur vous : interface indisponible.");
        else if (app == App.HOME) home(g, cx, cy, cw, ch);
        else {
            icon(g, Icon.BACK, cx - 2f, cy + 1f, 12, MUTED);
            icon(g, app.icon, cx + 13f, cy, 13, CY);
            bold(g, app.label, cx + 30, cy + 1.5f, 1.15f, TXT);
            hits.add(new Hit(cx - 4, cy - 2, 40 + Math.round(boldWidth(app.label, 1.15f)), 17, () -> go(App.HOME)));
            int top = cy;
            cy += 20; ch -= 20;
            switch (app) {
                case CALLS -> calls(g, cx, cy, cw, ch);
                case CONTACTS -> contacts(g, cx, cy, cw, ch);
                case GPS -> gps(g, cx, cy, cw, ch, pt);
                case CHANNELS -> channels(g, cx, cy, cw, ch);
                case ALERTS -> alerts(g, cx, cy, cw, ch);
                case CAMS -> cams(g, cx, cy, cw, ch);
                case MSG -> messages(g, cx, cy, cw, ch);
                case FEED -> feed(g, cx, cy, cw, ch);
                case GALLERY -> gallery(g, cx, cy, cw, ch, top);
                case MUSIC -> music(g, cx, cy, cw, ch);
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
        for (EditBox b : boxes.values()) if (b.visible) b.render(g, mouseX, mouseY, pt);
        long age = System.currentTimeMillis() - ClientChip.toastAt;
        if (age < 3200 && !ClientChip.toast.isEmpty()) {
            int c = ClientChip.toastOk ? GREEN : RED, tw = font.width(ClientChip.toast) + 24, tx = px + (pw - tw) / 2, ty = py + ph - 32;
            g.flush();
            g.pose().pushPose(); g.pose().translate(0, 0, 200);
            Gfx.roundRect(g, tx, ty, tw, 17, 8, 0xF0101C22, 0xF0090F14); Gfx.roundStroke(g, tx, ty, tw, 17, 8, hair(), c);
            dot(g, tx + 9, ty + 7, c); text(g, ClientChip.toast, tx + 17, ty + 4, TXT);
            g.pose().popPose();
        }
    }

    @Override public void tick() { super.tick(); ChipCams.tick(app == App.CAMS); }
    @Override public void removed() {
        super.removed(); ChipCams.tick(false);
        if (!demo) { JsonObject a = act("app.open"); a.addProperty("app", ""); a.addProperty("with", ""); if (minecraft.getConnection() != null) ClientChip.send(a); }
    }

    /* ============================================================ outils */

    private static JsonObject act(String op) { JsonObject a = new JsonObject(); a.addProperty("op", op); return a; }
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

    private void btn(GuiGraphics g, int x, int y, int w, String label, int color, Runnable r) {
        button(g, x, y, w, 14, label, color, mx, my, inClip(my));
        hit(x, y, w, 14, r);
    }

    private boolean over(int x, int y, int w, int h) { return inClip(my) && mx >= x && mx < x + w && my >= y && my < y + h; }
    private int clip0 = Integer.MIN_VALUE, clip1 = Integer.MAX_VALUE;
    private boolean inClip(double y) { return y >= clip0 && y < clip1; }
    /** Zone cliquable, réduite à la partie visible d'une liste qui défile. */
    private void hit(int x, int y, int w, int h, Runnable r) {
        int a = Math.max(y, clip0), b = Math.min(y + h, clip1);
        if (b > a) hits.add(new Hit(x, a, w, b - a, r));
    }

    private void beginClip(GuiGraphics g, int x, int y, int w, int h) { g.flush(); g.enableScissor(x - 2, y, x + w + 4, y + h); clip0 = y; clip1 = y + h; }

    /** Ferme la zone qui défile ; {@code used} : hauteur totale dessinée. */
    private void endClip(GuiGraphics g, int x, int y, int w, int h, float used) {
        g.flush(); g.disableScissor(); clip0 = Integer.MIN_VALUE; clip1 = Integer.MAX_VALUE;
        content = Math.max(0, used - h);
        pixels = Math.max(0, Math.min(pixels, content));
        if (content > 0) {
            float bh = Math.max(16, h * h / used), by = y + (h - bh) * pixels / content;
            Gfx.roundRect(g, x + w + 4, by, 2, bh, 1, 0x80BFE4EC, 0x80BFE4EC);
        }
    }

    private void header(GuiGraphics g, int x, int y, Icon i, String title, int color) {
        icon(g, i, x, y, color);
        caps(g, title, x + 12, y + 1, color);
    }

    private static void empty(GuiGraphics g, int x, int y, int w, int h, Icon i, String s) {
        icon(g, i, x + w / 2f - 13, y + h / 2f - 26, 26, 0x90A8CCD6);
        int yy = y + h / 2 + 6;
        for (FormattedCharSequence l : wrap(s, Math.min(w - 20, 300))) { g.drawString(font(), l, x + (w - font().width(l)) / 2, yy, MUTED, false); yy += 11; }
    }

    /** Champ de saisie de la vue courante (créé à la première apparition, une ligne de 14). */
    private void input(GuiGraphics g, String key, int x, int y, int w, String hint, int max, Runnable onEnter) {
        EditBox b = boxes.get(key);
        if (b == null) {
            b = new EditBox(font, 0, 0, w, 10, Component.literal(hint));
            b.setBordered(false); b.setMaxLength(max); b.setTextColor(TXT);
            b.setHint(Component.literal(hint).withColor(FAINT));
            b.setValue(saved.getOrDefault(key, ""));
            boxes.put(key, b);
            addWidget(b);
        }
        b.visible = true;
        b.setX(x + 6); b.setY(y + 3); b.setWidth(w - 10);
        Gfx.roundRect(g, x, y, w, 14, 4, 0x90060B0F, 0x90060B0F);
        Gfx.roundStroke(g, x, y, w, 14, 4, hair(), b.isFocused() ? CY : 0x50BFE4EC);
        if (b.isFocused()) enter = onEnter;
    }
    private String val(String key) { EditBox b = boxes.get(key); return b == null ? "" : b.getValue(); }
    private void set(String key, String v) { EditBox b = boxes.get(key); if (b != null) b.setValue(v); }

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
            case BANK -> (int) lng(ClientChip.data, "bills");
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
        App a = switch (k) { case 1 -> App.BANK; case 2 -> App.MSG; case 3 -> App.GPS; case 4 -> App.ALERTS; case 5 -> App.FEED; default -> App.MUSIC; };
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
            default -> {
                var l = ChipMusic.songs();
                boolean on = ChipMusic.on() && ChipMusic.current < l.size();
                text(g, trim(on ? ChipMusic.title(l.get(ChipMusic.current)) : "En pause", iw), ix, ty, on ? TXT : MUTED);
                if (two) bar(g, ix, ty + 15, iw, 2, on ? ChipMusic.elapsed() / l.get(ChipMusic.current).lengthInSeconds() : 0, CY);
            }
        }
    }

    /* ------------------------------------------------------------ caméras détournées */
    private void cams(GuiGraphics g, int x, int y, int w, int h) {
        if (ChipCams.CAMS.isEmpty()) { text(g, "Aucun flux. Boîtier d'intrusion sur une caméra.", x, y + 16, MUTED); return; }
        int lw = 110, ly = y;
        for (ChipCams.Cam c : ChipCams.CAMS) {
            boolean sel = c.id().equals(ChipCams.selected), hov = mx >= x && mx < x + lw && my >= ly && my < ly + 14;
            if (sel || hov) row(g, x, ly, lw, 14, sel ? CY : 0, hov);
            dot(g, x + 6, ly + 6, c.ok() ? GREEN : RED);
            text(g, trim(c.name(), lw - 18), x + 12, ly + 3, sel ? TXT : MUTED);
            hits.add(new Hit(x, ly, lw, 14, () -> ChipCams.selected = c.id()));
            ly += 16;
            if (ly > y + h - 20) break;
        }
        int vx0 = x + lw + 8, vw0 = w - lw - 8, vh0 = Math.min(h - 40, vw0 * 54 / 96);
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
        int rows = Math.max(1, (h - 10) / 20);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, cs.size() - rows)));
        for (int i = scroll; i < Math.min(cs.size(), scroll + rows); i++) {
            JsonObject c = cs.get(i).getAsJsonObject();
            String id = ChipData.str(c, "id", ""), n = ChipData.str(c, "n", "");
            boolean on = ChipData.bool(c, "on");
            row(g, x, y, w, 18, 0, false);
            dot(g, x + 6, y + 8, on ? GREEN : FAINT);
            text(g, trim(n, w - 270), x + 14, y + 5, on ? TXT : MUTED);
            small(g, on ? "en ligne" : "hors réseau", x + w - 252, y + 6, on ? GREEN : FAINT);
            if (on && transferFor != null) {
                final String call = transferFor;
                btn(g, x + w - 82, y + 2, 78, "Transférer", AMB, () -> { JsonObject a = act("transfer"); a.addProperty("id", Integer.parseInt(call)); a.addProperty("to", id); ClientChip.send(a); transferFor = null; go(App.CALLS); });
            } else if (on) {
                btn(g, x + w - 132, y + 2, 62, "Appeler", GREEN, () -> { JsonObject a = act("call"); a.addProperty("to", id); ClientChip.send(a); go(App.CALLS); });
                btn(g, x + w - 66, y + 2, 62, "GPS", CY, () -> { JsonObject a = act("gps"); a.addProperty("person", id); a.addProperty("label", n); ClientChip.send(a); ClientChip.overlay = true; go(App.GPS); });
            }
            if (transferFor == null) btn(g, x + w - 198, y + 2, 62, "Message", CY, () -> { with = id; go(App.MSG); });
            y += 20;
        }
        if (cs.size() > rows) small(g, (scroll + 1) + "–" + Math.min(cs.size(), scroll + rows) + " / " + cs.size() + " · molette pour défiler", x, py + ph - 14, FAINT);
    }

    /* ------------------------------------------------------------ GPS */
    private void gps(GuiGraphics g, int x, int y, int w, int h, float pt) {
        int lw = Math.min(170, w / 3);
        input(g, "gps", x, y, lw, "Chercher une pièce…", 60, null);
        int ly = y + 20;
        List<JsonObject> rooms = new ArrayList<>();
        String q = val("gps").toLowerCase();
        for (JsonElement e : Ship3D.rooms) {
            JsonObject r = e.getAsJsonObject();
            if (q.isEmpty() || (ChipData.str(r, "n", "") + " " + ChipData.str(r, "d", "")).toLowerCase().contains(q)) rooms.add(r);
        }
        int rows = Math.max(1, (y + h - ly) / 20);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rooms.size() - rows)));
        if (rooms.isEmpty()) small(g, "Aucune pièce nommée.", x, ly, FAINT);
        for (int i = scroll; i < Math.min(rooms.size(), scroll + rows); i++) {
            JsonObject r = rooms.get(i);
            String id = ChipData.str(r, "id", ""), n = ChipData.str(r, "n", "");
            boolean hover = mx >= x && mx < x + lw && my >= ly && my < ly + 18, cur = n.equals(ClientChip.gpsTarget);
            row(g, x, ly, lw, 18, cur ? AMB : 0, hover);
            text(g, trim(n, lw - 8), x + 5, ly + 1, cur ? AMB : TXT);
            small(g, trim(ChipData.str(r, "d", ""), Math.round((lw - 8) / 0.8f)), x + 5, ly + 11, FAINT);
            hits.add(new Hit(x, ly, lw, 18, () -> { JsonObject a = act("gps"); a.addProperty("room", id); ClientChip.send(a); ClientChip.overlay = true; }));
            ly += 20;
        }
        // vue 3D
        vx = x + lw + 8; vy = y; vw = w - lw - 8; vh = h - 22;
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
    private void channels(GuiGraphics g, int x, int y, int w, int h) {
        boolean crew = ChipData.bool(ClientChip.me(), "crew");
        int cw = crew ? (w - 8) / 2 : w;
        channel(g, x, y, cw, h, "Canal général", "La passerelle publie, tout le monde lit", ClientChip.arr("general"));
        if (crew) channel(g, x + cw + 8, y, cw, h, "Canal de l'équipage", "Réservé à l'équipage", ClientChip.arr("crew"));
    }

    private void channel(GuiGraphics g, int x, int y, int w, int h, String title, String sub, JsonArray msgs) {
        header(g, x, y, Icon.CHAT, title, CY);
        small(g, sub, x, y + 15, FAINT);
        int ly = y + 26;
        if (msgs.isEmpty()) { small(g, "Aucun message.", x, ly, MUTED); return; }
        for (int i = msgs.size() - 1; i >= 0 && ly < y + h - 16; i--) {
            JsonObject m = msgs.get(i).getAsJsonObject();
            var lines = wrap(ChipData.str(m, "text", ""), w - 12);
            int hh = 15 + lines.size() * 10;
            row(g, x, ly, w, hh, 0, false);
            String from = ChipData.str(m, "from", "");
            int bx = x + 6 + badge(g, from, x + 6, ly + 3);
            small(g, from, bx, ly + 4, CY);
            int yy = ly + 14;
            for (FormattedCharSequence l : lines) { g.drawString(font, l, x + 6, yy, TXT, false); yy += 10; }
            ly += hh + 3;
        }
    }

    /* ------------------------------------------------------------ alertes */
    private void alerts(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray ms = ClientChip.arr("mob");
        if (ms.isEmpty()) empty(g, x, y, w, h - 30, Icon.BELL, "Aucune mobilisation en cours.");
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
        JsonObject me = ClientChip.me();
        if ("Colons".equals(ChipData.str(me, "grp", ""))) {
            boolean vol = ChipData.bool(me, "vol");
            int sy = py + ph - 26;
            small(g, "Les colons ne sont mobilisés que s'ils sont volontaires.", x, sy - 11, FAINT);
            btn(g, x, sy, 170, vol ? "Ne plus être volontaire" : "Me déclarer volontaire", vol ? AMB : CY, () -> { JsonObject a = act("vol"); a.addProperty("on", !vol); ClientChip.send(a); });
        }
    }

    /* ============================================================ messages */

    private void messages(GuiGraphics g, int x, int y, int w, int h) {
        JsonObject d = ClientChip.app("msg");
        JsonArray list = ChipData.arr(d, "list");
        if (list.isEmpty()) { empty(g, x, y, w, h, Icon.MSG, "Vos conversations avec les personnes qui se sont présentées à vous apparaîtront ici."); return; }
        List<JsonObject> l = new ArrayList<>();
        for (JsonElement e : list) l.add(e.getAsJsonObject());
        l.sort((a, b) -> Long.compare(lng(b, "t"), lng(a, "t")));
        int lw = 158, ly = y, rows = Math.max(1, h / 32);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, l.size() - rows)));
        String name = "";
        for (JsonObject c : l) if (str(c, "id").equals(with)) name = str(c, "n");
        for (int i = scroll; i < Math.min(l.size(), scroll + rows); i++) {
            JsonObject c = l.get(i);
            String id = str(c, "id"), n = str(c, "n");
            boolean sel = id.equals(with), hot = over(x, ly, lw, 29);
            if (sel || hot) row(g, x, ly, lw, 29, 0, sel || hot);
            avatar(g, n, x + 4, ly + 5, 19, ChipData.bool(c, "on"));
            int nw = (int) lng(c, "new");
            text(g, trim(n, lw - 62), x + 28, ly + 5, TXT);
            if (c.has("t")) { String t = ago(lng(c, "t")); small(g, t, x + lw - 5 - smallWidth(t), ly + 6, FAINT); }
            small(g, trimSmall(c.has("last") ? str(c, "last") : "Écrire un message", lw - 50), x + 28, ly + 17, nw > 0 ? TXT : MUTED);
            if (nw > 0) { Gfx.roundRect(g, x + lw - 16, ly + 16, 11, 10, 5, CY, CY); small(g, String.valueOf(Math.min(99, nw)), x + lw - 10 - smallWidth(String.valueOf(Math.min(99, nw))) / 2, ly + 18, 0xFF06181D); }
            hits.add(new Hit(x, ly, lw, 29, () -> { with = id; pixels = 0; set("msg", ""); subscribe(); }));
            ly += 32;
        }
        int cx = x + lw + 10, cw = w - lw - 10;
        Gfx.line(g, x + lw + 5, y, x + lw + 5, y + h, hair(), 0x30BFE4EC, 0x30BFE4EC);
        if (with.isEmpty() || name.isEmpty()) { empty(g, cx, y, cw, h, Icon.MSG, "Choisissez une conversation."); return; }
        bold(g, trim(name, cw - 80), cx, y + 1, 1f, TXT);
        final String to = with;
        btn(g, cx + cw - 62, y - 2, 62, "Appeler", GREEN, () -> { JsonObject a = act("call"); a.addProperty("to", to); ClientChip.send(a); go(App.CALLS); });
        JsonArray conv = to.equals(str(d, "with")) ? ChipData.arr(d, "conv") : new JsonArray();
        int top = y + 16, bh = h - 36;
        String mine = str(ClientChip.me(), "id");
        float used = 4;
        List<Object[]> bub = new ArrayList<>();
        for (JsonElement e : conv) {
            JsonObject m = e.getAsJsonObject();
            var lines = str(m, "x").isEmpty() ? List.<FormattedCharSequence>of() : wrap(str(m, "x"), cw - 90);
            int tw = 0; for (var q : lines) tw = Math.max(tw, font.width(q));
            boolean ph0 = m.has("p");
            int bw = Math.max(ph0 ? 132 : 0, tw + 14), hh = lines.size() * 10 + (lines.isEmpty() ? 2 : 6) + (ph0 ? 74 : 0);
            bub.add(new Object[]{m, lines, bw, hh});
            used += hh + 12;
        }
        beginClip(g, cx, top, cw, bh);
        float yy = top + Math.max(0, bh - used) - Math.max(0, used - bh) + pixels;   // le plus récent en bas, molette pour remonter
        for (Object[] b : bub) {
            JsonObject m = (JsonObject) b[0];
            @SuppressWarnings("unchecked") List<FormattedCharSequence> lines = (List<FormattedCharSequence>) b[1];
            int bw = (int) b[2], hh = (int) b[3];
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
        btn(g, cx, y + h - 14, 18, "", MUTED, () -> { shareTo = to; go(App.GALLERY); });
        icon(g, Icon.GALLERY, cx + 4f, y + h - 12f, 10, TXT);
        input(g, "msg", cx + 22, y + h - 14, cw - 90, "Message…", 240, send);
        btn(g, cx + cw - 64, y + h - 14, 64, "Envoyer", CY, send);
    }

    /** Initiales sur pastille colorée (couleur tirée du nom), point vert si en ligne. */
    private static void avatar(GuiGraphics g, String n, int x, int y, int s, boolean on) {
        int[] pal = {0x3E8EF0, 0x2E9E6B, 0xC9568E, 0xD9822B, 0x7A5CD0, 0x2FA7A0, 0xC0504A, 0x6E7B3A};
        int c = 0xFF000000 | pal[Math.floorMod(n.hashCode(), pal.length)];
        Gfx.roundRect(g, x, y, s, s, s / 2f, Gfx.mix(c, 0xFFFFFFFF, 0.1f), Gfx.mix(c, 0xFF05080A, 0.35f));
        StringBuilder i = new StringBuilder();
        for (String p : n.split("[ '-]+")) if (!p.isEmpty() && i.length() < 2 && Character.isLetterOrDigit(p.charAt(0))) i.append(Character.toUpperCase(p.charAt(0)));
        float k = s / 22f;
        bold(g, i.toString(), x + (s - boldWidth(i.toString(), k)) / 2, y + s / 2f - 4 * k, k, 0xFFFFFFFF);
        if (on) { Gfx.roundRect(g, x + s - 6, y + s - 6, 6, 6, 3, 0xFF0B1419, 0xFF0B1419); Gfx.roundRect(g, x + s - 5, y + s - 5, 4, 4, 2, GREEN, GREEN); }
    }

    /* ============================================================ fil */

    private void feed(GuiGraphics g, int x, int y, int w, int h) {
        Runnable post = () -> { if (val("post").isBlank()) return; JsonObject a = act("feed.post"); a.addProperty("x", val("post")); ClientChip.send(a); set("post", ""); pixels = 0; };
        input(g, "post", x, y, w - 154, "Quoi de neuf à bord ?", 240, post);
        btn(g, x + w - 150, y, 72, "Photo…", MUTED, () -> { shareTo = "feed"; go(App.GALLERY); });
        btn(g, x + w - 74, y, 74, "Publier", CY, post);
        int top = y + 20, bh = h - 20;
        JsonArray posts = ChipData.arr(ClientChip.app("feed"), "posts");
        if (posts.isEmpty()) { empty(g, x, top, w, bh, Icon.FEED, "Aucune publication pour l'instant."); return; }
        beginClip(g, x, top, w, bh);
        float yy = top - pixels;
        for (JsonElement e : posts) {
            JsonObject p = e.getAsJsonObject();
            boolean pic = p.has("p");
            int tx = x + 32, tw = w - 42 - (pic ? 156 : 0);
            var lines = str(p, "x").isEmpty() ? List.<FormattedCharSequence>of() : wrap(str(p, "x"), tw);
            int hh = Math.max(pic ? 92 : 0, 36 + lines.size() * 10), Y = Math.round(yy);
            if (yy + hh > top && yy < top + bh) {
                Gfx.roundRect(g, x, Y, w, hh, 6, 0x26BFE4EC, 0x16BFE4EC);
                avatar(g, str(p, "n"), x + 7, Y + 7, 19, false);
                text(g, trim(str(p, "n"), tw - 60), tx, Y + 6, TXT);
                int jx = tx + badge(g, p.has("dept") ? p.get("dept").getAsInt() : -1, tx, Y + 16);
                small(g, trimSmall(str(p, "job") + (str(p, "job").isEmpty() ? "" : " · ") + ago(lng(p, "t")), tw - 20), jx, Y + 18, FAINT);
                int ty = Y + 28;
                for (FormattedCharSequence q : lines) { g.drawString(font, q, tx, ty, TXT, false); ty += 10; }
                if (pic) ChipPhotos.drawShared(g, str(p, "p"), x + w - 150, Y + 5, 145, 81.5f);
                boolean liked = ChipData.bool(p, "liked");
                String id = str(p, "id"), nl = String.valueOf(lng(p, "nl"));
                int lx = pic ? x + w - 184 : x + w - 32;
                boolean hot = over(lx, Y + 4, 28, 12);
                icon(g, liked ? Icon.HEART_ON : Icon.HEART, lx, Y + 5f, 11, liked ? 0xFFFF6B81 : hot ? TXT : MUTED);
                small(g, nl, lx + 14, Y + 8, liked ? 0xFFFF9BAA : MUTED);
                hit(lx, Y + 4, 28, 12, () -> { JsonObject a = act("feed.like"); a.addProperty("id", id); ClientChip.send(a); });
                if (ChipData.bool(p, "own")) {
                    boolean ask = confirm.equals("del" + id), hd = over(lx - 20, Y + 4, 14, 12);
                    icon(g, Icon.TRASH, lx - 18, Y + 5f, 10, ask || hd ? RED : FAINT);
                    hit(lx - 20, Y + 4, 14, 12, () -> { if (confirm.equals("del" + id)) { JsonObject a = act("feed.del"); a.addProperty("id", id); ClientChip.send(a); confirm = ""; } else { confirm = "del" + id; ClientChip.toast("Cliquez encore pour supprimer.", false); } });
                }
            }
            yy += hh + 5;
        }
        endClip(g, x, top, w, bh, yy + pixels - top);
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
        if (!shareTo.isEmpty()) { small(g, "Choisissez la photo à partager.", x, y, AMB); y += 12; h -= 12; }
        beginClip(g, x, y, w, h);
        for (int i = 0; i < l.size(); i++) {
            int tx = x + i % cols * (tw + gap), ty = Math.round(y - pixels + i / cols * (th + gap));
            if (ty + th < y || ty > y + h) continue;
            ChipPhotos.drawLocal(g, l.get(i), tx, ty, tw, th);
            if (over(tx, ty, tw, th)) Gfx.roundStroke(g, tx, ty, tw, th, 2, hair() * 2, CY);
            Path f = l.get(i);
            hit(tx, ty, tw, th, () -> { photo = f; confirm = ""; });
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
        btn(g, bx, by, bw, "Publier sur le fil", shareTo.equals("feed") ? GREEN : CY, () -> { JsonObject a = act("feed.post"); a.addProperty("x", val("legend")); ChipPhotos.share(f, a); shareTo = ""; go(App.FEED); });
        by += 22;
        caps(g, "Envoyer à", bx, by, MUTED);
        by += 11;
        JsonArray cs = ClientChip.arr("contacts");
        if (cs.isEmpty()) small(g, "Aucun contact", bx, by, FAINT);
        for (JsonElement e : cs) {
            if (by > y + h - 50) break;
            JsonObject c = e.getAsJsonObject();
            String id = str(c, "id");
            btn(g, bx, by, bw, str(c, "n"), id.equals(shareTo) ? GREEN : MUTED, () -> { JsonObject a = act("msg.send"); a.addProperty("to", id); a.addProperty("x", val("legend")); ChipPhotos.share(f, a); shareTo = ""; with = id; go(App.MSG); });
            by += 17;
        }
        btn(g, bx, y + h - 32, bw, confirm.equals("rm") ? "Confirmer la suppression" : "Supprimer", RED, () -> { if (confirm.equals("rm")) { ChipPhotos.delete(f); photo = null; confirm = ""; } else confirm = "rm"; });
        btn(g, bx, y + h - 14, bw, "Retour à la galerie", MUTED, () -> photo = null);
    }

    /* ============================================================ musique */

    private void music(GuiGraphics g, int x, int y, int w, int h) {
        var l = ChipMusic.songs();
        if (l.isEmpty()) { empty(g, x, y, w, h, Icon.MUSIC, "Aucun morceau."); return; }
        int lw = w - 170, rh = 19;
        beginClip(g, x, y, lw, h);
        for (int i = 0; i < l.size(); i++) {
            int ry = Math.round(y - pixels + i * rh);
            if (ry + rh < y || ry > y + h) continue;
            boolean cur = ChipMusic.on() && ChipMusic.current == i, hot = over(x, ry, lw, rh - 2);
            if (cur || hot) row(g, x, ry, lw, rh - 2, 0, true);
            icon(g, cur ? Icon.PAUSE : Icon.PLAY, x + 5, ry + 3f, 11, cur ? CY : MUTED);
            text(g, trim(ChipMusic.title(l.get(i)), lw - 60), x + 22, ry + 4, cur ? CY : TXT);
            int s = Math.round(l.get(i).lengthInSeconds());
            String t = s / 60 + ":" + String.format("%02d", s % 60);
            small(g, t, x + lw - 6 - smallWidth(t), ry + 6, FAINT);
            final int k = i;
            hit(x, ry, lw, rh - 2, () -> { if (cur) ChipMusic.stop(); else ChipMusic.play(k); });
        }
        endClip(g, x, y, lw, h, l.size() * rh);
        int rx = x + lw + 14, rw = w - lw - 14, cs = Math.min(rw, h - 78), cxx = rx + (rw - cs) / 2;
        boolean on = ChipMusic.on() && ChipMusic.current >= 0 && ChipMusic.current < l.size();
        int hue = on ? ChipMusic.title(l.get(ChipMusic.current)).hashCode() : 0;
        int c1 = 0xFF000000 | java.awt.Color.HSBtoRGB((hue & 255) / 255f, 0.55f, 0.75f), c2 = 0xFF000000 | java.awt.Color.HSBtoRGB(((hue >> 8) & 255) / 255f, 0.6f, 0.3f);
        Gfx.roundRect(g, cxx, y, cs, cs, 8, on ? c1 : 0xFF2A3A42, on ? c2 : 0xFF141D22);
        // égaliseur : une barre par bande, au rythme du temps écoulé
        for (int i = 0; i < 9; i++) {
            float a = on ? 0.25f + 0.6f * (float) Math.abs(Math.sin(ChipMusic.elapsed() * (2.1 + i * 0.37) + i * 1.7)) : 0.12f, bh = cs * 0.5f * a, bw = cs / 16f;
            Gfx.roundRect(g, cxx + cs * 0.16f + i * cs * 0.078f, y + cs * 0.72f - bh, bw, bh, bw / 2, 0xD0FFFFFF, 0x90FFFFFF);
        }
        int ty = y + cs + 7;
        String t = on ? trim(ChipMusic.title(l.get(ChipMusic.current)), rw) : "En pause";
        text(g, t, rx + (rw - font.width(t)) / 2, ty, TXT);
        bar(g, rx, ty + 14, rw, 3, on ? ChipMusic.elapsed() / l.get(ChipMusic.current).lengthInSeconds() : 0, CY);
        int cy = ty + 23, bw = (rw - 12) / 4;
        btn(g, rx, cy, bw, "‹‹", MUTED, () -> ChipMusic.play(ChipMusic.current - 1));
        btn(g, rx + bw + 4, cy, bw, on ? "Stop" : "Lire", CY, () -> { if (ChipMusic.on()) ChipMusic.stop(); else ChipMusic.play(Math.max(0, ChipMusic.current)); });
        btn(g, rx + 2 * (bw + 4), cy, bw, "››", MUTED, () -> ChipMusic.play(ChipMusic.current + 1));
        btn(g, rx + 3 * (bw + 4), cy, bw, "Boucle", ChipMusic.loop ? AMB : MUTED, () -> ChipMusic.loop = !ChipMusic.loop);
        String note = "Vous seul l'entendez.";
        small(g, note, rx + (rw - smallWidth(note)) / 2, cy + 20, FAINT);
    }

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

    private int tabPill(GuiGraphics g, int x, int y, String label, boolean sel, int col, Runnable r) {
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
        int n = shops.size() + 2, tx = x;
        storeTab = Math.max(0, Math.min(storeTab, n - 1));
        for (int i = 0; i < n; i++) {
            String s = i < shops.size() ? str(shops.get(i).getAsJsonObject(), "n") : i == shops.size() ? "Petites annonces" : "Vendre";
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
            btn(g, cx + 6, cy + ch - 17, cw - 12, out ? "Épuisé" : mine ? "Retirer l'annonce" : confirm.equals(key) ? "Confirmer l'achat" : "Acheter", out || poor ? FAINT : mine ? AMB : confirm.equals(key) ? GREEN : CY, () -> {
                if (out) return;
                if (poor) { ClientChip.toast("Solde insuffisant.", false); return; }
                if (!mine && !confirm.equals(key)) { confirm = key; return; }
                confirm = "";
                JsonObject a = act(ads ? "shop.ad" : "shop.buy"); a.addProperty(ads ? "id" : "k", id); if (ads) a.addProperty("price", price); ClientChip.send(a); });
        }
        endClip(g, x, y, w, h, (items.size() + cols - 1) / cols * (ch + gap));
    }

    private static ItemStack stack(JsonObject o) {
        ResourceLocation r = ResourceLocation.tryParse(str(o, "item"));
        return r == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(r), (int) Math.max(1, lng(o, "count")));
    }
    private static String label(JsonObject o, ItemStack s) { return str(o, "label").isEmpty() ? s.getHoverName().getString() : str(o, "label"); }

    private void slot(GuiGraphics g, ItemStack s, int x, int y) {
        Gfx.roundRect(g, x, y, 22, 22, 4, 0x70060B0F, 0x70060B0F);
        g.flush();
        g.renderItem(s, x + 3, y + 3);
        g.renderItemDecorations(font, s, x + 3, y + 3);
    }

    private static String sellAs = "";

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
        small(g, "L'objet quitte votre inventaire ; vous pouvez retirer l'annonce à tout moment.", bx + 12, y + 90, FAINT);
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

    private void toggle(GuiGraphics g, int x, int y, int w, String label, boolean on, Runnable r) {
        boolean hot = over(x, y, w, 16);
        row(g, x, y, w, 16, 0, hot);
        text(g, trim(label, w - 40), x + 7, y + 4, TXT);
        int sx = x + w - 27;
        Gfx.roundRect(g, sx, y + 3, 20, 10, 5, on ? CY : 0x70506068, on ? CY_DIM : 0x70506068);
        Gfx.roundRect(g, on ? sx + 11 : sx + 1, y + 4, 8, 8, 4, 0xFFFFFFFF, 0xFFE0E8EC);
        hits.add(new Hit(x, y, w, 16, r));
    }

    private void settings(GuiGraphics g, int x, int y, int w, int h) {
        int cw = (w - 14) / 2, rx = x + cw + 14;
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
    public boolean mouseClicked(double x, double y, int button) {
        boolean typed = false;
        for (EditBox b : boxes.values()) {
            boolean in = b.visible && x >= b.getX() - 6 && x < b.getX() + b.getWidth() + 4 && y >= b.getY() - 3 && y < b.getY() + 11;
            b.setFocused(in);
            if (in) { setFocused(b); b.mouseClicked(x, y, button); typed = true; }
        }
        if (typed) return true;
        setFocused(null);
        if (button == 0) for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x < h.x || x >= h.x + h.w || y < h.y || y >= h.y + h.h) continue;
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.25f));
            h.run.run();
            return true;
        }
        if (app == App.GPS && x >= vx && x < vx + vw && y >= vy && y < vy + vh) { dragging = true; return true; }
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int b) { dragging = false; return super.mouseReleased(x, y, b); }

    @Override
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        if (dragging) { viewYaw -= (float) dx * 0.8f; viewPitch = Math.max(5, Math.min(89, viewPitch + (float) dy * 0.6f)); return true; }
        return super.mouseDragged(x, y, b, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (app == App.GPS && x >= vx && x < vx + vw && y >= vy && y < vy + vh) { viewZoom = Math.max(0.4f, Math.min(5f, viewZoom * (sy > 0 ? 1.15f : 1 / 1.15f))); return true; }
        if (app == App.MSG && x > px + 176) { pixels = Math.max(0, Math.min(content, pixels + (float) sy * 18)); return true; }   // discussion : du bas vers le haut
        pixels = Math.max(0, Math.min(content, pixels - (float) sy * 18));
        scroll = Math.max(0, scroll - (int) Math.signum(sy));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = getFocused() instanceof EditBox b && b.isFocused() && b.visible;
        if (key == 256) { if (typing) { ((EditBox) getFocused()).setFocused(false); setFocused(null); } else if (photo != null) photo = null; else if (app != App.HOME) go(App.HOME); else onClose(); return true; }
        if (typing) {
            if ((key == 257 || key == 335) && enter != null) { enter.run(); return true; }
            return getFocused().keyPressed(key, scan, mods);
        }
        if (ClientChip.MENU_KEY.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (app == App.CALC) {
            String s = switch (c) { case '*' -> "×"; case '/' -> "÷"; case '-' -> "−"; case '.' -> ","; default -> String.valueOf(c); };
            if ("0123456789,+−×÷=%".contains(s)) { press(s); return true; }
        }
        return super.charTyped(c, mods);
    }
}
