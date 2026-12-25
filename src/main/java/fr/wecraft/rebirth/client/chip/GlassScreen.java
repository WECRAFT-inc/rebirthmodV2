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
    protected final Map<String, EditBox> boxes = new LinkedHashMap<>();
    protected final Map<String, String> saved = new HashMap<>();
    protected Runnable enter;
    protected int px, py, pw, ph, mx, my;
    /** Défilement principal de l'écran (position affichée, hauteur cachée) ; les listes nommées ont chacune le leur. */
    protected float pixels, content;
    private final Roll main = new Roll();
    private float mainShown;
    private Roll held;
    private double grab;
    private boolean byBar;
    private long lastFrame;

    /** Une zone qui défile : position affichée, position visée (la molette vise, l'image rattrape), hauteur cachée, cadre. */
    protected static final class Roll {
        float at, aim, hide, x, y, w, h;
        boolean up;   // se lit du bas vers le haut
        void push(float d) { aim = Math.max(0, Math.min(hide, aim + d)); }
        void ease(float k) { at += (aim - at) * k; if (Math.abs(aim - at) < 0.35f) at = aim; }
        boolean over(double mx, double my) { return hide > 0 && h > 0 && mx >= x - 2 && mx < x + w + 9 && my >= y && my < y + h; }
        float barH() { return Math.max(18, h * h / (h + hide)); }
        float barY() { float f = hide <= 0 ? 0 : at / hide; return y + (h - barH()) * (up ? 1 - f : f); }
    }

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
        long now = System.nanoTime();
        float k = lastFrame == 0 ? 1 : 1 - (float) Math.exp(-Math.min(0.1, (now - lastFrame) / 1e9) * 20);
        lastFrame = now;
        for (Roll l : lists.values()) { l.w = l.h = 0; l.ease(k); }   // une liste non dessinée ne capte plus la molette
        if (pixels != mainShown) main.at = main.aim = pixels;          // remise à zéro par l'écran lui-même
        main.hide = content; main.up = upward(); main.ease(k); main.w = main.h = 0;
        pixels = mainShown = main.at; content = 0;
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

    /** Ferme la zone principale qui défile ; {@code used} : hauteur totale dessinée. */
    protected void endClip(GuiGraphics g, int x, int y, int w, int h, float used) {
        main.x = x; main.y = y; main.w = w; main.h = h;
        close(g, main, used);
        pixels = mainShown = main.at; content = main.hide;
    }

    private void close(GuiGraphics g, Roll l, float used) {
        g.flush(); g.disableScissor(); clip0 = Integer.MIN_VALUE; clip1 = Integer.MAX_VALUE;
        l.hide = Math.max(0, used - l.h);
        l.aim = Math.max(0, Math.min(l.aim, l.hide)); l.at = Math.max(0, Math.min(l.at, l.hide));
        if (l.hide <= 0) return;
        boolean hot = held == l || l.over(mx, my) && mx >= l.x + l.w;
        float bw = hot ? 4 : 2, bx = l.x + l.w + (hot ? 3 : 4);
        if (hot) Gfx.roundRect(g, bx, l.y, bw, l.h, bw / 2, 0x24BFE4EC, 0x24BFE4EC);
        Gfx.roundRect(g, bx, l.barY(), bw, l.barH(), bw / 2, hot ? al(CY, 0xD0) : 0x80BFE4EC, hot ? al(CY, 0xD0) : 0x80BFE4EC);
    }

    /** Listes indépendantes d'un même écran, par clé. */
    private final Map<String, Roll> lists = new HashMap<>();
    private Roll list;

    /** Ouvre une liste qui défile seule sous la souris ; renvoie l'ordonnée de départ du contenu. */
    protected float beginList(GuiGraphics g, String key, int x, int y, int w, int h) {
        Roll l = list = lists.computeIfAbsent(key, k -> new Roll());
        l.x = x; l.y = y; l.w = w; l.h = h;
        beginClip(g, x, y, w, h);
        return y - l.at;
    }

    protected void endList(GuiGraphics g, float used) { close(g, list, used); }

    protected float listAt(String key) { Roll l = lists.get(key); return l == null ? 0 : l.at; }
    protected void listTo(String key, float at) { Roll l = lists.get(key); if (l != null) l.at = l.aim = Math.max(0, at); }
    protected void listTop(String key) { Roll l = lists.get(key); if (l != null) l.at = l.aim = 0; }

    /** Zone qui défile sous la souris : la plus petite (une liste dans une autre), sinon la seule zone de l'écran. */
    @javax.annotation.Nullable
    private Roll rollAt(double x, double y) {
        Roll best = main.over(x, y) ? main : null;
        for (Roll l : lists.values()) if (l.over(x, y) && (best == null || l.w * l.h < best.w * best.h)) best = l;
        if (best != null) return best;
        Roll only = null;
        for (Roll l : lists.values()) if (l.hide > 0 && l.h > 0) { if (only != null || main.hide > 0 && main.h > 0) return null; only = l; }
        return only != null ? only : main.hide > 0 && main.h > 0 ? main : null;
    }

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
        Roll bar = button == 0 ? rollAt(x, y) : null;
        if (bar != null && bar.over(x, y) && x >= bar.x + bar.w + 1) {   // ascenseur : on le prend, ou il vient sous la souris
            held = bar; byBar = true;
            grab = y >= bar.barY() && y < bar.barY() + bar.barH() ? y - bar.barY() : bar.barH() / 2;
            dragBar(y);
            return true;
        }
        if (button == 0) for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x < h.x || x >= h.x + h.w || y < h.y || y >= h.y + h.h) continue;
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.25f));
            h.run.run();
            return true;
        }
        if (bar != null && bar.over(x, y)) { held = bar; byBar = false; return true; }   // hors d'un bouton : on tire la page, comme sur un téléphone
        return clicked(x, y);
    }

    private void dragBar(double y) {
        float room = held.h - held.barH();
        double f = room <= 0 ? 0 : Math.max(0, Math.min(1, (y - grab - held.y) / room));
        held.at = held.aim = (float) ((held.up ? 1 - f : f) * held.hide);
        if (held == main) pixels = mainShown = main.at;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (held == null) return super.mouseDragged(x, y, button, dx, dy);
        if (byBar) dragBar(y);
        else { held.push((float) -dy * (held.up ? -1 : 1)); held.at = held.aim; if (held == main) pixels = mainShown = main.at; }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) { held = null; return super.mouseReleased(x, y, button); }

    /** Vrai si la zone principale se lit du bas vers le haut (discussion). */
    protected boolean upward() { return false; }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        Roll l = rollAt(x, y);
        if (l != null) l.push((float) -sy * 34 * (l.up ? -1 : 1));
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
