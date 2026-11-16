package fr.wecraft.rebirth.client.chip;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

/** Écran de commande de la puce : appels et standard, contacts, GPS (modèle 3D), canaux, alertes. */
public class ChipScreen extends Screen {
    enum Tab {
        CALLS("Appels", Icon.PHONE), CONTACTS("Contacts", Icon.USER), GPS("GPS", Icon.PIN), CHANNELS("Canaux", Icon.CHAT), ALERTS("Alertes", Icon.ALERT), CAMS("Caméras", Icon.CAM);
        final String label; final Icon icon;
        Tab(String l, Icon i) { label = l; icon = i; }
    }

    private record Hit(int x, int y, int w, int h, Runnable run) {}

    private static Tab tab = Tab.CALLS;
    private static float viewYaw = 30, viewPitch = 55, viewZoom = 1;
    private final List<Hit> hits = new ArrayList<>();
    private EditBox field;
    private String filter = "", transferFor;
    private int scroll, px, py, pw, ph, mx, my;
    private boolean dragging;
    private int vx, vy, vw, vh;   // zone de la vue 3D (onglet GPS)

    public ChipScreen() { super(Component.literal("Puce")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        pw = Math.min(520, width - 16); ph = Math.min(300, height - 16);
        px = (width - pw) / 2; py = (height - ph) / 2;
        field = new EditBox(font, 0, 0, 100, 12, Component.literal(""));
        field.setBordered(false);
        field.setMaxLength(200);
        field.setTextColor(TXT);
        if (tab == Tab.GPS) { field.setValue(filter); field.setResponder(s -> { filter = s; scroll = 0; }); field.setHint(Component.literal("Chercher une pièce…").withColor(FAINT)); }
        else field.setHint(Component.literal("Message (si pas de voix)…").withColor(FAINT));
        field.visible = false;
        addRenderableWidget(field);
    }

    private void go(Tab t) { String tf = transferFor; tab = t; scroll = 0; transferFor = t == Tab.CONTACTS ? tf : null; rebuildWidgets(); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x80020609); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        mx = mouseX; my = mouseY;
        hits.clear();
        renderBackground(g, mouseX, mouseY, pt);
        field.visible = false;
        panel(g, px, py, pw, ph, CY);
        rail(g);
        int cx = px + 140, cw = pw - 148, cy = py + 8, ch = ph - 16;
        JsonObject d = ClientChip.data;
        if (!ChipData.bool(d, "chip")) {
            icon(g, Icon.CHIP, cx + 4, cy + 6, RED);
            text(g, "Aucune puce valide sur vous : interface indisponible.", cx + 16, cy + 6, RED);
        } else switch (tab) {
            case CALLS -> calls(g, cx, cy, cw, ch);
            case CONTACTS -> contacts(g, cx, cy, cw, ch);
            case GPS -> gps(g, cx, cy, cw, ch, pt);
            case CHANNELS -> channels(g, cx, cy, cw, ch);
            case ALERTS -> alerts(g, cx, cy, cw, ch);
            case CAMS -> cams(g, cx, cy, cw, ch);
        }
        if (field.visible) {
            g.fill(field.getX() - 3, field.getY() - 3, field.getX() + field.getWidth() + 3, field.getY() + 11, 0x80000000);
            g.fill(field.getX() - 3, field.getY() + 11, field.getX() + field.getWidth() + 3, field.getY() + 12, field.isFocused() ? CY : EDGE);
        }
        for (var r : renderables) r.render(g, mouseX, mouseY, pt);
    }

