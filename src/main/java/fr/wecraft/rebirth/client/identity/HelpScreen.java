package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

/** Demande d'aide au staff : type, message, anonymat. */
public class HelpScreen extends MeridianPanel {
    private static final String[][] TYPES = {{"question", "Question"}, {"role", "Rôle"}, {"bug", "Bug"}, {"urgence", "Urgence"}};
    private final Screen back;
    private String type = "question";
    private EditBox message;
    private String draft = "";
    private boolean anon;

    HelpScreen(Screen back) { super("Demande d'aide"); this.back = back; pw = 400; ph = 236; tag = "Staff"; }

    @Override
    protected void init() {
        super.init();
        int x = px + 14, inner = pw - 28, w = (inner - 16 - 3 * 4) / 4;
        for (int i = 0; i < TYPES.length; i++) {
            String key = TYPES[i][0];
            button(TYPES[i][1], x + 8 + i * (w + 4), py + 48, w, key.equals("urgence") ? Style.DANGER : Style.TAB, () -> { keep(); type = key; rebuildWidgets(); })
                    .selected(key.equals(type));
        }
        message = field(x + 8, py + 98, inner - 16, "Décrivez votre problème ou votre question…", 500);
        message.setValue(draft);
        setInitialFocus(message);
        button((anon ? "☑ " : "☐ ") + "Demande anonyme", x + 8, py + 126, 170, Style.TAB, () -> { keep(); anon = !anon; rebuildWidgets(); }).selected(anon);
        button("Envoyer au staff", px + pw - 14 - 8 - 150 - 6 - 90, py + ph - 32, 150, Style.SOLID, () -> {
            JsonObject a = ClientIdentity.act("help");
            a.addProperty("type", type); a.addProperty("msg", message.getValue()); a.addProperty("anon", anon);
            ClientIdentity.send(a);
            minecraft.setScreen(back);
        });
        button("Annuler", px + pw - 14 - 8 - 90, py + ph - 32, 90, Style.GHOST, () -> minecraft.setScreen(back));
    }

    private void keep() { if (message != null) draft = message.getValue(); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = px + 14, inner = pw - 28;
        card(g, x, py + 30, inner, 46, "Type de demande");
        card(g, x, py + 82, inner, 108, "Message");
        text(g, anon ? "Le staff ne verra ni votre pseudo, ni votre nom à bord, ni votre position."
                : "Le staff verra votre pseudo, votre nom à bord et votre position (téléportation possible).", x + 8, py + 154, inner - 16, anon ? OK : MU);
        if (type.equals("urgence")) g.drawString(font, "Urgence : le staff connecté reçoit un signal sonore.", x + 8, py + ph - 26, RED, false);
    }
}
