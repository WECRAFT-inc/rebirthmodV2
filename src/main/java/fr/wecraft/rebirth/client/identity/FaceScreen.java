package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonObject;
import fr.wecraft.rebirth.client.ui.Hud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.UUID;

/**
 * Menu d'identité (accroupi + clic droit, main vide, sur quelqu'un) : se présenter, se présenter sous un pseudonyme,
 * demander son identité, lui donner un surnom ; « révéler ma véritable identité » seulement si on s'est présenté à
 * cette personne sous pseudonyme.
 */
public class FaceScreen extends Screen {
    private static final int W = 236;
    private final UUID target;
    private final String targetName;
    private final boolean aliased;
    private String mode = "";   // "", "alias", "nick"
    private EditBox field;
    private int px, py, ph;

    public FaceScreen(JsonObject o) {
        super(Component.literal("Identité"));
        this.target = UUID.fromString(o.get("target").getAsString());
        String n = o.has("name") ? o.get("name").getAsString() : "";
        this.targetName = n.isBlank() ? "Inconnu" : n;
        this.aliased = o.has("alias") && o.get("alias").getAsBoolean();
    }

    /** Demande au serveur ce qu'il faut afficher, puis ouvre le menu. */
    public static void request(UUID target) {
        JsonObject a = ClientIdentity.act("face");
        a.addProperty("target", target.toString());
        ClientIdentity.send(a);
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
        int bh = 18, gap = 5, x0 = 14, w = W - 28;
        int rows = mode.isEmpty() ? (aliased ? 4 : 3) : 2;
        ph = 58 + rows * (bh + gap) + 26;
        px = (width - W) / 2; py = (height - ph) / 2;
        int x = px + x0, y = py + 54;
        if (!mode.isEmpty()) {
            field = new EditBox(font, x + 6, y + 5, w - 12, 10, Component.literal(mode.equals("nick") ? "Surnom" : "Pseudonyme"));
            field.setMaxLength(32); field.setBordered(false); field.setTextColor(Hud.TXT);
            field.setHint(Component.literal(mode.equals("nick") ? "Nom que vous lui donnez" : "Nom sous lequel vous présenter").withStyle(s -> s.withColor(0xFF6F8590)));
            addRenderableWidget(field); setInitialFocus(field);
            y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, mode.equals("nick") ? "Valider le surnom" : "Me présenter sous ce nom", false, () -> {
                String v = field.getValue().trim();
                if (mode.equals("nick")) act("nick", null, v); else if (!v.isEmpty()) act("present", "alias", v);
            }));
        } else {
            addRenderableWidget(new Btn(x, y, w, bh, "Me présenter", false, () -> act("present", "chip", null))); y += bh + gap;
            addRenderableWidget(new Btn(x, y, w, bh, "Me présenter sous un pseudonyme…", false, () -> { mode = "alias"; rebuildWidgets(); })); y += bh + gap;
            int hw = (w - gap) / 2;
            addRenderableWidget(new Btn(x, y, hw, 16, "Demander l'identité", true, () -> act("ask", null, null)));
            addRenderableWidget(new Btn(x + hw + gap, y, w - hw - gap, 16, "Donner un surnom", true, () -> { mode = "nick"; rebuildWidgets(); }));
            y += bh + gap;
            if (aliased) addRenderableWidget(new Btn(x, y, w, bh, "Révéler ma véritable identité", false, () -> act("present", "real", null)));
        }
        addRenderableWidget(new Btn(px + W - 14 - 64, py + ph - 26, 64, 15, mode.isEmpty() ? "FERMER" : "RETOUR", true,
                () -> { if (!mode.isEmpty()) { mode = ""; rebuildWidgets(); } else onClose(); }));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fillGradient(0, 0, width, height, 0x30000000, 0x60000000); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        Hud.window(g, px, py, W, ph);
        Hud.title(g, font, "IDENTITÉ", px + 14, py + 11, Hud.CY);
        Hud.rule(g, px + 14, px + W - 14, py + 22, 0x905FD6E6);
        // personne en face
        int ix = px + 14, iy = py + 28;
        Hud.plate(g, ix, iy, 18, 18, 2, 0xC0123540, 0xC00A2229);
        Hud.frame(g, ix, iy, 18, 18, 2, Hud.CY_SOFT);
        Hud.fillF(g, ix + 6.5f, iy + 3.5f, ix + 11.5f, iy + 8.5f, Hud.CY);
        Hud.fillF(g, ix + 3.5f, iy + 10.5f, ix + 14.5f, iy + 15f, Hud.CY);
        g.drawString(font, "PERSONNE EN FACE", ix + 25, iy + 1, Hud.CY, false);
        g.drawString(font, targetName, ix + 25, iy + 10, Hud.TXT, false);
        if (!mode.isEmpty()) {
            Hud.plate(g, px + 14, py + 54, W - 28, 18, 3, 0xA0050A0E, 0xA0050A0E);
            Hud.frame(g, px + 14, py + 54, W - 28, 18, 3, Hud.CY);
        }
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