    /* ------------------------------------------------------------ caméras détournées */
    private void cams(GuiGraphics g, int x, int y, int w, int h) {
        caps(g, "Flux détournés", x, y + 2, CY);
        if (ChipCams.CAMS.isEmpty()) { text(g, "Aucun flux. Boîtier d'intrusion sur une caméra.", x, y + 16, MUTED); return; }
        int lw = 110, ly = y + 16;
        for (ChipCams.Cam c : ChipCams.CAMS) {
            boolean sel = c.id().equals(ChipCams.selected), hov = mx >= x && mx < x + lw && my >= ly && my < ly + 14;
            if (sel || hov) g.fill(x, ly, x + lw, ly + 14, sel ? ROW_HI : ROW);
            if (sel) g.fill(x, ly, x + 2, ly + 14, CY);
            dot(g, x + 6, ly + 6, c.ok() ? GREEN : RED);
            text(g, trim(c.name(), lw - 18), x + 12, ly + 3, sel ? TXT : MUTED);
            hits.add(new Hit(x, ly, lw, 14, () -> ChipCams.selected = c.id()));
            ly += 16;
            if (ly > y + h - 20) break;
        }
        int vx0 = x + lw + 8, vw0 = w - lw - 8, vh0 = Math.min(h - 40, vw0 * 54 / 96);
        if (!ChipCams.selected.isEmpty()) {
            ChipCams.draw(g, ChipCams.selected, vx0, y + 16, vw0, vh0);
            boolean pin = ChipCams.selected.equals(ChipCams.pinned);
            btn(g, vx0, y + 22 + vh0, 150, pin ? "Retirer de la surimpression" : "Épingler à la surimpression", pin ? AMB : CY,
                    () -> ChipCams.pinned = ChipCams.selected.equals(ChipCams.pinned) ? "" : ChipCams.selected);
        }
    }

    @Override public void tick() { super.tick(); ChipCams.tick(tab == Tab.CAMS); }
    @Override public void removed() { super.removed(); ChipCams.tick(false); }

    /* ------------------------------------------------------------ colonne de gauche */
    private void rail(GuiGraphics g) {
        int x = px + 8, y = py + 8, w = 124;
        g.fill(px + 136, py + 6, px + 137, py + ph - 6, EDGE);
        JsonObject me = ClientChip.me();
        icon(g, Icon.CHIP, x, y, CY);
        caps(g, "Puce d'identité", x + 12, y + 1, CY);
        text(g, trim(ChipData.str(me, "n", "—"), w), x, y + 12, TXT);
        small(g, trim(ChipData.str(me, "job", ""), Math.round(w / 0.75f)), x, y + 23, MUTED);
        ClientChip.Clock c = ClientChip.clock();
        int ty = y + 36;
        g.pose().pushPose(); g.pose().translate(x, ty, 0); g.pose().scale(2f, 2f, 1); g.drawString(font, c.time(), 0, 0, TXT, false); g.pose().popPose();
        dot(g, x + 1, ty + 21, c.color());
        caps(g, trim(c.phase(), Math.round((w - 8) / 0.75f)), x + 7, ty + 20, c.color());
        small(g, trim(c.shift(), Math.round(w / 0.75f)), x, ty + 30, MUTED);
        if (!c.cycle().isEmpty()) small(g, trim(c.cycle(), Math.round(w / 0.75f)), x, ty + 38, FAINT);
        bar(g, x, ty + 47, w - 4, 3, c.onDuty() ? 1 - c.frac() : 0, c.frac() > 0.9f ? AMB : CY);
        int ny = ty + 58;
        for (Tab t : Tab.values()) {
            if (t == Tab.CAMS && ChipCams.CAMS.isEmpty()) continue;
            boolean sel = t == tab, hover = mx >= x - 2 && mx < x + w && my >= ny && my < ny + 18;
            if (sel || hover) g.fill(x - 2, ny, x + w, ny + 18, sel ? ROW_HI : ROW);
            if (sel) g.fill(x - 2, ny, x, ny + 18, CY);
            int badge = badge(t);
            icon(g, t.icon, x + 4, ny + 5, badge > 0 ? (t == Tab.ALERTS ? RED : AMB) : sel ? CY : MUTED);
            caps(g, t.label, x + 17, ny + 6, sel ? TXT : MUTED);
            if (badge > 0) { String b = String.valueOf(badge); g.fill(x + w - 14, ny + 4, x + w - 3, ny + 14, t == Tab.ALERTS ? RED : AMB); g.drawString(font, b, x + w - 8 - font.width(b) / 2, ny + 5, 0xFF101010, false); }
            final Tab tt = t;
            hits.add(new Hit(x - 2, ny, w + 2, 18, () -> go(tt)));
            ny += 20;
        }
        boolean ov = ClientChip.overlay;
        int sy = py + ph - 20;
        small(g, "Surimpression [" + key(ClientChip.OVERLAY_KEY) + "]", x, sy + 2, MUTED);
        int sx = x + w - 24;
        g.fill(sx, sy, sx + 20, sy + 10, ov ? (CY & 0xFFFFFF) | 0x80000000 : 0x60000000);
        g.fill(ov ? sx + 11 : sx + 1, sy + 1, ov ? sx + 19 : sx + 9, sy + 9, ov ? CY : MUTED);
        hits.add(new Hit(x, sy - 2, w, 14, () -> ClientChip.overlay = !ClientChip.overlay));
    }

