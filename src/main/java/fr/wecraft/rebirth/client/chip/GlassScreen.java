package fr.wecraft.rebirth.client.chip;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

/**
 * Base des écrans de verre (puce, modération, points relais, drones) : zones cliquables posées en dessinant, listes qui
 * défilent au pixel, champs de saisie créés à la première apparition. Aucun composant de Minecraft n'est visible.
 */
public abstract class GlassScreen extends Screen {
    protected record Hit(int x, int y, int w, int h, Runnable run) {}

    protected final List<Hit> hits = new ArrayList<>();
    protected void hit(int x, int y, int w, int h, Runnable run) { hits.add(new Hit(x, y, w, h, run)); }
    protected final Map<String, EditBox> boxes = new LinkedHashMap<>();
    protected final Map<String, String> saved = new HashMap<>();
    protected Runnable enter;
    protected int scroll, px, py, pw, ph, mx, my;
    protected float pixels, content;   // défilement au pixel des listes riches

    protected GlassScreen(String title) { super(Component.literal(title)); }

    @Override public boolean isPauseScreen() { return false; }

    /** Taille voulue du panneau, limitée à la fenêtre. */
    protected void size(int w, int h) {
        font = font();
        pw = Math.min(w, width - 16); ph = Math.min(h, height - 16);
        px = (width - pw) / 2; py = (height - ph) / 2;
        boxes.forEach((k, b) -> saved.put(k, b.getValue()));
        boxes.clear();
    }

    protected void clearInputs() {
        for (EditBox b : boxes.values()) removeWidget(b);
        boxes.clear(); saved.clear(); setFocused(null);
    }

    /** Début d'image : fond, panneau de verre, zones remises à zéro. */
    protected void beginFrame(GuiGraphics g, int mouseX, int mouseY, float pt) {
        mx = mouseX; my = mouseY;
        hits.clear();
        enter = null;
        for (float[] l : lists.values()) l[4] = l[5] = 0;   // une liste non dessinée ne capte plus la molette
        renderBackground(g, mouseX, mouseY, pt);
        for (EditBox b : boxes.values()) b.visible = false;
        int[] wall = ChipPrefs.WALLS[ChipPrefs.wall];
        Gfx.glow(g, px, py, pw, ph, 9, al(CY, 0x26), 9);
        Gfx.roundRect(g, px, py, pw, ph, 9, wall[0], wall[1]);
        Gfx.roundStroke(g, px, py, pw, ph, 9, hair(), al(CY, 0x90));
    }

    /** Fin d'image : champs de saisie et message bref. */
    protected void endFrame(GuiGraphics g, int mouseX, int mouseY, float pt) {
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

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fillGradient(0, 0, width, height, 0x28000000, 0x60000000); }

    protected static JsonObject act(String op) { JsonObject a = new JsonObject(); a.addProperty("op", op); return a; }

    /** Clic dans le vide. */
    protected boolean clicked(double x, double y) { return true; }
    /** Échap : revenir d'un cran, ou fermer. */
    protected void back() { onClose(); }
    /** Touche qui ferme l'écran hors saisie. */
    protected boolean closes(int key, int scan) { return false; }

    protected void btn(GuiGraphics g, int x, int y, int w, String label, int color, Runnable r) {
        button(g, x, y, w, 14, label, color, mx, my, inClip(my));
        hit(x, y, w, 14, r);
    }

    protected boolean over(int x, int y, int w, int h) { return inClip(my) && mx >= x && mx < x + w && my >= y && my < y + h; }
    protected int clip0 = Integer.MIN_VALUE, clip1 = Integer.MAX_VALUE;
    protected boolean inClip(double y) { return y >= clip0 && y < clip1; }
    /** Zone cliquable, réduite à la partie visible d'une liste qui défile. */
    protected void hit(int x, int y, int w, int h, Runnable r) {
        int a = Math.max(y, clip0), b = Math.min(y + h, clip1);
        if (b > a) hits.add(new Hit(x, a, w, b - a, r));
    }

    protected void beginClip(GuiGraphics g, int x, int y, int w, int h) { g.flush(); g.enableScissor(x - 2, y, x + w + 4, y + h); clip0 = y; clip1 = y + h; }

