package fr.wecraft.rebirth.client.chip;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.health.LabPayloads;
import fr.wecraft.rebirth.health.MedBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Écran des appareils de labo : les pathogènes connus à gauche, les cinq étapes de la recherche en haut, l'appareil au
 * milieu, et en bas ce qu'il reste à faire. Tout ce qu'il faut savoir pour avancer est affiché : pas besoin du staff.
 */
public final class LabScreen extends GlassScreen {
    private static final int[] AG = {0xFF5AA0FF, 0xFF5CE69A, 0xFFF2B33D, 0xFFFF6B5B, 0xFFB98AFF, 0xFFBFD3DA};
    private static final String[] STEPS = {"Prélever", "Observer", "Cultiver", "Essayer", "Produire"};
    private final BlockPos pos;
    private JsonObject d;
    /** Mise au point du microscope (0 à 1) et agents choisis au banc. */
    private float focus = 0.06f;
    private final int[] pick = {-1, -1, -1};
    private boolean sliding;
    /** Explication de ce que la souris survole : elle remplace « À faire » le temps du survol. */
    private String hint = "";

    private LabScreen(BlockPos p, JsonObject o) { super("Laboratoire"); pos = p; d = o; }

    public static void on(LabPayloads.State p) {
        Minecraft mc = Minecraft.getInstance();
        JsonObject o = JsonParser.parseString(p.json()).getAsJsonObject();
        if (mc.screen instanceof LabScreen s && s.pos.equals(p.pos())) s.d = o;
        else if (p.open()) mc.setScreen(new LabScreen(p.pos(), o));
    }

    public static LabScreen forTest(JsonObject o) { LabScreen s = new LabScreen(BlockPos.ZERO, o); s.focus = s.sharp(); return s; }
    public void testPick(int a, int b, int c) { pick[0] = a; pick[1] = b; pick[2] = c; }

    @Override protected void init() { size(486, 276); }
    @Override public void removed() { super.removed(); if (!pos.equals(BlockPos.ZERO)) send(act("close")); }
    @Override protected boolean closes(int key, int scan) { return Minecraft.getInstance().options.keyInventory.matches(key, scan); }

    private void send(JsonObject a) { PacketDistributor.sendToServer(new LabPayloads.Act(pos, a.toString())); }
    private void send(String op, String k, Object v) { JsonObject a = act(op); if (v instanceof Number n) a.addProperty(k, n); else if (v != null) a.addProperty(k, v.toString()); send(a); }
    private String str(String k) { return ChipData.str(d, k, ""); }
    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private static int num(JsonObject o, String k) { return o != null && o.has(k) ? o.get(k).getAsInt() : 0; }

    private JsonObject target() {
        for (JsonElement e : ChipData.arr(d, "base")) if (str(e.getAsJsonObject(), "id").equals(str("target"))) return e.getAsJsonObject();
        return null;
    }
    private boolean inSample(String id) { for (JsonElement e : ChipData.arr(ChipData.obj(d, "in"), "inf")) if (e.getAsString().equals(id)) return true; return false; }
    private static int step(JsonObject t) { return t == null ? 0 : !ChipData.bool(t, "known") ? 1 : !ChipData.bool(t, "cult") ? 2 : !ChipData.bool(t, "solved") ? 3 : 4; }
    private static MedBase.Family fam(JsonObject t) { return MedBase.Family.of(str(t, "look")); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        beginFrame(g, mouseX, mouseY, pt);
        String kind = str("k");
        float time = (System.currentTimeMillis() % 1_000_000L) / 1000f;
        // en-tête
        bold(g, str("label"), px + 14, py + 11, 1.35f, TXT);
        boolean link = ChipData.bool(d, "link"), on = ChipData.bool(d, "on");
        String st = !link ? "Non branché : trousse à outils, puis panneau électrique" : on ? "Sous tension" : "Hors tension";
        dot(g, px + pw - 20 - smallWidth(st), py + 15, link && on ? GREEN : RED);
        small(g, st, px + pw - 14 - smallWidth(st), py + 14, link && on ? MUTED : RED);
        Gfx.line(g, px + 14, py + 27, px + pw - 14, py + 27, hair(), al(CY, 0x90), al(CY, 0x10));
        hint = "";
        JsonObject t = target();
        int x = px + 14, y = py + 34, lw = 126, h = ph - 78;
        base(g, x, y, lw, h);
        int mx0 = x + lw + 18, mw = px + pw - 14 - mx0;
        Gfx.line(g, mx0 - 7, y, mx0 - 7, y + h, hair(), 0x30BFE4EC, 0x30BFE4EC);
        steps(g, mx0, y, mw, kind, t);
        int cy = y + 23, ch = h - 23;
        switch (kind) {
            case "MICROSCOPE" -> microscope(g, mx0, cy, mw, ch, t, time);
            case "INCUBATOR" -> incubator(g, mx0, cy, mw, ch, t, time);
            case "BENCH" -> bench(g, mx0, cy, mw, ch, t);
            case "SYNTHESIZER" -> synth(g, mx0, cy, mw, ch, t);
            default -> analyzer(g, mx0, cy, mw, ch, t);
        }
        // bandeau du bas : à faire maintenant, dernier résultat
        int by = py + ph - 38;
        Gfx.roundRect(g, px + 14, by, pw - 28, 26, 6, 0x34BFE4EC, 0x1CBFE4EC);
        String note = str("note"), next = t != null ? str(t, "next") : "Prélevez avec un écouvillon ou une seringue : une personne malade, une créature, une bouche d'air, une réserve d'eau…";
        if (!hint.isEmpty()) note = "";
        caps(g, !hint.isEmpty() ? "Bon à savoir" : note.isEmpty() ? "À faire" : "Résultat", px + 22, by + 5, note.isEmpty() ? CY : AMB);
        small(g, trimSmall(!hint.isEmpty() ? hint : note.isEmpty() ? next : note, pw - 48), px + 22, by + 15, TXT);
        if (!note.isEmpty() && t != null) { String n2 = trimSmall(next, pw - 120 - capsWidth("Résultat")); small(g, n2, px + pw - 22 - smallWidth(n2), by + 6, FAINT); }
        endFrame(g, mouseX, mouseY, pt);
    }