    private int badge(Tab t) {
        return switch (t) {
            case CALLS -> { int n = 0; for (JsonElement e : ClientChip.arr("calls")) if ("in".equals(ChipData.str(e.getAsJsonObject(), "state", ""))) n++; yield n + ClientChip.arr("board").size(); }
            case ALERTS -> { int n = 0; for (JsonElement e : ClientChip.arr("mob")) if (!ChipData.bool(e.getAsJsonObject(), "acked")) n++; yield n; }
            default -> 0;
        };
    }

    private void btn(GuiGraphics g, int x, int y, int w, String label, int color, Runnable r) {
        button(g, x, y, w, 14, label, color, mx, my, true);
        hits.add(new Hit(x, y, w, 14, r));
    }

    private static JsonObject act(String op) { JsonObject a = new JsonObject(); a.addProperty("op", op); return a; }

    private void header(GuiGraphics g, int x, int y, Icon i, String title, int color) {
        icon(g, i, x, y, color);
        caps(g, title, x + 12, y + 1, color);
        g.fill(x, y + 11, x + 120, y + 12, (color & 0xFFFFFF) | 0x50000000);
    }

    /* ------------------------------------------------------------ appels */
    private void calls(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray calls = ClientChip.arr("calls");
        header(g, x, y, Icon.PHONE, "Communications", CY);
        y += 18;
        for (JsonElement e : calls) {
            JsonObject c = e.getAsJsonObject();
            int id = c.get("id").getAsInt();
            String st = ChipData.str(c, "state", "");
            int col = st.equals("in") ? AMB : st.equals("active") ? GREEN : CY;
            JsonArray log = ChipData.arr(c, "log");
            int ch = 30 + Math.min(4, log.size()) * 10 + (st.equals("active") ? 18 : 0);
            g.fill(x, y, x + w, y + ch, ROW); g.fill(x, y, x + 2, y + ch, col);
            caps(g, switch (st) { case "in" -> "Appel entrant"; case "out" -> "Appel sortant"; case "queue" -> "Attente du standard"; default -> "En communication · " + ChipHud.since(ChipData.str(c, "t", "0")); }, x + 8, y + 5, col);
            text(g, trim(ChipData.str(c, "peer", ""), w - 220), x + 8, y + 16, TXT);
            int bx = x + w - 6;
            bx -= 70; btn(g, bx, y + 6, 66, "Raccrocher", RED, () -> { JsonObject a = act("hangup"); a.addProperty("id", id); ClientChip.send(a); });
            if (st.equals("in")) { bx -= 70; btn(g, bx, y + 6, 66, "Répondre", GREEN, () -> { JsonObject a = act("answer"); a.addProperty("id", id); ClientChip.send(a); }); }
            if (st.equals("active") && ChipData.bool(ClientChip.me(), "duty")) { bx -= 70; btn(g, bx, y + 6, 66, "Transférer", AMB, () -> { transferFor = String.valueOf(id); go(Tab.CONTACTS); }); }
            int ly = y + 28;
            for (int i = Math.max(0, log.size() - 4); i < log.size(); i++) { small(g, trim(ClientChip.name(log.get(i)), Math.round((w - 16) / 0.75f)), x + 8, ly, MUTED); ly += 10; }
            if (st.equals("active")) {
                field.visible = true; field.setX(x + 10); field.setY(ly + 4); field.setWidth(w - 100);
                btn(g, x + w - 76, ly + 1, 70, "Envoyer", CY, () -> { if (field.getValue().isBlank()) return; JsonObject a = act("say"); a.addProperty("id", id); a.addProperty("text", field.getValue()); ClientChip.send(a); field.setValue(""); });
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
                g.fill(x, y, x + w, y + 18, ROW); g.fill(x, y, x + 2, y + 18, AMB);
                text(g, trim(ChipData.str(c, "service", "") + " · " + ChipData.str(c, "from", ""), w - 90), x + 8, y + 5, TXT);
                btn(g, x + w - 70, y + 2, 66, "Prendre", AMB, () -> { JsonObject a = act("answer"); a.addProperty("id", id); ClientChip.send(a); });
                y += 20;
            }
        }
    }

