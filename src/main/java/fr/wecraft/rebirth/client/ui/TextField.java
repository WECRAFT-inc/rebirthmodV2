package fr.wecraft.rebirth.client.ui;

import java.util.function.Predicate;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

/** Champ de saisie dessiné à la main (police lisse, coins arrondis) : un texte, un curseur, gauche/droite, effacer. */
public final class TextField {
    public int x, y, w, h;
    public String value = "";
    public int max = 24;
    public String placeholder = "";
    public Predicate<Character> allow = ch -> ch >= ' ';
    public boolean focused, error;
    private int cursor;
    private final ResourceLocation font;

    public TextField(int x, int y, int w, int h, ResourceLocation font) { this.x = x; this.y = y; this.w = w; this.h = h; this.font = font; }

    public void set(String v) { value = v == null ? "" : v; cursor = value.length(); }

    public boolean inside(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    public void click(double mx) {
        float tx = x + 10;
        cursor = value.length();
        for (int i = 0; i <= value.length(); i++) {
            if (tx + Ui.width(value.substring(0, i), font, 0) >= mx) { cursor = Math.max(0, i - 0); break; }
        }
    }

    public boolean charTyped(char ch) {
        if (!focused || !allow.test(ch) || value.length() >= max) return false;
        value = value.substring(0, cursor) + ch + value.substring(cursor);
        cursor++;
        return true;
    }

    public boolean key(int key) {
        if (!focused) return false;
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (cursor > 0) {
                    int from = Screen.hasControlDown() ? value.lastIndexOf(' ', Math.max(0, cursor - 2)) + 1 : cursor - 1;
                    value = value.substring(0, from) + value.substring(cursor); cursor = from;
                }
            }
            case GLFW.GLFW_KEY_DELETE -> { if (cursor < value.length()) value = value.substring(0, cursor) + value.substring(cursor + 1); }
            case GLFW.GLFW_KEY_LEFT -> cursor = Math.max(0, cursor - 1);
            case GLFW.GLFW_KEY_RIGHT -> cursor = Math.min(value.length(), cursor + 1);
            case GLFW.GLFW_KEY_HOME -> cursor = 0;
            case GLFW.GLFW_KEY_END -> cursor = value.length();
            case GLFW.GLFW_KEY_V -> {
                if (!Screen.hasControlDown()) return false;
                String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                for (char ch : clip.toCharArray()) charTyped(ch);
            }
            default -> { return false; }
        }
        return true;
    }

    public void render(GuiGraphics g, int fill, int edge, int focusEdge, int errorEdge, int text, int muted) {
        int e = error ? errorEdge : focused ? focusEdge : edge;
        if (focused) Ui.rrect(g, x - 2, y - 2, x + w + 2, y + h + 2, 6, Ui.a(focusEdge, 0.18f));
        Ui.rbox(g, x, y, x + w, y + h, 5, fill, e);
        float ty = y + (h - 8) / 2f;
        if (value.isEmpty() && !focused) Ui.text(g, placeholder, x + 10, ty, muted, font);
        else Ui.text(g, value, x + 10, ty, text, font);
        if (focused && (Util.getMillis() / 500) % 2 == 0) {
            float cx = x + 10 + Ui.width(value.substring(0, Math.min(cursor, value.length())), font, 0);
            g.fill((int) cx, (int) ty - 1, (int) cx + 1, (int) ty + 9, text);
        }
    }
}