    /* ============================================================ colonne et étapes */

    private void base(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray b = ChipData.arr(d, "base");
        caps(g, "Base médicale", x, y + 1, CY);
        if (b.isEmpty()) { int yy = y + 16; for (FormattedCharSequence q : wrap("Aucun pathogène connu. Le premier prélèvement positif apparaîtra ici.", w - 6)) { g.drawString(font, q, x, yy, FAINT, false); yy += 10; } return; }
        float yy = beginList(g, "base", x, y + 12, w, h - 12);
        int i = 0;
        for (JsonElement e : b) {
            JsonObject o = e.getAsJsonObject();
            int Y = Math.round(yy) + i++ * 27;
            String id = str(o, "id");
            boolean sel = id.equals(str("target")), hot = over(x, Y, w, 25);
            row(g, x, Y, w, 25, sel ? CY : 0, sel || hot);
            boolean known = ChipData.bool(o, "known");
            if (known) microbe(g, str(o, "look"), num(o, "seed"), x + 14, Y + 12.5f, 8, 0, 0, 1);
            else { Gfx.roundRect(g, x + 6, Y + 4.5f, 16, 16, 8, 0x50BFE4EC, 0x30BFE4EC); text(g, "?", x + 12, Y + 9, TXT); }
            small(g, trimSmall(str(o, "name"), w - 32), x + 27, Y + 5, sel ? 0xFFFFFFFF : TXT);
            int s = step(o);
            for (int k = 0; k < 4; k++) Gfx.roundRect(g, x + 27 + k * 11, Y + 15, 9, 3, 1.5f, k < s ? GREEN : 0x50BFE4EC, k < s ? GREEN : 0x50BFE4EC);
            int sick = num(o, "sick");
            if (sick > 0) { String q = sick + (sick > 1 ? " malades" : " malade"); small(g, q, x + w - 5 - smallWidth(q), Y + 14, AMB); }
            hit(x, Y, w, 25, () -> send("target", "id", id));
        }
        endList(g, b.size() * 27);
    }

    private void steps(GuiGraphics g, int x, int y, int w, String kind, JsonObject t) {
        int here = switch (kind) { case "MICROSCOPE" -> 1; case "INCUBATOR" -> 2; case "BENCH" -> 3; case "SYNTHESIZER" -> 4; default -> 1; }, at = step(t);
        int sw = w / 5;
        for (int i = 0; i < 5; i++) {
            int sx = x + i * sw;
            boolean done = i < at, cur = i == at;
            int c = cur ? CY : done ? GREEN : FAINT;
            if (i > 0) Gfx.line(g, sx - sw + 13, y + 6, sx - 4, y + 6, hair() * 1.4f, done || cur ? al(GREEN, 0xA0) : 0x40BFE4EC, done || cur ? al(GREEN, 0xA0) : 0x40BFE4EC);
            Gfx.roundRect(g, sx, y, 12, 12, 6, al(c, cur ? 0xD0 : 0x50), al(c, cur ? 0xA0 : 0x30));
            if (i == here) Gfx.roundStroke(g, sx - 2, y - 2, 16, 16, 8, hair(), al(c, 0xC0));
            if (done) icon(g, Icon.CHECK, sx + 2f, y + 2f, 8, 0xFFFFFFFF); else small(g, String.valueOf(i + 1), sx + 6 - smallWidth(String.valueOf(i + 1)) / 2, y + 3, cur ? 0xFF06181D : MUTED);
            small(g, STEPS[i], sx - 1, y + 15, cur ? TXT : done ? MUTED : FAINT);
        }
    }

    /** Prélèvements utilisables de l'inventaire, à placer dans l'appareil. */
    private void choose(GuiGraphics g, int x, int y, int w, int h, String title, String none) {
        JsonArray inv = ChipData.arr(d, "inv");
        caps(g, title, x, y + 2, CY);
        if (inv.isEmpty()) { int yy = y + 16; for (FormattedCharSequence q : wrap(none, w)) { g.drawString(font, q, x, yy, MUTED, false); yy += 11; } return; }
        float yy = beginList(g, "inv", x, y + 14, w, h - 14);
        int i = 0;
        for (JsonElement e : inv) {
            JsonObject o = e.getAsJsonObject();
            int Y = Math.round(yy) + i++ * 27;
            row(g, x, Y, w, 25, 0, over(x, Y, w, 25));
            ChipScreen.slot(g, stack(o), x + 3, Y + 1);
            text(g, trim(str(o, "label"), w - 110), x + 30, Y + 4, TXT);
            small(g, trimSmall(str(o, "who"), w - 110), x + 30, Y + 15, MUTED);
            int slot = num(o, "i");
            btn(g, x + w - 66, Y + 5, 60, "Placer", GREEN, () -> send("slot", "i", slot));
        }
        endList(g, inv.size() * 27);
    }