    /* ------------------------------------------------------------ contacts */
    private void contacts(GuiGraphics g, int x, int y, int w, int h) {
        header(g, x, y, Icon.USER, transferFor != null ? "Transférer l'appel à…" : "Contacts", transferFor != null ? AMB : CY);
        if (transferFor != null) btn(g, x + w - 70, y - 2, 70, "Annuler", MUTED, () -> transferFor = null);
        y += 18;
        JsonArray cs = ClientChip.arr("contacts");
        if (cs.isEmpty()) { small(g, "Les personnes qui se présentent à vous apparaissent ici.", x, y, MUTED); return; }
        int rows = Math.max(1, (h - 30) / 20);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, cs.size() - rows)));
        for (int i = scroll; i < Math.min(cs.size(), scroll + rows); i++) {
            JsonObject c = cs.get(i).getAsJsonObject();
            String id = ChipData.str(c, "id", ""), n = ChipData.str(c, "n", "");
            boolean on = ChipData.bool(c, "on");
            g.fill(x, y, x + w, y + 18, ROW);
            dot(g, x + 6, y + 8, on ? GREEN : FAINT);
            text(g, trim(n, w - 200), x + 14, y + 5, on ? TXT : MUTED);
            small(g, on ? "en ligne" : "hors réseau", x + w - 186, y + 6, on ? GREEN : FAINT);
            if (on && transferFor != null) {
                final String call = transferFor;
                btn(g, x + w - 82, y + 2, 78, "Transférer", AMB, () -> { JsonObject a = act("transfer"); a.addProperty("id", Integer.parseInt(call)); a.addProperty("to", id); ClientChip.send(a); transferFor = null; go(Tab.CALLS); });
            } else if (on) {
                btn(g, x + w - 132, y + 2, 62, "Appeler", GREEN, () -> { JsonObject a = act("call"); a.addProperty("to", id); ClientChip.send(a); go(Tab.CALLS); });
                btn(g, x + w - 66, y + 2, 62, "GPS", CY, () -> { JsonObject a = act("gps"); a.addProperty("person", id); a.addProperty("label", n); ClientChip.send(a); ClientChip.overlay = true; go(Tab.GPS); });
            }
            y += 20;
        }
        if (cs.size() > rows) small(g, (scroll + 1) + "–" + Math.min(cs.size(), scroll + rows) + " / " + cs.size() + " · molette pour défiler", x, py + ph - 14, FAINT);
    }

    /* ------------------------------------------------------------ GPS */
    private void gps(GuiGraphics g, int x, int y, int w, int h, float pt) {
        int lw = Math.min(170, w / 3);
        header(g, x, y, Icon.PIN, "Destinations", CY);
        field.visible = true; field.setX(x + 3); field.setY(y + 18); field.setWidth(lw - 6);
        int ly = y + 34;
        List<JsonObject> rooms = new ArrayList<>();
        String q = filter.toLowerCase();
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
            g.fill(x, ly, x + lw, ly + 18, cur ? ROW_HI : hover ? ROW : 0x20000000);
            if (cur) g.fill(x, ly, x + 2, ly + 18, AMB);
            text(g, trim(n, lw - 8), x + 5, ly + 1, cur ? AMB : TXT);
            small(g, trim(ChipData.str(r, "d", ""), Math.round((lw - 8) / 0.75f)), x + 5, ly + 11, FAINT);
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
            if (!ClientChip.gpsStatus.isEmpty()) small(g, trim(ClientChip.gpsStatus, Math.round((vw - 180 - font.width(tg)) / 0.75f)), vx + 32 + font.width(tg), by + 4, MUTED);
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
            int hh = 12 + lines.size() * 10;
            g.fill(x, ly, x + w, ly + hh, ROW); g.fill(x, ly, x + 2, ly + hh, CY_DIM);
            small(g, ChipData.str(m, "from", ""), x + 6, ly + 3, CY);
            int yy = ly + 12;
            for (FormattedCharSequence l : lines) { g.drawString(font, l, x + 6, yy, TXT, false); yy += 10; }
            ly += hh + 3;
        }
    }

    /* ------------------------------------------------------------ alertes */
    private void alerts(GuiGraphics g, int x, int y, int w, int h) {
        header(g, x, y, Icon.ALERT, "Mobilisation", RED);
        y += 18;
        JsonArray ms = ClientChip.arr("mob");
        if (ms.isEmpty()) small(g, "Aucune mobilisation en cours.", x, y, MUTED);
        for (JsonElement e : ms) {
            JsonObject m = e.getAsJsonObject();
            String id = ChipData.str(m, "id", ""), room = ChipData.str(m, "room", "");
            boolean acked = ChipData.bool(m, "acked");
            var lines = wrap(ChipData.str(m, "text", ""), w - 16);
            int hh = 36 + lines.size() * 10;
            g.fill(x, y, x + w, y + hh, acked ? ROW : 0x40FF2020); g.fill(x, y, x + 2, y + hh, acked ? AMB : RED);
            caps(g, (acked ? "Réponse envoyée · " : "") + "Ordre de " + ChipData.str(m, "by", ""), x + 8, y + 5, acked ? AMB : RED);
            int yy = y + 15;
            for (FormattedCharSequence l : lines) { g.drawString(font, l, x + 8, yy, TXT, false); yy += 10; }
            int bx = x + 8;
            if (!acked) { btn(g, bx, yy + 2, 80, "J'arrive", RED, () -> { JsonObject a = act("ack"); a.addProperty("id", id); ClientChip.send(a); }); bx += 84; }
            if (!room.isEmpty()) btn(g, bx, yy + 2, 140, "GPS vers le rendez-vous", CY, () -> { JsonObject a = act("gps"); a.addProperty("room", room); ClientChip.send(a); ClientChip.overlay = true; go(Tab.GPS); });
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

    /* ------------------------------------------------------------ entrées */
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (field.visible && x >= field.getX() - 3 && x < field.getX() + field.getWidth() + 3 && y >= field.getY() - 3 && y < field.getY() + 12) {
            field.setFocused(true); setFocused(field); field.mouseClicked(x, y, button); return true;
        }
        field.setFocused(false);
        if (button == 0) for (Hit h : new ArrayList<>(hits)) if (x >= h.x && x < h.x + h.w && y >= h.y && y < h.y + h.h) {
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.25f));
            h.run.run();
            return true;
        }
        if (tab == Tab.GPS && x >= vx && x < vx + vw && y >= vy && y < vy + vh) { dragging = true; return true; }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseReleased(double x, double y, int b) { dragging = false; return super.mouseReleased(x, y, b); }

    @Override
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        if (dragging) { viewYaw -= (float) dx * 0.8f; viewPitch = Math.max(5, Math.min(89, viewPitch + (float) dy * 0.6f)); return true; }
        return super.mouseDragged(x, y, b, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (tab == Tab.GPS && x >= vx && x < vx + vw && y >= vy && y < vy + vh) { viewZoom = Math.max(0.4f, Math.min(5f, viewZoom * (sy > 0 ? 1.15f : 1 / 1.15f))); return true; }
        scroll = Math.max(0, scroll - (int) Math.signum(sy));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!(field.visible && field.isFocused()) && ClientChip.MENU_KEY.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
