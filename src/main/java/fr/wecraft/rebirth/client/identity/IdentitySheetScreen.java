package fr.wecraft.rebirth.client.identity;

import java.util.List;
import java.util.Locale;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.ui.TextField;
import fr.wecraft.rebirth.client.ui.Ui;
import fr.wecraft.rebirth.identity.IdentitySheet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import org.lwjgl.glfw.GLFW;

/**
 * Fiche d'identité de première connexion : prénom, nom, sexe, âge, taille (1,50 à 2,00 m), corpulence, lieu de
 * naissance, avec l'aperçu du personnage à sa taille et sa carrure à côté d'une toise. Dessinée à la main (police
 * lisse, coins arrondis) et mise à l'échelle de l'écran. Une fois enregistrée, la fiche ne se change plus.
 */
public class IdentitySheetScreen extends Screen {
    // Palette
    private static final int PANEL = 0xF20D1726, PANEL_EDGE = 0xFF1E2B3D, FIELD = 0xFF0A1220, FIELD_EDGE = 0xFF1F2E42,
            FOCUS = 0xFF4A78E8, ERR = 0xFFE5566A, TEXT = 0xFFE3EAF3, LABEL = 0xFF8C9BB0, MUTED = 0xFF6F7F95,
            BLUE = 0xFF2F5BC9, BLUE_HI = 0xFF4A78E8, SEL = 0xFF1C3570, AMBER = 0xFFE3A24A, CARD = 0xC00B1421;
    private static final int W = 470, H = 372;

    private final JsonObject init;
    private final int minCm, maxCm, minAge, maxAge;
    private final TextField first, last, age, place, other;
    private List<TextField> fields;
    /** 0 homme, 1 femme, 2 autre (précisé dans le champ). */
    private int sex;
    private int build = 1;
    private double height01;
    private boolean dragging;
    private String problem = "";
    private float s = 1, ox, oy;
    private RemotePlayer model;

    // Mise en page (coordonnées de la fiche)
    private static final int L = 22, COL = 256, GAP = 10, HALF = (COL - GAP) / 2, R0 = 290, R1 = W - 22;
    /** Sexe : deux cases, puis « Autre », assez large pour écrire dedans ; l'âge prend le reste. */
    private static final int SEX_W = 190, SEX_C = 47, AGE_X = L + SEX_W + GAP;
    private static final int Y_NAME = 80, Y_SEX = 126, Y_HEIGHT = 172, Y_BUILD = 228, Y_PLACE = 274, FIELD_H = 24;

    public IdentitySheetScreen(JsonObject o) {
        super(Component.literal("Fiche d'identité"));
        init = o;
        minCm = o.get("minCm").getAsInt();
        maxCm = o.get("maxCm").getAsInt();
        minAge = o.has("minAge") ? o.get("minAge").getAsInt() : 18;
        maxAge = o.has("maxAge") ? o.get("maxAge").getAsInt() : 80;
        height01 = (175.0 - minCm) / (maxCm - minCm);
        first = new TextField(L, Y_NAME, HALF, FIELD_H, Ui.UI);
        last = new TextField(L + HALF + GAP, Y_NAME, HALF, FIELD_H, Ui.UI);
        age = new TextField(AGE_X, Y_SEX, COL - SEX_W - GAP, FIELD_H, Ui.UI);
        other = new TextField(L + 2 + 2 * SEX_C, Y_SEX + 2, SEX_W - 4 - 2 * SEX_C, FIELD_H - 4, Ui.UI);
        place = new TextField(L, Y_PLACE, COL, FIELD_H, Ui.UI);
        first.max = 20; last.max = 24; place.max = 40; age.max = 2; other.max = IdentitySheet.SEX_MAX;
        age.allow = Character::isDigit;
        first.placeholder = "Prénom"; last.placeholder = "Nom"; age.placeholder = minAge + " à " + maxAge; other.placeholder = "Précisez…"; place.placeholder = "Station, colonie, planète…";
        first.set(o.has("first") ? o.get("first").getAsString() : "");
        last.set(o.has("last") ? o.get("last").getAsString() : "");
        age.set("30");
        first.focused = true;
        layout();
    }

