package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonObject;
import fr.wecraft.rebirth.client.ui.Hud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Menu d'identité (accroupi + clic droit sur quelqu'un) : qui est en face, se présenter (puce, pseudonyme, vraie
 * identité), lui demander son identité, le fouiller (menotté ou au sol), voir son pseudo Minecraft.
 */
public class FaceScreen extends Screen {
    private static final int W = 232;
    private final UUID target;
    private final String targetName;
    private boolean aliasMode;
    private EditBox alias;
    private int px, py, ph;

    public FaceScreen(Player p) {
        super(Component.literal("Identité"));
        this.target = p.getUUID();
        String n = ClientIdentity.nameOf(p.getUUID());
        this.targetName = n == null || n.isBlank() ? "Inconnu" : n;
    }

    private class Btn extends AbstractButton {
        private final Runnable run; private final boolean centered;
        Btn(int x, int y, int w, int h, String label, boolean centered, Runnable run) { super(x, y, w, h, Component.literal(label)); this.run = run; this.centered = centered; }
        @Override public void onPress() { run.run(); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) { Hud.button(g, font, getX(), getY(), width, height, getMessage().getString(), isHoveredOrFocused(), active, centered); }
        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
    }

    private void act(String op, String kind, String text) {
        JsonObject a = ClientIdentity.act(op);
        a.addProperty("target", target.toString());
        if (kind != null) a.addProperty("kind", kind);
        if (text != null) a.addProperty("alias", text);
        ClientIdentity.send(a);
        onClose();
    }

    @Override
    protected void init() {
        int bh = 18, gap = 4;
        int rows = aliasMode ? 2 : 6;
        ph = 62 + rows * (bh + gap) + 26;
        px = (width - W) / 2; py = (height - ph) / 2;
        int x = px + 12, y = py + 52, w = W - 24;
        if (aliasMode) {
            alias = new EditBox(font, x + 1, y + 1, w - 2, bh - 2, Component.literal("Pseudonyme"));
            alias.setMaxLength(32); alias.setBordered(false); alias.setTextColor(Hud.TXT);
            alias.setHint(Component.literal("Nom sous lequel vous présenter").withStyle(s -> s.withColor(0xFF6F8590)));
            addRenderableWidget(alias); setInitialFocus(alias);
            y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Me présenter sous ce nom", false, () -> { String v = alias.getValue().trim(); if (!v.isEmpty()) act("present", "alias", v); }));
        } else {
            addRenderableWidget(new Btn(x, y, w, bh, "Me présenter", false, () -> act("present", "chip", null))); y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Me présenter sous un pseudonyme…", false, () -> { aliasMode = true; rebuildWidgets(); })); y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Révéler ma véritable identité", false, () -> act("present", "real", null))); y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Demander l'identité", false, () -> act("ask", null, null))); y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Fouiller", false, () -> act("frisk", null, null))); y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Voir le pseudo Minecraft", false, () -> act("mcname", null, null)));
        }
        addRenderableWidget(new Btn(px + W - 12 - 62, py + ph - 24, 62, 16, aliasMode ? "RETOUR" : "FERMER", true, () -> { if (aliasMode) { aliasMode = false; rebuildWidgets(); } else onClose(); }));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x40000000); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        Hud.window(g, px, py, W, ph);
        Hud.title(g, font, "IDENTITÉ", px + 12, py + 10, Hud.CY);
        g.fill(px + 12, py + 21, px + W - 12, py + 22, 0x405FD6E6);
        // personne en face : pictogramme + nom
        int ix = px + 12, iy = py + 27;
        g.fill(ix, iy, ix + 18, iy + 18, 0xFF0E2A31);
        Hud.outline(g, ix, iy, 18, 18, Hud.CY_SOFT);
        g.fill(ix + 6, iy + 3, ix + 12, iy + 9, Hud.CY);          // tête
        g.fill(ix + 3, iy + 11, ix + 15, iy + 16, Hud.CY);        // épaules
        g.drawString(font, "PERSONNE EN FACE", ix + 24, iy + 1, Hud.CY, false);
        g.drawString(font, targetName, ix + 24, iy + 10, Hud.TXT, false);
        if (aliasMode) { Hud.outline(g, px + 12, py + 52, W - 24, 18, Hud.CY); }
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
