package fr.wecraft.rebirth.client.security;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;

/** Pavé à code : douze touches, affichage masqué ; le clavier marche aussi (chiffres, Entrée, Retour). */
public class KeypadScreen extends MeridianPanel {
    private final BlockPos pos;
    private final JsonObject info;
    private final StringBuilder typed = new StringBuilder();

    public KeypadScreen(BlockPos pos, JsonObject info) {
        super("Pavé à code");
        this.pos = pos;
        this.info = info;
        pw = 200; ph = 250;
        tag = info.has("title") ? info.get("title").getAsString() : "";
    }

    @Override
    protected void init() {
        super.init();
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK"};
        int bw = 52, bh = 26, gx = px + (pw - 3 * bw - 2 * 6) / 2, gy = py + 92;
        for (int i = 0; i < keys.length; i++) {
            String k = keys[i];
            int x = gx + (i % 3) * (bw + 6), y = gy + (i / 3) * (bh + 6);
            Style st = k.equals("OK") ? Style.SOLID : k.equals("C") ? Style.WARN : Style.PRIMARY;
            addRenderableWidget(new MButton(x, y, bw, bh, k, st, () -> press(k)));
        }
    }

    private void press(String k) {
        if (minecraft != null) minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.4f));
        switch (k) {
            case "C" -> typed.setLength(0);
            case "OK" -> submit();
            default -> { if (typed.length() < 8) typed.append(k); }
        }
    }

    private void submit() {
        JsonObject o = new JsonObject();
        o.addProperty("op", "code");
        o.addProperty("code", typed.toString());
        ClientSecurity.send(pos, o);
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= 48 && key <= 57) { press(String.valueOf(key - 48)); return true; }
        if (key >= 320 && key <= 329) { press(String.valueOf(key - 320)); return true; }
        if (key == 257 || key == 335) { submit(); return true; }
        if (key == 259 && typed.length() > 0) { typed.setLength(typed.length() - 1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        card(g, px + 12, py + 32, pw - 24, 50, "Saisie");
        StringBuilder shown = new StringBuilder();
        for (int i = 0; i < typed.length(); i++) shown.append("● ");
        if (typed.length() == 0) shown.append("_ _ _ _");
        g.drawCenteredString(font, shown.toString().trim(), px + pw / 2, py + 54, CY);
        int modes = info.has("modes") ? info.get("modes").getAsInt() : 2;
        String need = ((modes & 1) != 0 ? "carte " : "") + ((modes & 4) != 0 ? "empreinte " : "");
        if (!need.isEmpty()) text(g, "Aussi requis : " + need.trim().replace(" ", " + ") + (info.has("all") && !info.get("all").getAsBoolean() ? " (ou le code seul)" : ""), px + 14, py + 68, pw - 28, MU);
        long lockedFor = info.has("lockedFor") ? info.get("lockedFor").getAsLong() : 0;
        if (lockedFor > 0) g.drawCenteredString(font, "BLOQUÉ " + lockedFor + " s", px + pw / 2, py + ph - 14, RED);
    }
}
