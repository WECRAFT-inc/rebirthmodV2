package fr.wecraft.rebirth.client.screen;

import net.minecraft.client.gui.GuiGraphics;

/** Navigateur affiché dans une interface (implémenté avec MCEF ; sans MCEF, aucune instance). */
public interface BrowserView {
    void render(GuiGraphics g, int x, int y, int w, int h);

    void mouseMove(double x, double y);

    void mouseButton(double x, double y, int button, boolean pressed);

    void scroll(double x, double y, double delta);

    void key(int keyCode, int scanCode, int modifiers, boolean pressed);

    void typed(char c, int modifiers);

    String url();

    void close();
}