    private static ItemStack stack(JsonObject o) { ResourceLocation r = ResourceLocation.tryParse(str(o, "item")); return r == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(r), Math.max(1, num(o, "n"))); }

    /** Échantillon en place, avec le bouton pour le reprendre ; renvoie la hauteur prise. */
    private int loaded(GuiGraphics g, int x, int y, int w) {
        JsonObject in = ChipData.obj(d, "in"), out = ChipData.obj(d, "out");
        JsonObject o = out != null ? out : in;
        if (o == null) return 0;
        row(g, x, y, w, 25, out != null ? GREEN : 0, false);
        ChipScreen.slot(g, stack(o), x + 4, y + 1);
        text(g, trim(out != null ? str(out, "label") : "En place : " + str(in, "who"), w - 104), x + 31, y + (out != null ? 9 : str("k").equals("BENCH") ? 4 : 9), TXT);
        if (out == null && str("k").equals("BENCH")) small(g, num(d, "charges") + " essais restants dans cette culture", x + 31, y + 15, MUTED);
        btn(g, x + w - 70, y + 5, 64, out != null ? "Récupérer" : "Reprendre", out != null ? GREEN : MUTED, () -> send(act(out != null ? "take" : "eject")));
        return 30;
    }

    private void progress(GuiGraphics g, int x, int y, int w, String label) {
        float p = d.has("p") ? d.get("p").getAsFloat() : 0;
        small(g, label, x, y, TXT);
        String l = ChipData.bool(d, "on") ? num(d, "left") + " s" : "en attente du courant";
        small(g, l, x + w - smallWidth(l), y, ChipData.bool(d, "on") ? CY : RED);
        bar(g, x, y + 10, w, 5, p, CY);
    }

    /* ============================================================ microscope */

    /** Position du bouton où l'image est nette, propre à chaque pathogène. */
    private float sharp() { JsonObject t = target(); return 0.25f + 0.6f * ((t == null ? 7 : Math.floorMod(num(t, "seed") * 31, 97)) / 97f); }

    private void microscope(GuiGraphics g, int x, int y, int w, int h, JsonObject t, float time) {
        if (ChipData.obj(d, "in") == null) { choose(g, x, y + 6, w, h - 6, "Placer un prélèvement", "Aucun prélèvement dans votre inventaire. Frottez un écouvillon sur une personne, une créature ou une surface, ou faites une prise de sang."); return; }
        int R = Math.min(62, (h - 58) / 2), cx = x + R + 6, cy = y + R + 8;
        boolean here = t != null && inSample(str(t, "id"));
        Gfx.glow(g, cx - R, cy - R, 2 * R, 2 * R, R, 0x405FD6E6, 6);
        Gfx.roundRect(g, cx - R - 4, cy - R - 4, 2 * R + 8, 2 * R + 8, R + 4, 0xFF1A242A, 0xFF0A1014);
        Gfx.roundRect(g, cx - R, cy - R, 2 * R, 2 * R, R, 0xFFE8F1E4, 0xFFC9DCCB);
        float blur = Math.min(1, Math.abs(focus - sharp()) * 4.2f);
        if (!ChipData.bool(d, "on")) { Gfx.roundRect(g, cx - R, cy - R, 2 * R, 2 * R, R, 0xF0101820, 0xF0101820); small(g, "Lampe éteinte", cx - smallWidth("Lampe éteinte") / 2, cy - 3, MUTED); }
        else if (here) field(g, str(t, "look"), num(t, "seed"), cx, cy, R, time, blur);
        else small(g, "Rien d'anormal", cx - smallWidth("Rien d'anormal") / 2, cy - 3, 0xFF4A6250);
        // molette de mise au point
        int sy = cy + R + 12, sw = 2 * R;
        small(g, "Mise au point", cx - R, sy, MUTED);
        Gfx.roundRect(g, cx - R, sy + 11, sw, 4, 2, 0x70060B0F, 0x70060B0F);
        Gfx.roundRect(g, cx - R + focus * (sw - 10), sy + 8, 10, 10, 5, blur < 0.12f ? GREEN : 0xFFEAF4F7, blur < 0.12f ? GREEN : 0xFFB9CBD2);
        slide = new int[]{cx - R, sy + 5, sw, 16};
        int bx = x + 2 * R + 24, bw = w - 2 * R - 24;
        btn(g, x + w - 64, y + h - 15, 64, "Reprendre", MUTED, () -> send(act("eject")));
        if (!here) { int yy = y + 8; for (FormattedCharSequence q : wrap("Ce prélèvement est sain. Reprenez-le et cherchez ailleurs : une bouche d'air, une réserve d'eau, une personne qui tousse.", bw)) { g.drawString(font, q, bx, yy, MUTED, false); yy += 11; } return; }
        if (ChipData.bool(t, "known")) { sheet(g, bx, y + 4, bw, h - 22, t); return; }
        caps(g, blur < 0.3f ? "À quoi ça ressemble ?" : "Réglez d'abord la mise au point", bx, y + 3, blur < 0.3f ? CY : AMB);
        MedBase.Family[] F = MedBase.Family.values();
        int cw = (bw - 6) / 2, chh = Math.min(44, (h - 34) / 3 - 3);
        boolean tight = chh < 40;
        String id = str(t, "id");
        for (int i = 0; i < 6; i++) {
            int X = bx + i % 2 * (cw + 6), Y = y + 14 + i / 2 * (chh + 3), k = i;
            boolean hot = blur < 0.3f && over(X, Y, cw, chh);
            row(g, X, Y, cw, chh, 0, hot);
            float ir = Math.min(13, chh / 2f - 1.5f);
            Gfx.roundRect(g, X + 4, Y + chh / 2f - ir, 2 * ir, 2 * ir, ir, 0xFFDCE9DA, 0xFFBFD3C2);
            microbe(g, F[i].id, 1234 + i, X + 4 + ir, Y + chh / 2f, ir - 1.5f, hot ? time : 0, 0, 1);
            small(g, F[i].label, X + Math.round(2 * ir) + 9, tight ? Y + chh / 2 - 3 : Y + 5, hot ? 0xFFFFFFFF : TXT);
            if (over(X, Y, cw, chh)) hint = F[i].label + " : " + F[i].look;
            if (!tight) { int yy = Y + 15; for (String q : lines(F[i].look, cw - 40, 3)) { small(g, q, X + 35, yy, MUTED); yy += 9; } }
            if (blur < 0.3f) hit(X, Y, cw, chh, () -> { JsonObject a = act("family"); a.addProperty("id", id); a.addProperty("f", k); send(a); });
        }
    }

    private static java.util.List<String> lines(String s, int w, int max) {
        java.util.List<String> l = new java.util.ArrayList<>(); StringBuilder b = new StringBuilder();
        for (String m : s.split(" ")) { if (b.length() > 0 && smallWidth(b + " " + m) > w) { l.add(b.toString()); b.setLength(0); if (l.size() == max) return l; } b.append(b.length() == 0 ? "" : " ").append(m); }
        l.add(b.toString());
        return l;
    }

    /** Fiche d'un pathogène identifié. */
    private void sheet(GuiGraphics g, int x, int y, int w, int h, JsonObject t) {
        bold(g, trim(str(t, "name"), Math.round(w / 1.15f)), x, y, 1.15f, 0xFFFFFFFF);
        String f = fam(t).label + (num(t, "variant") > 0 ? " · souche " + (num(t, "variant") + 1) : "") + (ChipData.bool(t, "lethal") ? " · mortelle sans traitement" : "");
        small(g, trimSmall(f, w), x, y + 13, ChipData.bool(t, "lethal") ? RED : CY);
        float yy = beginList(g, "sheet", x, y + 24, w - 6, h - 24), y0 = yy;
        for (String[] s : new String[][]{{"", str(t, "desc")}, {"Symptômes", join(ChipData.arr(t, "sym"))}, {"Transmission", str(t, "trans")}, {"Cas depuis le départ", String.valueOf(num(t, "cases"))}, {"Identifiée par", str(t, "by")}}) {
            if (s[1].isEmpty()) continue;
            if (!s[0].isEmpty()) { small(g, s[0], x, Math.round(yy), FAINT); yy += 9; }
            for (FormattedCharSequence q : wrap(s[1], w - 8)) { g.drawString(font, q, x, Math.round(yy), s[0].isEmpty() ? MUTED : TXT, false); yy += 10; }
            yy += 4;
        }
        endList(g, yy - y0);
    }
    private static String join(JsonArray a) { StringBuilder b = new StringBuilder(); for (JsonElement e : a) b.append(b.length() == 0 ? "" : ", ").append(e.getAsString()); return b.toString(); }

    private int[] slide = new int[4];
    @Override
    protected boolean clicked(double x, double y) {
        if (str("k").equals("MICROSCOPE") && x >= slide[0] - 5 && x < slide[0] + slide[2] + 5 && y >= slide[1] && y < slide[1] + slide[3]) { sliding = true; focusAt(x); }
        return true;
    }
    private void focusAt(double x) { focus = (float) Math.max(0, Math.min(1, (x - slide[0] - 5) / Math.max(1, slide[2] - 10))); }
    @Override public boolean mouseDragged(double x, double y, int b, double dx, double dy) { if (sliding) { focusAt(x); return true; } return super.mouseDragged(x, y, b, dx, dy); }
    @Override public boolean mouseReleased(double x, double y, int b) { sliding = false; return super.mouseReleased(x, y, b); }
    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (str("k").equals("MICROSCOPE") && x >= slide[0] - 8 && x < slide[0] + slide[2] + 8) { focus = (float) Math.max(0, Math.min(1, focus + sy * 0.02)); return true; }
        return super.mouseScrolled(x, y, sx, sy);
    }

    /* ============================================================ incubateur */

    private void incubator(GuiGraphics g, int x, int y, int w, int h, JsonObject t, float time) {
        int top = loaded(g, x, y + 4, w);
        if (top == 0) { choose(g, x, y + 6, w, h - 6, "Placer un prélèvement", "Aucun prélèvement dans votre inventaire."); return; }
        if (ChipData.obj(d, "out") != null) return;
        boolean busy = ChipData.bool(d, "busy");
        int cur = busy && !str("job").isEmpty() ? Integer.parseInt(str("job")) : -1, good = t != null && ChipData.bool(t, "known") ? fam(t).medium : -1;
        caps(g, busy ? "Culture en cours" : "Choisir le milieu", x, y + top + 8, CY);
        int cw = (w - 12) / 3, chh = Math.min(66, (h - top - 50) / 2);
        boolean tight = chh < 44;
        for (int i = 0; i < 6; i++) {
            int X = x + i % 3 * (cw + 6), Y = y + top + 20 + i / 3 * (chh + 5), k = i;
            boolean hot = !busy && over(X, Y, cw, chh);
            row(g, X, Y, cw, chh, 0, hot || cur == i);
            float r = tight ? chh / 2f - 5 : Math.min(chh - 24, cw - 20) / 2f, cx = tight ? X + 6 + r : X + cw / 2f, cy = tight ? Y + chh / 2f : Y + 5 + r;
            int c = AG[i];
            Gfx.roundRect(g, cx - r - 2, cy - r - 2, 2 * r + 4, 2 * r + 4, r + 2, 0xFFDDE8EC, 0xFF8FA2AA);
            Gfx.roundRect(g, cx - r, cy - r, 2 * r, 2 * r, r, Gfx.mix(c, 0xFFFFFFFF, 0.35f), Gfx.mix(c, 0xFF101820, 0.25f));
            if (cur == i) {   // colonies qui s'étendent (dans le bon milieu seulement : on le voit venir)
                float p = d.has("p") ? d.get("p").getAsFloat() : 0;
                boolean grows = t != null && fam(t).medium == i;
                for (int q = 0; q < 9; q++) { double an = q * 2.4, rr = r * 0.8 * Math.sqrt(q / 9.0); float s = (grows ? 1 + p * r * 0.32f : 1) * (0.8f + 0.2f * (float) Math.sin(time * 2 + q)); Gfx.roundRect(g, (float) (cx + rr * Math.cos(an)) - s, (float) (cy + rr * Math.sin(an)) - s, 2 * s, 2 * s, s, 0xE0FFFFFF, 0xA0EAF4F7); }
            }
            String n = MedBase.MEDIA[i];
            if (tight) n = COURTS[i];
            if (tight) small(g, trimSmall(n, Math.round(cw - 2 * r - 14)), Math.round(X + 2 * r + 12), Y + chh / 2 - 3, hot ? 0xFFFFFFFF : TXT); else small(g, n, X + (cw - smallWidth(n)) / 2, Y + chh - 14, hot ? 0xFFFFFFFF : TXT);
            if (good == i) { Gfx.roundStroke(g, X, Y, cw, chh, 4, hair() * 1.5f, GREEN); String q = "convient aux " + plural(fam(t)); if (over(X, Y, cw, chh)) hint = MedBase.MEDIA[i] + " " + q + "."; if (!tight) small(g, q, X + (cw - smallWidth(q)) / 2, Y + chh - 6, GREEN); }
            if (!busy) hit(X, Y, cw, chh, () -> send("medium", "m", k));
        }
        if (busy) progress(g, x, y + h - 18, w, "Dans « " + MedBase.MEDIA[Math.max(0, cur)] + " »");
        else if (good < 0) small(g, trimSmall("Chaque famille a son milieu. Le microscope vous évite d'essayer au hasard.", w), x, y + h - 10, FAINT);
    }
    private static String plural(MedBase.Family f) { return switch (f) { case VIRUS -> "virus"; case BACTERIE -> "bactéries"; case CHAMPIGNON -> "champignons"; case PARASITE -> "parasites"; case PRION -> "prions"; default -> "nanites"; }; }

    /* ============================================================ banc d'essais */

    private void bench(GuiGraphics g, int x, int y, int w, int h, JsonObject t) {
        boolean tight = h < 160 && ChipData.obj(d, "in") != null && ChipData.obj(d, "out") == null;
        int top = tight ? -4 : loaded(g, x, y + 4, w);
        if (top == 0) { choose(g, x, y + 6, w, h - 6, "Placer une culture", "Aucune culture dans votre inventaire. L'incubateur en fait deux à partir d'un prélèvement."); if (t != null) tries(g, x + w / 2 + 10, y + 60, w / 2 - 10, h - 60, t); return; }
        int lw = Math.round(w * 0.55f), yy = y + top + 8;
        boolean busy = ChipData.bool(d, "busy"), solved = t != null && ChipData.bool(t, "solved");
        caps(g, solved ? "Formule" : "Trois agents, dans l'ordre", x, yy, CY);
        if (tight) { btn(g, x + w - 58, y - 1, 58, "Reprendre", MUTED, () -> send(act("eject"))); }
        yy += 11;
        int dh = tight ? 24 : 30, rh = tight ? 16 : 17;
        int gap = tight ? 3 : 6, sw = (lw - 2 * gap) / 3;
        JsonArray f = ChipData.arr(t, "formula");
        for (int i = 0; i < 3; i++) {
            int X = x + i * (sw + gap), a = solved ? f.get(i).getAsInt() : pick[i], k = i;
            Gfx.roundRect(g, X, yy, sw, dh, 6, a < 0 ? 0x50060B0F : al(AG[a], 0x90), a < 0 ? 0x50060B0F : al(AG[a], 0x50));
            Gfx.roundStroke(g, X, yy, sw, dh, 6, hair(), a < 0 ? 0x50BFE4EC : AG[a]);
            String n = new String[]{"1re dose", "2e dose", "3e dose"}[i], s = a < 0 ? "?" : MedBase.AGENTS[a];
            small(g, n, X + (sw - smallWidth(n)) / 2, yy + (tight ? 3 : 5), a < 0 ? FAINT : 0xD0FFFFFF); s = trimSmall(s, sw - 2); small(g, s, X + (sw - smallWidth(s)) / 2, yy + (tight ? 13 : 17), 0xFFFFFFFF);
            if (!solved && !busy) hit(X, yy, sw, dh, () -> pick[k] = -1);
        }
        yy += dh + (tight ? 6 : 8);
        if (!solved) {
            int lead = t != null && ChipData.bool(t, "known") ? fam(t).agent : -1, aw = (lw - 6) / 2;
            for (int i = 0; i < 6; i++) {
                int X = x + i % 2 * (aw + 6), Y = yy + i / 2 * rh, k = i;
                boolean used = pick[0] == i || pick[1] == i || pick[2] == i;
                Gfx.roundRect(g, X, Y, aw, 14, 7, al(AG[i], used ? 0x28 : over(X, Y, aw, 14) ? 0x90 : 0x58), al(AG[i], used ? 0x18 : 0x38));
                Gfx.roundRect(g, X + 4, Y + 4, 6, 6, 3, AG[i], AG[i]);
                small(g, trimSmall(MedBase.AGENTS[i], aw - (lead == i ? 23 : 15)), X + 12, Y + 4, used ? FAINT : TXT);
                if (lead == i) icon(g, Icon.CHECK, X + aw - 11, Y + 3, 8, used ? FAINT : 0xFFFFFFFF);
                if (over(X, Y, aw, 14)) hint = lead == i ? MedBase.AGENTS[i] + " agit sur toute cette famille : il est forcément dans la formule." : MedBase.AGENTS[i] + " : essayez-le, le journal dira s'il fait partie de la formule.";
                if (!used && !busy) hit(X, Y, aw, 14, () -> { for (int q = 0; q < 3; q++) if (pick[q] < 0) { pick[q] = k; break; } });
            }
            yy += 3 * rh + 4;
            boolean ready = pick[0] >= 0 && pick[1] >= 0 && pick[2] >= 0;
            int re = num(d, "reagents");
            if (busy) progress(g, x, yy, lw, "Essai en cours");
            else btn(g, x, yy, lw, re < 1 ? "Il manque des réactifs" : ready ? tight ? "Tester (" + re + " réactifs)" : "Tester (1 dose de réactifs, " + re + " en stock)" : "Choisissez trois agents", ready && re > 0 ? GREEN : FAINT, () -> {
                if (!ready) return;
                JsonObject a = act("try"); a.addProperty("a", pick[0]); a.addProperty("b", pick[1]); a.addProperty("c", pick[2]); send(a);
            });
        } else for (FormattedCharSequence q : wrap("Passez au synthétiseur pour produire traitements et vaccins.", lw)) { g.drawString(font, q, x, yy, MUTED, false); yy += 11; }
        if (t != null) tries(g, x + lw + 12, y + top + (tight ? 21 : 8), w - lw - 12, h - top - (tight ? 21 : 8), t);
    }

    /** Journal des essais, partagé par tout le labo : pastille pleine, bonne place ; anneau, à déplacer ; point gris, sans effet. */
    private void tries(GuiGraphics g, int x, int y, int w, int h, JsonObject t) {
        JsonArray l = ChipData.arr(t, "tries");
        caps(g, "Essais (" + l.size() + ")", x, y, CY);
        int fy = y + h - 29;
        float yy = beginList(g, "tries", x, y + 11, w - 6, h - 44);
        for (int i = l.size() - 1, k = 0; i >= 0; i--, k++) {
            JsonArray a = l.get(i).getAsJsonArray();
            int Y = Math.round(yy) + k * 16;
            row(g, x, Y, w - 6, 14, 0, false);
            for (int q = 0; q < 3; q++) Gfx.roundRect(g, x + 5 + q * 13, Y + 3, 9, 8, 3, AG[a.get(q).getAsInt()], Gfx.mix(AG[a.get(q).getAsInt()], 0xFF000000, 0.25f));
            int ok = a.get(3).getAsInt(), off = a.get(4).getAsInt();
            for (int q = 0; q < 3; q++) pip(g, x + 52 + q * 12, Y + 7, q < ok ? 2 : q < ok + off ? 1 : 0);
        }
        endList(g, l.size() * 16);
        String[] leg = {"sans effet", "autre dose", "bonne dose"};
        for (int i = 0; i < 3; i++) { pip(g, x + 5, fy + 4 + (2 - i) * 10, i); small(g, trimSmall(leg[i], w - 16), x + 13, fy + 1 + (2 - i) * 10, MUTED); }
    }

    private static final String[] COURTS = {"Cellules", "Gélose", "Bouillon", "Sang", "Protéines", "Métal"};
    private static void pip(GuiGraphics g, float x, float y, int k) {
        if (k == 2) Gfx.roundRect(g, x - 3.5f, y - 3.5f, 7, 7, 3.5f, GREEN, GREEN);
        else if (k == 1) Gfx.roundStroke(g, x - 3, y - 3, 6, 6, 3, hair() * 1.6f, AMB);
        else Gfx.roundRect(g, x - 1.2f, y - 1.2f, 2.4f, 2.4f, 1.2f, FAINT, FAINT);
    }

    /* ============================================================ synthétiseur, analyseur */

    private void synth(GuiGraphics g, int x, int y, int w, int h, JsonObject t) {
        int top = loaded(g, x, y + 4, w);
        if (t == null) { int yy = y + top + 10; for (FormattedCharSequence q : wrap("Choisissez un pathogène dans la base, à gauche.", w)) { g.drawString(font, q, x, yy, MUTED, false); yy += 11; } return; }
        int yy = y + top + 8;
        bold(g, trim(str(t, "name"), Math.round(w / 1.2f)), x, yy, 1.2f, TXT);
        yy += 16;
        boolean solved = ChipData.bool(t, "solved"), busy = ChipData.bool(d, "busy");
        if (!solved) { for (FormattedCharSequence q : wrap("Formule encore inconnue pour cette souche. " + str(t, "next"), w)) { g.drawString(font, q, x, yy, MUTED, false); yy += 11; } return; }
        JsonArray f = ChipData.arr(t, "formula");
        for (int i = 0; i < 3; i++) { int a = f.get(i).getAsInt(), sw = (w - 12) / 3, X = x + i * (sw + 6); Gfx.roundRect(g, X, yy, sw, 16, 8, al(AG[a], 0x90), al(AG[a], 0x50)); String n = (i + 1) + " · " + MedBase.AGENTS[a]; small(g, n, X + (sw - smallWidth(n)) / 2, yy + 5, 0xFFFFFFFF); }
        yy += 24;
        String id = str(t, "id");
        if (busy) { progress(g, x, yy + 4, w, str("job").startsWith("vac") ? "Production de deux vaccins" : "Production de trois traitements"); return; }
        int cw = (w - 8) / 2;
        Object[][] p = {{"Traitement", "3 doses en 1 min", "Soigne une personne déjà malade.", false}, {"Vaccin", "2 doses en 1 min 30", "Protège une personne saine.", true}};
        for (int i = 0; i < 2; i++) {
            int X = x + i * (cw + 8); boolean vac = (boolean) p[i][3];
            int bo = num(d, "bottles"), re = num(d, "reagents"), cu = num(d, "cultures");
            boolean ok = bo > 0 && re > 0 && (!vac || cu > 0);
            Gfx.roundRect(g, X, yy, cw, 78, 7, 0x28BFE4EC, 0x16BFE4EC);
            text(g, (String) p[i][0], X + 8, yy + 7, TXT); small(g, (String) p[i][1], X + 8, yy + 19, CY);
            int ly = yy + 29; for (String q : lines((String) p[i][2], cw - 14, 2)) { small(g, q, X + 8, ly, MUTED); ly += 9; }
            String need = "Fiole " + mark(bo) + "  Réactifs " + mark(re) + (vac ? "  Culture " + mark(cu) : "");
            small(g, trimSmall(need, cw - 12), X + 8, yy + 50, ok ? MUTED : AMB);
            btn(g, X + 6, yy + 60, cw - 12, "Produire", ok ? GREEN : FAINT, () -> { JsonObject a = act("make"); a.addProperty("id", id); a.addProperty("vac", vac); send(a); });
        }
    }
    private static String mark(int n) { return n > 0 ? "✔" : "✘"; }

    private void analyzer(GuiGraphics g, int x, int y, int w, int h, JsonObject t) {
        int top = loaded(g, x, y + 4, w);
        if (top == 0) { choose(g, x, y + 6, w, h - 6, "Placer une prise de sang", "Aucune prise de sang dans votre inventaire. L'analyse dit en trente secondes si une personne est malade, de quoi et à quel stade."); return; }
        if (ChipData.bool(d, "busy")) progress(g, x, y + top + 12, w, "Analyse en cours");
        if (t != null && ChipData.bool(t, "known")) sheet(g, x, y + top + 34, w, h - top - 36, t);
    }

    /* ============================================================ microbes dessinés */

    /** Champ du microscope : plusieurs individus qui dérivent, plus ou moins nets. */
    private static void field(GuiGraphics g, String look, int seed, float cx, float cy, float R, float t, float blur) {
        java.util.Random r = new java.util.Random(seed);
        int n = switch (look) { case "parasite" -> 3; case "champignon", "prion" -> 4; default -> 7; };
        int copies = blur < 0.08f ? 1 : 4;
        for (int i = 0; i < n; i++) {
            double a0 = r.nextDouble() * 6.28, d0 = R * 0.62 * Math.sqrt((i + 0.4) / n), w = (r.nextDouble() - 0.5) * 0.25;
            float s = R * (look.equals("parasite") ? 0.36f : look.equals("champignon") ? 0.32f : 0.2f) * (0.8f + r.nextFloat() * 0.4f);
            boolean still = look.equals("prion");
            float x = (float) (cx + d0 * Math.cos(a0 + (still ? 0 : t * w)) + (still ? 0 : Math.sin(t * 0.7 + i * 2) * 3)), y = (float) (cy + d0 * Math.sin(a0 + (still ? 0 : t * w)) + (still ? 0 : Math.cos(t * 0.6 + i) * 3));
            for (int c = 0; c < copies; c++) { double q = c * Math.PI / 2 + i; microbe(g, look, seed + i * 77, x + (float) Math.cos(q) * blur * 9, y + (float) Math.sin(q) * blur * 9, s, still ? 0 : t + i, copies == 1 ? 0 : 1, copies == 1 ? 1f : 0.34f * (1 - blur * 0.6f)); }
        }
    }

    /** Un individu d'une famille, de rayon s. soft : sans détail (image floue). */
    static void microbe(GuiGraphics g, String look, int seed, float x, float y, float s, float t, int soft, float alpha) {
        java.util.Random r = new java.util.Random(seed);
        float hue = switch (look) { case "virus" -> 0.62f; case "bactérie" -> 0.40f; case "champignon" -> 0.10f; case "parasite" -> 0.99f; case "prion" -> 0.76f; default -> 0.02f; } + (r.nextFloat() - 0.5f) * 0.08f;
        float sat = look.equals("nanite") ? 0.55f : 0.5f;
        int c = Gfx.a(0xFF000000 | java.awt.Color.HSBtoRGB(hue, sat, 0.62f), alpha), dk = Gfx.a(0xFF000000 | java.awt.Color.HSBtoRGB(hue, sat + 0.15f, 0.34f), alpha), li = Gfx.a(0xFF000000 | java.awt.Color.HSBtoRGB(hue, sat * 0.5f, 0.92f), alpha);
        double rot = r.nextDouble() * 6.28 + Math.sin(t * 0.8) * 0.4;
        float px = Math.max(hair(), s * 0.09f);
        switch (look) {
            case "virus" -> {
                int n = 11;
                for (int i = 0; i < n; i++) { double a = rot + i * 6.283 / n; float cx = (float) Math.cos(a), cy = (float) Math.sin(a); Gfx.line(g, x + cx * s * 0.6f, y + cy * s * 0.6f, x + cx * s * 0.95f, y + cy * s * 0.95f, px * gs(), dk, dk); if (soft == 0) Gfx.roundRect(g, x + cx * s - s * 0.1f, y + cy * s - s * 0.1f, s * 0.2f, s * 0.2f, s * 0.1f, dk, dk); }
                Gfx.roundRect(g, x - s * 0.68f, y - s * 0.68f, s * 1.36f, s * 1.36f, s * 0.68f, c, dk); if (soft == 0) Gfx.roundRect(g, x - s * 0.36f, y - s * 0.42f, s * 0.4f, s * 0.36f, s * 0.18f, li, c);
            }
            case "bactérie" -> {
                boolean rod = r.nextBoolean(); int n = rod ? 2 : 4;
                for (int i = 0; i < n; i++) {
                    float k = (i - (n - 1) / 2f) * (rod ? 0.95f : 0.52f) * s, bx = x + (float) Math.cos(rot) * k, by = y + (float) Math.sin(rot) * k + (float) Math.sin(t * 3 + i) * s * 0.06f;
                    if (rod) { float ex = (float) Math.cos(rot) * s * 0.34f, ey = (float) Math.sin(rot) * s * 0.34f; Gfx.line(g, bx - ex, by - ey, bx + ex, by + ey, s * 0.5f * gs(), dk, dk); Gfx.line(g, bx - ex, by - ey, bx + ex, by + ey, s * 0.34f * gs(), c, c); if (soft == 0) Gfx.line(g, bx - ex * 0.7f, by - ey * 0.7f - s * 0.07f, bx + ex * 0.4f, by + ey * 0.4f - s * 0.07f, s * 0.08f * gs(), li, li); }
                    else { Gfx.roundRect(g, bx - s * 0.3f, by - s * 0.3f, s * 0.6f, s * 0.6f, s * 0.3f, c, dk); if (soft == 0) Gfx.roundRect(g, bx - s * 0.16f, by - s * 0.18f, s * 0.16f, s * 0.14f, s * 0.07f, li, li); }
                }
                if (soft == 0 && rod) for (int i = 0; i < 2; i++) wave(g, x - (float) Math.cos(rot) * s * 0.85f, y - (float) Math.sin(rot) * s * 0.85f, rot + Math.PI + (i - 0.5) * 0.7, s * 0.7f, t * 6 + i, dk, px * 0.7f);
            }
            case "champignon" -> {
                for (int i = 0; i < 4; i++) {
                    double a = rot + i * 1.57 + r.nextDouble() * 0.5; float lx = x, ly = y, w = s * 0.16f;
                    for (int k = 0; k < 4; k++) { a += (r.nextDouble() - 0.5) * 0.8; float nx = lx + (float) Math.cos(a) * s * 0.3f, ny = ly + (float) Math.sin(a) * s * 0.3f; Gfx.line(g, lx, ly, nx, ny, w * gs(), k % 2 == 0 ? dk : c, k % 2 == 0 ? c : dk); lx = nx; ly = ny; w *= 0.8f; if (k == 1) { double b = a + 0.9; Gfx.line(g, lx, ly, lx + (float) Math.cos(b) * s * 0.34f, ly + (float) Math.sin(b) * s * 0.34f, w * gs(), c, dk); } }
                    float q = s * 0.17f * (1 + 0.1f * (float) Math.sin(t * 2 + i)); Gfx.roundRect(g, lx - q, ly - q, 2 * q, 2 * q, q, li, c); if (soft == 0) Gfx.roundStroke(g, lx - q, ly - q, 2 * q, 2 * q, q, px, dk);
                }
            }
            case "parasite" -> {
                int n = 13; float lx = 0, ly = 0;
                for (int i = 0; i < n; i++) {
                    float u = (i / (n - 1f) - 0.5f) * 2, off = (float) Math.sin(u * 3.2 + t * 2.2) * s * 0.32f, bx = x + (float) (Math.cos(rot) * u * s - Math.sin(rot) * off), by = y + (float) (Math.sin(rot) * u * s + Math.cos(rot) * off), w = s * 0.2f * (float) Math.sqrt(Math.max(0.12, 1 - u * u * 0.85));
                    Gfx.roundRect(g, bx - w, by - w, 2 * w, 2 * w, w, i % 2 == 0 ? c : li, dk); lx = bx; ly = by;
                }
                if (soft == 0) { Gfx.roundRect(g, lx - s * 0.05f, ly - s * 0.05f, s * 0.1f, s * 0.1f, s * 0.05f, 0xFF201018, 0xFF201018); }
            }
            case "prion" -> {
                for (int i = 0; i < 5; i++) {
                    float ox = (i - 2) * s * 0.10f, oy = (i - 2) * s * 0.32f, w = s * 0.8f, h = s * 0.13f, k = s * 0.22f;
                    Gfx.quad2(g, x - w + ox + k, y + oy - h, x + w + ox + k, y + oy - h, x + w + ox - k, y + oy + h, x - w + ox - k, y + oy + h, i % 2 == 0 ? c : li, dk);
                }
            }
            default -> {
                float[] sx = new float[3], sy = new float[3];
                for (int i = 0; i < 3; i++) { double a = rot + i * 2.094; sx[i] = x + (float) Math.cos(a) * s * 0.58f; sy[i] = y + (float) Math.sin(a) * s * 0.58f; }
                for (int i = 0; i < 3; i++) Gfx.line(g, sx[i], sy[i], sx[(i + 1) % 3], sy[(i + 1) % 3], px * gs(), dk, dk);
                for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) { double a = rot * 2 + k * 1.047 + Math.floor(t * 1.5 + i) * 0.26; float ex = (float) Math.cos(a) * s * 0.34f, ey = (float) Math.sin(a) * s * 0.34f; Gfx.line(g, sx[i] - ex, sy[i] - ey, sx[i] + ex, sy[i] + ey, s * 0.12f * gs(), li, c); }
            }
        }
    }

    /** Épaisseur en pixels réels d'une longueur d'interface. */
    private static float gs() { return Gfx.scale(); }

    private static void wave(GuiGraphics g, float x, float y, double a, float len, float t, int c, float w) {
        float lx = x, ly = y;
        for (int i = 1; i <= 6; i++) { float u = i / 6f, o = (float) Math.sin(u * 7 + t) * len * 0.12f, nx = x + (float) (Math.cos(a) * u * len - Math.sin(a) * o), ny = y + (float) (Math.sin(a) * u * len + Math.cos(a) * o); Gfx.line(g, lx, ly, nx, ny, w * gs(), c, c); lx = nx; ly = ny; }
    }
}