    /** Ferme la zone qui défile ; {@code used} : hauteur totale dessinée. */
    protected void endClip(GuiGraphics g, int x, int y, int w, int h, float used) {
        g.flush(); g.disableScissor(); clip0 = Integer.MIN_VALUE; clip1 = Integer.MAX_VALUE;
        content = Math.max(0, used - h);
        pixels = Math.max(0, Math.min(pixels, content));
        if (content > 0) {
            float bh = Math.max(16, h * h / used), by = y + (h - bh) * pixels / content;
            Gfx.roundRect(g, x + w + 4, by, 2, bh, 1, 0x80BFE4EC, 0x80BFE4EC);
        }
    }

    /** Listes indépendantes d'un même écran : clé vers {défilement, hauteur cachée, x, y, l, h}. */
    private final Map<String, float[]> lists = new HashMap<>();
    private String list = "";

    /** Ouvre une liste qui défile seule sous la souris ; renvoie l'ordonnée de départ du contenu. */
    protected float beginList(GuiGraphics g, String key, int x, int y, int w, int h) {
        float[] l = lists.computeIfAbsent(key, k -> new float[6]);
        l[2] = x; l[3] = y; l[4] = w; l[5] = h;
        list = key;
        beginClip(g, x, y, w, h);
        return y - l[0];
    }

    protected void endList(GuiGraphics g, float used) {
        float[] l = lists.get(list);
        float p = pixels, c = content;
        pixels = l[0];
        endClip(g, (int) l[2], (int) l[3], (int) l[4], (int) l[5], used);
        l[0] = pixels; l[1] = content;
        pixels = p; content = c;
    }

    protected float listAt(String key) { float[] l = lists.get(key); return l == null ? 0 : l[0]; }
    protected void listTop(String key) { float[] l = lists.get(key); if (l != null) l[0] = 0; }

    protected void header(GuiGraphics g, int x, int y, Icon i, String title, int color) {
        icon(g, i, x, y, color);
        caps(g, title, x + 12, y + 1, color);
    }

    protected static void empty(GuiGraphics g, int x, int y, int w, int h, Icon i, String s) {
        icon(g, i, x + w / 2f - 13, y + h / 2f - 26, 26, 0x90A8CCD6);
        int yy = y + h / 2 + 6;
        for (FormattedCharSequence l : wrap(s, Math.min(w - 20, 300))) { g.drawString(font(), l, x + (w - font().width(l)) / 2, yy, MUTED, false); yy += 11; }
    }

    /** Champ de saisie de la vue courante (créé à la première apparition, une ligne de 14). */
    protected void input(GuiGraphics g, String key, int x, int y, int w, String hint, int max, Runnable onEnter) {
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
    protected String val(String key) { EditBox b = boxes.get(key); return b == null ? "" : b.getValue(); }
    protected void set(String key, String v) { EditBox b = boxes.get(key); if (b != null) b.setValue(v); }

    protected void toggle(GuiGraphics g, int x, int y, int w, String label, boolean on, Runnable r) {
        boolean hot = over(x, y, w, 16);
        row(g, x, y, w, 16, 0, hot);
        text(g, trim(label, w - 40), x + 7, y + 4, TXT);
        int sx = x + w - 27;
        Gfx.roundRect(g, sx, y + 3, 20, 10, 5, on ? CY : 0x70506068, on ? CY_DIM : 0x70506068);
        Gfx.roundRect(g, on ? sx + 11 : sx + 1, y + 4, 8, 8, 4, 0xFFFFFFFF, 0xFFE0E8EC);
        hits.add(new Hit(x, y, w, 16, r));
    }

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
        return clicked(x, y);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        for (float[] l : lists.values()) if (x >= l[2] && x < l[2] + l[4] + 6 && y >= l[3] && y < l[3] + l[5]) { l[0] = Math.max(0, Math.min(l[1], l[0] - (float) sy * 24)); return true; }
        pixels = Math.max(0, Math.min(content, pixels - (float) sy * 18));
        scroll = Math.max(0, scroll - (int) Math.signum(sy));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = getFocused() instanceof EditBox b && b.isFocused() && b.visible;
        if (key == 256) { if (typing) { ((EditBox) getFocused()).setFocused(false); setFocused(null); } else back(); return true; }
        if (typing) {
            if ((key == 257 || key == 335) && enter != null) { enter.run(); return true; }
            return getFocused().keyPressed(key, scan, mods);
        }
        if (closes(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
