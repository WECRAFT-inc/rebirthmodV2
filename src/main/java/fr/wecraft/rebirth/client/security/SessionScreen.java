package fr.wecraft.rebirth.client.security;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

/**
 * Choix de session sur un ordinateur du Meridian, montré seulement à qui porte une clé réseau : sa propre session, ou
 * celle de n'importe quel membre d'équipage. Sans clé, la puce ouvre directement la session de son porteur.
 */
public class SessionScreen extends MeridianPanel {
    private final BlockPos pos;
    private final JsonObject s;

    public SessionScreen(BlockPos pos, JsonObject s) {
        super("Ouverture de session");
        this.pos = pos;
        this.s = s;
        tag = "Serveur du vaisseau";
        ph = 260;
        super.pw = 340;
        ClientSecurity.networkTech = s.has("tech") && s.get("tech").getAsBoolean();
    }

    private void act(String op, JsonObject o) {
        o.addProperty("op", "session." + op);
        ClientSecurity.send(pos, o);
    }

    @Override
    protected void init() {
        super.init();
        int x = px + 14, y = py + 44;
        button("Ouvrir ma session (" + fit(s.get("name").getAsString(), 120) + ")", x, y, super.pw - 28, Style.SOLID, () -> act("own", new JsonObject()));
        if (s.has("users")) {
            int by = py + 96, bx = x;
            for (JsonElement e : s.getAsJsonArray("users")) {
                JsonObject u = e.getAsJsonObject();
                if (by > py + ph - 40) break;
                button(fit(u.get("name").getAsString(), 90), bx, by, 100, Style.WARN, () -> { JsonObject o = new JsonObject(); o.add("id", u.get("id")); act("keyLogin", o); });
                bx += 104;
                if (bx > px + super.pw - 110) { bx = x; by += 24; }
            }
        }
        button("Fermer", px + super.pw - 76, py + ph - 28, 64, Style.GHOST, this::onClose);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = px + 14;
        label(g, "Poste informatique · " + (s.get("chip").getAsBoolean() ? "puce lue" : "aucune puce"), x, py + 30);
        String msg = s.has("msg") ? s.get("msg").getAsString() : "";
        if (!msg.isEmpty()) text(g, msg, x, py + ph - 48, super.pw - 100, RED);
        label(g, "Clé réseau insérée : ouvrir la session de…", x, py + 82);
    }
}
