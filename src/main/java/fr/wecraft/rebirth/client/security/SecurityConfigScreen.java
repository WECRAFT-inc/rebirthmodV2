package fr.wecraft.rebirth.client.security;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;

/**
 * Réglages d'un lecteur ou d'un coffre (propriétaire, admins) : modes actifs (carte, code, empreinte) et leur
 * combinaison, code, empreintes enregistrées (soi-même ou une personne à côté), carte acceptée, remise en état.
 */
public class SecurityConfigScreen extends MeridianPanel {
    private final BlockPos pos;
    private final JsonObject s;
    private EditBox code;

    public SecurityConfigScreen(BlockPos pos, JsonObject s) {
        super("Réglages de sécurité");
        this.pos = pos;
        this.s = s;
        pw = 380; ph = 260;
        tag = s.has("title") ? s.get("title").getAsString() : "";
    }

    private int modes() { return s.get("modes").getAsInt(); }

    private void action(String op, String key, JsonElement v) {
        JsonObject o = new JsonObject();
        o.addProperty("op", op);
        if (key != null) o.add(key, v);
        ClientSecurity.send(pos, o);
    }

    @Override
    protected void init() {
        super.init();
        int x = px + 12, y = py + 44;
        boolean multi = s.has("multi") && s.get("multi").getAsBoolean();
        if (multi) {
            String[] names = {"Carte", "Code", "Empreinte"};
            for (int i = 0; i < 3; i++) {
                int bit = 1 << i;
                boolean on = (modes() & bit) != 0;
                button(names[i], x + i * 78, y, 74, on ? Style.SOLID : Style.GHOST,
                        () -> action("modes", "modes", new com.google.gson.JsonPrimitive(modes() ^ bit))).selected(on);
            }
            boolean all = s.get("all").getAsBoolean();
            button(all ? "Tous requis" : "Un seul suffit", x + 240, y, 116, Style.TAB, () -> action("all", "all", new com.google.gson.JsonPrimitive(!all)));
            y += 30;
        }
        if ((modes() & 2) != 0) {
            code = field(x, y + 12, 200, s.get("hasCode").getAsBoolean() ? "Nouveau code (" + s.get("codeLen").getAsInt() + " chiffres actuellement)" : "Code : 4 à 8 chiffres", 8);
            code.setFilter(t -> t.matches("[0-9]*"));
            button("Enregistrer", x + 206, y + 12, 90, Style.SOLID, () -> action("setCode", "code", new com.google.gson.JsonPrimitive(code.getValue())));
            y += 40;
        }
        if ((modes() & 4) != 0) {
            button("Enregistrer ma main", x, y + 12, 140, Style.PRIMARY, () -> action("bioSelf", null, null));
            int bx = x + 146;
            if (s.has("near")) for (JsonElement e : s.getAsJsonArray("near")) {
                JsonObject n = e.getAsJsonObject();
                if (bx > px + pw - 100) break;
                button("+ " + fit(n.get("name").getAsString(), 70), bx, y + 12, 96, Style.GHOST, () -> action("bioAdd", "id", n.get("id")));
                bx += 100;
            }
            y += 36;
            if (s.has("bio")) for (JsonElement e : s.getAsJsonArray("bio")) {
                JsonObject b = e.getAsJsonObject();
                if (y > py + ph - 60) break;
                button("Retirer", px + pw - 84, y, 70, Style.DANGER, () -> action("bioRemove", "id", b.get("id")));
                y += 22;
            }
        }
        int by = py + ph - 30;
        if ((modes() & 1) != 0) button("Accepter la carte en main", px + 12, by, 170, Style.PRIMARY, () -> action("cardLink", null, null));
        if (s.has("burnt") && s.get("burnt").getAsBoolean()) button("Remettre en état", px + 188, by, 120, Style.WARN, () -> action("repair", null, null));
        button("Fermer", px + pw - 76, by, 64, Style.GHOST, this::onClose);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = px + 12;
        label(g, "Propriétaire : " + (s.has("owner") ? s.get("owner").getAsString() : "—"), x, py + 30);
        if ((modes() & 4) != 0 && s.has("bio")) {
            int y = py + 44 + ((s.has("multi") && s.get("multi").getAsBoolean()) ? 30 : 0) + ((modes() & 2) != 0 ? 40 : 0) + 36;
            for (JsonElement e : s.getAsJsonArray("bio")) {
                if (y > py + ph - 60) break;
                g.drawString(font, "• " + e.getAsJsonObject().get("name").getAsString(), x + 4, y + 6, TX, false);
                y += 22;
            }
        }
        if (s.has("burnt") && s.get("burnt").getAsBoolean()) pill(g, "Serrure détruite", px + pw - 130, py + 28, RED);
    }
}