    /** Champs actifs, dans l'ordre de la touche Tab. */
    private void layout() { fields = sex == 2 ? List.of(first, last, other, age, place) : List.of(first, last, age, place); }

    private void sex(int v) {
        sex = v;
        if (v != 2) { other.focused = false; other.error = false; problem = ""; }
        layout();
    }

    private int cm() { return (int) Math.round(minCm + height01 * (maxCm - minCm)); }

    @Override
    protected void init() {
        s = Math.min(1.6f, Math.min((width - 16f) / W, (height - 16f) / H));
        ox = (width - W * s) / 2f;
        oy = (height - H * s) / 2f;
        if (model == null && minecraft != null && minecraft.level != null && minecraft.player != null) {
            model = new RemotePlayer(minecraft.level, minecraft.player.getGameProfile());
            for (EquipmentSlot e : EquipmentSlot.values())
                if (e.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) model.setItemSlot(e, minecraft.player.getItemBySlot(e).copy());
        }
    }

    private double vx(double mx) { return (mx - ox) / s; }
    private double vy(double my) { return (my - oy) / s; }

    // ------------------------------------------------------------------ dessin

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xC0050A12, 0xE0020408);
        double x = vx(mx), y = vy(my);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(s, s, 1);
        // panneau
        Ui.rrect(g, 4, 6, W + 4, H + 6, 14, 0x55000000);
        Ui.rbox(g, 0, 0, W, H, 14, PANEL, PANEL_EDGE);
        // en-tête : pictogramme, titre, sous-titre
        Ui.rbox(g, L, 18, L + 30, 48, 8, 0xFF13223A, 0xFF22385A);
        Ui.ring(g, L + 15, 28.5f, 4.5f, 1.4f, 0xFF8FB0E8, null);
        Ui.ring(g, L + 15, 41f, 8f, 1.4f, 0xFF8FB0E8, new int[]{L + 5, 34, L + 26, 41});
        Ui.text(g, "FICHE D'IDENTITÉ", L + 42, 18, 0xFFC9D4E3, Ui.TITLE, 1.2f);
        Ui.text(g, "Votre personnage, tel que le registre du Meridian le connaîtra", L + 42, 38, MUTED, Ui.UI);
        g.fill(L, 60, W - L, 61, 0xFF1A2738);
        // colonne de gauche
        label(g, "PRÉNOM", first.x, Y_NAME - 11);
        label(g, "NOM", last.x, Y_NAME - 11);
        for (TextField f : fields) if (f != other) f.render(g, FIELD, FIELD_EDGE, FOCUS, ERR, TEXT, MUTED);
        label(g, "SEXE", L, Y_SEX - 11);
        label(g, "ÂGE", age.x, Y_SEX - 11);
        sexes(g, x, y);
        label(g, "TAILLE", L, Y_HEIGHT - 11);
        slider(g, x, y);
        label(g, "CORPULENCE", L, Y_BUILD - 11);
        segmented(g, L, Y_BUILD, COL, new String[]{"Mince", "Moyenne", "Forte"}, build, x, y);
        label(g, "LIEU DE NAISSANCE (FACULTATIF)", L, Y_PLACE - 11);
        boolean hov = x >= L && x < R1 && y >= H - 36 && y < H - 12;
        // note et bouton sous les deux colonnes
        int ny = Y_PLACE + FIELD_H + 8;
        Ui.rbox(g, L, ny, R1, ny + 22, 7, 0xFF0E192A, 0xFF1E2C42);
        docIcon(g, L + 10, ny + 5);
        String note = problem.isEmpty() ? "Tout figurera sur votre carte d'identité et vos papiers. Une fois enregistré, cela ne se change plus." : problem;
        float nk = Math.min(1, (R1 - L - 36) / Ui.width(note, Ui.UI, 0));
        g.pose().pushPose();
        g.pose().translate(L + 26, ny + 7.5f + 4 * (1 - nk), 0); g.pose().scale(nk, nk, 1);
        Ui.text(g, note, 0, 0, problem.isEmpty() ? 0xFFB6C2D2 : ERR, Ui.UI);
        g.pose().popPose();
        int by0 = H - 36, by1 = H - 12;
        Ui.rrect(g, L, by0 + 2, R1, by1 + 2, 8, 0x40000000);
        Ui.rbox(g, L, by0, R1, by1, 8, hov ? 0xFF3767DA : BLUE, BLUE_HI);
        g.fillGradient(L + 2, by0 + 1, R1 - 2, by0 + 8, 0x22FFFFFF, 0x00FFFFFF);
        Ui.centered(g, "✓  Enregistrer mon identité", (L + R1) / 2f, by0 + 8, 0xFFEFF3FF, Ui.SEMI, 0.3f);
        // colonne de droite : toise
        ruler(g);
        g.pose().popPose();
        preview(g, mx, my);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 200);
        g.pose().scale(s, s, 1);
        heightTag(g);
        g.pose().popPose();
    }

    private void label(GuiGraphics g, String s, float x, float y) { Ui.text(g, s, x, y, LABEL, Ui.LABEL, 1.1f); }

    private void sexes(GuiGraphics g, double mx, double my) {
        int y = Y_SEX;
        Ui.rbox(g, L, y, L + SEX_W, y + FIELD_H, 6, FIELD, FIELD_EDGE);
        String[] opts = {"Homme", "Femme", "Autre"};
        for (int i = 0; i < 3; i++) {
            int a = L + 2 + i * SEX_C, b = i == 2 ? L + SEX_W - 2 : a + SEX_C;
            boolean on = i == sex, hov = mx >= a && mx < b && my >= y && my < y + FIELD_H;
            if (i == 2 && on) { other.render(g, SEL, BLUE_HI, FOCUS, ERR, 0xFFEAF0FF, 0xFF9DB4D8); continue; }
            if (on) Ui.rbox(g, a, y + 2, b, y + FIELD_H - 2, 5, SEL, BLUE_HI);
            else if (hov) Ui.rrect(g, a, y + 2, b, y + FIELD_H - 2, 5, 0xFF111D30);
            Ui.centered(g, opts[i], (a + b) / 2f, y + 8, on ? 0xFFEAF0FF : 0xFFA3B1C4, on ? Ui.SEMI : Ui.UI, 0);
        }
    }

    private void segmented(GuiGraphics g, int x, int y, int w, String[] opts, int sel, double mx, double my) {
        Ui.rbox(g, x, y, x + w, y + FIELD_H, 6, FIELD, FIELD_EDGE);
        int n = opts.length, cw = (w - 4) / n;
        for (int i = 0; i < n; i++) {
            int a = x + 2 + i * cw, b = i == n - 1 ? x + w - 2 : a + cw;
            boolean on = i == sel, hov = mx >= a && mx < b && my >= y && my < y + FIELD_H;
            if (on) Ui.rbox(g, a, y + 2, b, y + FIELD_H - 2, 5, SEL, BLUE_HI);
            else if (hov) Ui.rrect(g, a, y + 2, b, y + FIELD_H - 2, 5, 0xFF111D30);
            Ui.centered(g, opts[i], (a + b) / 2f, y + 8, on ? 0xFFEAF0FF : 0xFFA3B1C4, on ? Ui.SEMI : Ui.UI, 0);
        }
    }

    private int knobX() { return (int) (L + 4 + height01 * (COL - 8)); }

    private void slider(GuiGraphics g, double mx, double my) {
        int y = Y_HEIGHT;
        Ui.rbox(g, L, y, L + COL, y + FIELD_H, 6, FIELD, FIELD_EDGE);
        int k = knobX();
        Ui.rrect(g, L + 1, y + 1, Math.max(L + 12, k + 4), y + FIELD_H - 1, 5, BLUE);
        g.fillGradient(L + 2, y + 2, k + 2, y + 8, 0x22FFFFFF, 0x00FFFFFF);
        Ui.rrect(g, k - 1, y + 5, k + 2, y + FIELD_H - 5, 1, 0xFFEFF3FF);
        // valeur dans la partie libre de la barre (jamais sous le curseur)
        float vx = k < L + COL / 2 ? (k + L + COL) / 2f : (L + k) / 2f;
        Ui.centered(g, String.format(Locale.FRANCE, "%.2f m", cm() / 100.0), vx, y + 8, 0xFFF2F5FA, Ui.SEMI, 0);
        Ui.text(g, String.format(Locale.FRANCE, "%.2f m", minCm / 100.0), L, y + FIELD_H + 4, MUTED, Ui.UI);
        Ui.right(g, String.format(Locale.FRANCE, "%.2f m  ·  2 blocs, le maximum", maxCm / 100.0), L + COL, y + FIELD_H + 4, MUTED, Ui.UI, 0);
    }

    private void docIcon(GuiGraphics g, int x, int y) {
        Ui.rbox(g, x, y, x + 9, y + 12, 2, 0xFF0E192A, 0xFF9DB4D8);
        g.fill(x + 2, y + 4, x + 7, y + 5, 0xFF9DB4D8);
        g.fill(x + 2, y + 6, x + 7, y + 7, 0xFF9DB4D8);
        g.fill(x + 2, y + 8, x + 6, y + 9, 0xFF9DB4D8);
    }

    // Toise : zone (coordonnées de la fiche)
    private int rTop() { return Y_NAME - 11; }
    private int rBottom() { return Y_PLACE + FIELD_H; }
    private int base() { return rBottom() - 16; }
    private int scaleH() { return base() - (rTop() + 30); }
    private float yAt(int cmv) { return base() - cmv * (float) scaleH() / 200f; }

    private void ruler(GuiGraphics g) {
        int x0 = R0, x1 = R1, top = rTop(), bottom = rBottom();
        Ui.rbox(g, x0, top, x1, bottom, 10, CARD, 0xFF1A283A);
        int axis = x0 + 30;
        g.fill(axis, (int) yAt(200) - 4, axis + 1, base() + 1, 0xFF3A4A60);
        g.fill(x0 + 12, base(), x1 - 12, base() + 1, 0xFF3A4A60);
        for (int c = 0; c <= 200; c += 10) {
            int yy = Math.round(yAt(c));
            boolean major = c % 50 == 0;
            g.fill(axis - (major ? 6 : 3), yy, axis, yy + 1, major ? 0xFF7D8DA3 : 0xFF3F4F66);
            if (major && c > 0) Ui.right(g, c == 200 ? "2 m" : c == 100 ? "1" : String.format(Locale.FRANCE, "%s", c / 100.0).replace('.', ','), axis - 8, yy - 3.5f, 0xFF8A99AE, Ui.UI, 0);
        }
        // limite 2 m (pointillés)
        int ym = Math.round(yAt(200));
        for (int xx = axis + 2; xx < x1 - 10; xx += 6) g.fill(xx, ym, Math.min(xx + 3, x1 - 10), ym + 1, AMBER);
        Ui.text(g, "2 BLOCS · MAX", axis + 10, ym - 10, AMBER, Ui.LABEL, 0.8f);
        // taille choisie
        int yc = Math.round(yAt(cm()));
        g.fill(axis + 1, yc, x1 - 10, yc + 1, BLUE_HI);
    }

    private void heightTag(GuiGraphics g) {
        int x1 = R1, yc = Math.round(yAt(cm()));
        String t = String.format(Locale.FRANCE, "%.2f m", cm() / 100.0);
        int tw = (int) Ui.width(t, Ui.SEMI, 0) + 10;
        Ui.rbox(g, x1 - 10 - tw, yc - 7, x1 - 10, yc + 7, 4, 0xFF1B3266, BLUE_HI);
        Ui.text(g, t, x1 - 5 - tw, yc - 3.5f, 0xFFEAF0FF, Ui.SEMI);
    }

    /** Personnage à l'échelle de la toise, debout, carrure appliquée. Dessiné hors de la mise à l'échelle (découpe exacte). */
    private void preview(GuiGraphics g, int mx, int my) {
        if (model == null) return;
        float want = scaleH() * (cm() / 200f) * s;               // hauteur à l'écran
        int size = Math.max(4, Math.round(want / 1.8f));
        float cx = ox + ((R0 + 30 + R1 - 10) / 2f) * s;
        float baseY = oy + base() * s;
        float wscale = new float[]{0.9f, 1f, 1.12f}[build];
        int boxH = Math.round(1.8f * size);
        g.pose().pushPose();
        g.pose().translate(cx, baseY, 0);
        g.pose().scale(wscale, 1f, 1f);
        g.pose().translate(-cx, -baseY, 0);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, (int) cx - 60, (int) baseY - boxH, (int) cx + 60, (int) baseY, size, 0f, mx, my, model);
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ saisie

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double x = vx(mx), y = vy(my);
        for (TextField f : fields) { f.focused = f.inside(x, y); if (f.focused) f.click(x); }
        // sexe
        if (y >= Y_SEX && y < Y_SEX + FIELD_H && x >= L && x < L + SEX_W) {
            int v = (int) Math.min(2, Math.max(0, (x - L - 2) / SEX_C));
            if (v != sex) { sex(v); click(); }
            if (v == 2) { other.focused = true; other.click(x); }
            return true;
        }
        // corpulence
        if (y >= Y_BUILD && y < Y_BUILD + FIELD_H && x >= L && x < L + COL) { build = (int) Math.min(2, (x - L) / (COL / 3.0)); click(); return true; }
        // taille
        if (y >= Y_HEIGHT && y < Y_HEIGHT + FIELD_H && x >= L && x < L + COL) { dragging = true; drag(x); return true; }
        // bouton
        if (x >= L && x < R1 && y >= H - 36 && y < H - 12) { submit(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragging) { drag(vx(mx)); return true; }
        return super.mouseDragged(mx, my, b, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) { dragging = false; return super.mouseReleased(mx, my, b); }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        double x = vx(mx), y = vy(my);
        if (y >= Y_HEIGHT && y < Y_HEIGHT + FIELD_H) { height01 = Math.max(0, Math.min(1, height01 + Math.signum(sy) / (maxCm - minCm))); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private void drag(double x) { height01 = Math.max(0, Math.min(1, (x - L - 4) / (COL - 8))); }

    private void click() {
        if (minecraft != null) minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1f, 0.5f));
    }

    @Override
    public boolean charTyped(char ch, int mod) {
        for (TextField f : fields) if (f.charTyped(ch)) { problem = ""; f.error = false; return true; }
        return super.charTyped(ch, mod);
    }

    @Override
    public boolean keyPressed(int key, int sc, int mod) {
        if (key == GLFW.GLFW_KEY_TAB) {
            int i = 0;
            for (int k = 0; k < fields.size(); k++) if (fields.get(k).focused) i = k;
            for (TextField f : fields) f.focused = false;
            fields.get((i + (hasShiftDown() ? fields.size() - 1 : 1)) % fields.size()).focused = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { submit(); return true; }
        if (key == GLFW.GLFW_KEY_LEFT && fields.stream().noneMatch(f -> f.focused)) { height01 = Math.max(0, height01 - 1.0 / (maxCm - minCm)); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT && fields.stream().noneMatch(f -> f.focused)) { height01 = Math.min(1, height01 + 1.0 / (maxCm - minCm)); return true; }
        for (TextField f : fields) if (f.key(key)) return true;
        return key == GLFW.GLFW_KEY_ESCAPE || super.keyPressed(key, sc, mod);
    }

    private void submit() {
        first.error = first.value.isBlank();
        last.error = last.value.isBlank();
        int a;
        try { a = Integer.parseInt(age.value); } catch (NumberFormatException e) { a = -1; }
        age.error = a < minAge || a > maxAge;
        other.error = sex == 2 && other.value.isBlank();
        if (first.error || last.error) { problem = "Indiquez un prénom et un nom."; return; }
        if (other.error) { problem = "Précisez le sexe (" + IdentitySheet.SEX_MAX + " caractères au plus)."; return; }
        if (age.error) { problem = "L'âge doit être compris entre " + minAge + " et " + maxAge + " ans."; return; }
        JsonObject o = ClientIdentity.act("idsheet");
        o.addProperty("first", first.value.trim());
        o.addProperty("last", last.value.trim());
        o.addProperty("sex", sex == 2 ? "A" : sex == 1 ? "F" : "H");
        if (sex == 2) o.addProperty("sexText", other.value.trim());
        o.addProperty("age", a);
        o.addProperty("height", cm());
        o.addProperty("build", build);
        o.addProperty("place", place.value.trim());
        ClientIdentity.send(o);
        if (minecraft != null) minecraft.setScreen(null);
    }

    /** Capture de contrôle : « Autre » choisi et rempli. */
    public void demoOther(String text) { sex(2); other.set(text); }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}
}
